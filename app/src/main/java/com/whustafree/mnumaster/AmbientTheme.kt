package com.whustafree.mnumaster

import android.app.WallpaperManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.DisposableEffect
import androidx.core.graphics.get
import androidx.core.graphics.scale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uniffi.mnumaster_core.GlassThemeView
import uniffi.mnumaster_core.Launcher
import uniffi.mnumaster_core.SettingsView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Tema Ambient real: lee los colores del fondo de pantalla actual sin permisos
 *  (WallpaperManager.wallpaperColors, API 27+) y reacciona cuando cambia el fondo. */
@Composable
internal fun AmbientWallpaperEffect(
    enabled: Boolean,
    onColors: (UInt, Float, UInt, UInt) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    DisposableEffect(enabled) {
        if (!enabled) return@DisposableEffect onDispose {}
        val wm = WallpaperManager.getInstance(context)
        fun apply() {
            val colors = runCatching { wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull() ?: return
            val argb = colors.primaryColor?.toArgb() ?: return
            val lum = (0.299 * Color.red(argb) + 0.587 * Color.green(argb) + 0.114 * Color.blue(argb)) / 255.0
            val tint = (0xFF000000.toInt() or (argb and 0x00FFFFFF)).toUInt()
            val text = if (lum > 0.55) 0xFF101522u else 0xFFFFFFFFu
            val border = if (lum > 0.55) 0x66000000u else 0x66FFFFFFu
            onColors(tint, 0.72f, border, text)
        }
        val listener = WallpaperManager.OnColorsChangedListener { _, _ -> apply() }
        runCatching { wm.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper())) }
        apply()
        onDispose { runCatching { wm.removeOnColorsChangedListener(listener) } }
    }
}

/** Tema Ambient: elige una imagen y genera un tinte a juego con su color dominante. */
@Composable
internal fun AmbientControl(
    launcher: Launcher,
    settings: SettingsView,
    theme: GlassThemeView?,
    onGenerated: (String, UInt, Float, UInt, UInt) -> Unit,
) {
    val text = GlassPalette.text(theme)
    val context = androidx.compose.ui.platform.LocalContext.current
    var enabled by remember(settings.ambientTheme) { mutableStateOf(settings.ambientTheme) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val stream = context.contentResolver.openInputStream(uri) ?: return@rememberLauncherForActivityResult
            val bitmap = BitmapFactory.decodeStream(stream)
            stream.close()
            val argb = dominantColor(bitmap)
            val luminance = (0.299 * Color.red(argb) + 0.587 * Color.green(argb) + 0.114 * Color.blue(argb)) / 255.0
            val tint = (0xFF000000.toInt() or (argb and 0x00FFFFFF)).toUInt()
            val textColor = if (luminance > 0.55) 0xFF101522u else 0xFFFFFFFFu
            val border = if (luminance > 0.55) 0x66000000u else 0x66FFFFFFu
            onGenerated("Ambient", tint, 0.72f, border, textColor)
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { enabled = !enabled }
            .padding(vertical = 6.dp),
    ) {
        Text(stringResource(R.string.ambient_theme), color = text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Switch(checked = enabled, onCheckedChange = { enabled = it })
    }
    TextButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
        Text(stringResource(R.string.ambient_pick), color = text, fontSize = 12.sp)
    }
}

private fun dominantColor(bitmap: Bitmap): Int {
    val small = bitmap.scale(32, 32)
    val buckets = HashMap<Int, Int>()
    for (y in 0 until 32) {
        for (x in 0 until 32) {
            val c = small[x, y]
            val r = Color.red(c) and 0xF0
            val g = Color.green(c) and 0xF0
            val b = Color.blue(c) and 0xF0
            // Preferimos colores con algo de saturación para que el cristal tenga personalidad
            val sat = maxOf(r, g, b) - minOf(r, g, b)
            val key = (r shl 16) or (g shl 8) or b
            buckets[key] = (buckets[key] ?: 0) + 1 + sat / 16
        }
    }
    return buckets.maxByOrNull { it.value }?.key ?: 0xFF1A1F3B.toInt()
}
