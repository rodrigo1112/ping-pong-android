package com.arcade.pingpong.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.arcade.pingpong.engine.SfxEvent
import com.arcade.pingpong.model.GameCatalog
import com.arcade.pingpong.model.GameConstants
import com.arcade.pingpong.model.MusicTrackDef
import com.arcade.pingpong.model.WaveType
import kotlinx.coroutines.*
import kotlin.math.*

/**
 * Motor de audio 100% nativo en Kotlin sobre android.media.AudioTrack (PCM 16-bit mono 22050 Hz).
 * - Cero archivos MP3/OGG externos, cero fugas de memoria y cero GC en el bucle de mezcla.
 * - Mezclador en tiempo real con 16 voces de SFX + secuenciador de 2 voces (melodía + bajo con filtro pasa-bajos)
 *   para las 17 pistas procedurales (16 arenas + Núcleo Máquina exclusivo de Supervivencia).
 */
class ProceduralAudioEngine {

    private class SynthVoice {
        var active = false
        var delaySamples = 0
        var elapsedSamples = 0
        var totalSamples = 0
        var startFreq = 440.0
        var endFreq = 440.0
        var phase = 0.0
        var wave = WaveType.SINE
        var volume = 0.2f
    }

    private class MusicVoice {
        var active = false
        var elapsedSamples = 0
        var totalSamples = 0
        var freq = 220.0
        var phase = 0.0
        var wave = WaveType.SAWTOOTH
        var volume = 0.1f
        var lpState = 0.0
        var lpAlpha = 0.35
    }

    private val lock = Any()
    private val sfxVoices = Array(MAX_SFX_VOICES) { SynthVoice() }
    private var nextVoiceCursor = 0

    private val leadVoice = MusicVoice()
    private val bassVoice = MusicVoice()

    @Volatile var sfxMuted: Boolean = false
    @Volatile var musicMuted: Boolean = false
    @Volatile private var musicPlaying: Boolean = false
    @Volatile private var activeTrack: MusicTrackDef = GameCatalog.MUSIC_TRACKS.getValue("neon")
    @Volatile private var paused: Boolean = false

    private var seqStep = 0
    private var samplesUntilNextStep = 0
    private var smoothMusicGain = 0f

    private val pcmBuffer = ShortArray(CHUNK_SAMPLES)
    private var audioTrack: AudioTrack? = null
    private var scope: CoroutineScope? = null
    private var audioJob: Job? = null

    fun start() {
        paused = false
        if (audioJob?.isActive == true) return
        val newScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        scope = newScope
        audioJob = newScope.launch {
            runAudioLoop()
        }
    }

    fun onPause() {
        paused = true
        stopJobAndTrack()
    }

    fun onResume() {
        paused = false
        start()
    }

    fun release() {
        paused = true
        stopJobAndTrack()
    }

