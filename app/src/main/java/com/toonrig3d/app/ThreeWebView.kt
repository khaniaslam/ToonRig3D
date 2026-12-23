package com.toonrig3d.app

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Bridge object exposed to JavaScript as `AndroidBridge`.
 * Compose callbacks hop to the main thread; file writes stay on the JS thread.
 */
class ToonBridge(
    private val saver: VideoSaver,
    private val readyCallback: () -> Unit,
    private val recStateCallback: (String, String) -> Unit,
    private val seqStateCallback: (String, Int) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onReady() {
        mainHandler.post { readyCallback() }
    }

    @JavascriptInterface
    fun onRecState(state: String, message: String) {
        mainHandler.post { recStateCallback(state, message) }
    }

    @JavascriptInterface
    fun onSeqState(state: String, index: Int) {
        mainHandler.post { seqStateCallback(state, index) }
    }

    @JavascriptInterface
    fun recBegin(name: String, mime: String): Boolean = saver.begin(name, mime)

    @JavascriptInterface
    fun recChunk(base64: String): Boolean {
        return try {
            saver.write(Base64.decode(base64, Base64.DEFAULT))
        } catch (e: Exception) {
            false
        }
    }

    @JavascriptInterface
    fun recEnd(): String = saver.finish()

    @JavascriptInterface
    fun recAbort() {
        saver.abort()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ThreeWebView(
    config: CharacterConfig,
    props: List<PropConfig>,
    selectedPropId: Int?,
    anim: AnimConfig,
    animResetTick: Int,
    cameraResetTick: Int,
    cameraCommand: CameraCommand?,
    recordRequested: Boolean,
    onRecState: (String, String) -> Unit,
    environmentName: String,
    sequenceCommand: SequenceCommand?,
    onSeqState: (String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val readyState = remember { mutableStateOf(false) }
    val latestRecState = rememberUpdatedState(onRecState)
    val latestSeqState = rememberUpdatedState(onSeqState)
    val saver = remember { VideoSaver(context.applicationContext) }

    val webView = remember {
        WebView(context).apply {
            setBackgroundColor(0xFF12151C.toInt())
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false

            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.builtInZoomControls = false
            settings.setSupportZoom(false)

            webChromeClient = WebChromeClient()
            addJavascriptInterface(
                ToonBridge(
                    saver = saver,
                    readyCallback = { readyState.value = true },
                    recStateCallback = { state, message ->
                        latestRecState.value(state, message)
                    },
                    seqStateCallback = { state, index ->
                        latestSeqState.value(state, index)
                    }
                ),
                "AndroidBridge"
            )
            loadUrl("file:///android_asset/web/index.html")
        }
    }

    DisposableEffect(webView) {
        onDispose {
            saver.abort()
            webView.removeJavascriptInterface("AndroidBridge")
            webView.destroy()
        }
    }

    // Push the character config whenever it changes (and once the page is ready).
    LaunchedEffect(readyState.value, config) {
        if (readyState.value) {
            webView.evaluateJavascript("ToonRig.setConfig(" + config.toJson() + ");", null)
        }
    }

    // Sync props (and the highlighted one) with the scene.
    LaunchedEffect(readyState.value, props, selectedPropId) {
        if (readyState.value) {
            val selected = selectedPropId ?: -1
            webView.evaluateJavascript(
                "ToonRig.setProps(" + props.toJsonArray() + ", " + selected + ");",
                null
            )
        }
    }

    // Push animation settings (type, speed, play/pause).
    LaunchedEffect(readyState.value, anim) {
        if (readyState.value) {
            webView.evaluateJavascript("ToonRig.setAnimation(" + anim.toJson() + ");", null)
        }
    }

    // Rewind the animation (and spin angles) to the start.
    LaunchedEffect(readyState.value, animResetTick) {
        if (readyState.value && animResetTick > 0) {
            webView.evaluateJavascript("ToonRig.resetAnimation();", null)
        }
    }

    // Reset the orbit camera on request.
    LaunchedEffect(readyState.value, cameraResetTick) {
        if (readyState.value && cameraResetTick > 0) {
            webView.evaluateJavascript("ToonRig.resetCamera();", null)
        }
    }

    // Jump (or glide) to a preset camera angle.
    LaunchedEffect(readyState.value, cameraCommand) {
        val command = cameraCommand
        if (readyState.value && command != null) {
            webView.evaluateJavascript(
                "ToonRig.setCameraPreset('" + command.preset.js + "', " + command.smooth + ");",
                null
            )
        }
    }

    // Start or stop recording the 3D view.
    LaunchedEffect(readyState.value, recordRequested) {
        if (readyState.value) {
            val call = if (recordRequested) "ToonRig.startRecording();" else "ToonRig.stopRecording();"
            webView.evaluateJavascript(call, null)
        }
    }

    // Environment shown in the preview when no sequence is playing.
    LaunchedEffect(readyState.value, environmentName) {
        if (readyState.value) {
            webView.evaluateJavascript("ToonRig.setEnvironment('" + environmentName + "');", null)
        }
    }

    // Play (and optionally record) a sequence of shots, or stop it.
    LaunchedEffect(readyState.value, sequenceCommand) {
        val command = sequenceCommand
        if (readyState.value && command != null) {
            val call = if (command.play) {
                "ToonRig.playSequence(" + command.shotsJson + ", " + command.record + ");"
            } else {
                "ToonRig.stopSequence();"
            }
            webView.evaluateJavascript(call, null)
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { webView }
    )
}
