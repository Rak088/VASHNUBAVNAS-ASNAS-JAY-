package com.example.community

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.auth.OBITURY_PAYEE_NUMBER
import com.example.auth.UpiPaymentHelper
import com.example.notice.QrCodeGenerator
import com.example.ui.SacredShivBackdrop
import com.example.ui.theme.BlushBorder
import com.example.ui.theme.BlushCardBg
import com.example.ui.theme.CharcoalMuted
import com.example.ui.theme.DangerRed
import com.example.ui.theme.GoldWarm
import com.example.ui.theme.IconBlue
import com.example.ui.theme.IconEmerald
import com.example.ui.theme.IconSaffron
import com.example.ui.theme.IconTeal
import com.example.ui.theme.IconViolet
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MaroonPrimary
import com.example.ui.theme.PaperWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminConsoleScreen(
    currentConfig: AppLiveConfig,
    publicNotices: List<PublicNotice>,
    commentsByNoticeId: Map<String, List<NoticeComment>> = emptyMap(),
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveConfig: (AppLiveConfig) -> Unit,
    onEditNotice: (noticeId: String, heading: String, deceasedName: String, bodyText: String, cityOrArea: String, contactNumbers: String) -> Unit = { _, _, _, _, _, _ -> },
    onTogglePinNotice: (PublicNotice) -> Unit,
    onDeleteNotice: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var editingNotice by remember { mutableStateOf<PublicNotice?>(null) }

    editingNotice?.let { target ->
        AdminEditPublicNoticeDialog(
            notice = target,
            onDismiss = { editingNotice = null },
            onSave = { heading, name, body, city, contacts ->
                onEditNotice(target.documentId, heading, name, body, city, contacts)
                editingNotice = null
            }
        )
    }

    var announcementActive by remember { mutableStateOf(currentConfig.announcementActive) }
    var announcementTitle by remember { mutableStateOf(currentConfig.announcementTitle) }
    var announcementMessage by remember { mutableStateOf(currentConfig.announcementMessage) }
    var latestVersionName by remember { mutableStateOf(currentConfig.latestVersionName) }
    var latestVersionCodeText by remember { mutableStateOf(currentConfig.latestVersionCode.toString()) }
    var updateNotes by remember { mutableStateOf(currentConfig.updateNotes) }
    var playStoreUrl by remember { mutableStateOf(currentConfig.playStoreUrl.ifBlank { DEFAULT_PLAY_STORE_URL }) }
    var supportMessage by remember { mutableStateOf(currentConfig.supportMessage) }
    var gpayUpiId by remember { mutableStateOf(currentConfig.gpayUpiId) }
    var gpayQrPayload by remember { mutableStateOf(currentConfig.gpayQrPayload) }

    LaunchedEffect(currentConfig.updatedAt) {
        announcementActive = currentConfig.announcementActive
        announcementTitle = currentConfig.announcementTitle
        announcementMessage = currentConfig.announcementMessage
        latestVersionName = currentConfig.latestVersionName
        latestVersionCodeText = currentConfig.latestVersionCode.toString()
        updateNotes = currentConfig.updateNotes
        playStoreUrl = currentConfig.playStoreUrl.ifBlank { DEFAULT_PLAY_STORE_URL }
        supportMessage = currentConfig.supportMessage
        gpayUpiId = currentConfig.gpayUpiId
        gpayQrPayload = currentConfig.gpayQrPayload
    }

    // Zero-permission Photo Picker to scan Admin's Google Pay QR screenshot
    val qrImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                val bmp = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
                val decoded = bmp?.let { QrCodeGenerator.decodeQrFromBitmap(it) }
                bmp?.recycle()
                if (!decoded.isNullOrBlank() && decoded.startsWith("upi://pay", ignoreCase = true)) {
                    gpayQrPayload = decoded.take(400)
                    val extractedPa = UpiPaymentHelper.resolveActivePayeeVpa(decoded, "")
                    if (UpiPaymentHelper.isValidVpa(extractedPa)) {
                        gpayUpiId = extractedPa
                    }
                    Toast.makeText(
                        context,
                        "Google Pay QR decoded! Tap 'Publish Live Updates' below to push it to all users.",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        "Could not detect a valid Google Pay UPI QR in that image. You can also enter your UPI ID below.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (_: Exception) {
                Toast.makeText(context, "Unable to read selected QR image.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val previewQrPayload = remember(gpayQrPayload, gpayUpiId) {
        UpiPaymentHelper.resolvePaymentQrPayload(gpayQrPayload, gpayUpiId)
    }
    val previewQrBitmap = remember(previewQrPayload) {
        QrCodeGenerator.generateGpayStyledQrBitmap(previewQrPayload, 360)
    }

    SacredShivBackdrop(scrimIntensity = 0.64f) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaroonPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Admin Update Console",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaroonPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = ADMIN_EMAIL,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = InkBlack
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Navigate back",
                            tint = MaroonPrimary
                        )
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
                    .widthIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Owner-Only Unlimited Access & Live Activity Overview
                val todayActivityCount = remember(publicNotices) { publicNotices.count { it.isPostedToday() } }
                val totalCommentsCount = remember(commentsByNoticeId) {
                    commentsByNoticeId.values.sumOf { it.size }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaroonPrimary,
                    border = BorderStroke(1.3.dp, GoldWarm),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_live_activity_overview_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = Color(0xFFFFE082),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Owner Free Unlimited Access",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PaperWhite
                                )
                                Text(
                                    text = "Only visible to $ADMIN_EMAIL — no trial limit or ₹100 fee",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFFE082)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Triple("Today", todayActivityCount.toString(), Color(0xFFFFE082)),
                                Triple("Notices", publicNotices.size.toString(), PaperWhite),
                                Triple("Comments", totalCommentsCount.toString(), Color(0xFFA5F3C6))
                            ).forEach { (label, count, color) ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = PaperWhite.copy(alpha = 0.14f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = count,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = color
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PaperWhite.copy(alpha = 0.9f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Card 0: Google Pay & Paytm Payment Configuration
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PaperWhite.copy(alpha = 0.96f),
                    border = BorderStroke(1.2.dp, IconBlue.copy(alpha = 0.45f)),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = IconBlue)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Google Pay & Paytm Payment QR",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = IconBlue
                            )
                        }
                        Text(
                            text = "Upload your Google Pay QR screenshot or enter your UPI ID. Both this barcode and Paytm / Google Pay number $OBITURY_PAYEE_NUMBER are shown whenever users start the ₹100 deposit.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CharcoalMuted
                        )

                        if (previewQrBitmap != null) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = previewQrBitmap.asImageBitmap(),
                                    contentDescription = "Active Google Pay payment QR barcode preview",
                                    modifier = Modifier
                                        .size(164.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White)
                                        .padding(6.dp)
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                qrImagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            border = BorderStroke(1.2.dp, MaroonPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("admin_upload_gpay_qr_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = null,
                                tint = MaroonPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Upload Google Pay QR Screenshot",
                                color = MaroonPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedTextField(
                            value = gpayUpiId,
                            onValueChange = { if (it.length <= 120) gpayUpiId = it.trim() },
                            label = { Text("Google Pay UPI ID (Optional)") },
                            placeholder = { Text("e.g. yourname@okaxis") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Card 1: Live Broadcast Announcement to All Users
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PaperWhite.copy(alpha = 0.96f),
                    border = BorderStroke(1.2.dp, IconSaffron.copy(alpha = 0.45f)),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Campaign, contentDescription = null, tint = IconSaffron)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Live Broadcast Banner",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = IconSaffron
                                )
                            }
                            Switch(
                                checked = announcementActive,
                                onCheckedChange = { announcementActive = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = IconSaffron)
                            )
                        }
                        Text(
                            text = "Shown instantly on the Home screen of every user who has installed Vasnubawans Asnas Jay.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CharcoalMuted
                        )
                        OutlinedTextField(
                            value = announcementTitle,
                            onValueChange = { if (it.length <= 100) announcementTitle = it },
                            label = { Text("Announcement Headline") },
                            placeholder = { Text("e.g. Important Community Update") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = announcementMessage,
                            onValueChange = { if (it.length <= 500) announcementMessage = it },
                            label = { Text("Announcement Message") },
                            placeholder = { Text("Write a live notice or message for all users...") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = supportMessage,
                            onValueChange = { if (it.length <= 240) supportMessage = it },
                            label = { Text("Support / Community Note (Optional)") },
                            placeholder = { Text("e.g. Community support information") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Card 2: Google Play Store App Update Alert
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PaperWhite.copy(alpha = 0.96f),
                    border = BorderStroke(1.2.dp, IconEmerald.copy(alpha = 0.45f)),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = IconEmerald)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Play Store App Update Alert",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = IconEmerald
                            )
                        }
                        Text(
                            text = "Installed build: v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE}). When you upload a newer release to Google Play, raise the version code below to notify all users to update.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CharcoalMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = latestVersionName,
                                onValueChange = { if (it.length <= 24) latestVersionName = it },
                                label = { Text("Version Name") },
                                placeholder = { Text("1.1") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = latestVersionCodeText,
                                onValueChange = { next ->
                                    latestVersionCodeText = next.filter { it.isDigit() }.take(4)
                                },
                                label = { Text("Version Code") },
                                placeholder = { Text("2") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = updateNotes,
                            onValueChange = { if (it.length <= 400) updateNotes = it },
                            label = { Text("What's New Notes") },
                            placeholder = { Text("Describe improvements in the latest Play Store release") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = playStoreUrl,
                            onValueChange = { if (it.length <= 240) playStoreUrl = it },
                            label = { Text("Google Play Store Listing URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                val parsedCode = latestVersionCodeText.toIntOrNull()?.coerceIn(1, 9999)
                                    ?: BuildConfig.VERSION_CODE
                                onSaveConfig(
                                    AppLiveConfig(
                                        announcementTitle = announcementTitle,
                                        announcementMessage = announcementMessage,
                                        announcementActive = announcementActive,
                                        latestVersionName = latestVersionName,
                                        latestVersionCode = parsedCode,
                                        updateNotes = updateNotes,
                                        playStoreUrl = playStoreUrl,
                                        supportMessage = supportMessage,
                                        gpayUpiId = gpayUpiId,
                                        gpayQrPayload = gpayQrPayload,
                                        updatedByEmail = ADMIN_EMAIL
                                    )
                                )
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = MaroonPrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("admin_publish_updates_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = PaperWhite
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Publishing…")
                            } else {
                                Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Publish Live Updates to All Users", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Card 3: Moderate Public Community Notices
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PaperWhite,
                    border = BorderStroke(1.dp, BlushBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Moderate Public Notices (${publicNotices.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaroonPrimary
                        )
                        if (publicNotices.isEmpty()) {
                            Text(
                                text = "No community notices have been posted yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CharcoalMuted
                            )
                        } else {
                            publicNotices.take(40).forEachIndexed { idx, notice ->
                                val commentCount = commentsByNoticeId[notice.documentId]?.size ?: 0
                                if (idx > 0) HorizontalDivider(color = BlushBorder.copy(alpha = 0.6f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = notice.deceasedName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = InkBlack,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${notice.resolvedCategory().displayTitle} • $commentCount comments • ${notice.cityOrArea.ifBlank { "Community" }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CharcoalMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { editingNotice = notice },
                                        modifier = Modifier.testTag("admin_edit_notice_${notice.documentId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Edit notice",
                                            tint = IconBlue
                                        )
                                    }
                                    IconButton(onClick = { onTogglePinNotice(notice) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.PushPin,
                                            contentDescription = if (notice.pinned) "Unpin" else "Pin to top",
                                            tint = if (notice.pinned) GoldWarm else CharcoalMuted
                                        )
                                    }
                                    IconButton(onClick = { onDeleteNotice(notice.documentId) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remove notice",
                                            tint = DangerRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Card 4: Google Play Store Package Info
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PaperWhite.copy(alpha = 0.96f),
                    border = BorderStroke(1.2.dp, IconTeal.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Google Play Release Info",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = IconTeal
                        )
                        Text(
                            text = "Package ID: ${BuildConfig.APPLICATION_ID}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkBlack
                        )
                        Text(
                            text = "Current Version: ${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall,
                            color = CharcoalMuted
                        )
                        Text(
                            text = "Export the signed Android App Bundle (.aab) from AI Studio and upload it to Google Play Console under your developer account to distribute updates to everyone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CharcoalMuted
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
fun AdminEditPublicNoticeDialog(
    notice: PublicNotice,
    onDismiss: () -> Unit,
    onSave: (heading: String, deceasedName: String, bodyText: String, cityOrArea: String, contactNumbers: String) -> Unit
) {
    var heading by remember(notice.documentId) { mutableStateOf(notice.heading) }
    var deceasedName by remember(notice.documentId) { mutableStateOf(notice.deceasedName) }
    var bodyText by remember(notice.documentId) { mutableStateOf(notice.bodyText) }
    var cityOrArea by remember(notice.documentId) { mutableStateOf(notice.cityOrArea) }
    var contactNumbers by remember(notice.documentId) { mutableStateOf(notice.contactNumbers) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PaperWhite,
        title = {
            Text(
                text = "Edit Published Notice (Live)",
                color = MaroonPrimary,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = heading,
                    onValueChange = { if (it.length <= 160) heading = it },
                    label = { Text("Heading") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deceasedName,
                    onValueChange = { if (it.length <= 120) deceasedName = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bodyText,
                    onValueChange = { if (it.length <= 3500) bodyText = it },
                    label = { Text("Full Notice Output Text") },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cityOrArea,
                    onValueChange = { if (it.length <= 120) cityOrArea = it },
                    label = { Text("City / Area") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contactNumbers,
                    onValueChange = { if (it.length <= 160) contactNumbers = it },
                    label = { Text("Contact Numbers") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(heading, deceasedName, bodyText, cityOrArea, contactNumbers) },
                enabled = heading.isNotBlank() && deceasedName.isNotBlank() && bodyText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = MaroonPrimary),
                modifier = Modifier.testTag("admin_save_edited_notice_button")
            ) {
                Text("Save Live Update", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = CharcoalMuted)
            }
        }
    )
}
