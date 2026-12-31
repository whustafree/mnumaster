package com.whustafree.mnumaster

import android.content.Intent
import androidx.core.net.toUri
import android.provider.Settings
import androidx.compose.foundation.background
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uniffi.mnumaster_core.FolderView
import uniffi.mnumaster_core.GlassThemeView
import uniffi.mnumaster_core.Launcher
import uniffi.mnumaster_core.SettingsView

@Composable
private fun SheetScaffold(
    theme: GlassThemeView?,
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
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
                .padding(top = 120.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(title, color = text, fontSize = 22.sp)
                Spacer(Modifier.height(12.dp))
                content()
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel), color = text)
                }
            }
        }
    }
}

@Composable
private fun MenuRow(label: String, color: Color, onClick: () -> Unit) {
    Text(
        text = label,
        color = color,
        fontSize = 17.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
    )
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, color: Color, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 6.dp),
    ) {
        Text(label, color = color, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Menú principal al mantener pulsado el fondo o tocar el botón ⋮ */
@Composable
internal fun HomeMenuSheet(
    theme: GlassThemeView?,
    onDismiss: () -> Unit,
    onCustomize: () -> Unit,
    onSettings: () -> Unit,
    onThemes: () -> Unit,
    onDrawer: () -> Unit,
    onHidden: () -> Unit,
    onLeftPanel: () -> Unit,
    onMore: () -> Unit,
) {
    SheetScaffold(theme, stringResource(R.string.menu), onDismiss) {
        val text = GlassPalette.text(theme)
        MenuRow(stringResource(R.string.customize), text, onCustomize)
        MenuRow(stringResource(R.string.themes_button), text, onThemes)
        MenuRow(stringResource(R.string.apps_button), text, onDrawer)
        MenuRow(stringResource(R.string.hidden_apps), text, onHidden)
        MenuRow(stringResource(R.string.configure_left_panel), text, onLeftPanel)
        MenuRow(stringResource(R.string.settings), text, onSettings)
        MenuRow(stringResource(R.string.more_options), text, onMore)
    }
}

/** Ajustes rápidos de la pantalla de inicio */
@Composable
internal fun CustomizeSheet(
    settings: SettingsView,
    theme: GlassThemeView?,
    onToggle: (String, Boolean) -> Unit,
    onColumns: (Int) -> Unit,
    onThemes: () -> Unit,
    onDismiss: () -> Unit,
) {
    SheetScaffold(theme, stringResource(R.string.customize), onDismiss) {
        val text = GlassPalette.text(theme)
        ToggleRow(stringResource(R.string.show_clock), settings.showClock, text) { onToggle("show_clock", it) }
        if (settings.showClock) {
            ToggleRow(stringResource(R.string.clock_small), settings.clockSmall, text) { onToggle("clock_small", it) }
        }
        ToggleRow(stringResource(R.string.show_favorites), settings.showFavorites, text) { onToggle("show_favorites", it) }
        ToggleRow(stringResource(R.string.show_folder_labels), settings.showFolderLabels, text) { onToggle("show_folder_labels", it) }
        ToggleRow(stringResource(R.string.show_search_bar), settings.showSearchBar, text) { onToggle("show_search_bar", it) }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.folder_columns), color = text, fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(2, 3, 4).forEach { n ->
                Text(
                    text = n.toString(),
                    color = if (settings.folderColumns == n.toUInt()) Color.Black else text,
                    fontSize = 15.sp,
                    modifier = Modifier
                        .background(if (settings.folderColumns == n.toUInt()) Color.White else Color(0x22000000), RoundedCornerShape(10.dp))
                        .clickable { onColumns(n) }
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        MenuRow(stringResource(R.string.themes_button), text, onThemes)
    }
}

/** Ajustes generales estilo Smart Launcher */
@Composable
internal fun SettingsSheet(
    settings: SettingsView,
    theme: GlassThemeView?,
    onToggle: (String, Boolean) -> Unit,
    onCustomize: () -> Unit,
    onCategories: () -> Unit,
    onThemes: () -> Unit,
    onHidden: () -> Unit,
    onLeftPanel: () -> Unit,
    onMore: () -> Unit,
    onReset: () -> Unit,
    onWeatherCity: (String) -> Unit,
    onDrawerStyle: (String) -> Unit,
    aiStatus: String,
    onDismiss: () -> Unit,
) {
    var city by remember(settings.weatherCity) { mutableStateOf(settings.weatherCity) }
    SheetScaffold(theme, stringResource(R.string.settings), onDismiss) {
        val text = GlassPalette.text(theme)
        Text(stringResource(R.string.customize), color = text.copy(alpha = 0.7f), fontSize = 13.sp)
        MenuRow(stringResource(R.string.customize), text, onCustomize)
        MenuRow(stringResource(R.string.themes_button), text, onThemes)
        MenuRow(stringResource(R.string.edit_categories), text, onCategories)
        MenuRow(stringResource(R.string.hidden_apps), text, onHidden)
        MenuRow(stringResource(R.string.configure_left_panel), text, onLeftPanel)
        MenuRow(stringResource(R.string.more_options), text, onMore)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.drawer_title), color = text.copy(alpha = 0.7f), fontSize = 13.sp)
        val style = when {
            settings.drawerSide -> "side"
            settings.drawerList -> "list"
            else -> "sections"
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("sections" to R.string.drawer_sections, "side" to R.string.drawer_side, "list" to R.string.drawer_list)
                .forEach { (key, label) ->
                    Text(
                        stringResource(label),
                        color = if (style == key) Color.Black else text,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .background(
                                if (style == key) Color.White else Color(0x22000000),
                                RoundedCornerShape(12.dp),
                            )
                            .clickable { onDrawerStyle(key) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
        }
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.gestures), color = text.copy(alpha = 0.7f), fontSize = 13.sp)
        Text(stringResource(R.string.swipe_up_hint), color = text.copy(alpha = 0.8f), fontSize = 13.sp)
        Text(stringResource(R.string.swipe_left_hint), color = text.copy(alpha = 0.8f), fontSize = 13.sp)
        Text(stringResource(R.string.long_press_hint), color = text.copy(alpha = 0.8f), fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.weather_city), color = text.copy(alpha = 0.7f), fontSize = 13.sp)
        OutlinedTextField(
            value = city,
            onValueChange = { city = it },
            placeholder = { Text(stringResource(R.string.weather_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(onClick = { onWeatherCity(city) }) {
            Text(stringResource(R.string.save), color = text)
        }
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.about), color = text.copy(alpha = 0.7f), fontSize = 13.sp)
        Text("$aiStatus · ${stringResource(R.string.about_text)}", color = text.copy(alpha = 0.85f), fontSize = 13.sp)
        TextButton(onClick = onReset) {
            Text(stringResource(R.string.reset_settings), color = text)
        }
    }
}

/** Renombrar y ocultar categorías */
@Composable
internal fun CategoriesSheet(
    launcher: Launcher,
    settings: SettingsView,
    theme: GlassThemeView?,
    onRename: (String, String) -> Unit,
    onHide: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var folders by remember { mutableStateOf<List<FolderView>>(emptyList()) }
    val locale = currentLocaleTag(LocalContext.current)
    LaunchedEffect(locale) {
        folders = withContext(Dispatchers.IO) { launcher.allFolders(locale) }
    }
    SheetScaffold(theme, stringResource(R.string.edit_categories), onDismiss) {
        val text = GlassPalette.text(theme)
        LazyColumn {
            items(folders, key = { it.key }) { folder ->
                var editing by remember(folder.key) { mutableStateOf(false) }
                var name by remember(folder.key) { mutableStateOf(folder.name) }
                val isHidden = settings.hiddenCategories.contains(folder.key)
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            folder.name,
                            color = text.copy(alpha = if (isHidden) 0.45f else 1f),
                            fontSize = 16.sp,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { editing = true },
                        )
                        TextButton(onClick = { editing = true }) {
                            Text(stringResource(R.string.rename_folder), color = text, fontSize = 12.sp)
                        }
                        Switch(
                            checked = !isHidden,
                            onCheckedChange = { onHide(folder.key, !it) },
                        )
                    }
                    if (editing) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TextButton(onClick = {
                            if (name.isNotBlank()) { onRename(folder.key, name); editing = false }
                        }) { Text(stringResource(R.string.save), color = text) }
                    }
                }
            }
        }
    }
}

