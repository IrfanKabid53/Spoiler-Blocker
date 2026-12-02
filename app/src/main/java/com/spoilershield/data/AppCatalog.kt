package com.spoilershield.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledApp(val pkg: String, val label: String)

object AppCatalog {
    /** Detects launchable apps actually installed on the device. */
    suspend fun load(ctx: Context): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(intent, 0)
            .map { InstalledApp(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .filter { it.pkg != ctx.packageName }
            .distinctBy { it.pkg }
            .sortedBy { it.label.lowercase() }
    }
}

object IconCache {
    private val cache = object : LruCache<String, Bitmap>(64) {}

    suspend fun get(ctx: Context, pkg: String): ImageBitmap? = withContext(Dispatchers.Default) {
        cache.get(pkg)?.let { return@withContext it.asImageBitmap() }
        runCatching {
            val bmp = ctx.packageManager.getApplicationIcon(pkg).toBitmap(96, 96)
            cache.put(pkg, bmp)
            bmp.asImageBitmap()
        }.getOrNull()
    }
}
