package com.frank.intervaltimer.model

import androidx.annotation.StringRes
import com.frank.intervaltimer.R

/**
 * A set of alert sounds. Each pack is a folder of WAV files at assets/sounds/<id>/,
 * rendered by tools/gen_sounds.py. Every folder has the same four files (see SoundEvent).
 */
enum class SoundPack(val id: String, @StringRes val title: Int, @StringRes val description: Int) {
    CLASSIC("classic", R.string.sound_classic, R.string.sound_classic_desc),
    SOFT("soft", R.string.sound_soft, R.string.sound_soft_desc),
    BELL("bell", R.string.sound_bell, R.string.sound_bell_desc),
    DIGITAL("digital", R.string.sound_digital, R.string.sound_digital_desc),
    WOOD("wood", R.string.sound_wood, R.string.sound_wood_desc);

    companion object {
        val DEFAULT = CLASSIC
        fun fromId(id: String?): SoundPack = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/** The moments that make a sound. [file] is the WAV name inside a pack folder. */
enum class SoundEvent(val file: String) {
    TICK("tick"),     // each of the last 3 seconds of a segment
    WORK("work"),     // a work segment starts
    REST("rest"),     // a rest segment starts
    FINISH("finish"), // the whole workout is done
}
