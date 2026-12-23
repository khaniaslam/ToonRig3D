package com.toonrig3d.app

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

/**
 * Writes a video that arrives in chunks into the public Movies/ToonRig3D folder.
 *
 * - Android 10+ (API 29+): MediaStore, no storage permission needed.
 * - Android 8-9 (API 26-28): direct file write, needs WRITE_EXTERNAL_STORAGE.
 */
class VideoSaver(private val context: Context) {

    private var stream: OutputStream? = null
    private var uri: Uri? = null
    private var file: File? = null
    private var mime: String = "video/mp4"
    private var displayName: String = ""

    @Synchronized
    @Suppress("DEPRECATION")
    fun begin(name: String, mimeType: String): Boolean {
        abort()
        mime = mimeType
        displayName = name
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, name)
                    put(MediaStore.Video.Media.MIME_TYPE, mimeType)
                    put(
                        MediaStore.Video.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_MOVIES + "/" + FOLDER
                    )
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val created = context.contentResolver.insert(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    values
                )
                if (created == null) {
                    return false
                }
                uri = created
                stream = context.contentResolver.openOutputStream(created)
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                    FOLDER
                )
                if (!dir.exists() && !dir.mkdirs()) {
                    return false
                }
                val target = File(dir, name)
                file = target
                stream = FileOutputStream(target)
            }
            if (stream == null) {
                abort()
                return false
            }
            return true
        } catch (e: Exception) {
            abort()
            return false
        }
    }

    @Synchronized
    fun write(bytes: ByteArray): Boolean {
        val out = stream ?: return false
        return try {
            out.write(bytes)
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Closes the file, makes it visible in the gallery and returns a readable location. */
    @Synchronized
    fun finish(): String {
        val location = "Movies/" + FOLDER + "/" + displayName
        try {
            stream?.flush()
            stream?.close()
        } catch (e: Exception) {
            // ignore close errors, the data is already written
        }
        stream = null

        try {
            val savedUri = uri
            val savedFile = file
            if (savedUri != null) {
                val done = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                context.contentResolver.update(savedUri, done, null, null)
            } else if (savedFile != null) {
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(savedFile.absolutePath),
                    arrayOf(mime),
                    null
                )
            }
        } catch (e: Exception) {
            // the file exists even if the gallery refresh failed
        }

        uri = null
        file = null
        return location
    }

    /** Throws away a half-written video. Safe to call at any time. */
    @Synchronized
    fun abort() {
        try {
            stream?.close()
        } catch (e: Exception) {
            // ignore
        }
        stream = null

        try {
            val pendingUri = uri
            val pendingFile = file
            if (pendingUri != null) {
                context.contentResolver.delete(pendingUri, null, null)
            } else if (pendingFile != null) {
                pendingFile.delete()
            }
        } catch (e: Exception) {
            // ignore
        }
        uri = null
        file = null
    }

    companion object {
        const val FOLDER = "ToonRig3D"
    }
}
