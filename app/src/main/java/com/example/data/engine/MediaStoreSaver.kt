package com.example.data.engine

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.model.DeviceStorageStats
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object MediaStoreSaver {

    const val DOWNLOAD_SUBFOLDER = "ڤیدیۆ داونلۆد"

    data class SavedMediaLocation(
        val filePath: String,
        val contentUri: String,
        val finalFileName: String,
        val sizeBytes: Long
    )

    fun saveToPublicDownloads(
        context: Context,
        sourceFile: File,
        desiredBaseName: String,
        extension: String,
        isAudio: Boolean
    ): SavedMediaLocation {
        val safeBase = Formatters.sanitizeFileName(desiredBaseName)
        val ext = extension.lowercase().trimStart('.')
        val uniqueName = resolveUniqueFileName(context, safeBase, ext)
        val mimeType = when (ext) {
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "webm" -> if (isAudio) "audio/webm" else "video/webm"
            else -> if (isAudio) "audio/mp4" else "video/mp4"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/$DOWNLOAD_SUBFOLDER"
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, uniqueName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val insertedUri = resolver.insert(collection, values)
                ?: return fallbackInternalSave(context, sourceFile, uniqueName)

            try {
                resolver.openOutputStream(insertedUri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out)
                    }
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(insertedUri, values, null, null)

                val publicPath = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "$DOWNLOAD_SUBFOLDER/$uniqueName"
                ).absolutePath

                // Index in Gallery/MediaStore cleanly
                try {
                    MediaScannerConnection.scanFile(
                        context,
                        arrayOf(publicPath),
                        arrayOf(mimeType),
                        null
                    )
                } catch (_: Exception) {
                }

                val size = sourceFile.length()
                sourceFile.delete()
                return SavedMediaLocation(
                    filePath = publicPath,
                    contentUri = insertedUri.toString(),
                    finalFileName = uniqueName,
                    sizeBytes = size
                )
            } catch (_: Exception) {
                try {
                    resolver.delete(insertedUri, null, null)
                } catch (_: Exception) {
                }
                return fallbackInternalSave(context, sourceFile, uniqueName)
            }
        } else {
            return try {
                val targetDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    DOWNLOAD_SUBFOLDER
                )
                if (!targetDir.exists()) targetDir.mkdirs()
                val destFile = File(targetDir, uniqueName)
                FileInputStream(sourceFile).use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(destFile.absolutePath),
                    arrayOf(mimeType),
                    null
                )
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    destFile
                )
                sourceFile.delete()
                SavedMediaLocation(
                    filePath = destFile.absolutePath,
                    contentUri = uri.toString(),
                    finalFileName = uniqueName,
                    sizeBytes = destFile.length()
                )
            } catch (_: Exception) {
                fallbackInternalSave(context, sourceFile, uniqueName)
            }
        }
    }

    private fun resolveUniqueFileName(context: Context, safeBase: String, ext: String): String {
        val candidateBase = safeBase.take(60).ifBlank { "video_download" }
        var attempt = "$candidateBase.$ext"
        var index = 2
        while (fileNameExists(context, attempt) && index <= 99) {
            val suffix = " ($index)"
            val trimmedBase = candidateBase.take((60 - suffix.length).coerceAtLeast(1)).trim()
            attempt = "$trimmedBase$suffix.$ext"
            index++
        }
        return attempt
    }

    private fun fileNameExists(context: Context, fileName: String): Boolean {
        try {
            val publicFile = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "$DOWNLOAD_SUBFOLDER/$fileName"
            )
            if (publicFile.exists()) return true
        } catch (_: Exception) {
        }
        try {
            val internalFile = File(File(context.filesDir, "downloads"), fileName)
            if (internalFile.exists()) return true
        } catch (_: Exception) {
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/$DOWNLOAD_SUBFOLDER/"
                context.contentResolver.query(
                    collection,
                    arrayOf(MediaStore.Downloads._ID),
                    "${MediaStore.Downloads.DISPLAY_NAME} = ? AND ${MediaStore.Downloads.RELATIVE_PATH} = ?",
                    arrayOf(fileName, relativePath),
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) return true
                }
            } catch (_: Exception) {
            }
        }
        return false
    }

    private fun fallbackInternalSave(
        context: Context,
        sourceFile: File,
        uniqueName: String
    ): SavedMediaLocation {
        val dir = File(context.filesDir, "downloads").apply { if (!exists()) mkdirs() }
        val destFile = File(dir, uniqueName)
        try {
            sourceFile.copyTo(destFile, overwrite = true)
            sourceFile.delete()
        } catch (_: Exception) {
            return SavedMediaLocation(
                filePath = sourceFile.absolutePath,
                contentUri = Uri.fromFile(sourceFile).toString(),
                finalFileName = uniqueName,
                sizeBytes = sourceFile.length()
            )
        }
        val uri = try {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", destFile)
        } catch (_: Exception) {
            Uri.fromFile(destFile)
        }
        return SavedMediaLocation(
            filePath = destFile.absolutePath,
            contentUri = uri.toString(),
            finalFileName = uniqueName,
            sizeBytes = destFile.length()
        )
    }

    fun deleteMedia(context: Context, contentUriString: String, filePath: String) {
        try {
            if (contentUriString.startsWith("content://")) {
                context.contentResolver.delete(Uri.parse(contentUriString), null, null)
            }
        } catch (_: Exception) {
        }
        try {
            val file = File(filePath)
            if (file.exists()) file.delete()
        } catch (_: Exception) {
        }
    }

    fun getDeviceStorageStats(): DeviceStorageStats {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.blockCountLong * stat.blockSizeLong
            val available = stat.availableBlocksLong * stat.blockSizeLong
            val used = (total - available).coerceAtLeast(0L)
            DeviceStorageStats(
                totalDeviceBytes = total.coerceAtLeast(1L),
                usedDeviceBytes = used,
                availableDeviceBytes = available
            )
        } catch (_: Exception) {
            DeviceStorageStats(
                totalDeviceBytes = 32L * 1024L * 1024L * 1024L,
                usedDeviceBytes = 0L,
                availableDeviceBytes = 32L * 1024L * 1024L * 1024L
            )
        }
    }
}
