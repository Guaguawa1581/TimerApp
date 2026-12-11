package com.frank.intervaltimer.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frank.intervaltimer.R
import com.frank.intervaltimer.engine.TimerController
import com.frank.intervaltimer.model.AppLanguage
import com.frank.intervaltimer.model.AppSettings
import com.frank.intervaltimer.model.SoundEvent
import com.frank.intervaltimer.model.SoundPack
import com.frank.intervaltimer.ui.theme.AppTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val c = AppTheme.colors
    val context = LocalContext.current
    var pack by remember { mutableStateOf(AppSettings.soundPack(context)) }
    val language = remember { AppSettings.language(context) }

    BackHandler { onBack() }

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
            Text(stringResource(R.string.settings_title), color = c.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        // alert sound
        GroupBox {
            SectionHeader(stringResource(R.string.settings_sound), stringResource(R.string.settings_sound_hint))
            SoundPack.entries.forEach { p ->
                GroupDivider()
                OptionRow(
                    title = stringResource(p.title),
                    subtitle = stringResource(p.description),
                    selected = p == pack,
                    onClick = {
                        pack = p
                        AppSettings.setSoundPack(context, p)
                        TimerController.previewPack(p)
                    },
                )
            }
            GroupDivider()
            Text(
                stringResource(R.string.settings_listen),
                color = c.muted, fontSize = 13.sp,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
            )
            FlowRow(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ListenChip(stringResource(R.string.sound_event_tick)) { TimerController.previewEvent(SoundEvent.TICK) }
                ListenChip(stringResource(R.string.phase_work)) { TimerController.previewEvent(SoundEvent.WORK) }
                ListenChip(stringResource(R.string.phase_rest)) { TimerController.previewEvent(SoundEvent.REST) }
                ListenChip(stringResource(R.string.phase_done)) { TimerController.previewEvent(SoundEvent.FINISH) }
            }
        }

        // language
        GroupBox {
            SectionHeader(stringResource(R.string.settings_language), null)
            AppLanguage.entries.forEach { lang ->
                GroupDivider()
                OptionRow(
                    title = stringResource(
                        when (lang) {
                            AppLanguage.SYSTEM -> R.string.language_system
                            AppLanguage.ENGLISH -> R.string.language_english
                            AppLanguage.CHINESE_TRADITIONAL -> R.string.language_chinese_traditional
                        }
                    ),
                    subtitle = null,
                    selected = lang == language,
                    onClick = {
                        if (lang != language) {
                            AppSettings.setLanguage(context, lang)
                            // rebuild the screen so every string is reloaded in the new language
                            context.findActivity()?.recreate()
                        }
                    },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SectionHeader(title: String, hint: String?) {
    val c = AppTheme.colors
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp)) {
        Text(title, color = c.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        if (hint != null) Text(hint, color = c.muted, fontSize = 12.sp, lineHeight = HintLineHeight)
    }
}

@Composable
private fun OptionRow(title: String, subtitle: String?, selected: Boolean, onClick: () -> Unit) {
    val c = AppTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        RadioDot(selected)
        Column(Modifier.weight(1f)) {
            Text(title, color = c.ink, fontSize = 16.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold)
            if (subtitle != null) Text(subtitle, color = c.muted, fontSize = 12.sp, lineHeight = HintLineHeight)
        }
    }
}

@Composable
private fun ListenChip(label: String, onClick: () -> Unit) {
    val c = AppTheme.colors
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(c.surface2)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) { Text(label, color = c.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
