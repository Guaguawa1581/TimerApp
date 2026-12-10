package com.frank.intervaltimer.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.frank.intervaltimer.engine.TimerController
import com.frank.intervaltimer.model.TimerConfig
import com.frank.intervaltimer.model.TimerStore

private sealed interface Screen {
    data object List : Screen
    data class Edit(val id: String?) : Screen
}

@Composable
fun AppRoot(store: TimerStore) {
    var timers by remember { mutableStateOf(store.load()) }
    var screen by remember { mutableStateOf<Screen>(Screen.List) }
    val runState by TimerController.state.collectAsStateWithLifecycle()

    when (val s = screen) {
        is Screen.List -> ListScreen(
            timers = timers,
            onAdd = { screen = Screen.Edit(null) },
            onEdit = { id -> screen = Screen.Edit(id) },
            onRun = { cfg -> TimerController.start(cfg) },
        )

        is Screen.Edit -> EditScreen(
            existing = s.id?.let { id -> timers.find { it.id == id } },
            newIndex = timers.size + 1,
            onBack = { screen = Screen.List },
            onSave = { cfg ->
                timers = if (timers.any { it.id == cfg.id }) {
                    timers.map { if (it.id == cfg.id) cfg else it }
                } else {
                    timers + cfg
                }
                store.save(timers)
                screen = Screen.List
            },
            onDelete = { id ->
                timers = timers.filterNot { it.id == id }
                store.save(timers)
                screen = Screen.List
            },
        )
    }

    runState?.let { rs ->
        RunScreen(
            state = rs,
            onToggle = { TimerController.togglePause() },
            onSkip = { TimerController.skip() },
            onStop = { TimerController.stop() },
            onMute = { TimerController.toggleMute() },
            onRestart = { TimerController.restart() },
        )
    }
}

/** Default config used when creating a brand-new timer. */
fun newTimerDraft(index: Int): TimerConfig =
    TimerConfig.sanitize(null, "計時器 $index", 40, 60, 3, 5, 0.8f, false)
