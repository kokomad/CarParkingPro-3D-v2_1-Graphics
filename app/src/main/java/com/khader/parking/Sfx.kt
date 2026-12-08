package com.khader.parking

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.*
import kotlin.random.Random

class Sfx {
    private val sr = 22050
    var enabled = true
    private var engine: AudioTrack? = null
    private var crash: AudioTrack? = null
    private var winT: AudioTrack? = null
    private var screech: AudioTrack? = null
    private var engOn = false
    private var skidOn = false

    init {
        try {
            engine = mk(pcm(11025) { i ->
                val p = 2.0 * PI * 100.0 * i / sr
                ((sin(p) + 0.5 * sin(2 * p) + 0.3 * sin(3 * p) + 0.15 * sin(5 * p)) * 0.18).toFloat()
            }, true)
            crash = mk(pcm((sr * 0.38).toInt()) { i ->
                val t = i.toFloat() / sr
                val env = exp(-t * 14f)
                ((Random.nextFloat() * 2f - 1f) * 0.8f + sin(2f * PI.toFloat() * 85f * t) * 0.6f) * env
            }, false)
            var prev = 0f
            screech = mk(pcm(sr / 2) { i ->
                val t = i.toFloat() / sr
                val n = Random.nextFloat() * 2f - 1f
                val hp = n - prev * 0.85f; prev = n
                (hp * 0.35f + sin(2f * PI.toFloat() * 1650f * t) * 0.12f) * (0.85f + 0.15f * sin(2f * PI.toFloat() * 11f * t))
            }, true)
            val notes = floatArrayOf(523f, 659f, 784f, 1046f)
            val seg = (sr * 0.15).toInt()
            winT = mk(pcm(seg * notes.size) { i ->
                val k = i / seg; val t = (i % seg).toFloat() / sr
                sin(2f * PI.toFloat() * notes[k] * t) * 0.35f * (1f - (i % seg).toFloat() / seg)
            }, false)
        } catch (e: Throwable) { }
    }

    private fun pcm(n: Int, f: (Int) -> Float): ShortArray {
        val s = ShortArray(n)
        for (i in 0 until n) s[i] = (f(i).coerceIn(-1f, 1f) * 30000f).toInt().toShort()
        return s
    }

    private fun mk(d: ShortArray, loop: Boolean): AudioTrack? = try {
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sr).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(d.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC).build()
        t.write(d, 0, d.size)
        if (loop) t.setLoopPoints(0, d.size, -1)
        t
    } catch (e: Throwable) { null }

    private fun shot(t: AudioTrack?) {
        if (!enabled || t == null) return
        try { t.stop(); t.setPlaybackHeadPosition(0); t.play() } catch (e: Throwable) { }
    }

    fun crash() = shot(crash)
    fun win() = shot(winT)

    fun startEngine() {
        if (!enabled) return
        try { engine?.play(); engOn = true } catch (e: Throwable) { }
    }

    /** tyre screech: v = 0 stops it, otherwise volume 0..1 */
    fun skid(v: Float) {
        if (!enabled || v <= 0.05f) {
            if (skidOn) { try { screech?.pause() } catch (e: Throwable) { }; skidOn = false }
            return
        }
        try {
            if (!skidOn) { screech?.play(); skidOn = true }
            screech?.setVolume(min(0.6f, v))
        } catch (e: Throwable) { }
    }

    fun stopEngine() {
        try { engine?.pause() } catch (e: Throwable) { }
        engOn = false
    }

    fun engine(frac: Float) {
        if (!enabled) { if (engOn) stopEngine(); return }
        if (!engOn) startEngine()
        try {
            engine?.playbackRate = (sr * (0.75f + frac * 1.5f)).toInt()
            engine?.setVolume(0.12f + 0.3f * frac)
        } catch (e: Throwable) { }
    }

    fun release() {
        try { engine?.release(); crash?.release(); winT?.release(); screech?.release() } catch (e: Throwable) { }
    }
}
