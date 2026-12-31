package com.whustafree.mnumaster

import android.content.Intent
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uniffi.mnumaster_core.AppInfo
import uniffi.mnumaster_core.GlassThemeView
import uniffi.mnumaster_core.Launcher
import uniffi.mnumaster_core.SettingsView

private val PAGE_LABELS = mapOf(
    "home" to R.string.page_home, "apps" to R.string.drawer_title,
    "search" to R.string.search_page, "news" to R.string.news_page, "widgets" to R.string.widgets_page,
)

/** Gestor de páginas modulares: añadir, quitar, reordenar, predeterminada y transición. */
@Composable
internal fun PageManagerSheet(
    settings: SettingsView,
    theme: GlassThemeView?,
    onApply: (List<String>, String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val pages = remember { mutableStateListOf<String>().apply { addAll(settings.pages) } }
    var defaultPage by remember(settings.defaultPage) { mutableStateOf(settings.defaultPage) }
    var transition by remember(settings.pageTransition) { mutableStateOf(settings.pageTransition) }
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
                .padding(top = 150.dp)
                .clickable(enabled = false) {},
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(stringResource(R.string.page_management), color = text, fontSize = 21.sp)
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.height(330.dp)) {
                    items(pages, key = { it }) { page ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        ) {
                            Text(stringResource(PAGE_LABELS[page] ?: R.string.page_home), color = text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = { defaultPage = page }) {
                                Text(if (defaultPage == page) "★" else "☆", color = text)
                            }
                            TextButton(onClick = {
                                val i = pages.indexOf(page)
                                if (i > 0) { pages[i] = pages[i - 1]; pages[i - 1] = page }
                            }) { Text("↑", color = text) }
                            TextButton(onClick = {
                                val i = pages.indexOf(page)
                                if (i < pages.lastIndex) { pages[i] = pages[i + 1]; pages[i + 1] = page }
                            }) { Text("↓", color = text) }
                            if (pages.size > 1) {
                                TextButton(onClick = { pages.remove(page) }) { Text("✕", color = text) }
                            }
                        }
                    }
                }
                val missing = PAGE_LABELS.keys.filter { !pages.contains(it) }
                if (missing.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        missing.forEach { key ->
                            TextButton(onClick = { pages.add(key) }) {
                                Text("+ " + stringResource(PAGE_LABELS[key]!!), color = text, fontSize = 12.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.page_transition), color = text, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("slide", "fade", "zoom", "none").forEach { key ->
                        Text(
                            key,
                            color = if (transition == key) Color.Black else text,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .background(if (transition == key) Color.White else Color(0x22000000), RoundedCornerShape(10.dp))
                                .clickable { transition = key }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(onClick = { onApply(pages.toList(), defaultPage, transition); onDismiss() }) {
                    Text(stringResource(R.string.save))
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = text) }
            }
        }
    }
}

/** Página de búsqueda potenciada: apps, cálculos, conversiones y motores web. */
@Composable
internal fun SearchPage(
    launcher: Launcher,
    settings: SettingsView,
    theme: GlassThemeView?,
    labels: Map<String, String>,
    onLaunch: (String) -> Unit,
    onAppLongClick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var answer by remember { mutableStateOf<String?>(null) }
    var engine by remember { mutableStateOf<String?>(null) }
    val text = GlassPalette.text(theme)

    LaunchedEffect(query) {
        results = withContext(Dispatchers.IO) { launcher.searchApps(query, 60u) }
        answer = withContext(Dispatchers.IO) { launcher.quickAnswer(query) }
    }

    GlassBox(
        theme = theme,
        radius = 0.dp,
        tintOverride = GlassPalette.tint(theme).copy(alpha = 0.99f),
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onDismiss) { Text("✕", color = text, fontSize = 20.sp) }
            }
            if (answer != null) {
                Text(
                    answer!!,
                    color = text,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .background(Color(0x22000000), RoundedCornerShape(16.dp))
                        .padding(16.dp),
                )
            }
            if (query.isNotBlank() && settings.searchEngines.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    settings.searchEngines.forEach { template ->
                        Text(
                            "Web: ${template.substringAfter("://").take(18)}",
                            color = text,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .background(Color(0x22000000), RoundedCornerShape(12.dp))
                                .clickable { engine = template }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                engine?.let { tpl ->
                    TextButton(onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, tpl.replace("{query}", java.net.URLEncoder.encode(query, "UTF-8")).toUri()))
                        }
                    }) { Text(stringResource(R.string.open_web_search), color = text) }
                }
            }
            Spacer(Modifier.height(10.dp))
            if (query.isNotBlank()) {
                LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.weight(1f)) {
                    items(results, key = { it.packageName }) { app ->
                        AppTile(
                            app.packageName,
                            labels[app.packageName] ?: app.label,
                            text,
                            { onLaunch(app.packageName) },
                            { onAppLongClick(app.packageName) },
                        )
                    }
                }
            } else {
                Text(stringResource(R.string.search_page_hint), color = text.copy(alpha = 0.75f), fontSize = 14.sp)
            }
        }
    }
}

/** Configuración de gestos por acción. */
@Composable
internal fun GesturesSheet(
    settings: SettingsView,
    theme: GlassThemeView?,
    onSetGesture: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val text = GlassPalette.text(theme)
    val gestures = listOf("double_tap", "swipe_down", "swipe_left", "swipe_right", "swipe_up")
    val actions = listOf("none", "drawer", "left_panel", "search", "notifications", "settings")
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
                .padding(top = 220.dp)
                .clickable(enabled = false) {},
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(stringResource(R.string.gestures), color = text, fontSize = 21.sp)
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.height(360.dp)) {
                    items(gestures) { key ->
                        val current = settings.gestures[key] ?: "none"
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Text(stringResource(gestureLabel(key)), color = text, fontSize = 14.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                actions.forEach { action ->
                                    Text(
                                        action,
                                        color = if (current == action) Color.Black else text,
                                        fontSize = 11.sp,
                                        modifier = Modifier
                                            .background(if (current == action) Color.White else Color(0x22000000), RoundedCornerShape(10.dp))
                                            .clickable { onSetGesture(key, action) }
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = text) }
            }
        }
    }
}

private fun gestureLabel(key: String): Int = when (key) {
    "double_tap" -> R.string.gesture_double_tap
    "swipe_down" -> R.string.gesture_swipe_down
    "swipe_left" -> R.string.gesture_swipe_left
    "swipe_right" -> R.string.gesture_swipe_right
    else -> R.string.gesture_swipe_up
}
