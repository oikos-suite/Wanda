package com.wander.android.core.audio.fingerprint

import android.media.MediaFormat

/** What the codec is producing: the shape [PcmDownmix] reads each output buffer in. */
internal data class DecoderOutputShape(val rate: Int, val channels: Int, val encoding: Int) {
    companion object {
        /** [format]'s values, keeping [previous]'s for any key it leaves out. */
        fun of(format: MediaFormat, previous: DecoderOutputShape) = DecoderOutputShape(
            rate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else {
                previous.rate
            },
            channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else {
                previous.channels
            },
            encoding = pcmEncodingOf(format, previous.encoding)
        )

        /** A decoder that names no encoding is producing the 16-bit default. */
        fun pcmEncodingOf(format: MediaFormat, fallback: Int): Int =
            if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                format.getInteger(MediaFormat.KEY_PCM_ENCODING)
            } else {
                fallback
            }
    }
}
