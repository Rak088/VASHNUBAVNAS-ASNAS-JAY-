package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.data.GenderPronoun
import com.example.data.NoticeCategory
import com.example.data.NoticeDraft
import com.example.data.NoticeLanguage
import com.example.data.VenueLocation
import com.example.notice.DateDayUtils
import com.example.notice.PrayerLibrary
import com.example.ui.theme.BlushBorder
import com.example.ui.theme.BlushCardBg
import com.example.ui.theme.BlushIconBg
import com.example.ui.theme.CharcoalMuted
import com.example.ui.theme.DangerRed
import com.example.ui.theme.IconBlue
import com.example.ui.theme.IconEmerald
import com.example.ui.theme.IconSaffron
import com.example.ui.theme.IconViolet
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MaroonPrimary
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SacredGoldGlow
import com.example.ui.theme.SuccessGreen
import java.io.File
import java.util.Locale

private enum class ActiveDateTarget {
    DEMISE_DATE, CEREMONY_DATE, SECONDARY_CEREMONY_DATE
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoticeFormScreen(
    draft: NoticeDraft,
    savedNotices: List<NoticeDraft>,
    onBack: () -> Unit,
    onUpdateDraft: ((NoticeDraft) -> NoticeDraft) -> Unit,
    onPrefillFromSaved: (NoticeDraft) -> Unit,
    onAttachPhoto: (Uri) -> Unit,
    onApplyCustomizedPhoto: (com.example.notice.SavedPhotoResult) -> Unit = {},
    onRemovePhoto: () -> Unit,
    onAddFamilyMember: () -> Unit,
    onUpdateFamilyMember: (String, String, String) -> Unit,
    onRemoveFamilyMember: (String) -> Unit,
    onAddContact: () -> Unit,
    onUpdateContact: (String, String, String) -> Unit,
    onRemoveContact: (String) -> Unit,
    onAddLocation: (String) -> Unit,
    onUpdateLocation: (VenueLocation) -> Unit,
    onRemoveLocation: (String) -> Unit,
    onPickLocationOnMap: (String) -> Unit,
    onSaveDraft: () -> Unit,
    onGenerateNotice: () -> Unit
) {
    BackHandler(onBack = onBack)

    val category = draft.category
    val isHi = draft.language == NoticeLanguage.HINDI

    var activeDateTarget by remember { mutableStateOf<ActiveDateTarget?>(null) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showPrayerLibrary by remember { mutableStateOf(false) }
    var showPrefillDialog by remember { mutableStateOf(false) }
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

    // Prefill from Saved Notice Dialog
    if (showPrefillDialog) {
        AlertDialog(
            onDismissRequest = { showPrefillDialog = false },
            containerColor = PaperWhite,
            title = { Text("Prefill from Saved Notice", color = MaroonPrimary) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Copy deceased name, photograph, addresses, family members, and contacts into this ${category.displayTitle} notice:",
                        style = MaterialTheme.typography.bodySmall,
                        color = CharcoalMuted
                    )
                    savedNotices.forEach { saved ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = BlushCardBg,
                            border = BorderStroke(1.dp, BlushBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onPrefillFromSaved(saved)
                                    showPrefillDialog = false
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = saved.deceasedName.ifBlank { "Unnamed Notice" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = InkBlack,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${saved.category.displayTitle} • ${saved.dateOfDemise.ifBlank { "No date" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CharcoalMuted
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrefillDialog = false }) { Text("Close") }
            }
        )
    }

    // Prayer & Shloka Library Picker Dialog
    if (showPrayerLibrary) {
        val templates = remember(category, draft.language) {
            PrayerLibrary.forContext(category, draft.language)
        }
        AlertDialog(
            onDismissRequest = { showPrayerLibrary = false },
            containerColor = PaperWhite,
            title = { Text("Prayer, Shloka & Tribute Library", color = MaroonPrimary) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    templates.forEach { tpl ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = BlushCardBg,
                            border = BorderStroke(1.dp, BlushBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateDraft { cur ->
                                        val combined = if (cur.personalMessage.isBlank()) {
                                            tpl.text
                                        } else {
                                            "${cur.personalMessage.trim()}\n\n${tpl.text}"
                                        }
                                        cur.copy(personalMessage = combined)
                                    }
                                    showPrayerLibrary = false
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = tpl.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaroonPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = tpl.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkBlack
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrayerLibrary = false }) { Text("Close") }
            }
        )
    }

    // Date Picker Dialog (auto-computes Day of Week while remaining user-editable)
    activeDateTarget?.let { target ->
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { activeDateTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val formatted = DateDayUtils.formatUtcDateMillis(millis, draft.language)
                            when (target) {
                                ActiveDateTarget.DEMISE_DATE -> onUpdateDraft {
                                    it.copy(
                                        dateOfDemise = formatted.formattedDate,
                                        dayOfDemise = formatted.dayOfWeek,
                                        dateOfDemiseUtcMillis = millis
                                    )
                                }
                                ActiveDateTarget.CEREMONY_DATE -> onUpdateDraft {
                                    it.copy(
                                        ceremonyDate = formatted.formattedDate,
                                        ceremonyDay = formatted.dayOfWeek,
                                        ceremonyDateUtcMillis = millis
                                    )
                                }
                                ActiveDateTarget.SECONDARY_CEREMONY_DATE -> onUpdateDraft {
                                    it.copy(
                                        secondaryCeremonyDate = formatted.formattedDate,
                                        secondaryCeremonyDay = formatted.dayOfWeek
                                    )
                                }
                            }
                        }
                        activeDateTarget = null
                    }
                ) {
                    Text("Select", color = MaroonPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDateTarget = null }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Time Picker Dialog
    if (showTimePicker) {
        val timeState = rememberTimePickerState(initialHour = 10, initialMinute = 0, is24Hour = false)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Ceremony Time", color = MaroonPrimary) },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val formatted = DateDayUtils.formatTime(timeState.hour, timeState.minute, draft.language)
                        onUpdateDraft { it.copy(ceremonyTime = formatted) }
                        showTimePicker = false
                    }
                ) {
                    Text("OK", color = MaroonPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    val catAccent = remember(category) { categoryIconTint(category) }

    SacredShivBackdrop(scrimIntensity = 0.66f) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = category.displayTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = catAccent,
                            maxLines = 1
                        )
                        Text(
                            text = if (isHi) category.subtitleHindi else category.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = InkBlack
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("form_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back",
                            tint = catAccent
                        )
                    }
                },
                actions = {
                    LanguageToggleChipRow(
                        selectedLanguage = draft.language,
                        onLanguageChange = { lang ->
                            onUpdateDraft { it.copy(languageName = lang.name) }
                        },
                        modifier = Modifier.padding(end = 10.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PaperWhite.copy(alpha = 0.95f))
            )
        },
        bottomBar = {
            Surface(
                color = PaperWhite.copy(alpha = 0.97f),
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    HorizontalDivider(thickness = 1.2.dp, color = SacredGoldGlow.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSaveDraft,
                            border = BorderStroke(1.3.dp, IconEmerald),
                            modifier = Modifier
                                .weight(0.85f)
                                .height(52.dp)
                                .testTag("form_save_draft_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = null,
                                tint = IconEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("SAVE", color = IconEmerald, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onGenerateNotice,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = catAccent,
                                contentColor = PaperWhite
                            ),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(52.dp)
                                .testTag("generate_notice_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Preview,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("GENERATE NOTICE", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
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
                    .widthIn(max = 640.dp)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = if (isHi) {
                        "वैकल्पिक फ़ील्ड खाली छोड़े जा सकते हैं। आप अंतिम सूचना का हर वाक्य स्वयं संपादित कर सकते हैं।"
                    } else {
                        "Leave any optional fields blank. You can also edit every sentence directly in the notice preview."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = CharcoalMuted
                )

                // Quick Prefill Banner when saved notices exist
                if (savedNotices.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { showPrefillDialog = true },
                        border = BorderStroke(1.dp, MaroonPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prefill_from_saved_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            tint = MaroonPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isHi) "सहेजी गई सूचना से परिवार विवरण भरें" else "Reuse Deceased & Family Details from Saved Notice",
                            color = MaroonPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // SECTION 1: PHOTO BOX (ALL 6 CATEGORIES)
                FormSectionCard(
                    title = if (isHi) "1. फोटो बॉक्स — दिवंगत का चित्र" else "1. Photo Box — Photograph of Deceased",
                    accentColor = catAccent,
                    icon = Icons.Default.AddAPhoto
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val photoFile = draft.photoPath?.let { File(it) }?.takeIf { it.exists() }
                        Box(
                            modifier = Modifier
                                .size(width = if (draft.photoIsLandscape) 104.dp else 82.dp, height = if (draft.photoIsLandscape) 78.dp else 104.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PaperWhite)
                                .border(1.8.dp, MaroonPrimary.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                .clickable {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (photoFile != null) {
                                Image(
                                    painter = rememberAsyncImagePainter(photoFile),
                                    contentDescription = "Photograph of deceased person",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.AddAPhoto,
                                        contentDescription = null,
                                        tint = MaroonPrimary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = if (isHi) "फोटो बॉक्स" else "Photo Box",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaroonPrimary
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaroonPrimary),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("upload_photo_button")
                            ) {
                                Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (photoFile != null) "Change Photograph" else "Add Photo to Box")
                            }

                            if (photoFile != null) {
                                OutlinedButton(
                                    onClick = { editingExistingPhotoPath = photoFile.absolutePath },
                                    border = BorderStroke(1.dp, MaroonPrimary),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("crop_existing_photo_button")
                                ) {
                                    Text(
                                        text = "Crop, Rotate & Enhance",
                                        color = MaroonPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = !draft.photoIsLandscape,
                                        onClick = { onUpdateDraft { it.copy(photoIsLandscape = false) } },
                                        label = { Text("Portrait") }
                                    )
                                    FilterChip(
                                        selected = draft.photoIsLandscape,
                                        onClick = { onUpdateDraft { it.copy(photoIsLandscape = true) } },
                                        label = { Text("Landscape") }
                                    )
                                }
                                TextButton(
                                    onClick = onRemovePhoto,
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("Remove photo", color = DangerRed)
                                }
                            } else {
                                FilterChip(
                                    selected = draft.showPhotoBox,
                                    onClick = { onUpdateDraft { it.copy(showPhotoBox = !it.showPhotoBox) } },
                                    label = {
                                        Text(
                                            if (draft.showPhotoBox) "Show Photo Box on Notice" else "Hide Empty Photo Box"
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BlushIconBg,
                                        selectedLabelColor = MaroonPrimary
                                    )
                                )
                                Text(
                                    text = "Photo Box appears on the upper right of all 6 notices. Tap to add & crop a photo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CharcoalMuted
                                )
                            }
                        }
                    }
                }

                // SECTION 2: DECEASED PERSON DETAILS
                FormSectionCard(
                    title = if (isHi) "2. दिवंगत व्यक्ति का विवरण" else "2. Deceased Person Details",
                    accentColor = MaroonPrimary,
                    icon = Icons.Default.Person
                ) {
                    OutlinedTextField(
                        value = draft.deceasedName,
                        onValueChange = { v -> onUpdateDraft { it.copy(deceasedName = v) } },
                        label = { Text(if (isHi) "दिवंगत का पूरा नाम (जैसे श्री / श्रीमती ...)" else "Name of Deceased Person") },
                        placeholder = { Text("e.g. Shri / Smt. ...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_deceased_name")
                    )

                    // Pronoun selector (his / her / his/her)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        GenderPronoun.entries.forEach { pronoun ->
                            FilterChip(
                                selected = draft.pronoun == pronoun,
                                onClick = { onUpdateDraft { it.copy(pronounName = pronoun.name) } },
                                label = { Text(if (isHi) pronoun.labelHi else pronoun.labelEn) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BlushIconBg,
                                    selectedLabelColor = MaroonPrimary
                                )
                            )
                        }
                    }

                    // Anniversary Number specifically for REMEMBRANCE
                    if (category == NoticeCategory.REMBERANCE) {
                        OutlinedTextField(
                            value = draft.anniversaryNumber,
                            onValueChange = { v -> onUpdateDraft { it.copy(anniversaryNumber = v) } },
                            label = { Text(if (isHi) "पुण्यतिथि संख्या (जैसे प्रथम / 1st / 5th)" else "Death Anniversary Number (e.g. 1st, 2nd, 5th)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_anniversary_number")
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("1st", "2nd", "3rd", "5th", "10th", "प्रथम").forEach { num ->
                                FilterChip(
                                    selected = draft.anniversaryNumber == num,
                                    onClick = { onUpdateDraft { it.copy(anniversaryNumber = num) } },
                                    label = { Text(num) }
                                )
                            }
                        }
                    }

                    // Relationship field (Shadmos, Malyun Side, Remembrance)
                    if (category == NoticeCategory.SHADMOS_AND_MASVAR ||
                        category == NoticeCategory.MOURNING_FROM_MALYUN_SIDE ||
                        category == NoticeCategory.REMBERANCE
                    ) {
                        OutlinedTextField(
                            value = draft.relationshipToFamily,
                            onValueChange = { v -> onUpdateDraft { it.copy(relationshipToFamily = v) } },
                            label = { Text(if (isHi) "संबंध (जैसे पिता, माता, बहन, बुआ)" else "Relationship (e.g. Father, Mother, Sister, Aunt)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (category == NoticeCategory.MOURNING_FROM_MALYUN_SIDE) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = draft.spouseRelationPrefix,
                                onValueChange = { v -> onUpdateDraft { it.copy(spouseRelationPrefix = v) } },
                                label = { Text("W/o / H/o") },
                                placeholder = { Text("W/o Shri") },
                                singleLine = true,
                                modifier = Modifier.weight(0.42f)
                            )
                            OutlinedTextField(
                                value = draft.spouseName,
                                onValueChange = { v -> onUpdateDraft { it.copy(spouseName = v) } },
                                label = { Text("Spouse Name") },
                                singleLine = true,
                                modifier = Modifier.weight(0.58f)
                            )
                        }
                        OutlinedTextField(
                            value = draft.parentsNames,
                            onValueChange = { v -> onUpdateDraft { it.copy(parentsNames = v) } },
                            label = { Text("Parents' Names (D/o or S/o)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        OutlinedTextField(
                            value = draft.fatherName,
                            onValueChange = { v -> onUpdateDraft { it.copy(fatherName = v) } },
                            label = { Text(if (isHi) "पिता का नाम" else "Father's Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = draft.spouseRelationPrefix,
                                onValueChange = { v -> onUpdateDraft { it.copy(spouseRelationPrefix = v) } },
                                label = { Text("Prefix") },
                                placeholder = { Text("W/o / H/o") },
                                singleLine = true,
                                modifier = Modifier.weight(0.36f)
                            )
                            OutlinedTextField(
                                value = draft.spouseName,
                                onValueChange = { v -> onUpdateDraft { it.copy(spouseName = v) } },
                                label = { Text(if (isHi) "पति / पत्नी का नाम" else "Husband's / Wife's Name") },
                                singleLine = true,
                                modifier = Modifier.weight(0.64f)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = draft.originallyFrom,
                        onValueChange = { v -> onUpdateDraft { it.copy(originallyFrom = v) } },
                        label = { Text(if (isHi) "मूल निवासी (गाँव, कस्बा, जिला)" else "Originally From (Village, Town, District)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = draft.presentAddress,
                        onValueChange = { v -> onUpdateDraft { it.copy(presentAddress = v) } },
                        label = { Text(if (isHi) "वर्तमान आवासीय पता" else "Present Residential Address") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draft.age,
                            onValueChange = { v -> onUpdateDraft { it.copy(age = v) } },
                            label = { Text(if (isHi) "आयु (वैकल्पिक)" else "Age (Optional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.38f)
                        )
                        OutlinedTextField(
                            value = draft.placeOfDemise,
                            onValueChange = { v -> onUpdateDraft { it.copy(placeOfDemise = v) } },
                            label = { Text(if (isHi) "निधन स्थान" else "Place of Demise") },
                            singleLine = true,
                            modifier = Modifier.weight(0.62f)
                        )
                    }

                    // Date of Demise + editable auto-calculated Day
                    DateAndDayInputRow(
                        dateLabel = if (isHi) "निधन की तिथि" else "Date of Demise",
                        dateValue = draft.dateOfDemise,
                        dayValue = draft.dayOfDemise,
                        onDateChange = { v -> onUpdateDraft { it.copy(dateOfDemise = v) } },
                        onDayChange = { v -> onUpdateDraft { it.copy(dayOfDemise = v) } },
                        onOpenDatePicker = { activeDateTarget = ActiveDateTarget.DEMISE_DATE },
                        testTagPrefix = "demise"
                    )
                }

                // SECTION 3: CEREMONY DETAILS
                FormSectionCard(
                    title = when (category) {
                        NoticeCategory.OBITUARY -> if (isHi) "3. दशगात्र क्रिया एवं शोक सभा विवरण" else "3. Tenth-Day Kriya & Assembly Details"
                        NoticeCategory.TENTH_DAY_KRIYE -> if (isHi) "3. दशगात्र क्रिया, घाट एवं शोक बैठक" else "3. Tenth Day Kriya, Ghat & Mourning Details"
                        NoticeCategory.CREMATION -> if (isHi) "3. अंतिम संस्कार विवरण" else "3. Cremation Ceremony Details"
                        NoticeCategory.REMBERANCE -> if (isHi) "3. पुण्यतिथि एवं प्रार्थना सभा विवरण" else "3. Death Anniversary & Gathering Details"
                        NoticeCategory.SHADMOS_AND_MASVAR -> if (isHi) "3. षडमास एवं मासवार तिथि व स्थान" else "3. Shadmos & Masvar Dates and Venue"
                        NoticeCategory.MOURNING_FROM_MALYUN_SIDE -> if (isHi) "3. शोक बैठक विवरण (वैकल्पिक)" else "3. Mourning & Gathering Details (Optional)"
                    },
                    accentColor = IconSaffron,
                    icon = Icons.Default.CalendarMonth
                ) {
                    val primaryDateLabel = when (category) {
                        NoticeCategory.SHADMOS_AND_MASVAR -> if (isHi) "षडमास की तिथि" else "Shadmos Date"
                        NoticeCategory.REMBERANCE -> if (isHi) "पुण्यतिथि की तारीख" else "Anniversary Date"
                        NoticeCategory.CREMATION -> if (isHi) "अंतिम संस्कार की तिथि" else "Cremation Date"
                        else -> if (isHi) "क्रिया / संस्कार की तिथि" else "Ceremony Date"
                    }

                    DateAndDayInputRow(
                        dateLabel = primaryDateLabel,
                        dateValue = draft.ceremonyDate,
                        dayValue = draft.ceremonyDay,
                        onDateChange = { v -> onUpdateDraft { it.copy(ceremonyDate = v) } },
                        onDayChange = { v -> onUpdateDraft { it.copy(ceremonyDay = v) } },
                        onOpenDatePicker = { activeDateTarget = ActiveDateTarget.CEREMONY_DATE },
                        testTagPrefix = "ceremony"
                    )

                    // Quick Traditional Ceremony Date Auto-Calculator from Date of Demise
                    val baseDemiseMillis = draft.dateOfDemiseUtcMillis
                        ?: DateDayUtils.parseDateStringToUtcMillis(draft.dateOfDemise)
                    if (baseDemiseMillis != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isHi) "निधन तिथि से स्वतः गणना:" else "Quick-calculate from Date of Demise:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaroonPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (category == NoticeCategory.OBITUARY || category == NoticeCategory.TENTH_DAY_KRIYE) {
                                    AssistChip(
                                        onClick = {
                                            val targetMs = DateDayUtils.addDaysUtcMillis(baseDemiseMillis, 9)
                                            val fmt = DateDayUtils.formatUtcDateMillis(targetMs, draft.language)
                                            onUpdateDraft {
                                                it.copy(
                                                    ceremonyDate = fmt.formattedDate,
                                                    ceremonyDay = fmt.dayOfWeek,
                                                    ceremonyDateUtcMillis = targetMs
                                                )
                                            }
                                        },
                                        label = { Text("10th Day (+9d)") },
                                        leadingIcon = {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaroonPrimary)
                                        },
                                        colors = AssistChipDefaults.assistChipColors(containerColor = PaperWhite)
                                    )
                                    AssistChip(
                                        onClick = {
                                            val targetMs = DateDayUtils.addDaysUtcMillis(baseDemiseMillis, 12)
                                            val fmt = DateDayUtils.formatUtcDateMillis(targetMs, draft.language)
                                            onUpdateDraft {
                                                it.copy(
                                                    ceremonyDate = fmt.formattedDate,
                                                    ceremonyDay = fmt.dayOfWeek,
                                                    ceremonyDateUtcMillis = targetMs
                                                )
                                            }
                                        },
                                        label = { Text("13th Day (+12d)") },
                                        colors = AssistChipDefaults.assistChipColors(containerColor = PaperWhite)
                                    )
                                }
                                if (category == NoticeCategory.SHADMOS_AND_MASVAR) {
                                    AssistChip(
                                        onClick = {
                                            val shadmosMs = DateDayUtils.addMonthsUtcMillis(baseDemiseMillis, 6)
                                            val masvarMs = DateDayUtils.addDaysUtcMillis(shadmosMs, 1)
                                            val fmtS = DateDayUtils.formatUtcDateMillis(shadmosMs, draft.language)
                                            val fmtM = DateDayUtils.formatUtcDateMillis(masvarMs, draft.language)
                                            onUpdateDraft {
                                                it.copy(
                                                    ceremonyDate = fmtS.formattedDate,
                                                    ceremonyDay = fmtS.dayOfWeek,
                                                    ceremonyDateUtcMillis = shadmosMs,
                                                    secondaryCeremonyDate = fmtM.formattedDate,
                                                    secondaryCeremonyDay = fmtM.dayOfWeek
                                                )
                                            }
                                        },
                                        label = { Text("Auto-fill 6 Months (Shadmos & Masvar)") },
                                        leadingIcon = {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaroonPrimary)
                                        },
                                        colors = AssistChipDefaults.assistChipColors(containerColor = PaperWhite)
                                    )
                                }
                                if (category == NoticeCategory.REMBERANCE) {
                                    AssistChip(
                                        onClick = {
                                            val annivMs = DateDayUtils.addMonthsUtcMillis(baseDemiseMillis, 12)
                                            val fmt = DateDayUtils.formatUtcDateMillis(annivMs, draft.language)
                                            onUpdateDraft {
                                                it.copy(
                                                    ceremonyDate = fmt.formattedDate,
                                                    ceremonyDay = fmt.dayOfWeek,
                                                    ceremonyDateUtcMillis = annivMs
                                                )
                                            }
                                        },
                                        label = { Text("1 Year Anniversary") },
                                        leadingIcon = {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaroonPrimary)
                                        },
                                        colors = AssistChipDefaults.assistChipColors(containerColor = PaperWhite)
                                    )
                                }
                            }
                        }
                    }

                    if (category == NoticeCategory.SHADMOS_AND_MASVAR) {
                        DateAndDayInputRow(
                            dateLabel = if (isHi) "मासवार की तिथि" else "Masvar Date",
                            dateValue = draft.secondaryCeremonyDate,
                            dayValue = draft.secondaryCeremonyDay,
                            onDateChange = { v -> onUpdateDraft { it.copy(secondaryCeremonyDate = v) } },
                            onDayChange = { v -> onUpdateDraft { it.copy(secondaryCeremonyDay = v) } },
                            onOpenDatePicker = { activeDateTarget = ActiveDateTarget.SECONDARY_CEREMONY_DATE },
                            testTagPrefix = "masvar"
                        )
                    }

                    // Ceremony Time with Material 3 TimePicker
                    OutlinedTextField(
                        value = draft.ceremonyTime,
                        onValueChange = { v -> onUpdateDraft { it.copy(ceremonyTime = v) } },
                        label = { Text(if (isHi) "संस्कार का समय" else "Ceremony Time") },
                        placeholder = { Text("e.g. 10:30 AM") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(
                                onClick = { showTimePicker = true },
                                modifier = Modifier.testTag("open_time_picker")
                            ) {
                                Icon(Icons.Default.Schedule, contentDescription = "Pick time", tint = MaroonPrimary)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_ceremony_time")
                    )

                    val venueLabel = when (category) {
                        NoticeCategory.TENTH_DAY_KRIYE -> if (isHi) "क्रिया घाट / स्थल एवं पूरा पता" else "Kriya Ghat / Venue & Complete Address"
                        NoticeCategory.CREMATION -> if (isHi) "श्मशान घाट / अंतिम संस्कार स्थल" else "Cremation Ground & Address"
                        NoticeCategory.SHADMOS_AND_MASVAR -> if (isHi) "संस्कार स्थल / पूरा आवासीय पता" else "Complete Residential Address / Venue"
                        else -> if (isHi) "संस्कार / सभा स्थल" else "Ceremony Venue"
                    }
                    OutlinedTextField(
                        value = draft.ceremonyVenue,
                        onValueChange = { v -> onUpdateDraft { it.copy(ceremonyVenue = v) } },
                        label = { Text(venueLabel) },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_ceremony_venue")
                    )

                    if (category == NoticeCategory.OBITUARY ||
                        category == NoticeCategory.TENTH_DAY_KRIYE ||
                        category == NoticeCategory.CREMATION
                    ) {
                        OutlinedTextField(
                            value = draft.assemblyAddress,
                            onValueChange = { v -> onUpdateDraft { it.copy(assemblyAddress = v) } },
                            label = {
                                Text(
                                    if (category == NoticeCategory.CREMATION) "Assembly / Procession Starting Point (Optional)"
                                    else "Assembly Address"
                                )
                            },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (category != NoticeCategory.CREMATION && category != NoticeCategory.REMBERANCE) {
                        OutlinedTextField(
                            value = draft.mourningVenue,
                            onValueChange = { v -> onUpdateDraft { it.copy(mourningVenue = v) } },
                            label = { Text(if (isHi) "शोक बैठक स्थल" else "Mourning Venue") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // SECTION 4: FAMILY MEMBERS, KHANDAN & CONTACTS
                FormSectionCard(
                    title = if (isHi) "4. शोकाकुल परिवार एवं संपर्क" else "4. Family Members, Khandan & Contacts",
                    accentColor = IconBlue,
                    icon = Icons.Default.Groups
                ) {
                    Text(
                        text = if (isHi) "परिवार के सदस्य एवं संबंध" else "Family Members & Relationships",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = IconBlue
                    )

                    draft.familyMembers.forEachIndexed { idx, entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = entry.relationship,
                                onValueChange = { rel -> onUpdateFamilyMember(entry.id, rel, entry.names) },
                                label = { Text("Relationship") },
                                singleLine = true,
                                modifier = Modifier.weight(0.44f)
                            )
                            OutlinedTextField(
                                value = entry.names,
                                onValueChange = { names -> onUpdateFamilyMember(entry.id, entry.relationship, names) },
                                label = { Text("Name(s)") },
                                modifier = Modifier
                                    .weight(0.56f)
                                    .testTag("family_member_names_$idx")
                            )
                            IconButton(
                                onClick = { onRemoveFamilyMember(entry.id) },
                                modifier = Modifier.padding(top = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Remove family member",
                                    tint = CharcoalMuted
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onAddFamilyMember,
                        border = BorderStroke(1.dp, BlushBorder),
                        modifier = Modifier.testTag("add_family_member_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = MaroonPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add More Family Members", color = MaroonPrimary)
                    }

                    if (category == NoticeCategory.TENTH_DAY_KRIYE || category == NoticeCategory.REMBERANCE) {
                        OutlinedTextField(
                            value = draft.grandchildrenNames,
                            onValueChange = { v -> onUpdateDraft { it.copy(grandchildrenNames = v) } },
                            label = { Text(if (isHi) "पोते-पोतियाँ / नाती-नातिन" else "Grandchildren Names") },
                            minLines = 1,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = draft.deeplyMissedBy,
                        onValueChange = { v -> onUpdateDraft { it.copy(deeplyMissedBy = v) } },
                        label = { Text(if (isHi) "शोकाकुल एवं स्मृतिशेष (अतिरिक्त नाम)" else "Deeply Missed & Remembered By (Additional Names)") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = draft.khandanName,
                        onValueChange = { v -> onUpdateDraft { it.copy(khandanName = v) } },
                        label = {
                            Text(
                                if (category == NoticeCategory.MOURNING_FROM_MALYUN_SIDE) "Samast Family / Khandan Name (e.g. Samast Raina Parivar)"
                                else "Family / Community / Khandan Name"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (category == NoticeCategory.CREMATION || category == NoticeCategory.OBITUARY) {
                        OutlinedTextField(
                            value = draft.businessOrFamilyInfo,
                            onValueChange = { v -> onUpdateDraft { it.copy(businessOrFamilyInfo = v) } },
                            label = { Text("Business / Firm Name & Address (Optional)") },
                            minLines = 1,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isHi) "संपर्क व्यक्ति एवं मोबाइल नंबर" else "Contact Persons & Mobile Numbers",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaroonPrimary
                    )

                    draft.contacts.forEachIndexed { idx, entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = entry.contactPerson,
                                onValueChange = { p -> onUpdateContact(entry.id, p, entry.phoneNumber) },
                                label = { Text("Contact Person") },
                                singleLine = true,
                                modifier = Modifier.weight(0.45f)
                            )
                            OutlinedTextField(
                                value = entry.phoneNumber,
                                onValueChange = { ph -> onUpdateContact(entry.id, entry.contactPerson, ph) },
                                label = { Text("Mobile Number") },
                                leadingIcon = {
                                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaroonPrimary)
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(0.55f)
                                    .testTag("contact_phone_$idx")
                            )
                            if (draft.contacts.size > 1) {
                                IconButton(onClick = { onRemoveContact(entry.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Remove contact", tint = CharcoalMuted)
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onAddContact,
                        border = BorderStroke(1.dp, BlushBorder),
                        modifier = Modifier.testTag("add_phone_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = MaroonPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add More Mobile Numbers", color = MaroonPrimary)
                    }
                }

                // SECTION 5: PERSONAL MESSAGE / TRIBUTE / PRAYER
                FormSectionCard(
                    title = when (category) {
                        NoticeCategory.REMBERANCE -> if (isHi) "5. भावपूर्ण श्रद्धांजलि संदेश / उद्धरण" else "5. Memorial Tribute Message or Quotation"
                        NoticeCategory.SHADMOS_AND_MASVAR -> if (isHi) "5. व्यक्तिगत श्रद्धांजलि संदेश" else "5. Personal Tribute / Prayer"
                        else -> if (isHi) "5. प्रार्थना या व्यक्तिगत संदेश (वैकल्पिक)" else "5. Personal Message, Prayer or Quotation (Optional)"
                    },
                    accentColor = IconViolet,
                    icon = Icons.Default.MenuBook
                ) {
                    OutlinedButton(
                        onClick = { showPrayerLibrary = true },
                        border = BorderStroke(1.2.dp, IconViolet),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_prayer_library_button")
                    ) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, tint = IconViolet, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isHi) "प्रार्थना, गीता श्लोक या श्रद्धांजलि चुनें" else "Choose from Prayer, Shloka & Tribute Library",
                            color = IconViolet,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedTextField(
                        value = draft.personalMessage,
                        onValueChange = { v -> onUpdateDraft { it.copy(personalMessage = v) } },
                        label = { Text(if (isHi) "संदेश या प्रार्थना लिखें..." else "Write personal tribute, prayer, or quotation...") },
                        minLines = if (category == NoticeCategory.REMBERANCE || category == NoticeCategory.SHADMOS_AND_MASVAR) 4 else 2,
                        maxLines = 8,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_personal_message")
                    )
                }

                // SECTION 6: LOCATION DETAILS (GOOGLE MAPS & QR CODE — ALL SIX CATEGORIES)
                FormSectionCard(
                    title = if (isHi) "6. स्थान विवरण (Google Maps एवं QR कोड)" else "6. LOCATION DETAILS (Google Maps & QR Code)",
                    accentColor = IconEmerald,
                    icon = Icons.Default.LocationOn
                ) {
                    Text(
                        text = "Pick each venue on the interactive map to embed a clickable Google Maps navigation link and scannable QR code in the final notice. Manual address entry also works offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CharcoalMuted
                    )

                    draft.locations.forEachIndexed { idx, loc ->
                        LocationEntryCard(
                            location = loc,
                            onUpdate = onUpdateLocation,
                            onPickOnMap = { onPickLocationOnMap(loc.id) },
                            onRemove = { onRemoveLocation(loc.id) },
                            testTagIndex = idx
                        )
                    }

                    OutlinedButton(
                        onClick = { onAddLocation("Additional Venue") },
                        border = BorderStroke(1.2.dp, IconEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_location_button")
                    ) {
                        Icon(Icons.Default.AddLocationAlt, contentDescription = null, tint = IconEmerald, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Add Another Location", color = IconEmerald, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
    }
}

@Composable
private fun FormSectionCard(
    title: String,
    accentColor: Color = MaroonPrimary,
    icon: ImageVector? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = PaperWhite.copy(alpha = 0.96f)),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.38f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (icon != null) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accentColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = accentColor,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            content()
        }
    }
}

@Composable
private fun DateAndDayInputRow(
    dateLabel: String,
    dateValue: String,
    dayValue: String,
    onDateChange: (String) -> Unit,
    onDayChange: (String) -> Unit,
    onOpenDatePicker: () -> Unit,
    testTagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = dateValue,
            onValueChange = onDateChange,
            label = { Text(dateLabel) },
            placeholder = { Text("Tap calendar") },
            singleLine = true,
            trailingIcon = {
                IconButton(
                    onClick = onOpenDatePicker,
                    modifier = Modifier.testTag("${testTagPrefix}_date_picker_button")
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = "Pick $dateLabel", tint = MaroonPrimary)
                }
            },
            modifier = Modifier
                .weight(0.62f)
                .testTag("input_${testTagPrefix}_date")
        )
        OutlinedTextField(
            value = dayValue,
            onValueChange = onDayChange,
            label = { Text("Day") },
            placeholder = { Text("Auto") },
            singleLine = true,
            modifier = Modifier
                .weight(0.38f)
                .testTag("input_${testTagPrefix}_day")
        )
    }
}

@Composable
private fun LocationEntryCard(
    location: VenueLocation,
    onUpdate: (VenueLocation) -> Unit,
    onPickOnMap: () -> Unit,
    onRemove: () -> Unit,
    testTagIndex: Int
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = PaperWhite,
        border = BorderStroke(1.dp, BlushBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaroonPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = location.roleLabel.ifBlank { "Venue Location" },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaroonPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Remove location", tint = CharcoalMuted)
                }
            }

            OutlinedTextField(
                value = location.venueName,
                onValueChange = { onUpdate(location.copy(venueName = it)) },
                label = { Text("Venue Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("location_venue_name_$testTagIndex")
            )

            OutlinedTextField(
                value = location.completeAddress,
                onValueChange = { onUpdate(location.copy(completeAddress = it)) },
                label = { Text("Complete Address") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("location_address_$testTagIndex")
            )

            if (location.hasCoordinates()) {
                Surface(
                    color = SuccessGreen.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "GPS Pin Saved: ${"%.5f".format(Locale.US, location.latitude)}, ${"%.5f".format(Locale.US, location.longitude)} • QR Ready",
                        style = MaterialTheme.typography.labelSmall,
                        color = SuccessGreen,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Button(
                onClick = onPickOnMap,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BlushIconBg,
                    contentColor = MaroonPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pick_on_map_button_$testTagIndex")
            ) {
                Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (location.hasCoordinates()) "Adjust Pin on Interactive Map" else "Search & Drop Pin on Map",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
