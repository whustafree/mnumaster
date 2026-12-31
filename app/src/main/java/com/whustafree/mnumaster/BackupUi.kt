package com.whustafree.mnumaster

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uniffi.mnumaster_core.GlassThemeView
import uniffi.mnumaster_core.Launcher

@Composable
internal fun BackupSheet(
    launcher: Launcher,
    theme: GlassThemeView?,
    onRestored: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val text = GlassPalette.text(theme)
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.use {
                it.write(launcher.exportState().toByteArray())
            }
            Toast.makeText(context, "Copia creada", Toast.LENGTH_SHORT).show()
        }
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            launcher.importState(json)
            Toast.makeText(context, "Configuración restaurada", Toast.LENGTH_SHORT).show()
            onRestored()
        }.onFailure {
            Toast.makeText(context, "Archivo no válido", Toast.LENGTH_SHORT).show()
        }
    }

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
                .padding(top = 280.dp)
                .clickable(enabled = false) {},
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(stringResource(R.string.backup_title), color = text, fontSize = 21.sp)
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.backup_privacy), color = text.copy(alpha = 0.8f), fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { save.launch("mnumaster-backup.json") }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.create_backup))
                }
                TextButton(onClick = { load.launch(arrayOf("application/json", "*/*")) }) {
                    Text(stringResource(R.string.restore_backup), color = text)
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = text) }
            }
        }
    }
}
