package com.whustafree.mnumaster

import android.app.WallpaperManager
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uniffi.mnumaster_core.AppInfo
import uniffi.mnumaster_core.FolderView
import uniffi.mnumaster_core.GlassThemeView
import uniffi.mnumaster_core.Launcher
import uniffi.mnumaster_core.ProposalView

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                LauncherScreen()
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

@Composable
private fun LauncherScreen() {
    val context = LocalContext.current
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
    var showApps by remember { mutableStateOf(false) }
    var showThemes by remember { mutableStateOf(false) }
    var showHidden by remember { mutableStateOf(false) }
    var moveTarget by remember { mutableStateOf<String?>(null) }
    var proposal by remember { mutableStateOf<ProposalView?>(null) }
    var aiText by remember { mutableStateOf("") }
    var aiNoMatch by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        OutlinedTextField(
            value = aiText,
            onValueChange = { aiText = it },
            placeholder = { Text(stringResource(R.string.ai_hint), color = Color.White.copy(alpha = 0.7f)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = {
                if (aiText.isNotBlank()) {
                    scope.launch {
                        val result = withContext(Dispatchers.IO) { launcher.ask(aiText) }
                        if (result == null) aiNoMatch = true else proposal = result
                    }
                }
            }) { Text(stringResource(R.string.ask), color = Color.White) }
            TextButton(onClick = { showApps = true }) { Text(stringResource(R.string.apps_button), color = Color.White) }
            TextButton(onClick = { showThemes = true }) { Text(stringResource(R.string.themes_button), color = Color.White) }
            TextButton(onClick = { showHidden = true }) { Text(stringResource(R.string.hidden_apps), color = Color.White) }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(home.folders, key = { it.key }) { folder ->
                FolderTile(
                    name = folder.name,
                    count = folder.packages.size,
                    onClick = { openFolder = folder },
                )
            }
        }
    }

    if (aiNoMatch) {
        AlertDialogText(
            text = stringResource(R.string.ai_no_match),
            onDismiss = { aiNoMatch = false },
        )
    }

    proposal?.let { p ->
        ProposalDialog(
            proposal = p,
            labels = home.labels,
            onAccept = {
                mutate { it.acceptProposal(p.id) }
                proposal = null
                aiText = ""
            },
            onReject = {
                scope.launch { withContext(Dispatchers.IO) { launcher.rejectProposal(p.id) } }
                proposal = null
            },
        )
    }

    openFolder?.let { folder ->
        val current = home.folders.firstOrNull { it.key == folder.key } ?: folder
        Dialog(onDismissRequest = { openFolder = null }) {
            GlassPanel(
                theme = home.theme,
                title = current.name,
                packages = current.packages,
                labels = home.labels,
                onAppClick = { pkg ->
                    context.packageManager.getLaunchIntentForPackage(pkg)?.let { context.startActivity(it) }
                },
                onAppLongClick = { pkg -> moveTarget = pkg },
            )
        }
    }

    moveTarget?.let { pkg ->
        MoveDialog(
            folders = launcher.allFolders(),
            onPick = { key ->
                mutate { it.moveApp(pkg, key) }
                moveTarget = null
            },
            onDismiss = { moveTarget = null },
            onHide = {
                mutate { it.setHidden(pkg, true) }
                moveTarget = null
            },
        )
    }

    if (showApps) {
        AppsDrawerDialog(
            launcher = launcher,
            theme = home.theme,
            onDismiss = { showApps = false },
            onHide = { pkg -> mutate { it.setHidden(pkg, true) } },
            version = version,
        )
    }

    if (showHidden) {
        HiddenAppsDialog(
            launcher = launcher,
            onUnhide = { pkg -> mutate { it.setHidden(pkg, false) } },
            onDismiss = { showHidden = false },
            version = version,
        )
    }

    if (showThemes) {
        ThemesDialog(
            launcher = launcher,
            onApply = { id -> mutate { it.applyTheme(id) } },
            onSave = { name, tint, opacity, border, text ->
                mutate { it.applyTheme(it.saveTheme(name, tint, opacity, border, text)) }
            },
            onDismiss = { showThemes = false },
            version = version,
        )
    }
}

@Composable
private fun FolderTile(name: String, count: Int, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0x33FFFFFF))
                .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = count.toString(), color = Color.White, fontSize = 20.sp)
        }
        Spacer(Modifier.size(6.dp))
        Text(text = name, color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun GlassPanel(
    theme: GlassThemeView?,
    title: String,
    packages: List<String>,
    labels: Map<String, String>,
    onAppClick: (String) -> Unit,
    onAppLongClick: (String) -> Unit,
) {
    val context = LocalContext.current
    val wallpaper by produceState<ImageBitmap?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                WallpaperManager.getInstance(context).drawable?.toBitmap()?.asImageBitmap()
            }.getOrNull()
        }
    }
    val shape = RoundedCornerShape(28.dp)
    val tint = theme?.let { Color(it.tintArgb.toInt()).copy(alpha = it.opacity) } ?: Color(0x55FFFFFF)
    val border = theme?.let { Color(it.borderArgb.toInt()) } ?: Color(0x88FFFFFF)
    val textColor = theme?.let { Color(it.textArgb.toInt()) } ?: Color.White

    Surface(shape = shape, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.clip(shape)) {
            wallpaper?.let {
                Image(
                    bitmap = it,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            renderEffect = RenderEffect
                                .createBlurEffect(32f, 32f, Shader.TileMode.CLAMP)
                                .asComposeRenderEffect()
                        },
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(tint)
                    .border(1.dp, border, shape),
            )
            Column(modifier = Modifier.padding(20.dp)) {
                Text(text = title, color = textColor, fontSize = 18.sp)
                Spacer(Modifier.size(12.dp))
                if (packages.isEmpty()) {
                    Text(text = stringResource(R.string.folder_empty), color = textColor)
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(packages, key = { it }) { pkg ->
                        AppCell(
                            packageName = pkg,
                            label = labels[pkg] ?: pkg,
                            textColor = textColor,
                            onClick = { onAppClick(pkg) },
                            onLongClick = { onAppLongClick(pkg) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun AppCell(
    packageName: String,
    label: String,
    textColor: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(initialValue = null, packageName) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.packageManager.getApplicationIcon(packageName).toBitmap(96, 96).asImageBitmap()
            }.getOrNull()
        }
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(4.dp),
    ) {
        icon?.let { Image(bitmap = it, contentDescription = label, modifier = Modifier.size(48.dp)) }
        Text(text = label, color = textColor, fontSize = 11.sp, textAlign = TextAlign.Center)
    }
}
