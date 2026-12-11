package com.frank.intervaltimer.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.frank.intervaltimer.engine.TimerController
import com.frank.intervaltimer.model.TimerConfig
import com.frank.intervaltimer.model.TimerStore

private sealed interface Screen {
    data object List : Screen
    data object Settings : Screen
    data class Edit(val id: String?) : Screen
}

/** Keeps the current screen across Activity recreation (e.g. after changing the language). */
private val ScreenSaver = Saver<Screen, String>(
    save = {
        when (it) {
            Screen.List -> "list"
            Screen.Settings -> "settings"
            is Screen.Edit -> "edit:" + (it.id ?: "")
        }
    },
    restore = {
        when {
            it == "settings" -> Screen.Settings
            it.startsWith("edit:") -> Screen.Edit(it.removePrefix("edit:").ifEmpty { null })
            else -> Screen.List
        }
    },
)

@Composable
fun AppRoot(store: TimerStore) {
    var timers by remember { mutableStateOf(store.load()) }
    var screen by rememberSaveable(stateSaver = ScreenSaver) { mutableStateOf<Screen>(Screen.List) }
    val runState by TimerController.state.collectAsStateWithLifecycle()

    when (val s = screen) {
        is Screen.List -> ListScreen(
            timers = timers,
            onAdd = { screen = Screen.Edit(null) },
            onEdit = { id -> screen = Screen.Edit(id) },
            onRun = { cfg -> TimerController.start(cfg) },
            onSettings = { screen = Screen.Settings },
        )

        is Screen.Settings -> SettingsScreen(onBack = { screen = Screen.List })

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
fun newTimerDraft(name: String): TimerConfig =
    TimerConfig.sanitize(null, name, 40, 60, 3, 5, 0.8f, false)
