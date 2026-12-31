package com.whustafree.mnumaster

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.graphics.drawable.toDrawable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uniffi.mnumaster_core.AppInfo
import uniffi.mnumaster_core.FolderView
import uniffi.mnumaster_core.GlassThemeView
import uniffi.mnumaster_core.Launcher
import uniffi.mnumaster_core.ProposalView
import uniffi.mnumaster_core.SettingsView

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setBackgroundDrawable(android.graphics.Color.TRANSPARENT.toDrawable())
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        setContent {
            MaterialTheme {
                LauncherApp(initialAction = intent?.action)
            }
        }
    }
}

internal data class HomeState(
    val folders: List<FolderView> = emptyList(),
    val labels: Map<String, String> = emptyMap(),
    val theme: GlassThemeView? = null,
    val settings: SettingsView = SettingsView(
        showClock = true, clockSmall = false, showFavorites = true, showSearchBar = true,
        showFolderLabels = true, folderColumns = 3u, glassBlur = true, drawerList = false,
        hiddenCategories = emptyList(), weatherCity = "",
    ),
)

internal fun loadLauncherApps(pm: PackageManager): List<AppInfo> {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .map { info ->
            val app = info.activityInfo.applicationInfo
            AppInfo(
                packageName = app.packageName,
                label = info.loadLabel(pm).toString(),
                androidCategory = app.category.takeIf { it != ApplicationInfo.CATEGORY_UNDEFINED },
            )
        }
        .distinctBy { it.packageName }
}

private enum class Panel { NONE, MENU, CUSTOMIZE, SETTINGS, CATEGORIES, THEMES, HIDDEN }