    private fun stopJobAndTrack() {
        audioJob?.cancel()
        audioJob = null
        scope?.cancel()
        scope = null
        val track = audioTrack
        audioTrack = null
        if (track != null) {
            try {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                    track.flush()
                    track.stop()
                }
            } catch (_: IllegalStateException) {
            } finally {
                try {
                    track.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun syncMusic(shouldPlay: Boolean, trackId: String) {
        synchronized(lock) {
            val next = GameCatalog.MUSIC_TRACKS[trackId] ?: GameCatalog.MUSIC_TRACKS.getValue("neon")
            if (activeTrack.id != next.id) {
                activeTrack = next
                seqStep = 0
                samplesUntilNextStep = 0
                updateFilterCoefficients(next)
            }
            if (shouldPlay && !musicPlaying) {
                samplesUntilNextStep = 0
            }
            musicPlaying = shouldPlay
        }
    }

    fun playSfx(event: SfxEvent, param: Float = 0f) {
        if (sfxMuted || paused) return
        synchronized(lock) {
            when (event) {
                SfxEvent.PADDLE -> {
                    val f = 360.0 + param * 320.0
                    enqueueTone(f, f * 1.6, 0.09f, WaveType.SQUARE, 0.18f, 0f)
                    enqueueTone(f / 2.0, null, 0.06f, WaveType.SINE, 0.25f, 0f)
                }
                SfxEvent.SMASH -> {
                    enqueueTone(880.0, 1580.0, 0.13f, WaveType.SQUARE, 0.18f, 0f)
                    enqueueTone(520.0, 1080.0, 0.11f, WaveType.SAWTOOTH, 0.14f, 0f)
                    enqueueTone(240.0, 110.0, 0.09f, WaveType.TRIANGLE, 0.28f, 0f)
                }
                SfxEvent.POWER_READY -> {
                    enqueueTone(784.0, null, 0.09f, WaveType.TRIANGLE, 0.22f, 0f)
                    enqueueTone(1175.0, null, 0.16f, WaveType.SINE, 0.22f, 0.07f)
                }
                SfxEvent.SUPER_SHOT -> {
                    enqueueTone(145.0, 44.0, 0.24f, WaveType.TRIANGLE, 0.48f, 0f)
                    enqueueTone(620.0, 1760.0, 0.22f, WaveType.SAWTOOTH, 0.20f, 0f)
                    enqueueTone(1320.0, 880.0, 0.18f, WaveType.SQUARE, 0.14f, 0.04f)
                }
                SfxEvent.ORB_PICKUP -> {
                    enqueueTone(587.0, 1175.0, 0.12f, WaveType.SINE, 0.25f, 0f)
                    enqueueTone(880.0, 1397.0, 0.13f, WaveType.TRIANGLE, 0.18f, 0.06f)
                }
                SfxEvent.SHIELD_BREAK -> {
                    enqueueTone(920.0, 220.0, 0.22f, WaveType.SAWTOOTH, 0.24f, 0f)
                    enqueueTone(1480.0, 680.0, 0.16f, WaveType.TRIANGLE, 0.22f, 0.03f)
                }
                SfxEvent.BUY -> {
                    val notes = doubleArrayOf(659.0, 880.0, 1319.0)
                    for (i in notes.indices) enqueueTone(notes[i], null, 0.14f, WaveType.TRIANGLE, 0.24f, i * 0.065f)
                }
                SfxEvent.LEVEL_UP -> {
                    val notes = doubleArrayOf(587.0, 740.0, 988.0)
                    for (i in notes.indices) enqueueTone(notes[i], null, 0.13f, WaveType.TRIANGLE, 0.24f, i * 0.07f)
                }
                SfxEvent.UNLOCK -> {
                    val notes = doubleArrayOf(523.0, 659.0, 784.0, 1047.0, 1319.0)
                    for (i in notes.indices) enqueueTone(notes[i], null, 0.18f, WaveType.TRIANGLE, 0.22f, i * 0.08f)
                }
                SfxEvent.MATCH_UNLOCK -> {
                    val notes = doubleArrayOf(523.0, 659.0, 784.0, 1047.0, 1319.0)
                    for (i in notes.indices) enqueueTone(notes[i], null, 0.18f, WaveType.TRIANGLE, 0.22f, 0.28f + i * 0.08f)
                }
                SfxEvent.WALL -> enqueueTone(260.0, 170.0, 0.07f, WaveType.TRIANGLE, 0.32f, 0f)
                SfxEvent.SCORE_PLAYER -> {
                    val notes = doubleArrayOf(523.0, 659.0, 784.0)
                    for (i in notes.indices) enqueueTone(notes[i], null, 0.16f, WaveType.SAWTOOTH, 0.12f, i * 0.10f)
                }
                SfxEvent.SCORE_AI -> {
                    val notes = doubleArrayOf(392.0, 311.0, 233.0)
                    for (i in notes.indices) enqueueTone(notes[i], null, 0.16f, WaveType.SAWTOOTH, 0.12f, i * 0.10f)
                }
                SfxEvent.COUNTDOWN_TICK -> enqueueTone(440.0, null, 0.12f, WaveType.SINE, 0.28f, 0f)
                SfxEvent.COUNTDOWN_GO -> enqueueTone(880.0, null, 0.28f, WaveType.SINE, 0.28f, 0f)
                SfxEvent.WIN -> {
                    val notes = doubleArrayOf(523.0, 659.0, 784.0, 1047.0)
                    for (i in notes.indices) enqueueTone(notes[i], null, 0.22f, WaveType.SQUARE, 0.12f, 0.28f + i * 0.12f)
                }
                SfxEvent.LOSE -> {
                    val notes = doubleArrayOf(392.0, 349.0, 311.0, 262.0)
                    for (i in notes.indices) enqueueTone(notes[i], notes[i] * 0.97, 0.28f, WaveType.TRIANGLE, 0.22f, 0.28f + i * 0.16f)
                }
                SfxEvent.CLICK -> enqueueTone(660.0, null, 0.05f, WaveType.SINE, 0.15f, 0f)
            }
        }
    }

    private fun enqueueTone(
        freq: Double,
        toFreq: Double?,
        durSec: Float,
        wave: WaveType,
        vol: Float,
        delaySec: Float
    ) {
        var slot: SynthVoice? = null
        for (v in sfxVoices) {
            if (!v.active) { slot = v; break }
        }
        if (slot == null) {
            slot = sfxVoices[nextVoiceCursor]
            nextVoiceCursor = (nextVoiceCursor + 1) % MAX_SFX_VOICES
        }
        slot.active = true
        slot.delaySamples = (delaySec * SAMPLE_RATE).toInt().coerceAtLeast(0)
        slot.elapsedSamples = 0
        slot.totalSamples = (durSec * SAMPLE_RATE).toInt().coerceAtLeast(64)
        slot.startFreq = freq
        slot.endFreq = toFreq ?: freq
        slot.phase = 0.0
        slot.wave = wave
        slot.volume = vol
    }

    private fun updateFilterCoefficients(track: MusicTrackDef) {
        leadVoice.lpAlpha = lowPassAlpha(track.leadFilterHz.toDouble())
        bassVoice.lpAlpha = lowPassAlpha(track.bassFilterHz.toDouble())
    }

    private fun lowPassAlpha(cutoffHz: Double): Double {
        val dt = 1.0 / SAMPLE_RATE
        val rc = 1.0 / (2.0 * PI * cutoffHz.coerceIn(100.0, SAMPLE_RATE * 0.45))
        return (dt / (rc + dt)).coerceIn(0.02, 0.98)
    }

    private suspend fun runAudioLoop() {
        val minBufBytes = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(CHUNK_SAMPLES * 4)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBufBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Exception) {
            return
        }

        audioTrack = track
        synchronized(lock) { updateFilterCoefficients(activeTrack) }

        try {
            track.play()
            var tailChunksRemaining = 0
            while (currentCoroutineContext().isActive && !paused) {
                val hasSignal = renderChunk(pcmBuffer)
                if (hasSignal) {
                    tailChunksRemaining = TAIL_SILENCE_CHUNKS
                    val written = track.write(pcmBuffer, 0, CHUNK_SAMPLES, AudioTrack.WRITE_BLOCKING)
                    if (written < 0) break
                } else if (tailChunksRemaining > 0) {
                    // Vacía el búfer hardware para que clics breves y finales de notas nunca se corten
                    pcmBuffer.fill(0)
                    tailChunksRemaining--
                    val written = track.write(pcmBuffer, 0, CHUNK_SAMPLES, AudioTrack.WRITE_BLOCKING)
                    if (written < 0) break
                } else {
                    // En silencio completo (menús/pausa sin SFX activos) evitamos gasto de CPU
                    delay(18L)
                }
            }
        } catch (_: CancellationException) {
        } catch (_: Exception) {
        }
    }

    /**
     * Genera CHUNK_SAMPLES muestras PCM 16-bit en pcmBuffer sin ninguna asignación de memoria.
     * Devuelve true si hubo audio activo o fade-out, false si está totalmente en silencio.
     */
    internal fun renderChunk(out: ShortArray): Boolean {
        synchronized(lock) {
            val targetMusicGain = if (musicPlaying && !musicMuted) MUSIC_MASTER_GAIN else 0f
            var anySfx = false
            for (v in sfxVoices) {
                if (v.active) { anySfx = true; break }
            }
            if (!anySfx && targetMusicGain == 0f && smoothMusicGain < 0.0005f) {
                leadVoice.active = false
                bassVoice.active = false
                return false
            }

            val tr = activeTrack
            val stepSamples = ((60.0 / tr.bpm / 4.0) * SAMPLE_RATE).toInt().coerceAtLeast(256)

            for (i in 0 until out.size) {
                // Smooth music gain ramp (anti-click)
                smoothMusicGain += (targetMusicGain - smoothMusicGain) * 0.008f

                // Advance music sequencer
                if (musicPlaying && !musicMuted) {
                    if (samplesUntilNextStep <= 0) {
                        val idx = seqStep % tr.lead.size
                        val leadMidi = tr.lead[idx]
                        if (leadMidi > 0) {
                            leadVoice.active = true
                            leadVoice.elapsedSamples = 0
                            leadVoice.totalSamples = (stepSamples * tr.leadGate).toInt().coerceAtLeast(128)
                            leadVoice.freq = GameConstants.midiToFreq(leadMidi)
                            leadVoice.wave = tr.leadType
                            leadVoice.volume = tr.leadVol
                        }
                        val bassMidi = tr.bass[idx]
                        if (bassMidi > 0) {
                            bassVoice.active = true
                            bassVoice.elapsedSamples = 0
                            bassVoice.totalSamples = (stepSamples * tr.bassGate).toInt().coerceAtLeast(128)
                            bassVoice.freq = GameConstants.midiToFreq(bassMidi)
                            bassVoice.wave = tr.bassType
                            bassVoice.volume = tr.bassVol
                        }
                        seqStep = (seqStep + 1) % tr.lead.size
                        samplesUntilNextStep = stepSamples
                    }
                    samplesUntilNextStep--
                }

                var sample = 0.0

                // Mix Music (lead + bass con filtro pasa-bajos IIR 1-polo)
                if (smoothMusicGain > 0.0005f) {
                    var musicMix = 0.0
                    if (leadVoice.active) {
                        musicMix += stepMusicVoice(leadVoice)
                    }
                    if (bassVoice.active) {
                        musicMix += stepMusicVoice(bassVoice)
                    }
                    sample += musicMix * smoothMusicGain
                }

                // Mix SFX voices
                if (!sfxMuted) {
                    var sfxMix = 0.0
                    for (v in sfxVoices) {
                        if (!v.active) continue
                        if (v.delaySamples > 0) {
                            v.delaySamples--
                            continue
                        }
                        val progress = v.elapsedSamples.toDouble() / v.totalSamples.toDouble()
                        val freq = if (v.startFreq == v.endFreq) {
                            v.startFreq
                        } else {
                            v.startFreq * (v.endFreq / v.startFreq).pow(progress)
                        }
                        val env = envelope(v.elapsedSamples, v.totalSamples, ATTACK_SFX_SAMPLES)
                        val raw = sampleWave(v.wave, v.phase)
                        sfxMix += raw * env * v.volume

                        v.phase += freq / SAMPLE_RATE
                        if (v.phase >= 1.0) v.phase -= floor(v.phase)
                        v.elapsedSamples++
                        if (v.elapsedSamples >= v.totalSamples) {
                            v.active = false
                        }
                    }
                    sample += sfxMix * SFX_MASTER_GAIN
                } else {
                    for (v in sfxVoices) v.active = false
                }

                // Soft-clipping suave para evitar distorsión digital
                val clipped = tanh(sample * 1.15)
                out[i] = (clipped * 32767.0).toInt().coerceIn(-32768, 32767).toShort()
            }
            return true
        }
    }

    private fun stepMusicVoice(v: MusicVoice): Double {
        val env = envelope(v.elapsedSamples, v.totalSamples, ATTACK_MUSIC_SAMPLES)
        val raw = sampleWave(v.wave, v.phase)
        v.lpState += v.lpAlpha * (raw - v.lpState)
        val out = v.lpState * env * v.volume

        v.phase += v.freq / SAMPLE_RATE
        if (v.phase >= 1.0) v.phase -= floor(v.phase)
        v.elapsedSamples++
        if (v.elapsedSamples >= v.totalSamples) {
            v.active = false
        }
        return out
    }

    private fun envelope(elapsed: Int, total: Int, attackSamples: Int): Double {
        if (elapsed < attackSamples) {
            return elapsed.toDouble() / attackSamples.toDouble()
        }
        val decayRatio = (elapsed - attackSamples).toDouble() / max(1, total - attackSamples).toDouble()
        // Curva exponencial musical limpia hasta 0
        return (1.0 - decayRatio).coerceIn(0.0, 1.0).pow(1.65)
    }

    private fun sampleWave(wave: WaveType, phase: Double): Double = when (wave) {
        WaveType.SINE -> sin(phase * TWO_PI)
        WaveType.SQUARE -> if (phase < 0.5) 0.78 else -0.78
        WaveType.TRIANGLE -> 1.0 - 4.0 * abs(phase - 0.5)
        WaveType.SAWTOOTH -> 2.0 * phase - 1.0
    }

    companion object {
        const val SAMPLE_RATE = 22050
        const val CHUNK_SAMPLES = 512
        private const val TAIL_SILENCE_CHUNKS = 8
        private const val MAX_SFX_VOICES = 16
        private const val ATTACK_SFX_SAMPLES = 132   // ~6 ms
        private const val ATTACK_MUSIC_SAMPLES = 176 // ~8 ms
        private const val SFX_MASTER_GAIN = 0.62
        private const val MUSIC_MASTER_GAIN = 0.48f
        private const val TWO_PI = 2.0 * PI
    }
}
