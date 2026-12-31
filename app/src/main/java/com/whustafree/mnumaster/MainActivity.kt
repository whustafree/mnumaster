package com.whustafree.mnumaster

import android.Manifest
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uniffi.mnumaster_core.AppInfo
import uniffi.mnumaster_core.FolderView
import uniffi.mnumaster_core.GlassThemeView
import uniffi.mnumaster_core.Launcher
import uniffi.mnumaster_core.ProposalView

class MainActivity : ComponentActivity() {
    private val requestMedia = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        if (checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) {
            requestMedia.launch(Manifest.permission.READ_MEDIA_IMAGES)
        }
        setContent {
            MaterialTheme {
                LauncherApp()
            }
        }
    }
}

internal data class HomeState(
    val folders: List<FolderView> = emptyList(),
    val labels: Map<String, String> = emptyMap(),
    val theme: GlassThemeView? = null,
)

internal fun loadLauncherApps(pm: PackageManager): List<AppInfo> {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val resolved = pm.queryIntentActivities(intent, 0)
    val result = resolved
        .map { info ->
            val app = info.activityInfo.applicationInfo
            AppInfo(
                packageName = app.packageName,
                label = info.loadLabel(pm).toString(),
                androidCategory = app.category.takeIf { it != ApplicationInfo.CATEGORY_UNDEFINED },
            )
        }
        .distinctBy { it.packageName }
    android.util.Log.d("MNU", "loadLauncherApps: resolved=${resolved.size} unique=${result.size}")
    return result
}

@Composable
private fun LauncherApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = remember { Launcher() }
    DisposableEffect(launcher) {
        onDispose { launcher.close() }
    }

    var version by remember { mutableIntStateOf(0) }
    val home by produceState(initialValue = HomeState(), version) {
        value = withContext(Dispatchers.IO) {
            if (version == 0) StateStore.load(context, launcher)
            launcher.syncApps(loadLauncherApps(context.packageManager))
            StateStore.save(context, launcher)
            HomeState(
                folders = launcher.listFolders(),
                labels = launcher.visibleApps().associate { it.packageName to it.label },
                theme = launcher.activeTheme(),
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
    var drawer by remember { mutableStateOf(false) }
    var moveTarget by remember { mutableStateOf<String?>(null) }
    var proposal by remember { mutableStateOf<ProposalView?>(null) }
    var noMatch by remember { mutableStateOf(false) }
    var showThemes by remember { mutableStateOf(false) }
    var showHidden by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        HomeScreen(
            folders = home.folders,
            theme = home.theme,
            onOpenFolder = { openFolder = it },
            onOpenDrawer = { drawer = true },
        )

        openFolder?.let { folder ->
            val current = home.folders.firstOrNull { it.key == folder.key } ?: folder
            FolderSheet(
                folder = current,
                theme = home.theme,
                labels = home.labels,
                onAppClick = { pkg ->
                    context.packageManager.getLaunchIntentForPackage(pkg)?.let { context.startActivity(it) }
                },
                onAppLongClick = { pkg -> moveTarget = pkg },
                onDismiss = { openFolder = null },
            )
        }

        if (drawer) {
            DrawerSheet(
                launcher = launcher,
                theme = home.theme,
                version = version,
                proposal = proposal,
                labels = home.labels,
                onDismiss = { drawer = false },
                onAsk = { text ->
                    if (text.isNotBlank()) {
                        scope.launch {
                            val result = withContext(Dispatchers.IO) { launcher.ask(text) }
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
                onAppLongClick = { pkg -> moveTarget = pkg },
                onThemes = { showThemes = true },
                onHidden = { showHidden = true },
            )
        }

        if (noMatch) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { noMatch = false },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = { noMatch = false }) {
                        androidx.compose.material3.Text("OK")
                    }
                },
                text = { androidx.compose.material3.Text("Prueba con un tipo de carpeta: viajes, juegos, compras…") },
            )
        }

        moveTarget?.let { pkg ->
            MoveSheet(
                folders = launcher.allFolders(),
                theme = home.theme,
                onPick = { key ->
                    mutate { it.moveApp(pkg, key) }
                    moveTarget = null
                },
                onHide = {
                    mutate { it.setHidden(pkg, true) }
                    moveTarget = null
                },
                onDismiss = { moveTarget = null },
            )
        }

        if (showThemes) {
            ThemesSheet(
                launcher = launcher,
                theme = home.theme,
                version = version,
                onApply = { id -> mutate { it.applyTheme(id) } },
                onSave = { name, tint, opacity, border, text ->
                    mutate { it.applyTheme(it.saveTheme(name, tint, opacity, border, text)) }
                },
                onDismiss = { showThemes = false },
            )
        }

        if (showHidden) {
            HiddenSheet(
                launcher = launcher,
                version = version,
                onUnhide = { pkg -> mutate { it.setHidden(pkg, false) } },
                onDismiss = { showHidden = false },
            )
        }
    }
}
