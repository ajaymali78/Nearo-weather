package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.WeatherCondition
import java.util.Random
import kotlin.math.cos
import kotlin.math.sin

// --- Particle Definitions for Physics Particles ---
data class Particle(
    var x: Float,
    var y: Float,
    val speed: Float,
    val size: Float,
    val alpha: Float,
    val swayAmount: Float = 0f,
    val swaySpeed: Float = 0f
)

/**
 * Animated dynamic gradient background with particle layers that shift seamlessly based on WeatherCondition.
 */
@Composable
fun WeatherBackground(
    condition: WeatherCondition,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier
) {
    // Determine the base sky gradient brushes
    val gradientColors = when (condition) {
        WeatherCondition.SUNNY -> {
            if (isDarkMode) {
                // Sunset dark transition
                listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF311042))
            } else {
                // Fresh dawn sky
                listOf(Color(0xFF38BDF8), Color(0xFF7DD3FC), Color(0xFFFCD34D))
            }
        }
        WeatherCondition.CLOUDY -> {
            if (isDarkMode) {
                listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF334155))
            } else {
                listOf(Color(0xFF94A3B8), Color(0xFFCBD5E1), Color(0xFFE2E8F0))
            }
        }
        WeatherCondition.RAIN -> {
            if (isDarkMode) {
                listOf(Color(0xFF0B132B), Color(0xFF1C2541), Color(0xFF3A506B))
            } else {
                listOf(Color(0xFF475569), Color(0xFF64748B), Color(0xFF94A3B8))
            }
        }
        WeatherCondition.THUNDERSTORM -> {
            if (isDarkMode) {
                listOf(Color(0xFF050510), Color(0xFF0F1123), Color(0xFF1F2035))
            } else {
                listOf(Color(0xFF334155), Color(0xFF475569), Color(0xFF1E293B))
            }
        }
        WeatherCondition.SNOW -> {
            if (isDarkMode) {
                listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF38BDF8))
            } else {
                listOf(Color(0xFFBAE6FD), Color(0xFFE0F2FE), Color(0xFFF0F9FF))
            }
        }
        WeatherCondition.NIGHT -> {
            listOf(Color(0xFF020617), Color(0xFF0F172A), Color(0xFF1E1B4B))
        }
        WeatherCondition.WINDY -> {
            if (isDarkMode) {
                listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF111827))
            } else {
                listOf(Color(0xFF7DD3FC), Color(0xFFE0F2FE), Color(0xFFE2E8F0))
            }
        }
        WeatherCondition.FOGGY -> {
            if (isDarkMode) {
                listOf(Color(0xFF1E293B), Color(0xFF334155), Color(0xFF475569))
            } else {
                listOf(Color(0xFFCBD5E1), Color(0xFFE2E8F0), Color(0xFFF1F5F9))
            }
        }
    }

    // Gradient transition animations (shifts the gradient center slowly)
    val infiniteTransition = rememberInfiniteTransition(label = "BackgroundTransition")
    val gradientXOffset by infiniteTransition.animateFloat(
        initialValue = -100f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(15000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gradientX"
    )
    val gradientYOffset by infiniteTransition.animateFloat(
        initialValue = -50f,
        targetValue = 150f,
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gradientY"
    )

    // Lightning Flash driver for Thunderstorm
    val lightningFlash by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 6000
                0.0f at 0
                0.0f at 3000
                1.0f at 3050 // Strike 1
                0.1f at 3120
                1.0f at 3170 // Strike 2
                0.0f at 3300
                0.0f at 6000
            }
        ),
        label = "lightning"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Draw primary Sky gradient background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            val brush = Brush.linearGradient(
                colors = gradientColors,
                start = Offset(0f, 0f),
                end = Offset(width + gradientXOffset, height + gradientYOffset)
            )

            // Fill background
            drawRect(brush = brush)

            // Sleek style ambient blur background glows
            // 1. Sky blue glow at top-left region (approx 30% x, 20% y)
            val glowSkyColor = Color(0xFF38BDF8)
            val glowSkyBrush = Brush.radialGradient(
                colors = listOf(glowSkyColor.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(width * 0.3f, height * 0.2f),
                radius = width * 0.5f
            )
            drawCircle(
                brush = glowSkyBrush,
                radius = width * 0.5f,
                center = Offset(width * 0.3f, height * 0.2f)
            )

            // 2. Purple/Indigo glow at bottom-right/mid-right region (approx 80% x, 60% y)
            val glowPurpleColor = Color(0xFF8B5CF6)
            val glowPurpleBrush = Brush.radialGradient(
                colors = listOf(glowPurpleColor.copy(alpha = 0.15f), Color.Transparent),
                center = Offset(width * 0.8f, height * 0.6f),
                radius = width * 0.6f
            )
            drawCircle(
                brush = glowPurpleBrush,
                radius = width * 0.6f,
                center = Offset(width * 0.8f, height * 0.6f)
            )

            // Draw bright overlay flash if thunderstorm
            if (condition == WeatherCondition.THUNDERSTORM && lightningFlash > 0.05f) {
                drawRect(
                    color = Color.White.copy(alpha = lightningFlash * 0.45f),
                    size = size
                )
            }
        }

        // Overlay localized particles (Rain, Snow, Stars, Wind)
        when (condition) {
            WeatherCondition.RAIN, WeatherCondition.THUNDERSTORM -> RainDropletsEffect(density = if (condition == WeatherCondition.THUNDERSTORM) 120 else 80)
            WeatherCondition.SNOW -> SnowflakesEffect()
            WeatherCondition.NIGHT -> TwinklingStarsEffect()
            WeatherCondition.WINDY -> WindTrailsEffect()
            WeatherCondition.SUNNY -> if (isDarkMode) TwinklingStarsEffect() else SunbeamsEffect()
            else -> {} // Fog or clouds don't need highly active fast particles
        }
    }
}

