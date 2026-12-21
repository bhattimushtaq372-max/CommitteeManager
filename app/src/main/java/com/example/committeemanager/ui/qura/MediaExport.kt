package com.example.committeemanager.ui.qura

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.committeemanager.R
import java.io.File
import java.io.FileOutputStream

/** Saving pictures/videos to the gallery and sharing them. */
object MediaExport {

    private const val FOLDER = "CommitteeManager"
    private val WHATSAPP_PACKAGES = listOf("com.whatsapp", "com.whatsapp.w4b")

    /** Below Android 10 writing to shared storage needs WRITE_EXTERNAL_STORAGE. */
    fun needsStoragePermission() = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q

    fun saveImage(context: Context, bitmap: Bitmap, name: String) {
        val fileName = "$name.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$FOLDER")
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create image")
            context.contentResolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                ?: error("Could not write image")
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), FOLDER).apply { mkdirs() }
            val file = File(dir, fileName)
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            MediaScannerConnection.scanFile(context, arrayOf(file.path), arrayOf("image/png"), null)
        }
    }

    fun saveVideo(context: Context, source: File, name: String) {
        val fileName = "$name.mp4"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/$FOLDER")
            }
            val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create video")
            context.contentResolver.openOutputStream(uri)?.use { out -> source.inputStream().use { it.copyTo(out) } }
                ?: error("Could not write video")
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), FOLDER).apply { mkdirs() }
            val file = File(dir, fileName)
            source.copyTo(file, overwrite = true)
            MediaScannerConnection.scanFile(context, arrayOf(file.path), arrayOf("video/mp4"), null)
        }
    }

    /** Writes [bitmap] to the app cache so it can be shared through the FileProvider. */
    fun cacheImage(context: Context, bitmap: Bitmap, name: String): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "$name.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file
    }

    /** Shares an image (and text) to WhatsApp when installed, otherwise opens the normal share sheet. */
    fun share(activity: Activity, file: File?, mimeType: String, text: String, preferWhatsApp: Boolean) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            if (file != null) {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", file))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
            }
            putExtra(Intent.EXTRA_TEXT, text)
        }
        if (preferWhatsApp) {
            for (pkg in WHATSAPP_PACKAGES) {
                try {
                    activity.startActivity(Intent(intent).setPackage(pkg))
                    return
                } catch (_: ActivityNotFoundException) {
                    // try the next one, then the chooser
                }
            }
        }
        activity.startActivity(Intent.createChooser(intent, activity.getString(R.string.more_apps)))
    }
}
