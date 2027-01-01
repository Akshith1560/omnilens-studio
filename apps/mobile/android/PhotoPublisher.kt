package studio.omnilens.engine

import android.content.*
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Publish a staged JPEG exactly once, including recovery after interruption. */
internal class PhotoPublisher(private val context: Context) : CaptureQueue.Sink {
    private val resolver get() = context.contentResolver

    override fun publish(source: File): String {
        if (Build.VERSION.SDK_INT < 29) {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                ?: throw IOException("Pictures unavailable")
            val temp = File(dir, source.name + ".part")
            temp.outputStream().use {
                Files.copy(source.toPath(), it)
                it.fd.sync()
            }
            val file = File(dir, source.name)
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE)
            return Uri.fromFile(file).toString()
        }

        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val columns = arrayOf("_id", "is_pending", "relative_path")
        val filter = "_display_name=? AND owner_package_name=?"
        val args = arrayOf(source.name, context.packageName)
        val cursor = if (Build.VERSION.SDK_INT >= 30) {
            val query = Bundle().apply {
                putString(ContentResolver.QUERY_ARG_SQL_SELECTION, filter)
                putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, args)
                putInt(MediaStore.QUERY_ARG_MATCH_PENDING, MediaStore.MATCH_INCLUDE)
            }
            resolver.query(collection, columns, query, null)
        } else {
            @Suppress("DEPRECATION")
            resolver.query(MediaStore.setIncludePending(collection), columns, filter, args, null)
        } ?: throw IOException("Cannot check previous save")
        var pending: Uri? = null
        cursor.use { rows ->
            while (rows.moveToNext()) {
                if (rows.getString(2)?.trimEnd('/') != "Pictures/OmniLens") continue
                val uri = ContentUris.withAppendedId(collection, rows.getLong(0))
                if (rows.getInt(1) == 0) {
                    if (CaptureQueue.identical(source, resolver.openInputStream(uri))) return uri.toString()
                    throw IOException("Existing photo differs from staged capture")
                }
                pending = uri
            }
        }
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, source.name)
            put("mime_type", "image/jpeg")
            put("relative_path", "Pictures/OmniLens")
            put("is_pending", 1)
        }
        val uri = pending ?: resolver.insert(collection, values) ?: throw IOException("MediaStore unavailable")
        val output = resolver.openOutputStream(uri, "wt") ?: throw IOException("Cannot open photo")
        output.use { Files.copy(source.toPath(), it) }
        values.clear()
        values.put("is_pending", 0)
        if (resolver.update(uri, values, null, null) != 1) throw IOException("Publish failed")
        return uri.toString()
    }
}