/**
 * 60fps custom Canvas rain particle systems
 */
@Composable
fun RainDropletsEffect(density: Int) {
    val stateProgress = rememberInfiniteTransition(label = "RainEffect").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rain"
    )

    val random = remember { Random(42) }
    val particles = remember {
        List(density) {
            Particle(
                x = random.nextFloat(),
                y = random.nextFloat(),
                speed = 1.0f + random.nextFloat() * 2.0f,
                size = 3.dp.value + random.nextFloat() * 15.dp.value, // drop length
                alpha = 0.2f + random.nextFloat() * 0.5f
            )
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val progress = stateProgress.value // Forces recomposition on tick

        particles.forEach { p ->
            // Calculate real coordinates based on relative particle coordinates plus progress
            val xCoord = ((p.x * w) - (progress * 70f * p.speed)) % w
            val yCoord = ((p.y * h) + (progress * h * p.speed)) % h

            // Wrapped boundary adjustments
            val realX = if (xCoord < 0) xCoord + w else xCoord
            val realY = yCoord

            drawLine(
                color = Color.White.copy(alpha = p.alpha),
                start = Offset(realX, realY),
                end = Offset(realX - (6f * p.speed), realY + p.size), // Slanted rain
                strokeWidth = 1.5.dp.toPx()
            )
        }
    }
}

/**
 * 60fps custom Canvas snowflake drift with swaying motions
 */
@Composable
fun SnowflakesEffect() {
    val stateProgress = rememberInfiniteTransition(label = "SnowEffect").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "snow"
    )

    val random = remember { Random(77) }
    val particles = remember {
        List(60) {
            Particle(
                x = random.nextFloat(),
                y = random.nextFloat(),
                speed = 0.3f + random.nextFloat() * 0.7f,
                size = 2.dp.value + random.nextFloat() * 4.dp.value,
                alpha = 0.4f + random.nextFloat() * 0.6f,
                swayAmount = 15f + random.nextFloat() * 30f,
                swaySpeed = 2f + random.nextFloat() * 4f
            )
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val progress = stateProgress.value

        particles.forEach { p ->
            // Calculate downward sink with subtle sway
            val yCoord = (p.y * h + progress * h * p.speed) % h
            val sway = sin((progress * p.swaySpeed + p.x) * (2 * Math.PI)) * p.swayAmount
            val xCoord = (p.x * w + sway) % w
            val realX = if (xCoord < 0) xCoord + w else xCoord

            drawCircle(
                color = Color.White.copy(alpha = p.alpha),
                center = Offset(realX.toFloat(), yCoord.toFloat()),
                radius = p.size.dp.toPx() / 2f
            )
        }
    }
}

