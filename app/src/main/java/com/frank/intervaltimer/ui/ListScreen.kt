package com.frank.intervaltimer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frank.intervaltimer.R
import com.frank.intervaltimer.model.TimerConfig
import com.frank.intervaltimer.model.fmtTime
import com.frank.intervaltimer.ui.theme.AppTheme
import androidx.compose.material3.Text

@Composable
fun ListScreen(
    timers: List<TimerConfig>,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit,
    onRun: (TimerConfig) -> Unit,
    onSettings: () -> Unit,
) {
    val c = AppTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.app_name), color = c.ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (timers.isEmpty()) stringResource(R.string.list_subtitle_empty)
                    else pluralStringResource(R.plurals.list_timer_count, timers.size, timers.size),
                    color = c.muted, fontSize = 13.sp,
                )
            }
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(c.surface2)
                    .clickable { onSettings() },
                contentAlignment = Alignment.Center,
            ) {
                SettingsIcon(c.ink, 22.dp)
            }
            Box(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(c.ink)
                    .clickable { onAdd() }
                    .padding(horizontal = 18.dp, vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PlusIcon(c.bg, 16.dp)
                    Text(stringResource(R.string.action_add), color = c.bg, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (timers.isEmpty()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .border(BorderStroke(1.dp, c.line), RoundedCornerShape(18.dp))
                    .background(c.surface)
                    .padding(vertical = 28.dp, horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.list_empty_title), color = c.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.list_empty_body), color = c.muted, fontSize = 13.sp,
                        lineHeight = HintLineHeight, textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            timers.forEach { t ->
                TimerCard(t, onEdit = { onEdit(t.id) }, onRun = { onRun(t) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimerCard(t: TimerConfig, onEdit: () -> Unit, onRun: () -> Unit) {
    val c = AppTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(BorderStroke(1.dp, c.line), RoundedCornerShape(18.dp))
            .background(c.surface)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onEdit() },
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 名稱靠左、總長靠右；放不下時總長換到下一行，不去擠名稱。
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = SpaceBetweenAtLeast12,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        t.name, color = c.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                    )
                    if (t.sample) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(c.surface2)
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                        ) { Text(stringResource(R.string.badge_sample), color = c.muted, fontSize = 11.sp) }
                    }
                }
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.label_total), color = c.muted, fontSize = 11.sp)
                    Text(fmtTime(t.total), color = c.ink, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            PhaseStrip(t, height = 16.dp, modifier = Modifier.fillMaxWidth())

            // 用 FlowRow：英文或系統字體放大時一行塞不下，就整項換到下一行，
            // 不會把最後一項擠成零寬度（那樣文字會一個字一行，把卡片撐得很高）。
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SpecItem(c.work, stringResource(R.string.phase_work), fmtTime(t.work))
                SpecItem(
                    c.rest, stringResource(R.string.phase_rest),
                    if (t.rest > 0) fmtTime(t.rest) else stringResource(R.string.value_none),
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("×", color = c.muted, fontSize = 13.sp)
                    Text("${t.rounds}", color = c.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(pluralStringResource(R.plurals.unit_rounds, t.rounds), color = c.muted, fontSize = 13.sp)
                }
            }
        }

        Box(
            Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(c.work)
                .clickable { onRun() },
            contentAlignment = Alignment.Center,
        ) {
            PlayIcon(c.onPhase, 24.dp)
        }
    }
}

/** 同一行時像 SpaceBetween 一樣左右分開；FlowRow 判斷放不放得下時，至少算 12dp 間距。 */
private val SpaceBetweenAtLeast12 = object : Arrangement.Horizontal {
    override val spacing: Dp = 12.dp
    override fun Density.arrange(
        totalSize: Int, sizes: IntArray, layoutDirection: LayoutDirection, outPositions: IntArray,
    ) = with(Arrangement.SpaceBetween) { arrange(totalSize, sizes, layoutDirection, outPositions) }
}

@Composable
private fun SpecItem(key: androidx.compose.ui.graphics.Color, label: String, value: String) {
    val c = AppTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        KeyDot(key)
        Text(label, color = c.muted, fontSize = 13.sp)
        Text(value, color = c.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}
