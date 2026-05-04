package fi.mielivihko.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import fi.mielivihko.app.ui.theme.MielivihkoColors
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun ConfettiOverlay(visible: Boolean, onFinished: () -> Unit) {
    if (!visible) return

    val particles = remember {
        val palette = listOf(
            MielivihkoColors.Accent,
            MielivihkoColors.NoteColorSage,
            MielivihkoColors.NoteColorSky,
        )
        List(24) {
            Particle(
                color = palette[Random.nextInt(palette.size)],
                angleDeg = Random.nextFloat() * 360f,
                speed = Random.nextFloat() * 600f + 400f,
                rotationSpeed = Random.nextFloat() * 720f - 360f,
                size = Random.nextFloat() * 6f + 4f,
            )
        }
    }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = tween(1200, easing = LinearOutSlowInEasing))
        onFinished()
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val centerX = size.width / 2
        val centerY = size.height * 0.55f
        val gravity = 1500f
        particles.forEach { p ->
            val rad = Math.toRadians(p.angleDeg.toDouble())
            val t = progress.value
            val gravityPull = 0.5f * gravity * t * t
            val px = centerX + (cos(rad) * p.speed * t).toFloat()
            val py = centerY + (sin(rad) * p.speed * t).toFloat() + gravityPull
            val alpha = (1f - t * t).coerceIn(0f, 1f)
            rotate(degrees = p.rotationSpeed * t, pivot = Offset(px, py)) {
                drawRect(
                    color = p.color.copy(alpha = alpha),
                    topLeft = Offset(px - p.size / 2, py - p.size / 2),
                    size = Size(p.size, p.size * 1.5f),
                )
            }
        }
    }
}

private data class Particle(
    val color: Color,
    val angleDeg: Float,
    val speed: Float,
    val rotationSpeed: Float,
    val size: Float,
)
