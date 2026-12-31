package com.whustafree.mnumaster

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import uniffi.mnumaster_core.GlassThemeView
import uniffi.mnumaster_core.Launcher

@Composable
internal fun NewsPage(
    launcher: Launcher,
    feeds: List<String>,
    theme: GlassThemeView?,
    onAddFeed: (String) -> Unit,
    onRemoveFeed: (String) -> Unit,
    onImportFeeds: (List<String>) -> Unit,
) {
    val context = LocalContext.current
    var items by remember { mutableStateOf<List<NewsItem>>(emptyList()) }
    var url by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf(false) }
    val text = GlassPalette.text(theme)

    val importOpml = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val xml = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            onImportFeeds(RssRepository.parseOpml(xml))
        }
    }
    val exportOpml = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/xml")) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(RssRepository.toOpml(feeds).toByteArray()) }
        }
    }

    LaunchedEffect(feeds) {
        items = RssRepository.fetch(feeds)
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
            Text(stringResource(R.string.news_page), color = text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it; error = false },
                    placeholder = { Text(stringResource(R.string.rss_hint)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = {
                    if (url.isNotBlank()) {
                        onAddFeed(url.trim())
                        url = ""
                        preview = null
                    } else error = true
                }) { Text(stringResource(R.string.add), color = text) }
            }
            if (error) Text(stringResource(R.string.invalid_rss), color = Color(0xFFFF8A80), fontSize = 12.sp)
            if (preview != null) Text(preview!!, color = text.copy(alpha = 0.8f), fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { importOpml.launch(arrayOf("text/xml", "application/xml", "*/*")) }) {
                    Text(stringResource(R.string.import_opml), color = text, fontSize = 12.sp)
                }
                TextButton(onClick = { exportOpml.launch("mnumaster-feeds.opml") }) {
                    Text(stringResource(R.string.export_opml), color = text, fontSize = 12.sp)
                }
            }
            if (feeds.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    feeds.forEach { feed ->
                        Text(
                            feed.substringAfter("://").take(22),
                            color = text,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .background(Color(0x33000000), RoundedCornerShape(10.dp))
                                .clickable { onRemoveFeed(feed) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                if (items.isEmpty() && feeds.isEmpty()) {
                    item { Text(stringResource(R.string.rss_empty), color = text.copy(alpha = 0.75f), fontSize = 14.sp) }
                }
                items(items, key = { it.title + it.link }) { news ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0x22000000), RoundedCornerShape(16.dp))
                            .clickable {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, news.link.toUri()))
                                }
                            }
                            .padding(14.dp),
                    ) {
                        Text(news.title, color = text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Text("${news.source}  ${news.date.take(16)}", color = text.copy(alpha = 0.6f), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
