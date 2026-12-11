package com.frank.intervaltimer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frank.intervaltimer.R
import com.frank.intervaltimer.engine.TimerController
import com.frank.intervaltimer.model.TimerConfig
import com.frank.intervaltimer.model.fmtTime
import com.frank.intervaltimer.model.parseTime
import com.frank.intervaltimer.ui.theme.AppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun EditScreen(
    existing: TimerConfig?,
    newIndex: Int,
    onBack: () -> Unit,
    onSave: (TimerConfig) -> Unit,
    onDelete: (String) -> Unit,
) {
    val c = AppTheme.colors
    val defaultName = stringResource(R.string.default_timer_name, newIndex)
    val base = remember(existing, newIndex) { existing ?: newTimerDraft(defaultName) }

    var name by remember { mutableStateOf(base.name) }
    var work by remember { mutableIntStateOf(base.work) }
    var rest by remember { mutableIntStateOf(base.rest) }
    var rounds by remember { mutableIntStateOf(base.rounds) }
    var prep by remember { mutableIntStateOf(base.prep) }
    var volumePct by remember { mutableIntStateOf((base.volume * 100).toInt()) }
    var vibrate by remember { mutableStateOf(base.vibrate) }
    var deleteArmed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current

    val previewConfig = TimerConfig.sanitize(base.id, name, work, rest, rounds, prep, volumePct / 100f, false, vibrate)

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onBack() },
                contentAlignment = Alignment.Center,
            ) { BackIcon(c.ink, 24.dp) }
            Text(
                stringResource(if (existing != null) R.string.edit_title_edit else R.string.edit_title_new),
                color = c.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold,
            )
        }

        // name
        GroupBox {
            BasicTextField(
                value = name,
                onValueChange = { name = it.take(30) },
                textStyle = TextStyle(color = c.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                cursorBrush = SolidColor(c.ink),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                decorationBox = { inner ->
                    Box {
                        if (name.isEmpty()) Text(stringResource(R.string.edit_name_hint), color = c.muted, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        inner()
                    }
                },
            )
        }

        // work / rest / rounds steppers
        GroupBox {
            StepperRow(
                label = stringResource(R.string.phase_work), hint = stringResource(R.string.hint_work), keyColor = c.work,
                value = work, isTime = true,
                onStep = { count, dir -> work = bump(work, true, 5, dir, count, 5, 3599) },
                onCommit = { work = it.coerceIn(1, 3599) },
            )
            GroupDivider()
            StepperRow(
                label = stringResource(R.string.phase_rest), hint = stringResource(R.string.hint_rest), keyColor = c.rest,
                value = rest, isTime = true,
                onStep = { count, dir -> rest = bump(rest, true, 5, dir, count, 0, 3599) },
                onCommit = { rest = it.coerceIn(0, 3599) },
            )
            GroupDivider()
            StepperRow(
                label = stringResource(R.string.label_rounds), hint = stringResource(R.string.hint_rounds), keyColor = null,
                value = rounds, isTime = false,
                onStep = { count, dir -> rounds = bump(rounds, false, 1, dir, count, 1, 99) },
                onCommit = { rounds = it.coerceIn(1, 99) },
            )
        }

        // prep + volume
        GroupBox {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column {
                    Text(stringResource(R.string.label_prep), color = c.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.hint_prep), color = c.muted, fontSize = 12.sp, lineHeight = HintLineHeight)
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.surface2)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    listOf(0, 5, 10, 15).forEach { v ->
                        val lbl = if (v == 0) stringResource(R.string.prep_off) else stringResource(R.string.prep_seconds, v)
                        val sel = prep == v
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (sel) c.surface else androidx.compose.ui.graphics.Color.Transparent)
                                .clickable { prep = v }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(lbl, color = if (sel) c.ink else c.muted, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            GroupDivider()
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column {
                    Text(stringResource(R.string.label_volume), color = c.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.hint_volume), color = c.muted, fontSize = 12.sp, lineHeight = HintLineHeight)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Slider(
                        value = volumePct.toFloat(),
                        onValueChange = { volumePct = (Math.round(it / 5f) * 5) },
                        valueRange = 0f..100f,
                        steps = 19,
                        colors = SliderDefaults.colors(
                            thumbColor = c.work, activeTrackColor = c.work, inactiveTrackColor = c.line,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Text("$volumePct%", color = c.ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(52.dp), textAlign = TextAlign.End)
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(c.surface2)
                            .clickable { TimerController.preview(volumePct / 100f) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) { Text(stringResource(R.string.action_test), color = c.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                }
            }
            GroupDivider()
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.label_vibrate), color = c.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.hint_vibrate), color = c.muted, fontSize = 12.sp, lineHeight = HintLineHeight)
                }
                Switch(
                    checked = vibrate,
                    onCheckedChange = { vibrate = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = c.onPhase,
                        checkedTrackColor = c.work,
                    ),
                )
            }
        }

        // preview
        Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PhaseStrip(previewConfig, height = 20.dp, modifier = Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.label_total), color = c.muted, fontSize = 13.sp)
                    Text(fmtTime(previewConfig.total), color = c.ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                }
                // 說明吃掉剩下的寬度、靠右；英文太長時在自己的範圍內換行，不會壓到總長。
                Text(
                    stringResource(if (rest > 0) R.string.note_ends_without_rest else R.string.note_no_rest),
                    color = c.muted, fontSize = 13.sp, lineHeight = HintLineHeight,
                    textAlign = TextAlign.End, modifier = Modifier.weight(1f),
                )
            }
        }

        // actions
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (existing != null) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (deleteArmed) c.work else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable {
                            if (!deleteArmed) {
                                deleteArmed = true
                                scope.launch { delay(3000); deleteArmed = false }
                            } else {
                                onDelete(existing.id)
                            }
                        }
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(if (deleteArmed) R.string.action_delete_confirm else R.string.action_delete),
                        color = if (deleteArmed) c.onPhase else c.work,
                        fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    )
                }
            }
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(999.dp))
                    .background(c.ink)
                    .clickable {
                        focus.clearFocus()
                        onSave(
                            TimerConfig.sanitize(
                                base.id,
                                name.ifBlank { defaultName },
                                work, rest, rounds, prep, volumePct / 100f, false, vibrate,
                            )
                        )
                    }
                    .heightIn(min = 52.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.action_save), color = c.bg, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StepperRow(
    label: String,
    hint: String,
    keyColor: androidx.compose.ui.graphics.Color?,
    value: Int,
    isTime: Boolean,
    onStep: (count: Int, dir: Int) -> Unit,
    onCommit: (Int) -> Unit,
) {
    val c = AppTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (keyColor != null) KeyDot(keyColor)
                Text(label, color = c.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Text(hint, color = c.muted, fontSize = 12.sp, lineHeight = HintLineHeight)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            StepButton(onStep = { onStep(it, -1) }) { MinusIcon(c.ink, 18.dp) }
            ValueField(value = value, isTime = isTime, onCommit = onCommit)
            StepButton(onStep = { onStep(it, +1) }) { PlusIcon(c.ink, 18.dp) }
        }
    }
}

