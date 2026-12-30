package com.whustafree.mnumaster

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppItem(val packageName: String, val label: String, val category: Int)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                LauncherScreen()
            }
        }
    }
}

private fun loadLauncherApps(pm: PackageManager): List<AppItem> {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .map { info ->
            val app = info.activityInfo.applicationInfo
            AppItem(
                packageName = app.packageName,
                label = info.loadLabel(pm).toString(),
                category = app.category,
            )
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}

@Composable
private fun LauncherScreen() {
    val context = LocalContext.current
    val apps by produceState(initialValue = emptyList<AppItem>()) {
        value = withContext(Dispatchers.IO) { loadLauncherApps(context.packageManager) }
    }
    val folders = remember(apps) { apps.groupBy { folderKeyFor(it.category) } }
    var openFolder by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(folders.keys.toList()) { key ->
                FolderTile(
                    name = folderNameFor(key),
                    count = folders[key].orEmpty().size,
                    onClick = { openFolder = key },
                )
            }
        }
    }

    openFolder?.let { key ->
        Dialog(onDismissRequest = { openFolder = null }) {
            GlassPanel(
                title = folderNameFor(key),
                apps = folders[key].orEmpty(),
                onAppClick = { pkg ->
                    context.packageManager.getLaunchIntentForPackage(pkg)?.let { context.startActivity(it) }
                },
            )
        }
    }
}

@Composable
private fun FolderTile(name: String, count: Int, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0x33FFFFFF))
                .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = count.toString(), color = Color.White, fontSize = 20.sp)
        }
        Spacer(Modifier.size(6.dp))
        Text(text = name, color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun GlassPanel(title: String, apps: List<AppItem>, onAppClick: (String) -> Unit) {
    val context = LocalContext.current
    val wallpaper by produceState<ImageBitmap?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                android.app.WallpaperManager.getInstance(context).drawable?.toBitmap()?.asImageBitmap()
            }.getOrNull()
        }
    }
    val shape = RoundedCornerShape(28.dp)

    Surface(shape = shape, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.clip(shape)) {
            wallpaper?.let {
                Image(
                    bitmap = it,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            renderEffect = RenderEffect
                                .createBlurEffect(32f, 32f, Shader.TileMode.CLAMP)
                                .asComposeRenderEffect()
                        },
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0x55FFFFFF))
                    .border(1.dp, Color(0x88FFFFFF), shape),
            )
            Column(modifier = Modifier.padding(20.dp)) {
                Text(text = title, color = Color.White, fontSize = 18.sp)
                Spacer(Modifier.size(12.dp))
                if (apps.isEmpty()) {
                    Text(text = stringResource(R.string.folder_empty), color = Color.White)
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(apps, key = { it.packageName }) { app ->
                        AppCell(app = app, onClick = { onAppClick(app.packageName) })
                    }
                }
            }
        }
    }
}

@Composable
private fun AppCell(app: AppItem, onClick: () -> Unit) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(initialValue = null, app.packageName) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.packageManager.getApplicationIcon(app.packageName).toBitmap(96, 96).asImageBitmap()
            }.getOrNull()
        }
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(4.dp),
    ) {
        icon?.let { Image(bitmap = it, contentDescription = app.label, modifier = Modifier.size(48.dp)) }
        Text(text = app.label, color = Color.White, fontSize = 11.sp, textAlign = TextAlign.Center)
    }
}

private fun folderKeyFor(category: Int): String = when (category) {
    ApplicationInfo.CATEGORY_GAME -> "games"
    ApplicationInfo.CATEGORY_SOCIAL -> "social"
    ApplicationInfo.CATEGORY_IMAGE, ApplicationInfo.CATEGORY_VIDEO -> "photo"
    ApplicationInfo.CATEGORY_PRODUCTIVITY -> "productivity"
    ApplicationInfo.CATEGORY_MAPS -> "travel"
    ApplicationInfo.CATEGORY_ACCESSIBILITY -> "tools"
    else -> "other"
}

private fun folderNameFor(key: String): String = when (key) {
    "games" -> "Juegos"
    "social" -> "Redes sociales"
    "photo" -> "Fotos y vídeo"
    "productivity" -> "Productividad"
    "travel" -> "Viajes"
    "tools" -> "Herramientas"
    else -> "Otras"
}
