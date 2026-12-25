package com.toonrig3d.app

enum class Species(val js: String, val label: String, val defaultSkin: String) {
    HUMAN("human", "Human", "#F1C27D"),
    BEAR("bear", "Bear", "#8B5A2B"),
    FOX("fox", "Fox", "#E07B2E"),
    CAT("cat", "Cat", "#9AA0A6")
}

enum class HairStyle(val js: String, val label: String) {
    SHORT("short", "Short"),
    LONG("long", "Long"),
    PONYTAIL("ponytail", "Ponytail"),
    BUN("bun", "Bun"),
    SPIKY("spiky", "Spiky"),
    BALD("bald", "Bald")
}

enum class TopStyle(val js: String, val label: String) {
    TSHIRT("tshirt", "T-shirt"),
    LONGSLEEVE("longsleeve", "Long sleeve"),
    DRESS("dress", "Dress")
}

enum class BottomStyle(val js: String, val label: String) {
    LONG("long", "Long pants"),
    SHORTS("shorts", "Shorts"),
    SKIRT("skirt", "Skirt")
}

enum class HatStyle(val js: String, val label: String) {
    NONE("none", "No hat"),
    CAP("cap", "Cap"),
    BEANIE("beanie", "Beanie"),
    TOPHAT("tophat", "Top hat")
}

enum class GlassesStyle(val js: String, val label: String) {
    NONE("none", "No glasses"),
    ROUND("round", "Glasses"),
    SUNGLASSES("sunglasses", "Sunglasses")
}

enum class FacialHair(val js: String, val label: String) {
    NONE("none", "None"),
    MUSTACHE("mustache", "Mustache"),
    BEARD("beard", "Beard")
}

/** Everything about how a character looks apart from colours and sizes. */
data class CharacterStyle(
    val species: Species = Species.HUMAN,
    val hair: HairStyle = HairStyle.SHORT,
    val hairColor: String = "#3B2A20",
    val top: TopStyle = TopStyle.TSHIRT,
    val bottom: BottomStyle = BottomStyle.LONG,
    val hat: HatStyle = HatStyle.NONE,
    val hatColor: String = "#E8453C",
    val glasses: GlassesStyle = GlassesStyle.NONE,
    val facial: FacialHair = FacialHair.NONE
)
