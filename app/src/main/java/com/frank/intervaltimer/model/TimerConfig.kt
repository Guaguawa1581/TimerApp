package com.frank.intervaltimer.model

import java.util.UUID
import kotlin.math.max

enum class PhaseType { PREP, WORK, REST, DONE }

/** One segment of a workout: prep / work / rest, with its absolute start/end in seconds. */
data class Phase(
    val type: PhaseType,
    val dur: Int,
    val round: Int,
    val start: Int,
    val end: Int,
)

/** A saved timer preset. All durations are in whole seconds. */
data class TimerConfig(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "未命名計時器",
    val work: Int = 40,
    val rest: Int = 0,
    val rounds: Int = 1,
    val prep: Int = 0,
    val volume: Float = 0.8f,
    val sample: Boolean = false,
    val vibrate: Boolean = true,
) {
    /** prep + work*rounds + rest*(rounds-1) */
    val total: Int get() = prep + work * rounds + rest * max(0, rounds - 1)

    fun buildPhases(): List<Phase> {
        val out = ArrayList<Phase>()
        var c = 0
        fun push(type: PhaseType, dur: Int, round: Int) {
            out.add(Phase(type, dur, round, c, c + dur))
            c += dur
        }
        if (prep > 0) push(PhaseType.PREP, prep, 0)
        for (r in 1..rounds) {
            push(PhaseType.WORK, work, r)
            if (r < rounds && rest > 0) push(PhaseType.REST, rest, r)
        }
        return out
    }

    companion object {
        private val PREP_OPTIONS = listOf(0, 5, 10, 15)

        fun sanitize(
            id: String?,
            name: String?,
            work: Int,
            rest: Int,
            rounds: Int,
            prep: Int,
            volume: Float,
            sample: Boolean,
            vibrate: Boolean = true,
        ): TimerConfig = TimerConfig(
            id = if (!id.isNullOrBlank()) id else UUID.randomUUID().toString(),
            name = (name ?: "").trim().take(30).ifBlank { "未命名計時器" },
            work = work.coerceIn(1, 3599),
            rest = rest.coerceIn(0, 3599),
            rounds = rounds.coerceIn(1, 99),
            prep = if (prep in PREP_OPTIONS) prep else 0,
            volume = volume.coerceIn(0f, 1f),
            sample = sample,
            vibrate = vibrate,
        )
    }
}
