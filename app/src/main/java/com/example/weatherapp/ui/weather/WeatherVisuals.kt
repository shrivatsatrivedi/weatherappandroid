package com.example.weatherapp.ui.weather

import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Visual + formatting helpers shared by the weather UI. Kept separate from the
 * composables so the screen file stays focused on layout.
 */

/** Soft white used for glass cards layered over the gradient. */
val GlassWhite = Color.White.copy(alpha = 0.15f)
val GlassWhiteStrong = Color.White.copy(alpha = 0.22f)
val OnGradient = Color.White
val OnGradientMuted = Color.White.copy(alpha = 0.75f)

/**
 * A two/three-stop vertical gradient chosen to match the weather condition and
 * time of day. Derived from the OpenWeatherMap icon code (e.g. "10d"):
 * the first two digits encode the condition group, the trailing letter the
 * day/night state. All gradients are dark enough that white text stays legible.
 */
fun gradientForIcon(iconCode: String): List<Color> {
    val night = iconCode.endsWith("n")
    val group = iconCode.take(2)

    return when (group) {
        "01" -> if (night) listOf(hex("0F2027"), hex("203A43"), hex("2C5364"))
        else listOf(hex("2980B9"), hex("4A90D9"), hex("6DD5FA"))

        "02", "03", "04" -> if (night) listOf(hex("232A34"), hex("3A4A5A"), hex("4B6075"))
        else listOf(hex("4B6075"), hex("6E8398"), hex("90A4AE"))

        "09", "10" -> if (night) listOf(hex("1C2530"), hex("2C3E50"), hex("3A4F66"))
        else listOf(hex("3A4F66"), hex("4E6B82"), hex("6587A0"))

        "11" -> listOf(hex("16161E"), hex("2B2B3C"), hex("414158"))

        "13" -> if (night) listOf(hex("2C3A52"), hex("4A5E80"), hex("6E84A8"))
        else listOf(hex("5C7AA8"), hex("7E9BC4"), hex("9DB6D9"))

        "50" -> if (night) listOf(hex("373B44"), hex("4C5263"), hex("656D7E"))
        else listOf(hex("5D6675"), hex("7C8595"), hex("9AA3B2"))

        else -> if (night) listOf(hex("141E30"), hex("243B55"))
        else listOf(hex("2980B9"), hex("6DD5FA"))
    }
}

/** Neutral gradient for the idle / loading / error states (no weather yet). */
val NeutralGradient = listOf(hex("2C3E50"), hex("4C5C6E"), hex("64748B"))

/** Warm-to-cool gradient used for the temperature range bars. */
val TempBarBrush = listOf(hex("4FC3F7"), hex("FFD54F"), hex("FF8A65"))

/** Converts a wind bearing in degrees to a 16-point compass label. */
fun windDirection(deg: Int): String {
    val points = listOf(
        "N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE",
        "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW",
    )
    val normalized = (((deg % 360) + 360) % 360).toDouble()
    val sector = Math.round(normalized / 22.5).toInt() % 16
    return points[sector]
}

private fun hex(value: String): Color = Color(("FF$value").toLong(16))

// ---- Timezone-aware formatting -------------------------------------------------
// Times come back as UTC epochs; adding the city's UTC offset and formatting in
// GMT yields the city's local wall-clock time regardless of the device timezone.

private fun formatUtcShifted(epochSeconds: Long, offsetSeconds: Int, pattern: String): String {
    val sdf = SimpleDateFormat(pattern, Locale.getDefault())
    sdf.timeZone = TimeZone.getTimeZone("GMT")
    return sdf.format(Date((epochSeconds + offsetSeconds) * 1000))
}

/** e.g. "6:42 AM" */
fun formatClock(epochSeconds: Long, offsetSeconds: Int): String =
    formatUtcShifted(epochSeconds, offsetSeconds, "h:mm a")

/** e.g. "3 PM" — for the hourly strip. */
fun formatHour(epochSeconds: Long, offsetSeconds: Int): String =
    formatUtcShifted(epochSeconds, offsetSeconds, "h a")

/** e.g. "Mon 30" — for the daily list. */
fun formatDay(epochSeconds: Long, offsetSeconds: Int): String =
    formatUtcShifted(epochSeconds, offsetSeconds, "EEE d")

/** e.g. "Monday, 30 Jun" — for the hero header. */
fun formatFullDate(epochSeconds: Long, offsetSeconds: Int): String =
    formatUtcShifted(epochSeconds, offsetSeconds, "EEEE, d MMM")
