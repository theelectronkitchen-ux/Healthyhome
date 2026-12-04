package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ErrorResult
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.AppWallpaper
import com.example.ui.theme.HealthyHomeThemeTokens
import java.util.Calendar
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withTimeoutOrNull

enum class GreetingPeriod {
    MORNING,
    AFTERNOON,
    EVENING
}

/**
 * Pure, testable time-of-day greeting formatter based on local device clock:
 * - 5:00 AM to 11:59 AM  -> Good Morning
 * - 12:00 PM to 4:59 PM  -> Good Afternoon
 * - 5:00 PM to 4:59 AM   -> Good Evening
 */
object GreetingTimeHelper {
    fun periodForHour(hour24: Int): GreetingPeriod {
        val normalized = ((hour24 % 24) + 24) % 24
        return when (normalized) {
            in 5..11 -> GreetingPeriod.MORNING
            in 12..16 -> GreetingPeriod.AFTERNOON
            else -> GreetingPeriod.EVENING
        }
    }

    fun greetingPrefix(hour24: Int, isHindi: Boolean): String {
        return when (periodForHour(hour24)) {
            GreetingPeriod.MORNING -> if (isHindi) "सुप्रभात" else "Good Morning"
            GreetingPeriod.AFTERNOON -> if (isHindi) "शुभ दोपहर" else "Good Afternoon"
            GreetingPeriod.EVENING -> if (isHindi) "शुभ संध्या" else "Good Evening"
        }
    }

    fun formatGreeting(hour24: Int, displayName: String, fallbackName: String, isHindi: Boolean): String {
        val safeName = displayName.trim().ifBlank { fallbackName }
        return "${greetingPrefix(hour24, isHindi)}, $safeName!"
    }
}

/**
 * Pure, testable wallpaper rotation selection helpers shared by Patient and Nurse dashboards.
 */
object WallpaperRotationLogic {
    const val DEFAULT_INTERVAL_MS = 5_000L
    const val DEFAULT_SLIDE_DURATION_MS = 700

    fun filterActiveWallpapers(
        wallpapers: List<AppWallpaper>,
        failedUrls: Set<String> = emptySet()
    ): List<AppWallpaper> =
        wallpapers
            .filter { it.active && it.imageUrl.isNotBlank() && it.imageUrl !in failedUrls }
            .sortedWith(
                compareBy<AppWallpaper> { it.sortOrder }
                    .thenBy { it.createdAt?.seconds ?: 0L }
            )

    fun nextIndex(currentIndex: Int, size: Int): Int {
        if (size <= 1) return 0
        val safeCurrent = currentIndex.coerceIn(0, size - 1)
        return (safeCurrent + 1) % size
    }

    fun shouldAnimate(activeCount: Int): Boolean = activeCount > 1
}

/**
 * Tracks the local device hour (0..23) and automatically refreshes on minute boundaries
 * and lifecycle resume so the greeting switches seamlessly without logout or app restart.
 */
@Composable
fun rememberCurrentHour24(isActive: Boolean = true): Int {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    var currentHour by remember {
        mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isResumed = true
                    currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    isResumed = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isActive, isResumed) {
        if (!isActive || !isResumed) return@LaunchedEffect
        while (isActive) {
            currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val nowMs = System.currentTimeMillis()
            val millisUntilNextMinute = (60_000L - (nowMs % 60_000L) + 250L).coerceIn(1_000L, 60_500L)
            delay(millisUntilNextMinute)
        }
    }

    return currentHour
}

/**
 * Background-only horizontal sliding wallpaper layer (Right -> Left) for Patient and Nurse greeting banners.
 *
 * Behavior:
 * - 0 active wallpapers (or all failed): renders the existing default hero artwork and dark-teal gradient.
 * - 1 active wallpaper: renders it statically (center-crop, cached) without unnecessary animation.
 * - 2+ active wallpapers: displays each image for 5s, preloads the next image into Coil's cache,
 *   then slides outgoing left and incoming from the right simultaneously over 700ms in an infinite loop.
 * - Pauses automatically when the dashboard tab is hidden or the app goes into the background.
 * - Foreground banner content is kept completely separate so it never slides, fades, or shifts.
 */
