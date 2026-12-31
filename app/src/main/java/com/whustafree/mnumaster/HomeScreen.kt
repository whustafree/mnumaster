package com.whustafree.mnumaster

import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import uniffi.mnumaster_core.FolderView
import uniffi.mnumaster_core.GlassThemeView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val FAVORITE_HINTS = listOf(
    "com.android.dialer", "com.google.android.dialer", "com.android.messaging",
    "com.google.android.apps.messaging", "com.android.camera2", "com.google.android.GoogleCamera",
    "com.android.chrome", "com.google.android.apps.photos", "com.whatsapp",
)

@Composable
internal fun HomeScreen(
    folders: List<FolderView>,
    theme: GlassThemeView?,
    onOpenFolder: (FolderView) -> Unit,
    onOpenDrawer: () -> Unit,
) {
    val context = LocalContext.current
    val pm = context.packageManager
    val iconState by produceState(initialValue = 0, folders) {
        AppIcons.ensure(pm, folders.flatMap { it.packages } + FAVORITE_HINTS)
        value = 1
    }
    @Suppress("UNUSED_VARIABLE") val loaded = iconState

    WallpaperBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, dragAmount ->
                        if (dragAmount < -18f) {
                            change.consume()
                            onOpenDrawer()
                        }
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(36.dp))
            ClockHeader()
            Spacer(Modifier.weight(1f))

            // Carpetas de cristal: cada una muestra hasta 4 iconos reales, como Smart Launcher
            CategoryShelf(
                folders = folders,
                theme = theme,
                onOpenFolder = onOpenFolder,
            )

            Spacer(Modifier.height(20.dp))
            FavoritesRow(pm = pm, context = context, theme = theme)
            Spacer(Modifier.height(18.dp))
            SmartSearchPill(theme = theme, onClick = onOpenDrawer)
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun ClockHeader() {
    var now by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(30_000)
        }
    }
    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
    val date = SimpleDateFormat("EEEE, d 'de' MMMM", Locale.getDefault()).format(now)
        .replaceFirstChar { it.uppercase() }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = time,
            color = Color.White,
            fontSize = 80.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 84.sp,
        )
        Text(
            text = date,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun CategoryShelf(
    folders: List<FolderView>,
    theme: GlassThemeView?,
    onOpenFolder: (FolderView) -> Unit,
) {
    val rows = folders.chunked(3)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        rows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.Top,
            ) {
                row.forEach { folder ->
                    FolderCluster(folder = folder, theme = theme, onClick = { onOpenFolder(folder) })
                }
            }
        }
    }
}

@Composable
private fun FolderCluster(folder: FolderView, theme: GlassThemeView?, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(96.dp)
            .clickable(onClick = onClick),
    ) {
        GlassBox(
            theme = theme,
            radius = 22.dp,
            blurRadius = 22f,
            modifier = Modifier.size(76.dp),
        ) {
            val preview = folder.packages.take(4)
            if (preview.size == 1) {
                AppIcon(packageName = preview[0], modifier = Modifier.size(48.dp))
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(9.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Row(horizontalArrangement = Arrangement.SpaceEvenly) {
                        preview.take(2).forEach { pkg ->
                            AppIcon(packageName = pkg, modifier = Modifier.size(26.dp))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.SpaceEvenly) {
                        preview.drop(2).take(2).forEach { pkg ->
                            AppIcon(packageName = pkg, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = folder.name,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun FavoritesRow(pm: PackageManager, context: android.content.Context, theme: GlassThemeView?) {
    val installed by produceState(initialValue = emptyList<String>()) {
        value = FAVORITE_HINTS.filter { runCatching { pm.getLaunchIntentForPackage(it) != null }.getOrDefault(false) }.take(4)
    }
    if (installed.isEmpty()) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0x22000000))
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        installed.forEach { pkg ->
            AppIcon(
                packageName = pkg,
                modifier = Modifier
                    .size(54.dp)
                    .clickable {
                        pm.getLaunchIntentForPackage(pkg)?.let { context.startActivity(it) }
                    },
            )
        }
    }
}

@Composable
private fun SmartSearchPill(theme: GlassThemeView?, onClick: () -> Unit) {
    GlassBox(
        theme = theme,
        radius = 28.dp,
        blurRadius = 26f,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(
                text = "Smart search  ·  IA",
                color = GlassPalette.text(theme),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
internal fun AppIcon(packageName: String, modifier: Modifier = Modifier) {
    val cached = AppIcons.get(packageName).value
    if (cached != null) {
        Image(
            bitmap = cached,
            contentDescription = packageName,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x33FFFFFF)),
        )
    }
}
