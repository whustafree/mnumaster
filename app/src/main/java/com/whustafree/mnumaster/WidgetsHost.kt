package com.whustafree.mnumaster

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.os.Bundle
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import uniffi.mnumaster_core.GlassThemeView
import uniffi.mnumaster_core.WidgetView

internal class MnuAppWidgetHost(context: Context, id: Int) : AppWidgetHost(context, id) {
    override fun onCreateView(context: Context, appWidgetId: Int, info: AppWidgetProviderInfo): AppWidgetHostView =
        AppWidgetHostView(context)
}

/** Página de widgets reales de Android, con pila deslizable y recordatorio de portada. */
@Composable
internal fun WidgetHostPage(
    widgets: List<WidgetView>,
    theme: GlassThemeView?,
    stackCover: Boolean,
    onApply: (List<WidgetView>) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val manager = AppWidgetManager.getInstance(context)
    val host = remember { MnuAppWidgetHost(context, 1001) }
    var stackIndex by remember { mutableIntStateOf(0) }
    val text = GlassPalette.text(theme)

    DisposableEffect(host) {
        host.startListening()
        onDispose { host.stopListening() }
    }

    fun registerWidget(id: Int) {
        val info = manager.getAppWidgetInfo(id) ?: return
        val next = widgets + WidgetView(info.provider.className, id, "widgets")
        onApply(next)
    }

    val configureResult = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val id = res.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1
        if (res.resultCode == android.app.Activity.RESULT_OK && id != -1) registerWidget(id)
        else if (id != -1) host.deleteAppWidgetId(id)
    }

    val pickResult = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val id = res.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1
        if (res.resultCode == android.app.Activity.RESULT_OK && id != -1) {
            val info = manager.getAppWidgetInfo(id)
            if (info?.configure != null) {
                val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = info.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                }
                runCatching { configureResult.launch(intent) }
            } else {
                registerWidget(id)
            }
        }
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
                Text(stringResource(R.string.widgets_page), color = text, fontSize = 22.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("✕", color = text, fontSize = 20.sp) }
            }
            Spacer(Modifier.height(12.dp))
            if (widgets.isEmpty()) {
                Text(stringResource(R.string.widgets_empty), color = text.copy(alpha = 0.8f), fontSize = 14.sp)
            } else {
                val idx = stackIndex.coerceIn(0, widgets.lastIndex)
                val placement = widgets[idx]
                val info = runCatching { manager.getAppWidgetInfo(placement.appWidgetId) }.getOrNull()
                if (info == null) {
                    Text(stringResource(R.string.widget_missing), color = text, fontSize = 14.sp)
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0x22000000)),
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                host.createView(ctx, placement.appWidgetId, info).apply {
                                    setAppWidget(placement.appWidgetId, info)
                                }
                            },
                            update = { view -> view.setAppWidget(placement.appWidgetId, info) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { stackIndex = (idx - 1).coerceAtLeast(0) }) { Text("‹", color = text) }
                        Text("${idx + 1} / ${widgets.size}", color = text, modifier = Modifier.weight(1f))
                        TextButton(onClick = { stackIndex = (idx + 1).coerceAtMost(widgets.lastIndex) }) { Text("›", color = text) }
                        TextButton(onClick = {
                            host.deleteAppWidgetId(placement.appWidgetId)
                            onApply(widgets.filterNot { it.appWidgetId == placement.appWidgetId })
                        }) { Text("✕", color = text) }
                    }
                    if (stackCover) {
                        Text(stringResource(R.string.widget_cover_hint), color = text.copy(alpha = 0.65f), fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Button(onClick = {
                val allocate = host.allocateAppWidgetId()
                val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK)
                intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, allocate)
                runCatching { pickResult.launch(intent) }
            }) { Text(stringResource(R.string.add_widget)) }
        }
    }
}
