package com.learningtoolshed.admin

import java.text.DateFormat
import java.util.Date

/* Dates from the sheet arrive as ISO-8601 UTC. Show them the way the
   sheet's "When" column reads: day, month, time — no year unless it
   isn't this one. */
object Clock {

    fun format(epochMillis: Long): String {
        val fmt = DateFormat.getTimeInstance(DateFormat.SHORT)
        return fmt.format(Date(epochMillis))
    }

    fun formatIdea(iso: String): String {
        val date = parse(iso) ?: return iso
        val now = java.util.Calendar.getInstance()
        val then = java.util.Calendar.getInstance().apply { time = date }

        val sameDay = now.get(java.util.Calendar.YEAR) == then.get(java.util.Calendar.YEAR) &&
            now.get(java.util.Calendar.DAY_OF_YEAR) == then.get(java.util.Calendar.DAY_OF_YEAR)

        return if (sameDay) {
            "Today, " + DateFormat.getTimeInstance(DateFormat.SHORT).format(date)
        } else {
            DateFormat.getDateInstance(DateFormat.MEDIUM).format(date) +
                ", " + DateFormat.getTimeInstance(DateFormat.SHORT).format(date)
        }
    }

    /** How long ago, in the fewest words that are still honest.
        "Today, 9:04 AM" is right for the sheet a reply was sent from
        and too much for a card someone is scanning; here the age is
        what matters, and it falls back to the full date once the age
        stops being interesting. */
    fun relative(iso: String): String {
        val date = parse(iso) ?: return iso
        val diff = System.currentTimeMillis() - date.time
        if (diff < 0) return formatIdea(iso)

        val minutes = diff / 60_000L
        return when {
            minutes < 1 -> "just now"
            minutes < 60 -> "${minutes}m ago"
            minutes < 60 * 24 -> "${minutes / 60}h ago"
            minutes < 60 * 48 -> "yesterday"
            else -> formatIdea(iso)
        }
    }

    /** The ISO string from the sheet as epoch millis, or null when it
        isn't a date at all.

        The backend writes `toISOString()`, which is UTC and ends in Z.
        Until v1.17 the Z was trimmed and the rest read as local time,
        so every idea was off by the phone's UTC offset — seven hours
        in Arizona: a fresh idea read as "7h ago" in one direction, or
        landed in the future and showed a full date in the other. A
        trailing Z (or a +hh:mm offset) is honoured now; a stamp with
        no zone at all is still read as local, as before. */
    fun parse(iso: String): java.util.Date? {
        if (iso.isBlank()) return null
        return try {
            val trimmed = iso.trim()
            val zone: java.util.TimeZone?
            var body: String
            when {
                trimmed.endsWith("Z") || trimmed.endsWith("z") -> {
                    zone = java.util.TimeZone.getTimeZone("UTC")
                    body = trimmed.dropLast(1)
                }
                OFFSET.containsMatchIn(trimmed) -> {
                    val m = OFFSET.find(trimmed)!!
                    zone = java.util.TimeZone.getTimeZone("GMT" + m.value.replace(":", ""))
                    body = trimmed.substring(0, m.range.first)
                }
                else -> {
                    zone = null
                    body = trimmed
                }
            }
            /* Fractional seconds: "…:11.000" in some locales. */
            if (body.contains('.')) body = body.substringBefore('.')
            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US)
            fmt.isLenient = false
            if (zone != null) fmt.timeZone = zone
            fmt.parse(body)
        } catch (err: Exception) {
            null
        }
    }

    /* "+05:30" or "-0700" at the very end, after the time. */
    private val OFFSET = Regex("""(?<=\d)[+-]\d{2}:?\d{2}$""")
}