package com.frank.intervaltimer.engine

import com.frank.intervaltimer.model.Phase
import com.frank.intervaltimer.model.PhaseType
import com.frank.intervaltimer.model.TimerConfig

/** Immutable snapshot of a running workout, observed by the UI and the notification. */
data class RunState(
    val config: TimerConfig,
    val phases: List<Phase>,
    val total: Int,
    val phaseIndex: Int,
    val phaseType: PhaseType,
    val currentRound: Int,
    val remaining: Int,        // seconds left in the current phase (rounded up)
    val phaseProgress: Float,  // 0..1 within the current phase
    val elapsed: Int,          // whole seconds elapsed overall
    val totalRemaining: Int,   // seconds left overall (rounded up)
    val paused: Boolean,
    val done: Boolean,
    val muted: Boolean,
)
