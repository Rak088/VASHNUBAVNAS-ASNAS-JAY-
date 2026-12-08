package com.example.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.notice.PhotoCropAspect
import com.example.notice.PhotoStorageHelper
import com.example.notice.PhotoToneFilter
import com.example.notice.SavedPhotoResult
import com.example.ui.theme.BlushBorder
import com.example.ui.theme.CharcoalMuted
import com.example.ui.theme.MaroonPrimary
import com.example.ui.theme.PaperWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Full-screen interactive Photo Customizer & Cropper for deceased photographs:
 * supports pinch-to-zoom, drag-to-pan, aspect ratio selection (3:4, 1:1, 4:3, Original),
 * 90-degree rotate left/right, horizontal flip, memorial tone filters (Original, B&W Print,
 * Warm Sepia, Soft Bright), and brightness/contrast fine-tuning.
 */
@Composable
fun PhotoCropEditorDialog(
    sourceUri: Uri? = null,
    sourceFilePath: String? = null,
    onDismiss: () -> Unit,
    onApplyPhoto: (SavedPhotoResult) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    var selectedAspect by remember { mutableStateOf(PhotoCropAspect.PORTRAIT_3_4) }
    var rotationDegrees by remember { mutableIntStateOf(0) }
    var flipHorizontal by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var offsetXFraction by remember { mutableFloatStateOf(0f) }
    var offsetYFraction by remember { mutableFloatStateOf(0f) }
    var selectedTone by remember { mutableStateOf(PhotoToneFilter.ORIGINAL) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(sourceUri, sourceFilePath) {
        isLoading = true
        val loaded = withContext(Dispatchers.IO) {
            PhotoStorageHelper.loadEditableBitmap(context, sourceUri, sourceFilePath)
        }
        sourceBitmap = loaded
        isLoading = false
        if (loaded == null) {
            onDismiss()
        }
    }

    val previewBitmap = remember(sourceBitmap, rotationDegrees, flipHorizontal) {
        sourceBitmap?.let { bmp ->
            PhotoStorageHelper.createTransformedBitmap(bmp, rotationDegrees, flipHorizontal)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            sourceBitmap?.recycle()
        }
    }

    val liveColorFilter = remember(selectedTone, brightness, contrast) {
        ColorFilter.colorMatrix(
            ColorMatrix(PhotoStorageHelper.buildColorMatrixArray(selectedTone, brightness, contrast))
        )
    }

    fun resetAll() {
        selectedAspect = PhotoCropAspect.PORTRAIT_3_4
        rotationDegrees = 0
        flipHorizontal = false
        zoom = 1f
        offsetXFraction = 0f
        offsetYFraction = 0f
        selectedTone = PhotoToneFilter.ORIGINAL
        brightness = 0f
        contrast = 1f
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF141115))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Studio Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E1920))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isSaving,
                        modifier = Modifier.testTag("photo_crop_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = PaperWhite)
                    }
                    Text(
                        text = "Crop & Customize Photo",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PaperWhite
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = ::resetAll,
                        enabled = !isSaving,
                        modifier = Modifier.testTag("photo_crop_reset_button")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset edits", tint = Color(0xFFD7C8CF))
                    }
                    Button(
                        onClick = {
                            val bmp = sourceBitmap ?: return@Button
                            scope.launch {
                                isSaving = true
                                val saved = withContext(Dispatchers.Default) {
                                    PhotoStorageHelper.renderAndSaveCustomizedPhoto(
                                        context = context,
                                        sourceBitmap = bmp,
                                        aspectRatio = selectedAspect,
                                        rotationDegrees = rotationDegrees,
                                        flipHorizontal = flipHorizontal,
                                        zoom = zoom,
                                        offsetXFraction = offsetXFraction,
                                        offsetYFraction = offsetYFraction,
                                        filter = selectedTone,
                                        brightness = brightness,
                                        contrast = contrast
                                    )
                                }
                                isSaving = false
                                if (saved != null) {
                                    onApplyPhoto(saved)
                                }
                            }
                        },
                        enabled = !isLoading && !isSaving && sourceBitmap != null,
                        colors = ButtonDefaults.buttonColors(containerColor = MaroonPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("apply_cropped_photo_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = PaperWhite
                            )
                        } else {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Apply", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Interactive Crop Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                val activeBmp = previewBitmap
                if (isLoading || activeBmp == null) {
                    CircularProgressIndicator(color = PaperWhite)
                } else {
                    val cropRatio = selectedAspect.ratio
                        ?: (activeBmp.width.toFloat() / activeBmp.height.toFloat()).coerceIn(0.45f, 2.2f)

                    BoxWithConstraints(
                        modifier = Modifier
                            .aspectRatio(cropRatio)
                            .clip(RoundedCornerShape(6.dp))
                            .clipToBounds()
                            .background(Color.White)
                            .testTag("photo_crop_viewport"),
                        contentAlignment = Alignment.Center
                    ) {
                        val density = LocalDensity.current
                        val boxW = with(density) { maxWidth.toPx() }
                        val boxH = with(density) { maxHeight.toPx() }

                        val baseScale = max(boxW / activeBmp.width.toFloat(), boxH / activeBmp.height.toFloat())
                        val scaledW = activeBmp.width * baseScale * zoom
                        val scaledH = activeBmp.height * baseScale * zoom
                        val maxPanX = max(0f, (scaledW - boxW) / 2f)
                        val maxPanY = max(0f, (scaledH - boxH) / 2f)

                        Image(
                            bitmap = activeBmp.asImageBitmap(),
                            contentDescription = "Interactive crop preview",
                            contentScale = ContentScale.Crop,
                            colorFilter = liveColorFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(activeBmp, cropRatio, maxPanX, maxPanY) {
                                    detectTransformGestures { _, pan, gestureZoom, _ ->
                                        val nextZoom = (zoom * gestureZoom).coerceIn(1f, 3.5f)
                                        val nextScaledW = activeBmp.width * baseScale * nextZoom
                                        val nextScaledH = activeBmp.height * baseScale * nextZoom
                                        val nextMaxPanX = max(0f, (nextScaledW - boxW) / 2f)
                                        val nextMaxPanY = max(0f, (nextScaledH - boxH) / 2f)

                                        val curPxX = offsetXFraction * nextMaxPanX + pan.x
                                        val curPxY = offsetYFraction * nextMaxPanY + pan.y

                                        zoom = nextZoom
                                        offsetXFraction = if (nextMaxPanX > 0.5f) {
                                            (curPxX / nextMaxPanX).coerceIn(-1f, 1f)
                                        } else {
                                            0f
                                        }
                                        offsetYFraction = if (nextMaxPanY > 0.5f) {
                                            (curPxY / nextMaxPanY).coerceIn(-1f, 1f)
                                        } else {
                                            0f
                                        }
                                    }
                                }
                                .graphicsLayer {
                                    scaleX = zoom
                                    scaleY = zoom
                                    translationX = offsetXFraction * maxPanX
                                    translationY = offsetYFraction * maxPanY
                                }
                        )

                        // Rule-of-thirds crop guide overlay & corner frame brackets
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val gridColor = Color.White.copy(alpha = 0.45f)
                            val stroke = 1.dp.toPx()
                            drawLine(gridColor, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), stroke)
                            drawLine(gridColor, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), stroke)
                            drawLine(gridColor, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), stroke)
                            drawLine(gridColor, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), stroke)

                            val cornerLen = 22.dp.toPx()
                            val cornerStroke = 3.dp.toPx()
                            val borderColor = Color.White
                            // Top-left
                            drawLine(borderColor, Offset(0f, 0f), Offset(cornerLen, 0f), cornerStroke)
                            drawLine(borderColor, Offset(0f, 0f), Offset(0f, cornerLen), cornerStroke)
                            // Top-right
                            drawLine(borderColor, Offset(size.width - cornerLen, 0f), Offset(size.width, 0f), cornerStroke)
                            drawLine(borderColor, Offset(size.width, 0f), Offset(size.width, cornerLen), cornerStroke)
                            // Bottom-left
                            drawLine(borderColor, Offset(0f, size.height), Offset(cornerLen, size.height), cornerStroke)
                            drawLine(borderColor, Offset(0f, size.height - cornerLen), Offset(0f, size.height), cornerStroke)
                            // Bottom-right
                            drawLine(borderColor, Offset(size.width - cornerLen, size.height), Offset(size.width, size.height), cornerStroke)
                            drawLine(borderColor, Offset(size.width, size.height - cornerLen), Offset(size.width, size.height), cornerStroke)
                        }
                    }
                }
            }

            // Bottom Studio Controls Panel
            Surface(
                color = PaperWhite,
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Drag photo to frame • Pinch or use sliders below",
                        style = MaterialTheme.typography.labelSmall,
                        color = CharcoalMuted
                    )

                    // Aspect Ratio Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PhotoCropAspect.entries.forEach { aspect ->
                            FilterChip(
                                selected = selectedAspect == aspect,
                                onClick = {
                                    selectedAspect = aspect
                                    offsetXFraction = 0f
                                    offsetYFraction = 0f
                                },
                                label = { Text(aspect.label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaroonPrimary,
                                    selectedLabelColor = PaperWhite
                                )
                            )
                        }
                    }

                    // Rotate & Flip Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { rotationDegrees = (rotationDegrees - 90 + 360) % 360 },
                            border = BorderStroke(1.dp, BlushBorder),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("photo_rotate_left_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.RotateLeft, contentDescription = null, tint = MaroonPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Left", color = MaroonPrimary, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { rotationDegrees = (rotationDegrees + 90) % 360 },
                            border = BorderStroke(1.dp, BlushBorder),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("photo_rotate_right_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, tint = MaroonPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Right", color = MaroonPrimary, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { flipHorizontal = !flipHorizontal },
                            border = BorderStroke(1.dp, BlushBorder),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("photo_flip_button")
                        ) {
                            Icon(Icons.Rounded.Flip, contentDescription = null, tint = MaroonPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Flip", color = MaroonPrimary, fontSize = 12.sp)
                        }
                    }

                    // Memorial Tone Filters
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PhotoToneFilter.entries.forEach { tone ->
                            FilterChip(
                                selected = selectedTone == tone,
                                onClick = { selectedTone = tone },
                                label = { Text(tone.label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaroonPrimary,
                                    selectedLabelColor = PaperWhite
                                )
                            )
                        }
                    }

                    // Zoom, Brightness & Contrast Compact Sliders
                    EditorSliderRow(
                        label = "Zoom",
                        valueText = "${(zoom * 100).roundToInt()}%",
                        value = zoom,
                        range = 1f..3.5f,
                        onValueChange = { zoom = it }
                    )
                    EditorSliderRow(
                        label = "Brightness",
                        valueText = "${brightness.roundToInt()}",
                        value = brightness,
                        range = -40f..40f,
                        onValueChange = { brightness = it }
                    )
                    EditorSliderRow(
                        label = "Contrast",
                        valueText = "${(contrast * 100).roundToInt()}%",
                        value = contrast,
                        range = 0.75f..1.45f,
                        onValueChange = { contrast = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaroonPrimary,
            modifier = Modifier.width(74.dp)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MaroonPrimary,
                activeTrackColor = MaroonPrimary
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelSmall,
            color = CharcoalMuted,
            modifier = Modifier.width(42.dp)
        )
    }
}
