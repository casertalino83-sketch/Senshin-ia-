package fr.senshin.ia

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

/**
 * Offline French transcription for Senshinia recordings.
 * The existing Vosk French model is reused; audio never leaves the device.
 */
internal fun transcribeSenshinAudio(
    context: Context,
    uri: Uri,
    legacyFile: File? = null
): String {
    check(WakeWordModel.isReady(context)) {
        "Le modèle vocal français n'est pas installé. Télécharge-le dans les paramètres."
    }

    val extractor = MediaExtractor()
    var decoder: MediaCodec? = null
    var decoderStarted = false
    var recognizer: Recognizer? = null
    var model: Model? = null

    try {
        if (legacyFile != null) {
            extractor.setDataSource(legacyFile.absolutePath)
        } else {
            extractor.setDataSource(context, uri, null)
        }

        var audioTrack = -1
        var trackFormat: MediaFormat? = null
        for (index in 0 until extractor.trackCount) {
            val candidate = extractor.getTrackFormat(index)
            val mime = candidate.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/")) {
                audioTrack = index
                trackFormat = candidate
                break
            }
        }
        check(audioTrack >= 0 && trackFormat != null) {
            "Aucune piste audio lisible dans cet enregistrement."
        }

        val mime = trackFormat!!.getString(MediaFormat.KEY_MIME)
            ?: error("Format audio inconnu.")
        val inputRate = trackFormat!!.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        val inputChannels = trackFormat!!.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        check(inputRate > 0 && inputChannels > 0) { "Format audio invalide." }

        extractor.selectTrack(audioTrack)
        decoder = MediaCodec.createDecoderByType(mime)
        decoder!!.configure(trackFormat, null, null, 0)
        decoder!!.start()
        decoderStarted = true

        model = Model(WakeWordModel.directory(context).absolutePath)
        recognizer = Recognizer(model, 16_000.0f)

        val info = MediaCodec.BufferInfo()
        val completedSegments = mutableListOf<String>()
        var inputEnded = false
        var outputEnded = false
        var resampler: MonoPcmResampler? = null
        var lastRate = -1
        var lastChannels = -1

        while (!outputEnded) {
            if (!inputEnded) {
                val inputIndex = decoder!!.dequeueInputBuffer(10_000L)
                if (inputIndex >= 0) {
                    val inputBuffer = decoder!!.getInputBuffer(inputIndex)
                        ?: error("Tampon audio du décodeur indisponible.")
                    inputBuffer.clear()
                    val sampleSize = extractor.readSampleData(inputBuffer, 0)
                    if (sampleSize < 0) {
                        decoder!!.queueInputBuffer(
                            inputIndex,
                            0,
                            0,
                            0L,
                            MediaCodec.BUFFER_FLAG_END_OF_STREAM
                        )
                        inputEnded = true
                    } else {
                        val presentationTime = extractor.sampleTime.coerceAtLeast(0L)
                        decoder!!.queueInputBuffer(
                            inputIndex,
                            0,
                            sampleSize,
                            presentationTime,
                            0
                        )
                        extractor.advance()
                    }
                }
            }

            val outputIndex = decoder!!.dequeueOutputBuffer(info, 10_000L)
            when {
                outputIndex >= 0 -> {
                    if (info.size > 0) {
                        val outputFormat = decoder!!.outputFormat
                        val sampleRate = outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        val channels = outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        val encoding = if (outputFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                            outputFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        } else {
                            AudioFormat.ENCODING_PCM_16BIT
                        }

                        if (resampler == null || sampleRate != lastRate || channels != lastChannels) {
                            resampler = MonoPcmResampler(sampleRate, 16_000)
                            lastRate = sampleRate
                            lastChannels = channels
                        }

                        val outputBuffer = decoder!!.getOutputBuffer(outputIndex)
                            ?: error("Le décodeur n'a pas fourni le son décodé.")
                        val monoSamples = decodeToMonoPcm16(
                            outputBuffer,
                            info.offset,
                            info.size,
                            channels,
                            encoding
                        )
                        val pcm16 = resampler!!.process(monoSamples)
                        if (pcm16.isNotEmpty() &&
                            recognizer!!.acceptWaveForm(pcm16, pcm16.size)
                        ) {
                            val segment = extractRecognizedText(recognizer!!.result)
                            if (segment.isNotBlank()) completedSegments += segment
                        }
                    }

                    outputEnded = (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                    decoder!!.releaseOutputBuffer(outputIndex, false)
                }

                outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    val outputFormat = decoder!!.outputFormat
                    val sampleRate = outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    val channels = outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    if (resampler == null || sampleRate != lastRate || channels != lastChannels) {
                        resampler = MonoPcmResampler(sampleRate, 16_000)
                        lastRate = sampleRate
                        lastChannels = channels
                    }
                }

                outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    // The decoder needs another input buffer; the loop will feed it above.
                }
            }
        }

        val finalText = extractRecognizedText(recognizer!!.finalResult)
        if (finalText.isNotBlank()) completedSegments += finalText

        val transcript = completedSegments.joinToString(" ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return transcript.ifBlank { "Aucune parole n'a été reconnue dans cet enregistrement." }
    } finally {
        try { recognizer?.close() } catch (_: Exception) {}
        try {
            if (decoderStarted) decoder?.stop()
        } catch (_: Exception) {}
        try { decoder?.release() } catch (_: Exception) {}
        try { extractor.release() } catch (_: Exception) {}
        try { model?.close() } catch (_: Exception) {}
    }
}

