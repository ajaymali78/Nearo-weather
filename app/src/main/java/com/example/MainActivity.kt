package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.CurrentWeather
import com.example.data.model.WeatherData
import com.example.ui.components.*
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.WeatherUiState
import com.example.viewmodel.WeatherViewModel
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                WeatherAppContent()
            }
        }
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun WeatherAppContent() {
    val viewModel: WeatherViewModel = viewModel()
    
    val uiState by viewModel.uiState.collectAsState()
    val favoriteCities by viewModel.favoriteCities.collectAsState()
    val isCurrentFavorite by viewModel.isCurrentFavorite.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val currentCityName by viewModel.currentCityName.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    
    val focusManager = LocalFocusManager.current
    val configuration = LocalConfiguration.current
    val isTablet = remember(configuration) { configuration.screenWidthDp >= 600 }

    // Grab current weather condition from State
    val currentCondition = when (val state = uiState) {
        is WeatherUiState.Success -> state.weatherData.current.condition
        else -> com.example.data.model.WeatherCondition.SUNNY
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. DYNAMIC ANIMATED BACKDROP PHYSICS
        WeatherBackground(
            condition = currentCondition,
            isDarkMode = isDarkMode,
            modifier = Modifier.fillMaxSize()
        )

        // 2. MAIN EDGE-TO-EDGE SCROLLABLE BODY
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = { SleekBottomNavBar() },
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // --- SEARCH HEADER ROW ---
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Glossy Search Bar Outlines
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search worldwide city...", color = Color.White.copy(alpha = 0.5f)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = Color.White.copy(alpha = 0.7f)
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear",
                                            tint = Color.White
                                        )
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {
                                if (searchQuery.isNotBlank()) {
                                    viewModel.fetchWeather(searchQuery.trim())
                                    focusManager.clearFocus()
                                }
                            }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color.White.copy(alpha = 0.5f),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                                focusedContainerColor = Color.White.copy(alpha = 0.1f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.05f)
                            ),
                            shape = RoundedCornerShape(20.dp),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { isSearchFocused = it.isFocused }
                                .testTag("search_field_input")
                        )

                        // GPS Auto-detect loc
                        IconButton(
                            onClick = {
                                viewModel.fetchAutoLocation()
                                focusManager.clearFocus()
                            },
                            modifier = Modifier
                                .size(50.dp)
                                .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                                .testTag("gps_locate_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = "Auto Location",
                                tint = Color.White
                            )
                        }

                        // Light / Dark Theme toggle
                        IconButton(
                            onClick = { viewModel.toggleTheme() },
                            modifier = Modifier
                                .size(50.dp)
                                .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                                .testTag("theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Default.WbSunny else Icons.Default.NightsStay,
                                contentDescription = "Toggle Theme",
                                tint = Color.White
                            )
                        }
                    }

                    // --- PRIMARY STATE CONTENT GATEWAY ---
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        AnimatedContent(
                            targetState = uiState,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(400)) with fadeOut(animationSpec = tween(400))
                            }
                        ) { targetState ->
                            when (targetState) {
                                is WeatherUiState.Loading -> {
                                    LoadingSkeletonView(isTablet)
                                }
                                is WeatherUiState.Error -> {
                                    ErrorFallbackCard(
                                        message = targetState.message,
                                        onRetry = { viewModel.fetchWeather(currentCityName) },
                                        onReset = { viewModel.fetchWeather("New York") }
                                    )
                                }
                                is WeatherUiState.Success -> {
                                    WeatherDashboard(
                                        data = targetState.weatherData,
                                        isCurrentFavorite = isCurrentFavorite,
                                        onToggleFavorite = { viewModel.toggleFavoriteCurrent() },
                                        isTablet = isTablet
                                    )
                                }
                                else -> {}
                            }
                        }

                        // --- FAVORITES OVERLAY GRID PANEL ---
                        if (isSearchFocused && favoriteCities.isNotEmpty()) {
                            FavoriteCitiesOverlay(
                                cities = favoriteCities,
                                onCitySelected = { selectedCity ->
                                    viewModel.fetchWeather(selectedCity)
                                    searchQuery = ""
                                    focusManager.clearFocus()
                                },
                                onDismiss = { focusManager.clearFocus() }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Main scrollable climate dashboard.
 */
@Composable
fun WeatherDashboard(
    data: WeatherData,
    isCurrentFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    isTablet: Boolean
) {
    val todayForecast = data.daily.firstOrNull()
    val todayMin = todayForecast?.tempMin ?: (data.current.temp - 4.0)
    val todayMax = todayForecast?.tempMax ?: (data.current.temp + 5.0)

    if (isTablet) {
        // --- ADAPTIVE TABLET SPLIT-SCREEN LAYOUT ---
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Left column stats (42% width)
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                MainOverviewCard(
                    current = data.current,
                    todayMin = todayMin,
                    todayMax = todayMax,
                    isCurrentFavorite = isCurrentFavorite,
                    onToggleFavorite = onToggleFavorite
                )
                SimulatedWeatherMapCard(locationName = data.current.locationName)
                WeatherGridStats(current = data.current)
            }

            // Right column forecast visual charts (58% width)
            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                data.current.alertHeader?.let { header ->
                    data.current.alertBody?.let { body ->
                        WeatherAlertPanel(header = header, body = body)
                    }
                }
                AirQualityGauge(aqiValue = data.current.aqi, aqiText = data.current.aqiText)
                HourlyTemperatureChart(hourly = data.hourly)
                SevenDayForecastCard(daily = data.daily)
            }
        }
    } else {
        // --- RESPONSIVE MOBILE VERTICAL LAYOUT ---
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MainOverviewCard(
                current = data.current,
                todayMin = todayMin,
                todayMax = todayMax,
                isCurrentFavorite = isCurrentFavorite,
                onToggleFavorite = onToggleFavorite
            )

            data.current.alertHeader?.let { header ->
                data.current.alertBody?.let { body ->
                    WeatherAlertPanel(header = header, body = body)
                }
            }

            AirQualityGauge(aqiValue = data.current.aqi, aqiText = data.current.aqiText)
            HourlyTemperatureChart(hourly = data.hourly)
            SimulatedWeatherMapCard(locationName = data.current.locationName)
            SevenDayForecastCard(daily = data.daily)
            WeatherGridStats(current = data.current)
            
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * Animated Core Overview card at the head of layout
 */
@Composable
fun MainOverviewCard(
    current: CurrentWeather,
    todayMin: Double,
    todayMax: Double,
    isCurrentFavorite: Boolean,
    onToggleFavorite: () -> Unit
) {
    // Rotation dynamic angle
    val infiniteTransition = rememberInfiniteTransition(label = "PulseHeart")
    val heartScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heartPulse"
    )

    GlassCard {
        // Location description row + Fav toggler
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Place,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = current.locationName,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "${current.regionName}, ${current.countryName}",
                    color = Color(0xFF94A3B8),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal
                )
            }

            // Clickable beautiful Heart overlay
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .size(46.dp)
                    .background(Color.White.copy(alpha = 0.08f), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                    .testTag("favorite_heart_toggle")
            ) {
                Icon(
                    imageVector = if (isCurrentFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Save Favorite",
                    tint = if (isCurrentFavorite) Color(0xFFEF4444) else Color.White,
                    modifier = Modifier
                        .size(22.dp)
                        .scale(if (isCurrentFavorite) heartScale else 1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Visual layout of Temperature status (Modern Centered Display matching the HTML)
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Outer glow shadow background simulating: "absolute -inset-10 bg-sky-400/20 blur-3xl rounded-full"
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.22f), Color.Transparent),
                                    center = center,
                                    radius = size.width / 1.8f
                                )
                            )
                        }
                )

                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = current.temp.roundToInt().toString(),
                        color = Color.White,
                        fontSize = 100.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-4).sp
                    )
                    Text(
                        text = "°",
                        color = Color(0xFF38BDF8),
                        fontSize = 52.sp,
                        fontWeight = FontWeight.Light,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Upper-case Wide Condition name
            Text(
                text = current.conditionText.uppercase(),
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.5.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Range info H: X | L: Y matching the theme exactly
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "H: ${todayMax.roundToInt()}°",
                    color = Color(0xFF94A3B8),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal
                )
                Text(
                    text = "|",
                    color = Color.White.copy(alpha = 0.15f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal
                )
                Text(
                    text = "L: ${todayMin.roundToInt()}°",
                    color = Color(0xFF94A3B8),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Massive Canvas Animated Condition Icon placed elegantly
            WeatherConditionIcon(
                condition = current.condition,
                size = 110.dp
            )

            Text(
                text = "Feels like ${current.feelsLike.roundToInt()}° • Humidity ${current.humidity}%",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        Divider(color = Color.White.copy(alpha = 0.08f), thickness = 1.dp)
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = current.localTime,
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "Procedural forecasts active",
                color = Color.White.copy(alpha = 0.4f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }
    }
}

/**
 * 3x2 Grid items details
 */
@Composable
fun WeatherGridStats(current: CurrentWeather) {
    val items: List<Triple<String, String, androidx.compose.ui.graphics.vector.ImageVector>> = listOf(
        Triple("Wind Speed", "${current.windSpeed} km/h", Icons.Default.Air),
        Triple("Humidity Ratio", "${current.humidity}%", Icons.Default.WaterDrop),
        Triple("UV Index Rating", "${current.uvIndex} (High)", Icons.Default.LightMode),
        Triple("Barometer", "${current.pressure} hPa", Icons.Default.Compress),
        Triple("Visibility Area", "${current.visibility} km", Icons.Default.Visibility),
        Triple("Sun Position", "↑ ${current.sunrise} • ↓ ${current.sunset}", Icons.Default.WbTwilight)
    )

    // Using simulated Row combinations representing a grid that conforms on smaller devices
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        for (i in 0..5 step 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Col 1
                GlassGridTile(
                    title = items[i].first,
                    icon = items[i].third,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = items[i].second,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Col 2
                GlassGridTile(
                    title = items[i+1].first,
                    icon = items[i+1].third,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = items[i+1].second,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/**
 * Saved favorite locations sliding panel overlay
 */
@Composable
fun FavoriteCitiesOverlay(
    cities: List<com.example.data.db.FavoriteCity>,
    onCitySelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.6f)
            .padding(16.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xE00F172A)) // Semi-opaque dark background
            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SAVED PLACES",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Close Panel", tint = Color.White)
            }
        }
        Spacer(modifier = Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            cities.forEach { fav ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .clickable { onCitySelected(fav.cityName) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = fav.cityName,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ArrowForward,
                        contentDescription = "Load Place",
                        tint = Color.White.copy(alpha = 0.5f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Beautiful full-card Error placeholder
 */
@Composable
fun ErrorFallbackCard(
    message: String,
    onRetry: () -> Unit,
    onReset: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(cornerRadius = 28.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Cloud,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.size(60.dp)
                )
                Text(
                    text = "City Not Detected",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "A meteorological sensor timeout occurred. Verify spelling or connectivity: \"$message\"",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.15f))
                    ) {
                        Text("RETRY SCAN", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onReset,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                    ) {
                        Text("RESET TO NYC", color = Color(0xFF0F172A), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Dynamic pulsing shimmer skeleton screens
 */
@Composable
fun LoadingSkeletonView(isTablet: Boolean) {
    val transition = rememberInfiniteTransition(label = "Shimmer")
    val alphaAnim by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmerAlpha"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Pulser box for main header weather metrics
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White.copy(alpha = alphaAnim))
        )
        // Pulser box for air quality index
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White.copy(alpha = alphaAnim))
        )
        // Pulser box for hourly forecasts
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White.copy(alpha = alphaAnim))
        )
    }
}

// Sleek Bottom Navigation Bar
@Composable
fun SleekBottomNavBar() {
    var selectedItem by remember { mutableStateOf(0) }
    val items = listOf(
        Icons.Default.Home to "Dashboard",
        Icons.Default.Map to "Radar",
        Icons.Default.Star to "Favorites",
        Icons.Default.Settings to "Settings"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.04f))
                    ),
                    shape = RoundedCornerShape(32.dp)
                ),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, pair ->
                val isActive = selectedItem == index
                val itemAlpha by animateFloatAsState(
                    targetValue = if (isActive) 1.0f else 0.45f,
                    animationSpec = tween(300),
                    label = "navItemAlpha"
                )

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (isActive) Color.White.copy(alpha = 0.1f) else Color.Transparent)
                        .clickable { selectedItem = index }
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = pair.first,
                        contentDescription = pair.second,
                        tint = if (isActive) Color(0xFF38BDF8) else Color.White.copy(alpha = itemAlpha),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}
