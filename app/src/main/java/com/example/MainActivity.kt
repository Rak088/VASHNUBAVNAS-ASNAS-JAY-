package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AccessUiState
import com.example.auth.AccessViewModel
import com.example.auth.AuthScreen
import com.example.auth.LocalDepositRecord
import com.example.auth.LocalDepositStore
import com.example.auth.OBITURY_ACCESS_FEE_INR
import com.example.auth.PaymentGateScreen
import com.example.auth.ServiceAccessStatus
import com.example.auth.ServicePlanManager
import com.example.auth.UserAccessProfile
import com.example.auth.UserAccessRepository
import com.example.auth.accountDisplayLabel
import com.example.community.AdminConsoleScreen
import com.example.community.AppLiveConfig
import com.example.community.CommunityRepository
import com.example.community.CommunityViewModel
import com.example.community.DeviceIdentityStore
import com.example.community.NoticeComment
import com.example.community.PublicNotice
import com.example.community.PublicNoticesScreen
import com.example.community.PublicNotificationHelper
import com.example.community.isAdminAccount
import com.example.community.isPostedToday
import com.example.data.NoticeCategory
import com.example.data.VenueLocation
import com.example.location.MapLocationPickerScreen
import com.example.ui.AppScreen
import com.example.ui.HomeScreen
import com.example.ui.NoticeFormScreen
import com.example.ui.NoticePreviewScreen
import com.example.ui.ObituryViewModel
import com.example.ui.SavedNoticesScreen
import com.example.ui.theme.CharcoalMuted
import com.example.ui.theme.MaroonPrimary
import com.example.ui.theme.ObituryTheme
import com.example.ui.theme.PaperWhite
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private var notificationNavRequest by mutableStateOf<Pair<Long, NoticeCategory?>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        PublicNotificationHelper.ensureChannel(this)
        handleNotificationIntent(intent)
        setContent {
            ObituryTheme {
                ObituryRootGate(
                    notificationNavRequest = notificationNavRequest,
                    onConsumeNotificationNav = { notificationNavRequest = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(PublicNotificationHelper.EXTRA_OPEN_PUBLIC_PAGE, false) == true) {
            val catName = intent.getStringExtra(PublicNotificationHelper.EXTRA_TARGET_CATEGORY)
            val targetCat = NoticeCategory.entries.firstOrNull { it.name == catName }
            notificationNavRequest = System.currentTimeMillis() to targetCat
            intent.removeExtra(PublicNotificationHelper.EXTRA_OPEN_PUBLIC_PAGE)
            intent.removeExtra(PublicNotificationHelper.EXTRA_TARGET_CATEGORY)
        }
    }
}

@Composable
fun ObituryRootGate(
    notificationNavRequest: Pair<Long, NoticeCategory?>? = null,
    onConsumeNotificationNav: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val obituryViewModel: ObituryViewModel = viewModel()

    LaunchedEffect(notificationNavRequest) {
        if (notificationNavRequest != null) {
            obituryViewModel.selectPublicTab(notificationNavRequest.second)
            onConsumeNotificationNav()
        }
    }

    val databaseId = remember(context) { context.getString(R.string.firestore_database_id) }
    val db = remember(databaseId) { Firebase.firestore(databaseId) }
    val guestAuthorId = remember(context) { DeviceIdentityStore.getOrCreateGuestId(context) }
    val accessRepository = remember(db) { UserAccessRepository(db) }
    val communityRepository = remember(db, guestAuthorId) {
        CommunityRepository(db = db, guestAuthorIdProvider = { guestAuthorId })
    }
    val communityViewModel: CommunityViewModel = viewModel(
        key = "community_global",
        factory = viewModelFactory {
            initializer {
                CommunityViewModel(repository = communityRepository)
            }
        }
    )

    val appConfig by communityViewModel.appConfig.collectAsStateWithLifecycle()
    val publicNotices by communityViewModel.publicNotices.collectAsStateWithLifecycle()
    val commentsByNoticeId by communityViewModel.commentsByNoticeId.collectAsStateWithLifecycle()
    val postingCommentNoticeId by communityViewModel.postingCommentNoticeId.collectAsStateWithLifecycle()
    val communityBusy by communityViewModel.busy.collectAsStateWithLifecycle()
    val communityFeedback by communityViewModel.statusFeedback.collectAsStateWithLifecycle()

    LaunchedEffect(publicNotices) {
        PublicNotificationHelper.notifyIfNewPublicNotice(context, publicNotices)
    }

    LaunchedEffect(appConfig.updatedAt) {
        PublicNotificationHelper.notifyIfNewAdminAnnouncement(context, appConfig)
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingVerifiedPhone by remember { mutableStateOf<String?>(null) }
    var localDeposit by remember { mutableStateOf(LocalDepositStore.load(context)) }
    var guestPaymentFeedback by remember { mutableStateOf<String?>(null) }
    val appInstalledAtMillis = remember(context) {
        ServicePlanManager.resolveInstallTimestampMillis(context)
    }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    fun saveLocalDeposit(
        payeeVpa: String,
        upiApp: String,
        txnRef: String,
        method: String,
        payerPhone: String
    ) {
        val record = LocalDepositRecord(
            payeeVpa = payeeVpa,
            upiApp = upiApp,
            transactionRef = txnRef,
            verificationMethod = method,
            payerPhone = payerPhone,
            paidAtMillis = System.currentTimeMillis()
        )
        LocalDepositStore.save(context, record)
        localDeposit = record
        guestPaymentFeedback = null
    }

    fun performSignOut() {
        pendingVerifiedPhone = null
        coroutineScope.launch {
            withContext(NonCancellable) {
                try {
                    CredentialManager.create(context)
                        .clearCredentialState(ClearCredentialStateRequest())
                } catch (_: Exception) {
                    // Best-effort credential clear
                }
                Firebase.auth.signOut()
            }
        }
    }

    val signedInUser = currentUser
    if (signedInUser == null) {
        val guestServiceAccess = remember(appInstalledAtMillis, localDeposit, nowMillis) {
            ServicePlanManager.evaluateAccess(
                isAdmin = false,
                appInstalledAtMillis = appInstalledAtMillis,
                localPaidAtMillis = localDeposit?.paidAtMillis,
                nowMillis = nowMillis
            )
        }
        // Guest mode: Live Public Daily Pages, publishing, and comments work free from login
        ObituryApp(
            currentUid = guestAuthorId,
            isSignedIn = false,
            isProfileLoaded = true,
            hasCreatorAccess = guestServiceAccess.hasFullAccess,
            serviceAccess = guestServiceAccess,
            paymentFeedback = guestPaymentFeedback,
            appConfig = appConfig,
            publicNotices = publicNotices,
            commentsByNoticeId = commentsByNoticeId,
            postingCommentNoticeId = postingCommentNoticeId,
            isCommunityBusy = communityBusy,
            communityFeedback = communityFeedback,
            onClearCommunityFeedback = communityViewModel::clearFeedback,
            onObserveNoticeComments = communityViewModel::ensureObservingComments,
            onPostComment = { noticeId, authorName, message, onDone ->
                val resolvedName = authorName.trim().ifBlank {
                    DeviceIdentityStore.getSavedGuestName(context).ifBlank { "Community Member" }
                }
                if (authorName.isNotBlank()) {
                    DeviceIdentityStore.saveGuestName(context, authorName)
                }
                communityViewModel.addComment(
                    noticeId = noticeId,
                    authorName = resolvedName,
                    message = message,
                    onComplete = onDone
                )
            },
            onPublishPublicNotice = { draft, onDone ->
                val resolvedName = DeviceIdentityStore.getSavedGuestName(context)
                    .ifBlank { "Vasnubawans User" }
                communityViewModel.publishNotice(
                    draft = draft,
                    authorName = resolvedName,
                    onResult = onDone
                )
            },
            onRecordPayment = { payeeVpa, upiApp, txnRef, method, payerPhone ->
                saveLocalDeposit(payeeVpa, upiApp, txnRef, method, payerPhone)
                nowMillis = System.currentTimeMillis()
            },
            onPaymentFeedback = { guestPaymentFeedback = it },
            onVerifiedMobileReady = { verifiedPhone -> pendingVerifiedPhone = verifiedPhone },
            viewModel = obituryViewModel
        )
    } else {
        key(signedInUser.uid) {
            AuthenticatedObituryFlow(
                uid = signedInUser.uid,
                userEmail = signedInUser.email,
                appInstalledAtMillis = appInstalledAtMillis,
                nowMillis = nowMillis,
                onRefreshClock = { nowMillis = System.currentTimeMillis() },
                localDeposit = localDeposit,
                onSaveLocalDeposit = ::saveLocalDeposit,
                accessRepository = accessRepository,
                communityViewModel = communityViewModel,
                appConfig = appConfig,
                publicNotices = publicNotices,
                commentsByNoticeId = commentsByNoticeId,
                postingCommentNoticeId = postingCommentNoticeId,
                communityBusy = communityBusy,
                communityFeedback = communityFeedback,
                verifiedPhoneNumber = pendingVerifiedPhone,
                onVerifiedMobileReady = { verifiedPhone -> pendingVerifiedPhone = verifiedPhone },
                onSignOut = ::performSignOut,
                obituryViewModel = obituryViewModel
            )
        }
    }
}

@Composable
private fun AuthenticatedObituryFlow(
    uid: String,
    userEmail: String?,
    appInstalledAtMillis: Long,
    nowMillis: Long,
    onRefreshClock: () -> Unit,
    localDeposit: LocalDepositRecord?,
    onSaveLocalDeposit: (payeeVpa: String, upiApp: String, txnRef: String, method: String, payerPhone: String) -> Unit,
    accessRepository: UserAccessRepository,
    communityViewModel: CommunityViewModel,
    appConfig: AppLiveConfig,
    publicNotices: List<PublicNotice>,
    commentsByNoticeId: Map<String, List<NoticeComment>>,
    postingCommentNoticeId: String?,
    communityBusy: Boolean,
    communityFeedback: String?,
    verifiedPhoneNumber: String?,
    onVerifiedMobileReady: (String) -> Unit,
    onSignOut: () -> Unit,
    obituryViewModel: ObituryViewModel
) {
    val accessViewModel: AccessViewModel = viewModel(
        key = "access_$uid",
        factory = viewModelFactory {
            initializer {
                AccessViewModel(
                    uid = uid,
                    repository = accessRepository,
                    verifiedPhoneNumber = verifiedPhoneNumber
                )
            }
        }
    )

    val accessState by accessViewModel.uiState.collectAsStateWithLifecycle()
    val initError by accessViewModel.initError.collectAsStateWithLifecycle()
    val isSubmittingPayment by accessViewModel.isSubmittingPayment.collectAsStateWithLifecycle()
    val paymentMessage by accessViewModel.paymentMessage.collectAsStateWithLifecycle()

    // If the user already paid locally (within 5 months) before signing in, sync their ₹100 payment to Firestore
    LaunchedEffect(localDeposit, accessState) {
        if (localDeposit != null && localDeposit.isActiveForFiveMonths(nowMillis) && accessState is AccessUiState.NeedsPayment) {
            accessViewModel.recordPayment(
                payeeVpa = localDeposit.payeeVpa,
                upiApp = localDeposit.upiApp,
                transactionRef = localDeposit.transactionRef,
                verificationMethod = localDeposit.verificationMethod,
                payerPhone = localDeposit.payerPhone
            )
        }
    }

    val isAdmin = remember(userEmail) { isAdminAccount(userEmail) }
    val profile = when (val state = accessState) {
        is AccessUiState.NeedsPayment -> state.profile
        is AccessUiState.PaidAccess -> state.profile
        else -> null
    }
    val isProfileLoaded = accessState !is AccessUiState.Loading
    val serviceAccess = remember(isAdmin, appInstalledAtMillis, profile, localDeposit, nowMillis) {
        val hasPaidMarker = profile?.paymentStatus == "PAID" && (profile.amountPaidInr >= OBITURY_ACCESS_FEE_INR)
        ServicePlanManager.evaluateAccess(
            isAdmin = isAdmin,
            appInstalledAtMillis = appInstalledAtMillis,
            profileCreatedAtMillis = profile?.createdAt?.toDate()?.time,
            localPaidAtMillis = localDeposit?.paidAtMillis,
            profilePaidAtMillis = if (hasPaidMarker) profile?.paidAt?.toDate()?.time else null,
            hasUnstampedPaidProfile = hasPaidMarker && profile?.paidAt == null,
            nowMillis = nowMillis
        )
    }
    val hasCreatorAccess = serviceAccess.hasFullAccess
    val accessErrorMessage = when (val state = accessState) {
        is AccessUiState.Error -> state.message
        AccessUiState.Loading -> initError
        else -> null
    }

    ObituryApp(
        currentUid = uid,
        isSignedIn = true,
        isProfileLoaded = isProfileLoaded,
        hasCreatorAccess = hasCreatorAccess,
        serviceAccess = serviceAccess,
        userProfile = profile,
        accessErrorMessage = accessErrorMessage,
        isSubmittingPayment = isSubmittingPayment,
        paymentFeedback = paymentMessage,
        appConfig = appConfig,
        publicNotices = publicNotices,
        commentsByNoticeId = commentsByNoticeId,
        postingCommentNoticeId = postingCommentNoticeId,
        isAdmin = isAdmin,
        isCommunityBusy = communityBusy,
        communityFeedback = communityFeedback,
        onClearCommunityFeedback = communityViewModel::clearFeedback,
        onObserveNoticeComments = communityViewModel::ensureObservingComments,
        onPostComment = { noticeId, authorName, message, onDone ->
            val resolvedName = authorName.trim().ifBlank {
                profile?.accountDisplayLabel() ?: "Community Member"
            }
            communityViewModel.addComment(
                noticeId = noticeId,
                authorName = resolvedName,
                message = message,
                onComplete = onDone
            )
        },
        onDeleteComment = communityViewModel::deleteComment,
        onPublishPublicNotice = { draft, onDone ->
            communityViewModel.publishNotice(
                draft = draft,
                authorName = profile?.accountDisplayLabel() ?: "Vasnubawans User",
                onResult = onDone
            )
        },
        onEditPublicNotice = communityViewModel::editNotice,
        onTogglePinPublicNotice = communityViewModel::togglePinNotice,
        onDeletePublicNotice = communityViewModel::deleteNotice,
        onSaveAdminConfig = communityViewModel::saveAdminConfig,
        onRecordPayment = { payeeVpa, upiApp, txnRef, method, payerPhone ->
            onSaveLocalDeposit(payeeVpa, upiApp, txnRef, method, payerPhone)
            onRefreshClock()
            accessViewModel.recordPayment(
                payeeVpa = payeeVpa,
                upiApp = upiApp,
                transactionRef = txnRef,
                verificationMethod = method,
                payerPhone = payerPhone
            )
        },
        onPaymentFeedback = accessViewModel::setPaymentFeedback,
        onRetryProfileInit = accessViewModel::ensureProfileInitialized,
        onVerifiedMobileReady = onVerifiedMobileReady,
        onSignOut = onSignOut,
        viewModel = obituryViewModel
    )
}

@Composable
private fun AccessErrorScreen(
    message: String,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PaperWhite)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Connection Issue",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaroonPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = CharcoalMuted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaroonPrimary,
                    contentColor = PaperWhite
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Retry", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Sign Out", color = MaroonPrimary)
            }
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = onBack) {
                Text("Back to Home", color = MaroonPrimary)
            }
        }
    }
}

