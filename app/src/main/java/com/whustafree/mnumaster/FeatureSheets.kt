package com.whustafree.mnumaster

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
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uniffi.mnumaster_core.AppInfo
import uniffi.mnumaster_core.FolderCustomView
import uniffi.mnumaster_core.FolderView
import uniffi.mnumaster_core.GlassThemeView
import uniffi.mnumaster_core.Launcher
import uniffi.mnumaster_core.SettingsView

@Composable
private fun FeatureScaffold(theme: GlassThemeView?, title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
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
            radius = 28.dp,
            tintOverride = GlassPalette.sheetTint(theme),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(top = 120.dp)
                .clickable(enabled = false) {},
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(title, color = text, fontSize = 20.sp)
                Spacer(Modifier.height(10.dp))
                content()
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = text) }
            }
        }
    }
}

/** Personalización por carpeta: icono propio, tinte, estilo de vista previa y toque directo. */
@Composable
internal fun FolderCustomSheet(
    launcher: Launcher,
    folder: FolderView,
    settings: SettingsView,
    theme: GlassThemeView?,
    onApply: (FolderCustomView) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val text = GlassPalette.text(theme)
    val current = settings.folderCustom[folder.key]
    var icon by remember { mutableStateOf(current?.iconPackage.orEmpty()) }
    var preview by remember { mutableStateOf(current?.previewStyle ?: "clipped") }
    var tapFirst by remember { mutableStateOf(current?.tapFirstApp ?: true) }
    var tint by remember { mutableStateOf(current?.tintArgb?.toLong() ?: -1L) }
    var pickingIcon by remember { mutableStateOf(false) }
    var apps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    LaunchedEffect(pickingIcon) {
        if (pickingIcon) apps = withContext(Dispatchers.IO) { launcher.visibleApps() }
    }
    val tints = listOf(-1L, 0xFF1A1F3B, 0xFF3B1A2F, 0xFF0F3B2E, 0xFF111111)

    FeatureScaffold(theme, folder.name, onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { tapFirst = !tapFirst }) {
            Text(stringResource(R.string.tap_first_app), color = text, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Switch(checked = tapFirst, onCheckedChange = { tapFirst = it })
        }
        Text(stringResource(R.string.folder_preview_style), color = text, fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("clipped", "contained", "unclipped").forEach { style ->
                Text(
                    style,
                    color = if (preview == style) Color.Black else text,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .background(if (preview == style) Color.White else Color(0x22000000), RoundedCornerShape(10.dp))
                        .clickable { preview = style }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.folder_background), color = text, fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tints.forEach { value ->
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .background(if (value == -1L) Color(0x22000000) else Color(value.toInt()), RoundedCornerShape(8.dp))
                        .clickable { tint = value },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = { pickingIcon = true }) {
            Text(if (icon.isEmpty()) stringResource(R.string.pick_folder_icon) else "✎ " + icon.substringAfterLast('.'), color = text)
        }
        if (pickingIcon) {
            LazyColumn(modifier = Modifier.height(200.dp)) {
                items(apps.take(80), key = { it.packageName }) { app ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable {
                        icon = app.packageName; pickingIcon = false
                    }.padding(vertical = 6.dp)) {
                        AppIcon(app.packageName, Modifier.size(32.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(app.label, color = text, fontSize = 14.sp, maxLines = 1)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                onApply(FolderCustomView(icon, if (tint == -1L) null else tint.toULong().toUInt(), preview, tapFirst))
                onDismiss()
            }) { Text(stringResource(R.string.save)) }
            TextButton(onClick = { onClear(); onDismiss() }) { Text(stringResource(R.string.reset_folder), color = text) }
        }
    }
}

/** Fuentes del sistema y escala de texto. */
@Composable
internal fun FontSheet(
    settings: SettingsView,
    theme: GlassThemeView?,
    onApply: (String, Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val text = GlassPalette.text(theme)
    var choice by remember(settings.fontChoice) { mutableStateOf(settings.fontChoice) }
    var scale by remember(settings.fontScale) { mutableFloatStateOf(settings.fontScale) }
    FeatureScaffold(theme, stringResource(R.string.font), onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("system", "sans", "serif", "monospace").forEach { font ->
                Text(
                    font,
                    color = if (choice == font) Color.Black else text,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .background(if (choice == font) Color.White else Color(0x22000000), RoundedCornerShape(10.dp))
                        .clickable { choice = font }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.font_size), color = text, fontSize = 14.sp)
        Slider(value = scale, onValueChange = { scale = it }, valueRange = 0.8f..1.4f)
        Button(onClick = { onApply(choice, scale); onDismiss() }) { Text(stringResource(R.string.save)) }
    }
}

/** Detalle del clima (humedad, UV, amanecer/atardecer) si se activa. */
@Composable
internal fun WeatherDetailsSheet(
    city: String,
    details: WeatherDetails?,
    theme: GlassThemeView?,
    onDismiss: () -> Unit,
) {
    val text = GlassPalette.text(theme)
    FeatureScaffold(theme, "$city · ${stringResource(R.string.weather_details)}", onDismiss) {
        if (details == null) {
            Text(stringResource(R.string.weather_no_data), color = text, fontSize = 14.sp)
        } else {
            Text("🌡 ${details.temperature}   💧 ${details.humidity}   ☀ UV ${details.uv}", color = text, fontSize = 16.sp)
            Text("🌅 ${details.sunrise}   🌇 ${details.sunset}", color = text, fontSize = 14.sp)
        }
    }
}

internal data class WeatherDetails(
    val temperature: String, val humidity: String, val uv: String, val sunrise: String, val sunset: String,
)

/** Opciones adicionales estilo Smart Launcher. */
@Composable
internal fun MoreFeaturesSheet(
    settings: SettingsView,
    theme: GlassThemeView?,
    onToggle: (String, Boolean) -> Unit,
    onFavorites: () -> Unit,
    onPages: () -> Unit,
    onGestures: () -> Unit,
    onFont: () -> Unit,
    onFolderCustom: () -> Unit,
    onSecurity: () -> Unit,
    onBackup: () -> Unit,
    onSticker: () -> Unit,
    onNotificationsAccess: () -> Unit,
    onDismiss: () -> Unit,
) {
    val text = GlassPalette.text(theme)
    FeatureScaffold(theme, stringResource(R.string.more_options), onDismiss) {
        val toggles = listOf(
            Triple("ambient_theme", R.string.ambient_theme, settings.ambientTheme),
            Triple("notification_badges", R.string.notification_badges, settings.notificationBadges),
            Triple("grayscale", R.string.grayscale_mode, settings.grayscale),
            Triple("landscape_layout", R.string.landscape_layout, settings.landscapeLayout),
            Triple("infinite_scroll", R.string.infinite_scroll, settings.infiniteScroll),
            Triple("weather_details", R.string.weather_details, settings.weatherDetails),
            Triple("widget_stack_cover", R.string.widget_stack_cover, settings.widgetStackCover),
        )
        val entries = listOf(
            R.string.edit_favorites to onFavorites,
            R.string.page_management to onPages,
            R.string.gestures to onGestures,
            R.string.font to onFont,
            R.string.customize_folder to onFolderCustom,
            R.string.pin_security to onSecurity,
            R.string.backup_title to onBackup,
            R.string.paste_sticker to onSticker,
        )
        LazyColumn(modifier = Modifier.height(460.dp)) {
            items(entries) { (label, action) ->
                Text(stringResource(label), color = text, fontSize = 15.sp,
                    modifier = Modifier.fillMaxWidth().clickable(onClick = action).padding(vertical = 10.dp))
            }
            if (settings.notificationBadges) {
                item {
                    TextButton(onClick = onNotificationsAccess) {
                        Text(stringResource(R.string.grant_notifications), color = text, fontSize = 12.sp)
                    }
                }
            }
            item { Spacer(Modifier.height(6.dp)) }
            items(toggles) { (key, label, checked) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { onToggle(key, !checked) }.padding(vertical = 4.dp),
                ) {
                    Text(stringResource(label), color = text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Switch(checked = checked, onCheckedChange = { onToggle(key, it) })
                }
            }
        }
    }
}
