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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ScenesPanel(
    shots: List<Shot>,
    cast: List<CastMember>,
    selectedId: Int?,
    selectedCharId: Int?,
    onSelectChar: (Int) -> Unit,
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
    onStop: () -> Unit,
    hasPhoto: Boolean,
    onPickPhoto: () -> Unit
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
            text = "No shots yet. Add a shot, then set its place, what each character does, speed and camera move.",
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            fontSize = 14.sp
        )
        return
    }

    val shot = shots.firstOrNull { it.id == selectedId } ?: shots.first()
    val position = shots.indexOfFirst { it.id == shot.id }
    val member = cast.firstOrNull { it.id == selectedCharId } ?: cast.first()
    val actor = shot.actor(member.id)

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

    if (shot.env == EnvType.PHOTO) {
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onPickPhoto,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (hasPhoto) "Change photo from gallery" else "Choose photo from gallery") }
        if (!hasPhoto) {
            Text(
                text = "Pick any picture from your gallery. It becomes the background of this shot.",
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }

    // ---- what each character does in this shot
    Spacer(Modifier.height(8.dp))
    CastBar(
        cast = cast,
        selectedId = member.id,
        onSelect = onSelectChar,
        title = "Character in this shot"
    )

    fun setActor(updated: ActorState) {
        onUpdate(shot.copy(actors = shot.actors + (member.id to updated)))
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
            Pill(text = type.label, selected = actor.anim == type) { setActor(actor.copy(anim = type)) }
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
            Pill(text = emotion.label, selected = actor.emotion == emotion) {
                setActor(actor.copy(emotion = emotion))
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
        lookOptions(cast, member.id).forEach { option ->
            Pill(text = option.second, selected = actor.look == option.first) {
                setActor(actor.copy(look = option.first))
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = member.name + " walks to a spot",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 14.sp
        )
        Switch(
            checked = actor.move,
            onCheckedChange = { setActor(actor.copy(move = it, moveX = member.x, moveZ = member.z)) }
        )
    }
    if (actor.move) {
        ValueSlider("Go to: left / right", actor.moveX, -3f..3f, { "%.2f".format(it) }) {
            setActor(actor.copy(moveX = it))
        }
        ValueSlider("Go to: closer / farther", actor.moveZ, -3f..3f, { "%.2f".format(it) }) {
            setActor(actor.copy(moveZ = it))
        }
        Text(
            text = "Choose the Walk action so the feet move while travelling.",
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            fontSize = 12.sp
        )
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
