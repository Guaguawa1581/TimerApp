package com.frank.intervaltimer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.frank.intervaltimer.model.PhaseType
import com.frank.intervaltimer.model.TimerConfig
import com.frank.intervaltimer.ui.theme.AppTheme

/** The little timeline bar shown on list cards and the edit preview. */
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
