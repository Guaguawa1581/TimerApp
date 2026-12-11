package com.frank.intervaltimer.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.frank.intervaltimer.model.SoundEvent
import com.frank.intervaltimer.model.SoundPack
import java.io.IOException
import java.util.EnumMap

/**
 * Plays the alert sounds. They are pre-rendered WAV files (assets/sounds/<pack>/, made by
 * tools/gen_sounds.py), so the waveform is clean and band-limited. The current pack is
 * loaded into a SoundPool once; playing is then instant, overlapping sounds mix, and
 * SoundPool handles the end of each sound itself, so nothing gets cut off.
 */
class Beeper(context: Context) {

    private val assets = context.applicationContext.assets
    private val lock = Any()

    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    // all guarded by [lock]
    private var pack: SoundPack? = null
    private val sampleIds = EnumMap<SoundEvent, Int>(SoundEvent::class.java)
    private val loaded = HashSet<Int>()
    private val pending = HashMap<Int, Float>() // asked to play before loading finished: sample -> volume

    @Volatile
    private var volume: Float = 0.8f

    init {
        // Loading is asynchronous. Right after switching packs (e.g. the preview in
        // settings) a sound may be requested before it's ready; play it once it is.
        pool.setOnLoadCompleteListener { p, sampleId, status ->
            val vol = synchronized(lock) {
                if (status == 0 && sampleId in sampleIds.values) loaded += sampleId
                pending.remove(sampleId)
            }
            if (status == 0 && vol != null) p.play(sampleId, vol, vol, 1, 0, 1f)
        }
    }

    fun setVolume(v: Float) {
        volume = v.coerceIn(0f, 1f)
    }

    fun setPack(newPack: SoundPack) {
        synchronized(lock) {
            if (newPack == pack) return
            sampleIds.values.forEach { pool.unload(it) }
            sampleIds.clear()
            loaded.clear()
            pending.clear()
            pack = newPack
            for (event in SoundEvent.entries) {
                try {
                    assets.openFd("sounds/${newPack.id}/${event.file}.wav").use { fd ->
                        sampleIds[event] = pool.load(fd, 1)
                    }
                } catch (_: IOException) {
                    // missing file: that event just stays silent
                }
            }
        }
    }

    /** True once every sound of the current pack has finished loading. */
    fun isReady(): Boolean = synchronized(lock) { sampleIds.values.all { it in loaded } }

    /** Plays [event] from the current pack at [vol] (defaults to the volume set by [setVolume]). */
    fun play(event: SoundEvent, vol: Float = volume) {
        if (vol <= 0f) return
        val id = synchronized(lock) {
            val id = sampleIds[event] ?: return
            if (id !in loaded) {
                pending[id] = vol
                return
            }
            id
        }
        pool.play(id, vol, vol, 1, 0, 1f)
    }
}
