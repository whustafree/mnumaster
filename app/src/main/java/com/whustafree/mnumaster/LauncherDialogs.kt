package com.whustafree.mnumaster

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uniffi.mnumaster_core.AppInfo
import uniffi.mnumaster_core.FolderView
import uniffi.mnumaster_core.GlassThemeView
import uniffi.mnumaster_core.Launcher
import uniffi.mnumaster_core.ProposalView

@Composable
internal fun FolderSheet(
    folder: FolderView,
    theme: GlassThemeView?,
    labels: Map<String, String>,
    onAppClick: (String) -> Unit,
    onAppLongClick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        GlassBox(
            theme = theme,
            radius = 32.dp,
            blurRadius = 30f,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 120.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(folder.name, color = GlassPalette.text(theme), fontSize = 24.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${folder.packages.size} apps · mantén pulsada una app para moverla u ocultarla",
                    color = GlassPalette.text(theme).copy(alpha = 0.75f),
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(16.dp))
                LazyVerticalGrid(columns = GridCells.Fixed(4)) {
                    items(folder.packages, key = { it }) { pkg ->
                        AppTile(
                            packageName = pkg,
                            label = labels[pkg] ?: pkg,
                            color = GlassPalette.text(theme),
                            onClick = { onAppClick(pkg) },
                            onLongClick = { onAppLongClick(pkg) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DrawerSheet(
    launcher: Launcher,
    theme: GlassThemeView?,
    version: Int,
    proposal: ProposalView?,
    labels: Map<String, String>,
    onDismiss: () -> Unit,
    onAsk: (String) -> Unit,
    onAccept: (ProposalView) -> Unit,
    onReject: (ProposalView) -> Unit,
    onAppLongClick: (String) -> Unit,
    onThemes: () -> Unit,
    onHidden: () -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var apps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var folderKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(query, version, folderKey) {
        apps = withContext(Dispatchers.IO) {
            val all = if (query.isBlank()) launcher.visibleApps() else launcher.searchApps(query, 300u)
            if (folderKey == null) all else {
                val inFolder = launcher.listFolders().firstOrNull { it.key == folderKey }?.packages?.toSet().orEmpty()
                all.filter { it.packageName in inFolder }
            }
        }
    }

    GlassBox(
        theme = theme,
        radius = 0.dp,
        blurRadius = 28f,
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, dragAmount ->
                    if (dragAmount > 22f) {
                        change.consume()
                        onDismiss()
                    }
                }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { onAsk(query) }) {
                    Text("IA", color = GlassPalette.text(theme))
                }
                TextButton(onClick = onThemes) {
                    Text("🎨", color = GlassPalette.text(theme))
                }
                TextButton(onClick = onHidden) {
                    Text("👁", color = GlassPalette.text(theme))
                }
            }
            if (proposal != null) {
                ProposalBanner(
                    proposal = proposal,
                    labels = labels,
                    theme = theme,
                    onAccept = { onAccept(proposal) },
                    onReject = { onReject(proposal) },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip("Todas", folderKey == null) { folderKey = null }
                launcher.allFolders().take(5).forEach { folder ->
                    FilterChip(folder.name, folderKey == folder.key) { folderKey = folder.key }
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyVerticalGrid(columns = GridCells.Fixed(4)) {
                items(apps, key = { it.packageName }) { app ->
                    AppTile(
                        packageName = app.packageName,
                        label = app.label,
                        color = GlassPalette.text(theme),
                        onClick = {
                            context.packageManager.getLaunchIntentForPackage(app.packageName)
                                ?.let { context.startActivity(it) }
                        },
                        onLongClick = { onAppLongClick(app.packageName) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        color = if (selected) Color.White else Color.White.copy(alpha = 0.65f),
        fontSize = 12.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Color(0x55FFFFFF) else Color(0x22000000))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

@Composable
private fun ProposalBanner(
    proposal: ProposalView,
    labels: Map<String, String>,
    theme: GlassThemeView?,
    onAccept: () -> Unit,
    onReject: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(GlassPalette.tint(theme))
            .border(1.dp, GlassPalette.border(theme), RoundedCornerShape(18.dp))
            .padding(14.dp),
    ) {
        Text(stringResource(R.string.ai_title), color = GlassPalette.text(theme), fontSize = 15.sp)
        Text(proposal.explanation, color = GlassPalette.text(theme), fontSize = 13.sp)
        Row {
            TextButton(onClick = onAccept) { Text(stringResource(R.string.accept), color = GlassPalette.text(theme)) }
            TextButton(onClick = onReject) { Text(stringResource(R.string.reject), color = GlassPalette.text(theme)) }
        }
    }
}

@Composable
internal fun AppTile(
    packageName: String,
    label: String,
    color: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
    ) {
        AppIcon(packageName, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            color = color,
            fontSize = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun MoveSheet(
    folders: List<FolderView>,
    theme: GlassThemeView?,
    onPick: (String) -> Unit,
    onHide: () -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        GlassBox(
            theme = theme,
            radius = 28.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .padding(top = 220.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(stringResource(R.string.move_to), color = GlassPalette.text(theme), fontSize = 20.sp)
                Spacer(Modifier.height(8.dp))
                LazyColumn {
                    items(folders) { folder ->
                        Text(
                            folder.name,
                            color = GlassPalette.text(theme),
                            fontSize = 16.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(folder.key) }
                                .padding(vertical = 12.dp),
                        )
                    }
                }
                TextButton(onClick = onHide) {
                    Text(stringResource(R.string.hide_app), color = GlassPalette.text(theme))
                }
            }
        }
    }
}

private val TINT_PRESETS = listOf(0xFF1A1F3B, 0xFF3B1A2F, 0xFF0F3B2E, 0xFF1A2F3B, 0xFFFFFFFF, 0xFF000000)

@Composable
internal fun ThemesSheet(
    launcher: Launcher,
    theme: GlassThemeView?,
    version: Int,
    onApply: (ULong) -> Unit,
    onSave: (String, UInt, Float, UInt, UInt) -> Unit,
    onDismiss: () -> Unit,
) {
    var themes by remember { mutableStateOf<List<GlassThemeView>>(emptyList()) }
    LaunchedEffect(version) {
        themes = withContext(Dispatchers.IO) { launcher.listThemes() }
    }
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var opacity by remember { mutableFloatStateOf(0.7f) }
    var tint by remember { mutableStateOf(TINT_PRESETS[0]) }
    var textWhite by remember { mutableStateOf(true) }
    val text = if (textWhite) 0xFFFFFFFFu else 0xFF000000u
    val check = launcher.checkContrast(text, tint.toUInt(), opacity)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        GlassBox(
            theme = theme,
            radius = 28.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .padding(top = 180.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(stringResource(R.string.themes_button), color = GlassPalette.text(theme), fontSize = 20.sp)
                Spacer(Modifier.height(10.dp))
                if (!creating) {
                    themes.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onApply(item.id) }
                                .padding(vertical = 10.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(item.tintArgb.toInt()).copy(alpha = item.opacity)),
                            )
                            Spacer(Modifier.size(10.dp))
                            Text(
                                item.name + if (item.active) "  ✓" else "",
                                color = GlassPalette.text(theme),
                            )
                        }
                    }
                    TextButton(onClick = { creating = true }) {
                        Text(stringResource(R.string.new_theme), color = GlassPalette.text(theme))
                    }
                } else {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.theme_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(stringResource(R.string.theme_opacity), color = GlassPalette.text(theme))
                    Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.2f..1f)
                    Text(stringResource(R.string.theme_tint), color = GlassPalette.text(theme))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TINT_PRESETS.forEach { preset ->
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(preset.toInt()))
                                    .clickable { tint = preset },
                            )
                        }
                    }
                    Text(stringResource(R.string.theme_text), color = GlassPalette.text(theme))
                    Row {
                        TextButton(onClick = { textWhite = true }) { Text(stringResource(R.string.text_white), color = GlassPalette.text(theme)) }
                        TextButton(onClick = { textWhite = false }) { Text(stringResource(R.string.text_black), color = GlassPalette.text(theme)) }
                    }
                    Text(
                        if (check.passes) stringResource(R.string.contrast_ok) else stringResource(R.string.contrast_warning),
                        color = GlassPalette.text(theme),
                        fontSize = 12.sp,
                    )
                    Button(onClick = {
                        if (name.isNotBlank()) {
                            onSave(name, tint.toUInt(), opacity, 0x66FFFFFFu, if (check.passes) text else check.suggestedTextArgb)
                            creating = false
                            name = ""
                        }
                    }) { Text(stringResource(R.string.save)) }
                }
            }
        }
    }
}

@Composable
internal fun HiddenSheet(
    launcher: Launcher,
    version: Int,
    onUnhide: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var hidden by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    LaunchedEffect(version) {
        hidden = withContext(Dispatchers.IO) { launcher.hiddenApps() }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        GlassBox(
            theme = null,
            radius = 28.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .padding(top = 240.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(stringResource(R.string.hidden_apps), color = Color.White, fontSize = 20.sp)
                if (hidden.isEmpty()) Text(stringResource(R.string.empty_hidden), color = Color.White)
                hidden.forEach { app ->
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(app.label, color = Color.White, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onUnhide(app.packageName) }) {
                            Text(stringResource(R.string.unhide), color = Color.White)
                        }
                    }
                }
            }
        }
    }
}
