package com.whustafree.mnumaster

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uniffi.mnumaster_core.AppInfo
import uniffi.mnumaster_core.GlassThemeView
import uniffi.mnumaster_core.Launcher
import uniffi.mnumaster_core.SettingsView

/** Panel izquierdo estilo "Tu Feed", pero con las apps que elija el usuario. */
@Composable
internal fun LeftPanelSheet(
    packages: List<String>,
    labels: Map<String, String>,
    theme: GlassThemeView?,
    onLaunch: (String) -> Unit,
    onConfigure: () -> Unit,
    onDismiss: () -> Unit,
) {
    val text = GlassPalette.text(theme)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.CenterStart,
    ) {
        GlassBox(
            theme = theme,
            radius = 30.dp,
            tintOverride = GlassPalette.sheetTint(theme),
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.88f)
                .clickable(enabled = false) {}
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 12.dp, horizontal = 8.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.left_panel_title), color = text, fontSize = 22.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onConfigure(); onDismiss() }) {
                        Text(stringResource(R.string.settings), color = text)
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (packages.isEmpty()) {
                    Text(stringResource(R.string.left_panel_empty), color = text.copy(alpha = 0.8f), fontSize = 14.sp)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { onConfigure(); onDismiss() }) {
                        Text(stringResource(R.string.configure_left_panel))
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(packages, key = { it }) { pkg ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onLaunch(pkg) }
                                    .background(Color(0x22000000), RoundedCornerShape(20.dp))
                                    .border(1.dp, GlassPalette.border(theme), RoundedCornerShape(20.dp))
                                    .padding(12.dp),
                            ) {
                                AppIcon(pkg, Modifier.size(56.dp))
                                Spacer(Modifier.size(14.dp))
                                Text(
                                    labels[pkg] ?: pkg,
                                    color = text,
                                    fontSize = 17.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text("›", color = text, fontSize = 26.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Configuración del panel izquierdo: elige cualquier app instalada y modo de apertura. */
@Composable
internal fun LeftPanelSetupSheet(
    launcher: Launcher,
    labels: Map<String, String>,
    settings: SettingsView,
    theme: GlassThemeView?,
    onApply: (List<String>, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var apps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { launcher.visibleApps() }
    }
    val selected = remember { mutableStateListOf<String>().apply { addAll(settings.leftPanelApps) } }
    var direct by remember(settings.leftPanelDirect) { mutableStateOf(settings.leftPanelDirect) }
    val text = GlassPalette.text(theme)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        GlassBox(
            theme = theme,
            radius = 30.dp,
            tintOverride = GlassPalette.sheetTint(theme),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .padding(top = 100.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(stringResource(R.string.configure_left_panel), color = text, fontSize = 22.sp)
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { direct = !direct }
                        .padding(vertical = 6.dp),
                ) {
                    Text(
                        stringResource(R.string.left_panel_direct),
                        color = text,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = direct, onCheckedChange = { direct = it })
                }
                Text(stringResource(R.string.left_panel_hint), color = text.copy(alpha = 0.7f), fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.height(420.dp)) {
                    items(apps, key = { it.packageName }) { app ->
                        val checked = selected.contains(app.packageName)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selected.remove(app.packageName) else selected.add(app.packageName)
                                }
                                .padding(vertical = 6.dp),
                        ) {
                            AppIcon(app.packageName, Modifier.size(36.dp))
                            Spacer(Modifier.size(10.dp))
                            Text(
                                labels[app.packageName] ?: app.label,
                                color = text,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = checked,
                                onCheckedChange = {
                                    if (it) selected.add(app.packageName) else selected.remove(app.packageName)
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { onApply(selected.toList(), direct); onDismiss() }) {
                        Text(stringResource(R.string.save))
                    }
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                }
            }
        }
    }
}
