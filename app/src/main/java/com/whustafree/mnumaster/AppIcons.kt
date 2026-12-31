package com.whustafree.mnumaster

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/** Caché de iconos en memoria y en disco para acelerar el arranque del launcher. */
internal object AppIcons {
    private val cache: SnapshotStateMap<String, ImageBitmap> = mutableStateMapOf()
    private val mutex = Mutex()

    fun get(packageName: String): State<ImageBitmap?> = object : State<ImageBitmap?> {
        override val value: ImageBitmap? get() = cache[packageName]
    }

    suspend fun ensure(context: Context, pm: PackageManager, packages: Collection<String>) {
        val missing = packages.filter { !cache.containsKey(it) }
        if (missing.isEmpty()) return
        val dir = File(context.cacheDir, "icons").apply { mkdirs() }
        withContext(Dispatchers.IO) {
            mutex.withLock {
                missing.forEach { pkg ->
                    val file = File(dir, "${pkg.replace(Regex("[^A-Za-z0-9._-]"), "_")}.png")
                    val bitmap = readDisk(file)
                        ?: runCatching {
                            pm.getApplicationIcon(pkg).toBitmap(144, 144).also { saveDisk(it, file) }
                        }.getOrNull()
                    if (bitmap != null) cache[pkg] = bitmap.asImageBitmap()
                }
            }
        }
    }

    private fun readDisk(file: File): Bitmap? = runCatching {
        if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
    }.getOrNull()

    private fun saveDisk(bitmap: Bitmap, file: File) {
        runCatching { FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }
}
