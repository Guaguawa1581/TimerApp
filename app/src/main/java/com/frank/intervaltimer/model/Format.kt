package com.frank.intervaltimer.model

/** 90 -> "1:30", 3661 -> "1:01:01" */
fun fmtTime(sec: Int): String {
    val s = sec.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val ss = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, ss) else "%d:%02d".format(m, ss)
}

/**
 * Mirrors the web prototype's input parsing:
 * "40" -> 40, "90" -> 90, "130" -> 1:30 (90), "1:30" -> 90.
 * Returns null when nothing usable was typed.
 */
fun parseTime(str: String): Int? {
    val t = str.trim()
    if (t.isEmpty()) return null
    if (t.contains(':') || t.contains('：')) {
        val parts = t.split(Regex("[:：]"))
        val mi = parts.getOrNull(0)?.filter { it.isDigit() }?.toIntOrNull() ?: 0
        val se = parts.getOrNull(1)?.filter { it.isDigit() }?.toIntOrNull() ?: 0
        return mi * 60 + se
    }
    val d = t.filter { it.isDigit() }
    if (d.isEmpty()) return null
    return if (d.length <= 2) d.toInt()
    else d.dropLast(2).toInt() * 60 + d.takeLast(2).toInt()
}
