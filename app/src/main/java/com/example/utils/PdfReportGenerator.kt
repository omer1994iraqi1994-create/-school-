package com.example.utils

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object PdfReportGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    data class PdfSection(
        val heading: String,
        val lines: List<String>
    )

    fun generateArabicReportPdf(
        context: Context,
        fileName: String,
        schoolName: String,
        reportTitle: String,
        subtitle: String,
        sections: List<PdfSection>
    ): Result<File> = runCatching {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val file = File(dir, "$fileName.pdf")
        val document = PdfDocument()

        val headerBgPaint = Paint().apply { color = Color.parseColor("#0F3D3E") }
        val accentPaint = Paint().apply { color = Color.parseColor("#D4A337") }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#CFD8DC")
            strokeWidth = 1f
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E0F2F1")
            textSize = 12f
        }
        val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F3D3E")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#212121")
            textSize = 11.5f
        }

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        fun drawPageHeader(c: Canvas) {
            c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 88f, headerBgPaint)
            c.drawRect(0f, 84f, PAGE_WIDTH.toFloat(), 88f, accentPaint)
            drawRtlText(c, schoolName, titlePaint, MARGIN, 14f, (PAGE_WIDTH - MARGIN * 2).toInt())
            drawRtlText(c, "$reportTitle — $subtitle", subPaint, MARGIN, 44f, (PAGE_WIDTH - MARGIN * 2).toInt())
        }

        drawPageHeader(canvas)
        var cursorY = 108f
        val contentWidth = (PAGE_WIDTH - MARGIN * 2).toInt()

        sections.forEach { section ->
            if (cursorY > PAGE_HEIGHT - 90f) {
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                drawPageHeader(canvas)
                cursorY = 108f
            }
            val headHeight = drawRtlText(canvas, section.heading, headingPaint, MARGIN, cursorY, contentWidth)
            cursorY += headHeight + 4f
            canvas.drawLine(MARGIN, cursorY, PAGE_WIDTH - MARGIN, cursorY, dividerPaint)
            cursorY += 8f

            section.lines.forEach { line ->
                val layout = buildRtlLayout(line, bodyPaint, contentWidth)
                if (cursorY + layout.height > PAGE_HEIGHT - 44f) {
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    drawPageHeader(canvas)
                    cursorY = 108f
                }
                canvas.save()
                canvas.translate(MARGIN, cursorY)
                layout.draw(canvas)
                canvas.restore()
                cursorY += layout.height + 6f
            }
            cursorY += 10f
        }

        document.finishPage(page)
        FileOutputStream(file).use { out -> document.writeTo(out) }
        document.close()
        file
    }

    private fun buildRtlLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
            .setIncludePad(true)
            .setLineSpacing(2f, 1.15f)
            .build()
    }

    private fun drawRtlText(canvas: Canvas, text: String, paint: TextPaint, x: Float, y: Float, width: Int): Float {
        val layout = buildRtlLayout(text, paint, width)
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun openFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "فتح الملف"))
        }.onFailure {
            shareFile(context, file, mimeType, "مشاركة أو طباعة الملف")
        }
    }
}
