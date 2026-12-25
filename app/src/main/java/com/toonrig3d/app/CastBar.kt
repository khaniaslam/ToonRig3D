package com.toonrig3d.app

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Row of character names to pick from. When [onAdd], [onDuplicate] and
 * [onDelete] are given it also shows the buttons to manage the cast.
 */
@Composable
fun CastBar(
    cast: List<CastMember>,
    selectedId: Int?,
    onSelect: (Int) -> Unit,
    title: String = "Characters",
    onAdd: (() -> Unit)? = null,
    onDuplicate: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    SectionTitle(title)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        cast.forEach { member ->
            Pill(text = member.name, selected = member.id == selectedId) { onSelect(member.id) }
        }
        if (onAdd != null && cast.size < CastDefaults.MAX_CHARACTERS) {
            Pill(text = "+ Add", selected = false) { onAdd() }
        }
    }

    if (onDuplicate != null && onDelete != null) {
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onDuplicate,
                enabled = cast.size < CastDefaults.MAX_CHARACTERS,
                modifier = Modifier.weight(1f)
            ) { Text("Copy character") }
            OutlinedButton(
                onClick = onDelete,
                enabled = cast.size > 1,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF6B6B))
            ) { Text("Delete") }
        }
    }
}

/** Looking targets: the basic ones plus every other character in the scene. */
fun lookOptions(cast: List<CastMember>, selfId: Int?): List<Pair<String, String>> {
    val options = mutableListOf<Pair<String, String>>()
    for (target in LookTarget.values()) {
        options.add(Pair(target.js, target.label))
    }
    for (member in cast) {
        if (member.id != selfId) {
            options.add(Pair("char:" + member.id.toString(), "At " + member.name))
        }
    }
    return options
}
