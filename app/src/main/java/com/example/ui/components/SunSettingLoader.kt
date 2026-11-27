package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalEveThemeState
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.SunsetCoralDeep
import com.example.ui.theme.SunsetCream
import com.example.ui.theme.SunsetMarigold
import com.example.ui.theme.SunsetTerracotta
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class TwilightStar(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val phaseOffset: Float
)

private val NightStars = listOf(
    TwilightStar(0.12f, 0.16f, 1.1f, 0.0f),
    TwilightStar(0.24f, 0.30f, 0.85f, 0.9f),
    TwilightStar(0.36f, 0.14f, 1.25f, 1.7f),
    TwilightStar(0.51f, 0.12f, 0.9f, 2.4f),
    TwilightStar(0.67f, 0.22f, 1.3f, 0.5f),
    TwilightStar(0.79f, 0.14f, 0.95f, 1.9f),
    TwilightStar(0.89f, 0.28f, 1.1f, 2.8f),
    TwilightStar(0.18f, 0.48f, 0.8f, 1.2f),
    TwilightStar(0.83f, 0.45f, 0.85f, 2.1f)
)

@Composable
fun SunsetHorizonProgressBar(
    isLoading: Boolean,
    progress: Int,
    modifier: Modifier = Modifier
) {
    val themeState = LocalEveThemeState.current
    val animatedProgress by animateFloatAsState(
        targetValue = if (isLoading) (progress.coerceIn(5, 98) / 100f) else 1f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "horizon_progress"
    )

    AnimatedVisibility(
        visible = isLoading,
        enter = fadeIn(tween(140)),
        exit = fadeOut(tween(260)),
        modifier = modifier
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .testTag("sunset_progress_bar")
        ) {
            val trackColor = when {
                themeState.isPureBlack -> ObsidianBlack
                themeState.isDark -> Color(0xFF1A0F0A)
                else -> SunsetCream.copy(alpha = 0.6f)
            }
            drawRect(color = trackColor, size = size)

            val fillWidth = size.width * animatedProgress
            if (fillWidth > 0f) {
                val gradientColors = if (themeState.isDark) {
                    listOf(Color(0xFF5A210F), SunsetTerracotta, SunsetMarigold)
                } else {
                    listOf(SunsetMarigold, SunsetAmber, SunsetTerracotta)
                }
                drawRect(
                    brush = Brush.horizontalGradient(colors = gradientColors),
                    size = Size(fillWidth, size.height)
                )

                val sunX = fillWidth.coerceIn(4f, size.width - 4f)
                val sunY = size.height * 0.5f
                drawCircle(
                    color = if (themeState.isDark) {
                        SunsetTerracotta.copy(alpha = 0.55f)
                    } else {
                        SunsetTerracotta.copy(alpha = 0.35f)
                    },
                    radius = size.height * 2.2f,
                    center = Offset(sunX, sunY)
                )
                drawCircle(
                    color = SunsetMarigold,
                    radius = size.height * 0.95f,
                    center = Offset(sunX, sunY)
                )
            }
        }
    }
}

