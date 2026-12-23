package com.toonrig3d.app

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ScenesPanel(
    shots: List<Shot>,
    selectedId: Int?,
    playingIndex: Int,
    sequencePlaying: Boolean,
    onAdd: () -> Unit,
    onSelect: (Int) -> Unit,
    onUpdate: (Shot) -> Unit,
    onDelete: (Int) -> Unit,
    onDuplicate: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onPlayAll: () -> Unit,
    onPlayShot: (Int) -> Unit,
    onRecordAll: () -> Unit,
    onStop: () -> Unit
) {
    val total = shots.sumOf { it.durationSec.toDouble() }.toFloat()
    SectionTitle("Shots (" + "%.1f".format(total) + " s total)")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        shots.forEachIndexed { index, shot ->
            val playingNow = sequencePlaying && index == playingIndex
            val label = (if (playingNow) "> " else "") + (index + 1).toString() +
                " - " + "%.0f".format(shot.durationSec) + "s"
            Pill(text = label, selected = shot.id == selectedId) { onSelect(shot.id) }
        }
        Pill(text = "+ Add shot", selected = false) { onAdd() }
    }

    if (shots.isEmpty()) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = "No shots yet. Add a shot, then set its place, action, speed and camera move.",
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            fontSize = 14.sp
        )
        return
    }

    val shot = shots.firstOrNull { it.id == selectedId } ?: shots.first()
    val position = shots.indexOfFirst { it.id == shot.id }

    Spacer(Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (sequencePlaying) {
            Button(
                onClick = onStop,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF3A3F4B),
                    contentColor = Color.White
                )
            ) { Text("Stop") }
        } else {
            Button(
                onClick = onPlayAll,
                modifier = Modifier.weight(1f)
            ) { Text("Play all") }
            OutlinedButton(
                onClick = { onPlayShot(shot.id) },
                modifier = Modifier.weight(1f)
            ) { Text("Play shot") }
        }
    }
    if (!sequencePlaying) {
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onRecordAll,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFE5484D),
                contentColor = Color.White
            )
        ) { Text("Record sequence") }
        Text(
            text = "Plays every shot from the start and saves one video.",
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 4.dp)
        )
    }

    Spacer(Modifier.height(12.dp))
    SectionTitle("Shot " + (position + 1).toString())
    ValueSlider("Length", shot.durationSec, 1f..20f, { "%.1f".format(it) + " s" }) {
        onUpdate(shot.copy(durationSec = it))
    }

    Spacer(Modifier.height(8.dp))
    SectionTitle("Place")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        EnvType.values().forEach { env ->
            Pill(text = env.label, selected = shot.env == env) { onUpdate(shot.copy(env = env)) }
        }
    }

    Spacer(Modifier.height(8.dp))
    SectionTitle("Action")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimType.values().forEach { type ->
            Pill(text = type.label, selected = shot.anim == type) { onUpdate(shot.copy(anim = type)) }
        }
    }

    Spacer(Modifier.height(8.dp))
    SectionTitle("Emotion")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Emotion.values().forEach { emotion ->
            Pill(text = emotion.label, selected = shot.emotion == emotion) {
                onUpdate(shot.copy(emotion = emotion))
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    SectionTitle("Look at")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LookTarget.values().forEach { target ->
            Pill(text = target.label, selected = shot.look == target) {
                onUpdate(shot.copy(look = target))
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    SectionTitle("Speed ramp")
    ValueSlider("Starts at", shot.speedFrom, 0.25f..8f, { "%.2f".format(it) + "x" }) {
        onUpdate(shot.copy(speedFrom = it))
    }
    ValueSlider("Ends at", shot.speedTo, 0.25f..8f, { "%.2f".format(it) + "x" }) {
        onUpdate(shot.copy(speedTo = it))
    }

    Spacer(Modifier.height(8.dp))
    SectionTitle("Camera start")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CameraPreset.values().forEach { preset ->
            Pill(text = preset.label, selected = shot.camFrom == preset) {
                onUpdate(shot.copy(camFrom = preset))
            }
        }
    }
    SectionTitle("Camera end")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Pill(text = "Same", selected = shot.camTo == null) { onUpdate(shot.copy(camTo = null)) }
        CameraPreset.values().forEach { preset ->
            Pill(text = preset.label, selected = shot.camTo == preset) {
                onUpdate(shot.copy(camTo = preset))
            }
        }
    }
    ValueSlider("Orbit around", shot.orbitDeg, 0f..360f, { it.toInt().toString() + "\u00B0" }) {
        onUpdate(shot.copy(orbitDeg = it))
    }
    ValueSlider("Camera shake", shot.shake, 0f..1f, { (it * 100).toInt().toString() + "%" }) {
        onUpdate(shot.copy(shake = it))
    }

    Spacer(Modifier.height(8.dp))
    SectionTitle("Transition in")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TransitionType.values().forEach { type ->
            Pill(text = type.label, selected = shot.transition == type) {
                onUpdate(shot.copy(transition = type))
            }
        }
    }

    Spacer(Modifier.height(16.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = { onMove(shot.id, -1) },
            enabled = position > 0,
            modifier = Modifier.weight(1f)
        ) { Text("Earlier") }
        OutlinedButton(
            onClick = { onMove(shot.id, 1) },
            enabled = position < shots.size - 1,
            modifier = Modifier.weight(1f)
        ) { Text("Later") }
        OutlinedButton(
            onClick = { onDuplicate(shot.id) },
            modifier = Modifier.weight(1f)
        ) { Text("Copy") }
    }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = { onDelete(shot.id) },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF6B6B))
    ) {
        Text("Delete shot " + (position + 1).toString())
    }
}
