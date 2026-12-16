package dev.luna.easytouch.util

import android.content.Context
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

object AppIconCache {

    private val cache = object : LruCache<String, ImageBitmap>(256) {}
    private val decodeGate = Semaphore(3)

    fun peek(packageName: String): ImageBitmap? = cache.get(packageName)

    suspend fun load(context: Context, packageName: String): ImageBitmap? {
        peek(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            peek(packageName)?.let { return@withContext it }
            decodeGate.withPermit {
                peek(packageName)?.let { return@withPermit it }
                runCatching {
                    val drawable = context.applicationContext.packageManager
                        .getApplicationIcon(packageName)
                    drawable.toBitmap(width = 96, height = 96).asImageBitmap()
                }.getOrNull()?.also { cache.put(packageName, it) }
            }
        }
    }
}
