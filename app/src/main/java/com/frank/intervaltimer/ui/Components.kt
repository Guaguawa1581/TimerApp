package com.frank.intervaltimer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.frank.intervaltimer.model.PhaseType
import com.frank.intervaltimer.model.TimerConfig
import com.frank.intervaltimer.ui.theme.AppTheme

/** The little timeline bar shown on list cards and the edit preview. */
/**
 * 會換行的說明小字要用這個行高。
 * Material3 的 Text 預設行高固定 24sp，只改 fontSize 的 12～13sp 小字一換行，行距就變成快兩倍
 * （英文說明比較長、常會換行，所以切成英文時特別明顯）。用 em 讓行高跟著字級和系統字體大小等比縮放。
 */
val HintLineHeight = 1.35.em

@Composable
fun PhaseStrip(config: TimerConfig, height: Dp, modifier: Modifier = Modifier) {
    val c = AppTheme.colors
    val phases = remember(config) { config.buildPhases() }
    val gap = if (phases.size > 60) 1.dp else if (phases.size > 24) 2.dp else 2.dp
    Row(
        modifier = modifier.height(height),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        phases.forEach { p ->
            val (col, frac) = when (p.type) {
                PhaseType.WORK -> c.work to 1f
                PhaseType.REST -> c.rest to 0.5f
                else -> c.prep to 0.28f
            }
            Box(
                Modifier
                    .weight(p.dur.toFloat())
                    .fillMaxHeight(frac)
                    .clip(RoundedCornerShape(2.dp))
                    .background(col)
            )
        }
    }
}

/** Small color key square used in labels. */
@Composable
fun KeyDot(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(9.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(color)
    )
}

@Composable
fun RowScope.weightSpacer(weight: Float) {
    Box(Modifier.weight(weight))
}

/** Rounded white card that groups setting rows (edit and settings screens). */
@Composable
fun GroupBox(content: @Composable () -> Unit) {
    val c = AppTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(BorderStroke(1.dp, c.line), RoundedCornerShape(18.dp))
            .background(c.surface),
    ) { content() }
}

/** Hairline between rows inside a [GroupBox]. */
@Composable
fun GroupDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(AppTheme.colors.line))
}

/** Radio-button circle: an outline, filled with a dot when selected. */
@Composable
fun RadioDot(selected: Boolean, modifier: Modifier = Modifier) {
    val c = AppTheme.colors
    Box(
        modifier
            .size(22.dp)
            .clip(CircleShape)
            .border(BorderStroke(2.dp, if (selected) c.work else c.muted), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Box(Modifier.size(11.dp).clip(CircleShape).background(c.work))
    }
}
