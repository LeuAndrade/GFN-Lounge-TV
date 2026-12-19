package app.kumori.tv.stream


/** What this device, this TV and this membership can do with a stream mode. */
object Capabilities {

    /** Whether a mode can be used, and a line that says why not or what to expect. */
    class Verdict(val blocked: Boolean, val note: String?)

    private val codecs = listOf("AV1" to TvDecoderFactory.MIME_AV1, "H265" to TvDecoderFactory.MIME_HEVC, "H264" to TvDecoderFactory.MIME_AVC)

    /** The fastest this device's hardware decoder says it can go at a size, or 0 if it can't decode it. */
    private fun maxRate(mime: String, width: Int, height: Int): Int {
        val v = runCatching { TvDecoderFactory.find(mime)?.getCapabilitiesForType(mime)?.videoCapabilities }.getOrNull() ?: return 0
        if (!runCatching { v.isSizeSupported(width, height) }.getOrDefault(false)) return 0
        val listed = runCatching { v.getSupportedFrameRatesFor(width, height).upper.toInt() }.getOrDefault(0)
        val measured = runCatching { v.getAchievableFrameRatesFor(width, height)?.upper?.toInt() }.getOrNull() ?: 0
        return maxOf(listed, measured)
    }

    /** Codecs with a hardware decoder that keeps up with this mode, best first. */
    fun codecsFor(width: Int, height: Int, fps: Int): List<String> =
        codecs.filter { maxRate(it.second, width, height) >= fps }.map { it.first }

}
