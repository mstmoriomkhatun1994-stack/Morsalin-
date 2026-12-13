package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.WeaponCategory
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class GameSoundEngine {

    @Volatile
    var enabled: Boolean = true

    private val sampleRate = 22050
    private val executor = Executors.newFixedThreadPool(4)

    private val arShot = synthGunshot(durationSec = 0.14f, baseFreq = 190f, decay = 22f, punch = 0.9f)
    private val smgShot = synthGunshot(durationSec = 0.09f, baseFreq = 260f, decay = 32f, punch = 0.65f)
    private val shotgunShot = synthGunshot(durationSec = 0.25f, baseFreq = 110f, decay = 12f, punch = 1.0f)
    private val sniperShot = synthGunshot(durationSec = 0.28f, baseFreq = 145f, decay = 10f, punch = 1.0f)
    private val pistolShot = synthGunshot(durationSec = 0.11f, baseFreq = 230f, decay = 26f, punch = 0.72f)
    private val explosionSound = synthGunshot(durationSec = 0.55f, baseFreq = 62f, decay = 5.5f, punch = 1.0f)
    private val footstepSound = synthTone(durationSec = 0.06f, freqStart = 95f, freqEnd = 42f, noiseMix = 0.45f, gain = 0.28f)
    private val reloadSound = synthTone(durationSec = 0.09f, freqStart = 680f, freqEnd = 980f, noiseMix = 0.15f, gain = 0.35f)
    private val hitMarkerSound = synthTone(durationSec = 0.05f, freqStart = 1450f, freqEnd = 900f, noiseMix = 0.05f, gain = 0.38f)
    private val lootSound = synthTone(durationSec = 0.12f, freqStart = 520f, freqEnd = 880f, noiseMix = 0.0f, gain = 0.35f)
    private val uiClickSound = synthTone(durationSec = 0.035f, freqStart = 760f, freqEnd = 620f, noiseMix = 0.0f, gain = 0.25f)
    private val victorySound = synthVictoryChord()
    private val ambientWindSurf = synthAmbientWindSurf()

    @Volatile
    private var ambientTrack: AudioTrack? = null
    @Volatile
    private var ambientWanted: Boolean = false

    fun setSoundEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        if (!isEnabled) {
            stopAmbientInternal(keepWanted = true)
        } else if (ambientWanted) {
            startAmbientLoop()
        }
    }

    fun startAmbientLoop() {
        ambientWanted = true
        if (!enabled) return
        executor.execute {
            synchronized(this@GameSoundEngine) {
                if (!enabled || !ambientWanted || ambientTrack != null) return@synchronized
                runCatching {
                    val track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_AMBIENCE)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(sampleRate)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(ambientWindSurf.size * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()

                    track.write(ambientWindSurf, 0, ambientWindSurf.size)
                    track.setLoopPoints(0, ambientWindSurf.size, -1)
                    track.setVolume(0.32f)
                    track.play()
                    ambientTrack = track
                }
            }
        }
    }

    fun stopAmbientLoop() {
        ambientWanted = false
        stopAmbientInternal(keepWanted = false)
    }

    private fun stopAmbientInternal(keepWanted: Boolean) {
        if (!keepWanted) ambientWanted = false
        synchronized(this) {
            runCatching {
                ambientTrack?.stop()
                ambientTrack?.release()
            }
            ambientTrack = null
        }
    }

    fun playWeaponFire(category: WeaponCategory) {
        if (!enabled) return
        val samples = when (category) {
            WeaponCategory.ASSAULT_RIFLE -> arShot
            WeaponCategory.SMG -> smgShot
            WeaponCategory.SHOTGUN -> shotgunShot
            WeaponCategory.SNIPER -> sniperShot
            WeaponCategory.PISTOL -> pistolShot
            WeaponCategory.GRENADE -> reloadSound
        }
        playBuffer(samples)
    }

    fun playFootstep() {
        if (!enabled) return
        playBuffer(footstepSound)
    }

    fun playReload() {
        if (!enabled) return
        playBuffer(reloadSound)
    }

    fun playHitMarker() {
        if (!enabled) return
        playBuffer(hitMarkerSound)
    }

    fun playExplosion() {
        if (!enabled) return
        playBuffer(explosionSound)
    }

    fun playLoot() {
        if (!enabled) return
        playBuffer(lootSound)
    }

    fun playUiClick() {
        if (!enabled) return
        playBuffer(uiClickSound)
    }

    fun playVictory() {
        if (!enabled) return
        playBuffer(victorySound)
    }

    private fun playBuffer(samples: ShortArray) {
        executor.execute {
            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(samples, 0, samples.size)
                track.play()
                Thread.sleep((samples.size * 1000L / sampleRate) + 40L)
                track.stop()
                track.release()
            }
        }
    }

    private fun synthGunshot(
        durationSec: Float,
        baseFreq: Float,
        decay: Float,
        punch: Float
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        val rng = Random(baseFreq.toInt())
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-decay * t)
            val thump = sin(2.0 * PI * (baseFreq * (1.0 - t * 0.5)) * t).toFloat()
            val crack = (rng.nextFloat() * 2f - 1f)
            val mixed = (thump * 0.42f + crack * 0.58f) * env * punch
            out[i] = (mixed.coerceIn(-1f, 1f) * Short.MAX_VALUE * 0.72f).toInt().toShort()
        }
        return out
    }

    private fun synthTone(
        durationSec: Float,
        freqStart: Float,
        freqEnd: Float,
        noiseMix: Float,
        gain: Float
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        val rng = Random(freqStart.toInt())
        for (i in 0 until count) {
            val progress = i.toFloat() / count
            val t = i.toFloat() / sampleRate
            val freq = freqStart + (freqEnd - freqStart) * progress
            val env = (1f - progress) * exp(-4f * progress)
            val wave = sin(2.0 * PI * freq * t).toFloat()
            val noise = (rng.nextFloat() * 2f - 1f)
            val mixed = (wave * (1f - noiseMix) + noise * noiseMix) * env * gain
            out[i] = (mixed.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthVictoryChord(): ShortArray {
        val count = (sampleRate * 0.65f).toInt()
        val out = ShortArray(count)
        val freqs = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f)
        for (i in 0 until count) {
            val progress = i.toFloat() / count
            val t = i.toFloat() / sampleRate
            val env = (1f - progress)
            var sum = 0f
            for ((idx, f) in freqs.withIndex()) {
                val onset = idx * 0.08f
                if (t >= onset) {
                    sum += sin(2.0 * PI * f * (t - onset)).toFloat() * 0.25f
                }
            }
            out[i] = (sum * env * 0.7f * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthAmbientWindSurf(): ShortArray {
        val count = (sampleRate * 3.0f).toInt()
        val out = ShortArray(count)
        val rng = Random(9182)
        var lp1 = 0f
        var lp2 = 0f
        for (i in 0 until count) {
            val p = i.toFloat() / count
            // Gentle ocean wave swell + rustling island wind (periodic at 1x & 2x loop for zero click)
            val swell = 0.55f + 0.45f * sin(2.0 * PI * p).toFloat()
            val breeze = 0.75f + 0.25f * sin(4.0 * PI * p + 0.8).toFloat()
            val raw = rng.nextFloat() * 2f - 1f
            lp1 = lp1 * 0.94f + raw * 0.06f
            lp2 = lp2 * 0.86f + lp1 * 0.14f
            val mixed = lp2 * swell * breeze * 0.42f
            out[i] = (mixed.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun release() {
        stopAmbientLoop()
        executor.shutdownNow()
    }
}
