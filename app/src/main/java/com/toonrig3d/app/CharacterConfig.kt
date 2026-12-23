package com.toonrig3d.app

import org.json.JSONObject

data class CharacterConfig(
    val skin: String = "#F1C27D",
    val shirt: String = "#4F7CFF",
    val pants: String = "#2B2F4A",
    val height: Float = 1.0f,
    val headSize: Float = 1.0f,
    val bodyWidth: Float = 1.0f
) {
    fun toJson(): String = JSONObject()
        .put("skin", skin)
        .put("shirt", shirt)
        .put("pants", pants)
        .put("height", height.toDouble())
        .put("headSize", headSize.toDouble())
        .put("bodyWidth", bodyWidth.toDouble())
        .toString()
}
