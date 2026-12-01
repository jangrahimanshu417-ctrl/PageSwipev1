package com.pageswipe.app

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class NativeLofiEngine(context: Context, private val onError: (String, Throwable?) -> Unit) {
    private val manager = context.getSystemService(AudioManager::class.java)
    private val running = AtomicBoolean(false)
    private val _playing = MutableStateFlow(false)
    val playing = _playing.asStateFlow()
    @Volatile var warmHighCut = true
    @Volatile var chordGain = 0.65f
    @Volatile var rainGain = 0.25f
    @Volatile var bassGain = 0.3f
    private var worker: Thread? = null
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attributes).setOnAudioFocusChangeListener { change ->
            if (change != AudioManager.AUDIOFOCUS_GAIN) stop()
        }.build()

    @Synchronized
    fun start() {
        if (worker?.isAlive == true) {
            if (!running.get()) onError("The mixer is finishing its previous session. Tap play again in a moment.", null)
            return
        }
        if (manager.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            onError("Another app currently owns audio focus.", null)
            return
        }
        running.set(true)
        worker = Thread({ synthesize() }, "PageSwipe-Lofi").also { it.start() }
    }

    @Synchronized
    fun stop() {
        running.set(false)
        _playing.value = false
        manager.abandonAudioFocusRequest(focus)
    }

    private fun synthesize() {
        var track: AudioTrack? = null
        try {
            val sampleRate = 22050
            val format = AudioFormat.Builder().setSampleRate(sampleRate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()
            val minimum = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            require(minimum > 0) { "PCM playback is unavailable on this device." }
            val output = AudioTrack.Builder().setAudioAttributes(attributes).setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STREAM).setBufferSizeInBytes(maxOf(minimum, 4096)).build()
            track = output
            require(output.state == AudioTrack.STATE_INITIALIZED) { "The audio output could not initialise." }
            output.play()
            _playing.value = true
            val buffer = ShortArray(512)
            val chords = arrayOf(
                doubleArrayOf(130.81, 164.81, 196.0, 246.94),
                doubleArrayOf(110.0, 130.81, 164.81, 196.0),
                doubleArrayOf(87.31, 110.0, 130.81, 164.81),
                doubleArrayOf(98.0, 123.47, 146.83, 174.61)
            )
            var frame = 0L
            var pink = 0.0
            var filtered = 0.0
            val random = Random.Default
            while (running.get()) {
                for (index in buffer.indices) {
                    val time = frame.toDouble() / sampleRate
                    val chord = chords[((time / 4).toInt() % 4)]
                    val envelope = 0.4 + 0.6 * sin(PI * (time % 4) / 4)
                    val rhodes = chord.sumOf { frequency ->
                        sin(2 * PI * frequency * time) + 0.14 * sin(4 * PI * frequency * time)
                    } / 4 * 0.2 * envelope * chordGain
                    pink = 0.985 * pink + 0.015 * (random.nextDouble() * 2 - 1)
                    val bass = sin(2 * PI * chord[0] / 2 * time) * 0.08 * bassGain * (0.5 + 0.5 * sin(PI * time))
                    val raw = rhodes + bass + pink * rainGain * 0.45
                    filtered += (if (warmHighCut) 0.16 else 0.35) * (raw - filtered)
                    buffer[index] = (filtered.coerceIn(-0.85, 0.85) * Short.MAX_VALUE).toInt().toShort()
                    frame++
                }
                var offset = 0
                while (offset < buffer.size && running.get()) {
                    val written = output.write(buffer, offset, buffer.size - offset, AudioTrack.WRITE_BLOCKING)
                    check(written > 0) { "PCM output failed ($written)." }
                    offset += written
                }
            }
        } catch (error: IllegalArgumentException) { onError("Lofi mixer unavailable: ${error.message}", error) }
        catch (error: IllegalStateException) { onError("Lofi playback stopped: ${error.message}", error) }
        catch (error: UnsupportedOperationException) { onError("PCM audio is unsupported: ${error.message}", error) }
        finally {
            running.set(false)
            _playing.value = false
            track?.release()
            manager.abandonAudioFocusRequest(focus)
        }
    }
}
