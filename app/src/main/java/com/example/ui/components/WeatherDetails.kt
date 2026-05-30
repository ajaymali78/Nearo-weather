package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CurrentWeather
import com.example.data.model.DailyForecast
import com.example.data.model.HourlyForecast
import kotlin.math.roundToInt

/**
 * Custom glassmorphism container utilizing a transparent white solid blend,
 * thin accent frontiers, and outer elevations.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color.White.copy(alpha = 0.08f))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.04f))
                ),
                shape = RoundedCornerShape(cornerRadius)
            )
            .padding(20.dp)
    ) {
        Column {
            content()
        }
    }
}

/**
 * Premium glass widget for smaller square tiles.
 */
@Composable
fun GlassGridTile(
    title: String,
    icon: ImageVector,
    iconColor: Color = Color(0xFF38BDF8),
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .aspectRatio(1.5f) // Adjust ratio for better grid placement
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.04f))
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = title.uppercase(),
                    color = Color(0xFF94A3B8), // slate-400 equivalent
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.CenterStart // Align left as in HTML theme
            ) {
                content()
            }
        }
    }
}

/**
 * Interactive line temperature chart plotted dynamically via Canvas with gradients.
 */
@Composable
fun HourlyTemperatureChart(
    hourly: List<HourlyForecast>,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier) {
        Text(
            text = "HOURLY TEMPERATURES",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(18.dp))

        // Horizontal scrolling chart representation
        LazyRow(
            modifier = Modifier.fillMaxWidth().height(170.dp),
            contentPadding = PaddingValues(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            items(hourly) { point ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(60.dp)
                ) {
                    Text(
                        text = point.time,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    WeatherConditionIcon(
                        condition = point.condition,
                        size = 36.dp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    // Simple interactive thermometer cylinder gauge
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height(60.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        // Dynamically fill thermometer colored level based on range (e.g. 0 to 45C)
                        val relativeHeight = ((point.temp.toFloat().coerceIn(0f, 45f)) / 45f).coerceIn(0.1f, 1.0f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(relativeHeight)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0xFF8B5CF6), Color(0xFF38BDF8))
                                    )
                                )
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${point.temp.roundToInt()}°",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (point.rainChance > 15) {
                        Text(
                            text = "${point.rainChance}%",
                            color = Color(0xFF38BDF8),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * 7-Day Weather Forecast panel
 */
@Composable
fun SevenDayForecastCard(
    daily: List<DailyForecast>,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "7-DAY FORECAST",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Icon(
                imageVector = Icons.Default.DateRange,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.4f),
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))

        daily.forEachIndexed { idx, forecast ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Day name (width-constrained)
                Text(
                    text = forecast.day,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.width(90.dp)
                )
                
                // Weather icon with description
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    WeatherConditionIcon(
                        condition = forecast.condition,
                        size = 32.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = forecast.conditionText,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        textAlign = TextAlign.Start
                    )
                }

                // Rain forecast info
                if (forecast.rainChance > 15) {
                    Text(
                        text = "☂ ${forecast.rainChance}%",
                        color = Color(0xFF38BDF8),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                } else {
                    Spacer(modifier = Modifier.width(50.dp))
                }

                // Temp Range slider visual bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${forecast.tempMin.roundToInt()}°",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(32.dp)
                    )
                    // Custom aesthetic horizontal gradient progress bar line
                    Box(
                        modifier = Modifier
                            .width(60.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(0.7f) // Simulated spread width
                                .align(Alignment.Center)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xFF38BDF8), Color(0xFF8B5CF6))
                                    )
                                )
                        )
                    }
                    Text(
                        text = "${forecast.tempMax.roundToInt()}°",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(32.dp)
                    )
                }
            }
            if (idx < daily.size - 1) {
                Divider(
                    color = Color.White.copy(alpha = 0.05f),
                    thickness = 1.dp,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * Premium Air Quality gauge component
 */
@Composable
fun AirQualityGauge(
    aqiValue: Int,
    aqiText: String,
    modifier: Modifier = Modifier
) {
    // US Air Quality Scale (0 to 300)
    val normalizedAqi = (aqiValue.toFloat() / 300f).coerceIn(0.05f, 1f)
    val aqiColor = when {
        aqiValue <= 50 -> Color(0xFF10B981) // Green
        aqiValue <= 100 -> Color(0xFFFBBF24) // Yellow
        aqiValue <= 150 -> Color(0xFFF97316) // Orange
        else -> Color(0xFFEF4444) // Red
    }

    GlassCard(modifier = modifier) {
        Text(
            text = "AIR QUALITY INDEX",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(65.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Semple arc meter track
                    drawArc(
                        color = Color.White.copy(alpha = 0.1f),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Active filled level
                    drawArc(
                        color = aqiColor,
                        startAngle = 135f,
                        sweepAngle = 270f * normalizedAqi,
                        useCenter = false,
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = aqiValue.toString(),
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Column {
                Text(
                    text = aqiText,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Main pollutant: PM2.5 particles are currently at a healthy low concentration.",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

/**
 * Weather Alerts panel
 */
@Composable
fun WeatherAlertPanel(
    header: String,
    body: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0x30DC2626)), // Dark red alert blend
        border = BorderStroke(1.dp, Color(0x70DC2626))
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = Color(0xFFFCA5A5),
                modifier = Modifier.size(24.dp).padding(top = 2.dp)
            )
            Column {
                Text(
                    text = header,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = body,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

/**
 * Simulated premium radar map component
 */
@Composable
fun SimulatedWeatherMapCard(
    locationName: String,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "INTERACTIVE RADAR",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFFEF4444))
                )
                Text(
                    text = "LIVE",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))

        // Simulated topographical maps drawn completely on Canvas! Exquisite details.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Draw map grid mesh background
                drawRect(color = Color(0xFF1E293B))

                // Draw outline representing roads/boundaries elegantly
                val roadOutlinePath = Path().apply {
                    moveTo(0f, h * 0.3f)
                    cubicTo(w * 0.3f, h * 0.4f, w * 0.6f, h * 0.1f, w, h * 0.25f)
                    moveTo(w * 0.4f, 0f)
                    cubicTo(w * 0.5f, h * 0.5f, w * 0.2f, h * 0.8f, w * 0.3f, h)
                }
                drawPath(
                    path = roadOutlinePath,
                    color = Color.White.copy(alpha = 0.08f),
                    style = Stroke(width = 2.dp.toPx())
                )

                // Draw dynamic neon color layers representing radar precipitation scans
                val radarColorMap = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF22C55E).copy(alpha = 0.7f),
                        Color(0xFF3B82F6).copy(alpha = 0.5f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.45f, h * 0.55f),
                    radius = w * 0.32f
                )
                drawCircle(brush = radarColorMap, radius = w * 0.32f)

                // Draw another dense rain core
                val coreMap = Brush.radialGradient(
                    colors = listOf(Color(0xFFEF4444).copy(alpha = 0.8f), Color.Transparent),
                    center = Offset(w * 0.48f, h * 0.58f),
                    radius = w * 0.12f
                )
                drawCircle(brush = coreMap, radius = w * 0.12f)

                // Target pointer representing city location
                drawCircle(
                    color = Color.White,
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = 5.dp.toPx()
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.35f),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = 16.dp.toPx(),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Radar swept scanner animation overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = 0.04f), Color.Transparent)
                        )
                    )
            )

            // Location text sticker layer
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "$locationName Radar, Precipitation View",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
