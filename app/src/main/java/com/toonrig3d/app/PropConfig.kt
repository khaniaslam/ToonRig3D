package com.toonrig3d.app

import org.json.JSONArray
import org.json.JSONObject

enum class PropType(
    val js: String,
    val label: String,
    val defaultY: Float,
    val defaultColor: String
) {
    CYLINDER("cylinder", "Drum", 0.25f, "#4F7CFF"),
    HALF_CYLINDER("halfcylinder", "Half drum", 0.25f, "#4F7CFF"),
    ROD("rod", "Rod", 0.6f, "#8B5A2B"),
    BOX("box", "Motor box", 0.15f, "#B0B7C3"),
    RING("ring", "Wheel", 0.3f, "#222831")
}

enum class AttachPoint(val js: String, val label: String) {
    WORLD("world", "World"),
    LEFT_HAND("leftHand", "Left hand"),
    RIGHT_HAND("rightHand", "Right hand"),
    TORSO("torso", "Torso")
}

data class PropConfig(
    val id: Int,
    val type: PropType,
    val attach: AttachPoint = AttachPoint.WORLD,
    val attachChar: Int = 1,
    val x: Float = 0.9f,
    val y: Float = 0f,
    val z: Float = 0f,
    val rx: Float = 0f,
    val ry: Float = 0f,
    val rz: Float = 0f,
    val sx: Float = 1f,
    val sy: Float = 1f,
    val sz: Float = 1f,
    val color: String = "#B0B7C3",
    val spin: Boolean = false,
    val spinAxis: Int = 1,
    val spinSpeed: Float = 1f
) {
    val label: String get() = type.label + " " + id

    fun toJsonObject(): JSONObject = JSONObject()
        .put("id", id)
        .put("type", type.js)
        .put("attach", attach.js)
        .put("attachChar", attachChar)
        .put("x", x.toDouble())
        .put("y", y.toDouble())
        .put("z", z.toDouble())
        .put("rx", rx.toDouble())
        .put("ry", ry.toDouble())
        .put("rz", rz.toDouble())
        .put("sx", sx.toDouble())
        .put("sy", sy.toDouble())
        .put("sz", sz.toDouble())
        .put("color", color)
        .put("spin", spin)
        .put("spinAxis", spinAxis)
        .put("spinSpeed", spinSpeed.toDouble())

    companion object {
        const val MAX_PROPS = 12

        fun spawn(id: Int, type: PropType): PropConfig = PropConfig(
            id = id,
            type = type,
            y = type.defaultY,
            color = type.defaultColor
        )
    }
}

fun List<PropConfig>.toJsonArray(): String {
    val arr = JSONArray()
    for (p in this) arr.put(p.toJsonObject())
    return arr.toString()
}
