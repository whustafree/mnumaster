package com.whustafree.mnumaster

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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

/** Editor de la barra inferior: añade, quita y reordena cualquier app instalada. */
@Composable
internal fun FavoritesSetupSheet(
    launcher: Launcher,
    settings: SettingsView,
    labels: Map<String, String>,
    theme: GlassThemeView?,
    onApply: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var apps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { launcher.visibleApps() }
    }
    val selected = remember { mutableStateListOf<String>().apply { addAll(settings.favorites) } }
    var picking by remember { mutableStateOf(false) }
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
                Text(stringResource(R.string.edit_favorites), color = text, fontSize = 22.sp)
                Text(stringResource(R.string.favorites_hint), color = text.copy(alpha = 0.75f), fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))

                if (selected.isEmpty()) {
                    Text(stringResource(R.string.favorites_empty), color = text.copy(alpha = 0.8f), fontSize = 14.sp)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        selected.forEachIndexed { index, pkg ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0x22000000), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                AppIcon(pkg, Modifier.size(38.dp))
                                Spacer(Modifier.size(10.dp))
                                Text(
                                    labels[pkg] ?: apps.firstOrNull { it.packageName == pkg }?.label ?: pkg,
                                    color = text,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = {
                                    if (index > 0) {
                                        val prev = selected[index - 1]
                                        selected[index - 1] = pkg
                                        selected[index] = prev
                                    }
                                }) { Text("↑", color = text) }
                                TextButton(onClick = {
                                    if (index < selected.size - 1) {
                                        val next = selected[index + 1]
                                        selected[index + 1] = pkg
                                        selected[index] = next
                                    }
                                }) { Text("↓", color = text) }
                                TextButton(onClick = { selected.removeAt(index) }) {
                                    Text("✕", color = text)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                if (picking) {
                    Text(stringResource(R.string.choose_app), color = text, fontSize = 14.sp)
                    LazyColumn(modifier = Modifier.height(300.dp)) {
                        items(apps.filter { !selected.contains(it.packageName) }, key = { it.packageName }) { app ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (selected.size < 6) selected.add(app.packageName)
                                        picking = false
                                    }
                                    .padding(vertical = 6.dp),
                            ) {
                                AppIcon(app.packageName, Modifier.size(32.dp))
                                Spacer(Modifier.size(10.dp))
                                Text(app.label, color = text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { picking = true }, enabled = selected.size < 6) {
                            Text(stringResource(R.string.add_app), color = text)
                        }
                        Spacer(Modifier.weight(1f))
                        Button(onClick = { onApply(selected.toList()); onDismiss() }) {
                            Text(stringResource(R.string.save))
                        }
                        TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = text) }
                    }
                }
            }
        }
    }
}
