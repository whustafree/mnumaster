package com.whustafree.mnumaster

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uniffi.mnumaster_core.AppInfo
import uniffi.mnumaster_core.FolderCustomView
import uniffi.mnumaster_core.FolderView
import uniffi.mnumaster_core.GlassThemeView
import uniffi.mnumaster_core.Launcher
import uniffi.mnumaster_core.ProposalView
import uniffi.mnumaster_core.SettingsView
import uniffi.mnumaster_core.StickerView
import uniffi.mnumaster_core.WidgetView
import java.io.File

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
    val allFolders: List<FolderView> = emptyList(),
    val labels: Map<String, String> = emptyMap(),
    val theme: GlassThemeView? = null,
    val settings: SettingsView = SettingsView(
        showClock = true, clockSmall = false, showFavorites = true, showSearchBar = true,
        showFolderLabels = true, folderColumns = 3u, glassBlur = true, drawerList = false,
        hiddenCategories = emptyList(), weatherCity = "", drawerSide = false,
        leftPanelApps = emptyList(), leftPanelDirect = false, favorites = emptyList(),
        pages = listOf("home", "apps", "search", "news"), defaultPage = "home",
        ambientTheme = false, notificationBadges = false, privatePin = "",
        gestures = emptyMap(), pageTransition = "slide", grayscale = false,
        landscapeLayout = false, infiniteScroll = false, fontChoice = "system", fontScale = 1f,
        weatherDetails = false, searchEngines = emptyList(), newsFeeds = emptyList(),
        stickers = emptyList(), widgets = emptyList(), widgetStackCover = false,
        folderCustom = emptyMap(),
    ),
    val weatherDetails: WeatherDetails? = null,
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

private enum class Panel {
    NONE, MENU, CUSTOMIZE, SETTINGS, CATEGORIES, THEMES, HIDDEN, LEFT_SETUP,
    FAVORITES, PAGES, GESTURES, FONT, FOLDER_CUSTOM, SECURITY, BACKUP, MORE,
}

