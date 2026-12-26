package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.PartTitleYellow
import com.example.ui.theme.SubtitleLightGray
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class DissolveParticle(
    val startX: Float,
    val startY: Float,
    val driftX: Float,
    val driftY: Float,
    val radiusDp: Float,
    val delay: Float,
    val color: Color,
    val hasGlow: Boolean
)

/**
 * Telegram-style lightweight particle dissolve / vaporize wrapper.
 * When [isDissolving] turns true, the card breaks apart into glowing cyan, slate,
 * amber, and gold dust particles drifting upward/outward over ~480ms, then invokes [onDissolved].
 */
@Composable
fun ParticleDissolveItem(
    itemKey: String,
    isDissolving: Boolean,
    onDissolved: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val latestOnDissolved by rememberUpdatedState(onDissolved)
    val progress = remember(itemKey) { Animatable(0f) }

    val particles = remember(itemKey) {
        val rng = Random(itemKey.hashCode())
        val palette = listOf(
            ElectricBlue,
            ElectricBlue,
            SubtitleLightGray,
            PartTitleYellow,
            AmberWarning,
            EmeraldGreen
        )
        List(72) {
            val nx = rng.nextFloat()
            val ny = rng.nextFloat()
            val angle = -PI / 2.0 + (rng.nextDouble() - 0.5) * 1.45
            val speed = 42f + rng.nextFloat() * 88f
            val waveDelay = (nx * 0.16f + (1f - ny) * 0.12f + rng.nextFloat() * 0.08f).coerceIn(0f, 0.34f)
            DissolveParticle(
                startX = nx,
                startY = ny,
                driftX = (cos(angle) * speed * 1.15).toFloat(),
                driftY = (sin(angle) * speed - 18f).toFloat(),
                radiusDp = 1.6f + rng.nextFloat() * 2.8f,
                delay = waveDelay,
                color = palette[rng.nextInt(palette.size)],
                hasGlow = rng.nextFloat() > 0.45f
            )
        }
    }

    LaunchedEffect(isDissolving) {
        if (isDissolving) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 480, easing = LinearEasing)
            )
            latestOnDissolved()
        } else {
            progress.snapTo(0f)
        }
    }

    val p = progress.value
    Box(modifier = modifier) {
        Box(
            modifier = Modifier.graphicsLayer {
                if (isDissolving) {
                    val cardFade = (1f - p * 1.55f).coerceIn(0f, 1f)
                    alpha = cardFade
                    scaleX = 1f - 0.045f * p
                    scaleY = 1f - 0.06f * p
                    translationY = -14.dp.toPx() * p
                }
            }
        ) {
            content()
        }

        if (isDissolving && p > 0f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                // Brief disintegrating cyan dust shimmer sweep over the card face
                val bandAlpha = ((1f - p * 1.9f) * 0.18f).coerceIn(0f, 0.18f)
                if (bandAlpha > 0.005f) {
                    val sweepX = w * (p * 1.4f - 0.15f)
                    drawCircle(
                        color = ElectricBlue.copy(alpha = bandAlpha),
                        radius = w * 0.35f,
                        center = Offset(sweepX, h * 0.5f)
                    )
                }

                for (pt in particles) {
                    val localT = ((p - pt.delay) / (1f - pt.delay)).coerceIn(0f, 1f)
                    if (localT <= 0f || localT >= 1f) continue

                    // Ease-out burst so dust accelerates away quickly then floats gently
                    val eased = 1f - (1f - localT) * (1f - localT)
                    val cx = pt.startX * w + pt.driftX * eased * density
                    val cy = pt.startY * h + pt.driftY * eased * density
                    val radiusPx = (pt.radiusDp * (1f - localT * 0.45f)).dp.toPx()
                    val alpha = ((1f - localT) * (if (localT < 0.12f) localT / 0.12f else 1f)).coerceIn(0f, 1f)

                    if (pt.hasGlow) {
                        drawCircle(
                            color = pt.color.copy(alpha = alpha * 0.30f),
                            radius = radiusPx * 2.2f,
                            center = Offset(cx, cy)
                        )
                    }
                    drawCircle(
                        color = pt.color.copy(alpha = alpha),
                        radius = radiusPx,
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}
