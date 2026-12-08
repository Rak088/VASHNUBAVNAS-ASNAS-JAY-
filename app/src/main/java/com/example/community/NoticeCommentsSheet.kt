package com.example.community

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BlushBorder
import com.example.ui.theme.BlushCardBg
import com.example.ui.theme.BlushIconBg
import com.example.ui.theme.CharcoalMuted
import com.example.ui.theme.DangerRed
import com.example.ui.theme.InkBlack
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SuccessGreen
import java.text.SimpleDateFormat
import java.util.Locale

private val QUICK_CONDOLENCE_PRESETS = listOf(
    "ॐ शान्ति 🙏",
    "Om Shanti. May the departed soul rest in eternal peace.",
    "Heartfelt condolences to the bereaved family.",
    "Praying for strength and peace to the entire family."
)

@Composable
fun InlineNoticeCommentsSection(
    notice: PublicNotice,
    accentColor: Color,
    comments: List<NoticeComment>,
    currentUid: String,
    isSignedIn: Boolean,
    guestName: String,
    onGuestNameChange: (String) -> Unit,
    isAdmin: Boolean,
    isPosting: Boolean,
    onPostComment: (authorName: String, message: String, onClear: () -> Unit) -> Unit,
    onDeleteComment: (String) -> Unit
) {
    var draftMessage by remember(notice.documentId) { mutableStateOf("") }
    var showAllComments by remember(notice.documentId) { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH) }

    val displayedComments = remember(comments, showAllComments) {
        if (showAllComments || comments.size <= 4) comments else comments.takeLast(4)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(accentColor.copy(alpha = 0.06f))
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("inline_comments_section_${notice.documentId}")
    ) {
        // Comments Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forum,
                        contentDescription = null,
                        tint = PaperWhite,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Comments & Condolences (${comments.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SuccessGreen.copy(alpha = 0.14f)
            ) {
                Text(
                    text = "Open to All",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = SuccessGreen,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Posted Comments directly below the full output
        if (comments.isEmpty()) {
            Text(
                text = "No comments yet. Tap a quick condolence below or write a message for the family.",
                style = MaterialTheme.typography.bodySmall,
                color = CharcoalMuted,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        } else {
            if (comments.size > 4) {
                TextButton(
                    onClick = { showAllComments = !showAllComments },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("toggle_all_comments_${notice.documentId}")
                ) {
                    Text(
                        text = if (showAllComments) {
                            "Show recent comments"
                        } else {
                            "View all ${comments.size} comments"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                displayedComments.forEach { comment ->
                    val canDelete = isAdmin || (isSignedIn && comment.authorUid == currentUid)
                    val timeLabel = remember(comment.createdAt) {
                        comment.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Just now"
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PaperWhite,
                        border = BorderStroke(1.dp, BlushBorder.copy(alpha = 0.85f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(accentColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = comment.authorName.trim().take(1).uppercase().ifBlank { "U" },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                            }
                            Spacer(Modifier.width(9.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = comment.authorName.ifBlank { "Community Member" },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = InkBlack,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = timeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CharcoalMuted
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = comment.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkBlack
                                )
                            }
                            if (canDelete) {
                                IconButton(
                                    onClick = { onDeleteComment(comment.documentId) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete comment",
                                        tint = DangerRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // Quick 1-tap Condolence Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(QUICK_CONDOLENCE_PRESETS) { preset ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BlushIconBg,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                    modifier = Modifier.clickable { draftMessage = preset }
                ) {
                    Text(
                        text = preset,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Optional visitor name input when posting free from login
        if (!isSignedIn) {
            OutlinedTextField(
                value = guestName,
                onValueChange = { if (it.length <= 60) onGuestNameChange(it) },
                placeholder = { Text("Your Name (Optional)", color = CharcoalMuted) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = PaperWhite,
                    unfocusedContainerColor = PaperWhite,
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = BlushBorder,
                    focusedTextColor = InkBlack,
                    unfocusedTextColor = InkBlack
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .testTag("inline_comment_name_${notice.documentId}")
            )
        }

        // Inline Comment Composer Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draftMessage,
                onValueChange = { if (it.length <= 500) draftMessage = it },
                placeholder = { Text("Write condolence or comment…", color = CharcoalMuted) },
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = PaperWhite,
                    unfocusedContainerColor = PaperWhite,
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = BlushBorder,
                    focusedTextColor = InkBlack,
                    unfocusedTextColor = InkBlack
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("inline_comment_input_${notice.documentId}")
            )
            Spacer(Modifier.width(8.dp))
            Surface(
                onClick = {
                    val trimmed = draftMessage.trim()
                    if (trimmed.isNotEmpty() && !isPosting) {
                        onPostComment(guestName.trim(), trimmed) {
                            draftMessage = ""
                        }
                    }
                },
                enabled = draftMessage.isNotBlank() && !isPosting,
                shape = CircleShape,
                color = if (draftMessage.isNotBlank()) accentColor else CharcoalMuted.copy(alpha = 0.30f),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("inline_send_comment_${notice.documentId}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isPosting) {
                        CircularProgressIndicator(
                            color = PaperWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Post comment",
                            tint = PaperWhite,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }
}
