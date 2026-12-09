package app.blush.tv.playback

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import java.nio.ByteBuffer
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.ForwardingAudioSink

/**
 * Normally surround formats (Dolby Digital and so on) are passed straight to the TV or soundbar. With
 * [decodeHere] on, the sound output says it only takes plain decoded sound, so the player decodes it itself.
 * Passed-through sound can't be sped up, so this is switched on while the speed isn't normal.
 */
class AudioMode {
    @Volatile
    var decodeHere = false

    /**
     * The volume, applied to the sound itself (see [GainProcessor]) rather than asked of the device's audio output. Some
     * outputs ignore the usual volume setting for certain sound (5.1 sent straight to the TV, for one), and this cannot be ignored.
     */
    @Volatile
    var gain = 1f

    /**
     * Night mode: loud moments pressed down towards the level of speech and the whole brought back up, so a film can be followed at
     * a low volume; with 5.1 or 7.1 sound the centre channel, which carries the dialogue, is lifted too (see [GainProcessor]).
     */
    @Volatile
    var night = false

    /** True while the sound being played is in a form [gain] can be applied to (then the output's own volume is left alone). */
    var gainActive by androidx.compose.runtime.mutableStateOf(false)
}

/** Scales the decoded sound by [AudioMode.gain] (16-bit or float; anything else is left alone and [AudioMode.gainActive] is false). */
@UnstableApi
private class GainProcessor(private val mode: AudioMode) : BaseAudioProcessor() {
    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val ok = inputAudioFormat.encoding == C.ENCODING_PCM_16BIT || inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        mode.gainActive = ok
        attack = 0f
        return if (ok) inputAudioFormat else AudioProcessor.AudioFormat.NOT_SET
    }

    /** Leaves quiet sound alone and eases peaks above 0.7 towards 1.0, so boosting past 100% does not clip harshly. */
    private fun limit(x: Float): Float {
        val a = kotlin.math.abs(x)
        if (a <= 0.7f) return x
        val u = (a - 0.7f) / 0.3f
        val y = 0.7f + 0.3f * (u / (1f + u))
        return if (x < 0f) -y else y
    }

    // Night mode's compressor: how loud the sound has been lately (0–1), and how fast that follows it up and lets go.
    private var level = 0f
    private var attack = 0f
    private var release = 0f
    private var frame = FloatArray(2)

    override fun onFlush() { level = 0f }
    override fun onReset() { level = 0f }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val size = inputBuffer.remaining()
        if (size == 0) return
        val out = replaceOutputBuffer(size)
        val g = mode.gain
        val night = mode.night
        if (g == 1f && !night) {
            out.put(inputBuffer)
            out.flip()
            return
        }
        val pcm16 = inputAudioFormat.encoding == C.ENCODING_PCM_16BIT
        val bytes = if (pcm16) 2 else 4
        val ch = inputAudioFormat.channelCount.coerceAtLeast(1)
        if (frame.size != ch) frame = FloatArray(ch)
        if (night && attack == 0f) {
            val rate = inputAudioFormat.sampleRate.coerceAtLeast(8000).toDouble()
            attack = (1.0 - kotlin.math.exp(-1.0 / (0.010 * rate))).toFloat()
            release = (1.0 - kotlin.math.exp(-1.0 / (0.350 * rate))).toFloat()
        }
        // The centre channel (third in Android's order) carries the dialogue; the deep bass channel (fourth) is turned down.
        val surround = night && ch >= 6
        while (inputBuffer.remaining() >= bytes * ch) {
            var peak = 0f
            for (c in 0 until ch) {
                val x = if (pcm16) inputBuffer.short / 32768f else inputBuffer.float
                frame[c] = x
                val a = kotlin.math.abs(x)
                if (a > peak) peak = a
            }
            var k = g
            if (night) {
                level += (peak - level) * (if (peak > level) attack else release)
                // Above about -24 dB, every 3 dB louder comes out only 1 dB louder; then the whole is lifted 5 dB.
                if (level > NightThreshold) k *= Math.pow((level / NightThreshold).toDouble(), 1.0 / 3.0 - 1.0).toFloat()
                k *= NightLift
            }
            val ease = night || k > 1f
            for (c in 0 until ch) {
                var x = frame[c] * k
                if (surround) { if (c == 2) x *= 1.5f else if (c == 3) x *= 0.6f }
                if (ease) x = limit(x)
                if (pcm16) out.putShort((x * 32767f).toInt().toShort()) else out.putFloat(x)
            }
        }
        out.put(inputBuffer)
        out.flip()
    }
}

private const val NightThreshold = 0.063f
private const val NightLift = 1.78f

@UnstableApi
private class SwitchableAudioSink(sink: AudioSink, private val mode: AudioMode) : ForwardingAudioSink(sink) {
    private fun refused(format: Format) = mode.decodeHere && format.sampleMimeType != MimeTypes.AUDIO_RAW

    override fun supportsFormat(format: Format): Boolean = if (refused(format)) false else super.supportsFormat(format)

    override fun getFormatSupport(format: Format): Int =
        if (refused(format)) AudioSink.SINK_FORMAT_UNSUPPORTED else super.getFormatSupport(format)
}

/** The usual renderers, with the sound output following [mode]. */
@UnstableApi
class SpeedFriendlyRenderersFactory(context: Context, private val mode: AudioMode, private val softwareGain: Boolean = false) : DefaultRenderersFactory(context) {
    override fun buildAudioSink(context: Context, enableFloatOutput: Boolean, enableAudioTrackPlaybackParams: Boolean): AudioSink =
        SwitchableAudioSink(
            DefaultAudioSink.Builder(context)
                .apply { if (softwareGain) setAudioProcessors(arrayOf<AudioProcessor>(GainProcessor(mode))) }
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .build(),
            mode,
        )
}