@Composable
private fun LauncherApp(initialAction: String?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val freshInstall = remember { !File(context.filesDir, "mnumaster.db").exists() }
    val launcher = remember { StateStore.open(context) }
    val locale = remember { currentLocaleTag(context) }
    val active = remember { java.util.concurrent.atomic.AtomicBoolean(true) }
    DisposableEffect(launcher) {
        active.set(true)
        onDispose { active.set(false); launcher.close() }
    }

    var version by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        suspend fun sync() = withContext(Dispatchers.IO) {
            if (!active.get()) return@withContext
            val installed = loadLauncherApps(context.packageManager)
            val summary = launcher.syncApps(installed)
            if (freshInstall && launcher.settings().favorites.isEmpty()) {
                val hints = listOf(
                    "com.android.dialer", "com.google.android.dialer", "com.android.messaging",
                    "com.google.android.apps.messaging", "com.android.camera2",
                    "com.google.android.GoogleCamera", "com.android.chrome",
                    "com.google.android.apps.photos", "com.whatsapp",
                )
                val chosen = hints.filter { h -> installed.any { it.packageName == h } }
                    .ifEmpty { installed.take(4).map { it.packageName } }.take(4)
                runCatching { launcher.setFavorites(chosen) }
            }
            if (summary.added > 0u || summary.removed > 0u || freshInstall) StateStore.save(context, launcher)
        }
        sync()
        version++
        AppChangeNotifier.changes.collect {
            sync()
            version++
        }
    }

    val home by produceState(initialValue = HomeState(), version) {
        value = withContext(Dispatchers.IO) {
            if (!active.get()) return@withContext HomeState()
            HomeState(
                folders = launcher.listFolders(locale),
                allFolders = launcher.allFolders(locale),
                labels = launcher.visibleApps().associate { it.packageName to it.label },
                theme = launcher.activeTheme(),
                settings = launcher.settings(),
                weatherDetails = WeatherRepository.load(launcher.settings().weatherCity),
            )
        }
    }

    fun mutate(block: (Launcher) -> Unit) {
        scope.launch {
            withContext(Dispatchers.IO) {
                if (!active.get()) return@withContext
                block(launcher)
                StateStore.save(context, launcher)
            }
            if (active.get()) version++
        }
    }

    val launchApp: (String) -> Unit = { pkg ->
        context.packageManager.getLaunchIntentForPackage(pkg)?.let { context.startActivity(it) }
    }

    val drawerListState = remember { androidx.compose.foundation.lazy.LazyListState() }
    var currentPage by remember { mutableStateOf("home") }
    LaunchedEffect(home.settings.defaultPage, home.settings.pages) {
        if (home.settings.pages.isNotEmpty() && !home.settings.pages.contains(currentPage)) {
            currentPage = home.settings.defaultPage
        }
    }
    var pageInitialized by remember { mutableStateOf(false) }
    LaunchedEffect(home.settings.defaultPage) {
        if (!pageInitialized && currentPage == "home" && home.settings.defaultPage != "home") {
            currentPage = home.settings.defaultPage
            pageInitialized = true
        }
    }

    var openFolder by remember { mutableStateOf<FolderView?>(null) }
    var folderOptions by remember { mutableStateOf<FolderView?>(null) }
    var customFolder by remember { mutableStateOf<FolderView?>(null) }
    var leftPanel by remember { mutableStateOf(false) }
    var appOptions by remember { mutableStateOf<String?>(null) }
    var moveTarget by remember { mutableStateOf<String?>(null) }
    var proposal by remember { mutableStateOf<ProposalView?>(null) }
    var weatherSheet by remember { mutableStateOf(false) }
    var aiNano by remember { mutableStateOf(false) }
    var pinUnlocked by remember { mutableStateOf(false) }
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
    var toast by remember { mutableStateOf<String?>(null) }
    val nothingToPaste = stringResource(R.string.nothing_to_paste)

    AmbientWallpaperEffect(enabled = home.settings.ambientTheme) { tint, opacity, border, text ->
        mutate { it.upsertTheme("Ambient", tint, opacity, border, text) }
    }
    LaunchedEffect(panel) {
        if (panel == Panel.SETTINGS) aiNano = withContext(Dispatchers.IO) { OnDeviceAi.available() }
    }
    LaunchedEffect(toast) {
        if (toast != null) { kotlinx.coroutines.delay(2500); toast = null }
    }

    fun open(p: Panel) {
        currentPage = "home"
        leftPanel = false
        panel = p
    }

    fun switchPage(delta: Int) {
        val pages = home.settings.pages
        if (pages.size < 2) return
        val idx = pages.indexOf(currentPage).takeIf { it >= 0 } ?: 0
        val next = idx + delta
        currentPage = when {
            next in pages.indices -> pages[next]
            home.settings.infiniteScroll -> pages[(next + pages.size) % pages.size]
            else -> pages[if (delta > 0) pages.lastIndex else 0]
        }
    }

    fun runGesture(key: String) {
        val default = when (key) {
            "swipe_up" -> "drawer"
            "swipe_right" -> "left_panel"
            else -> "none"
        }
        when (home.settings.gestures[key] ?: default) {
            "drawer" -> currentPage = "apps"
            "left_panel" -> leftPanel = true
            "search" -> currentPage = "search"
            "settings" -> panel = Panel.SETTINGS
            "notifications" -> runCatching {
                context.getSystemService("statusbar")?.let { svc ->
                    svc.javaClass.getMethod("expandNotificationsPanel").invoke(svc)
                }
            }
            else -> Unit
        }
    }

    val fontFamily = when (home.settings.fontChoice) {
        "serif" -> FontFamily.Serif
        "sans" -> FontFamily.SansSerif
        "monospace" -> FontFamily.Monospace
        else -> FontFamily.Default
    }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val effectiveColumns = if (landscape && home.settings.landscapeLayout) 4u else home.settings.folderColumns
    val effectiveSettings = home.settings.copy(folderColumns = effectiveColumns)

    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.material3.LocalTextStyle provides androidx.compose.ui.text.TextStyle(fontFamily = fontFamily),
    ) {
    Box(
        Modifier
            .fillMaxSize()
            .then(
                if (home.settings.grayscale) Modifier.graphicsLayer {
                    colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                } else Modifier,
            ),
    ) {
        // Transición configurable entre páginas modulares
        AnimatedContent(
            targetState = currentPage,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                when (home.settings.pageTransition) {
                    "fade" -> fadeIn() togetherWith fadeOut()
                    "zoom" -> (scaleIn(initialScale = 0.94f) + fadeIn()) togetherWith (scaleOut(targetScale = 1.04f) + fadeOut())
                    "none" -> fadeIn() togetherWith fadeOut()
                    else -> slideInHorizontally { it / 6 } + fadeIn() togetherWith slideOutHorizontally { -it / 6 } + fadeOut()
                }
            },
            label = "page",
        ) { page ->
            when (page) {
                "apps" -> DrawerSheet(
                    launcher = launcher,
                    folders = home.folders,
                    allFolders = home.allFolders,
                    theme = home.theme,
                    version = version,
                    proposal = proposal,
                    labels = home.labels,
                    onDismiss = { currentPage = "home" },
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
                    onAccept = { p -> mutate { it.acceptProposal(p.id) }; proposal = null },
                    onReject = { p ->
                        scope.launch { withContext(Dispatchers.IO) { launcher.rejectProposal(p.id) } }
                        proposal = null
                    },
                    onAppLongClick = { pkg -> appOptions = pkg },
                    onMenu = { panel = Panel.MENU },
                    listMode = home.settings.drawerList,
                    sideMode = home.settings.drawerSide,
                    listState = drawerListState,
                )
                "search" -> SearchPage(
                    launcher = launcher,
                    settings = home.settings,
                    theme = home.theme,
                    labels = home.labels,
                    onLaunch = launchApp,
                    onAppLongClick = { pkg -> appOptions = pkg },
                    onDismiss = { currentPage = "home" },
                )
                "news" -> NewsPage(
                    launcher = launcher,
                    feeds = home.settings.newsFeeds,
                    theme = home.theme,
                    onAddFeed = { url -> mutate { it.addNewsFeed(url) } },
                    onRemoveFeed = { url -> mutate { it.removeNewsFeed(url) } },
                    onImportFeeds = { urls -> mutate { core -> urls.forEach { core.addNewsFeed(it) } } },
                )
                "widgets" -> WidgetHostPage(
                    widgets = home.settings.widgets,
                    theme = home.theme,
                    stackCover = home.settings.widgetStackCover,
                    onApply = { list -> mutate { it.setWidgets(list) } },
                    onDismiss = { currentPage = "home" },
                )
                else -> HomeScreen(
                    folders = home.folders,
                    theme = home.theme,
                    settings = effectiveSettings,
                    onOpenFolder = { openFolder = it },
                    onFolderOptions = { folderOptions = it },
                    onOpenDrawer = { currentPage = "apps" },
                    onOpenLeftPanel = { leftPanel = true },
                    onOpenMenu = { panel = Panel.MENU },
                    onNextPage = { switchPage(1) },
                    onPrevPage = { switchPage(-1) },
                    onLaunchApp = launchApp,
                    onEditFavorites = { panel = Panel.FAVORITES },
                    onWeatherClick = { weatherSheet = true },
                    onGesture = { runGesture(it) },
                    badges = if (home.settings.notificationBadges) NotificationBadges.counts.toMap() else emptyMap(),
                    weather = home.weatherDetails?.temperature,
                )
            }
        }

        // Pegatinas sobre la pantalla principal
        if (currentPage == "home" && home.settings.stickers.isNotEmpty()) {
            StickerOverlay(
                stickers = home.settings.stickers,
                onUpdate = { list -> mutate { it.setStickers(list) } },
            )
        }

        // Navegación entre páginas activas (barra inferior flotante)
        if (home.settings.pages.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0x55000000))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                home.settings.pages.forEach { page ->
                    Text(
                        stringResource(pageLabel(page)),
                        color = if (currentPage == page) Color.White else Color.White.copy(alpha = 0.55f),
                        fontSize = 10.sp,
                        modifier = Modifier
                            .clickable { currentPage = page }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }

        openFolder?.let { folder ->
            val current = home.folders.firstOrNull { it.key == folder.key } ?: folder
            DraggableFolderSheet(
                folder = current,
                allFolders = home.allFolders,
                theme = home.theme,
                labels = home.labels,
                onLaunch = launchApp,
                onMove = { pkg, key -> mutate { it.moveApp(pkg, key) } },
                onOptions = { pkg -> openFolder = null; appOptions = pkg },
                onDismiss = { openFolder = null },
            )
        }

        folderOptions?.let { folder ->
            FolderOptionsSheet(
                folder = folder,
                theme = home.theme,
                onRename = { newName -> mutate { core -> core.renameFolder(folder.key, newName) } },
                onHide = { mutate { it.setCategoryHidden(folder.key, true) } },
                onCustomize = { customFolder = folder; folderOptions = null },
                onDismiss = { folderOptions = null },
            )
        }

        customFolder?.let { folder ->
            FolderCustomSheet(
                launcher = launcher,
                folder = folder,
                settings = home.settings,
                theme = home.theme,
                onApply = { custom -> mutate { it.setFolderCustom(folder.key, custom) } },
                onClear = { mutate { it.clearFolderCustom(folder.key) } },
                onDismiss = { customFolder = null },
            )
        }

        appOptions?.let { pkg ->
            AppOptionsSheet(
                packageName = pkg,
                label = home.labels[pkg] ?: pkg,
                theme = home.theme,
                previews = NotificationBadges.previews[pkg].orEmpty(),
                onOpen = { launchApp(pkg); appOptions = null },
                onMove = { appOptions = null; moveTarget = pkg },
                onHide = { mutate { it.setHidden(pkg, true) }; appOptions = null },
                onDismiss = { appOptions = null },
            )
        }

        if (leftPanel) {
            LeftPanelSheet(
                packages = home.settings.leftPanelApps,
                labels = home.labels,
                theme = home.theme,
                onLaunch = { pkg -> launchApp(pkg); leftPanel = false },
                onConfigure = { open(Panel.LEFT_SETUP) },
                onDismiss = { leftPanel = false },
            )
        }

        when (panel) {
            Panel.MENU -> HomeMenuSheet(
                theme = home.theme,
                onDismiss = { panel = Panel.NONE },
                onCustomize = { panel = Panel.CUSTOMIZE },
                onSettings = { panel = Panel.SETTINGS },
                onThemes = { panel = Panel.THEMES },
                onDrawer = { currentPage = "apps"; panel = Panel.NONE },
                onHidden = { panel = Panel.HIDDEN },
                onLeftPanel = { panel = Panel.LEFT_SETUP },
                onMore = { panel = Panel.MORE },
            )
            Panel.MORE -> MoreFeaturesSheet(
                settings = home.settings,
                theme = home.theme,
                onToggle = { key, value -> mutate { it.setSetting(key, value) } },
                onFavorites = { panel = Panel.FAVORITES },
                onPages = { panel = Panel.PAGES },
                onGestures = { panel = Panel.GESTURES },
                onFont = { panel = Panel.FONT },
                onFolderCustom = { panel = Panel.FOLDER_CUSTOM },
                onSecurity = { panel = Panel.SECURITY },
                onBackup = { panel = Panel.BACKUP },
                onSticker = {
                    val sticker = pasteClipboard(context, home.settings.stickers)
                    if (sticker != null) mutate { it.setStickers(home.settings.stickers + sticker) }
                    else toast = nothingToPaste
                },
                onNotificationsAccess = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                },
                onDismiss = { panel = Panel.NONE },
            )
            Panel.FAVORITES -> FavoritesSetupSheet(
                launcher = launcher,
                settings = home.settings,
                labels = home.labels,
                theme = home.theme,
                onApply = { list -> mutate { it.setFavorites(list) } },
                onDismiss = { panel = Panel.NONE },
            )
            Panel.PAGES -> PageManagerSheet(
                settings = home.settings,
                theme = home.theme,
                onApply = { pages, defaultPage, transition ->
                    mutate {
                        it.setPages(pages)
                        it.setDefaultPage(defaultPage)
                        it.setPageTransition(transition)
                    }
                },
                onDismiss = { panel = Panel.NONE },
            )
            Panel.GESTURES -> GesturesSheet(
                settings = home.settings,
                theme = home.theme,
                onSetGesture = { key, action -> mutate { it.setGesture(key, action) } },
                onDismiss = { panel = Panel.NONE },
            )
            Panel.FONT -> FontSheet(
                settings = home.settings,
                theme = home.theme,
                onApply = { font, scale -> mutate { it.setFont(font); it.setFontScale(scale) } },
                onDismiss = { panel = Panel.NONE },
            )
            Panel.FOLDER_CUSTOM -> FolderCustomSheet(
                launcher = launcher,
                folder = customFolder ?: home.folders.firstOrNull() ?: return@Box,
                settings = home.settings,
                theme = home.theme,
                onApply = { custom -> mutate { it.setFolderCustom(customFolder?.key ?: home.folders.first().key, custom) } },
                onClear = { mutate { it.clearFolderCustom(customFolder?.key ?: home.folders.first().key) } },
                onDismiss = { panel = Panel.NONE },
            )
            Panel.SECURITY -> SecuritySetupSheet(
                launcher = launcher,
                theme = home.theme,
                onDismiss = { panel = Panel.NONE },
            )
            Panel.BACKUP -> BackupSheet(
                launcher = launcher,
                theme = home.theme,
                onRestored = { version++ },
                onDismiss = { panel = Panel.NONE },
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
                onHidden = {
                    if (launcher.hasPrivatePin() && !pinUnlocked) panel = Panel.HIDDEN
                    else panel = Panel.HIDDEN
                },
                onLeftPanel = { panel = Panel.LEFT_SETUP },
                onMore = { panel = Panel.MORE },
                onReset = { confirmReset = true },
                onWeatherCity = { city -> mutate { it.setWeatherCity(city) } },
                onDrawerStyle = { style ->
                    mutate {
                        it.setSetting("drawer_side", style == "side")
                        it.setSetting("drawer_list", style == "list")
                    }
                },
                aiStatus = stringResource(if (aiNano) R.string.ai_nano else R.string.ai_rules),
                onDismiss = { panel = Panel.NONE },
            )
            Panel.LEFT_SETUP -> LeftPanelSetupSheet(
                launcher = launcher,
                labels = home.labels,
                settings = home.settings,
                theme = home.theme,
                onApply = { packages, direct ->
                    mutate {
                        it.setLeftPanelApps(packages)
                        it.setSetting("left_panel_direct", direct)
                    }
                },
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
                ambient = { name, tint, opacity, border, text ->
                    mutate { it.applyTheme(it.upsertTheme(name, tint, opacity, border, text)) }
                },
                onDismiss = { panel = Panel.NONE },
            )
            Panel.HIDDEN -> {
                if (launcher.hasPrivatePin() && !pinUnlocked) {
                    PinGateSheet(
                        launcher = launcher,
                        theme = home.theme,
                        onUnlocked = { pinUnlocked = true },
                        onDismiss = { panel = Panel.NONE },
                    )
                } else {
                    HiddenSheet(
                        launcher = launcher,
                        version = version,
                        onUnhide = { pkg -> mutate { it.setHidden(pkg, false) } },
                        onDismiss = { panel = Panel.NONE; pinUnlocked = false },
                    )
                }
            }
            Panel.NONE -> Unit
        }

        if (weatherSheet) {
            WeatherDetailsSheet(
                city = home.settings.weatherCity,
                details = home.weatherDetails,
                theme = home.theme,
                onDismiss = { weatherSheet = false },
            )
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
                folders = home.allFolders,
                theme = home.theme,
                onPick = { key -> mutate { it.moveApp(pkg, key) }; moveTarget = null },
                onHide = { mutate { it.setHidden(pkg, true) }; moveTarget = null },
                onDismiss = { moveTarget = null },
            )
        }

        toast?.let {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xCC000000))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) { Text(it, color = Color.White, fontSize = 13.sp) }
        }
    }
    }
}

private fun pageLabel(key: String): Int = when (key) {
    "home" -> R.string.page_home
    "apps" -> R.string.drawer_title
    "search" -> R.string.search_page
    "news" -> R.string.news_page
    "widgets" -> R.string.widgets_page
    else -> R.string.page_home
}
