package com.example.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.NoticeDraft
import com.example.data.NoticePaperTheme
import com.example.data.NoticeTextScale
import com.example.data.NoticeTopMotif
import com.example.data.PhotoFrameStyle
import com.example.notice.ExportResult
import com.example.notice.NoticeBitmapRenderer
import com.example.notice.NoticeExporter
import com.example.ui.theme.BlushBorder
import com.example.ui.theme.BlushCardBg
import com.example.ui.theme.BlushIconBg
import com.example.ui.theme.CharcoalMuted
import com.example.ui.theme.IconAmber
import com.example.ui.theme.IconBlue
import com.example.ui.theme.IconEmerald
import com.example.ui.theme.IconSaffron
import com.example.ui.theme.IconTeal
import com.example.ui.theme.IconViolet
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MaroonPrimary
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoticePreviewScreen(
    draft: NoticeDraft,
    onBack: () -> Unit,
    onEditDetails: () -> Unit,
    onUpdateDraft: ((NoticeDraft) -> NoticeDraft) -> Unit,
    onAttachPhoto: (Uri) -> Unit,
    onApplyCustomizedPhoto: (com.example.notice.SavedPhotoResult) -> Unit = {},
    onSaveNotice: () -> Unit,
    onGetEditableTextDraft: () -> NoticeDraft,
    onApplyManualText: (String, String, String, String, String, String) -> Unit,
    onResetManualText: () -> Unit,
    onShowMessage: (String) -> Unit,
    isPublishingPublic: Boolean = false,
    onPublishToPublicBoard: (() -> Unit)? = null
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }
    var showEditTextDialog by remember { mutableStateOf(false) }
    var showZoomViewer by remember { mutableStateOf(false) }
    var showPublishConfirmDialog by remember { mutableStateOf(false) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    var editingExistingPhotoPath by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingCropUri = uri
        }
    }

    if (pendingCropUri != null || editingExistingPhotoPath != null) {
        PhotoCropEditorDialog(
            sourceUri = pendingCropUri,
            sourceFilePath = editingExistingPhotoPath,
            onDismiss = {
                pendingCropUri = null
                editingExistingPhotoPath = null
            },
            onApplyPhoto = { saved ->
                pendingCropUri = null
                editingExistingPhotoPath = null
                onApplyCustomizedPhoto(saved)
            }
        )
    }

    // Re-render exact WYSIWYG newspaper notice whenever draft or visual style changes
    LaunchedEffect(draft) {
        isRendering = true
        val bmp = withContext(Dispatchers.Default) {
            NoticeBitmapRenderer.render(context, draft)
        }
        renderedBitmap = bmp
        isRendering = false
    }

    if (showPublishConfirmDialog && onPublishToPublicBoard != null) {
        AlertDialog(
            onDismissRequest = { showPublishConfirmDialog = false },
            containerColor = PaperWhite,
            title = {
                Text(
                    text = "Publish to Public Board?",
                    color = MaroonPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This will publish \"${draft.deceasedName.ifBlank { draft.category.displayTitle }}\" to the Live Public Daily Page (no login needed) so everyone can read it and post comments/condolences.",
                    color = InkBlack
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPublishConfirmDialog = false
                        onPublishToPublicBoard()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaroonPrimary)
                ) {
                    Text("Publish Publicly")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPublishConfirmDialog = false }) {
                    Text("Cancel", color = CharcoalMuted)
                }
            }
        )
    }

    if (showZoomViewer && renderedBitmap != null) {
        FullScreenZoomPreviewDialog(
            bitmap = renderedBitmap!!,
            onDismiss = { showZoomViewer = false }
        )
    }

    if (showEditTextDialog) {
        val editable = remember(draft) { onGetEditableTextDraft() }
        EditNoticeTextDialog(
            initialInvocation = editable.customTopInvocation,
            initialHeading = editable.customHeading,
            initialBody = editable.customBodyText,
            initialFamily = editable.customFamilyText,
            initialContacts = editable.customContactsText,
            initialQuote = editable.customQuoteText,
            isEdited = draft.isCustomTextEdited,
            onDismiss = { showEditTextDialog = false },
            onResetToTemplate = {
                onResetManualText()
                showEditTextDialog = false
            },
            onSave = { inv, head, body, fam, contacts, quote ->
                onApplyManualText(inv, head, body, fam, contacts, quote)
                showEditTextDialog = false
            }
        )
    }

    val catAccent = remember(draft.category) { categoryIconTint(draft.category) }

    SacredShivBackdrop(scrimIntensity = 0.65f) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Notice Preview",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = catAccent
                        )
                        Text(
                            text = draft.category.displayTitle,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = InkBlack
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("preview_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back",
                            tint = catAccent
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = onSaveNotice,
                        modifier = Modifier.testTag("preview_top_save_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, tint = IconEmerald, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save", color = IconEmerald, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PaperWhite.copy(alpha = 0.95f))
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 660.dp)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Exact WYSIWYG Newspaper Notice Preview Card (Tap to Pinch-Zoom)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PaperWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    val bmp = renderedBitmap
                    if (isRendering || bmp == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = MaroonPrimary)
                                Spacer(Modifier.height(10.dp))
                                Text("Preparing newspaper notice...", color = CharcoalMuted)
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showZoomViewer = true }
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Generated newspaper notice preview",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(bmp.width.toFloat() / bmp.height.toFloat())
                                    .testTag("notice_preview_image")
                            )
                            Surface(
                                color = InkBlack.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ZoomIn,
                                        contentDescription = "Zoom preview",
                                        tint = PaperWhite,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Tap to Zoom",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PaperWhite
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick 1-Tap Upload Photo Button (shown BIG in center on Live Public Daily Pages)
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    border = BorderStroke(
                        1.4.dp,
                        if (draft.photoPath.isNullOrBlank()) IconBlue else SuccessGreen
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PaperWhite.copy(alpha = 0.96f),
                        contentColor = if (draft.photoPath.isNullOrBlank()) IconBlue else SuccessGreen
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("preview_upload_center_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AddAPhoto,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (draft.photoPath.isNullOrBlank()) {
                            "Add Image (Shown Big in Center on Public Page)"
                        } else {
                            "Image Attached (Big Center Photo) • Change"
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Prominent 1-Tap Publish to Live Public Daily Page (Free, No Login)
                if (onPublishToPublicBoard != null) {
                    Button(
                        onClick = { showPublishConfirmDialog = true },
                        enabled = !isPublishingPublic,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IconSaffron,
                            contentColor = PaperWhite
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("publish_public_board_top_button")
                    ) {
                        if (isPublishingPublic) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = PaperWhite
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Publishing to Live Public Page…", fontWeight = FontWeight.ExtraBold)
                        } else {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Publish to Live Public Page (Opens Comments)",
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Newspaper Visual Style, Sacred Motif, Photo Frame & Font Size Customizer
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PaperWhite.copy(alpha = 0.96f)),
                    border = BorderStroke(1.2.dp, IconViolet.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Palette, contentDescription = null, tint = IconViolet, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Newspaper Design & Style",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = IconViolet
                            )
                        }

                        Text("Border & Color Theme", style = MaterialTheme.typography.labelMedium, color = CharcoalMuted)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            NoticePaperTheme.entries.forEach { theme ->
                                FilterChip(
                                    selected = draft.paperTheme == theme,
                                    onClick = { onUpdateDraft { it.copy(paperThemeName = theme.name) } },
                                    label = { Text(theme.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BlushIconBg,
                                        selectedLabelColor = MaroonPrimary
                                    ),
                                    modifier = Modifier.testTag("theme_chip_${theme.name.lowercase()}")
                                )
                            }
                        }

                        Text("Sacred Top Symbol", style = MaterialTheme.typography.labelMedium, color = CharcoalMuted)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            NoticeTopMotif.entries.forEach { motif ->
                                FilterChip(
                                    selected = draft.topMotif == motif,
                                    onClick = { onUpdateDraft { it.copy(topMotifName = motif.name) } },
                                    label = { Text(motif.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BlushIconBg,
                                        selectedLabelColor = MaroonPrimary
                                    )
                                )
                            }
                        }

                        val hasPhotoFile = draft.photoPath?.let { File(it).exists() } == true
                        Text("Photo Box & Frame", style = MaterialTheme.typography.labelMedium, color = CharcoalMuted)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (!hasPhotoFile) {
                                FilterChip(
                                    selected = draft.showPhotoBox,
                                    onClick = { onUpdateDraft { it.copy(showPhotoBox = !it.showPhotoBox) } },
                                    label = { Text(if (draft.showPhotoBox) "Photo Box: ON" else "Photo Box: OFF") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BlushIconBg,
                                        selectedLabelColor = MaroonPrimary
                                    ),
                                    modifier = Modifier.testTag("toggle_photo_box_chip")
                                )
                            }
                            if (hasPhotoFile || draft.showPhotoBox) {
                                PhotoFrameStyle.entries.forEach { frame ->
                                    FilterChip(
                                        selected = draft.photoFrameStyle == frame,
                                        onClick = { onUpdateDraft { it.copy(photoFrameStyleName = frame.name) } },
                                        label = { Text(frame.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BlushIconBg,
                                            selectedLabelColor = MaroonPrimary
                                        )
                                    )
                                }
                            }
                        }

                        Text("Text Size", style = MaterialTheme.typography.labelMedium, color = CharcoalMuted)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            NoticeTextScale.entries.forEach { scale ->
                                FilterChip(
                                    selected = draft.textScale == scale,
                                    onClick = { onUpdateDraft { it.copy(textScaleName = scale.name) } },
                                    label = { Text(scale.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BlushIconBg,
                                        selectedLabelColor = MaroonPrimary
                                    )
                                )
                            }
                        }
                    }
                }

                // Quick Interactive Google Maps Directions Links (clickable right from Preview)
                val activeLocations = draft.activeLocations()
                if (activeLocations.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = PaperWhite),
                        border = BorderStroke(1.dp, BlushBorder),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Interactive Venue Directions",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaroonPrimary
                            )
                            activeLocations.forEach { loc ->
                                val mapsUrl = loc.resolvedMapsUrl()
                                Surface(
                                    color = BlushCardBg,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, BlushBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = MaroonPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = loc.venueName.ifBlank { loc.roleLabel },
                                                style = MaterialTheme.typography.titleSmall,
                                                color = InkBlack,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (loc.completeAddress.isNotBlank()) {
                                                Text(
                                                    text = loc.completeAddress,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = CharcoalMuted,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Button(
                                            onClick = {
                                                if (!NoticeExporter.openMapsUrl(context, mapsUrl)) {
                                                    onShowMessage("Could not open Google Maps.")
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaroonPrimary),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                            modifier = Modifier.testTag("get_directions_button")
                                        ) {
                                            Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Directions", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Edit & Customize Actions
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PaperWhite.copy(alpha = 0.96f)),
                    border = BorderStroke(1.2.dp, IconBlue.copy(alpha = 0.38f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Edit & Save",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = IconBlue
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PreviewOutlinedActionButton(
                                label = "Edit Details",
                                icon = Icons.Default.Edit,
                                accentColor = IconBlue,
                                onClick = onEditDetails,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("preview_edit_details_button")
                            )
                            PreviewOutlinedActionButton(
                                label = "Edit Wording",
                                icon = Icons.Default.EditNote,
                                accentColor = IconViolet,
                                onClick = { showEditTextDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("preview_edit_text_button")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val hasExistingPhoto = draft.photoPath?.let { File(it).exists() } == true
                            PreviewOutlinedActionButton(
                                label = if (hasExistingPhoto) "Change Photo" else "Add Photo",
                                icon = Icons.Default.AddAPhoto,
                                accentColor = IconAmber,
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("preview_change_photo_button")
                            )
                            Button(
                                onClick = onSaveNotice,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = IconEmerald,
                                    contentColor = PaperWhite
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("preview_save_notice_button")
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save Notice", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                        val existingPhoto = draft.photoPath?.let { File(it) }?.takeIf { it.exists() }
                        if (existingPhoto != null) {
                            OutlinedButton(
                                onClick = { editingExistingPhotoPath = existingPhoto.absolutePath },
                                border = BorderStroke(1.2.dp, IconAmber),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("preview_crop_photo_button")
                            ) {
                                Text(
                                    text = "Crop, Rotate & Customize Photo",
                                    color = IconAmber,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (onPublishToPublicBoard != null) {
                            Button(
                                onClick = { showPublishConfirmDialog = true },
                                enabled = !isPublishingPublic,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = IconSaffron,
                                    contentColor = PaperWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("publish_public_board_button")
                            ) {
                                if (isPublishingPublic) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = PaperWhite
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Publishing to Live Public Page…", fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Publish to Live Public Page (Free)",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Download, Export & Print Actions (JPG, PNG, PDF, Direct Print)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PaperWhite),
                    border = BorderStroke(1.dp, BlushBorder),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Download, Export & Print",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaroonPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PreviewTonalActionButton(
                                label = "Download JPG",
                                icon = Icons.Default.Download,
                                enabled = !isExporting && renderedBitmap != null,
                                onClick = {
                                    val bmp = renderedBitmap ?: return@PreviewTonalActionButton
                                    scope.launch {
                                        isExporting = true
                                        val res = withContext(Dispatchers.IO) {
                                            NoticeExporter.exportJpg(context, draft, bmp)
                                        }
                                        isExporting = false
                                        onShowMessage(
                                            when (res) {
                                                is ExportResult.Success -> res.message
                                                is ExportResult.Error -> res.message
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("download_jpg_button")
                            )
                            PreviewTonalActionButton(
                                label = "Download PNG",
                                icon = Icons.Default.Download,
                                enabled = !isExporting && renderedBitmap != null,
                                onClick = {
                                    val bmp = renderedBitmap ?: return@PreviewTonalActionButton
                                    scope.launch {
                                        isExporting = true
                                        val res = withContext(Dispatchers.IO) {
                                            NoticeExporter.exportPng(context, draft, bmp)
                                        }
                                        isExporting = false
                                        onShowMessage(
                                            when (res) {
                                                is ExportResult.Success -> res.message
                                                is ExportResult.Error -> res.message
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("download_png_button")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val bmp = renderedBitmap ?: return@Button
                                    scope.launch {
                                        isExporting = true
                                        val res = withContext(Dispatchers.IO) {
                                            NoticeExporter.exportPdf(context, draft, bmp)
                                        }
                                        isExporting = false
                                        onShowMessage(
                                            when (res) {
                                                is ExportResult.Success -> res.message
                                                is ExportResult.Error -> res.message
                                            }
                                        )
                                    }
                                },
                                enabled = !isExporting && renderedBitmap != null,
                                colors = ButtonDefaults.buttonColors(containerColor = MaroonPrimary),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(50.dp)
                                    .testTag("export_pdf_button")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("EXPORT PDF", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    val bmp = renderedBitmap ?: return@OutlinedButton
                                    if (!NoticeExporter.printNotice(context, draft, bmp)) {
                                        onShowMessage("Printing service is unavailable on this device.")
                                    }
                                },
                                enabled = !isExporting && renderedBitmap != null,
                                border = BorderStroke(1.dp, MaroonPrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("print_notice_button")
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null, tint = MaroonPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("PRINT", color = MaroonPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }

                // Share with Relatives (WhatsApp, Facebook, Location, Copy Text, Calendar Reminder)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PaperWhite),
                    border = BorderStroke(1.dp, BlushBorder),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Share, Copy & Calendar Reminder",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaroonPrimary
                        )
                        Button(
                            onClick = {
                                val bmp = renderedBitmap ?: return@Button
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        NoticeExporter.shareToWhatsApp(context, draft, bmp)
                                    }
                                    if (!ok) onShowMessage("Unable to open WhatsApp share sheet.")
                                }
                            },
                            enabled = renderedBitmap != null,
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("share_whatsapp_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("SHARE ON WHATSAPP", fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val bmp = renderedBitmap ?: return@Button
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) {
                                            NoticeExporter.shareToFacebook(context, draft, bmp)
                                        }
                                        if (!ok) onShowMessage("Unable to open Facebook share sheet.")
                                    }
                                },
                                enabled = renderedBitmap != null,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1877F2)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_facebook_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Facebook", fontWeight = FontWeight.Bold, maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = {
                                    if (!NoticeExporter.shareLocationsText(context, draft)) {
                                        onShowMessage("Unable to share venue location.")
                                    }
                                },
                                border = BorderStroke(1.dp, MaroonPrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_location_button")
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaroonPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share Location", color = MaroonPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PreviewOutlinedActionButton(
                                label = "Copy Text",
                                icon = Icons.Default.ContentCopy,
                                accentColor = IconTeal,
                                onClick = {
                                    if (NoticeExporter.copyNoticeTextToClipboard(context, draft)) {
                                        onShowMessage("Full notice text & venue links copied to clipboard.")
                                    } else {
                                        onShowMessage("Unable to copy text.")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("copy_notice_text_button")
                            )
                            PreviewOutlinedActionButton(
                                label = "Add Calendar",
                                icon = Icons.Default.Event,
                                accentColor = IconAmber,
                                onClick = {
                                    if (!NoticeExporter.addCeremonyToCalendar(context, draft)) {
                                        onShowMessage("No calendar app found on this phone.")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("add_calendar_reminder_button")
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
    }
}

@Composable
private fun FullScreenZoomPreviewDialog(
    bitmap: Bitmap,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xEE141012))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                        scale = nextScale
                        offset = if (nextScale <= 1.01f) {
                            Offset.Zero
                        } else {
                            Offset(offset.x + pan.x, offset.y + pan.y)
                        }
                    }
                }
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Zoomable newspaper notice",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )
            Surface(
                shape = CircleShape,
                color = PaperWhite.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 42.dp, end = 20.dp)
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close zoom view", tint = InkBlack)
                }
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PaperWhite.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp)
            ) {
                Text(
                    text = "Pinch to zoom • Drag to inspect QR & text",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkBlack,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun PreviewOutlinedActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaroonPrimary
) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.55f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = accentColor.copy(alpha = 0.06f),
            contentColor = accentColor
        ),
        modifier = modifier.height(48.dp),
        contentPadding = PaddingValues(horizontal = 10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = accentColor, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PreviewTonalActionButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = IconTeal
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = accentColor.copy(alpha = 0.14f),
            contentColor = accentColor
        ),
        modifier = modifier.height(48.dp),
        contentPadding = PaddingValues(horizontal = 10.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun EditNoticeTextDialog(
    initialInvocation: String,
    initialHeading: String,
    initialBody: String,
    initialFamily: String,
    initialContacts: String,
    initialQuote: String,
    isEdited: Boolean,
    onDismiss: () -> Unit,
    onResetToTemplate: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit
) {
    var invocation by remember { mutableStateOf(initialInvocation) }
    var heading by remember { mutableStateOf(initialHeading) }
    var body by remember { mutableStateOf(initialBody) }
    var family by remember { mutableStateOf(initialFamily) }
    var contacts by remember { mutableStateOf(initialContacts) }
    var quote by remember { mutableStateOf(initialQuote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PaperWhite,
        title = {
            Text(
                text = "Edit Notice Wording",
                color = MaroonPrimary,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Tip: Wrap text with **double asterisks** to print important names or dates in bold.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CharcoalMuted
                )
                OutlinedTextField(
                    value = invocation,
                    onValueChange = { invocation = it },
                    label = { Text("Top Invocation (e.g. OM SHANTI OM)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = heading,
                    onValueChange = { heading = it },
                    label = { Text("Main Heading") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Announcement Paragraphs (blank line between paragraphs)") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = family,
                    onValueChange = { family = it },
                    label = { Text("Family Members / Grief Stricken (one per line)") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contacts,
                    onValueChange = { contacts = it },
                    label = { Text("RSVP / Mobile / Contact Line") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = quote,
                    onValueChange = { quote = it },
                    label = { Text("Memorial Quotation / Prayer") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isEdited) {
                    TextButton(onClick = onResetToTemplate) {
                        Text("Reset to original form wording", color = MaroonPrimary)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(invocation, heading, body, family, contacts, quote) },
                colors = ButtonDefaults.buttonColors(containerColor = MaroonPrimary)
            ) {
                Text("Apply Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
