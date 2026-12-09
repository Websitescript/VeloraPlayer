package com.velora.player

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns

data class Video(
    val id: Long,
    val uri: Uri,
    val title: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAdded: Long,
    val folderPath: String = "",
    val isUrl: Boolean = false,
    val isAudio: Boolean = false,
)

data class Folder(val path: String, val name: String, val items: List<Video>)

/** Hands the playlist from the home screen to the player. */
object Queue {
    var items: List<Video> = emptyList()
    var index: Int = 0
}

object Library {
    fun load(ctx: Context): List<Video> {
        val out = ArrayList<Video>()
        val base = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val proj = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            "duration",
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_ADDED,
            "_data",
        )
        try {
            ctx.contentResolver.query(base, proj, null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    out += Video(
                        id = id,
                        uri = ContentUris.withAppendedId(base, id),
                        title = c.getString(1).orEmpty().substringBeforeLast('.'),
                        durationMs = c.getLong(2),
                        sizeBytes = c.getLong(3),
                        dateAdded = c.getLong(4),
                        folderPath = c.getString(5).orEmpty().substringBeforeLast('/', ""),
                    )
                }
            }
        } catch (_: Exception) {
        }
        return out
    }
}

fun displayName(ctx: Context, uri: Uri): String {
    var n: String? = null
    if (uri.scheme == "content") {
        try {
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) n = it.getString(0)
            }
        } catch (_: Exception) {
        }
    }
    val raw = n ?: uri.lastPathSegment ?: "Video"
    return raw.substringAfterLast('/').substringBeforeLast('.')
}

fun isAudioExt(s: String): Boolean {
    val p = s.substringBefore('?').lowercase()
    return listOf("mp3", "m4a", "aac", "flac", "wav", "ogg", "opus", "wma", "amr", "mka").any { p.endsWith(".$it") }
}

fun fmt(ms: Long): String {
    val s = ms.coerceAtLeast(0L) / 1000
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
}

fun humanSize(b: Long): String = when {
    b >= (1L shl 30) -> "%.1f GB".format(b / (1L shl 30).toDouble())
    b >= (1L shl 20) -> "${b shr 20} MB"
    else -> "${b shr 10} KB"
}