@Composable
fun SlidingWallpaperBackground(
    wallpapers: List<AppWallpaper>,
    isVisible: Boolean,
    modifier: Modifier = Modifier,
    intervalMillis: Long = WallpaperRotationLogic.DEFAULT_INTERVAL_MS,
    slideDurationMillis: Int = WallpaperRotationLogic.DEFAULT_SLIDE_DURATION_MS
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isLifecycleResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isLifecycleResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isLifecycleResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Track URLs that failed to load so they are skipped gracefully; clear failures when admin list changes
    val failedUrls = remember { mutableStateMapOf<String, Boolean>() }
    val rawUrlsSignature = remember(wallpapers) {
        wallpapers.joinToString("|") { "${it.id}:${it.imageUrl}:${it.active}:${it.sortOrder}" }
    }
    LaunchedEffect(rawUrlsSignature) {
        val currentUrls = wallpapers.mapTo(hashSetOf()) { it.imageUrl }
        failedUrls.keys.toList().forEach { url ->
            if (url !in currentUrls) failedUrls.remove(url)
        }
    }

    val activeWallpapers = remember(wallpapers, failedUrls.size) {
        WallpaperRotationLogic.filterActiveWallpapers(wallpapers, failedUrls.keys)
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    var incomingIndex by remember { mutableStateOf<Int?>(null) }
    val slideProgress = remember { Animatable(0f) }

    val activeSignature = remember(activeWallpapers) {
        activeWallpapers.joinToString("|") { "${it.id}:${it.imageUrl}" }
    }

    // Keep index valid whenever Admin adds, deactivates, deletes, or reorders wallpapers live
    LaunchedEffect(activeSignature) {
        incomingIndex = null
        slideProgress.snapTo(0f)
        currentIndex = if (activeWallpapers.isEmpty()) 0
        else currentIndex.coerceIn(0, activeWallpapers.lastIndex)

        // Warm Coil memory/disk cache for immediate first & second frames
        activeWallpapers.take(2).forEach { wp ->
            val req = ImageRequest.Builder(context)
                .data(wp.imageUrl)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .build()
            context.imageLoader.enqueue(req)
        }
    }

    val canAnimate = isVisible && isLifecycleResumed && WallpaperRotationLogic.shouldAnimate(activeWallpapers.size)

    // Continuous Right-to-Left horizontal sliding loop (5s dwell + 700ms simultaneous dual-layer slide)
    LaunchedEffect(activeSignature, canAnimate, intervalMillis, slideDurationMillis) {
        if (!canAnimate) {
            incomingIndex = null
            slideProgress.snapTo(0f)
            return@LaunchedEffect
        }

        while (isActive && activeWallpapers.size > 1) {
            val safeCurr = currentIndex.coerceIn(0, activeWallpapers.lastIndex)
            val nextIdx = WallpaperRotationLogic.nextIndex(safeCurr, activeWallpapers.size)
            val nextUrl = activeWallpapers[nextIdx].imageUrl

            // Preload next wallpaper in the background during the 5-second display interval
            val preloadRequest = ImageRequest.Builder(context)
                .data(nextUrl)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .build()
            context.imageLoader.enqueue(preloadRequest)

            delay(intervalMillis)

            if (!isActive || activeWallpapers.size <= 1) break

            // Ensure incoming image is decoded in memory cache before starting the slide to prevent flicker
            val loadResult = withTimeoutOrNull(2_000L) {
                context.imageLoader.execute(preloadRequest)
            }
            if (loadResult is ErrorResult) {
                failedUrls[nextUrl] = true
                continue
            }

            incomingIndex = nextIdx
            slideProgress.snapTo(0f)
            slideProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = slideDurationMillis,
                    easing = FastOutSlowInEasing
                )
            )
            currentIndex = nextIdx
            incomingIndex = null
            slideProgress.snapTo(0f)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("sliding_wallpaper_background")
    ) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)

        // Base fallback layer: existing default hero artwork ensures zero blank frames while loading or if empty
        Image(
            painter = painterResource(id = R.drawable.img_hero_care),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        if (activeWallpapers.isNotEmpty()) {
            val safeCurrIdx = currentIndex.coerceIn(0, activeWallpapers.lastIndex)
            val currentWallpaper = activeWallpapers[safeCurrIdx]
            val progress = slideProgress.value
            val isSliding = incomingIndex != null

            // Background Layer 1: Current wallpaper (static when resting, slides smoothly to the LEFT during transition)
            val currentRequest = remember(currentWallpaper.imageUrl) {
                ImageRequest.Builder(context)
                    .data(currentWallpaper.imageUrl)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = currentRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { failedUrls[currentWallpaper.imageUrl] = true },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = if (isSliding) -widthPx * progress else 0f
                    }
                    .testTag("sliding_wallpaper_current_layer")
            )

            // Background Layer 2: Next wallpaper entering simultaneously from the RIGHT side
            val targetIncomingIdx = incomingIndex
            if (targetIncomingIdx != null && targetIncomingIdx in activeWallpapers.indices) {
                val incomingWallpaper = activeWallpapers[targetIncomingIdx]
                val incomingRequest = remember(incomingWallpaper.imageUrl) {
                    ImageRequest.Builder(context)
                        .data(incomingWallpaper.imageUrl)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = incomingRequest,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onError = { failedUrls[incomingWallpaper.imageUrl] = true },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = widthPx * (1f - progress)
                        }
                        .testTag("sliding_wallpaper_incoming_layer")
                )
            }
        }

        // Fixed brand-aligned Royal Blue transparent overlay preserving crisp foreground readability over every wallpaper
        val extColors = HealthyHomeThemeTokens.colors
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        if (activeWallpapers.isNotEmpty()) {
                            extColors.heroWallpaperOverlay
                        } else {
                            extColors.heroFallbackOverlay
                        }
                    )
                )
        )
    }
}
