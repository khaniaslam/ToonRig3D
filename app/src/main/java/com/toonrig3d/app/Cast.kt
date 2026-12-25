package com.toonrig3d.app

import org.json.JSONArray
import org.json.JSONObject

/**
 * What one character is doing: action, emotion, who or what it looks at and,
 * inside a shot, whether it walks to a new spot.
 *
 * [look] is "front", "camera", "left", "right", "up", "down" or "char:<id>".
 */
data class ActorState(
    val anim: AnimType = AnimType.IDLE,
    val emotion: Emotion = Emotion.NEUTRAL,
    val look: String = "front",
    val move: Boolean = false,
    val moveX: Float = 0f,
    val moveZ: Float = 0f
) {
    fun toJsonObject(id: Int): JSONObject = JSONObject()
        .put("id", id)
        .put("anim", anim.js)
        .put("emotion", emotion.js)
        .put("look", look)
        .put("move", move)
        .put("moveX", moveX.toDouble())
        .put("moveZ", moveZ.toDouble())
}

/** One character in the scene: looks, place on the ground and what it is doing in the preview. */
data class CastMember(
    val id: Int,
    val name: String,
    val config: CharacterConfig = CharacterConfig(),
    val x: Float = 0f,
    val z: Float = 0f,
    val facing: Float = 0f,
    val actor: ActorState = ActorState(),
    val style: CharacterStyle = CharacterStyle()
) {
    fun toCastJsonObject(): JSONObject = JSONObject()
        .put("id", id)
        .put("skin", config.skin)
        .put("shirt", config.shirt)
        .put("pants", config.pants)
        .put("height", config.height.toDouble())
        .put("headSize", config.headSize.toDouble())
        .put("bodyWidth", config.bodyWidth.toDouble())
        .put("x", x.toDouble())
        .put("z", z.toDouble())
        .put("facing", facing.toDouble())
        .put("species", style.species.js)
        .put("hair", style.hair.js)
        .put("hairColor", style.hairColor)
        .put("top", style.top.js)
        .put("bottom", style.bottom.js)
        .put("hat", style.hat.js)
        .put("hatColor", style.hatColor)
        .put("glasses", style.glasses.js)
        .put("facial", style.facial.js)
}

fun List<CastMember>.toCastJson(): String {
    val arr = JSONArray()
    for (m in this) arr.put(m.toCastJsonObject())
    return arr.toString()
}

fun List<CastMember>.toActorsJson(): String {
    val arr = JSONArray()
    for (m in this) arr.put(m.actor.toJsonObject(m.id))
    return arr.toString()
}

object CastDefaults {
    const val MAX_CHARACTERS = 5

    private val names = listOf("Mia", "Sam", "Zoe", "Ali", "Ben", "Eva", "Raj")
    private val spawnX = listOf(0f, 0.8f, -0.8f, 1.6f, -1.6f)
    private val shirts = listOf("#4F7CFF", "#E8453C", "#3DBE7A", "#F2B632", "#9B5DE5")
    private val skins = listOf("#F1C27D", "#8D5524", "#FBE3CF", "#C68642", "#E0AC69")

    fun freeName(existing: List<CastMember>, id: Int): String {
        val used = existing.map { it.name }
        return names.firstOrNull { it !in used } ?: ("Char " + id.toString())
    }

    fun newMember(id: Int, existing: List<CastMember>): CastMember {
        val index = existing.size
        return CastMember(
            id = id,
            name = freeName(existing, id),
            config = CharacterConfig(
                skin = skins[index % skins.size],
                shirt = shirts[index % shirts.size]
            ),
            x = spawnX[index % spawnX.size]
        )
    }
}
