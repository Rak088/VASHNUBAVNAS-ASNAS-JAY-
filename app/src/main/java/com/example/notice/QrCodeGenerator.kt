package com.example.notice

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

object QrCodeGenerator {

    fun generateQrBitmap(content: String, sizePx: Int = 240): Bitmap? {
        if (content.isBlank() || sizePx <= 0) return null
        return try {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 1
            )
            val bitMatrix = QRCodeWriter().encode(
                content.trim(),
                BarcodeFormat.QR_CODE,
                sizePx,
                sizePx,
                hints
            )
            val pixels = IntArray(sizePx * sizePx)
            val darkColor = Color.rgb(20, 14, 18)
            val lightColor = Color.WHITE
            for (y in 0 until sizePx) {
                val offset = y * sizePx
                for (x in 0 until sizePx) {
                    pixels[offset + x] = if (bitMatrix[x, y]) darkColor else lightColor
                }
            }
            Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Generates a crisp Google Pay-styled UPI QR barcode using ErrorCorrectionLevel.H (30% recovery)
     * with the centered circular Google Pay emblem so it scans cleanly across Google Pay, Paytm,
     * PhonePe, and all UPI apps without exposing any mobile number text on screen.
     */
    fun generateGpayStyledQrBitmap(content: String, sizePx: Int = 540): Bitmap? {
        if (content.isBlank() || sizePx <= 0) return null
        return try {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
                EncodeHintType.MARGIN to 2
            )
            val bitMatrix = QRCodeWriter().encode(
                content.trim(),
                BarcodeFormat.QR_CODE,
                sizePx,
                sizePx,
                hints
            )
            val pixels = IntArray(sizePx * sizePx)
            val darkColor = Color.BLACK
            val lightColor = Color.WHITE
            for (y in 0 until sizePx) {
                val offset = y * sizePx
                for (x in 0 until sizePx) {
                    pixels[offset + x] = if (bitMatrix[x, y]) darkColor else lightColor
                }
            }
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
            }

            // Draw clean centered circular Google Pay ribbon badge (within safe 19% H-correction zone)
            val canvas = Canvas(bitmap)
            val cx = sizePx / 2f
            val cy = sizePx / 2f
            val badgeRadius = sizePx * 0.115f

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(218, 220, 224)
                style = Paint.Style.STROKE
                strokeWidth = sizePx * 0.006f
            }
            canvas.drawCircle(cx, cy, badgeRadius, bgPaint)
            canvas.drawCircle(cx, cy, badgeRadius, borderPaint)

            // Draw crisp 4-color Google Pay tilted capsule ribbons inside the badge
            val ribbonW = badgeRadius * 0.38f
            val ribbonH = badgeRadius * 0.92f
            val corner = ribbonW / 2f
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

            // Red ribbon (right)
            canvas.save()
            canvas.translate(cx + badgeRadius * 0.24f, cy + badgeRadius * 0.04f)
            canvas.rotate(30f)
            paint.color = Color.rgb(234, 67, 53)
            canvas.drawRoundRect(RectF(-ribbonW / 2f, -ribbonH / 2f, ribbonW / 2f, ribbonH / 2f), corner, corner, paint)
            canvas.restore()

            // Yellow ribbon (bottom-center)
            canvas.save()
            canvas.translate(cx + badgeRadius * 0.04f, cy + badgeRadius * 0.16f)
            canvas.rotate(30f)
            paint.color = Color.rgb(251, 188, 4)
            canvas.drawRoundRect(RectF(-ribbonW / 2f, -ribbonH / 2f, ribbonW / 2f, ribbonH / 2f), corner, corner, paint)
            canvas.restore()

            // Green ribbon (top-center)
            canvas.save()
            canvas.translate(cx - badgeRadius * 0.02f, cy - badgeRadius * 0.12f)
            canvas.rotate(30f)
            paint.color = Color.rgb(52, 168, 83)
            canvas.drawRoundRect(RectF(-ribbonW / 2f, -ribbonH / 2f, ribbonW / 2f, ribbonH / 2f), corner, corner, paint)
            canvas.restore()

            // Blue ribbon (left)
            canvas.save()
            canvas.translate(cx - badgeRadius * 0.24f, cy + badgeRadius * 0.02f)
            canvas.rotate(30f)
            paint.color = Color.rgb(66, 133, 244)
            canvas.drawRoundRect(RectF(-ribbonW / 2f, -ribbonH / 2f, ribbonW / 2f, ribbonH / 2f), corner, corner, paint)
            canvas.restore()

            bitmap
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Decodes a QR barcode payload (such as a Google Pay UPI QR screenshot) from a Bitmap.
     */
    fun decodeQrFromBitmap(source: Bitmap): String? {
        return try {
            val maxDim = 960
            val scaled = if (source.width > maxDim || source.height > maxDim) {
                val ratio = minOf(maxDim.toFloat() / source.width, maxDim.toFloat() / source.height)
                Bitmap.createScaledBitmap(
                    source,
                    (source.width * ratio).toInt().coerceAtLeast(1),
                    (source.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                source
            }
            val width = scaled.width
            val height = scaled.height
            val pixels = IntArray(width * height)
            scaled.getPixels(pixels, 0, width, 0, 0, width, height)
            if (scaled != source) scaled.recycle()

            val luminanceSource = RGBLuminanceSource(width, height, pixels)
            val binaryBitmap = BinaryBitmap(HybridBinarizer(luminanceSource))
            val hints = mapOf(
                DecodeHintType.TRY_HARDER to true,
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE)
            )
            MultiFormatReader().decode(binaryBitmap, hints).text?.trim()
        } catch (_: Exception) {
            null
        }
    }
}
