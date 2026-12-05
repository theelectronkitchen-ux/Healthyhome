package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrandMagentaPink
import com.example.ui.theme.BrandRoyalBlue
import com.example.ui.theme.HeroTaglineSoftPink

/**
 * Signature Healthy Home Healthcare edge-to-edge Pink & Blue bottom waves.
 * Matches the uploaded login/role-selection mockup and the official logo ribbon:
 *  - Left-to-center Royal Blue wave with bright sky-blue crest highlight.
 *  - Center-to-right overlapping Magenta Pink wave with soft pink crest highlight.
 *
 * Extends cleanly underneath the system navigation bar inset when [includeSystemNavInset] is true.
 */
@Composable
fun BrandBottomWaveOverlay(
    modifier: Modifier = Modifier,
    waveHeight: Dp = 74.dp,
    includeSystemNavInset: Boolean = true
) {
    val navInsetBottom = if (includeSystemNavInset) {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    } else {
        0.dp
    }
    val totalHeight = waveHeight + navInsetBottom

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeight)
            .testTag("brand_bottom_wave_overlay")
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Reference vertical baseline for the wave crests (leaves room for gesture bar below)
        val waveSpan = waveHeight.toPx().coerceAtMost(h)
        val topY = h - waveSpan

        // 1. Left-to-Center Royal Blue Wave (sweeps down from left edge toward bottom-right)
        val blueFillPath = Path().apply {
            moveTo(0f, topY + waveSpan * 0.06f)
            cubicTo(
                w * 0.16f, topY + waveSpan * 0.48f,
                w * 0.40f, topY + waveSpan * 0.80f,
                w * 0.78f, topY + waveSpan * 0.72f
            )
            lineTo(w, topY + waveSpan * 0.66f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }

        drawPath(
            path = blueFillPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF42B5FF),
                    Color(0xFF0E86E5),
                    Color(0xFF0557B8)
                ),
                start = Offset(0f, topY),
                end = Offset(w * 0.72f, h)
            )
        )

        // Glossy light-sky upper crest ribbon on the Blue wave
        val blueHighlightPath = Path().apply {
            moveTo(0f, topY + waveSpan * 0.06f)
            cubicTo(
                w * 0.16f, topY + waveSpan * 0.48f,
                w * 0.40f, topY + waveSpan * 0.80f,
                w * 0.78f, topY + waveSpan * 0.72f
            )
            cubicTo(
                w * 0.42f, topY + waveSpan * 0.90f,
                w * 0.14f, topY + waveSpan * 0.62f,
                0f, topY + waveSpan * 0.24f
            )
            close()
        }
        drawPath(
            path = blueHighlightPath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFF8CD6FF).copy(alpha = 0.88f),
                    Color(0xFF39A9FF).copy(alpha = 0.55f),
                    Color.Transparent
                ),
                startX = 0f,
                endX = w * 0.70f
            )
        )

        // 2. Center-to-Right Magenta Pink Wave (sweeps upward across the blue wave to right edge)
        val pinkFillPath = Path().apply {
            moveTo(w * 0.12f, h)
            cubicTo(
                w * 0.36f, topY + waveSpan * 0.86f,
                w * 0.56f, topY + waveSpan * 0.36f,
                w * 0.78f, topY + waveSpan * 0.12f
            )
            cubicTo(
                w * 0.88f, topY + waveSpan * 0.02f,
                w * 0.95f, topY + waveSpan * 0.05f,
                w, topY + waveSpan * 0.14f
            )
            lineTo(w, h)
            close()
        }

        drawPath(
            path = pinkFillPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFF3FA4),
                    BrandMagentaPink,
                    Color(0xFFB8005B)
                ),
                start = Offset(w * 0.30f, topY),
                end = Offset(w, h)
            )
        )

        // Soft glossy pink crest highlight ribbon along the upper curve of the Pink wave
        val pinkHighlightPath = Path().apply {
            moveTo(w * 0.18f, h)
            cubicTo(
                w * 0.40f, topY + waveSpan * 0.82f,
                w * 0.58f, topY + waveSpan * 0.34f,
                w * 0.78f, topY + waveSpan * 0.12f
            )
            cubicTo(
                w * 0.88f, topY + waveSpan * 0.02f,
                w * 0.95f, topY + waveSpan * 0.05f,
                w, topY + waveSpan * 0.14f
            )
            lineTo(w, topY + waveSpan * 0.28f)
            cubicTo(
                w * 0.93f, topY + waveSpan * 0.17f,
                w * 0.86f, topY + waveSpan * 0.15f,
                w * 0.76f, topY + waveSpan * 0.25f
            )
            cubicTo(
                w * 0.57f, topY + waveSpan * 0.45f,
                w * 0.41f, topY + waveSpan * 0.88f,
                w * 0.24f, h
            )
            close()
        }
        drawPath(
            path = pinkHighlightPath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFFF90CE).copy(alpha = 0.75f),
                    Color(0xFFFFB2DF).copy(alpha = 0.85f)
                ),
                startX = w * 0.25f,
                endX = w
            )
        )

        // Crisp luminous rim strokes for high-DPI sharpness
        val blueRim = Path().apply {
            moveTo(0f, topY + waveSpan * 0.06f)
            cubicTo(
                w * 0.16f, topY + waveSpan * 0.48f,
                w * 0.34f, topY + waveSpan * 0.74f,
                w * 0.52f, topY + waveSpan * 0.78f
            )
        }
        drawPath(
            path = blueRim,
            color = Color(0xFFB8E6FF).copy(alpha = 0.65f),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )

        val pinkRim = Path().apply {
            moveTo(w * 0.26f, topY + waveSpan * 0.92f)
            cubicTo(
                w * 0.48f, topY + waveSpan * 0.60f,
                w * 0.64f, topY + waveSpan * 0.26f,
                w * 0.79f, topY + waveSpan * 0.11f
            )
            cubicTo(
                w * 0.89f, topY + waveSpan * 0.02f,
                w * 0.95f, topY + waveSpan * 0.05f,
                w, topY + waveSpan * 0.14f
            )
        }
        drawPath(
            path = pinkRim,
            color = Color(0xFFFFB5DF).copy(alpha = 0.72f),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * Compact signature Pink & Blue wave ribbon used across dashboards, navigation bars,
 * registration screens, and admin sub-screens so the whole app shares the same cohesive brand motif
 * without obstructing content or touch targets.
 */
@Composable
fun BrandSubtleWaveRibbon(
    modifier: Modifier = Modifier,
    height: Dp = 12.dp
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .testTag("brand_subtle_wave_ribbon")
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Left-to-right Blue wave
        val bluePath = Path().apply {
            moveTo(0f, h * 0.12f)
            cubicTo(
                w * 0.20f, h * 0.65f,
                w * 0.45f, h * 0.92f,
                w * 0.75f, h * 0.72f
            )
            lineTo(w, h * 0.60f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = bluePath,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF33A8FF), BrandRoyalBlue, Color(0xFF055494))
            )
        )

        // Sweeping Magenta Pink wave overlapping on the right
        val pinkPath = Path().apply {
            moveTo(w * 0.22f, h)
            cubicTo(
                w * 0.46f, h * 0.82f,
                w * 0.66f, h * 0.20f,
                w * 0.86f, h * 0.10f
            )
            cubicTo(
                w * 0.93f, h * 0.06f,
                w * 0.97f, h * 0.14f,
                w, h * 0.22f
            )
            lineTo(w, h)
            close()
        }
        drawPath(
            path = pinkPath,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFFF4DA6), BrandMagentaPink, Color(0xFFC20060)),
                startX = w * 0.22f,
                endX = w
            )
        )
    }
}

/**
 * Branded deep-navy loading splash screen with the official logo and Pink & Blue bottom waves.
 */
@Composable
fun BrandSplashLoadingScreen(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF071A38),
                        Color(0xFF0A2652),
                        Color(0xFF061630)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BrandLogoBadge(size = 104.dp, showBorder = true)
            Text(
                text = "Healthy Home Healthcare",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "Your Health Comes First!",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = HeroTaglineSoftPink
            )
            Spacer(Modifier.height(8.dp))
            CircularProgressIndicator(
                color = Color(0xFF42B5FF),
                trackColor = Color.White.copy(alpha = 0.16f)
            )
        }

        BrandBottomWaveOverlay(
            modifier = Modifier.align(Alignment.BottomCenter),
            waveHeight = 76.dp,
            includeSystemNavInset = true
        )
    }
}
