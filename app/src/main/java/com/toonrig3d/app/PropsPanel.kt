package com.toonrig3d.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PropColors = listOf(
    "#B0B7C3", "#E8453C", "#F2B632", "#3DBE7A", "#4F7CFF",
    "#9B5DE5", "#8B5A2B", "#F5F5F5", "#222831"
)

@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(text = text, color = fg, fontSize = 14.sp)
    }
}

@Composable
fun PropsPanel(
    props: List<PropConfig>,
    cast: List<CastMember>,
    selectedId: Int?,
    onSpawn: (PropType) -> Unit,
    onSelect: (Int) -> Unit,
    onUpdate: (PropConfig) -> Unit,
    onDelete: (Int) -> Unit
) {
    SectionTitle("Add prop")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PropType.values().forEach { type ->
            Pill(text = "+ " + type.label, selected = false) { onSpawn(type) }
        }
    }

    if (props.isEmpty()) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = "No props yet. Tap a shape above to add one.",
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            fontSize = 14.sp
        )
    } else {
        val p = props.firstOrNull { it.id == selectedId } ?: props.first()

        Spacer(Modifier.height(12.dp))
        SectionTitle("Your props")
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

        Spacer(Modifier.height(12.dp))
        SectionTitle("Attach to")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AttachPoint.values().forEach { point ->
                Pill(text = point.label, selected = p.attach == point) {
                    if (point != p.attach) {
                        if (point == AttachPoint.WORLD) {
                            onUpdate(
                                p.copy(
                                    attach = point,
                                    x = 0.9f,
                                    y = p.type.defaultY,
                                    z = 0f
                                )
                            )
                        } else {
                            val owner = cast.firstOrNull { it.id == p.attachChar } ?: cast.first()
                            onUpdate(p.copy(attach = point, attachChar = owner.id, x = 0f, y = 0f, z = 0f))
                        }
                    }
                }
            }
        }
        if (p.attach != AttachPoint.WORLD && cast.size > 1) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                cast.forEach { member ->
                    Pill(text = "On " + member.name, selected = p.attachChar == member.id) {
                        onUpdate(p.copy(attachChar = member.id))
                    }
                }
            }
        }
        Text(
            text = "Position is measured from the attach point.",
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 4.dp)
        )

        Spacer(Modifier.height(12.dp))
        SectionTitle("Position")
        ValueSlider("X", p.x, -2f..2f, { "%.2f".format(it) }) { onUpdate(p.copy(x = it)) }
        ValueSlider("Y", p.y, -2f..2f, { "%.2f".format(it) }) { onUpdate(p.copy(y = it)) }
        ValueSlider("Z", p.z, -2f..2f, { "%.2f".format(it) }) { onUpdate(p.copy(z = it)) }

        Spacer(Modifier.height(8.dp))
        SectionTitle("Rotation")
        ValueSlider("Rotate X", p.rx, -180f..180f, { it.toInt().toString() + "\u00B0" }) {
            onUpdate(p.copy(rx = it))
        }
        ValueSlider("Rotate Y", p.ry, -180f..180f, { it.toInt().toString() + "\u00B0" }) {
            onUpdate(p.copy(ry = it))
        }
        ValueSlider("Rotate Z", p.rz, -180f..180f, { it.toInt().toString() + "\u00B0" }) {
            onUpdate(p.copy(rz = it))
        }

        Spacer(Modifier.height(8.dp))
        SectionTitle("Scale")
        ValueSlider("Scale X", p.sx, 0.2f..3f, { "%.2f".format(it) }) { onUpdate(p.copy(sx = it)) }
        ValueSlider("Scale Y", p.sy, 0.2f..3f, { "%.2f".format(it) }) { onUpdate(p.copy(sy = it)) }
        ValueSlider("Scale Z", p.sz, 0.2f..3f, { "%.2f".format(it) }) { onUpdate(p.copy(sz = it)) }

        Spacer(Modifier.height(8.dp))
        SectionTitle("Color")
        ColorRow("Paint", PropColors, p.color) { onUpdate(p.copy(color = it)) }

        Spacer(Modifier.height(16.dp))
        OutlinedButton(
            onClick = { onDelete(p.id) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF6B6B))
        ) {
            Text("Delete " + p.label)
        }
    }
}
