package com.frank.intervaltimer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("間歇計時器", color = c.ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (timers.isEmpty()) "設定運動、休息和回合數" else "${timers.size} 組計時器",
                    color = c.muted, fontSize = 13.sp,
                )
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
                    Text("新增", color = c.bg, fontSize = 15.sp, fontWeight = FontWeight.Bold)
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
                    Text("還沒有計時器", color = c.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("按右上角「新增」，設定運動、休息和回合數。", color = c.muted, fontSize = 13.sp)
                }
            }
        } else {
            timers.forEach { t ->
                TimerCard(t, onEdit = { onEdit(t.id) }, onRun = { onRun(t) })
            }
        }

        Text(
            "按下開始後會發出提示音，並讓螢幕保持亮著。最後 3 秒會嗶，換到運動是高音、換到休息是低音。鎖螢幕或切到別的 App，倒數照常進行、也會繼續嗶，通知列會顯示目前階段。",
            color = c.muted, fontSize = 13.sp,
        )
    }
}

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
            Row(verticalAlignment = Alignment.Top) {
                Row(
                    Modifier.weight(1f),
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
                        ) { Text("範例", color = c.muted, fontSize = 11.sp) }
                    }
                }
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("總長", color = c.muted, fontSize = 11.sp)
                    Text(fmtTime(t.total), color = c.ink, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            PhaseStrip(t, height = 16.dp, modifier = Modifier.fillMaxWidth())

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                SpecItem(c.work, "運動", fmtTime(t.work))
                SpecItem(c.rest, "休息", if (t.rest > 0) fmtTime(t.rest) else "無")
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("×", color = c.muted, fontSize = 13.sp)
                    Text("${t.rounds}", color = c.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text("回合", color = c.muted, fontSize = 13.sp)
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

@Composable
private fun SpecItem(key: androidx.compose.ui.graphics.Color, label: String, value: String) {
    val c = AppTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        KeyDot(key)
        Text(label, color = c.muted, fontSize = 13.sp)
        Text(value, color = c.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}
