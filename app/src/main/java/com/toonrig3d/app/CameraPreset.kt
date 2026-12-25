package com.toonrig3d.app

enum class CameraPreset(val js: String, val label: String) {
    FRONT("front", "Front"),
    SIDE("side", "Side"),
    ISO("iso", "3/4"),
    CLOSE("close", "Close-up"),
    WIDE("wide", "Wide")
}

/**
 * A request to move the camera. [tick] makes every tap a new command,
 * so tapping the same preset twice still triggers it again.
 */
data class CameraCommand(
    val preset: CameraPreset,
    val smooth: Boolean,
    val tick: Int
)
