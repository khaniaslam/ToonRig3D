package com.toonrig3d.app

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val AxisLabels = listOf("X axis", "Y axis", "Z axis")

@Composable
fun AnimatePanel(
    anim: AnimConfig,
    onAnim: (AnimConfig) -> Unit,
    onReset: () -> Unit,
    props: List<PropConfig>,
    selectedId: Int?,
    onSelect: (Int) -> Unit,
    onUpdate: (PropConfig) -> Unit
) {
    SectionTitle("Animation")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimType.values().forEach { type ->
            Pill(text = type.label, selected = anim.type == type) {
                onAnim(anim.copy(type = type))
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    SectionTitle("Emotion")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Emotion.values().forEach { emotion ->
            Pill(text = emotion.label, selected = anim.emotion == emotion) {
                onAnim(anim.copy(emotion = emotion))
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    SectionTitle("Look at")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LookTarget.values().forEach { target ->
            Pill(text = target.label, selected = anim.look == target) {
                onAnim(anim.copy(look = target))
            }
        }
    }
    Text(
        text = "\"At camera\" makes the character keep eye contact with the viewer.",
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        fontSize = 12.sp,
        modifier = Modifier.padding(top = 4.dp)
    )

    Spacer(Modifier.height(12.dp))
    SectionTitle("Playback")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = { onAnim(anim.copy(playing = !anim.playing)) },
            modifier = Modifier.weight(1f)
        ) { Text(if (anim.playing) "Pause" else "Play") }
        OutlinedButton(
            onClick = onReset,
            modifier = Modifier.weight(1f)
        ) { Text("Reset") }
    }
    ValueSlider("Speed", anim.speed, 0.25f..3f, { "%.2f".format(it) + "x" }) {
        onAnim(anim.copy(speed = it))
    }

    Spacer(Modifier.height(12.dp))
    SectionTitle("Spin prop")

    if (props.isEmpty()) {
        Text(
            text = "Add a prop in the Props tab to make it spin.",
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            fontSize = 14.sp
        )
    } else {
        val p = props.firstOrNull { it.id == selectedId } ?: props.first()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            props.forEach { item ->
                Pill(text = item.label, selected = item.id == p.id) { onSelect(item.id) }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Spin " + p.label,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp
            )
            Switch(
                checked = p.spin,
                onCheckedChange = { onUpdate(p.copy(spin = it)) }
            )
        }

        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AxisLabels.forEachIndexed { index, label ->
                Pill(text = label, selected = p.spinAxis == index) {
                    onUpdate(p.copy(spinAxis = index))
                }
            }
        }

        ValueSlider("Spin speed", p.spinSpeed, 0.1f..5f, { "%.1f".format(it) + " rev/s" }) {
            onUpdate(p.copy(spinSpeed = it))
        }
    }
}
