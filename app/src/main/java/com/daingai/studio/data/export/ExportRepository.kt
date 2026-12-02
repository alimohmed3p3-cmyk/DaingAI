package com.daingai.studio.data.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ExportRepository(private val context: Context) {

    suspend fun saveToGallery(bitmap: Bitmap, name: String, format: ExportFormat, quality: Int = 95): Result<android.net.Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val filename = "$name.${format.ext}"
            val mime = format.mime
            val resolver = context.contentResolver
            val collection = if (Build.VERSION.SDK_INT >= 29) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                if (Build.VERSION.SDK_INT >= 29) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/DaingAI")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(collection, values) ?: error("Failed to create media entry")
            resolver.openOutputStream(uri)?.use { out ->
                when (format) {
                    ExportFormat.PNG -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    ExportFormat.JPG -> bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(1, 100), out)
                }
            } ?: error("Failed to open output stream")
            if (Build.VERSION.SDK_INT >= 29) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        }
    }

    suspend fun savePdf(bitmap: Bitmap, name: String): Result<android.net.Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val pdf = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, 1).create()
            val page = pdf.startPage(pageInfo)
            page.canvas.drawBitmap(bitmap, 0f, 0f, null)
            pdf.finishPage(page)
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "$name.pdf")
            FileOutputStream(file).use { pdf.writeTo(it) }
            pdf.close()
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    suspend fun createShareUri(bitmap: Bitmap, name: String, format: ExportFormat, quality: Int = 95): Result<android.net.Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "$name.${format.ext}")
            FileOutputStream(file).use { out ->
                when (format) {
                    ExportFormat.PNG -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    ExportFormat.JPG -> bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(1, 100), out)
                }
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }
}

enum class ExportFormat(val ext: String, val mime: String) {
    PNG("png", "image/png"),
    JPG("jpg", "image/jpeg")
}