@Composable
fun ObituryApp(
    currentUid: String = "",
    isSignedIn: Boolean = false,
    isProfileLoaded: Boolean = true,
    hasCreatorAccess: Boolean = false,
    serviceAccess: ServiceAccessStatus? = null,
    userProfile: UserAccessProfile? = null,
    accessErrorMessage: String? = null,
    isSubmittingPayment: Boolean = false,
    paymentFeedback: String? = null,
    appConfig: AppLiveConfig = AppLiveConfig(),
    publicNotices: List<PublicNotice> = emptyList(),
    commentsByNoticeId: Map<String, List<NoticeComment>> = emptyMap(),
    postingCommentNoticeId: String? = null,
    isAdmin: Boolean = false,
    isCommunityBusy: Boolean = false,
    communityFeedback: String? = null,
    onClearCommunityFeedback: () -> Unit = {},
    onObserveNoticeComments: (String) -> Unit = {},
    onPostComment: (noticeId: String, authorName: String, message: String, onDone: (Boolean) -> Unit) -> Unit = { _, _, _, _ -> },
    onDeleteComment: (noticeId: String, commentId: String) -> Unit = { _, _ -> },
    onPublishPublicNotice: (com.example.data.NoticeDraft, (Boolean, String) -> Unit) -> Unit = { _, _ -> },
    onEditPublicNotice: (noticeId: String, heading: String, deceasedName: String, bodyText: String, cityOrArea: String, contactNumbers: String) -> Unit = { _, _, _, _, _, _ -> },
    onTogglePinPublicNotice: (PublicNotice) -> Unit = {},
    onDeletePublicNotice: (String) -> Unit = {},
    onSaveAdminConfig: (AppLiveConfig) -> Unit = {},
    onRecordPayment: (payeeVpa: String, upiApp: String, transactionRef: String, verificationMethod: String, payerPhone: String) -> Unit = { _, _, _, _, _ -> },
    onPaymentFeedback: (String?) -> Unit = {},
    onRetryProfileInit: () -> Unit = {},
    onVerifiedMobileReady: (String) -> Unit = {},
    onSignOut: () -> Unit = {},
    viewModel: ObituryViewModel = viewModel()
) {
    val screen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val preferredLanguage by viewModel.preferredLanguage.collectAsStateWithLifecycle()
    val currentDraft by viewModel.currentDraft.collectAsStateWithLifecycle()
    val savedNotices by viewModel.savedNotices.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val todayPublicCount = remember(publicNotices) { publicNotices.count { it.isPostedToday() } }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    LaunchedEffect(communityFeedback) {
        val msg = communityFeedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearCommunityFeedback()
        }
    }

    // Automatically advance out of 1-Tap Sign-In once account & payment status load
    LaunchedEffect(isSignedIn, isProfileLoaded, hasCreatorAccess) {
        if (isSignedIn && isProfileLoaded) {
            viewModel.onSignedInDetected(hasCreatorAccess)
        }
    }

    // Track whether expired payment screen was already auto-shown once this session
    var hasAutoPromptedExpiredPayment by rememberSaveable { mutableStateOf(false) }

    // After 3-day free limit (or 5-month paid plan) ends, automatically show ₹100 payment screen
    LaunchedEffect(isProfileLoaded, serviceAccess?.isPaymentRequiredNow, screen) {
        if (isProfileLoaded && serviceAccess?.isPaymentRequiredNow == true && !hasAutoPromptedExpiredPayment && screen == AppScreen.Home) {
            hasAutoPromptedExpiredPayment = true
            viewModel.openPaymentDeposit(targetCategory = null)
        }
    }

    // Automatically unlock notice form once ₹100 payment is verified
    LaunchedEffect(hasCreatorAccess, serviceAccess?.paidAtMillis) {
        if (hasCreatorAccess) {
            hasAutoPromptedExpiredPayment = false
            viewModel.onPaymentUnlocked()
        }
    }

    fun requestUnlockForCategory(category: NoticeCategory? = null) {
        when {
            hasCreatorAccess && category != null -> viewModel.startNewNotice(category)
            else -> viewModel.openPaymentDeposit(targetCategory = category)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val activeScreen = screen) {
            AppScreen.Home -> {
                HomeScreen(
                    selectedLanguage = preferredLanguage,
                    savedNoticesCount = savedNotices.size,
                    publicNoticesCount = publicNotices.size,
                    todayPublicCount = todayPublicCount,
                    userProfile = userProfile,
                    appConfig = appConfig,
                    isAdmin = isAdmin,
                    hasCreatorAccess = hasCreatorAccess,
                    serviceAccess = serviceAccess,
                    onRequestSignIn = {
                        viewModel.openQuickSignIn(
                            reason = "Sign in with 1 tap to view all 6 Daily Public Pages, post comments, and sync your 5-month ₹$OBITURY_ACCESS_FEE_INR service."
                        )
                    },
                    onRequestDeposit = {
                        viewModel.openPaymentDeposit(targetCategory = null)
                    },
                    onOpenAdminConsole = viewModel::openAdminConsole,
                    onSignOut = onSignOut,
                    onLanguageChange = viewModel::setPreferredLanguage,
                    onSelectCategory = { category ->
                        requestUnlockForCategory(category = category)
                    },
                    onSelectPublicTab = { viewModel.selectPublicTab(null) },
                    onSelectSavedTab = { viewModel.selectTab(isSavedTab = true) }
                )
            }

            is AppScreen.QuickSignIn -> {
                AuthScreen(
                    reasonText = activeScreen.reason,
                    onBack = viewModel::navigateBack,
                    onVerifiedMobileReady = onVerifiedMobileReady
                )
            }

            AppScreen.PaymentDeposit -> {
                when {
                    isSignedIn && accessErrorMessage != null -> {
                        AccessErrorScreen(
                            message = accessErrorMessage,
                            onRetry = onRetryProfileInit,
                            onBack = viewModel::navigateBack,
                            onSignOut = onSignOut
                        )
                    }

                    else -> {
                        PaymentGateScreen(
                            profile = userProfile,
                            appConfig = appConfig,
                            serviceAccess = serviceAccess,
                            isSubmitting = isSubmittingPayment,
                            feedbackMessage = paymentFeedback,
                            onBack = viewModel::navigateBack,
                            onRecordPayment = { payeeVpa, upiApp, transactionRef, verificationMethod, payerPhone ->
                                onRecordPayment(
                                    payeeVpa,
                                    upiApp,
                                    transactionRef,
                                    verificationMethod,
                                    payerPhone.ifBlank { userProfile?.phoneNumber.orEmpty() }
                                )
                            },
                            onFeedbackMessage = onPaymentFeedback,
                            onSignOut = if (isSignedIn) onSignOut else null
                        )
                    }
                }
            }

            AppScreen.PublicNotices -> {
                PublicNoticesScreen(
                    notices = publicNotices,
                    savedNoticesCount = savedNotices.size,
                    currentUid = currentUid,
                    isSignedIn = isSignedIn,
                    isAdmin = isAdmin,
                    commentsByNoticeId = commentsByNoticeId,
                    postingCommentNoticeId = postingCommentNoticeId,
                    onObserveNoticeComments = onObserveNoticeComments,
                    onPostComment = onPostComment,
                    onDeleteComment = onDeleteComment,
                    onSelectCreateTab = { viewModel.selectTab(isSavedTab = false) },
                    onSelectSavedTab = { viewModel.selectTab(isSavedTab = true) },
                    onEditNotice = onEditPublicNotice,
                    onTogglePin = onTogglePinPublicNotice,
                    onDeleteNotice = onDeletePublicNotice
                )
            }

            AppScreen.SavedNotices -> {
                SavedNoticesScreen(
                    notices = savedNotices,
                    publicNoticesCount = publicNotices.size,
                    onSelectCreateTab = { viewModel.selectTab(isSavedTab = false) },
                    onSelectPublicTab = { viewModel.selectPublicTab(null) },
                    onOpenPreview = viewModel::openSavedNoticePreview,
                    onEditNotice = { draft ->
                        if (hasCreatorAccess) {
                            viewModel.editSavedNotice(draft)
                        } else {
                            requestUnlockForCategory(category = draft.category)
                        }
                    },
                    onDuplicateNotice = { draft ->
                        if (hasCreatorAccess) {
                            viewModel.duplicateSavedNotice(draft)
                        } else {
                            requestUnlockForCategory(category = draft.category)
                        }
                    },
                    onDeleteNotice = viewModel::deleteSavedNotice
                )
            }

            AppScreen.AdminConsole -> {
                if (isAdmin) {
                    AdminConsoleScreen(
                        currentConfig = appConfig,
                        publicNotices = publicNotices,
                        commentsByNoticeId = commentsByNoticeId,
                        isBusy = isCommunityBusy,
                        onBack = viewModel::navigateBack,
                        onSaveConfig = onSaveAdminConfig,
                        onEditNotice = onEditPublicNotice,
                        onTogglePinNotice = onTogglePinPublicNotice,
                        onDeleteNotice = onDeletePublicNotice
                    )
                } else {
                    LaunchedEffect(Unit) { viewModel.navigateBack() }
                }
            }

            AppScreen.NoticeForm -> {
                if (!hasCreatorAccess) {
                    LaunchedEffect(Unit) {
                        requestUnlockForCategory(category = currentDraft.category)
                    }
                } else {
                    NoticeFormScreen(
                        draft = currentDraft,
                        savedNotices = savedNotices,
                        onBack = viewModel::navigateBack,
                        onUpdateDraft = viewModel::updateDraft,
                        onPrefillFromSaved = viewModel::prefillCurrentDraftFrom,
                        onAttachPhoto = viewModel::attachPhotoFromUri,
                        onApplyCustomizedPhoto = viewModel::applyCustomizedPhoto,
                        onRemovePhoto = viewModel::removePhoto,
                        onAddFamilyMember = viewModel::addFamilyMember,
                        onUpdateFamilyMember = viewModel::updateFamilyMember,
                        onRemoveFamilyMember = viewModel::removeFamilyMember,
                        onAddContact = viewModel::addContactNumber,
                        onUpdateContact = viewModel::updateContactNumber,
                        onRemoveContact = viewModel::removeContactNumber,
                        onAddLocation = viewModel::addLocationSlot,
                        onUpdateLocation = viewModel::updateLocation,
                        onRemoveLocation = viewModel::removeLocation,
                        onPickLocationOnMap = viewModel::openLocationPicker,
                        onSaveDraft = { viewModel.saveCurrentDraft(showConfirmation = true) },
                        onGenerateNotice = { viewModel.openNoticePreview() }
                    )
                }
            }

            is AppScreen.MapPicker -> {
                val targetLoc = currentDraft.locations.firstOrNull { it.id == activeScreen.locationId }
                    ?: VenueLocation(id = activeScreen.locationId)
                MapLocationPickerScreen(
                    initialLocation = targetLoc,
                    onBack = viewModel::navigateBack,
                    onSaveLocation = viewModel::savePickedLocation
                )
            }

            AppScreen.NoticePreview -> {
                NoticePreviewScreen(
                    draft = currentDraft,
                    onBack = viewModel::navigateBack,
                    onEditDetails = {
                        if (hasCreatorAccess) {
                            viewModel.openEditDetailsFromPreview()
                        } else {
                            requestUnlockForCategory(category = currentDraft.category)
                        }
                    },
                    onUpdateDraft = viewModel::updateDraft,
                    onAttachPhoto = viewModel::attachPhotoFromUri,
                    onApplyCustomizedPhoto = viewModel::applyCustomizedPhoto,
                    onSaveNotice = { viewModel.saveCurrentDraft(showConfirmation = true) },
                    onGetEditableTextDraft = viewModel::getDraftPreparedForTextEditing,
                    onApplyManualText = viewModel::applyManualTextEdits,
                    onResetManualText = viewModel::resetManualTextEdits,
                    onShowMessage = viewModel::showMessage,
                    isPublishingPublic = isCommunityBusy,
                    onPublishToPublicBoard = {
                        if (!hasCreatorAccess) {
                            requestUnlockForCategory(category = currentDraft.category)
                        } else {
                            onPublishPublicNotice(currentDraft) { success, message ->
                                viewModel.showMessage(message)
                                if (success) {
                                    viewModel.selectPublicTab(null)
                                }
                            }
                        }
                    }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp, start = 16.dp, end = 16.dp)
        )
    }
}
