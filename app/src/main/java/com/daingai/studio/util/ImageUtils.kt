package com.daingai.studio.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

suspend fun loadBitmap(context: Context, src: String): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        when {
            src.startsWith("content://") ->
                context.contentResolver.openInputStream(Uri.parse(src))?.use { BitmapFactory.decodeStream(it) }
            src.startsWith("http://") || src.startsWith("https://") -> {
                val conn = java.net.URL(src).openConnection()
                conn.connectTimeout = 15000
                conn.readTimeout = 20000
                conn.getInputStream().use { BitmapFactory.decodeStream(it) }
            }
            src.startsWith("data:image") -> {
                val bytes = Base64.decode(src.substringAfter(","), Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
            else -> BitmapFactory.decodeFile(src)
        }
    }.getOrNull()
}

suspend fun saveBitmap(context: Context, bitmap: Bitmap, prefix: String = "image"): String =
    withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "images").apply { mkdirs() }
        val file = File(dir, "${prefix}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        file.absolutePath
    }
