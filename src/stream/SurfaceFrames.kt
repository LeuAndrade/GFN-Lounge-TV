package app.kumori.tv.stream

import android.media.MediaCodec

internal object SurfaceFrames {
    fun isPicture(size: Int, flags: Int, submitted: Boolean): Boolean {
        if (flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) return false
        if (size > 0) return true
        return size == 0 && submitted && flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM == 0
    }
}
