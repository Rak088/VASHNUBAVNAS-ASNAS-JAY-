package com.example.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TempleHindu
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.auth.FREE_TRIAL_DAYS
import com.example.auth.OBITURY_ACCESS_FEE_INR
import com.example.auth.PAID_SERVICE_MONTHS
import com.example.auth.ServiceAccessState
import com.example.auth.ServiceAccessStatus
import com.example.auth.ServicePlanManager
import com.example.auth.UserAccessProfile
import com.example.auth.accountDisplayLabel
import com.example.community.AppLiveConfig
import com.example.community.DEFAULT_PLAY_STORE_URL
import com.example.community.PublicNotificationHelper
import com.example.community.hasPendingAppUpdate
import com.example.data.NoticeCategory
import com.example.data.NoticeLanguage
import com.example.ui.theme.BlushBorder
import com.example.ui.theme.BlushCardBg
import com.example.ui.theme.BlushIconBg
import com.example.ui.theme.BlushPill
import com.example.ui.theme.CharcoalMuted
import com.example.ui.theme.GoldWarm
import com.example.ui.theme.IconAmber
import com.example.ui.theme.IconBlue
import com.example.ui.theme.IconEmerald
import com.example.ui.theme.IconSaffron
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MagentaAccent
import com.example.ui.theme.MaroonPrimary
import com.example.ui.theme.OnColoredSubtitle
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SacredGoldGlow
import com.example.ui.theme.SuccessGreen

enum class ObituryNavTab {
    CREATE,
    PUBLIC_BOARD,
    SAVED
}

