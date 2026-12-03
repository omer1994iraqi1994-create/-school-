package com.example.utils

import android.content.Context
import java.io.File
import java.io.FileOutputStream

object CsvExcelExporter {
    fun exportCsv(
        context: Context,
        fileName: String,
        headers: List<String>,
        rows: List<List<String>>
    ): Result<File> = runCatching {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val file = File(dir, "$fileName.csv")
        FileOutputStream(file).use { out ->
            // UTF-8 BOM so Microsoft Excel displays Arabic text properly
            out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            val builder = StringBuilder()
            builder.append(headers.joinToString(",") { escapeCsv(it) }).append("\r\n")
            rows.forEach { row ->
                builder.append(row.joinToString(",") { escapeCsv(it) }).append("\r\n")
            }
            out.write(builder.toString().toByteArray(Charsets.UTF_8))
        }
        file
    }

    private fun escapeCsv(value: String): String {
        val cleaned = value.replace("\"", "\"\"")
        return "\"$cleaned\""
    }
}
