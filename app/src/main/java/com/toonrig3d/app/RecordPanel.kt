package com.toonrig3d.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun RecordPanel(
    recordRequested: Boolean,
    recState: String,
    elapsedSeconds: Int,
    message: String,
    error: String,
    selectedPreset: CameraPreset?,
    glide: Boolean,
    onRecordClick: () -> Unit,
    onPreset: (CameraPreset) -> Unit,
    onToggleGlide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val saving = recState == "saving"
    val buttonText = when {
        saving -> "Saving..."
        recordRequested -> "Stop " + (elapsedSeconds / 60).toString() + ":" +
            (elapsedSeconds % 60).toString().padStart(2, '0')
        else -> "Record"
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onRecordClick,
            enabled = !saving,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (recordRequested) Color(0xFF3A3F4B) else Color(0xFFE5484D),
                contentColor = Color.White
            )
        ) {
            Text(text = buttonText, fontSize = 14.sp)
        }

        if (message.isNotEmpty()) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                maxLines = 5
            )
        }

        if (error.isNotEmpty()) {
            Text(
                text = error,
                color = Color(0xFFFF8A8A),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                maxLines = 8
            )
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "Camera",
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 13.sp
        )
        CameraPreset.values().forEach { preset ->
            Pill(text = preset.label, selected = selectedPreset == preset) {
                onPreset(preset)
            }
        }

        Spacer(Modifier.height(2.dp))
        Pill(text = if (glide) "Glide" else "Cut", selected = glide) {
            onToggleGlide()
        }
        Text(
            text = if (glide) "Smooth move" else "Instant cut",
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            fontSize = 11.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
    }
}
