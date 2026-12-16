package dev.luna.easytouch.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.LruCache
import java.text.Collator

data class AppEntry(
    val packageName: String,
    val label: String,
)

data class AppMetadata(
    val label: String?,
    val installed: Boolean,
)

object AppRepository {

    private val metadataCache = object : LruCache<String, AppMetadata>(256) {}

    @Suppress("DEPRECATION")
    fun loadApps(context: Context): List<AppEntry> {
        val manager = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = manager.queryIntentActivities(intent, 0)
        val collator = Collator.getInstance()
        return resolved.asSequence()
            .filter { it.activityInfo.packageName != context.packageName }
            .map {
                AppEntry(
                    packageName = it.activityInfo.packageName,
                    label = it.loadLabel(manager).toString(),
                )
            }
            .distinctBy { it.packageName }
            .sortedWith { left, right -> collator.compare(left.label, right.label) }
            .toList()
    }

    fun peekMetadata(packageName: String): AppMetadata? = metadataCache.get(packageName)

    fun metadata(context: Context, packageName: String): AppMetadata {
        peekMetadata(packageName)?.let { return it }
        val packageManager = context.applicationContext.packageManager
        val info = runCatching { packageManager.getApplicationInfo(packageName, 0) }.getOrNull()
        val metadata = if (info != null) {
            AppMetadata(
                label = runCatching { packageManager.getApplicationLabel(info).toString() }.getOrNull(),
                installed = true,
            )
        } else {
            AppMetadata(label = null, installed = false)
        }
        if (metadata.installed) metadataCache.put(packageName, metadata)
        return metadata
    }
}
