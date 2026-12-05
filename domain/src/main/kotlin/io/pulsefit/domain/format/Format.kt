package io.pulsefit.domain.format

import io.pulsefit.domain.model.Comparison
import io.pulsefit.domain.model.TrendDirection
import io.pulsefit.domain.model.UnitSystem
import java.text.NumberFormat
import java.time.Duration
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Formatting rules (documented in Notion › Glossaire des unités et formats):
 *  - French uses a comma decimal separator and a thin no-break space for thousands
 *    (11 324 ; 12,6 km). Never "CAL", always lowercase units: kcal, km, m, bpm, pas, min, h.
 *  - Dates: dd/MM, relative wording for today/yesterday.
 *  - Durations: h:mm:ss while running, "7 h 48" for sleep/aggregates.
 *  - Pace: "6:22 /km".
 * Locale-aware, so switching to English gives "12.6 km", "6:22 /mi", "Jul 4".
 */
object Format {

    private const val THIN_NBSP = '\u202F'

    fun localeFor(language: String): Locale = when (language.lowercase(Locale.ROOT)) {
        "en" -> Locale.UK
        else -> Locale.FRANCE
    }

    fun isFrench(locale: Locale): Boolean = locale.language == "fr"

    fun thousands(value: Int, locale: Locale): String {
        val grouped = NumberFormat.getIntegerInstance(locale).format(value)
        return if (isFrench(locale)) grouped.replace('\u00A0', THIN_NBSP) else grouped
    }

    fun decimal(value: Double, locale: Locale, decimals: Int = 1): String =
        NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
            isGroupingUsed = false
        }.format(value).replace('\u00A0', THIN_NBSP)

    /** Distance with the right unit and the product's rounding (1 decimal). */
    fun distance(meters: Double, locale: Locale, units: UnitSystem): String = when (units) {
        UnitSystem.Metric -> if (meters < 1000) {
            "${thousands(meters.roundToInt(), locale)} m"
        } else {
            "${decimal(meters / 1000.0, locale)} km"
        }
        UnitSystem.Imperial -> {
            val miles = meters / 1609.344
            if (miles < 0.1) "${thousands((meters * 3.28084).roundToInt(), locale)} ft"
            else "${decimal(miles, locale)} mi"
        }
    }

    fun distanceValue(meters: Double, units: UnitSystem): Double =
        if (units == UnitSystem.Metric) meters / 1000.0 else meters / 1609.344

    fun distanceUnit(units: UnitSystem): String = if (units == UnitSystem.Metric) "km" else "mi"

    /** "6:22 /km" — pace is always expressed per km (or per mile). */
    fun pace(secondsPerKm: Int?, units: UnitSystem, locale: Locale): String {
        if (secondsPerKm == null || secondsPerKm <= 0) return "—"
        val per = if (units == UnitSystem.Metric) secondsPerKm else (secondsPerKm * 1.609344).roundToInt()
        val minutes = per / 60
        val seconds = per % 60
        val suffix = distanceUnit(units)
        return "$minutes:${seconds.toString().padStart(2, '0')} /$suffix"
    }

    /** h:mm:ss used by the live session screen. */
    fun stopwatch(totalSeconds: Int): String {
        val safe = abs(totalSeconds)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return "%d:%02d:%02d".format(h, m, s)
    }

    /** Compact duration for lists: "42 min" or "1 h 12". */
    fun duration(minutes: Int, locale: Locale): String {
        if (minutes < 60) return "$minutes min"
        val h = minutes / 60
        val m = minutes % 60
        return if (m == 0) "$h h" else "$h h ${m.toString().padStart(2, '0')}"
    }

    fun hoursMinutes(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return "${h} h ${m.toString().padStart(2, '0')}"
    }

    /** Short date: dd/MM. */
    fun shortDate(date: LocalDate, locale: Locale): String =
        DateTimeFormatter.ofPattern(if (isFrench(locale)) "dd/MM" else "d MMM", locale).format(date)

    fun relativeDate(date: LocalDate, today: LocalDate, locale: Locale): String = when (date) {
        today -> if (isFrench(locale)) "Aujourd'hui" else "Today"
        today.minusDays(1) -> if (isFrench(locale)) "Hier" else "Yesterday"
        else -> shortDate(date, locale)
    }

    /** Date stepper label: today reads "Aujourd'hui", otherwise "05/12". */
    fun stepperLabel(date: LocalDate, today: LocalDate, locale: Locale): String =
        relativeDate(date, today, locale)

    fun timeOfDay(hour: Int, minute: Int = 0): String = "%02d:%02d".format(hour, minute)

    fun nightHourLabel(hour: Int): String = "%02d h".format(hour)

    fun calories(kcal: Int, locale: Locale): String = "${thousands(kcal, locale)} kcal"

    fun steps(count: Int, locale: Locale): String = "${thousands(count, locale)} pas"

    fun bpm(value: Int?): String = if (value == null) "—" else "$value bpm"

    fun percent(value: Int): String = if (value > 0) "+$value %" else "$value %"

    /** Signed comparison that always names its reference period. */
    fun comparison(percent: Int?, referenceLabel: String): Comparison {
        val p = percent ?: 0
        val direction = when {
            p > 0 -> TrendDirection.Up
            p < 0 -> TrendDirection.Down
            else -> TrendDirection.Flat
        }
        return Comparison(p, direction, referenceLabel)
    }

    fun durationBetween(startEpochMillis: Long, endEpochMillis: Long): Duration =
        Duration.ofMillis((endEpochMillis - startEpochMillis).coerceAtLeast(0))
}
