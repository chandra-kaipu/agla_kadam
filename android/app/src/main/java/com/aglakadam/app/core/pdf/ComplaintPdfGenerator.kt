package com.aglakadam.app.core.pdf

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.File
import java.io.FileOutputStream

/**
 * Generates clean A4 PDF files in app-private filesDir/pdfs/ using Android's
 * native StaticLayout so Telugu, Hindi (Devanagari), and English scripts render reliably.
 */
object ComplaintPdfGenerator {

    fun generateComplaintPdf(
        context: Context,
        title: String,
        bodyText: String,
        disclaimerText: String
    ): File {
        val pdfDir = File(context.filesDir, "pdfs").apply { mkdirs() }
        val outFile = File(pdfDir, "complaint_draft_${System.currentTimeMillis()}.pdf")

        val doc = PdfDocument()
        val pageWidth = 595 // A4 @ 72dpi
        val pageHeight = 842
        val margin = 48
        val contentWidth = pageWidth - margin * 2

        val titlePaint = TextPaint().apply {
            color = Color.BLACK
            textSize = 18f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = TextPaint().apply {
            color = Color.BLACK
            textSize = 13.5f
            isAntiAlias = true
        }
        val footerPaint = TextPaint().apply {
            color = Color.DKGRAY
            textSize = 10f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }

        val fullLayout = StaticLayout.Builder
            .obtain(bodyText, 0, bodyText.length, bodyPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.15f)
            .build()

        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        canvas.drawText(title, margin.toFloat(), 58f, titlePaint)
        canvas.drawLine(margin.toFloat(), 70f, (pageWidth - margin).toFloat(), 70f, linePaint)

        canvas.save()
        canvas.translate(margin.toFloat(), 92f)
        fullLayout.draw(canvas)
        canvas.restore()

        canvas.drawLine(margin.toFloat(), (pageHeight - 58).toFloat(), (pageWidth - margin).toFloat(), (pageHeight - 58).toFloat(), linePaint)
        val footerLayout = StaticLayout.Builder
            .obtain(disclaimerText, 0, disclaimerText.length, footerPaint, contentWidth)
            .build()
        canvas.save()
        canvas.translate(margin.toFloat(), (pageHeight - 48).toFloat())
        footerLayout.draw(canvas)
        canvas.restore()

        doc.finishPage(page)
        FileOutputStream(outFile).use { stream ->
            doc.writeTo(stream)
        }
        doc.close()
        return outFile
    }

    fun clearAllPdfs(context: Context) {
        File(context.filesDir, "pdfs").deleteRecursively()
    }
}