@Composable
private fun StepButton(onStep: (count: Int) -> Unit, content: @Composable () -> Unit) {
    val c = AppTheme.colors
    var pressed by remember { mutableStateOf(false) }
    LaunchedEffect(pressed) {
        if (pressed) {
            var n = 0
            onStep(n)
            delay(420)
            while (pressed) {
                n++
                onStep(n)
                delay(90)
            }
        }
    }
    Box(
        Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(c.surface2)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun ValueField(value: Int, isTime: Boolean, onCommit: (Int) -> Unit) {
    val c = AppTheme.colors
    var text by remember { mutableStateOf(if (isTime) fmtTime(value) else value.toString()) }
    LaunchedEffect(value) { text = if (isTime) fmtTime(value) else value.toString() }
    val focus = LocalFocusManager.current

    fun commit() {
        val v = if (isTime) parseTime(text) else text.filter { it.isDigit() }.toIntOrNull()
        onCommit(v ?: value)
    }

    BasicTextField(
        value = text,
        onValueChange = { text = it },
        textStyle = TextStyle(color = c.ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(c.ink),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { commit(); focus.clearFocus() }),
        modifier = Modifier
            .width(76.dp)
            .onFocusChanged { if (!it.isFocused) commit() },
    )
}

/** Mirrors the prototype's ± logic: time fields snap to the step grid. */
private fun bump(value: Int, isTime: Boolean, step: Int, dir: Int, count: Int, min: Int, max: Int): Int {
    val mult = if (isTime && count > 10) 6 else 1
    val s = step * mult
    val v = if (isTime) {
        if (dir > 0) (value / s) * s + s
        else {
            val up = (value + s - 1) / s
            up * s - s
        }
    } else {
        value + dir * s
    }
    return v.coerceIn(min, max)
}
