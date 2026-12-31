package com.whustafree.mnumaster

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import uniffi.mnumaster_core.FolderView
import uniffi.mnumaster_core.GlassThemeView
import uniffi.mnumaster_core.SettingsView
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
    settings: SettingsView,
    onOpenFolder: (FolderView) -> Unit,
    onFolderOptions: (FolderView) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenLeftPanel: () -> Unit,
    onOpenMenu: () -> Unit,
    onLaunchApp: (String) -> Unit,
    weather: String?,
) {
    val context = LocalContext.current
    val pm = context.packageManager
    LaunchedEffect(folders) {
        // Solo decodificamos al arrancar los iconos que se ven en la home;
        // el resto se cargan en segundo plano cuando se abre el cajón.
        AppIcons.ensure(context, pm, folders.flatMap { it.packages.take(4) } + FAVORITE_HINTS)
    }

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
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        val startX = change.position.x - dragAmount
                        if (dragAmount > 18f && startX < 120f) {
                            change.consume()
                            if (settings.leftPanelDirect && settings.leftPanelApps.isNotEmpty()) {
                                onLaunchApp(settings.leftPanelApps.first())
                            } else {
                                onOpenLeftPanel()
                            }
                        }
                    }
                }
                .combinedClickable(onClick = {}, onLongClick = onOpenMenu),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "‹",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 26.sp,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x33000000))
                        .clickable(onClick = {
                            if (settings.leftPanelDirect && settings.leftPanelApps.isNotEmpty()) {
                                onLaunchApp(settings.leftPanelApps.first())
                            } else {
                                onOpenLeftPanel()
                            }
                        })
                        .padding(bottom = 4.dp),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "⋮",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 26.sp,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x33000000))
                        .clickable(onClick = onOpenMenu)
                        .padding(top = 2.dp),
                    textAlign = TextAlign.Center,
                )
            }
            if (settings.showClock) ClockHeader(small = settings.clockSmall, weather = weather)
            Spacer(Modifier.weight(1f))

            CategoryShelf(
                folders = folders,
                theme = theme,
                settings = settings,
                onOpenFolder = onOpenFolder,
                onFolderOptions = onFolderOptions,
            )

            if (settings.showFavorites) {
                Spacer(Modifier.height(20.dp))
                FavoritesRow(pm = pm, context = context)
            }
            if (settings.showSearchBar) {
                Spacer(Modifier.height(18.dp))
                SmartSearchPill(theme = theme, onClick = onOpenDrawer)
                Spacer(Modifier.height(14.dp))
            } else {
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ClockHeader(small: Boolean, weather: String?) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(30_000)
        }
    }
    val platformLocale = androidx.compose.ui.platform.LocalLocale.current.platformLocale
    val time = SimpleDateFormat("HH:mm", platformLocale).format(now)
    val pattern = if (platformLocale.language.startsWith("es")) "EEEE, d 'de' MMMM" else "EEEE, MMMM d"
    val date = SimpleDateFormat(pattern, platformLocale).format(now)
        .replaceFirstChar { it.uppercase() }
    val size = if (small) 52.sp else 80.sp
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = time,
            color = Color.White,
            fontSize = size,
            fontWeight = FontWeight.SemiBold,
            lineHeight = (size.value + 4).sp,
        )
        Text(
            text = if (weather != null) "$date  ·  🌙 $weather" else date,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = if (small) 14.sp else 18.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun CategoryShelf(
    folders: List<FolderView>,
    theme: GlassThemeView?,
    settings: SettingsView,
    onOpenFolder: (FolderView) -> Unit,
    onFolderOptions: (FolderView) -> Unit,
) {
    val columns = settings.folderColumns.toInt().coerceIn(2, 4)
    val rows = folders.chunked(columns)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        rows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(if (columns == 4) 12.dp else 20.dp),
                verticalAlignment = Alignment.Top,
            ) {
                row.forEach { folder ->
                    FolderCluster(
                        folder = folder,
                        theme = theme,
                        showLabel = settings.showFolderLabels,
                        blur = settings.glassBlur,
                        onClick = { onOpenFolder(folder) },
                        onLongClick = { onFolderOptions(folder) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderCluster(
    folder: FolderView,
    theme: GlassThemeView?,
    showLabel: Boolean,
    blur: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(96.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        GlassBox(
            theme = theme,
            radius = 22.dp,
            modifier = Modifier.size(76.dp),
        ) {
            val preview = folder.packages.take(4)
            if (preview.size == 1) {
                AppIcon(packageName = preview[0], modifier = Modifier.size(48.dp))
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(9.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Row(horizontalArrangement = Arrangement.SpaceEvenly) {
                        preview.take(2).forEach { AppIcon(it, Modifier.size(26.dp)) }
                    }
                    Row(horizontalArrangement = Arrangement.SpaceEvenly) {
                        preview.drop(2).take(2).forEach { AppIcon(it, Modifier.size(26.dp)) }
                    }
                }
            }
        }
        if (showLabel) {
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
}

@Composable
private fun FavoritesRow(pm: PackageManager, context: Context) {
    val installed by produceState(initialValue = emptyList<String>()) {
        value = FAVORITE_HINTS.filter {
            runCatching { pm.getLaunchIntentForPackage(it) != null }.getOrDefault(false)
        }.take(4)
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
                    .clickable { pm.getLaunchIntentForPackage(pkg)?.let { context.startActivity(it) } },
            )
        }
    }
}

@Composable
private fun SmartSearchPill(theme: GlassThemeView?, onClick: () -> Unit) {
    GlassBox(
        theme = theme,
        radius = 28.dp,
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
        Image(bitmap = cached, contentDescription = packageName, modifier = modifier)
    } else {
        Box(modifier.clip(RoundedCornerShape(8.dp)).background(Color(0x33FFFFFF)))
    }
}