/**
 * Twinkling night star simulation
 */
@Composable
fun TwinklingStarsEffect() {
    val infiniteTransition = rememberInfiniteTransition(label = "Stars")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "starsPulse"
    )

    val random = remember { Random(555) }
    val stars = remember {
        List(40) {
            Offset(
                x = random.nextFloat(),
                y = random.nextFloat() * 0.7f // Top 70% of screen
            ) to (0.3f + random.nextFloat() * 0.7f) // Twinkle weight
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        stars.forEach { (offset, weight) ->
            val alphaValue = (pulseAlpha * weight).coerceIn(0.1f, 1f)
            drawCircle(
                color = Color.White.copy(alpha = alphaValue),
                center = Offset(offset.x * w, offset.y * h),
                radius = (1.dp + (1.5.dp * weight)).toPx()
            )
        }
    }
}

/**
 * Wind flow animations
 */
@Composable
fun WindTrailsEffect() {
    val stateProgress = rememberInfiniteTransition(label = "WindEffect").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wind"
    )

    val random = remember { Random(999) }
    val trails = remember {
        List(12) {
            Particle(
                x = random.nextFloat(),
                y = random.nextFloat() * 0.8f,
                speed = 1.2f + random.nextFloat() * 1.5f,
                size = 80f + random.nextFloat() * 140f, // Trail length
                alpha = 0.1f + random.nextFloat() * 0.25f
            )
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val progress = stateProgress.value

        trails.forEach { t ->
            val xCoord = (t.x * w + progress * w * t.speed) % w
            val yCoord = t.y * h

            // Draw clean curved wind segments
            drawLine(
                color = Color.White.copy(alpha = t.alpha),
                start = Offset(xCoord.toFloat(), yCoord),
                end = Offset((xCoord + t.size).toFloat(), yCoord),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Sunny beams pulsation
 */
@Composable
fun SunbeamsEffect() {
    val transition = rememberInfiniteTransition(label = "Sunbeams")
    val pulse by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = EaseInOutQuad),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sun"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val radialBrush = Brush.radialGradient(
            colors = listOf(Color(0x40FEF08A), Color(0x10FEF08A), Color.Transparent),
            center = Offset(w * 0.85f, size.height * 0.15f),
            radius = w * 0.55f * pulse
        )
        drawRect(brush = radialBrush)
    }
}


// ==========================================
// HIGH FIDELITY CANVAS-BASED WEATHER_ICONS
// ==========================================

@Composable
fun WeatherConditionIcon(
    condition: WeatherCondition,
    size: Dp = 100.dp,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "IconAnim")

    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotate"
    )

    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float"
    )

    val rainProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rainDrops"
    )

    Canvas(
        modifier = modifier
            .size(size)
            .padding(4.dp)
    ) {
        val width = this.size.width
        val height = this.size.height

        when (condition) {
            WeatherCondition.SUNNY -> {
                drawSunny(rotation, width, height)
            }
            WeatherCondition.CLOUDY -> {
                drawCloudy(floatOffset, width, height)
            }
            WeatherCondition.RAIN -> {
                drawCloudy(floatOffset, width, height)
                drawRainShower(rainProgress, width, height)
            }
            WeatherCondition.THUNDERSTORM -> {
                drawCloudy(floatOffset, width, height)
                drawLightningBolt(rainProgress, width, height)
                drawRainShower(rainProgress, width, height)
            }
            WeatherCondition.SNOW -> {
                drawCloudy(floatOffset, width, height)
                drawSnowShower(rainProgress, width, height)
            }
            WeatherCondition.NIGHT -> {
                drawNightMoon(floatOffset, width, height)
            }
            WeatherCondition.WINDY -> {
                drawWindLines(rainProgress, width, height)
            }
            WeatherCondition.FOGGY -> {
                drawFogRows(floatOffset, width, height)
            }
        }
    }
}

