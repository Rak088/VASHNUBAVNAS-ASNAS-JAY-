package com.example.community

import android.Manifest
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.ObituryBottomNavigationBar
import com.example.ui.ObituryNavTab
import com.example.ui.SacredShivBackdrop
import com.example.ui.categoryAppIconSpec
import com.example.ui.categoryGradientColors
import com.example.ui.theme.BlushBorder
import com.example.ui.theme.CharcoalMuted
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.CormorantGaramondFontFamily
import com.example.ui.theme.DangerRed
import com.example.ui.theme.GoldWarm
import com.example.ui.theme.IconAmber
import com.example.ui.theme.IconBlue
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MaroonPrimary
import com.example.ui.theme.MerriweatherFontFamily
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SacredGoldGlow
import com.example.ui.theme.SuccessGreen
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun PublicNoticesScreen(
    notices: List<PublicNotice>,
    savedNoticesCount: Int,
    currentUid: String,
    isSignedIn: Boolean = false,
    isAdmin: Boolean,
    commentsByNoticeId: Map<String, List<NoticeComment>> = emptyMap(),
    postingCommentNoticeId: String? = null,
    onObserveNoticeComments: (String) -> Unit = {},
    onPostComment: (noticeId: String, authorName: String, message: String, onDone: (Boolean) -> Unit) -> Unit = { _, _, _, _ -> },
    onDeleteComment: (noticeId: String, commentId: String) -> Unit = { _, _ -> },
    onSelectCreateTab: () -> Unit,
    onSelectSavedTab: () -> Unit,
    onEditNotice: (noticeId: String, heading: String, deceasedName: String, bodyText: String, cityOrArea: String, contactNumbers: String) -> Unit = { _, _, _, _, _, _ -> },
    onTogglePin: (PublicNotice) -> Unit,
    onDeleteNotice: (String) -> Unit
) {
    BackHandler(onBack = onSelectCreateTab)

    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var pendingDeleteNotice by remember { mutableStateOf<PublicNotice?>(null) }
    var editingNotice by remember { mutableStateOf<PublicNotice?>(null) }
    var expandedPhotoState by remember { mutableStateOf<Pair<ImageBitmap, String>?>(null) }
    var guestName by remember(context) { mutableStateOf(DeviceIdentityStore.getSavedGuestName(context)) }
    var alertsEnabled by remember {
        mutableStateOf(
            PublicNotificationHelper.areAlertsEnabled(context) &&
                PublicNotificationHelper.hasNotificationPermission(context)
        )
    }

    val todayCount = remember(notices) { notices.count { it.isPostedToday() } }

    val filteredNotices = remember(notices, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            notices
        } else {
            notices.filter { item ->
                item.deceasedName.lowercase().contains(q) ||
                    item.heading.lowercase().contains(q) ||
                    item.resolvedCategory().displayTitle.lowercase().contains(q) ||
                    item.cityOrArea.lowercase().contains(q) ||
                    item.ceremonySummary.lowercase().contains(q) ||
                    item.bodyText.lowercase().contains(q)
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            PublicNotificationHelper.setAlertsEnabled(context, true)
            alertsEnabled = true
            PublicNotificationHelper.postDailyActivityDigest(
                context = context,
                totalNotices = notices.size,
                todayNotices = todayCount
            )
            Toast.makeText(
                context,
                "Public daily page alerts enabled! You will be notified of new updates.",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            alertsEnabled = false
            Toast.makeText(
                context,
                "Notification permission denied. Enable notifications in Settings to receive daily public alerts.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun handleToggleNotifications() {
        if (alertsEnabled) {
            PublicNotificationHelper.setAlertsEnabled(context, false)
            alertsEnabled = false
            Toast.makeText(context, "Public page notifications paused.", Toast.LENGTH_SHORT).show()
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !PublicNotificationHelper.hasNotificationPermission(context)
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                PublicNotificationHelper.setAlertsEnabled(context, true)
                alertsEnabled = true
                PublicNotificationHelper.postDailyActivityDigest(
                    context = context,
                    totalNotices = notices.size,
                    todayNotices = todayCount
                )
                Toast.makeText(
                    context,
                    "Public alerts ON! Daily activity notification sent.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun sharePublicNotice(notice: PublicNotice) {
        val shareText = buildString {
            appendLine(notice.bodyText)
            if (notice.mapsUrl.isNotBlank()) {
                appendLine()
                appendLine("Venue Directions: ${notice.mapsUrl}")
            }
            appendLine()
            append("Shared via Vasnubawans Asnas Jay App")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${notice.heading} — ${notice.deceasedName}")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "Share Memorial Notice"))
    }

    fun openVenueMap(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open Google Maps link.", Toast.LENGTH_SHORT).show()
        }
    }

    // Full-screen enlarged image viewer when a user taps a big centered notice image
    expandedPhotoState?.let { (bitmap, caption) ->
        Dialog(
            onDismissRequest = { expandedPhotoState = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { expandedPhotoState = null }
                    .padding(18.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = caption,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 560.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(2.dp, GoldWarm, RoundedCornerShape(14.dp))
                    )
                    if (caption.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = caption,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = CinzelFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = PaperWhite,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                IconButton(
                    onClick = { expandedPhotoState = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .background(PaperWhite.copy(alpha = 0.20f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close enlarged image",
                        tint = PaperWhite
                    )
                }
            }
        }
    }

    if (isAdmin) {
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
    }

    pendingDeleteNotice?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteNotice = null },
            containerColor = PaperWhite,
            title = { Text("Remove Public Notice?", color = MaroonPrimary) },
            text = {
                Text(
                    text = "Remove the public notice for \"${target.deceasedName}\" from Live Public Daily Pages?",
                    color = InkBlack
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteNotice(target.documentId)
                        pendingDeleteNotice = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteNotice = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    SacredShivBackdrop(scrimIntensity = 0.42f) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                ObituryBottomNavigationBar(
                    selectedTab = ObituryNavTab.PUBLIC_BOARD,
                    publicCount = notices.size,
                    savedCount = savedNoticesCount,
                    onSelectCreate = onSelectCreateTab,
                    onSelectPublic = {},
                    onSelectSaved = onSelectSavedTab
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
                        .widthIn(max = 640.dp)
                        .statusBarsPadding()
                ) {
                    // Clean frosted header card — no category option tabs, unified live feed for all 6 outputs
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = PaperWhite.copy(alpha = 0.95f),
                        border = BorderStroke(1.2.dp, SacredGoldGlow.copy(alpha = 0.65f)),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Live Public Daily Pages",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaroonPrimary
                                    )
                                    Text(
                                        text = "$todayCount Today • ${notices.size} Live • Free from Login",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = InkBlack
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    onClick = ::handleToggleNotifications,
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (alertsEnabled) SuccessGreen else IconAmber,
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.testTag("public_alerts_toggle_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (alertsEnabled) {
                                                Icons.Rounded.NotificationsActive
                                            } else {
                                                Icons.Rounded.NotificationsOff
                                            },
                                            contentDescription = if (alertsEnabled) "Alerts On" else "Enable Alerts",
                                            tint = PaperWhite,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (alertsEnabled) "Alerts ON" else "Notify Me",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = PaperWhite
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search published notices by name, city, or venue…", color = CharcoalMuted) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = IconBlue)
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = DangerRed)
                                        }
                                    }
                                },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = PaperWhite,
                                    unfocusedContainerColor = PaperWhite,
                                    focusedBorderColor = MaroonPrimary,
                                    unfocusedBorderColor = BlushBorder,
                                    focusedTextColor = InkBlack,
                                    unfocusedTextColor = InkBlack
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("public_notices_search_input")
                            )
                        }
                    }

                    // Unified Live Feed: Full Outputs + BIG Centered Uploaded Images from ALL 6 options + Inline Comments
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("public_notices_unified_feed"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        if (filteredNotices.isEmpty()) {
                            item(key = "empty_public_feed") {
                                EmptyPublicFeedCard(
                                    hasSearchFilter = searchQuery.isNotBlank(),
                                    onCreateNotice = onSelectCreateTab
                                )
                            }
                        } else {
                            items(filteredNotices, key = { it.documentId }) { item ->
                                LaunchedEffect(item.documentId) {
                                    onObserveNoticeComments(item.documentId)
                                }

                                val noticeComments = commentsByNoticeId[item.documentId].orEmpty()
                                FullPublicNoticeWithCommentsCard(
                                    notice = item,
                                    comments = noticeComments,
                                    currentUid = currentUid,
                                    isSignedIn = isSignedIn,
                                    guestName = guestName,
                                    onGuestNameChange = { updated ->
                                        guestName = updated
                                        DeviceIdentityStore.saveGuestName(context, updated)
                                    },
                                    canDelete = isAdmin || (isSignedIn && item.authorUid == currentUid),
                                    isAdmin = isAdmin,
                                    isPostingComment = postingCommentNoticeId == item.documentId,
                                    onExpandPhoto = { bmp, title ->
                                        expandedPhotoState = bmp to title
                                    },
                                    onPostComment = { authorName, msg, clearInput ->
                                        onPostComment(item.documentId, authorName, msg) { success ->
                                            if (success) clearInput()
                                        }
                                    },
                                    onDeleteComment = { commentId ->
                                        onDeleteComment(item.documentId, commentId)
                                    },
                                    onShare = { sharePublicNotice(item) },
                                    onOpenMap = if (item.mapsUrl.isNotBlank()) {
                                        { openVenueMap(item.mapsUrl) }
                                    } else null,
                                    onEdit = { editingNotice = item },
                                    onTogglePin = { onTogglePin(item) },
                                    onDelete = { pendingDeleteNotice = item }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyPublicFeedCard(
    hasSearchFilter: Boolean,
    onCreateNotice: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PaperWhite.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, BlushBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaroonPrimary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = null,
                    tint = MaroonPrimary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (hasSearchFilter) "No Matching Published Notices" else "No Published Notices Yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = InkBlack,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (hasSearchFilter) {
                    "Try clearing your search to view all published notices."
                } else {
                    "When any notice from the 6 options is published, its full output, big center image, and open public comments appear live right here (no login required)."
                },
                style = MaterialTheme.typography.bodySmall,
                color = CharcoalMuted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onCreateNotice,
                colors = ButtonDefaults.buttonColors(containerColor = MaroonPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Create & Publish Notice", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private data class ParsedNoticeOutput(
    val invocation: String,
    val heading: String,
    val subHeading: String,
    val bodyBlocks: List<String>
)

private fun parseFullNoticeOutput(notice: PublicNotice): ParsedNoticeOutput {
    val raw = notice.bodyText.trim()
    if (raw.isEmpty()) {
        return ParsedNoticeOutput(
            invocation = "",
            heading = notice.heading.ifBlank { notice.resolvedCategory().displayTitle },
            subHeading = notice.deceasedName,
            bodyBlocks = listOfNotNull(
                notice.ceremonySummary.takeIf { it.isNotBlank() },
                notice.cityOrArea.takeIf { it.isNotBlank() },
                notice.contactNumbers.takeIf { it.isNotBlank() }?.let { "Contact: $it" }
            )
        )
    }

    val lines = raw.lines()
    val dividerIndex = lines.indexOfFirst { line ->
        val trimmed = line.trim()
        trimmed.length >= 6 && trimmed.all { it == '─' || it == '-' || it == '—' || it == '=' }
    }

    if (dividerIndex >= 0) {
        val headerLines = lines.take(dividerIndex).map { it.trim() }.filter { it.isNotEmpty() }
        val bodyRaw = lines.drop(dividerIndex + 1).joinToString("\n").trim()
        val bodyBlocks = bodyRaw
            .split(Regex("\\n\\s*\\n"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val invocation = when {
            headerLines.size >= 2 && (
                headerLines[0].contains("OM", ignoreCase = true) ||
                    headerLines[0].contains("ॐ") ||
                    headerLines[0].contains("MEMORY", ignoreCase = true) ||
                    headerLines[0].contains("श्रद्धांजलि")
                ) -> headerLines[0]
            else -> ""
        }
        val remainingHeaders = if (invocation.isNotEmpty()) headerLines.drop(1) else headerLines
        val heading = remainingHeaders.firstOrNull().orEmpty()
            .ifBlank { notice.heading }
            .ifBlank { notice.resolvedCategory().displayTitle }
        val subHeading = remainingHeaders.drop(1).joinToString(" • ")

        return ParsedNoticeOutput(
            invocation = invocation,
            heading = heading,
            subHeading = subHeading,
            bodyBlocks = bodyBlocks
        )
    }

    val blocks = raw
        .split(Regex("\\n\\s*\\n"))
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    return ParsedNoticeOutput(
        invocation = "",
        heading = notice.heading.ifBlank { notice.resolvedCategory().displayTitle },
        subHeading = notice.deceasedName.takeIf { !raw.contains(it, ignoreCase = true) }.orEmpty(),
        bodyBlocks = blocks
    )
}

@Composable
private fun FullPublicNoticeWithCommentsCard(
    notice: PublicNotice,
    comments: List<NoticeComment>,
    currentUid: String,
    isSignedIn: Boolean,
    guestName: String,
    onGuestNameChange: (String) -> Unit,
    canDelete: Boolean,
    isAdmin: Boolean,
    isPostingComment: Boolean,
    onExpandPhoto: (ImageBitmap, String) -> Unit,
    onPostComment: (authorName: String, message: String, onClear: () -> Unit) -> Unit,
    onDeleteComment: (String) -> Unit,
    onShare: () -> Unit,
    onOpenMap: (() -> Unit)?,
    onEdit: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH) }
    val postedLabel = remember(notice.createdAt) {
        notice.createdAt?.toDate()?.let { dateFormatter.format(it) } ?: "Just now"
    }
    val isToday = remember(notice.createdAt) { notice.isPostedToday() }
    val resolvedCategory = remember(notice.category) { notice.resolvedCategory() }
    val (accentColor, accentEnd) = remember(resolvedCategory) {
        categoryGradientColors(resolvedCategory)
    }
    val categoryIconSpec = remember(resolvedCategory) {
        categoryAppIconSpec(resolvedCategory)
    }
    val parsedOutput = remember(notice.documentId, notice.bodyText, notice.heading, notice.deceasedName) {
        parseFullNoticeOutput(notice)
    }
    val decodedPhoto = remember(notice.photoBase64) {
        if (notice.photoBase64.isBlank()) {
            null
        } else {
            try {
                val bytes = Base64.decode(notice.photoBase64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("public_notice_card_${notice.documentId}"),
        colors = CardDefaults.cardColors(containerColor = PaperWhite.copy(alpha = 0.98f)),
        border = BorderStroke(
            if (notice.pinned) 2.dp else 1.2.dp,
            if (notice.pinned) GoldWarm else accentColor.copy(alpha = 0.45f)
        ),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Category & Actions Header Bar with matching glossy mobile app icon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(accentColor, accentEnd)))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .border(1.2.dp, PaperWhite.copy(alpha = 0.85f), RoundedCornerShape(9.dp))
                    ) {
                        Image(
                            painter = painterResource(id = categoryIconSpec.drawableRes),
                            contentDescription = resolvedCategory.displayTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = categoryIconSpec.cropScale,
                                    scaleY = categoryIconSpec.cropScale
                                )
                        )
                    }
                    Spacer(Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = resolvedCategory.displayTitle,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = PaperWhite
                            )
                            if (isToday) {
                                Surface(color = PaperWhite.copy(alpha = 0.22f), shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        text = "TODAY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFFE082),
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            if (notice.pinned) {
                                Surface(color = GoldWarm, shape = RoundedCornerShape(6.dp)) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PushPin,
                                            contentDescription = "Pinned",
                                            tint = PaperWhite,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(Modifier.width(2.dp))
                                        Text(
                                            text = "Pinned",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PaperWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = postedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = PaperWhite.copy(alpha = 0.88f)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onOpenMap != null) {
                        IconButton(onClick = onOpenMap, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Directions,
                                contentDescription = "Open venue directions",
                                tint = PaperWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(onClick = onShare, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share notice",
                            tint = PaperWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (isAdmin) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("public_admin_edit_${notice.documentId}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit notice",
                                tint = PaperWhite,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(onClick = onTogglePin, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = if (notice.pinned) "Unpin notice" else "Pin notice",
                                tint = if (notice.pinned) Color(0xFFFFE082) else PaperWhite.copy(alpha = 0.85f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    if (canDelete) {
                        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete notice",
                                tint = PaperWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // FULL NEWSPAPER MEMORIAL OUTPUT SHEET (Double-bordered, royal fonts, BIG centered image)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .border(2.dp, accentColor, RoundedCornerShape(12.dp))
                    .padding(4.dp)
                    .border(1.dp, GoldWarm.copy(alpha = 0.80f), RoundedCornerShape(9.dp))
                    .background(Color(0xFFFFFDF8), RoundedCornerShape(9.dp))
                    .padding(horizontal = 14.dp, vertical = 16.dp)
                    .testTag("full_notice_output_${notice.documentId}")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (parsedOutput.invocation.isNotBlank()) {
                        Text(
                            text = parsedOutput.invocation,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CinzelFontFamily,
                            color = accentColor,
                            textAlign = TextAlign.Center,
                            letterSpacing = 1.6.sp
                        )
                        Spacer(Modifier.height(4.dp))
                    }

                    Text(
                        text = parsedOutput.heading,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = CinzelFontFamily,
                            fontSize = 22.sp,
                            lineHeight = 28.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = InkBlack,
                        textAlign = TextAlign.Center
                    )

                    if (parsedOutput.subHeading.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = parsedOutput.subHeading,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = CormorantGaramondFontFamily,
                                fontSize = 18.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(
                        thickness = 1.5.dp,
                        color = accentColor.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth(0.72f)
                    )
                    Spacer(Modifier.height(14.dp))

                    // BIG CENTERED UPLOADED IMAGE FROM ANY OF THE 6 OPTIONS (Tap to Enlarge)
                    if (decodedPhoto != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(6.dp, RoundedCornerShape(14.dp))
                                .clip(RoundedCornerShape(14.dp))
                                .border(2.5.dp, accentColor, RoundedCornerShape(14.dp))
                                .padding(4.dp)
                                .border(1.5.dp, GoldWarm, RoundedCornerShape(11.dp))
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color(0xFFF6EFE6))
                                .clickable {
                                    onExpandPhoto(decodedPhoto, notice.deceasedName)
                                }
                                .testTag("big_center_uploaded_image_${notice.documentId}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = decodedPhoto,
                                contentDescription = "Photograph of ${notice.deceasedName}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 240.dp, max = 380.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = InkBlack.copy(alpha = 0.62f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ZoomIn,
                                        contentDescription = "Tap to enlarge image",
                                        tint = PaperWhite,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Tap to View",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PaperWhite,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        if (notice.deceasedName.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = notice.deceasedName,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = CinzelFontFamily,
                                    fontSize = 17.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = InkBlack,
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                    } else {
                        // Centered Ceremonial Category Artwork Medallion when no personal photo was attached
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .shadow(6.dp, RoundedCornerShape(22.dp))
                                .clip(RoundedCornerShape(22.dp))
                                .border(2.dp, GoldWarm, RoundedCornerShape(22.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = categoryIconSpec.drawableRes),
                                contentDescription = resolvedCategory.displayTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer(
                                        scaleX = categoryIconSpec.cropScale,
                                        scaleY = categoryIconSpec.cropScale
                                    )
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    // Full Notice Content — every single paragraph, mourner line, contact, and venue shown in full
                    if (parsedOutput.bodyBlocks.isEmpty()) {
                        if (notice.deceasedName.isNotBlank() && decodedPhoto == null) {
                            Text(
                                text = notice.deceasedName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CinzelFontFamily,
                                color = InkBlack,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            parsedOutput.bodyBlocks.forEach { block ->
                                val isQuote = block.startsWith("\"") && block.endsWith("\"")
                                val isVenueBlock = block.startsWith("VENUE LOCATION", ignoreCase = true)
                                val isContactLine = block.startsWith("RSVP:", ignoreCase = true) ||
                                    block.startsWith("Mobile", ignoreCase = true) ||
                                    block.startsWith("Contact", ignoreCase = true) ||
                                    block.startsWith("Phone:", ignoreCase = true) ||
                                    block.startsWith("संपर्क") ||
                                    block.startsWith("मोबाइल") ||
                                    block.startsWith("फोन:")

                                when {
                                    isVenueBlock -> {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = accentColor.copy(alpha = 0.06f),
                                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = block,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkBlack,
                                                lineHeight = 19.sp,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }

                                    isQuote -> {
                                        Text(
                                            text = block,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = CormorantGaramondFontFamily,
                                                fontSize = 17.sp,
                                                lineHeight = 23.sp
                                            ),
                                            fontStyle = FontStyle.Italic,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentColor,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    isContactLine -> {
                                        Text(
                                            text = block,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = InkBlack,
                                            lineHeight = 21.sp,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    else -> {
                                        Text(
                                            text = block,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = MerriweatherFontFamily,
                                                fontSize = 13.5.sp,
                                                lineHeight = 22.sp
                                            ),
                                            color = InkBlack,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (onOpenMap != null) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onOpenMap,
                            border = BorderStroke(1.2.dp, IconBlue),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Directions,
                                contentDescription = null,
                                tint = IconBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Get Venue Directions (Google Maps)",
                                color = IconBlue,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = accentColor.copy(alpha = 0.25f))

            // INLINE COMMENTS & CONDOLENCES DIRECTLY BELOW THE FULL OUTPUT (for all 6 published options)
            InlineNoticeCommentsSection(
                notice = notice,
                accentColor = accentColor,
                comments = comments,
                currentUid = currentUid,
                isSignedIn = isSignedIn,
                guestName = guestName,
                onGuestNameChange = onGuestNameChange,
                isAdmin = isAdmin,
                isPosting = isPostingComment,
                onPostComment = onPostComment,
                onDeleteComment = onDeleteComment
            )
        }
    }
}