@Composable
fun HomeScreen(
    selectedLanguage: NoticeLanguage,
    savedNoticesCount: Int,
    publicNoticesCount: Int = 0,
    todayPublicCount: Int = 0,
    userProfile: UserAccessProfile? = null,
    appConfig: AppLiveConfig = AppLiveConfig(),
    isAdmin: Boolean = false,
    hasCreatorAccess: Boolean = false,
    serviceAccess: ServiceAccessStatus? = null,
    onRequestSignIn: () -> Unit = {},
    onRequestDeposit: () -> Unit = {},
    onOpenAdminConsole: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onLanguageChange: (NoticeLanguage) -> Unit,
    onSelectCategory: (NoticeCategory) -> Unit,
    onSelectPublicTab: () -> Unit = {},
    onSelectSavedTab: () -> Unit
) {
    val context = LocalContext.current
    var showAccountDialog by remember { mutableStateOf(false) }
    var alertsEnabled by remember {
        mutableStateOf(
            PublicNotificationHelper.areAlertsEnabled(context) &&
                PublicNotificationHelper.hasNotificationPermission(context)
        )
    }

    val homeNotificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            PublicNotificationHelper.setAlertsEnabled(context, true)
            alertsEnabled = true
            PublicNotificationHelper.postDailyActivityDigest(
                context = context,
                totalNotices = publicNoticesCount,
                todayNotices = todayPublicCount
            )
            Toast.makeText(context, "Daily public page notifications enabled!", Toast.LENGTH_SHORT).show()
        } else {
            alertsEnabled = false
            Toast.makeText(context, "Allow notifications in settings to receive daily public alerts.", Toast.LENGTH_LONG).show()
        }
    }

    fun togglePublicAlerts() {
        if (alertsEnabled) {
            PublicNotificationHelper.setAlertsEnabled(context, false)
            alertsEnabled = false
            Toast.makeText(context, "Daily notifications paused.", Toast.LENGTH_SHORT).show()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !PublicNotificationHelper.hasNotificationPermission(context)
        ) {
            homeNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            PublicNotificationHelper.setAlertsEnabled(context, true)
            alertsEnabled = true
            PublicNotificationHelper.postDailyActivityDigest(
                context = context,
                totalNotices = publicNoticesCount,
                todayNotices = todayPublicCount
            )
            Toast.makeText(context, "Daily public alert sent! Tap the notification anytime to open the page.", Toast.LENGTH_SHORT).show()
        }
    }

    if (showAccountDialog && userProfile != null) {
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            containerColor = PaperWhite,
            title = {
                Text(
                    text = "Account & Access",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaroonPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Signed in as: ${userProfile.accountDisplayLabel()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkBlack,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = when (serviceAccess?.state) {
                            ServiceAccessState.ADMIN_UNLIMITED -> "Role: App Administrator (Unlimited Access)"
                            ServiceAccessState.PAID_ACTIVE -> "Plan: ₹$OBITURY_ACCESS_FEE_INR Paid • Valid Till ${serviceAccess.paidEndsAtMillis?.let { serviceAccess.formattedDate(it) } ?: "$PAID_SERVICE_MONTHS Months"}"
                            ServiceAccessState.FREE_TRIAL_ACTIVE -> "Plan: $FREE_TRIAL_DAYS-Day Free Trial (${serviceAccess.formattedCountdown()}) • Free till ${serviceAccess.formattedDate(serviceAccess.trialEndsAtMillis)}"
                            ServiceAccessState.TRIAL_EXPIRED -> "Plan: $FREE_TRIAL_DAYS-Day Free Limit Ended • Pay ₹$OBITURY_ACCESS_FEE_INR for $PAID_SERVICE_MONTHS Months"
                            ServiceAccessState.SUBSCRIPTION_EXPIRED -> "Plan: $PAID_SERVICE_MONTHS-Month Service Ended • Renew ₹$OBITURY_ACCESS_FEE_INR for $PAID_SERVICE_MONTHS Months"
                            null -> if (isAdmin) {
                                "Role: App Administrator (Full Access)"
                            } else if (hasCreatorAccess) {
                                "Access: Active Service"
                            } else {
                                "Access: Pay ₹$OBITURY_ACCESS_FEE_INR for $PAID_SERVICE_MONTHS Months"
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (hasCreatorAccess) SuccessGreen else MaroonPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!hasCreatorAccess || serviceAccess?.state == ServiceAccessState.FREE_TRIAL_ACTIVE) {
                        Button(
                            onClick = {
                                showAccountDialog = false
                                onRequestDeposit()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaroonPrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (hasCreatorAccess) {
                                    "Pay ₹$OBITURY_ACCESS_FEE_INR Now (5 Months Service)"
                                } else {
                                    "Pay ₹$OBITURY_ACCESS_FEE_INR to Continue ($PAID_SERVICE_MONTHS Months)"
                                }
                            )
                        }
                    }
                    if (appConfig.supportMessage.isNotBlank()) {
                        Text(
                            text = appConfig.supportMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = CharcoalMuted
                        )
                    }
                    if (isAdmin) {
                        Button(
                            onClick = {
                                showAccountDialog = false
                                onOpenAdminConsole()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaroonPrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Admin Console")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAccountDialog = false
                        onSignOut()
                    }
                ) {
                    Text(stringResource(R.string.action_sign_out), color = MaroonPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccountDialog = false }) {
                    Text("Close", color = CharcoalMuted)
                }
            }
        )
    }

    SacredShivBackdrop(scrimIntensity = 0.44f) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                ObituryBottomNavigationBar(
                    selectedTab = ObituryNavTab.CREATE,
                    publicCount = publicNoticesCount,
                    savedCount = savedNoticesCount,
                    onSelectCreate = {},
                    onSelectPublic = onSelectPublicTab,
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp)
                    .statusBarsPadding(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                item {
                    // Account / Admin badges on left, language selector on right
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isAdmin) {
                                Surface(
                                    onClick = onOpenAdminConsole,
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaroonPrimary,
                                    modifier = Modifier.testTag("open_admin_console_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AdminPanelSettings,
                                            contentDescription = "Open Admin Console",
                                            tint = PaperWhite,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Admin",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = PaperWhite
                                        )
                                    }
                                }
                            }
                            if (userProfile != null) {
                                Surface(
                                    onClick = { showAccountDialog = true },
                                    shape = RoundedCornerShape(20.dp),
                                    color = BlushCardBg,
                                    border = BorderStroke(1.dp, BlushBorder),
                                    modifier = Modifier.testTag("account_status_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VerifiedUser,
                                            contentDescription = "Account info",
                                            tint = if (hasCreatorAccess) SuccessGreen else MaroonPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = if (hasCreatorAccess) {
                                                userProfile.accountDisplayLabel()
                                            } else {
                                                "Pay ₹$OBITURY_ACCESS_FEE_INR (5 Mo)"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaroonPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = if (isAdmin) 95.dp else 145.dp)
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    onClick = onRequestSignIn,
                                    shape = RoundedCornerShape(20.dp),
                                    color = PaperWhite.copy(alpha = 0.96f),
                                    border = BorderStroke(1.2.dp, IconBlue.copy(alpha = 0.55f)),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.testTag("home_sign_in_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountCircle,
                                            contentDescription = null,
                                            tint = IconBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "1-Tap Sign In",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = IconBlue
                                        )
                                    }
                                }
                            }
                        }

                        LanguageToggleChipRow(
                            selectedLanguage = selectedLanguage,
                            onLanguageChange = onLanguageChange
                        )
                    }
                    Spacer(Modifier.height(6.dp))

                    // Play Store App Update Banner (pushed by Admin when a new Play release is live)
                    if (appConfig.hasPendingAppUpdate()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaroonPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = PaperWhite,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Update Available (v${appConfig.latestVersionName})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PaperWhite
                                    )
                                    if (appConfig.updateNotes.isNotBlank()) {
                                        Text(
                                            text = appConfig.updateNotes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PaperWhite.copy(alpha = 0.9f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                TextButton(
                                    onClick = {
                                        val url = appConfig.playStoreUrl.ifBlank { DEFAULT_PLAY_STORE_URL }
                                        try {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        } catch (_: Exception) {
                                            Toast.makeText(context, "Unable to open Google Play Store.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                ) {
                                    Text("Update", color = PaperWhite, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Live Admin Broadcast Announcement Banner
                    if (appConfig.announcementActive && appConfig.announcementMessage.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = BlushCardBg,
                            border = BorderStroke(1.2.dp, GoldWarm),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Campaign,
                                    contentDescription = null,
                                    tint = MaroonPrimary,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    if (appConfig.announcementTitle.isNotBlank()) {
                                        Text(
                                            text = appConfig.announcementTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaroonPrimary
                                        )
                                        Spacer(Modifier.height(2.dp))
                                    }
                                    Text(
                                        text = appConfig.announcementMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkBlack
                                    )
                                }
                            }
                        }
                    }

                    // Frosted Sacred Masthead Card floating gracefully over Lord Shiv Shankar backdrop
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = PaperWhite.copy(alpha = 0.93f),
                        border = BorderStroke(1.4.dp, SacredGoldGlow.copy(alpha = 0.65f)),
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "ॐ नमः शिवाय",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = IconSaffron,
                                letterSpacing = 1.4.sp
                            )
                            Spacer(Modifier.height(6.dp))
                            Image(
                                painter = painterResource(id = R.drawable.obitury_icon_clean),
                                contentDescription = stringResource(R.string.content_desc_app_logo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, SacredGoldGlow.copy(alpha = 0.85f), CircleShape)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.app_masthead),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 23.sp,
                                    lineHeight = 29.sp,
                                    letterSpacing = 1.5.sp
                                ),
                                color = MaroonPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (selectedLanguage == NoticeLanguage.HINDI) {
                                    "शोक संदेश, श्रद्धांजलि एवं धार्मिक संस्कार सूचनाएं"
                                } else {
                                    stringResource(R.string.app_subtitle)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = InkBlack,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Column(
                                modifier = Modifier.width(136.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                HorizontalDivider(thickness = 1.6.dp, color = MaroonPrimary)
                                HorizontalDivider(thickness = 1.dp, color = SacredGoldGlow)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // 3-Day Free Limit & ₹100 / 5-Month Service Plan Banner (visible to ALL users)
                    val resolvedStatus = serviceAccess ?: ServicePlanManager.evaluateAccess(
                        isAdmin = isAdmin,
                        appInstalledAtMillis = ServicePlanManager.resolveInstallTimestampMillis(context)
                    )
                    ServicePlanStatusCard(
                        status = resolvedStatus,
                        language = selectedLanguage,
                        onOpenPayment = onRequestDeposit
                    )

                    Spacer(Modifier.height(12.dp))

                    // Unified Daily Public Pages Banner (All 6 Outputs + Comments + Notifications)
                    Surface(
                        onClick = onSelectPublicTab,
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.4.dp, Color(0xFFFFD54F)),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_daily_public_pages_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xFF142E66),
                                            Color(0xFF4D1462)
                                        )
                                    )
                                )
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(PaperWhite)
                                    .border(1.5.dp, Color(0xFFFFD54F), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Campaign,
                                    contentDescription = null,
                                    tint = IconSaffron,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Live Public Daily Pages",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        shadow = Shadow(
                                            color = Color(0x88000000),
                                            offset = Offset(0f, 1.5f),
                                            blurRadius = 3f
                                        )
                                    ),
                                    color = PaperWhite
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = if (publicNoticesCount > 0) {
                                        "$todayPublicCount today • $publicNoticesCount live • Full outputs, photos & comments"
                                    } else {
                                        "View full published outputs, big photos & open public comments"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        shadow = Shadow(
                                            color = Color(0x77000000),
                                            offset = Offset(0f, 1f),
                                            blurRadius = 2f
                                        )
                                    ),
                                    color = OnColoredSubtitle,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                onClick = ::togglePublicAlerts,
                                shape = CircleShape,
                                color = if (alertsEnabled) SuccessGreen else PaperWhite,
                                border = BorderStroke(1.5.dp, if (alertsEnabled) Color(0xFFA5F3C6) else Color(0xFFFFD54F)),
                                modifier = Modifier
                                    .size(42.dp)
                                    .testTag("home_notify_bell_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (alertsEnabled) {
                                            Icons.Rounded.NotificationsActive
                                        } else {
                                            Icons.Rounded.NotificationsOff
                                        },
                                        contentDescription = if (alertsEnabled) "Daily alerts on" else "Enable daily alerts",
                                        tint = if (alertsEnabled) PaperWhite else IconAmber,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Section Header Row inside crisp high-opacity white pill strip
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PaperWhite.copy(alpha = 0.94f),
                        border = BorderStroke(1.2.dp, MaroonPrimary.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (selectedLanguage == NoticeLanguage.HINDI) "सूचना का प्रकार चुनें" else stringResource(R.string.select_notice_type),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaroonPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaroonPrimary
                            ) {
                                Text(
                                    text = if (selectedLanguage == NoticeLanguage.HINDI) "6 प्रारूप" else stringResource(R.string.templates_count),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PaperWhite,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }

                // 2x3 Mobile App Icon Grid for all 6 notice categories
                val categoryRows = NoticeCategory.entries.chunked(2)
                itemsIndexed(categoryRows) { rowIndex, pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEachIndexed { colIndex, category ->
                            val globalIndex = rowIndex * 2 + colIndex
                            NoticeCategoryAppIconTile(
                                category = category,
                                language = selectedLanguage,
                                onClick = { onSelectCategory(category) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("category_button_${globalIndex + 1}_${category.name.lowercase()}")
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
    }
}

@Composable
private fun NoticeCategoryAppIconTile(
    category: NoticeCategory,
    language: NoticeLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (startColor, endColor) = categoryGradientColors(category)
    val iconSpec = remember(category) { categoryAppIconSpec(category) }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.3.dp, PaperWhite.copy(alpha = 0.72f)),
        shadowElevation = 7.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(startColor, endColor)
                    )
                )
                .padding(horizontal = 12.dp, vertical = 15.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Flagship Mobile App Glossy Squircle Icon
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .shadow(8.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .border(2.dp, PaperWhite.copy(alpha = 0.88f), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = iconSpec.drawableRes),
                    contentDescription = category.displayTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = iconSpec.cropScale,
                            scaleY = iconSpec.cropScale
                        )
                )
            }

            Spacer(Modifier.height(11.dp))

            Text(
                text = category.displayTitle,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp,
                    lineHeight = 17.sp,
                    shadow = Shadow(
                        color = Color(0x88000000),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 3f
                    )
                ),
                color = PaperWhite,
                textAlign = TextAlign.Center,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(3.dp))

            Text(
                text = if (language == NoticeLanguage.HINDI) category.subtitleHindi else category.subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    shadow = Shadow(
                        color = Color(0x66000000),
                        offset = Offset(0f, 1f),
                        blurRadius = 2f
                    )
                ),
                color = OnColoredSubtitle,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LanguageToggleChipRow(
    selectedLanguage: NoticeLanguage,
    onLanguageChange: (NoticeLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PaperWhite.copy(alpha = 0.96f),
        border = BorderStroke(1.2.dp, MaroonPrimary.copy(alpha = 0.35f)),
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            NoticeLanguage.entries.forEach { lang ->
                val active = lang == selectedLanguage
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (active) MaroonPrimary else Color.Transparent)
                        .clickable { onLanguageChange(lang) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("language_toggle_${lang.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = lang.nativeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (active) PaperWhite else MaroonPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun ObituryBottomNavigationBar(
    selectedTab: ObituryNavTab,
    publicCount: Int,
    savedCount: Int,
    onSelectCreate: () -> Unit,
    onSelectPublic: () -> Unit,
    onSelectSaved: () -> Unit
) {
    Surface(
        color = PaperWhite.copy(alpha = 0.98f),
        shadowElevation = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            HorizontalDivider(thickness = 1.2.dp, color = SacredGoldGlow.copy(alpha = 0.55f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavPillItem(
                    label = stringResource(R.string.nav_create_notice),
                    icon = if (selectedTab == ObituryNavTab.CREATE) Icons.Rounded.Home else Icons.Outlined.Home,
                    accentColor = MaroonPrimary,
                    selected = selectedTab == ObituryNavTab.CREATE,
                    badgeCount = 0,
                    onClick = onSelectCreate,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_create_notice")
                )
                Spacer(Modifier.width(6.dp))
                BottomNavPillItem(
                    label = stringResource(R.string.nav_public_board),
                    icon = if (selectedTab == ObituryNavTab.PUBLIC_BOARD) Icons.Rounded.Campaign else Icons.Outlined.Campaign,
                    accentColor = IconBlue,
                    selected = selectedTab == ObituryNavTab.PUBLIC_BOARD,
                    badgeCount = publicCount,
                    onClick = onSelectPublic,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_public_board")
                )
                Spacer(Modifier.width(6.dp))
                BottomNavPillItem(
                    label = stringResource(R.string.nav_saved_notices),
                    icon = if (selectedTab == ObituryNavTab.SAVED) Icons.Rounded.FolderSpecial else Icons.Outlined.FolderSpecial,
                    accentColor = IconEmerald,
                    selected = selectedTab == ObituryNavTab.SAVED,
                    badgeCount = savedCount,
                    onClick = onSelectSaved,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_saved_notices")
                )
            }
        }
    }
}

@Composable
private fun BottomNavPillItem(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    selected: Boolean,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) accentColor else accentColor.copy(alpha = 0.10f)
    val contentColor = if (selected) PaperWhite else accentColor

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(bgColor)
            .border(
                width = 1.dp,
                color = if (selected) accentColor else accentColor.copy(alpha = 0.25f),
                shape = RoundedCornerShape(22.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (badgeCount > 0) {
            BadgedBox(
                badge = {
                    Badge(
                        containerColor = if (selected) Color(0xFFFFD54F) else accentColor,
                        contentColor = if (selected) InkBlack else PaperWhite
                    ) {
                        Text(
                            text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        } else {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ServicePlanStatusCard(
    status: ServiceAccessStatus,
    language: NoticeLanguage,
    onOpenPayment: () -> Unit
) {
    val isHi = language == NoticeLanguage.HINDI
    val (gradStart, gradEnd, iconVec, iconTint, borderColor) = when (status.state) {
        ServiceAccessState.FREE_TRIAL_ACTIVE -> PlanCardColors(
            start = Color(0xFF0B6E4F),
            end = Color(0xFF0E7490),
            icon = Icons.Rounded.Timer,
            iconTint = IconEmerald,
            border = Color(0xFF6EE7B7)
        )
        ServiceAccessState.PAID_ACTIVE -> PlanCardColors(
            start = Color(0xFF0E6B47),
            end = Color(0xFF15803D),
            icon = Icons.Rounded.Verified,
            iconTint = SuccessGreen,
            border = Color(0xFF86EFAC)
        )
        ServiceAccessState.ADMIN_UNLIMITED -> PlanCardColors(
            start = Color(0xFF4C1D95),
            end = Color(0xFF1E3A8A),
            icon = Icons.Rounded.AdminPanelSettings,
            iconTint = Color(0xFF4C1D95),
            border = Color(0xFFC4B5FD)
        )
        ServiceAccessState.TRIAL_EXPIRED,
        ServiceAccessState.SUBSCRIPTION_EXPIRED -> PlanCardColors(
            start = Color(0xFF8B1538),
            end = Color(0xFFC2410C),
            icon = Icons.Rounded.CurrencyRupee,
            iconTint = MaroonPrimary,
            border = Color(0xFFFCD34D)
        )
    }

    val titleText = when (status.state) {
        ServiceAccessState.FREE_TRIAL_ACTIVE ->
            if (isHi) "$FREE_TRIAL_DAYS दिन निःशुल्क सेवा सक्रिय" else "$FREE_TRIAL_DAYS-Day Free Limit Active"
        ServiceAccessState.PAID_ACTIVE ->
            if (isHi) "$PAID_SERVICE_MONTHS महीने की सेवा सक्रिय (₹$OBITURY_ACCESS_FEE_INR)" else "$PAID_SERVICE_MONTHS-Month Service Active (₹$OBITURY_ACCESS_FEE_INR)"
        ServiceAccessState.ADMIN_UNLIMITED ->
            if (isHi) "एडमिन असीमित एक्सेस" else "Admin Access • Unlimited"
        ServiceAccessState.TRIAL_EXPIRED ->
            if (isHi) "$FREE_TRIAL_DAYS दिन की निःशुल्क सीमा समाप्त" else "$FREE_TRIAL_DAYS-Day Free Limit Completed"
        ServiceAccessState.SUBSCRIPTION_EXPIRED ->
            if (isHi) "$PAID_SERVICE_MONTHS महीने की सेवा समाप्त" else "$PAID_SERVICE_MONTHS-Month Service Ended"
    }

    val badgeText = when (status.state) {
        ServiceAccessState.FREE_TRIAL_ACTIVE -> "FREE • ${status.formattedCountdown()}"
        ServiceAccessState.PAID_ACTIVE -> "${status.remainingWholeDays} days left"
        ServiceAccessState.ADMIN_UNLIMITED -> "ADMIN"
        ServiceAccessState.TRIAL_EXPIRED -> "₹$OBITURY_ACCESS_FEE_INR / $PAID_SERVICE_MONTHS MO"
        ServiceAccessState.SUBSCRIPTION_EXPIRED -> "RENEW ₹$OBITURY_ACCESS_FEE_INR"
    }

    val dateLine = when (status.state) {
        ServiceAccessState.FREE_TRIAL_ACTIVE ->
            "App Date: ${status.formattedDate(status.appInstalledAtMillis)}  •  Free Till: ${status.formattedDateTime(status.trialEndsAtMillis)}"
        ServiceAccessState.PAID_ACTIVE ->
            "Paid: ${status.paidAtMillis?.let { status.formattedDate(it) } ?: "Verified"}  •  Valid Till: ${status.paidEndsAtMillis?.let { status.formattedDate(it) } ?: "$PAID_SERVICE_MONTHS Months"}"
        ServiceAccessState.ADMIN_UNLIMITED ->
            "Policy for All Users: $FREE_TRIAL_DAYS days free from upload date, then ₹$OBITURY_ACCESS_FEE_INR for $PAID_SERVICE_MONTHS months."
        ServiceAccessState.TRIAL_EXPIRED ->
            "App Date: ${status.formattedDate(status.appInstalledAtMillis)}  •  Free Ended: ${status.formattedDate(status.trialEndsAtMillis)}"
        ServiceAccessState.SUBSCRIPTION_EXPIRED ->
            "5-Month Validity Ended: ${status.paidEndsAtMillis?.let { status.formattedDate(it) } ?: "Expired"}"
    }

    val policySummary = when (status.state) {
        ServiceAccessState.FREE_TRIAL_ACTIVE ->
            if (isHi) {
                "ऐप अपलोड तिथि से $FREE_TRIAL_DAYS दिन तक सभी 6 सेवाएं निःशुल्क हैं। $FREE_TRIAL_DAYS दिन बाद $PAID_SERVICE_MONTHS महीने की सेवा जारी रखने के लिए ₹$OBITURY_ACCESS_FEE_INR भुगतान करें।"
            } else {
                "Free for $FREE_TRIAL_DAYS days from app upload date. After $FREE_TRIAL_DAYS days, pay ₹$OBITURY_ACCESS_FEE_INR to continue service for $PAID_SERVICE_MONTHS months."
            }
        ServiceAccessState.PAID_ACTIVE ->
            if (isHi) {
                "आपकी $PAID_SERVICE_MONTHS महीने की पूर्ण सेवा सक्रिय है।"
            } else {
                "Full access active across all 6 notice categories for $PAID_SERVICE_MONTHS months."
            }
        ServiceAccessState.ADMIN_UNLIMITED -> null
        ServiceAccessState.TRIAL_EXPIRED ->
            if (isHi) {
                "$PAID_SERVICE_MONTHS महीने की सेवा जारी रखने के लिए Google Pay / Paytm से ₹$OBITURY_ACCESS_FEE_INR का भुगतान करें।"
            } else {
                "Your $FREE_TRIAL_DAYS-day free limit has ended. Pay ₹$OBITURY_ACCESS_FEE_INR to continue service for $PAID_SERVICE_MONTHS months."
            }
        ServiceAccessState.SUBSCRIPTION_EXPIRED ->
            if (isHi) {
                "अगले $PAID_SERVICE_MONTHS महीने की सेवा जारी रखने के लिए ₹$OBITURY_ACCESS_FEE_INR का भुगतान करें।"
            } else {
                "Pay ₹$OBITURY_ACCESS_FEE_INR to continue service for another $PAID_SERVICE_MONTHS months."
            }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.4.dp, borderColor),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("service_plan_status_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(gradStart, gradEnd)))
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(PaperWhite)
                        .border(1.4.dp, borderColor, RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconVec,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                shadow = Shadow(
                                    color = Color(0x88000000),
                                    offset = Offset(0f, 1.2f),
                                    blurRadius = 3f
                                )
                            ),
                            color = PaperWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PaperWhite
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = gradStart,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = dateLine,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            shadow = Shadow(
                                color = Color(0x66000000),
                                offset = Offset(0f, 1f),
                                blurRadius = 2f
                            )
                        ),
                        color = Color(0xFFFFF3C4)
                    )
                }
            }

            if (policySummary != null) {
                Text(
                    text = policySummary,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        shadow = Shadow(
                            color = Color(0x66000000),
                            offset = Offset(0f, 1f),
                            blurRadius = 2f
                        )
                    ),
                    color = PaperWhite
                )
            }

            if (status.isPaymentRequiredNow) {
                Button(
                    onClick = onOpenPayment,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PaperWhite,
                        contentColor = gradStart
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("home_pay_5_months_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CurrencyRupee,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (status.state == ServiceAccessState.SUBSCRIPTION_EXPIRED) {
                            "Renew ₹$OBITURY_ACCESS_FEE_INR — Continue for $PAID_SERVICE_MONTHS Months"
                        } else {
                            "Pay ₹$OBITURY_ACCESS_FEE_INR — Continue for $PAID_SERVICE_MONTHS Months"
                        },
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            } else if (status.state == ServiceAccessState.FREE_TRIAL_ACTIVE) {
                Surface(
                    onClick = onOpenPayment,
                    shape = RoundedCornerShape(11.dp),
                    color = PaperWhite.copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, PaperWhite.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_view_5_month_plan_button")
                ) {
                    Text(
                        text = if (isHi) {
                            "₹$OBITURY_ACCESS_FEE_INR ($PAID_SERVICE_MONTHS महीने प्लान) देखें / भुगतान करें →"
                        } else {
                            "View ₹$OBITURY_ACCESS_FEE_INR Plan ($PAID_SERVICE_MONTHS Months Service) →"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = PaperWhite,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

private data class PlanCardColors(
    val start: Color,
    val end: Color,
    val icon: ImageVector,
    val iconTint: Color,
    val border: Color
)

fun iconForCategory(category: NoticeCategory): ImageVector = when (category) {
    NoticeCategory.OBITUARY -> Icons.AutoMirrored.Rounded.Article
    NoticeCategory.TENTH_DAY_KRIYE -> Icons.Rounded.TempleHindu
    NoticeCategory.CREMATION -> Icons.Rounded.LocalFireDepartment
    NoticeCategory.REMBERANCE -> Icons.Rounded.FavoriteBorder
    NoticeCategory.SHADMOS_AND_MASVAR -> Icons.Rounded.EventNote
    NoticeCategory.MOURNING_FROM_MALYUN_SIDE -> Icons.Rounded.Groups
}
