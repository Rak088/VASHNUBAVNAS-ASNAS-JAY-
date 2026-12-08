package com.example.notice

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.NoticeDraft
import java.io.File
import java.io.FileOutputStream

sealed class ExportResult {
    data class Success(val message: String, val uri: Uri? = null) : ExportResult()
    data class Error(val message: String) : ExportResult()
}

object NoticeExporter {

    private fun buildFilePrefix(draft: NoticeDraft): String {
        val safeName = draft.deceasedName
            .trim()
            .replace(Regex("[^A-Za-z0-9_\\-]"), "_")
            .take(28)
            .ifBlank { draft.category.name.lowercase() }
        return "Obitury_${safeName}_${System.currentTimeMillis() % 100000}"
    }

    fun exportJpg(context: Context, draft: NoticeDraft, bitmap: Bitmap): ExportResult {
        val fileName = "${buildFilePrefix(draft)}.jpg"
        return saveImageToGallery(context, bitmap, fileName, "image/jpeg", Bitmap.CompressFormat.JPEG, 95)
    }

    fun exportPng(context: Context, draft: NoticeDraft, bitmap: Bitmap): ExportResult {
        val fileName = "${buildFilePrefix(draft)}.png"
        return saveImageToGallery(context, bitmap, fileName, "image/png", Bitmap.CompressFormat.PNG, 100)
    }

