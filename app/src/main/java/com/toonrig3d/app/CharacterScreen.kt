package com.toonrig3d.app

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SkinTones = listOf(
    "#FBE3CF", "#F1C27D", "#E0AC69", "#C68642", "#8D5524", "#5C3A21"
)
private val ShirtColors = listOf(
    "#4F7CFF", "#E8453C", "#F2B632", "#3DBE7A", "#9B5DE5", "#F5F5F5", "#FF7FB0", "#222831"
)
private val PantsColors = listOf(
    "#2B2F4A", "#1B1B1B", "#5A6B8C", "#7A5C3E", "#3C6E47", "#8A2B2B", "#C9C9C9", "#E3B04B"
)

private val TabNames = listOf("Character", "Props", "Animate", "Scenes", "Export")

private fun hexToColor(hex: String): Color = Color(android.graphics.Color.parseColor(hex))

@Composable
fun CharacterScreen() {
    var cast by remember { mutableStateOf(listOf(CastDefaults.newMember(1, emptyList()))) }
    var selectedCharId by remember { mutableStateOf<Int?>(1) }
    var nextCharId by remember { mutableIntStateOf(2) }

    var cameraTick by remember { mutableIntStateOf(0) }
    var tab by remember { mutableIntStateOf(0) }
    var props by remember { mutableStateOf(listOf<PropConfig>()) }
    var selectedId by remember { mutableStateOf<Int?>(null) }
    var nextId by remember { mutableIntStateOf(1) }
    var anim by remember { mutableStateOf(AnimConfig()) }
    var animResetTick by remember { mutableIntStateOf(0) }

    var camCommand by remember { mutableStateOf<CameraCommand?>(null) }
    var camCommandTick by remember { mutableIntStateOf(0) }
    var glide by remember { mutableStateOf(false) }

    var recordRequested by remember { mutableStateOf(false) }
    var recState by remember { mutableStateOf("idle") }
    var recMessage by remember { mutableStateOf("") }
    var elapsed by remember { mutableIntStateOf(0) }

    var shots by remember { mutableStateOf(listOf<Shot>()) }
    var selectedShotId by remember { mutableStateOf<Int?>(null) }
    var nextShotId by remember { mutableIntStateOf(1) }
    var seqCommand by remember { mutableStateOf<SequenceCommand?>(null) }
    var seqCommandTick by remember { mutableIntStateOf(0) }
    var seqPlaying by remember { mutableStateOf(false) }
    var playingIndex by remember { mutableIntStateOf(-1) }

    var export by remember { mutableStateOf(ExportConfig()) }
    var backdropData by remember { mutableStateOf<String?>(null) }
    var webError by remember { mutableStateOf("") }

    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingAction
        pendingAction = null
        if (granted) {
            recMessage = ""
            action?.invoke()
        } else {
            recMessage = "Storage permission is needed to save videos on this Android version."
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val data = loadBackdrop(context, uri)
                if (data != null) {
                    backdropData = data
                    recMessage = "Background photo loaded."
                } else {
                    recMessage = "Could not open that photo."
                }
            }
        }
    }

    fun needsLegacyPermission(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
    }

    // Run [action] now, or after the storage permission is granted on Android 8-9.
    fun withStoragePermission(action: () -> Unit) {
        if (needsLegacyPermission()) {
            pendingAction = action
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            action()
        }
    }

    fun sendSequence(list: List<Shot>, record: Boolean) {
        if (list.isEmpty()) {
            recMessage = "Add a shot first."
            return
        }
        recMessage = ""
        seqCommandTick++
        seqCommand = SequenceCommand(true, list.toShotsJson(), record, seqCommandTick)
    }

    fun stopSequence() {
        seqCommandTick++
        seqCommand = SequenceCommand(false, "[]", false, seqCommandTick)
    }

    val selectedChar = cast.firstOrNull { it.id == selectedCharId } ?: cast.first()

    fun updateMember(updated: CastMember) {
        cast = cast.map { if (it.id == updated.id) updated else it }
    }

    fun addCharacter(template: CastMember?) {
        if (cast.size >= CastDefaults.MAX_CHARACTERS) return
        val id = nextCharId
        nextCharId++
        val created = if (template == null) {
            CastDefaults.newMember(id, cast)
        } else {
            template.copy(
                id = id,
                name = CastDefaults.freeName(cast, id),
                x = (template.x + 0.6f).coerceAtMost(3f)
            )
        }
        cast = cast + created
        selectedCharId = created.id
    }

    fun deleteCharacter(id: Int) {
        if (cast.size <= 1) return
        cast = cast.filter { it.id != id }
        selectedCharId = cast.first().id
        shots = shots.map { it.copy(actors = it.actors - id) }
        props = props.map {
            if (it.attach != AttachPoint.WORLD && it.attachChar == id) {
                it.copy(attach = AttachPoint.WORLD, x = 0.9f, y = it.type.defaultY, z = 0f)
            } else {
                it
            }
        }
    }

    val selectedShot = shots.firstOrNull { it.id == selectedShotId } ?: shots.firstOrNull()
    val previewEnvironment = if (tab == 3 && selectedShot != null) selectedShot.env.js else "studio"

    // Count recording seconds.
    LaunchedEffect(recState) {
        if (recState == "recording") {
            elapsed = 0
            while (true) {
                delay(1000)
                elapsed++
            }
        }
    }

    // ---- the 3D preview, always the same shape as the video that will be saved
    val preview: @Composable (Modifier) -> Unit = { m ->
        BoxWithConstraints(modifier = m) {
            val ratio = export.aspect.ratio
            val fitHeight = maxWidth / ratio
            val previewHeight = if (fitHeight < maxHeight) fitHeight else maxHeight
            val previewWidth = previewHeight * ratio

            ThreeWebView(
                cast = cast,
                props = props,
                selectedPropId = selectedId,
                anim = anim,
                animResetTick = animResetTick,
                cameraResetTick = cameraTick,
                cameraCommand = camCommand,
                recordRequested = recordRequested,
                onRecState = { state, message ->
                    when (state) {
                        "started" -> {
                            recState = "recording"
                            recMessage = ""
                        }
                        "saving" -> {
                            recState = "saving"
                        }
                        "saved" -> {
                            recState = "idle"
                            recordRequested = false
                            recMessage = "Saved to " + message
                        }
                        "error" -> {
                            recState = "idle"
                            recordRequested = false
                            recMessage = message
                        }
                        else -> {
                        }
                    }
                },
                environmentName = previewEnvironment,
                sequenceCommand = seqCommand,
                onSeqState = { state, index ->
                    when (state) {
                        "shot" -> {
                            seqPlaying = true
                            playingIndex = index
                        }
                        "finished" -> {
                            seqPlaying = false
                            playingIndex = -1
                        }
                        "stopped" -> {
                            seqPlaying = false
                            playingIndex = -1
                        }
                        else -> {
                        }
                    }
                },
                export = export,
                backdropData = backdropData,
                onWebError = { webError = it },
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(previewWidth, previewHeight)
            )
        }
    }

    // ---- record button, camera presets and cut / glide
    val recordPanel: @Composable (Modifier) -> Unit = { m ->
        RecordPanel(
            recordRequested = recordRequested || recState == "recording",
            recState = recState,
            elapsedSeconds = elapsed,
            message = recMessage,
            error = webError,
            selectedPreset = camCommand?.preset,
            glide = glide,
            onRecordClick = {
                if (recordRequested) {
                    recordRequested = false
                } else if (recState == "recording") {
                    // a recording that was started by "Record sequence"
                    stopSequence()
                } else {
                    withStoragePermission {
                        recMessage = ""
                        recordRequested = true
                    }
                }
            },
            onPreset = { preset ->
                camCommandTick++
                camCommand = CameraCommand(preset, glide, camCommandTick)
            },
            onToggleGlide = { glide = !glide },
            modifier = m
        )
    }

    // ---- tabs and the panel of the chosen tab
    val controls: @Composable (Modifier) -> Unit = { m ->
        Column(modifier = m) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TabNames.forEachIndexed { index, name ->
                    Pill(text = name, selected = tab == index) { tab = index }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                if (tab == 0) {
                    CastBar(
                        cast = cast,
                        selectedId = selectedChar.id,
                        onSelect = { selectedCharId = it },
                        onAdd = { addCharacter(null) },
                        onDuplicate = { addCharacter(selectedChar) },
                        onDelete = { deleteCharacter(selectedChar.id) }
                    )
                    Spacer(Modifier.height(8.dp))
                    CharacterControls(
                        member = selectedChar,
                        onMember = { updateMember(it) },
                        onResetCamera = { cameraTick++ }
                    )
                } else if (tab == 1) {
                    PropsPanel(
                        props = props,
                        cast = cast,
                        selectedId = selectedId,
                        onSpawn = { type ->
                            if (props.size < PropConfig.MAX_PROPS) {
                                val created = PropConfig.spawn(nextId, type)
                                nextId++
                                props = props + created
                                selectedId = created.id
                            }
                        },
                        onSelect = { selectedId = it },
                        onUpdate = { updated ->
                            props = props.map { if (it.id == updated.id) updated else it }
                        },
                        onDelete = { id ->
                            props = props.filter { it.id != id }
                            selectedId = props.lastOrNull()?.id
                        }
                    )
                } else if (tab == 2) {
                    AnimatePanel(
                        anim = anim,
                        onAnim = { anim = it },
                        onReset = { animResetTick++ },
                        cast = cast,
                        selectedCharId = selectedChar.id,
                        onSelectChar = { selectedCharId = it },
                        onActor = { updateMember(selectedChar.copy(actor = it)) },
                        props = props,
                        selectedId = selectedId,
                        onSelect = { selectedId = it },
                        onUpdate = { updated ->
                            props = props.map { if (it.id == updated.id) updated else it }
                        }
                    )
                } else if (tab == 3) {
                    ScenesPanel(
                        shots = shots,
                        cast = cast,
                        selectedId = selectedShot?.id,
                        selectedCharId = selectedChar.id,
                        onSelectChar = { selectedCharId = it },
                        playingIndex = playingIndex,
                        sequencePlaying = seqPlaying,
                        onAdd = {
                            val base = selectedShot ?: shots.lastOrNull()
                            val created = (base ?: Shot(id = 0)).copy(id = nextShotId)
                            nextShotId++
                            shots = shots + created
                            selectedShotId = created.id
                        },
                        onSelect = { selectedShotId = it },
                        onUpdate = { updated ->
                            shots = shots.map { if (it.id == updated.id) updated else it }
                        },
                        onDelete = { id ->
                            shots = shots.filter { it.id != id }
                            selectedShotId = shots.lastOrNull()?.id
                        },
                        onDuplicate = { id ->
                            val index = shots.indexOfFirst { it.id == id }
                            if (index >= 0) {
                                val copy = shots[index].copy(id = nextShotId)
                                nextShotId++
                                shots = shots.take(index + 1) + copy + shots.drop(index + 1)
                                selectedShotId = copy.id
                            }
                        },
                        onMove = { id, delta ->
                            val index = shots.indexOfFirst { it.id == id }
                            val target = index + delta
                            if (index >= 0 && target >= 0 && target < shots.size) {
                                val mutable = shots.toMutableList()
                                val moved = mutable.removeAt(index)
                                mutable.add(target, moved)
                                shots = mutable
                            }
                        },
                        onPlayAll = { sendSequence(shots, false) },
                        onPlayShot = { id ->
                            sendSequence(shots.filter { it.id == id }, false)
                        },
                        onRecordAll = {
                            withStoragePermission { sendSequence(shots, true) }
                        },
                        onStop = { stopSequence() },
                        hasPhoto = backdropData != null,
                        onPickPhoto = { photoPicker.launch("image/*") }
                    )
                } else {
                    ExportPanel(
                        export = export,
                        onExport = { export = it }
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (landscape) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .systemBarsPadding()
        ) {
            preview(
                Modifier
                    .weight(1.3f)
                    .fillMaxHeight()
                    .padding(8.dp)
            )
            recordPanel(
                Modifier
                    .width(104.dp)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp)
            )
            controls(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .systemBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.55f)
                    .padding(vertical = 8.dp)
            ) {
                preview(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                recordPanel(
                    Modifier
                        .width(112.dp)
                        .fillMaxHeight()
                        .padding(end = 12.dp)
                )
            }
            controls(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CharacterControls(
    member: CastMember,
    onMember: (CastMember) -> Unit,
    onResetCamera: () -> Unit
) {
    val config = member.config

    if (member.style.species == Species.HUMAN) {
        SectionTitle("Colors")
        ColorRow("Skin", SkinTones, config.skin) {
            onMember(member.copy(config = config.copy(skin = it)))
        }
    } else {
        SectionTitle("Colors")
    }
    ColorRow("Shirt", ShirtColors, config.shirt) {
        onMember(member.copy(config = config.copy(shirt = it)))
    }
    ColorRow("Pants", PantsColors, config.pants) {
        onMember(member.copy(config = config.copy(pants = it)))
    }

    Spacer(Modifier.height(12.dp))
    StyleControls(member = member, onMember = onMember)

    Spacer(Modifier.height(12.dp))
    SectionTitle("Proportions")
    ProportionSlider("Height", config.height, 0.7f..1.3f) {
        onMember(member.copy(config = config.copy(height = it)))
    }
    ProportionSlider("Head size", config.headSize, 0.7f..1.5f) {
        onMember(member.copy(config = config.copy(headSize = it)))
    }
    ProportionSlider("Body width", config.bodyWidth, 0.7f..1.4f) {
        onMember(member.copy(config = config.copy(bodyWidth = it)))
    }

    Spacer(Modifier.height(12.dp))
    SectionTitle("Place in the scene")
    ValueSlider("Left / right", member.x, -3f..3f, { "%.2f".format(it) }) {
        onMember(member.copy(x = it))
    }
    ValueSlider("Closer / farther", member.z, -3f..3f, { "%.2f".format(it) }) {
        onMember(member.copy(z = it))
    }
    ValueSlider("Turn (0 = face camera)", member.facing, -180f..180f, { it.toInt().toString() + "\u00B0" }) {
        onMember(member.copy(facing = it))
    }

    Spacer(Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = onResetCamera,
            modifier = Modifier.weight(1f)
        ) { Text("Reset camera") }
        OutlinedButton(
            onClick = { onMember(member.copy(config = CharacterConfig(), style = CharacterStyle())) },
            modifier = Modifier.weight(1f)
        ) { Text("Reset looks") }
    }

    Spacer(Modifier.height(8.dp))
    Text(
        text = "Drag to orbit. Pinch to zoom. Use the Wide camera to see everyone.",
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        fontSize = 12.sp
    )
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onBackground,
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(vertical = 6.dp)
    )
}

@Composable
fun ColorRow(
    label: String,
    colors: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 14.sp,
            modifier = Modifier.width(56.dp)
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            colors.forEach { hex ->
                val isSelected = hex.equals(selected, ignoreCase = true)
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(hexToColor(hex))
                        .border(
                            border = if (isSelected) {
                                BorderStroke(3.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                BorderStroke(1.dp, Color(0x44FFFFFF))
                            },
                            shape = CircleShape
                        )
                        .clickable { onSelect(hex) }
                )
            }
        }
    }
}

@Composable
fun ProportionSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    ValueSlider(
        label = label,
        value = value,
        range = range,
        display = { (it * 100).toInt().toString() + "%" },
        onChange = onChange
    )
}

@Composable
fun ValueSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: (Float) -> String,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
            Text(
                text = display(value),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 14.sp
            )
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range
        )
    }
}
