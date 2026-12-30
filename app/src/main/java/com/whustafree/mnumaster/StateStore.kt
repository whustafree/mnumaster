package com.whustafree.mnumaster

import android.content.Context
import java.io.File
import uniffi.mnumaster_core.Launcher

/** Guarda el estado completo (carpetas, temas, apps ocultas) en la carpeta privada de la app. */
internal object StateStore {
    private const val FILE_NAME = "state.json"

    fun load(context: Context, launcher: Launcher) {
        val file = File(context.filesDir, FILE_NAME)
        if (file.exists()) {
            runCatching { launcher.importState(file.readText()) }
        }
    }

    fun save(context: Context, launcher: Launcher) {
        val target = File(context.filesDir, FILE_NAME)
        val temp = File(context.filesDir, "$FILE_NAME.tmp")
        runCatching {
            temp.writeText(launcher.exportState())
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
        }
    }
}
