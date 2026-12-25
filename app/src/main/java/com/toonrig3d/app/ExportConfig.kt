package com.toonrig3d.app

import org.json.JSONObject

enum class VideoAspect(val label: String, val ratio: Float) {
    PORTRAIT("Portrait 9:16", 9f / 16f),
    LANDSCAPE("Landscape 16:9", 16f / 9f),
    SQUARE("Square 1:1", 1f)
}

/** Size and speed of the recorded video. [shortSide] is the smaller edge in pixels. */
data class ExportConfig(
    val aspect: VideoAspect = VideoAspect.PORTRAIT,
    val shortSide: Int = 720,
    val fps: Int = 30,
    val bitrateMbps: Int = 0
) {
    private fun even(n: Int): Int = n - (n % 2)

    val width: Int
        get() = even(if (aspect.ratio >= 1f) (shortSide * aspect.ratio).toInt() else shortSide)

    val height: Int
        get() = even(if (aspect.ratio >= 1f) shortSide else (shortSide / aspect.ratio).toInt())

    fun toJson(): String = JSONObject()
        .put("width", width)
        .put("height", height)
        .put("fps", fps)
        .put("bitrateMbps", bitrateMbps)
        .toString()

    companion object {
        val RESOLUTIONS = listOf(480, 720, 1080)
        val FRAME_RATES = listOf(24, 30, 60)
        val BITRATES = listOf(0, 2, 4, 8, 12, 16)
    }
}
