package com.whustafree.mnumaster

import androidx.compose.runtime.Composable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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

/**
 * Fondo de pantalla real dibujado por la ventana del launcher (FLAG_SHOW_WALLPAPER).
 * Añade solo un velo suave para mejorar la legibilidad del texto.
 */
@Composable
internal fun WallpaperBackground(content: @Composable BoxScope.() -> Unit) {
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

/** Superficie translúcida con tinte y borde del tema activo. */
@Composable
internal fun GlassBox(
    modifier: Modifier = Modifier,
    theme: GlassThemeView? = null,
    radius: Dp = 24.dp,
    tintOverride: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(tintOverride ?: GlassPalette.tint(theme))
            .border(1.dp, GlassPalette.border(theme), shape),
    ) {
        content()
    }
}
