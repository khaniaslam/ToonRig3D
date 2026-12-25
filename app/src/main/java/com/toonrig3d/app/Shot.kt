package com.toonrig3d.app

import org.json.JSONArray
import org.json.JSONObject

enum class EnvType(val js: String, val label: String) {
    STUDIO("studio", "Studio"),
    DAY("day", "Day"),
    UNDERGROUND("underground", "Underground"),
    ROCK("rock", "Rock"),
    LAVA("lava", "Lava"),
    SPACE("space", "Space"),
    OCEAN("ocean", "Ocean"),
    PHOTO("photo", "My photo")
}

enum class TransitionType(val js: String, val label: String) {
    CUT("cut", "Cut"),
    FADE("fade", "Fade"),
    FLASH("flash", "Flash")
}

/**
 * One shot of a video: where it happens, what the character does,
 * how fast time runs, and how the camera moves while it plays.
 */
data class Shot(
    val id: Int,
    val durationSec: Float = 4f,
    val env: EnvType = EnvType.STUDIO,
    val actors: Map<Int, ActorState> = emptyMap(),
    val speedFrom: Float = 1f,
    val speedTo: Float = 1f,
    val camFrom: CameraPreset = CameraPreset.FRONT,
    val camTo: CameraPreset? = null,
    val orbitDeg: Float = 0f,
    val shake: Float = 0f,
    val transition: TransitionType = TransitionType.CUT
) {
    fun actor(id: Int): ActorState = actors[id] ?: ActorState()

    fun toJsonObject(): JSONObject = JSONObject()
        .put("dur", durationSec.toDouble())
        .put("env", env.js)
        .put("actors", actorsJson())
        .put("speedFrom", speedFrom.toDouble())
        .put("speedTo", speedTo.toDouble())
        .put("camFrom", camFrom.js)
        .put("camTo", camTo?.js ?: "same")
        .put("orbitDeg", orbitDeg.toDouble())
        .put("shake", shake.toDouble())
        .put("transition", transition.js)

    private fun actorsJson(): JSONArray {
        val arr = JSONArray()
        for ((id, state) in actors) arr.put(state.toJsonObject(id))
        return arr
    }
}

fun List<Shot>.toShotsJson(): String {
    val arr = JSONArray()
    for (s in this) arr.put(s.toJsonObject())
    return arr.toString()
}

/** A request to play (and optionally record) shots, or to stop playback. */
data class SequenceCommand(
    val play: Boolean,
    val shotsJson: String,
    val record: Boolean,
    val tick: Int
)
