package com.whustafree.mnumaster

import android.content.pm.PackageManager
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

/** Caché en memoria de iconos para no decodificarlos en cada recomposición. */
internal object AppIcons {
    private val cache: SnapshotStateMap<String, ImageBitmap> = mutableStateMapOf()
    private val mutex = Mutex()

    fun get(packageName: String): State<ImageBitmap?> = object : State<ImageBitmap?> {
        override val value: ImageBitmap? get() = cache[packageName]
    }

    suspend fun ensure(pm: PackageManager, packages: Collection<String>) {
        val missing = packages.filter { !cache.containsKey(it) }
        if (missing.isEmpty()) return
        withContext(Dispatchers.IO) {
            mutex.withLock {
                missing.forEach { pkg ->
                    runCatching {
                        cache[pkg] = pm.getApplicationIcon(pkg).toBitmap(144, 144).asImageBitmap()
                    }
                }
            }
        }
    }
}
