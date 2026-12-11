package com.frank.intervaltimer.engine

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat
import com.frank.intervaltimer.model.Phase
import com.frank.intervaltimer.model.PhaseType
import com.frank.intervaltimer.model.TimerConfig
import com.frank.intervaltimer.service.TimerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Single source of truth for a running workout. Lives for the whole process so timing
 * keeps going when the Activity is gone; the foreground service keeps the process alive
 * and shows the notification. Time is derived from a start timestamp (not a per-second
 * decrement), so it never drifts when the app is backgrounded or the screen is off.
 */
object TimerController {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null

    private val _state = MutableStateFlow<RunState?>(null)
    val state: StateFlow<RunState?> = _state.asStateFlow()

    private lateinit var appContext: Context
    private var beeper: Beeper? = null
    private var vibrator: Vibrator? = null

    // --- run variables ---
    private var config: TimerConfig? = null
    private var phases: List<Phase> = emptyList()
    private var total = 0
    private var startMs = 0L
    private var pausedAt: Long? = null
    private var idx = -1
    private var done = false
    private var muted = false

    // --- scheduled beeps (offset seconds from start) ---
    private data class Beep(val offset: Double, val freq: Double, val dur: Double)

    private var beepList: List<Beep> = emptyList()
    private var beepPtr = 0

    fun init(context: Context) {
        if (::appContext.isInitialized) return
        appContext = context.applicationContext
        beeper = Beeper()
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    fun start(cfg: TimerConfig) {
        resetRun()
        config = cfg
        phases = cfg.buildPhases()
        total = phases.lastOrNull()?.end ?: 0
        startMs = System.currentTimeMillis()
        pausedAt = null
        idx = -1
        done = false
        muted = false
        beeper?.setVolume(cfg.volume)
        buildBeeps()
        resetBeepPtr(0.0)
        ContextCompat.startForegroundService(appContext, Intent(appContext, TimerService::class.java))
        startTick()
        emit(0.0)
    }

    fun restart() {
        val c = config ?: return
        start(c)
    }

    fun togglePause() {
        if (config == null || done) return
        val p = pausedAt
        if (p != null) {
            startMs += System.currentTimeMillis() - p
            pausedAt = null
            resetBeepPtr(elapsedSec())
            startTick()
        } else {
            pausedAt = System.currentTimeMillis()
            tickJob?.cancel()
        }
        emit()
    }

    fun skip() {
        if (config == null || done) return
        val e = elapsedSec()
        var i = 0
        while (i < phases.size - 1 && e >= phases[i].end) i++
        val next = phases.getOrNull(i + 1)
        if (next == null) {
            if (!muted) playFinishSound()
            finish()
            return
        }
        val ref = pausedAt ?: System.currentTimeMillis()
        startMs = ref - next.start.toLong() * 1000
        resetBeepPtr(next.start.toDouble())
        if (pausedAt == null) tick() else emit()
    }

    fun toggleMute() {
        if (config == null) return
        muted = !muted
        emit()
    }

    fun stop() {
        resetRun(stopService = true)
        _state.value = null
    }

    /** Preview tone for the edit screen's volume slider. */
    fun preview(volume: Float) {
        val b = beeper ?: return
        b.setVolume(volume)
        b.play(880.0, 0.12)
        scope.launch {
            delay(260)
            b.play(1175.0, 0.5)
        }
    }

    // ---------------------------------------------------------------

    private fun elapsedSec(): Double {
        val ref = pausedAt ?: System.currentTimeMillis()
        return (ref - startMs) / 1000.0
    }

    private fun startTick() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive) {
                tick()
                if (done || pausedAt != null) break
                delay(40)
            }
        }
    }

    private fun tick() {
        if (config == null) return
        val e = elapsedSec()
        // play any beep that is now due
        if (pausedAt == null) {
            while (beepPtr < beepList.size && beepList[beepPtr].offset <= e) {
                val b = beepList[beepPtr]
                if (!muted) beeper?.play(b.freq, b.dur)
                beepPtr++
            }
        }
        if (e >= total) {
            finish()
            return
        }
        var i = 0
        while (i < phases.size - 1 && e >= phases[i].end) i++
        if (i != idx) {
            val first = idx == -1
            idx = i
            if (!first && config?.vibrate == true) vibrate(180)
        }
        emit(e)
    }

    private fun emit(elapsed: Double = elapsedSec()) {
        val cfg = config
        if (cfg == null) {
            _state.value = null
            return
        }
        if (done) return
        val e = elapsed.coerceIn(0.0, total.toDouble())
        var i = 0
        while (i < phases.size - 1 && e >= phases[i].end) i++
        val p = phases[i]
        _state.value = RunState(
            config = cfg,
            phases = phases,
            total = total,
            phaseIndex = i,
            phaseType = p.type,
            currentRound = p.round,
            remaining = ceil(p.end - e - 1e-6).toInt().coerceAtLeast(0),
            phaseProgress = ((e - p.start) / p.dur).coerceIn(0.0, 1.0).toFloat(),
            elapsed = floor(e + 1e-6).toInt(),
            totalRemaining = ceil(total - e - 1e-6).toInt().coerceAtLeast(0),
            paused = pausedAt != null,
            done = false,
            muted = muted,
        )
    }

    private fun finish() {
        if (done) return
        done = true
        tickJob?.cancel()
        if (!muted) playFinishSound()
        if (config?.vibrate == true) vibratePattern(longArrayOf(0, 200, 100, 200, 100, 400))
        val cfg = config ?: return
        _state.value = RunState(
            config = cfg,
            phases = phases,
            total = total,
            phaseIndex = phases.size - 1,
            phaseType = PhaseType.DONE,
            currentRound = cfg.rounds,
            remaining = 0,
            phaseProgress = 1f,
            elapsed = total,
            totalRemaining = 0,
            paused = false,
            done = true,
            muted = muted,
        )
    }

    private fun resetRun(stopService: Boolean = false) {
        tickJob?.cancel()
        tickJob = null
        config = null
        phases = emptyList()
        total = 0
        pausedAt = null
        idx = -1
        done = false
        beepList = emptyList()
        beepPtr = 0
        if (stopService && ::appContext.isInitialized) {
            appContext.stopService(Intent(appContext, TimerService::class.java))
        }
    }

    private fun buildBeeps() {
        val list = ArrayList<Beep>()
        for (p in phases) {
            if (p.type != PhaseType.PREP) {
                val freq = if (p.type == PhaseType.WORK) 1175.0 else 587.0
                val dur = if (p.type == PhaseType.WORK) 0.5 else 0.7
                list.add(Beep(p.start.toDouble(), freq, dur))
            }
            for (k in 3 downTo 1) {
                val s = p.end - k
                if (s > p.start + 0.5) list.add(Beep(s.toDouble(), 880.0, 0.12))
            }
        }
        list.sortBy { it.offset }
        beepList = list
    }

    private fun resetBeepPtr(e: Double) {
        var i = 0
        while (i < beepList.size && beepList[i].offset < e - 0.02) i++
        beepPtr = i
    }

    private fun playFinishSound() {
        beeper?.play(1175.0, 0.15)
        beeper?.play(1175.0, 0.15)
        beeper?.play(1568.0, 0.8)
    }

    private fun vibrate(ms: Long) {
        vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    private fun vibratePattern(pattern: LongArray) {
        vibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
    }
}
