package com.whustafree.mnumaster

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uniffi.mnumaster_core.GlassThemeView
import uniffi.mnumaster_core.StickerView
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

/** Lee imágenes o texto copiado y lo guarda como pegatina local. */
internal fun pasteClipboard(context: Context, existing: List<StickerView>): StickerView? {
    val clip = runCatching {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    }.getOrNull()?.primaryClip ?: return null
    val item = clip.getItemAt(0) ?: return null
    val dir = File(context.filesDir, "stickers").apply { mkdirs() }
    val id = "${System.currentTimeMillis()}"

    item.uri?.let { uri: Uri ->
        val bitmap = runCatching {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
        if (bitmap != null) {
            val file = File(dir, "$id.png")
            runCatching { FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 90, it) } }
            return StickerView("image", file.absolutePath, 0.5f, 0.35f, 1f)
        }
    }
    val text = item.text?.toString()?.take(200)
    if (!text.isNullOrBlank()) {
        return StickerView("text", text, 0.5f, 0.35f, 1f)
    }
    return null
}

/** Muestra las pegatinas sobre la pantalla principal; arrastrar mueve y tocar elimina. */
@Composable
internal fun StickerOverlay(
    stickers: List<StickerView>,
    onUpdate: (List<StickerView>) -> Unit,
) {
    var width by remember { mutableFloatStateOf(1f) }
    var height by remember { mutableFloatStateOf(1f) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f); height = it.height.toFloat().coerceAtLeast(1f) },
    ) {
        stickers.forEach { sticker ->
            var dx by remember(sticker.content) { mutableFloatStateOf(0f) }
            var dy by remember(sticker.content) { mutableFloatStateOf(0f) }
            val baseX = sticker.x * width - 60f
            val baseY = sticker.y * height - 60f
            Box(
                modifier = Modifier
                    .offset { IntOffset((baseX + dx).roundToInt(), (baseY + dy).roundToInt()) }
                    .pointerInput(sticker.content) {
                        detectDragGestures(
                            onDragEnd = {
                                val nx = ((baseX + dx + 60f) / width).coerceIn(0.05f, 0.95f)
                                val ny = ((baseY + dy + 60f) / height).coerceIn(0.05f, 0.95f)
                                onUpdate(stickers.map {
                                    if (it.content == sticker.content) it.copy(x = nx, y = ny) else it
                                })
                                dx = 0f; dy = 0f
                            },
                        ) { change, amount ->
                            change.consume()
                            dx += amount.x
                            dy += amount.y
                        }
                    }
                    .clickable {
                        onUpdate(stickers.filterNot { it.content == sticker.content })
                    }
                    .padding(4.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (sticker.kind == "text") {
                    Text(
                        sticker.content,
                        color = Color.White,
                        fontSize = (16 * sticker.scale).sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x88000000))
                            .padding(10.dp),
                    )
                } else {
                    val bmp: ImageBitmap? = runCatching {
                        BitmapFactory.decodeFile(sticker.content)?.asImageBitmap()
                    }.getOrNull()
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = null,
                            modifier = Modifier
                                .size((110 * sticker.scale).dp)
                                .clip(RoundedCornerShape(14.dp)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun StickerInfoText() {
    Column {
        Text(stringResource(R.string.sticker_hint), color = Color.White, fontSize = 13.sp)
        Spacer(Modifier.height(4.dp))
    }
}
