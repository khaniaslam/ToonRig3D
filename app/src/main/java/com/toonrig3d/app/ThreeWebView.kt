package com.toonrig3d.app

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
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
    cast: List<CastMember>,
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
    export: ExportConfig,
    backdropData: String?,
    onWebError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val readyState = remember { mutableStateOf(false) }
    val latestRecState = rememberUpdatedState(onRecState)
    val latestSeqState = rememberUpdatedState(onSeqState)
    val latestWebError = rememberUpdatedState(onWebError)
    val saver = remember { VideoSaver(context.applicationContext) }

    val webView = remember {
        WebView(context).apply {
            setBackgroundColor(0xFF12151C.toInt())
            overScrollMode = android.view.View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false

            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.builtInZoomControls = false
            settings.setSupportZoom(false)

            // Lets you inspect the 3D view from a computer with chrome://inspect.
            WebView.setWebContentsDebuggingEnabled(true)

            webViewClient = object : WebViewClient() {
                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    if (request != null && request.isForMainFrame) {
                        latestWebError.value("Could not load the 3D view: " + error?.description)
                    }
                }
            }

            // Shows JavaScript errors on screen so a blank view can be diagnosed.
            webChromeClient = object : WebChromeClient() {
                override fun onConsoleMessage(message: ConsoleMessage?): Boolean {
                    if (message != null && message.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                        latestWebError.value(
                            "3D view error: " + message.message() +
                                " (line " + message.lineNumber().toString() + ")"
                        )
                    }
                    return true
                }
            }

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

    // Characters: looks, place, action, emotion and who they look at.
    LaunchedEffect(readyState.value, cast) {
        if (readyState.value) {
            webView.evaluateJavascript(
                "ToonRig.setCast(" + cast.toCastJson() + "); " +
                    "ToonRig.setActors(" + cast.toActorsJson() + ");",
                null
            )
        }
    }

    // Props (and the highlighted one).
    LaunchedEffect(readyState.value, props, selectedPropId) {
        if (readyState.value) {
            val selected = selectedPropId ?: -1
            webView.evaluateJavascript(
                "ToonRig.setProps(" + props.toJsonArray() + ", " + selected + ");",
                null
            )
        }
    }

    // Playback speed and play / pause.
    LaunchedEffect(readyState.value, anim) {
        if (readyState.value) {
            webView.evaluateJavascript("ToonRig.setAnimation(" + anim.toJson() + ");", null)
        }
    }

    LaunchedEffect(readyState.value, animResetTick) {
        if (readyState.value && animResetTick > 0) {
            webView.evaluateJavascript("ToonRig.resetAnimation();", null)
        }
    }

    LaunchedEffect(readyState.value, cameraResetTick) {
        if (readyState.value && cameraResetTick > 0) {
            webView.evaluateJavascript("ToonRig.resetCamera();", null)
        }
    }

    LaunchedEffect(readyState.value, cameraCommand) {
        val command = cameraCommand
        if (readyState.value && command != null) {
            webView.evaluateJavascript(
                "ToonRig.setCameraPreset('" + command.preset.js + "', " + command.smooth + ");",
                null
            )
        }
    }

    LaunchedEffect(readyState.value, recordRequested) {
        if (readyState.value) {
            val call = if (recordRequested) "ToonRig.startRecording();" else "ToonRig.stopRecording();"
            webView.evaluateJavascript(call, null)
        }
    }

    LaunchedEffect(readyState.value, environmentName) {
        if (readyState.value) {
            webView.evaluateJavascript("ToonRig.setEnvironment('" + environmentName + "');", null)
        }
    }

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

    // Video size, frame rate and bitrate used when recording.
    LaunchedEffect(readyState.value, export) {
        if (readyState.value) {
            webView.evaluateJavascript("ToonRig.setExport(" + export.toJson() + ");", null)
        }
    }

    // Background photo picked from the gallery.
    LaunchedEffect(readyState.value, backdropData) {
        val data = backdropData
        if (readyState.value && data != null) {
            webView.evaluateJavascript("ToonRig.setBackdrop('" + data + "');", null)
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            FrameLayout(ctx).apply {
                (webView.parent as? ViewGroup)?.removeView(webView)
                addView(
                    webView,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
            }
        }
    )
}
