package com.aglakadam.app.core.scanning

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint

/**
 * Generates clean offline practice forms on-device so elderly users (and QA testers)
 * can test scanning, zoom, multi-page capture, and privacy checks without paper.
 */
object SampleBlankFormGenerator {

    fun createPracticeBlankBankSlip(pageNumber: Int = 1): Bitmap {
        val width = 1080
        val height = 1480
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(252, 250, 245))

        val borderPaint = Paint().apply {
            color = Color.DKGRAY
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val titlePaint = Paint().apply {
            color = Color.BLACK
            textSize = 42f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val labelPaint = Paint().apply {
            color = Color.BLACK
            textSize = 30f
            isAntiAlias = true
        }

        canvas.drawRect(50f, 50f, width - 50f, height - 50f, borderPaint)
        canvas.drawText("SAMPLE BANK DEPOSIT SLIP (PAGE $pageNumber)", 90f, 130f, titlePaint)
        canvas.drawLine(80f, 165f, width - 80f, 165f, borderPaint)

        val fields = if (pageNumber == 1) {
            listOf(
                "1. DATE (DD/MM/YYYY)",
                "2. BANK BRANCH NAME",
                "3. ACCOUNT HOLDER FULL NAME",
                "4. ACCOUNT NUMBER (LEAVE BLANK ON PAPER DEMO)",
                "5. AMOUNT IN RUPEES (₹)",
                "6. AMOUNT IN WORDS",
                "7. DEPOSITOR SIGNATURE"
            )
        } else {
            listOf(
                "8. CASH DENOMINATION (₹500 x ___)",
                "9. PAN NUMBER (IF ₹50,000 OR MORE)",
                "10. MOBILE NUMBER"
            )
        }

        var y = 240f
        for (field in fields) {
            canvas.drawText(field, 90f, y, labelPaint)
            canvas.drawRect(90f, y + 20f, width - 90f, y + 100f, borderPaint)
            y += 165f
        }

        return bitmap
    }

    fun createSampleFilledRejectionTestSheet(): Bitmap {
        val bitmap = createPracticeBlankBankSlip(pageNumber = 1)
        val canvas = Canvas(bitmap)
        val bluePenPaint = Paint().apply {
            color = Color.rgb(22, 62, 195)
            textSize = 38f
            isAntiAlias = true
        }
        canvas.drawText("10/12/2026", 120f, 315f, bluePenPaint)
        canvas.drawText("MADHAPUR HYDERABAD", 120f, 480f, bluePenPaint)
        canvas.drawText("RAMESH KUMAR RAO", 120f, 645f, bluePenPaint)
        canvas.drawText("987654321012", 120f, 810f, bluePenPaint)
        canvas.drawText("2345 6789 0123", 120f, 975f, bluePenPaint)
        return bitmap
    }
}
