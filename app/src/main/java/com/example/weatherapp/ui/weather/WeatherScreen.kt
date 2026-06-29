package com.example.weatherapp.ui.weather

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.weatherapp.domain.model.CurrentWeather
import com.example.weatherapp.domain.model.DailyForecast
import com.example.weatherapp.domain.model.HourlyForecast
import com.example.weatherapp.domain.model.WeatherData

@Composable
fun WeatherScreen(
    modifier: Modifier = Modifier,
    viewModel: WeatherViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var city by rememberSaveable { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current

    // Background gradient follows the loaded weather (condition + day/night),
    // and animates smoothly when a new city loads.
    val targetColors = (uiState as? WeatherUiState.Success)
        ?.let { gradientForIcon(it.data.current.iconCode) }
        ?: NeutralGradient
    val animatedColors = targetColors.mapIndexed { i, target ->
        animateColorAsState(target, tween(700), label = "grad$i").value
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(animatedColors))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp)
        ) {
            SearchBar(
                value = city,
                onValueChange = { city = it },
                onSearch = {
                    keyboard?.hide()
                    viewModel.search(city)
                },
            )

            Spacer(Modifier.height(8.dp))

            Crossfade(targetState = uiState, label = "weatherState") { state ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    when (state) {
                        is WeatherUiState.Idle -> CenteredMessage(
                            "🌤️", "Search for a city to see its weather."
                        )

                        is WeatherUiState.Loading -> CircularProgressIndicator(
                            color = OnGradient
                        )

                        is WeatherUiState.Error -> ErrorView(
                            message = state.message,
                            onRetry = { viewModel.search(city) },
                        )

                        is WeatherUiState.Success -> WeatherContent(state.data)
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSearch: () -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text("Enter a city") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = onSearch) {
                    Icon(Icons.Default.Search, contentDescription = "Search")
                }
            }
        },
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = OnGradient,
            unfocusedTextColor = OnGradient,
            cursorColor = OnGradient,
            focusedBorderColor = OnGradient,
            unfocusedBorderColor = OnGradientMuted,
            focusedLabelColor = OnGradient,
            unfocusedLabelColor = OnGradientMuted,
            focusedLeadingIconColor = OnGradient,
            unfocusedLeadingIconColor = OnGradientMuted,
            focusedTrailingIconColor = OnGradient,
            unfocusedTrailingIconColor = OnGradient,
        ),
    )
}

@Composable
private fun WeatherContent(data: WeatherData) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        Hero(data.current, data.timezoneOffsetSeconds)
        if (data.hourly.isNotEmpty()) {
            HourlySection(data.hourly, data.timezoneOffsetSeconds)
        }
        InsightsSection(data.current, data.timezoneOffsetSeconds)
        if (data.daily.isNotEmpty()) {
            DailySection(data.daily, data.timezoneOffsetSeconds)
        }
        Spacer(Modifier.height(8.dp))
    }
}

// ---- Hero ----------------------------------------------------------------------

@Composable
private fun Hero(current: CurrentWeather, tzOffset: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val location = if (current.country.isNotBlank()) {
            "${current.cityName}, ${current.country}"
        } else {
            current.cityName
        }
        Text(location, style = MaterialTheme.typography.headlineSmall, color = OnGradient)
        Text(
            text = formatFullDate(current.timestamp, tzOffset),
            style = MaterialTheme.typography.bodyMedium,
            color = OnGradientMuted,
        )

        AsyncImage(
            model = current.iconUrl,
            contentDescription = current.description,
            modifier = Modifier.size(140.dp),
        )

        Text(
            text = "${current.temperature}°",
            fontSize = 84.sp,
            fontWeight = FontWeight.Thin,
            color = OnGradient,
        )
        Text(
            text = current.description,
            style = MaterialTheme.typography.titleMedium,
            color = OnGradient,
        )
        Text(
            text = "Feels like ${current.feelsLike}°  ·  H:${current.tempMax}°  L:${current.tempMin}°",
            style = MaterialTheme.typography.bodyMedium,
            color = OnGradientMuted,
        )
    }
}

// ---- Hourly --------------------------------------------------------------------

@Composable
private fun HourlySection(hourly: List<HourlyForecast>, tzOffset: Int) {
    GlassCard {
        Column(Modifier.padding(vertical = 12.dp)) {
            SectionLabel("NEXT 24 HOURS", Modifier.padding(horizontal = 16.dp))
            Spacer(Modifier.height(8.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                items(hourly) { hour ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            formatHour(hour.epochSeconds, tzOffset),
                            style = MaterialTheme.typography.bodySmall,
                            color = OnGradientMuted,
                        )
                        AsyncImage(
                            model = hour.iconUrl,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                        )
                        if (hour.precipitationChance > 0) {
                            Text(
                                "${hour.precipitationChance}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF9FD8FF),
                            )
                        } else {
                            Spacer(Modifier.height(14.dp))
                        }
                        Text(
                            "${hour.temperature}°",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnGradient,
                        )
                    }
                }
            }
        }
    }
}

// ---- Insights grid -------------------------------------------------------------

