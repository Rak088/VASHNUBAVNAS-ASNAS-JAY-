package com.example.notice

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class SavedPhotoResult(
    val filePath: String,
    val isLandscape: Boolean
)

enum class PhotoCropAspect(val label: String, val ratio: Float?) {
    PORTRAIT_3_4("Portrait 3:4", 3f / 4f),
    SQUARE_1_1("Square 1:1", 1f),
    LANDSCAPE_4_3("Wide 4:3", 4f / 3f),
    ORIGINAL("Original", null)
}

enum class PhotoToneFilter(val label: String) {
    ORIGINAL("Original"),
    BW_PRINT("B&W Print"),
    WARM_SEPIA("Warm Sepia"),
    SOFT_BRIGHT("Soft Bright")
}

object PhotoStorageHelper {

    fun copyPhotoToInternalStorage(context: Context, sourceUri: Uri): SavedPhotoResult? {
        return try {
            val oriented = loadBitmapFromUri(context, sourceUri, 1200) ?: return null
            val photosDir = File(context.filesDir, "photos").apply { mkdirs() }
            val finalFile = File(photosDir, "deceased_${UUID.randomUUID()}.jpg")
            FileOutputStream(finalFile).use { out ->
                oriented.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            val isLandscape = oriented.width > oriented.height * 1.1f
            oriented.recycle()
            SavedPhotoResult(finalFile.absolutePath, isLandscape)
        } catch (_: Exception) {
            null
        }
    }

    fun loadEditableBitmap(
        context: Context,
        sourceUri: Uri?,
        sourceFilePath: String?,
        maxDimension: Int = 1400
    ): Bitmap? {
        return when {
            sourceUri != null -> loadBitmapFromUri(context, sourceUri, maxDimension)
            !sourceFilePath.isNullOrBlank() -> {
                val file = File(sourceFilePath)
                if (!file.exists()) return null
                val rotation = readExifRotation(file.absolutePath)
                val decoded = decodeSampledBitmap(file.absolutePath, maxDimension) ?: return null
                applyRotation(decoded, rotation)
            }
            else -> null
        }
    }

    fun buildColorMatrixArray(
        filter: PhotoToneFilter,
        brightness: Float,
        contrast: Float
    ): FloatArray {
        val base = ColorMatrix()
        when (filter) {
            PhotoToneFilter.ORIGINAL -> Unit
            PhotoToneFilter.BW_PRINT -> base.setSaturation(0f)
            PhotoToneFilter.WARM_SEPIA -> {
                base.setSaturation(0f)
                val sepia = ColorMatrix(
                    floatArrayOf(
                        1.08f, 0f, 0f, 0f, 8f,
                        0f, 0.98f, 0f, 0f, 2f,
                        0f, 0f, 0.84f, 0f, -6f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                base.postConcat(sepia)
            }
            PhotoToneFilter.SOFT_BRIGHT -> {
                val soft = ColorMatrix(
                    floatArrayOf(
                        1.04f, 0f, 0f, 0f, 14f,
                        0f, 1.04f, 0f, 0f, 14f,
                        0f, 0f, 1.04f, 0f, 14f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                base.postConcat(soft)
            }
        }

        val clampedContrast = contrast.coerceIn(0.75f, 1.45f)
        val clampedBrightness = brightness.coerceIn(-45f, 45f)
        val translate = (-0.5f * clampedContrast + 0.5f) * 255f + clampedBrightness
        val adjust = ColorMatrix(
            floatArrayOf(
                clampedContrast, 0f, 0f, 0f, translate,
                0f, clampedContrast, 0f, 0f, translate,
                0f, 0f, clampedContrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        base.postConcat(adjust)
        return base.array
    }

    fun renderAndSaveCustomizedPhoto(
        context: Context,
        sourceBitmap: Bitmap,
        aspectRatio: PhotoCropAspect,
        rotationDegrees: Int,
        flipHorizontal: Boolean,
        zoom: Float,
        offsetXFraction: Float,
        offsetYFraction: Float,
        filter: PhotoToneFilter,
        brightness: Float,
        contrast: Float
    ): SavedPhotoResult? {
        return try {
            val transformed = createTransformedBitmap(sourceBitmap, rotationDegrees, flipHorizontal)
            val srcW = transformed.width.toFloat()
            val srcH = transformed.height.toFloat()
            val targetRatio = aspectRatio.ratio ?: (srcW / srcH).coerceIn(0.45f, 2.2f)

            val maxSide = 1080
            val outW: Int
            val outH: Int
            if (targetRatio >= 1f) {
                outW = maxSide
                outH = (maxSide / targetRatio).roundToInt().coerceAtLeast(1)
            } else {
                outH = maxSide
                outW = (maxSide * targetRatio).roundToInt().coerceAtLeast(1)
            }

            val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            canvas.drawColor(Color.WHITE)

            // Match ContentScale.Crop + zoom + pan fraction identically to the Compose preview viewport
            val baseScale = max(outW / srcW, outH / srcH)
            val effectiveScale = baseScale * zoom.coerceIn(1f, 3.5f)
            val scaledW = srcW * effectiveScale
            val scaledH = srcH * effectiveScale

            val maxPanX = max(0f, (scaledW - outW) / 2f)
            val maxPanY = max(0f, (scaledH - outH) / 2f)
            val tx = (outW - scaledW) / 2f + (offsetXFraction.coerceIn(-1f, 1f) * maxPanX)
            val ty = (outH - scaledH) / 2f + (offsetYFraction.coerceIn(-1f, 1f) * maxPanY)

            val drawMatrix = Matrix().apply {
                postScale(effectiveScale, effectiveScale)
                postTranslate(tx, ty)
            }

            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(
                    ColorMatrix(buildColorMatrixArray(filter, brightness, contrast))
                )
            }
            canvas.drawBitmap(transformed, drawMatrix, paint)

            if (transformed != sourceBitmap) {
                transformed.recycle()
            }

            val photosDir = File(context.filesDir, "photos").apply { mkdirs() }
            val finalFile = File(photosDir, "deceased_custom_${UUID.randomUUID()}.jpg")
            FileOutputStream(finalFile).use { out ->
                output.compress(Bitmap.CompressFormat.JPEG, 93, out)
            }
            val isLandscape = outW > outH * 1.1f
            output.recycle()
            SavedPhotoResult(finalFile.absolutePath, isLandscape)
        } catch (_: Exception) {
            null
        }
    }

    fun createTransformedBitmap(
        source: Bitmap,
        rotationDegrees: Int,
        flipHorizontal: Boolean
    ): Bitmap {
        val normalizedRot = ((rotationDegrees % 360) + 360) % 360
        if (normalizedRot == 0 && !flipHorizontal) return source
        val matrix = Matrix()
        if (flipHorizontal) {
            matrix.postScale(-1f, 1f, source.width / 2f, source.height / 2f)
        }
        if (normalizedRot != 0) {
            matrix.postRotate(normalizedRot.toFloat())
        }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private fun loadBitmapFromUri(context: Context, sourceUri: Uri, maxDimension: Int): Bitmap? {
        val photosDir = File(context.filesDir, "photos").apply { mkdirs() }
        val tempFile = File(photosDir, "temp_${UUID.randomUUID()}.jpg")
        return try {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            val rotation = readExifRotation(tempFile.absolutePath)
            val decoded = decodeSampledBitmap(tempFile.absolutePath, maxDimension) ?: return null
            applyRotation(decoded, rotation)
        } finally {
            tempFile.delete()
        }
    }

    private fun applyRotation(bitmap: Bitmap, rotation: Float): Bitmap {
        if (rotation == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(rotation) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also {
            if (it != bitmap) bitmap.recycle()
        }
    }

    private fun readExifRotation(path: String): Float {
        return try {
            val exif = ExifInterface(path)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } catch (_: Exception) {
            0f
        }
    }

    private fun decodeSampledBitmap(path: String, maxDimension: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (bounds.outWidth / sample > maxDimension || bounds.outHeight / sample > maxDimension) {
            sample *= 2
        }
        return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    }
}
