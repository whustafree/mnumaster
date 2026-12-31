package com.whustafree.mnumaster

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.UserManager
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uniffi.mnumaster_core.GlassThemeView
import uniffi.mnumaster_core.Launcher

internal fun hasPrivateSpace(context: Context): Boolean = runCatching {
    val um = context.getSystemService(Context.USER_SERVICE) as UserManager
    um.userProfiles.size > 1
}.getOrDefault(false)

/** Solicita PIN o biometría antes de mostrar las apps ocultas. */
@Composable
internal fun PinGateSheet(
    launcher: Launcher,
    theme: GlassThemeView?,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val text = GlassPalette.text(theme)
    val unlockLabel = stringResource(R.string.unlock_hidden)
    val deviceUnlock = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == android.app.Activity.RESULT_OK) onUnlocked()
    }
    fun tryBiometric() {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val intent = km?.createConfirmDeviceCredentialIntent("mnumaster", unlockLabel)
        if (intent != null) deviceUnlock.launch(intent)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        GlassBox(
            theme = theme,
            radius = 28.dp,
            tintOverride = GlassPalette.sheetTint(theme),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clickable(enabled = false) {},
        ) {
            Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.unlock_hidden), color = text, fontSize = 20.sp)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 4) { pin = it; error = false } },
                    label = { Text(stringResource(R.string.pin_hint)) },
                    visualTransformation = PasswordVisualTransformation(),
                    isError = error,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error) Text(stringResource(R.string.wrong_pin), color = Color(0xFFFF8A80), fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = {
                        if (launcher.verifyPrivatePin(pin)) onUnlocked() else error = true
                    }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.accept)) }
                    TextButton(onClick = { tryBiometric() }) { Text("👆", color = text) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = text) }
            }
        }
    }
}

/** Ajustes de PIN y acceso al Espacio Privado del sistema. */
@Composable
internal fun SecuritySetupSheet(
    launcher: Launcher,
    theme: GlassThemeView?,
    onDismiss: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var hasPin by remember { mutableStateOf(launcher.hasPrivatePin()) }
    val context = LocalContext.current
    val text = GlassPalette.text(theme)
    val privateSpace = hasPrivateSpace(context)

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
                .padding(top = 200.dp)
                .clickable(enabled = false) {},
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(stringResource(R.string.pin_security), color = text, fontSize = 20.sp)
                Text(
                    stringResource(if (hasPin) R.string.pin_on else R.string.pin_off),
                    color = text.copy(alpha = 0.8f), fontSize = 13.sp,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 4) { pin = it; error = false } },
                    label = { Text(stringResource(R.string.pin_hint)) },
                    visualTransformation = PasswordVisualTransformation(),
                    isError = error,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error) Text(stringResource(R.string.pin_error), color = Color(0xFFFF8A80), fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = {
                        val ok = runCatching { launcher.setPrivatePin(pin); true }.getOrElse { error = true; false }
                        if (ok) { hasPin = true; pin = ""; onDismiss() }
                    }) { Text(stringResource(R.string.save)) }
                    if (hasPin) {
                        TextButton(onClick = { launcher.clearPrivatePin(); hasPin = false; pin = "" }) {
                            Text(stringResource(R.string.remove_pin), color = text)
                        }
                    }
                }
                if (privateSpace) {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.private_space_available), color = text, fontSize = 13.sp)
                    TextButton(onClick = {
                        runCatching {
                            context.startActivity(android.content.Intent("android.settings.PRIVATE_SPACE_SETTINGS"))
                        }
                    }) { Text(stringResource(R.string.private_space_open), color = text) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = text) }
            }
        }
    }
}