@Composable
private fun LauncherApp(initialAction: String?) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = remember { StateStore.open(context) }
    val locale = remember { currentLocaleTag(context) }
    DisposableEffect(launcher) {
        onDispose { launcher.close() }
    }

    var version by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        AppChangeNotifier.changes.collect { version++ }
    }
    val home by produceState(initialValue = HomeState(), version) {
        value = withContext(Dispatchers.IO) {
            launcher.syncApps(loadLauncherApps(context.packageManager))
            StateStore.save(context, launcher)
            HomeState(
                folders = launcher.listFolders(locale),
                labels = launcher.visibleApps().associate { it.packageName to it.label },
                theme = launcher.activeTheme(),
                settings = launcher.settings(),
            )
        }
    }

    fun mutate(block: (Launcher) -> Unit) {
        scope.launch {
            withContext(Dispatchers.IO) {
                block(launcher)
                StateStore.save(context, launcher)
            }
            version++
        }
    }

    var openFolder by remember { mutableStateOf<FolderView?>(null) }
    var folderOptions by remember { mutableStateOf<FolderView?>(null) }
    var drawer by remember { mutableStateOf(initialAction == "com.whustafree.mnumaster.OPEN_DRAWER") }
    var appOptions by remember { mutableStateOf<String?>(null) }
    var moveTarget by remember { mutableStateOf<String?>(null) }
    var proposal by remember { mutableStateOf<ProposalView?>(null) }
    var weather by remember { mutableStateOf<String?>(null) }
    var aiNano by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { aiNano = OnDeviceAi.available() }
    LaunchedEffect(home.settings.weatherCity) {
        weather = WeatherRepository.temperatureFor(home.settings.weatherCity)
    }
    var noMatch by remember { mutableStateOf(false) }
    var panel by remember {
        mutableStateOf(
            when (initialAction) {
                "com.whustafree.mnumaster.OPEN_THEMES" -> Panel.THEMES
                "com.whustafree.mnumaster.OPEN_SETTINGS" -> Panel.SETTINGS
                else -> Panel.NONE
            },
        )
    }
    var confirmReset by remember { mutableStateOf(false) }

    fun open(p: Panel) {
        drawer = false
        panel = p
    }

    Box(Modifier.fillMaxSize()) {
        HomeScreen(
            folders = home.folders,
            theme = home.theme,
            settings = home.settings,
            onOpenFolder = { openFolder = it },
            onFolderOptions = { folderOptions = it },
            onOpenDrawer = { drawer = true },
            onOpenMenu = { panel = Panel.MENU },
            weather = weather,
        )

        openFolder?.let { folder ->
            val current = home.folders.firstOrNull { it.key == folder.key } ?: folder
            DraggableFolderSheet(
                folder = current,
                allFolders = launcher.allFolders(locale),
                theme = home.theme,
                labels = home.labels,
                onLaunch = { pkg ->
                    context.packageManager.getLaunchIntentForPackage(pkg)?.let { context.startActivity(it) }
                },
                onMove = { pkg, key -> mutate { it.moveApp(pkg, key) } },
                onOptions = { pkg ->
                    openFolder = null
                    appOptions = pkg
                },
                onDismiss = { openFolder = null },
            )
        }

        folderOptions?.let { folder ->
            FolderOptionsSheet(
                folder = folder,
                theme = home.theme,
                onRename = { newName -> mutate { core -> core.renameFolder(folder.key, newName) } },
                onHide = { mutate { it.setCategoryHidden(folder.key, true) } },
                onDismiss = { folderOptions = null },
            )
        }

        appOptions?.let { pkg ->
            AppOptionsSheet(
                packageName = pkg,
                label = home.labels[pkg] ?: pkg,
                theme = home.theme,
                onOpen = {
                    context.packageManager.getLaunchIntentForPackage(pkg)?.let { context.startActivity(it) }
                    appOptions = null
                },
                onMove = { appOptions = null; moveTarget = pkg },
                onHide = { mutate { it.setHidden(pkg, true) }; appOptions = null },
                onDismiss = { appOptions = null },
            )
        }

        if (drawer) {
            DrawerSheet(
                launcher = launcher,
                folders = home.folders,
                theme = home.theme,
                version = version,
                proposal = proposal,
                labels = home.labels,
                onDismiss = { drawer = false },
                onAsk = { text ->
                    if (text.isNotBlank()) {
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                val key = OnDeviceAi.folderKeyFor(text)
                                val order = if (key != null) OnDeviceAi.keywordFor(key) else text
                                launcher.ask(order, locale)
                            }
                            if (result == null) noMatch = true else proposal = result
                        }
                    }
                },
                onAccept = { p ->
                    mutate { it.acceptProposal(p.id) }
                    proposal = null
                },
                onReject = { p ->
                    scope.launch { withContext(Dispatchers.IO) { launcher.rejectProposal(p.id) } }
                    proposal = null
                },
                onAppLongClick = { pkg -> appOptions = pkg },
                onMenu = { panel = Panel.MENU },
                listMode = home.settings.drawerList,
            )
        }

        when (panel) {
            Panel.MENU -> HomeMenuSheet(
                theme = home.theme,
                onDismiss = { panel = Panel.NONE },
                onCustomize = { panel = Panel.CUSTOMIZE },
                onSettings = { panel = Panel.SETTINGS },
                onThemes = { panel = Panel.THEMES },
                onDrawer = { drawer = true; panel = Panel.NONE },
                onHidden = { panel = Panel.HIDDEN },
            )
            Panel.CUSTOMIZE -> CustomizeSheet(
                settings = home.settings,
                theme = home.theme,
                onToggle = { key, value -> mutate { it.setSetting(key, value) } },
                onColumns = { n -> mutate { it.setFolderColumns(n.toUInt()) } },
                onThemes = { panel = Panel.THEMES },
                onDismiss = { panel = Panel.NONE },
            )
            Panel.SETTINGS -> SettingsSheet(
                settings = home.settings,
                theme = home.theme,
                onToggle = { key, value -> mutate { it.setSetting(key, value) } },
                onCustomize = { panel = Panel.CUSTOMIZE },
                onCategories = { panel = Panel.CATEGORIES },
                onThemes = { panel = Panel.THEMES },
                onHidden = { panel = Panel.HIDDEN },
                onReset = { confirmReset = true },
                onWeatherCity = { city -> mutate { it.setWeatherCity(city) } },
                aiStatus = stringResource(if (aiNano) R.string.ai_nano else R.string.ai_rules),
                onDismiss = { panel = Panel.NONE },
            )
            Panel.CATEGORIES -> CategoriesSheet(
                launcher = launcher,
                settings = home.settings,
                theme = home.theme,
                onRename = { key, name -> mutate { it.renameFolder(key, name) } },
                onHide = { key, hidden -> mutate { it.setCategoryHidden(key, hidden) } },
                onDismiss = { panel = Panel.NONE },
            )
            Panel.THEMES -> ThemesSheet(
                launcher = launcher,
                theme = home.theme,
                version = version,
                onApply = { id -> mutate { it.applyTheme(id) } },
                onSave = { name, tint, opacity, border, text ->
                    mutate { it.applyTheme(it.saveTheme(name, tint, opacity, border, text)) }
                },
                onDismiss = { panel = Panel.NONE },
            )
            Panel.HIDDEN -> HiddenSheet(
                launcher = launcher,
                version = version,
                onUnhide = { pkg -> mutate { it.setHidden(pkg, false) } },
                onDismiss = { panel = Panel.NONE },
            )
            Panel.NONE -> Unit
        }

        if (confirmReset) {
            AlertDialog(
                onDismissRequest = { confirmReset = false },
                confirmButton = {
                    TextButton(onClick = { mutate { it.resetSettings() }; confirmReset = false }) {
                        Text(stringResource(R.string.ok))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.cancel)) }
                },
                text = { Text(stringResource(R.string.reset_confirm)) },
            )
        }

        if (noMatch) {
            AlertDialog(
                onDismissRequest = { noMatch = false },
                confirmButton = {
                    TextButton(onClick = { noMatch = false }) { Text(stringResource(R.string.ok)) }
                },
                text = { Text(stringResource(R.string.ai_no_match)) },
            )
        }

        moveTarget?.let { pkg ->
            MoveSheet(
                folders = launcher.allFolders(locale),
                theme = home.theme,
                onPick = { key -> mutate { it.moveApp(pkg, key) }; moveTarget = null },
                onHide = { mutate { it.setHidden(pkg, true) }; moveTarget = null },
                onDismiss = { moveTarget = null },
            )
        }
    }
}
