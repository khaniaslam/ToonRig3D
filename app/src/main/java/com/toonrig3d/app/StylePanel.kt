package com.toonrig3d.app

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val HairColors = listOf(
    "#1B1B1B", "#3B2A20", "#8A3B1E", "#E3C16F", "#C0392B", "#AAAAAA", "#3B6BE0", "#FF7FB0"
)
private val FurColors = listOf(
    "#8B5A2B", "#E07B2E", "#9AA0A6", "#2B2B2B", "#F5F5F5", "#D8B98A"
)
private val HatColors = listOf(
    "#E8453C", "#4F7CFF", "#F2B632", "#3DBE7A", "#9B5DE5", "#F5F5F5", "#222831", "#FF7FB0"
)

/** One scrolling row of pills for any list of choices. */
@Composable
fun <T> OptionRow(
    options: List<T>,
    label: (T) -> String,
    selected: T,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            Pill(text = label(option), selected = option == selected) { onSelect(option) }
        }
    }
}

/** Hair, clothes, hat, glasses, facial hair and animal type for one character. */
@Composable
fun StyleControls(member: CastMember, onMember: (CastMember) -> Unit) {
    val style = member.style
    val human = style.species == Species.HUMAN

    SectionTitle("Character type")
    OptionRow(
        options = Species.values().toList(),
        label = { it.label },
        selected = style.species
    ) { species ->
        onMember(
            member.copy(
                style = style.copy(species = species),
                config = member.config.copy(skin = species.defaultSkin)
            )
        )
    }

    if (!human) {
        Spacer(Modifier.height(4.dp))
        ColorRow("Fur", FurColors, member.config.skin) {
            onMember(member.copy(config = member.config.copy(skin = it)))
        }
    }

    if (human) {
        Spacer(Modifier.height(12.dp))
        SectionTitle("Hair")
        OptionRow(
            options = HairStyle.values().toList(),
            label = { it.label },
            selected = style.hair
        ) { onMember(member.copy(style = style.copy(hair = it))) }
        ColorRow("Color", HairColors, style.hairColor) {
            onMember(member.copy(style = style.copy(hairColor = it)))
        }
    }

    Spacer(Modifier.height(12.dp))
    SectionTitle("Clothes")
    OptionRow(
        options = TopStyle.values().toList(),
        label = { it.label },
        selected = style.top
    ) { onMember(member.copy(style = style.copy(top = it))) }
    Spacer(Modifier.height(6.dp))
    OptionRow(
        options = BottomStyle.values().toList(),
        label = { it.label },
        selected = style.bottom
    ) { onMember(member.copy(style = style.copy(bottom = it))) }

    Spacer(Modifier.height(12.dp))
    SectionTitle("Accessories")
    OptionRow(
        options = HatStyle.values().toList(),
        label = { it.label },
        selected = style.hat
    ) { onMember(member.copy(style = style.copy(hat = it))) }
    if (style.hat != HatStyle.NONE) {
        ColorRow("Hat", HatColors, style.hatColor) {
            onMember(member.copy(style = style.copy(hatColor = it)))
        }
    }
    Spacer(Modifier.height(6.dp))
    OptionRow(
        options = GlassesStyle.values().toList(),
        label = { it.label },
        selected = style.glasses
    ) { onMember(member.copy(style = style.copy(glasses = it))) }
    if (human) {
        Spacer(Modifier.height(6.dp))
        OptionRow(
            options = FacialHair.values().toList(),
            label = { it.label },
            selected = style.facial
        ) { onMember(member.copy(style = style.copy(facial = it))) }
    }
}
