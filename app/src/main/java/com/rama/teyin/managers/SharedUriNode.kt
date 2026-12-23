package com.rama.teyin.managers

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.InputStream
import java.io.OutputStream

class SharedUriNode(
    context: Context,
    override val uri: Uri
) : FsNode {
    private val resolver = context.applicationContext.contentResolver

    private data class Metadata(val name: String, val size: Long)

    private val metadata: Metadata by lazy { readMetadata() }

    override val name: String get() = metadata.name
    override val path: String = uri.toString()
    override val isDirectory: Boolean = false
    override val size: Long get() = metadata.size
    override val lastModified: Long = 0L
    override val file: File? = null

    override fun listChildren(query: String, showHidden: Boolean): List<FsNode> = emptyList()
    override fun createFolder(name: String): FsNode? = null
    override fun createFile(name: String, mimeType: String): FsNode? = null
    override fun delete(): Boolean = false
    override fun rename(newName: String): FsNode? = null

    override fun openInputStream(): InputStream? {
        return try {
            resolver.openInputStream(uri)
        } catch (_: Exception) {
            null
        }
    }

    override fun openOutputStream(mode: String): OutputStream? = null

    private fun readMetadata(): Metadata {
        var displayName: String? = null
        var size = 0L
        try {
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1 && !cursor.isNull(nameIndex)) {
                        displayName = cursor.getString(nameIndex)
                    }
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIndex != -1 && !cursor.isNull(sizeIndex)) {
                        size = cursor.getLong(sizeIndex).coerceAtLeast(0L)
                    }
                }
            }
        } catch (_: Exception) {
        }

        val fallback = uri.lastPathSegment
            ?.substringAfterLast('/')
            ?.substringAfterLast('\\')
        val cleaned = (displayName ?: fallback)
            ?.substringAfterLast('/')
            ?.substringAfterLast('\\')
            ?.replace("\u0000", "")
            ?.trim()
            ?.takeIf { it.isNotEmpty() && it != "." && it != ".." }

        return Metadata(cleaned ?: "shared_file", size)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SharedUriNode) return false
        return uri == other.uri
    }

    override fun hashCode(): Int = uri.hashCode()

    override fun toString(): String = "SharedUriNode(uri=$uri)"
}
