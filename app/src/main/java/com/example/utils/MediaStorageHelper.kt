package com.example.utils

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object MediaStorageHelper {
    fun copyUriToInternalMedia(context: Context, uri: Uri, prefix: String = "img"): String? {
        return runCatching {
            val dir = File(context.filesDir, "media").apply { mkdirs() }
            val dest = File(dir, "${prefix}_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            }
            dest.absolutePath
        }.getOrNull()
    }
}
