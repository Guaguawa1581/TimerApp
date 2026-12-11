package com.frank.intervaltimer.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frank.intervaltimer.R
import com.frank.intervaltimer.engine.RunState
import com.frank.intervaltimer.model.PhaseType
import com.frank.intervaltimer.model.fmtTime
import com.frank.intervaltimer.ui.theme.AppTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RunScreen(
    state: RunState,
    onToggle: () -> Unit,
    onSkip: () -> Unit,
    onStop: () -> Unit,
    onMute: () -> Unit,
    onRestart: () -> Unit,
) {
    val c = AppTheme.colors
    val onP = c.onPhase

    // keep the screen awake while running
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    var confirm by remember { mutableStateOf(false) }

    fun requestStop() {
        if (state.done) onStop() else confirm = true
    }

    BackHandler { requestStop() }

    val target = when (state.phaseType) {
        PhaseType.WORK -> c.work
        PhaseType.REST -> c.rest
        PhaseType.PREP -> c.prep
        PhaseType.DONE -> c.done
    }
    val phase by animateColorAsState(target, label = "phase")

    Box(
        Modifier
            .fillMaxSize()
            .background(phase)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            // top bar
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleBtn(onP.copy(alpha = 0.16f), onClick = { requestStop() }) { CloseIcon(onP, 20.dp) }
                Text(
                    state.config.name,
                    color = onP.copy(alpha = 0.92f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                )
                CircleBtn(onP.copy(alpha = 0.16f), onClick = onMute) {
                    if (state.muted) MutedIcon(onP, 22.dp) else SoundIcon(onP, 22.dp)
                }
            }

            // middle
            Column(
                Modifier.weight(1f).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    phaseLabel(state.phaseType).uppercase(),
                    color = onP,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 8.sp,
                )
                Spacer(Modifier.height(6.dp))
                val digits = if (state.done) fmtTime(state.total) else fmtTime(state.remaining)
                Text(
                    digits,
                    color = if (state.paused) onP.copy(alpha = 0.5f) else onP,
                    fontSize = if (digits.length > 5) 76.sp else 118.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                if (state.paused) {
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(onP)
                            .padding(horizontal = 12.dp, vertical = 3.dp),
                    ) { Text(stringResource(R.string.run_paused), color = phase, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp) }
                }
                Spacer(Modifier.height(10.dp))
                Text(roundText(state), color = onP.copy(alpha = 0.92f), fontSize = 16.sp)

                if (state.config.rounds <= 16) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.widthIn(max = 280.dp).wrapContentWidth(),
                    ) {
                        for (r in 1..state.config.rounds) {
                            val filled = pipFilled(state, r)
                            val now = state.phaseType == PhaseType.WORK && r == state.currentRound
                            Box(
                                Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(if (filled) onP else onP.copy(alpha = if (now) 0.35f else 0f))
                            ) {}
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(nextText(state), color = onP.copy(alpha = 0.85f), fontSize = 15.sp)
            }

            // bottom
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Timeline(state, onP)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(fmtTime(state.elapsed), color = onP, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Text("-" + fmtTime(state.totalRemaining), color = onP, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                }

                if (state.done) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BottomBtn(stringResource(R.string.action_again), filled = false, onClick = onRestart, modifier = Modifier.weight(1f))
                        BottomBtn(stringResource(R.string.action_back_to_list), filled = true, onClick = onStop, modifier = Modifier.weight(1f))
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircleBtn(onP.copy(alpha = 0.18f), size = 64.dp, onClick = { requestStop() }) { StopIcon(onP, 22.dp) }
                        CircleBtn(onP, size = 92.dp, onClick = onToggle) {
                            if (state.paused) PlayIcon(phase, 34.dp) else PauseIcon(phase, 32.dp)
                        }
                        CircleBtn(onP.copy(alpha = 0.18f), size = 64.dp, onClick = onSkip) { SkipIcon(onP, 24.dp) }
                    }
                }
            }
        }

        if (confirm) {
            ConfirmEnd(onKeep = { confirm = false }, onEnd = { confirm = false; onStop() })
        }
    }
}

@Composable
private fun Timeline(state: RunState, onP: Color) {
    val gap = if (state.phases.size > 60) 1.dp else 3.dp
    Row(
        Modifier.fillMaxWidth().height(20.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        state.phases.forEachIndexed { j, p ->
            val frac = when (p.type) {
                PhaseType.REST -> 0.5f
                PhaseType.PREP -> 0.28f
                else -> 1f
            }
            val fill = when {
                state.done -> 1f
                j < state.phaseIndex -> 1f
                j == state.phaseIndex -> state.phaseProgress
                else -> 0f
            }
            Box(
                Modifier
                    .weight(p.dur.toFloat())
                    .fillMaxHeight(frac)
                    .clip(RoundedCornerShape(3.dp))
                    .background(onP.copy(alpha = 0.26f)),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fill)
                        .background(onP)
                )
            }
        }
    }
}

@Composable
private fun CircleBtn(
    bg: Color,
    size: androidx.compose.ui.unit.Dp = 44.dp,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun BottomBtn(label: String, filled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = AppTheme.colors
    val onP = c.onPhase
    Box(
        modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (filled) onP else onP.copy(alpha = 0.18f))
            .clickable { onClick() }
            .heightIn(min = 56.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (filled) c.ink else onP, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ConfirmEnd(onKeep: () -> Unit, onEnd: () -> Unit) {
    val c = AppTheme.colors
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier
                .safeDrawingPadding()
                .padding(16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(c.surface)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.confirm_end_title), color = c.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .background(c.surface2)
                        .clickable { onKeep() }
                        .heightIn(min = 50.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(stringResource(R.string.action_keep_going), color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .background(c.work)
                        .clickable { onEnd() }
                        .heightIn(min = 50.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(stringResource(R.string.action_end), color = c.onPhase, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun phaseLabel(t: PhaseType) = stringResource(
    when (t) {
        PhaseType.PREP -> R.string.phase_prep
        PhaseType.WORK -> R.string.phase_work
        PhaseType.REST -> R.string.phase_rest
        PhaseType.DONE -> R.string.phase_done
    }
)

@Composable
private fun roundText(s: RunState): String {
    val r = s.config.rounds
    return when (s.phaseType) {
        PhaseType.PREP -> pluralStringResource(R.plurals.run_prep_rounds, r, r)
        PhaseType.WORK -> stringResource(R.string.run_round, s.currentRound, r)
        PhaseType.REST -> stringResource(R.string.run_rest_round, s.currentRound, r - s.currentRound)
        PhaseType.DONE -> pluralStringResource(R.plurals.run_all_done, r, r)
    }
}

@Composable
private fun nextText(s: RunState): String {
    if (s.done) return stringResource(R.string.run_total_time)
    val next = s.phases.getOrNull(s.phaseIndex + 1) ?: return stringResource(R.string.run_last_segment)
    return stringResource(R.string.run_next, phaseLabel(next.type), fmtTime(next.dur))
}

private fun pipFilled(s: RunState, r: Int): Boolean {
    if (s.done) return true
    return if (s.phaseType == PhaseType.REST) r <= s.currentRound else r < s.currentRound
}
