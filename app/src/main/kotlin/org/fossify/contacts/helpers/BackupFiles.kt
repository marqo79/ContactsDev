package org.fossify.contacts.helpers

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun backupTimestamp(): String =
    SimpleDateFormat("yyyy-MM-dd_HH-mm-ss-SSS", Locale.ROOT).format(Date())

// Each app can export independently, using the same public Downloads folder.
@Suppress("DEPRECATION")
internal fun Context.writeBackup(
    filename: String,
    mimeType: String,
    write: (OutputStream) -> Boolean,
): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        val folder = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Fossify")
        check(folder.isDirectory || folder.mkdirs() || folder.isDirectory)
        val file = File(folder, filename)
        check(file.createNewFile()) { "A backup with this name already exists" }
        var saved = false
        try {
            saved = file.outputStream().use(write)
            return saved
        } finally {
            if (!saved) file.delete()
        }
    }

    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
        put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
        put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Fossify")
        put(MediaStore.MediaColumns.IS_PENDING, 1)
    }
    val resolver = contentResolver
    val uri = checkNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values))
    var saved = false
    try {
        if (!checkNotNull(resolver.openOutputStream(uri)).use(write)) return false

        val published = ContentValues().apply {
            put(MediaStore.MediaColumns.IS_PENDING, 0)
        }
        check(resolver.update(uri, published, null, null) == 1)
        saved = true
        return true
    } finally {
        if (!saved) resolver.delete(uri, null, null)
    }
}
