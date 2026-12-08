package com.example.notice

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets

/**
 * Generates a standards-compliant PDF 1.4 document embedding the high-resolution newspaper notice
 * JPEG at A4 width (595pt) with proportional height so no content is ever clipped or distorted.
 */
object NoticePdfWriter {

    fun writeBitmapPdf(bitmap: Bitmap, outputStream: OutputStream) {
        val jpegStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 92, jpegStream)
        val jpegBytes = jpegStream.toByteArray()

        val imgW = bitmap.width
        val imgH = bitmap.height

        // A4 width in PDF points (595pt), generous 24pt page margin
        val pageW = 595
        val margin = 24
        val drawW = pageW - margin * 2
        val drawH = ((imgH.toDouble() / imgW.toDouble()) * drawW).toInt().coerceAtLeast(100)
        val pageH = (drawH + margin * 2).coerceAtLeast(842)
        val drawY = pageH - margin - drawH

        val pdfBuffer = ByteArrayOutputStream()
        val offsets = mutableListOf<Int>()

        fun writeAscii(text: String) {
            pdfBuffer.write(text.toByteArray(StandardCharsets.ISO_8859_1))
        }

        fun startObject(id: Int) {
            offsets.add(pdfBuffer.size())
            writeAscii("$id 0 obj\n")
        }

        // PDF Header
        writeAscii("%PDF-1.4\n%\u00E2\u00E3\u00CF\u00D3\n")

        // 1: Catalog
        startObject(1)
        writeAscii("<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

        // 2: Pages
        startObject(2)
        writeAscii("<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n")

        // 3: Page
        startObject(3)
        writeAscii(
            "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $pageW $pageH] " +
                "/Resources << /XObject << /Im0 4 0 R >> >> /Contents 5 0 R >>\nendobj\n"
        )

        // 4: Embedded JPEG Image XObject
        startObject(4)
        writeAscii(
            "<< /Type /XObject /Subtype /Image /Width $imgW /Height $imgH " +
                "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpegBytes.size} >>\nstream\n"
        )
        pdfBuffer.write(jpegBytes)
        writeAscii("\nendstream\nendobj\n")

        // 5: Page Content Stream
        val contentCmd = "q $drawW 0 0 $drawH $margin $drawY cm /Im0 Do Q\n"
        val contentBytes = contentCmd.toByteArray(StandardCharsets.ISO_8859_1)
        startObject(5)
        writeAscii("<< /Length ${contentBytes.size} >>\nstream\n")
        pdfBuffer.write(contentBytes)
        writeAscii("endstream\nendobj\n")

        // Cross-reference table
        val xrefOffset = pdfBuffer.size()
        writeAscii("xref\n0 ${offsets.size + 1}\n")
        writeAscii("0000000000 65535 f \n")
        offsets.forEach { offset ->
            writeAscii(String.format(java.util.Locale.US, "%010d 00000 n \n", offset))
        }

        // Trailer
        writeAscii(
            "trailer\n<< /Size ${offsets.size + 1} /Root 1 0 R >>\n" +
                "startxref\n$xrefOffset\n%%EOF\n"
        )

        outputStream.write(pdfBuffer.toByteArray())
        outputStream.flush()
    }
}
