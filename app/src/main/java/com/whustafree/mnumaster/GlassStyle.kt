package com.whustafree.mnumaster

import android.app.WallpaperManager
import android.content.Context
import android.graphics.RenderEffect
import android.graphics.Shader
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uniffi.mnumaster_core.GlassThemeView

internal object GlassPalette {
    fun tint(theme: GlassThemeView?): Color =
        theme?.let { Color(it.tintArgb.toInt()).copy(alpha = it.opacity) }
            ?: Color(0x66000000)

    fun border(theme: GlassThemeView?): Color =
        theme?.let { Color(it.borderArgb.toInt()) } ?: Color(0x33FFFFFF)

    fun text(theme: GlassThemeView?): Color =
        theme?.let { Color(it.textArgb.toInt()) } ?: Color.White

    fun sheetTint(theme: GlassThemeView?): Color =
        tint(theme).copy(alpha = 0.88f)
}

/** Fondo de pantalla real, o un degradado si el sistema no permite leerlo. */
@Composable
internal fun WallpaperBackground(content: @Composable BoxScope.() -> Unit) {
    val context = LocalContext.current
    val wallpaper by produceState<ImageBitmap?>(initialValue = null) {
        value = withContext(Dispatchers.IO) { readWallpaper(context) }
    }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x26000000),
                            Color(0x00000000),
                            Color(0x00000000),
                            Color(0x33000000),
                        ),
                    ),
                ),
        )
        content()
    }
}

private fun readWallpaper(context: Context): ImageBitmap? {
    val wm = WallpaperManager.getInstance(context)
    return runCatching {
        (wm.getDrawable(WallpaperManager.FLAG_SYSTEM) ?: wm.drawable)?.toBitmap()?.asImageBitmap()
    }.onFailure { android.util.Log.w("MNU", "wallpaper read failed: $it") }.getOrNull()
}

/** Superficie de cristal: desenfoca el fondo de pantalla y aplica tinte, borde y texto del tema. */
@Composable
internal fun GlassBox(
    theme: GlassThemeView?,
    radius: Dp = 24.dp,
    blurRadius: Float = 24f,
    tintOverride: Color? = null,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val context = LocalContext.current
    val wallpaper by produceState<ImageBitmap?>(initialValue = null) {
        value = withContext(Dispatchers.IO) { readWallpaper(context) }
    }
    val shape = RoundedCornerShape(radius)

    Box(modifier = modifier.clip(shape)) {
        val wp = wallpaper
        wp?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        renderEffect = RenderEffect
                            .createBlurEffect(blurRadius, blurRadius, Shader.TileMode.CLAMP)
                            .asComposeRenderEffect()
                    },
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .background(tintOverride ?: GlassPalette.tint(theme))
                .border(1.dp, GlassPalette.border(theme), shape),
        )
        content()
    }
}