private fun DrawScope.drawSunny(rotation: Float, w: Float, h: Float) {
    val center = Offset(w * 0.5f, h * 0.5f)
    val sunRadius = w * 0.22f

    // Radial golden glow
    val glowBrush = Brush.radialGradient(
        colors = listOf(Color(0xFFFDE047), Color(0x80FBBF24), Color.Transparent),
        center = center,
        radius = w * 0.45f
    )
    drawCircle(brush = glowBrush, radius = w * 0.45f)

    // Solid core
    drawCircle(
        color = Color(0xFFF59E0B),
        center = center,
        radius = sunRadius
    )

    // Rotating Sunrays
    val rayCount = 8
    val rayLen = w * 0.12f
    val rayThickness = 4.dp.toPx()

    for (i in 0 until rayCount) {
        val angleDeg = rotation + (i * (360f / rayCount))
        val angleRad = Math.toRadians(angleDeg.toDouble())
        val startOffset = Offset(
            (center.x + (sunRadius + 12f) * cos(angleRad)).toFloat(),
            (center.y + (sunRadius + 12f) * sin(angleRad)).toFloat()
        )
        val endOffset = Offset(
            (center.x + (sunRadius + 12f + rayLen) * cos(angleRad)).toFloat(),
            (center.y + (sunRadius + 12f + rayLen) * sin(angleRad)).toFloat()
        )
        drawLine(
            color = Color(0xFFF59E0B),
            start = startOffset,
            end = endOffset,
            strokeWidth = rayThickness,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawCloudy(floatOffset: Float, w: Float, h: Float) {
    // We draw two premium overlapping glass-like cloud shapes
    val cY = h * 0.48f + floatOffset
    
    // Back cloud (Darker gray-blue)
    val backCloudPath = Path().apply {
        moveTo(w * 0.35f, cY + h * 0.12f)
        cubicTo(w * 0.25f, cY + h * 0.12f, w * 0.2f, cY, w * 0.3f, cY - h * 0.1f)
        cubicTo(w * 0.32f, cY - h * 0.25f, w * 0.55f, cY - h * 0.25f, w * 0.6f, cY - h * 0.08f)
        cubicTo(w * 0.72f, cY - h * 0.08f, w * 0.78f, cY + h * 0.05f, w * 0.72f, cY + h * 0.12f)
        close()
    }
    drawPath(path = backCloudPath, color = Color(0xFF7DD3FC).copy(alpha = 0.55f))

    // Front cloud (Shiny pure white glass)
    val fCY = cY + h * 0.07f
    val frontCloudPath = Path().apply {
        moveTo(w * 0.25f, fCY + h * 0.1f)
        cubicTo(w * 0.12f, fCY + h * 0.1f, w * 0.08f, fCY - h * 0.05f, w * 0.22f, fCY - h * 0.12f)
        cubicTo(w * 0.22f, fCY - h * 0.28f, w * 0.48f, fCY - h * 0.32f, w * 0.55f, fCY - h * 0.1f)
        cubicTo(w * 0.68f, fCY - h * 0.1f, w * 0.72f, fCY + h * 0.03f, w * 0.65f, fCY + h * 0.1f)
        close()
    }
    
    val shadowBrush = Brush.verticalGradient(
        colors = listOf(Color.White, Color(0xFFE2E8F0))
    )
    drawPath(path = frontCloudPath, brush = shadowBrush)
    drawPath(
        path = frontCloudPath,
        color = Color.White.copy(alpha = 0.85f),
        style = Stroke(width = 1.5.dp.toPx())
    )
}

private fun DrawScope.drawRainShower(progress: Float, w: Float, h: Float) {
    val startY = h * 0.65f
    val endY = h * 0.9f
    val strokeWidth = 2.dp.toPx()

    // 3 falling raindrops using progress offset
    listOf(w * 0.25f, w * 0.45f, w * 0.62f).forEachIndexed { index, posX ->
        val itemProgress = (progress + (index * 0.33f)) % 1.0f
        val dropY = startY + itemProgress * (endY - startY)
        val heightDelta = w * 0.08f

        drawLine(
            color = Color(0xFF38BDF8),
            start = Offset(posX - 4f, dropY),
            end = Offset(posX - 8f, dropY + heightDelta),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawSnowShower(progress: Float, w: Float, h: Float) {
    val startY = h * 0.65f
    val endY = h * 0.9f

    // 3 small snowflakes spinning down
    listOf(w * 0.26f, w * 0.46f, w * 0.64f).forEachIndexed { index, posX ->
        val itemProgress = (progress + (index * 0.33f)) % 1.0f
        val dropY = startY + itemProgress * (endY - startY)
        val radius = 3.dp.toPx()

        drawCircle(
            color = Color.White,
            center = Offset(posX, dropY),
            radius = radius
        )
    }
}

private fun DrawScope.drawLightningBolt(progress: Float, w: Float, h: Float) {
    if ((progress * 10).toInt() % 4 == 0) { // crackle strike
        val boltPath = Path().apply {
            moveTo(w * 0.5f, h * 0.55f)
            lineTo(w * 0.38f, h * 0.72f)
            lineTo(w * 0.48f, h * 0.72f)
            lineTo(w * 0.42f, h * 0.92f) // Ground point
            lineTo(w * 0.56f, h * 0.7f)
            lineTo(w * 0.46f, h * 0.7f)
            close()
        }
        drawPath(path = boltPath, color = Color(0xFFFACC15))
    }
}

private fun DrawScope.drawNightMoon(floatOffset: Float, w: Float, h: Float) {
    val mX = w * 0.5f
    val mY = h * 0.5f + floatOffset
    val radius = w * 0.26f

    // Draw crescent moon subtraction
    val moonPath = Path().apply {
        addOval(androidx.compose.ui.geometry.Rect(Offset(mX - radius, mY - radius), Size(radius * 2, radius * 2)))
    }
    
    val subtractPath = Path().apply {
        addOval(androidx.compose.ui.geometry.Rect(Offset(mX - radius + 18f, mY - radius - 12f), Size(radius * 2, radius * 2)))
    }

    val finalPath = Path.combine(PathOperation.Difference, moonPath, subtractPath)

    // Glow
    val moonGlow = Brush.radialGradient(
        colors = listOf(Color(0xFFC084FC).copy(alpha = 0.3f), Color.Transparent),
        center = Offset(mX - 10f, mY),
        radius = radius * 2f
    )
    drawCircle(brush = moonGlow, radius = radius * 2f)

    drawPath(path = finalPath, color = Color(0xFFFCD34D))

    // Tiny star sparkles
    drawCircle(color = Color.White.copy(alpha = 0.8f), radius = 1.5.dp.toPx(), center = Offset(w * 0.22f, h * 0.25f))
    drawCircle(color = Color.White.copy(alpha = 0.4f), radius = 2.dp.toPx(), center = Offset(w * 0.78f, h * 0.35f))
}

private fun DrawScope.drawWindLines(progress: Float, w: Float, h: Float) {
    val speed = 2.dp.toPx()
    listOf(h * 0.4f, h * 0.55f, h * 0.7f).forEachIndexed { index, posY ->
        val offsetProgress = (progress + (index * 0.3f)) % 1.0f
        val startX = offsetProgress * w
        val lineLen = w * 0.25f

        drawLine(
            color = Color(0xFFE2E8F0),
            start = Offset(startX, posY),
            end = Offset((startX + lineLen) % w, posY),
            strokeWidth = speed,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawFogRows(floatOffset: Float, w: Float, h: Float) {
    // Mist layers slowly gliding
    listOf(h * 0.42f, h * 0.55f, h * 0.68f).forEachIndexed { index, posY ->
        val sway = sin((floatOffset + index) * 0.5f) * 12f
        drawLine(
            color = Color.White.copy(alpha = 0.45f),
            start = Offset(w * 0.15f + sway, posY),
            end = Offset(w * 0.85f + sway, posY),
            strokeWidth = 12f,
            cap = StrokeCap.Round
        )
    }
}
