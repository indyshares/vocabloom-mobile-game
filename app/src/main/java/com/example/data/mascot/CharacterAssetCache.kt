package com.example.data.mascot

import android.content.ComponentCallbacks2
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.example.domain.model.TextureCacheStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

/**
 * Unified, byte-budgeted LRU texture cache for mascot base layers, sprite sheets, and cosmetics.
 *
 * Key properties for Adreno / Mali / PowerVR stability:
 * 1. Single unified cache holding Bitmap + ImageBitmap together (eliminates unsynced dual-cache leaks).
 * 2. Target-dimension power-of-2 downsampling (`inSampleSize`) so list thumbnails (e.g. 96-160px)
 *    decode at ~64-128 KB instead of 1 MB+ full textures.
 * 3. Preserves ARGB_8888 alpha channel for all PNGs so mascot transparency never turns opaque/black.
 * 4. Retries with doubled inSampleSize on OutOfMemoryError / decode failures and exposes real cache telemetry.
 * 5. Responds cleanly to ComponentCallbacks2.onTrimMemory / onLowMemory.
 */
class CharacterAssetCache(
    private val context: Context
) {
    private data class CachedTextureEntry(
        val bitmap: Bitmap,
        val imageBitmap: ImageBitmap,
        val byteCount: Int
    )

    private val defaultBudgetBytes = ((Runtime.getRuntime().maxMemory() / 16L)
        .coerceIn(4L * 1024L * 1024L, 16L * 1024L * 1024L)).toInt()

    @Volatile
    private var maxBudgetBytes: Int = defaultBudgetBytes

    private val hitCounter = AtomicInteger(0)
    private val missCounter = AtomicInteger(0)
    private val evictionCounter = AtomicInteger(0)
    private val decodeErrorCounter = AtomicInteger(0)
    private val trimmedCounter = AtomicInteger(0)
    private val reusedCounter = AtomicInteger(0)

    @Volatile
    private var issueListener: ((String) -> Unit)? = null

    private val cacheLock = Any()
    private val textureCache = object : LruCache<String, CachedTextureEntry>(defaultBudgetBytes) {
        override fun sizeOf(key: String, value: CachedTextureEntry): Int = value.byteCount.coerceAtLeast(1)

        override fun entryRemoved(
            evicted: Boolean,
            key: String,
            oldValue: CachedTextureEntry?,
            newValue: CachedTextureEntry?
        ) {
            if (evicted) {
                evictionCounter.incrementAndGet()
            }
        }
    }

    private val sourceModuleRoots = listOf(
        "source_game_core",
        "source_game_cosmetics",
        "source_game_animations",
        "source_game_effects",
        "source_game_scenes"
    )

    fun setIssueListener(listener: ((String) -> Unit)?) {
        issueListener = listener
    }

    fun configureBudget(newMaxBudgetBytes: Int) {
        val clamped = newMaxBudgetBytes.coerceIn(2 * 1024 * 1024, 32 * 1024 * 1024)
        maxBudgetBytes = clamped
        synchronized(cacheLock) {
            textureCache.resize(clamped)
        }
    }

    fun assetExists(relativePath: String?): Boolean {
        if (relativePath.isNullOrBlank()) return false
        if (relativePath.startsWith("vector://") || relativePath.startsWith("theme://")) return false
        val normalized = normalizeKey(relativePath)

        for (mod in sourceModuleRoots) {
            val diskFile = File(context.filesDir, "source_game/$mod/active/$normalized")
            if (diskFile.exists() && diskFile.isFile && diskFile.length() > 0L) return true
        }
        return try {
            context.assets.open("source_game/$normalized").use { true }
        } catch (_: Exception) {
            false
        }
    }

    fun getCachedImageBitmap(
        relativePath: String?,
        maxDimensionPx: Int = DEFAULT_FULL_DIMENSION_PX
    ): ImageBitmap? {
        if (relativePath.isNullOrBlank()) return null
        val cacheKey = buildCacheKey(relativePath, maxDimensionPx)
        val entry = synchronized(cacheLock) { textureCache.get(cacheKey) }
        if (entry != null && !entry.bitmap.isRecycled) {
            hitCounter.incrementAndGet()
            return entry.imageBitmap
        }
        return null
    }

    fun loadBitmapSync(
        relativePath: String?,
        maxDimensionPx: Int = DEFAULT_FULL_DIMENSION_PX,
        allowRgb565: Boolean = false
    ): Bitmap? {
        return loadOrGetEntry(relativePath, maxDimensionPx, allowRgb565)?.bitmap
    }

    fun loadImageBitmapSync(
        relativePath: String?,
        maxDimensionPx: Int = DEFAULT_FULL_DIMENSION_PX,
        allowRgb565: Boolean = false
    ): ImageBitmap? {
        return loadOrGetEntry(relativePath, maxDimensionPx, allowRgb565)?.imageBitmap
    }

    @Suppress("DEPRECATION")
    fun onTrimMemory(level: Int) {
        val currentBefore = synchronized(cacheLock) { textureCache.size() }
        if (currentBefore <= 0) return
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE ||
                level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
                level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> {
                synchronized(cacheLock) {
                    textureCache.evictAll()
                }
                trimmedCounter.incrementAndGet()
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> {
                synchronized(cacheLock) {
                    textureCache.trimToSize((maxBudgetBytes / 4).coerceAtLeast(1))
                }
                trimmedCounter.incrementAndGet()
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE -> {
                synchronized(cacheLock) {
                    textureCache.trimToSize((maxBudgetBytes / 2).coerceAtLeast(1))
                }
                trimmedCounter.incrementAndGet()
            }
        }
    }

    fun onLowMemory() {
        synchronized(cacheLock) {
            textureCache.evictAll()
        }
        trimmedCounter.incrementAndGet()
    }

    fun clear() {
        synchronized(cacheLock) {
            textureCache.evictAll()
        }
    }

    fun getStats(): TextureCacheStats = synchronized(cacheLock) {
        TextureCacheStats(
            entryCount = textureCache.snapshot().size,
            pixelMemoryBytes = textureCache.size(),
            maxBudgetBytes = maxBudgetBytes,
            hitCount = hitCounter.get(),
            missCount = missCounter.get(),
            evictions = evictionCounter.get(),
            decodeErrors = decodeErrorCounter.get(),
            trimmedCount = trimmedCounter.get(),
            reusedBitmapCount = reusedCounter.get()
        )
    }

    private fun loadOrGetEntry(
        relativePath: String?,
        maxDimensionPx: Int,
        allowRgb565: Boolean
    ): CachedTextureEntry? {
        if (relativePath.isNullOrBlank()) return null
        if (relativePath.startsWith("vector://") || relativePath.startsWith("theme://")) return null

        val key = normalizeKey(relativePath)
        val bucketPx = normalizeBucketDimension(maxDimensionPx)
        val cacheKey = "$key@$bucketPx"

        synchronized(cacheLock) {
            textureCache.get(cacheKey)?.let { existing ->
                if (!existing.bitmap.isRecycled && existing.bitmap.width > 0 && existing.bitmap.height > 0) {
                    hitCounter.incrementAndGet()
                    return existing
                }
                textureCache.remove(cacheKey)
            }
        }

        missCounter.incrementAndGet()

        val diskFile = resolveInstalledDiskFile(key)
        val decoded = if (diskFile != null) {
            decodeWithBoundsAndRetry(
                key = key,
                maxDimensionPx = bucketPx,
                allowRgb565 = allowRgb565,
                decodeBounds = { opts -> BitmapFactory.decodeFile(diskFile.absolutePath, opts) },
                decodeFull = { opts -> BitmapFactory.decodeFile(diskFile.absolutePath, opts) }
            )
        } else {
            decodeWithBoundsAndRetry(
                key = key,
                maxDimensionPx = bucketPx,
                allowRgb565 = allowRgb565,
                decodeBounds = { opts ->
                    context.assets.open("source_game/$key").use { stream ->
                        BitmapFactory.decodeStream(stream, null, opts)
                    }
                },
                decodeFull = { opts ->
                    context.assets.open("source_game/$key").use { stream ->
                        BitmapFactory.decodeStream(stream, null, opts)
                    }
                }
            )
        } ?: return null

        val entry = CachedTextureEntry(
            bitmap = decoded,
            imageBitmap = decoded.asImageBitmap(),
            byteCount = decoded.allocationByteCount.coerceAtLeast(decoded.byteCount)
        )
        synchronized(cacheLock) {
            textureCache.put(cacheKey, entry)
        }
        return entry
    }

    private fun resolveInstalledDiskFile(normalizedKey: String): File? {
        for (mod in sourceModuleRoots) {
            val diskFile = File(context.filesDir, "source_game/$mod/active/$normalizedKey")
            if (diskFile.exists() && diskFile.isFile && diskFile.length() > 0L) {
                return diskFile
            }
        }
        return null
    }

    private inline fun decodeWithBoundsAndRetry(
        key: String,
        maxDimensionPx: Int,
        allowRgb565: Boolean,
        decodeBounds: (BitmapFactory.Options) -> Bitmap?,
        decodeFull: (BitmapFactory.Options) -> Bitmap?
    ): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            decodeBounds(boundsOpts)
            val rawW = boundsOpts.outWidth
            val rawH = boundsOpts.outHeight
            if (rawW <= 0 || rawH <= 0) {
                decodeErrorCounter.incrementAndGet()
                issueListener?.invoke("Decode bounds failed for $key")
                return null
            }

            val isPngOrAlphaAsset = key.endsWith(".png", ignoreCase = true) ||
                key.endsWith(".webp", ignoreCase = true) ||
                boundsOpts.outMimeType?.contains("png", ignoreCase = true) == true
            val preferredConfig = if (allowRgb565 && !isPngOrAlphaAsset) {
                Bitmap.Config.RGB_565
            } else {
                Bitmap.Config.ARGB_8888
            }

            val initialSample = calculateInSampleSize(rawW, rawH, maxDimensionPx)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = initialSample
                inPreferredConfig = preferredConfig
                inMutable = false
            }

            try {
                val bmp = decodeFull(decodeOpts)
                if (bmp != null) return bmp
                // Retry once at half resolution
                decodeOpts.inSampleSize = (initialSample * 2).coerceAtLeast(2)
                decodeFull(decodeOpts).also { retryBmp ->
                    if (retryBmp == null) {
                        decodeErrorCounter.incrementAndGet()
                        issueListener?.invoke("Null bitmap decoding $key at sample=${decodeOpts.inSampleSize}")
                    }
                }
            } catch (oom: OutOfMemoryError) {
                synchronized(cacheLock) {
                    textureCache.trimToSize((maxBudgetBytes / 3).coerceAtLeast(1))
                }
                trimmedCounter.incrementAndGet()
                decodeOpts.inSampleSize = (initialSample * 2).coerceAtLeast(2)
                runCatching { decodeFull(decodeOpts) }.getOrNull().also { retryBmp ->
                    if (retryBmp == null) {
                        decodeErrorCounter.incrementAndGet()
                        issueListener?.invoke("OOM decoding $key: ${oom.message}")
                    }
                }
            }
        } catch (_: Exception) {
            decodeErrorCounter.incrementAndGet()
            null
        }
    }

    companion object {
        const val DEFAULT_FULL_DIMENSION_PX = 512

        @Volatile
        private var sharedInstance: CharacterAssetCache? = null

        fun getInstance(context: Context): CharacterAssetCache {
            return sharedInstance ?: synchronized(this) {
                sharedInstance ?: CharacterAssetCache(context.applicationContext).also {
                    sharedInstance = it
                }
            }
        }

        fun normalizeKey(relativePath: String): String =
            relativePath.removePrefix("assets://").removePrefix("source_game/")

        fun normalizeBucketDimension(requestedPx: Int): Int {
            val clamped = requestedPx.coerceIn(64, 2048)
            return when {
                clamped <= 96 -> 96
                clamped <= 128 -> 128
                clamped <= 192 -> 192
                clamped <= 256 -> 256
                clamped <= 384 -> 384
                clamped <= 512 -> 512
                else -> 1024
            }
        }

        fun buildCacheKey(relativePath: String, maxDimensionPx: Int): String =
            "${normalizeKey(relativePath)}@${normalizeBucketDimension(maxDimensionPx)}"

        fun calculateInSampleSize(rawWidth: Int, rawHeight: Int, maxDimensionPx: Int): Int {
            var sampleSize = 1
            val target = maxDimensionPx.coerceAtLeast(64)
            while (maxOf(rawWidth / sampleSize, rawHeight / sampleSize) > target * 1.4f) {
                sampleSize *= 2
            }
            return sampleSize.coerceAtLeast(1)
        }
    }
}

@Composable
fun rememberMascotAssetImage(
    relativePath: String?,
    maxDimensionPx: Int = CharacterAssetCache.DEFAULT_FULL_DIMENSION_PX
): ImageBitmap? {
    val context = LocalContext.current
    val cache = remember(context) { CharacterAssetCache.getInstance(context) }
    val bucketPx = CharacterAssetCache.normalizeBucketDimension(maxDimensionPx)
    var image by remember(relativePath, bucketPx) {
        mutableStateOf(cache.getCachedImageBitmap(relativePath, bucketPx))
    }

    LaunchedEffect(relativePath, bucketPx) {
        if (relativePath.isNullOrBlank() ||
            relativePath.startsWith("vector://") ||
            relativePath.startsWith("theme://")
        ) {
            image = null
            return@LaunchedEffect
        }
        val cached = cache.getCachedImageBitmap(relativePath, bucketPx)
        if (cached != null) {
            image = cached
        } else {
            val loaded = withContext(Dispatchers.IO) {
                cache.loadImageBitmapSync(relativePath, bucketPx)
            }
            image = loaded
        }
    }
    return image
}