private fun extractRecognizedText(json: String): String {
    return try {
        JSONObject(json).optString("text").trim()
    } catch (_: Exception) {
        ""
    }
}

private fun decodeToMonoPcm16(
    source: ByteBuffer,
    offset: Int,
    size: Int,
    channels: Int,
    encoding: Int
): ShortArray {
    require(channels > 0) { "Nombre de canaux audio invalide." }

    val bytesPerSample = when (encoding) {
        AudioFormat.ENCODING_PCM_8BIT -> 1
        AudioFormat.ENCODING_PCM_16BIT -> 2
        AudioFormat.ENCODING_PCM_24BIT_PACKED -> 3
        AudioFormat.ENCODING_PCM_32BIT,
        AudioFormat.ENCODING_PCM_FLOAT -> 4
        else -> error("Encodage audio non pris en charge : " + encoding)
    }

    val frameSize = bytesPerSample * channels
    val frameCount = size / frameSize
    val buffer = source.duplicate().order(ByteOrder.LITTLE_ENDIAN)
    buffer.position(offset)
    buffer.limit(offset + frameCount * frameSize)

    val result = ShortArray(frameCount)
    for (frame in 0 until frameCount) {
        var mixed = 0L
        repeat(channels) {
            val sample = when (encoding) {
                AudioFormat.ENCODING_PCM_8BIT -> {
                    (((buffer.get().toInt() and 0xFF) - 128) shl 8)
                }

                AudioFormat.ENCODING_PCM_16BIT -> buffer.short.toInt()

                AudioFormat.ENCODING_PCM_24BIT_PACKED -> {
                    val first = buffer.get().toInt() and 0xFF
                    val second = buffer.get().toInt() and 0xFF
                    val third = buffer.get().toInt()
                    var value = first or (second shl 8) or (third shl 16)
                    if ((value and 0x800000) != 0) value = value or -0x1000000
                    value shr 8
                }

                AudioFormat.ENCODING_PCM_32BIT -> {
                    (buffer.int.toLong() / 65_536L).toInt()
                }

                AudioFormat.ENCODING_PCM_FLOAT -> {
                    (buffer.float.coerceIn(-1.0f, 1.0f) * 32_767.0f).roundToInt()
                }

                else -> 0
            }
            mixed += sample.toLong()
        }
        result[frame] = (mixed / channels)
            .coerceIn(Short.MIN_VALUE.toLong(), Short.MAX_VALUE.toLong())
            .toShort()
    }
    return result
}

/** Streaming linear resampler; it keeps its phase between MediaCodec output buffers. */
private class MonoPcmResampler(
    sourceRate: Int,
    private val targetRate: Int
) {
    private val step: Double
    private var frameIndex = 0L
    private var previousSample = 0.0
    private var hasPrevious = false
    private var nextOutputPosition = 0.0

    init {
        require(sourceRate > 0 && targetRate > 0) { "Fréquence audio invalide." }
        step = sourceRate.toDouble() / targetRate.toDouble()
    }

    fun process(input: ShortArray): ByteArray {
        if (input.isEmpty()) return ByteArray(0)
        val output = ArrayList<Short>()

        for (shortSample in input) {
            val currentSample = shortSample.toDouble()
            val currentPosition = frameIndex.toDouble()

            if (!hasPrevious) {
                output += shortSample
                previousSample = currentSample
                hasPrevious = true
                frameIndex++
                nextOutputPosition += step
                continue
            }

            while (nextOutputPosition <= currentPosition + 0.0000001) {
                val fraction = (nextOutputPosition - (currentPosition - 1.0))
                    .coerceIn(0.0, 1.0)
                val interpolated = previousSample +
                    (currentSample - previousSample) * fraction
                output += interpolated.roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
                nextOutputPosition += step
            }

            previousSample = currentSample
            frameIndex++
        }

        val bytes = ByteArray(output.size * 2)
        for (index in output.indices) {
            val value = output[index].toInt()
            bytes[index * 2] = (value and 0xFF).toByte()
            bytes[index * 2 + 1] = ((value shr 8) and 0xFF).toByte()
        }
        return bytes
    }
}
