package com.whustafree.mnumaster

import android.content.Context
import java.io.File
import uniffi.mnumaster_core.Launcher

/** Abre y guarda el estado del launcher en SQLite, en la carpeta privada de la app. */
internal object StateStore {
    private const val DB_NAME = "mnumaster.db"

    fun dbPath(context: Context): String = File(context.filesDir, DB_NAME).absolutePath

    fun open(context: Context): Launcher = Launcher.open(dbPath(context))

    fun save(context: Context, launcher: Launcher) {
        runCatching { launcher.persistTo(dbPath(context)) }
    }
}

internal fun currentLocaleTag(context: Context): String =
    context.resources.configuration.locales.get(0)?.toLanguageTag() ?: "es-ES"
