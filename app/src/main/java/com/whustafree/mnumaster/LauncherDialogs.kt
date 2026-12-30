package com.whustafree.mnumaster

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uniffi.mnumaster_core.AppInfo
import uniffi.mnumaster_core.FolderView
import uniffi.mnumaster_core.GlassThemeView
import uniffi.mnumaster_core.Launcher
import uniffi.mnumaster_core.ProposalView
import androidx.compose.runtime.rememberCoroutineScope

@Composable
internal fun AlertDialogText(text: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.accept)) } },
        text = { Text(text) },
    )
}

@Composable
internal fun ProposalDialog(
    proposal: ProposalView,
    labels: Map<String, String>,
    onAccept: () -> Unit,
    onReject: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onReject,
        title = { Text(stringResource(R.string.ai_title)) },
        text = {
            Column {
                Text(proposal.explanation)
                Spacer(Modifier.height(8.dp))
                proposal.packages.take(12).forEach { pkg ->
                    Text("• ${labels[pkg] ?: pkg}", fontSize = 13.sp)
                }
            }
        },
        confirmButton = { Button(onClick = onAccept) { Text(stringResource(R.string.accept)) } },
        dismissButton = { TextButton(onClick = onReject) { Text(stringResource(R.string.reject)) } },
    )
}

@Composable
internal fun MoveDialog(
    folders: List<FolderView>,
    onPick: (String) -> Unit,
    onHide: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.move_to)) },
        text = {
            Column {
                folders.forEach { folder ->
                    Text(
                        text = folder.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(folder.key) }
                            .padding(vertical = 10.dp),
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onHide) { Text(stringResource(R.string.hide_app)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
internal fun AppsDrawerDialog(
    launcher: Launcher,
    theme: GlassThemeView?,
    version: Int,
    onDismiss: () -> Unit,
    onHide: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var apps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }

    androidx.compose.runtime.LaunchedEffect(query, version) {
        apps = withContext(Dispatchers.IO) {
            if (query.isBlank()) launcher.visibleApps() else launcher.searchApps(query, 300u)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassSurface(theme) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.drawer_title), color = theme.textColor(), fontSize = 18.sp)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(apps, key = { it.packageName }) { app ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    context.packageManager.getLaunchIntentForPackage(app.packageName)
                                        ?.let { context.startActivity(it) }
                                }
                                .padding(vertical = 8.dp),
                        ) {
                            Text(app.label, color = theme.textColor(), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            TextButton(onClick = { onHide(app.packageName) }) {
                                Text(stringResource(R.string.hide_app), color = theme.textColor())
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HiddenAppsDialog(
    launcher: Launcher,
    version: Int,
    onUnhide: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var hidden by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    androidx.compose.runtime.LaunchedEffect(version) {
        hidden = withContext(Dispatchers.IO) { launcher.hiddenApps() }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.hidden_apps)) },
        text = {
            if (hidden.isEmpty()) {
                Text(stringResource(R.string.empty_hidden))
            } else {
                Column {
                    hidden.forEach { app ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(app.label, modifier = Modifier.weight(1f))
                            TextButton(onClick = { onUnhide(app.packageName) }) {
                                Text(stringResource(R.string.unhide))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private val TINT_PRESETS = listOf(0xFF1A1F3B, 0xFF3B1A2F, 0xFF0F3B2E, 0xFF1A2F3B, 0xFFFFFFFF, 0xFF000000)

@Composable
internal fun ThemesDialog(
    launcher: Launcher,
    version: Int,
    onApply: (ULong) -> Unit,
    onSave: (String, UInt, Float, UInt, UInt) -> Unit,
    onDismiss: () -> Unit,
) {
    var themes by remember { mutableStateOf<List<GlassThemeView>>(emptyList()) }
    androidx.compose.runtime.LaunchedEffect(version) {
        themes = withContext(Dispatchers.IO) { launcher.listThemes() }
    }
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var opacity by remember { mutableFloatStateOf(0.7f) }
    var tint by remember { mutableStateOf(TINT_PRESETS[0]) }
    var textWhite by remember { mutableStateOf(true) }
    var nameError by remember { mutableStateOf(false) }

    val text = if (textWhite) 0xFFFFFFFFu else 0xFF000000u
    val check = launcher.checkContrast(text, tint.toUInt(), opacity)
    val suggestedWhite = check.suggestedTextArgb == 0xFFFFFFFFu

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.themes_button)) },
        text = {
            Column {
                if (!creating) {
                    themes.forEach { theme ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onApply(theme.id) }
                                .padding(vertical = 8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(theme.tintArgb.toInt()).copy(alpha = theme.opacity)),
                            )
                            Spacer(Modifier.size(10.dp))
                            Text(theme.name + if (theme.active) "  ✓" else "")
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; nameError = false },
                        label = { Text(stringResource(R.string.theme_name)) },
                        isError = nameError,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(stringResource(R.string.theme_opacity))
                    Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.2f..1f)
                    Text(stringResource(R.string.theme_tint))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TINT_PRESETS.forEach { preset ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(preset.toInt()))
                                    .clickable { tint = preset },
                            )
                        }
                    }
                    Text(stringResource(R.string.theme_text))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { textWhite = true }) { Text(stringResource(R.string.text_white)) }
                        TextButton(onClick = { textWhite = false }) { Text(stringResource(R.string.text_black)) }
                    }
                    Text(
                        text = if (check.passes) stringResource(R.string.contrast_ok) else stringResource(R.string.contrast_warning),
                        fontSize = 12.sp,
                    )
                    if (!check.passes) {
                        TextButton(onClick = { textWhite = suggestedWhite }) {
                            Text(if (suggestedWhite) stringResource(R.string.text_white) else stringResource(R.string.text_black))
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (creating) {
                Button(onClick = {
                    if (name.isBlank()) {
                        nameError = true
                    } else {
                        val finalText = if (check.passes) text else check.suggestedTextArgb
                        onSave(name, tint.toUInt(), opacity, 0x66FFFFFFu, finalText)
                        creating = false
                        name = ""
                    }
                }) { Text(stringResource(R.string.save)) }
            } else {
                Button(onClick = { creating = true }) { Text(stringResource(R.string.new_theme)) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private fun GlassThemeView?.textColor(): Color =
    this?.let { Color(it.textArgb.toInt()) } ?: Color.White

@Composable
private fun GlassSurface(theme: GlassThemeView?, content: @Composable () -> Unit) {
    val tint = theme?.let { Color(it.tintArgb.toInt()).copy(alpha = it.opacity) } ?: Color(0xAA000000)
    val border = theme?.let { Color(it.borderArgb.toInt()) } ?: Color(0x88FFFFFF)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(tint)
            .border(1.dp, border, RoundedCornerShape(28.dp)),
    ) {
        content()
    }
}
