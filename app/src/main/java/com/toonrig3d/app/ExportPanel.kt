package com.toonrig3d.app

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Video shape, quality and frame rate of the recordings. */
@Composable
fun ExportPanel(export: ExportConfig, onExport: (ExportConfig) -> Unit) {
    SectionTitle("Video shape")
    OptionRow(
        options = VideoAspect.values().toList(),
        label = { it.label },
        selected = export.aspect
    ) { onExport(export.copy(aspect = it)) }
    Text(
        text = "The preview takes the same shape as the video you will save.",
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        fontSize = 12.sp,
        modifier = Modifier.padding(top = 4.dp)
    )

    Spacer(Modifier.height(12.dp))
    SectionTitle("Quality")
    OptionRow(
        options = ExportConfig.RESOLUTIONS,
        label = { it.toString() + "p" },
        selected = export.shortSide
    ) { onExport(export.copy(shortSide = it)) }

    Spacer(Modifier.height(12.dp))
    SectionTitle("Frames per second")
    OptionRow(
        options = ExportConfig.FRAME_RATES,
        label = { it.toString() + " fps" },
        selected = export.fps
    ) { onExport(export.copy(fps = it)) }

    Spacer(Modifier.height(12.dp))
    SectionTitle("Bitrate (quality of compression)")
    OptionRow(
        options = ExportConfig.BITRATES,
        label = { if (it == 0) "Auto" else it.toString() + " Mbps" },
        selected = export.bitrateMbps
    ) { onExport(export.copy(bitrateMbps = it)) }

    Spacer(Modifier.height(12.dp))
    Text(
        text = "Saved video: " + export.width.toString() + " x " + export.height.toString() +
            " pixels, " + export.fps.toString() + " fps",
        color = MaterialTheme.colorScheme.primary,
        fontSize = 14.sp
    )
    Text(
        text = "Videos are saved in the Movies/ToonRig3D folder and show up in your gallery. " +
            "Higher quality and 60 fps need a faster phone.",
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        fontSize = 12.sp,
        modifier = Modifier.padding(top = 4.dp)
    )
}