/** Opciones al mantener pulsada una app */
@Composable
internal fun AppOptionsSheet(
    packageName: String,
    label: String,
    theme: GlassThemeView?,
    previews: List<String>,
    onOpen: () -> Unit,
    onMove: () -> Unit,
    onHide: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    SheetScaffold(theme, label, onDismiss) {
        val text = GlassPalette.text(theme)
        MenuRow(stringResource(R.string.open_app), text, onOpen)
        MenuRow(stringResource(R.string.move_to), text, onMove)
        MenuRow(stringResource(R.string.hide_app), text, onHide)
        MenuRow(stringResource(R.string.app_info), text) {
            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()))
            onDismiss()
        }
        if (previews.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.notification_previews_title), color = text.copy(alpha = 0.7f), fontSize = 12.sp)
            previews.forEach { preview ->
                Text("• $preview", color = text.copy(alpha = 0.9f), fontSize = 12.sp, modifier = Modifier.padding(vertical = 3.dp))
            }
        }
    }
}

/** Opciones al mantener pulsada una carpeta */
@Composable
internal fun FolderOptionsSheet(
    folder: FolderView,
    theme: GlassThemeView?,
    onRename: (String) -> Unit,
    onHide: () -> Unit,
    onCustomize: () -> Unit,
    onDismiss: () -> Unit,
) {
    var editing by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(folder.name) }
    SheetScaffold(theme, folder.name, onDismiss) {
        val text = GlassPalette.text(theme)
        if (editing) {
            OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
            TextButton(onClick = {
                if (name.isNotBlank()) { onRename(name); onDismiss() }
            }) { Text(stringResource(R.string.save), color = text) }
        } else {
            MenuRow(stringResource(R.string.rename_folder), text) { editing = true }
            MenuRow(stringResource(R.string.customize_folder), text) { onCustomize() }
            MenuRow(stringResource(R.string.hide_category), text) { onHide(); onDismiss() }
        }
    }
}