    fun exportPdf(context: Context, draft: NoticeDraft, bitmap: Bitmap): ExportResult {
        val fileName = "${buildFilePrefix(draft)}.pdf"
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Obitury")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        NoticePdfWriter.writeBitmapPdf(bitmap, out)
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    context.contentResolver.update(uri, values, null, null)
                    return ExportResult.Success("Saved PDF to Downloads/Obitury/$fileName", uri)
                }
            }
            val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
            val pdfFile = File(exportsDir, fileName)
            FileOutputStream(pdfFile).use { out ->
                NoticePdfWriter.writeBitmapPdf(bitmap, out)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
            ExportResult.Success("Saved PDF: $fileName", uri)
        } catch (e: Exception) {
            ExportResult.Error("PDF export failed: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    private fun saveImageToGallery(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        mimeType: String,
        format: Bitmap.CompressFormat,
        quality: Int
    ): ExportResult {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Obitury")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        bitmap.compress(format, quality, out)
                    }
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    context.contentResolver.update(uri, values, null, null)
                    return ExportResult.Success("Saved to Pictures/Obitury/$fileName", uri)
                }
            }
            val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
            val outFile = File(exportsDir, fileName)
            FileOutputStream(outFile).use { out ->
                bitmap.compress(format, quality, out)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            ExportResult.Success("Saved image: $fileName", uri)
        } catch (e: Exception) {
            ExportResult.Error("Image export failed: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    fun writeSharedNoticeImage(context: Context, draft: NoticeDraft, bitmap: Bitmap): Uri? {
        return try {
            val cacheDir = File(context.cacheDir, "shared_notices").apply { mkdirs() }
            val file = File(cacheDir, "${buildFilePrefix(draft)}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (_: Exception) {
            null
        }
    }

    fun shareToWhatsApp(context: Context, draft: NoticeDraft, bitmap: Bitmap): Boolean {
        val uri = writeSharedNoticeImage(context, draft, bitmap) ?: return false
        val caption = NoticeTemplateEngine.buildShareableLocationMessage(draft)
        return launchImageShare(context, uri, caption, listOf("com.whatsapp", "com.whatsapp.w4b"), "Share Notice on WhatsApp")
    }

    fun shareToFacebook(context: Context, draft: NoticeDraft, bitmap: Bitmap): Boolean {
        val uri = writeSharedNoticeImage(context, draft, bitmap) ?: return false
        val caption = NoticeTemplateEngine.buildShareableLocationMessage(draft)
        return launchImageShare(context, uri, caption, listOf("com.facebook.katana", "com.facebook.lite"), "Share Notice on Facebook")
    }

    fun shareLocationsText(context: Context, draft: NoticeDraft): Boolean {
        val text = NoticeTemplateEngine.buildShareableLocationMessage(draft)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${draft.category.displayTitle} — Venue Location")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        return try {
            context.startActivity(Intent.createChooser(intent, "Share Venue Location").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openMapsUrl(context: Context, url: String): Boolean {
        if (url.isBlank()) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun copyNoticeTextToClipboard(context: Context, draft: NoticeDraft): Boolean {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                ?: return false
            val fullText = NoticeTemplateEngine.buildPlainTextNotice(draft)
            val clip = android.content.ClipData.newPlainText("Obitury Notice", fullText)
            clipboard.setPrimaryClip(clip)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun printNotice(context: Context, draft: NoticeDraft, bitmap: Bitmap): Boolean {
        return try {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? android.print.PrintManager
                ?: return false
            val jobName = "Obitury - ${draft.deceasedName.ifBlank { draft.category.displayTitle }}"
            val adapter = object : android.print.PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: android.print.PrintAttributes?,
                    newAttributes: android.print.PrintAttributes,
                    cancellationSignal: android.os.CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: android.os.Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val info = android.print.PrintDocumentInfo.Builder("${buildFilePrefix(draft)}.pdf")
                        .setContentType(android.print.PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(1)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out android.print.PageRange>?,
                    destination: android.os.ParcelFileDescriptor,
                    cancellationSignal: android.os.CancellationSignal?,
                    callback: WriteResultCallback
                ) {
                    try {
                        FileOutputStream(destination.fileDescriptor).use { out ->
                            NoticePdfWriter.writeBitmapPdf(bitmap, out)
                        }
                        callback.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback.onWriteFailed(e.localizedMessage)
                    }
                }
            }
            printManager.print(jobName, adapter, null)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun addCeremonyToCalendar(context: Context, draft: NoticeDraft): Boolean {
        return try {
            val title = buildString {
                append(draft.category.displayTitle)
                if (draft.deceasedName.isNotBlank()) append(" — ${draft.deceasedName.trim()}")
            }
            val primaryLoc = draft.activeLocations().firstOrNull()
            val locationText = listOfNotNull(
                primaryLoc?.venueName?.takeIf { it.isNotBlank() },
                primaryLoc?.completeAddress?.takeIf { it.isNotBlank() },
                draft.ceremonyVenue.takeIf { it.isNotBlank() && primaryLoc == null }
            ).joinToString(", ")

            val eventDateMillis = draft.ceremonyDateUtcMillis
                ?: DateDayUtils.parseDateStringToUtcMillis(draft.ceremonyDate)
                ?: DateDayUtils.parseDateStringToUtcMillis(draft.dateOfDemise)

            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = android.provider.CalendarContract.Events.CONTENT_URI
                putExtra(android.provider.CalendarContract.Events.TITLE, title)
                putExtra(
                    android.provider.CalendarContract.Events.DESCRIPTION,
                    NoticeTemplateEngine.buildPlainTextNotice(draft)
                )
                if (locationText.isNotBlank()) {
                    putExtra(android.provider.CalendarContract.Events.EVENT_LOCATION, locationText)
                }
                if (eventDateMillis != null) {
                    putExtra(android.provider.CalendarContract.EXTRA_EVENT_BEGIN_TIME, eventDateMillis)
                    putExtra(android.provider.CalendarContract.EXTRA_EVENT_END_TIME, eventDateMillis + 2 * 60 * 60 * 1000L)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun launchImageShare(
        context: Context,
        imageUri: Uri,
        caption: String,
        preferredPackages: List<String>,
        chooserTitle: String
    ): Boolean {
        val pm = context.packageManager
        val matchedPackage = preferredPackages.firstOrNull { pkg ->
            try {
                pm.getPackageInfo(pkg, 0)
                true
            } catch (_: Exception) {
                false
            }
        }
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            if (caption.isNotBlank()) putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (matchedPackage != null) {
                setPackage(matchedPackage)
            }
        }
        return try {
            val launchIntent = if (matchedPackage != null) {
                baseIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } else {
                Intent.createChooser(baseIntent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(launchIntent)
            true
        } catch (_: Exception) {
            try {
                baseIntent.setPackage(null)
                context.startActivity(Intent.createChooser(baseIntent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            } catch (_: Exception) {
                false
            }
        }
    }
}
