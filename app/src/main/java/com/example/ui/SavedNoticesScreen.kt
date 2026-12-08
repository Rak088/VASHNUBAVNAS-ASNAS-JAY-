package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import androidx.compose.ui.graphics.Color
import com.example.data.NoticeCategory
import com.example.data.NoticeDraft
import com.example.ui.theme.BlushBorder
import com.example.ui.theme.BlushCardBg
import com.example.ui.theme.BlushIconBg
import com.example.ui.theme.CharcoalMuted
import com.example.ui.theme.DangerRed
import com.example.ui.theme.IconBlue
import com.example.ui.theme.IconEmerald
import com.example.ui.theme.IconTeal
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MaroonPrimary
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SacredGoldGlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SavedNoticesScreen(
    notices: List<NoticeDraft>,
    publicNoticesCount: Int = 0,
    onSelectCreateTab: () -> Unit,
    onSelectPublicTab: () -> Unit = {},
    onOpenPreview: (NoticeDraft) -> Unit,
    onEditNotice: (NoticeDraft) -> Unit,
    onDuplicateNotice: (NoticeDraft) -> Unit,
    onDeleteNotice: (Long) -> Unit
) {
    BackHandler(onBack = onSelectCreateTab)

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<NoticeCategory?>(null) }
    var pendingDeleteNotice by remember { mutableStateOf<NoticeDraft?>(null) }

    val filteredNotices = remember(notices, searchQuery, selectedCategory) {
        notices.filter { draft ->
            val matchesCategory = selectedCategory == null || draft.category == selectedCategory
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                draft.deceasedName.lowercase().contains(q) ||
                draft.category.displayTitle.lowercase().contains(q) ||
                draft.khandanName.lowercase().contains(q) ||
                draft.presentAddress.lowercase().contains(q)
            matchesCategory && matchesQuery
        }
    }

    pendingDeleteNotice?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteNotice = null },
            containerColor = PaperWhite,
            title = { Text("Delete Saved Notice?", color = MaroonPrimary) },
            text = {
                Text(
                    text = "Are you sure you want to permanently delete the ${target.category.displayTitle} notice for \"${target.deceasedName.ifBlank { "Unnamed" }}\"?",
                    color = InkBlack
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteNotice(target.id)
                        pendingDeleteNotice = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteNotice = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    SacredShivBackdrop(scrimIntensity = 0.56f) {
    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            ObituryBottomNavigationBar(
                selectedTab = ObituryNavTab.SAVED,
                publicCount = publicNoticesCount,
                savedCount = notices.size,
                onSelectCreate = onSelectCreateTab,
                onSelectPublic = onSelectPublicTab,
                onSelectSaved = {}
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
                // Crisp frosted header card over Shiv Shankar background
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PaperWhite.copy(alpha = 0.94f),
                    border = BorderStroke(1.2.dp, SacredGoldGlow.copy(alpha = 0.55f)),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "My Saved Notices",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = IconEmerald
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "Stored securely on your phone — edit, duplicate, or re-share anytime",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = InkBlack
                        )
                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search by deceased person's name...", color = CharcoalMuted) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = IconEmerald) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear search", tint = DangerRed)
                                    }
                                }
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = PaperWhite,
                                unfocusedContainerColor = PaperWhite,
                                focusedBorderColor = IconEmerald,
                                unfocusedBorderColor = BlushBorder,
                                focusedTextColor = InkBlack,
                                unfocusedTextColor = InkBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("saved_notices_search_input")
                        )
                    }
                }

                // Category Filter Chips with matching category colors
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("All (${notices.size})", fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = PaperWhite.copy(alpha = 0.94f),
                                labelColor = IconEmerald,
                                selectedContainerColor = IconEmerald,
                                selectedLabelColor = PaperWhite
                            )
                        )
                    }
                    items(NoticeCategory.entries) { cat ->
                        val catColor = categoryIconTint(cat)
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.displayTitle, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = PaperWhite.copy(alpha = 0.94f),
                                labelColor = catColor,
                                selectedContainerColor = catColor,
                                selectedLabelColor = PaperWhite
                            )
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (filteredNotices.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = PaperWhite.copy(alpha = 0.94f),
                            border = BorderStroke(1.2.dp, IconEmerald.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(IconEmerald.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FolderOpen,
                                        contentDescription = null,
                                        tint = IconEmerald,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = if (notices.isEmpty()) "No Saved Notices Yet" else "No Matching Notices",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = InkBlack
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (notices.isEmpty()) {
                                        "Create an obituary, tenth-day kriya, cremation, or remembrance notice and tap Save to keep it here."
                                    } else {
                                        "Try clearing your search filter or choosing another category."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CharcoalMuted,
                                    textAlign = TextAlign.Center
                                )
                                if (notices.isEmpty()) {
                                    Spacer(Modifier.height(18.dp))
                                    Button(
                                        onClick = onSelectCreateTab,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = IconEmerald,
                                            contentColor = PaperWhite
                                        )
                                    ) {
                                        Text("Create Your First Notice", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredNotices, key = { it.id }) { draft ->
                            SavedNoticeCard(
                                draft = draft,
                                onPreview = { onOpenPreview(draft) },
                                onEdit = { onEditNotice(draft) },
                                onDuplicate = { onDuplicateNotice(draft) },
                                onDelete = { pendingDeleteNotice = draft }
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
private fun SavedNoticeCard(
    draft: NoticeDraft,
    onPreview: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH) }
    val updatedLabel = remember(draft.updatedAt) { dateFormatter.format(Date(draft.updatedAt)) }
    val photoFile = draft.photoPath?.let { File(it) }?.takeIf { it.exists() }
    val locationCount = draft.activeLocations().size

    val catColor = remember(draft.category) { categoryIconTint(draft.category) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPreview)
            .testTag("saved_notice_card_${draft.id}"),
        colors = CardDefaults.cardColors(containerColor = PaperWhite.copy(alpha = 0.96f)),
        border = BorderStroke(1.2.dp, catColor.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(catColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (photoFile != null) {
                        Image(
                            painter = rememberAsyncImagePainter(photoFile),
                            contentDescription = "Photograph of ${draft.deceasedName}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = iconForCategory(draft.category),
                            contentDescription = null,
                            tint = catColor,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        color = catColor,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = draft.category.displayTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = PaperWhite,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = draft.deceasedName.ifBlank { "Untitled Notice" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Updated $updatedLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = CharcoalMuted
                        )
                        if (locationCount > 0) {
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = IconEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "$locationCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = IconEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = BlushBorder.copy(alpha = 0.7f))
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPreview,
                    colors = ButtonDefaults.buttonColors(containerColor = catColor, contentColor = PaperWhite),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null, tint = PaperWhite, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Open", color = PaperWhite, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onEdit,
                    border = BorderStroke(1.2.dp, IconBlue),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = IconBlue, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit", color = IconBlue, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDuplicate) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate notice", tint = IconTeal)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete notice", tint = DangerRed)
                }
            }
        }
    }
}
