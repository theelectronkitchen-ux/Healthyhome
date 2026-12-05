package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import java.io.File

/**
 * Configures a shared Coil ImageLoader with persistent disk caching, tuned RAM caching,
 * RGB_565 decoding for opaque images, and cache-header-independent persistence so
 * Firebase Storage service & wallpaper images are never downloaded repeatedly.
 */
class HealthyHomeApplication : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "service_image_cache"))
                    .maxSizeBytes(100L * 1024L * 1024L) // 100 MB persistent image cache
                    .build()
            }
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .respectCacheHeaders(false)
            .allowRgb565(true)
            .crossfade(180)
            .build()
    }
}
