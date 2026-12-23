package com.toonrig3d.app

import org.json.JSONObject

enum class AnimType(val js: String, val label: String) {
    IDLE("idle", "Idle"),
    WALK("walk", "Walk"),
    RUN("run", "Run"),
    JUMP("jump", "Jump"),
    WAVE("wave", "Wave"),
    SIT("sit", "Sit"),
    THINK("think", "Think"),
    LAUGH("laugh", "Laugh"),
    CRY("cry", "Cry"),
    FIGHT("fight", "Fight"),
    KICK("kick", "Kick"),
    CLAP("clap", "Clap"),
    POINT("point", "Point"),
    SHRUG("shrug", "Shrug"),
    DANCE("dance", "Dance"),
    SCARED("scared", "Scared")
}

enum class Emotion(val js: String, val label: String) {
    NEUTRAL("neutral", "Neutral"),
    HAPPY("happy", "Happy"),
    LAUGH("laugh", "Laugh"),
    SAD("sad", "Sad"),
    CRY("cry", "Cry"),
    ANGRY("angry", "Angry"),
    FEAR("fear", "Fear"),
    SURPRISE("surprise", "Surprise"),
    THINK("think", "Think"),
    LOVE("love", "Love"),
    SLEEPY("sleepy", "Sleepy")
}

enum class LookTarget(val js: String, val label: String) {
    FRONT("front", "Straight"),
    CAMERA("camera", "At camera"),
    LEFT("left", "Left"),
    RIGHT("right", "Right"),
    UP("up", "Up"),
    DOWN("down", "Down")
}

data class AnimConfig(
    val type: AnimType = AnimType.IDLE,
    val speed: Float = 1.0f,
    val playing: Boolean = true,
    val emotion: Emotion = Emotion.NEUTRAL,
    val look: LookTarget = LookTarget.FRONT
) {
    fun toJson(): String = JSONObject()
        .put("type", type.js)
        .put("speed", speed.toDouble())
        .put("playing", playing)
        .put("emotion", emotion.js)
        .put("look", look.js)
        .toString()
}