@Composable
private fun InsightsSection(current: CurrentWeather, tzOffset: Int) {
    val windSub = buildString {
        append(windDirection(current.windDeg))
        current.windGust?.let { append(" · ${"%.0f".format(it)} m/s gust") }
    }
    val tiles = listOf(
        Insight("💧", "Humidity", "${current.humidity}%"),
        Insight("💨", "Wind", "${"%.1f".format(current.windSpeed)} m/s", windSub),
        Insight("🌡️", "Pressure", "${current.pressure} hPa"),
        Insight("👁️", "Visibility", "${"%.1f".format(current.visibilityKm)} km"),
        Insight("☁️", "Cloud cover", "${current.cloudiness}%"),
        Insight("🌧️", "Feels like", "${current.feelsLike}°"),
        Insight("🌅", "Sunrise", formatClock(current.sunrise, tzOffset)),
        Insight("🌇", "Sunset", formatClock(current.sunset, tzOffset)),
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        tiles.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { tile ->
                    InsightTile(tile, Modifier.weight(1f))
                }
            }
        }
    }
}

private data class Insight(
    val emoji: String,
    val label: String,
    val value: String,
    val sub: String? = null,
)

@Composable
private fun InsightTile(insight: Insight, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "${insight.emoji}  ${insight.label.uppercase()}",
                style = MaterialTheme.typography.labelSmall,
                color = OnGradientMuted,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                insight.value,
                style = MaterialTheme.typography.headlineSmall,
                color = OnGradient,
            )
            if (insight.sub != null) {
                Text(
                    insight.sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = OnGradientMuted,
                )
            }
        }
    }
}

// ---- Daily forecast ------------------------------------------------------------

@Composable
private fun DailySection(daily: List<DailyForecast>, tzOffset: Int) {
    val globalMin = daily.minOf { it.minTemp }
    val globalMax = daily.maxOf { it.maxTemp }

    GlassCard {
        Column(Modifier.padding(vertical = 12.dp)) {
            SectionLabel("5-DAY FORECAST", Modifier.padding(horizontal = 16.dp))
            Spacer(Modifier.height(4.dp))
            daily.forEachIndexed { index, day ->
                if (index > 0) {
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                DailyRow(day, globalMin, globalMax, tzOffset)
            }
        }
    }
}

@Composable
private fun DailyRow(day: DailyForecast, globalMin: Int, globalMax: Int, tzOffset: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            formatDay(day.epochSeconds, tzOffset),
            style = MaterialTheme.typography.titleSmall,
            color = OnGradient,
            modifier = Modifier.width(56.dp),
        )
        AsyncImage(
            model = day.iconUrl,
            contentDescription = day.description,
            modifier = Modifier.size(36.dp),
        )
        Box(modifier = Modifier.width(40.dp)) {
            if (day.precipitationChance > 0) {
                Text(
                    "${day.precipitationChance}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9FD8FF),
                )
            }
        }
        Text(
            "${day.minTemp}°",
            style = MaterialTheme.typography.bodyMedium,
            color = OnGradientMuted,
            textAlign = TextAlign.End,
            modifier = Modifier.width(28.dp),
        )
        TempRangeBar(
            min = day.minTemp,
            max = day.maxTemp,
            globalMin = globalMin,
            globalMax = globalMax,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
                .height(6.dp),
        )
        Text(
            "${day.maxTemp}°",
            style = MaterialTheme.typography.titleSmall,
            color = OnGradient,
            modifier = Modifier.width(28.dp),
        )
    }
}

/** A pill that highlights where this day's low–high sits within the week's range. */
@Composable
private fun TempRangeBar(
    min: Int,
    max: Int,
    globalMin: Int,
    globalMax: Int,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxWidth()) {
        val span = (globalMax - globalMin).coerceAtLeast(1).toFloat()
        val h = size.height
        val radius = CornerRadius(h / 2, h / 2)

        // Track
        drawRoundRect(
            color = Color.White.copy(alpha = 0.20f),
            cornerRadius = radius,
        )

        val startFrac = (min - globalMin) / span
        val endFrac = (max - globalMin) / span
        val startX = startFrac * size.width
        val barWidth = ((endFrac - startFrac) * size.width).coerceAtLeast(h)

        drawRoundRect(
            brush = Brush.horizontalGradient(TempBarBrush),
            topLeft = Offset(startX, 0f),
            size = Size(barWidth, h),
            cornerRadius = radius,
        )
    }
}

// ---- Shared bits ---------------------------------------------------------------

@Composable
private fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = GlassWhite),
    ) {
        content()
    }
}

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = OnGradientMuted,
        modifier = modifier,
    )
}

@Composable
private fun ErrorView(message: String, onRetry: () -> Unit) {
    GlassCard(modifier = Modifier.padding(8.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("⚠️", fontSize = 40.sp)
            Text(
                text = message,
                color = OnGradient,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
            )
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GlassWhiteStrong,
                    contentColor = OnGradient,
                ),
            ) { Text("Retry") }
        }
    }
}

@Composable
private fun CenteredMessage(emoji: String, text: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(emoji, fontSize = 56.sp)
        Text(
            text = text,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
            color = OnGradientMuted,
        )
    }
}