@Composable
fun SunSettingLoadingBanner(
    isLoading: Boolean,
    progress: Int,
    domain: String,
    blockedCount: Int,
    modifier: Modifier = Modifier
) {
    val themeState = LocalEveThemeState.current
    val isDark = themeState.isDark
    val isPureBlack = themeState.isPureBlack

    val infiniteTransition = rememberInfiniteTransition(label = "sunset_anim")

    val cyclePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sun_descent_cycle"
    )

    val raySweep by infiniteTransition.animateFloat(
        initialValue = -0.07f,
        targetValue = 0.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sun_ray_sweep"
    )

    val twinklePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "star_twinkle"
    )

    val progressFraction by animateFloatAsState(
        targetValue = (progress.coerceIn(0, 100) / 100f),
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "sun_progress_descent"
    )

    AnimatedVisibility(
        visible = isLoading,
        enter = expandVertically(tween(220)) + fadeIn(tween(180)),
        exit = shrinkVertically(tween(240)) + fadeOut(tween(180)),
        modifier = modifier
    ) {
        val bannerBg = when {
            isPureBlack -> Color(0xFF060505)
            isDark -> Color(0xFF1D110C)
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        }
        val bannerBorder = when {
            isPureBlack -> Color(0xFF2B1B14)
            isDark -> Color(0xFF472C1F)
            else -> MaterialTheme.colorScheme.outlineVariant
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("sun_setting_banner"),
            shape = RoundedCornerShape(18.dp),
            color = bannerBg,
            border = BorderStroke(1.dp, bannerBorder),
            tonalElevation = if (isDark) 0.dp else 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // High-craft Sunset / Black-Mode Twilight Horizon Canvas
                val canvasBackdrop = when {
                    isPureBlack -> ObsidianBlack
                    isDark -> Color(0xFF120906)
                    else -> SunsetCream
                }

                Box(
                    modifier = Modifier
                        .size(width = 88.dp, height = 54.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(canvasBackdrop)
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height
                        val horizonY = h * 0.78f
                        val centerX = w * 0.5f

                        val descent = (progressFraction * 0.58f + cyclePhase * 0.42f).coerceIn(0f, 1f)

                        // 1. Sky backdrop (Pitch Black / Night gradient in Black mode, Warm Cream in Sunset mode)
                        if (isDark) {
                            val topSky = if (isPureBlack) ObsidianBlack else Color(0xFF120906)
                            val horizonGlow = lerp(
                                Color(0xFF522010),
                                Color(0xFF1C0C08),
                                descent * 0.6f
                            )
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(topSky, topSky, horizonGlow),
                                    startY = 0f,
                                    endY = horizonY
                                ),
                                size = Size(w, horizonY)
                            )
                        } else {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(SunsetCream, Color(0xFFF9E6CE), Color(0xFFF8D6B0)),
                                    startY = 0f,
                                    endY = horizonY
                                ),
                                size = Size(w, horizonY)
                            )
                        }

                        // 2. Above-horizon elements: Twinkling Stars (Dark/Black Mode), Sunburst Rays, Setting Sun
                        clipRect(left = 0f, top = 0f, right = w, bottom = horizonY) {
                            // Night stars appear vividly in Black / Dark Mode
                            if (isDark) {
                                val starVisibility = (0.35f + descent * 0.65f).coerceIn(0.3f, 1f)
                                NightStars.forEach { star ->
                                    val twinkle = 0.45f + 0.55f * ((sin(twinklePhase + star.phaseOffset) + 1f) * 0.5f)
                                    drawCircle(
                                        color = Color(0xFFFFE6C7).copy(alpha = starVisibility * twinkle),
                                        radius = star.radiusDp.dp.toPx(),
                                        center = Offset(w * star.xFraction, horizonY * star.yFraction)
                                    )
                                }
                            }

                            // Radiating Retro Sunburst Rays
                            val rayCount = 13
                            val rayRadius = w * 1.35f
                            val rayOrigin = Offset(centerX, horizonY)
                            val step = PI.toFloat() / rayCount

                            for (i in 0 until rayCount) {
                                val startAngle = PI.toFloat() + (i * step) + raySweep
                                val endAngle = startAngle + step * 0.50f
                                val rayColor = if (isDark) {
                                    when (i % 3) {
                                        0 -> SunsetTerracotta.copy(alpha = 0.34f - descent * 0.14f)
                                        1 -> SunsetMarigold.copy(alpha = 0.24f - descent * 0.10f)
                                        else -> SunsetCoralDeep.copy(alpha = 0.28f - descent * 0.12f)
                                    }
                                } else {
                                    when (i % 3) {
                                        0 -> SunsetTerracotta.copy(alpha = 0.85f)
                                        1 -> SunsetMarigold.copy(alpha = 0.85f)
                                        else -> SunsetAmber.copy(alpha = 0.85f)
                                    }
                                }
                                val path = Path().apply {
                                    moveTo(rayOrigin.x, rayOrigin.y)
                                    lineTo(
                                        rayOrigin.x + rayRadius * cos(startAngle),
                                        rayOrigin.y + rayRadius * sin(startAngle)
                                    )
                                    lineTo(
                                        rayOrigin.x + rayRadius * cos(endAngle),
                                        rayOrigin.y + rayRadius * sin(endAngle)
                                    )
                                    close()
                                }
                                if (isDark) {
                                    drawPath(
                                        path = path,
                                        brush = Brush.radialGradient(
                                            colors = listOf(rayColor, Color.Transparent),
                                            center = rayOrigin,
                                            radius = w * 0.85f
                                        )
                                    )
                                } else {
                                    drawPath(path = path, color = rayColor)
                                }
                            }

                            // Setting Sun Orb Position
                            val sunRadius = h * 0.38f
                            val sunStartY = horizonY - sunRadius * 0.82f
                            val sunEndY = horizonY + sunRadius * 0.38f
                            val sunCenterY = sunStartY + (sunEndY - sunStartY) * descent

                            // Atmospheric Solar Halo
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = if (isDark) {
                                        listOf(
                                            SunsetTerracotta.copy(alpha = 0.55f),
                                            SunsetCoralDeep.copy(alpha = 0.22f),
                                            Color.Transparent
                                        )
                                    } else {
                                        listOf(
                                            SunsetMarigold.copy(alpha = 0.4f),
                                            Color.Transparent
                                        )
                                    },
                                    center = Offset(centerX, sunCenterY),
                                    radius = sunRadius * 1.95f
                                ),
                                radius = sunRadius * 1.95f,
                                center = Offset(centerX, sunCenterY)
                            )

                            // Crisp sky-colored separator halo around the sun disk
                            drawCircle(
                                color = if (isPureBlack) ObsidianBlack else if (isDark) Color(0xFF150A07) else SunsetCream,
                                radius = sunRadius + 2.6.dp.toPx(),
                                center = Offset(centerX, sunCenterY)
                            )

                            // Sun Disk shifting warmer/deeper as it sets
                            val sunTopColor = lerp(SunsetMarigold, SunsetTerracotta, descent * 0.55f)
                            val sunBottomColor = lerp(SunsetTerracotta, Color(0xFFC83E1B), descent * 0.7f)
                            drawCircle(
                                brush = Brush.verticalGradient(
                                    colors = listOf(sunTopColor, sunBottomColor),
                                    startY = sunCenterY - sunRadius,
                                    endY = sunCenterY + sunRadius
                                ),
                                radius = sunRadius,
                                center = Offset(centerX, sunCenterY)
                            )

                            // Signature Retro Horizontal Sun Stripes (pure black in Black Mode, cream in Light Mode)
                            val stripeColor = if (isPureBlack) ObsidianBlack else if (isDark) Color(0xFF160B07) else SunsetCream
                            val stripeCount = 4
                            for (s in 1..stripeCount) {
                                val stripeY = sunCenterY - sunRadius + (sunRadius * 2f * s / (stripeCount + 1))
                                val thickness = (1.1f + s * 0.22f).dp.toPx()
                                drawLine(
                                    color = stripeColor,
                                    start = Offset(centerX - sunRadius, stripeY),
                                    end = Offset(centerX + sunRadius, stripeY),
                                    strokeWidth = thickness
                                )
                            }
                        }

                        // 3. Horizon Water / Terrain Band with shimmering sunset reflection
                        val groundBrush = if (isDark) {
                            Brush.verticalGradient(
                                colors = listOf(
                                    if (isPureBlack) Color(0xFF0B0605) else Color(0xFF1A0D08),
                                    if (isPureBlack) ObsidianBlack else Color(0xFF0E0705)
                                ),
                                startY = horizonY,
                                endY = h
                            )
                        } else {
                            Brush.horizontalGradient(
                                colors = listOf(SunsetTerracotta, SunsetMarigold, SunsetTerracotta)
                            )
                        }
                        drawRect(
                            brush = groundBrush,
                            topLeft = Offset(0f, horizonY),
                            size = Size(w, h - horizonY)
                        )

                        // Glowing horizon rim line
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    SunsetTerracotta,
                                    SunsetMarigold,
                                    SunsetTerracotta,
                                    Color.Transparent
                                )
                            ),
                            start = Offset(0f, horizonY),
                            end = Offset(w, horizonY),
                            strokeWidth = 1.5.dp.toPx()
                        )

                        // Shimmering water reflection streaks below horizon
                        val reflectionWidths = listOf(0.42f, 0.28f, 0.16f)
                        reflectionWidths.forEachIndexed { idx, widthFrac ->
                            val yOff = horizonY + (idx + 1) * ((h - horizonY) / 4.2f)
                            val shimmer = sin(twinklePhase + idx * 1.4f) * 3.dp.toPx()
                            val halfW = w * widthFrac * 0.5f
                            drawLine(
                                color = if (isDark) {
                                    SunsetTerracotta.copy(alpha = 0.65f - idx * 0.18f)
                                } else {
                                    SunsetCream.copy(alpha = 0.72f - idx * 0.18f)
                                },
                                start = Offset(centerX - halfW + shimmer, yOff),
                                end = Offset(centerX + halfW + shimmer, yOff),
                                strokeWidth = 1.3.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = domain,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isDark) {
                            "Nightfall • ${progress.coerceIn(0, 100)}%"
                        } else {
                            "Sunset loading • ${progress.coerceIn(0, 100)}%"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                if (blockedCount > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "$blockedCount",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}
