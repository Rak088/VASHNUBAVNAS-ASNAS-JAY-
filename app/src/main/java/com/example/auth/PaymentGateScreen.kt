package com.example.auth

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.community.AppLiveConfig
import com.example.notice.QrCodeGenerator
import com.example.ui.SacredShivBackdrop
import com.example.ui.theme.BlushBorder
import com.example.ui.theme.CharcoalMuted
import com.example.ui.theme.DangerRed
import com.example.ui.theme.IconAmber
import com.example.ui.theme.IconBlue
import com.example.ui.theme.IconEmerald
import com.example.ui.theme.IconSaffron
import com.example.ui.theme.IconTeal
import com.example.ui.theme.IconViolet
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MagentaAccent
import com.example.ui.theme.MaroonPrimary
import com.example.ui.theme.OnColoredSubtitle
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SacredGoldGlow
import com.example.ui.theme.SuccessGreen

private val GooglePayBlue = Color(0xFF1A56DB)
private val GooglePayBlueEnd = Color(0xFF1E78E8)
private val PaytmNavy = Color(0xFF002970)
private val PaytmSky = Color(0xFF008FD5)
private val PhonePePurple = Color(0xFF5F259F)

@Composable
fun PaymentGateScreen(
    profile: UserAccessProfile? = null,
    appConfig: AppLiveConfig = AppLiveConfig(),
    serviceAccess: ServiceAccessStatus? = null,
    isSubmitting: Boolean,
    feedbackMessage: String?,
    onBack: (() -> Unit)? = null,
    onRecordPayment: (payeeVpa: String, upiApp: String, transactionRef: String, verificationMethod: String, payerPhone: String) -> Unit,
    onFeedbackMessage: (String?) -> Unit,
    onSignOut: (() -> Unit)? = null
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }
    val context = LocalContext.current

    var payerPhoneInput by rememberSaveable { mutableStateOf(profile?.phoneNumber.orEmpty()) }
    var utrInput by rememberSaveable { mutableStateOf("") }
    var selectedManualApp by rememberSaveable { mutableStateOf("Google Pay") }
    var activeLaunchApp by rememberSaveable { mutableStateOf("Google Pay") }
    var activeLaunchTxnRef by rememberSaveable { mutableStateOf("") }
    var showFullQrDialog by remember { mutableStateOf(false) }

    val activePayeeVpa = remember(appConfig.gpayQrPayload, appConfig.gpayUpiId) {
        UpiPaymentHelper.resolveActivePayeeVpa(appConfig.gpayQrPayload, appConfig.gpayUpiId)
    }

    val qrPayloadString = remember(appConfig.gpayQrPayload, appConfig.gpayUpiId) {
        UpiPaymentHelper.resolvePaymentQrPayload(
            customQrPayload = appConfig.gpayQrPayload,
            customUpiId = appConfig.gpayUpiId,
            amountInr = OBITURY_ACCESS_FEE_INR
        )
    }

    val gpayQrBitmap = remember(qrPayloadString) {
        QrCodeGenerator.generateGpayStyledQrBitmap(qrPayloadString, 640)
    }

    fun copyPayeeNumber() {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Paytm & Google Pay Number", OBITURY_PAYEE_NUMBER))
        Toast.makeText(
            context,
            "Copied $OBITURY_PAYEE_NUMBER — pay ₹$OBITURY_ACCESS_FEE_INR via Paytm or Google Pay",
            Toast.LENGTH_LONG
        ).show()
    }

    fun saveQrBarcodeToGallery(bitmap: Bitmap) {
        try {
            val fileName = "Vasnubawans_GPay_QR_${System.currentTimeMillis() % 10000}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/VasnubawansAsnasJay")
                }
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                Toast.makeText(
                    context,
                    "Google Pay QR saved to Gallery. Open Google Pay or Paytm -> Scan from Gallery.",
                    Toast.LENGTH_LONG
                ).show()
            }
        } catch (_: Exception) {
            Toast.makeText(context, "Could not save QR barcode.", Toast.LENGTH_SHORT).show()
        }
    }

    val upiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        val fallbackRef = activeLaunchTxnRef.ifBlank { UpiPaymentHelper.generateTransactionRef() }
        when (val outcome = UpiPaymentHelper.parseUpiIntentResponse(activityResult.data, fallbackRef)) {
            is UpiPaymentOutcome.Success -> {
                val normalizedPhone = UpiPaymentHelper.normalizePhoneToE164(payerPhoneInput)
                    ?: payerPhoneInput.trim().take(20)
                onRecordPayment(
                    activePayeeVpa,
                    activeLaunchApp,
                    outcome.transactionRef,
                    "UPI_INTENT_CALLBACK",
                    normalizedPhone
                )
            }
            is UpiPaymentOutcome.Pending -> {
                onFeedbackMessage(outcome.message)
            }
            is UpiPaymentOutcome.CancelledOrFailed -> {
                onFeedbackMessage(outcome.message)
            }
        }
    }

    fun launchUpiApp(app: UpiPaymentApp) {
        onFeedbackMessage(null)
        val txnRef = UpiPaymentHelper.generateTransactionRef()
        activeLaunchApp = app.displayName
        activeLaunchTxnRef = txnRef
        selectedManualApp = app.displayName

        val (intent, directMatch) = UpiPaymentHelper.buildUpiLaunchIntent(
            context = context,
            app = app,
            payeeVpa = activePayeeVpa,
            txnRef = txnRef
        )
        try {
            if (!directMatch && app.packageName != null) {
                Toast.makeText(
                    context,
                    "${app.displayName} not found — opening available UPI apps",
                    Toast.LENGTH_SHORT
                ).show()
            }
            upiLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            onFeedbackMessage(
                "No UPI app found on this device. Scan the QR barcode or pay ₹$OBITURY_ACCESS_FEE_INR via Paytm / Google Pay to $OBITURY_PAYEE_NUMBER from another phone, then enter your 12-digit UTR below."
            )
        }
    }

    // Full-screen crisp Google Pay / Paytm QR Zoom Dialog
    if (showFullQrDialog && gpayQrBitmap != null) {
        Dialog(
            onDismissRequest = { showFullQrDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PaperWhite,
                border = BorderStroke(1.5.dp, SacredGoldGlow.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 420.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Google Pay & Paytm QR",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = GooglePayBlue
                        )
                        IconButton(onClick = { showFullQrDialog = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = DangerRed)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Image(
                        bitmap = gpayQrBitmap.asImageBitmap(),
                        contentDescription = "Full-size Google Pay QR barcode for ₹$OBITURY_ACCESS_FEE_INR payment",
                        modifier = Modifier
                            .size(290.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Scan or Pay via Paytm / Google Pay: $OBITURY_PAYEE_NUMBER",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkBlack,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "₹$OBITURY_ACCESS_FEE_INR for $PAID_SERVICE_MONTHS months service • Accepted by Google Pay, Paytm, PhonePe & all UPI apps",
                        style = MaterialTheme.typography.bodySmall,
                        color = CharcoalMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { saveQrBarcodeToGallery(gpayQrBitmap) },
                        colors = ButtonDefaults.buttonColors(containerColor = IconEmerald),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save Barcode to Gallery", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    SacredShivBackdrop(scrimIntensity = 0.56f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Crisp frosted header bar over Shiv Shankar backdrop
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PaperWhite.copy(alpha = 0.95f),
                    border = BorderStroke(1.2.dp, SacredGoldGlow.copy(alpha = 0.55f)),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (onBack != null) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier.testTag("payment_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = stringResource(R.string.content_desc_back),
                                        tint = MaroonPrimary
                                    )
                                }
                            }
                            Image(
                                painter = painterResource(id = R.drawable.obitury_icon_clean),
                                contentDescription = stringResource(R.string.content_desc_app_logo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, SacredGoldGlow, CircleShape)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaroonPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = profile?.accountDisplayLabel() ?: "₹$OBITURY_ACCESS_FEE_INR • $PAID_SERVICE_MONTHS Months Service",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = CharcoalMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (profile != null && onSignOut != null) {
                            TextButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = stringResource(R.string.action_sign_out),
                                    tint = DangerRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.action_sign_out),
                                    color = DangerRed,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // HERO GOOGLE PAY & PAYTM QR BARCODE + NUMBER CARD
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = PaperWhite.copy(alpha = 0.97f),
                    border = BorderStroke(1.5.dp, SacredGoldGlow.copy(alpha = 0.7f)),
                    shadowElevation = 5.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gpay_barcode_hero_card")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Vibrant Maroon-to-Magenta Gradient Fee Header
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(MaroonPrimary, MagentaAccent)
                                    )
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = stringResource(R.string.payment_gate_badge),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = OnColoredSubtitle,
                                    letterSpacing = 1.sp
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.CurrencyRupee,
                                        contentDescription = null,
                                        tint = PaperWhite,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Text(
                                        text = "$OBITURY_ACCESS_FEE_INR",
                                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp),
                                        color = PaperWhite,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = when (serviceAccess?.state) {
                                        ServiceAccessState.TRIAL_EXPIRED ->
                                            "3-Day Free Limit Completed • Pay ₹$OBITURY_ACCESS_FEE_INR to Continue Service for $PAID_SERVICE_MONTHS Months"
                                        ServiceAccessState.SUBSCRIPTION_EXPIRED ->
                                            "$PAID_SERVICE_MONTHS-Month Service Ended • Pay ₹$OBITURY_ACCESS_FEE_INR to Renew for $PAID_SERVICE_MONTHS Months"
                                        ServiceAccessState.FREE_TRIAL_ACTIVE ->
                                            "Free Trial (${serviceAccess.formattedCountdown()}) • Pay ₹$OBITURY_ACCESS_FEE_INR for $PAID_SERVICE_MONTHS Months Service"
                                        else ->
                                            "Free for $FREE_TRIAL_DAYS days • Pay ₹$OBITURY_ACCESS_FEE_INR to Continue Service for $PAID_SERVICE_MONTHS Months"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = OnColoredSubtitle,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(6.dp))
                                val projectedExpiry = remember {
                                    val tempStatus = ServicePlanManager.evaluateAccess(
                                        isAdmin = false,
                                        appInstalledAtMillis = System.currentTimeMillis()
                                    )
                                    tempStatus.formattedDate(ServicePlanManager.addFiveMonths(System.currentTimeMillis()))
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = PaperWhite.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        text = "5 Months Validity • Active till $projectedExpiry",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = PaperWhite,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        // QR Barcode + Paytm / Google Pay Number Body
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Highlighted Paytm & Google Pay Mobile Number Strip (9797455459)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFFF0F6FF),
                                border = BorderStroke(1.3.dp, GooglePayBlue.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("payee_number_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = GooglePayBlue
                                        ) {
                                            Text(
                                                text = "Google Pay",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = PaperWhite,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = PaytmNavy
                                        ) {
                                            Text(
                                                text = "Paytm",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF4CD6FF),
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(PaperWhite)
                                                    .border(1.2.dp, GooglePayBlue.copy(alpha = 0.45f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PhoneAndroid,
                                                    contentDescription = null,
                                                    tint = GooglePayBlue,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = "Paytm & Google Pay Number",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = CharcoalMuted
                                                )
                                                Text(
                                                    text = OBITURY_PAYEE_NUMBER,
                                                    style = MaterialTheme.typography.titleLarge,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = PaytmNavy,
                                                    letterSpacing = 1.sp,
                                                    modifier = Modifier.testTag("payee_mobile_number_text")
                                                )
                                            }
                                        }
                                        Button(
                                            onClick = { copyPayeeNumber() },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = GooglePayBlue,
                                                contentColor = PaperWhite
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .height(40.dp)
                                                .testTag("copy_payee_number_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "Copy payment number",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text("Copy", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = null,
                                    tint = IconBlue,
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Official Google Pay / Paytm QR Barcode",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = InkBlack
                                )
                            }
                            Spacer(Modifier.height(10.dp))

                            if (gpayQrBitmap != null) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.5.dp, GooglePayBlue.copy(alpha = 0.35f)),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .clickable { showFullQrDialog = true }
                                        .testTag("gpay_qr_barcode_image")
                                ) {
                                    Image(
                                        bitmap = gpayQrBitmap.asImageBitmap(),
                                        contentDescription = "Google Pay QR barcode to deposit ₹$OBITURY_ACCESS_FEE_INR",
                                        modifier = Modifier
                                            .padding(10.dp)
                                            .size(218.dp)
                                    )
                                }

                                Spacer(Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showFullQrDialog = true },
                                        border = BorderStroke(1.2.dp, IconBlue.copy(alpha = 0.6f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = Color(0xFFF3F8FF),
                                            contentColor = IconBlue
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("zoom_gpay_qr_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ZoomIn,
                                            contentDescription = null,
                                            tint = IconBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Enlarge QR", color = IconBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { saveQrBarcodeToGallery(gpayQrBitmap) },
                                        border = BorderStroke(1.2.dp, IconEmerald.copy(alpha = 0.6f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = Color(0xFFF1FBF6),
                                            contentColor = IconEmerald
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("save_gpay_qr_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = null,
                                            tint = IconEmerald,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Save Barcode", color = IconEmerald, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Scan with Google Pay, Paytm, PhonePe, or send ₹$OBITURY_ACCESS_FEE_INR directly to $OBITURY_PAYEE_NUMBER.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CharcoalMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                if (!feedbackMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PaperWhite.copy(alpha = 0.96f),
                        border = BorderStroke(1.2.dp, DangerRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = feedbackMessage,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = DangerRed,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Quick 1-Tap Brand-Colored UPI App Launch Buttons
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PaperWhite.copy(alpha = 0.96f),
                    border = BorderStroke(1.2.dp, GooglePayBlue.copy(alpha = 0.35f)),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Payment,
                                contentDescription = null,
                                tint = GooglePayBlue,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Open Paytm or Google Pay Directly",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = InkBlack
                            )
                        }
                        Spacer(Modifier.height(10.dp))

                        ColoredUpiAppButton(
                            title = "Pay ₹$OBITURY_ACCESS_FEE_INR with Google Pay",
                            subtitle = "Google Pay to $OBITURY_PAYEE_NUMBER",
                            startColor = GooglePayBlue,
                            endColor = GooglePayBlueEnd,
                            iconTint = GooglePayBlue,
                            enabled = !isSubmitting,
                            onClick = { launchUpiApp(UpiPaymentApp.GOOGLE_PAY) },
                            modifier = Modifier.testTag("pay_gpay_button")
                        )

                        Spacer(Modifier.height(10.dp))

                        ColoredUpiAppButton(
                            title = "Pay ₹$OBITURY_ACCESS_FEE_INR with Paytm",
                            subtitle = "Paytm to $OBITURY_PAYEE_NUMBER",
                            startColor = PaytmNavy,
                            endColor = PaytmSky,
                            iconTint = PaytmNavy,
                            enabled = !isSubmitting,
                            onClick = { launchUpiApp(UpiPaymentApp.PAYTM) },
                            modifier = Modifier.testTag("pay_paytm_button")
                        )

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { launchUpiApp(UpiPaymentApp.PHONE_PE) },
                                enabled = !isSubmitting,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PhonePePurple,
                                    contentColor = PaperWhite
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pay_phonepe_button")
                            ) {
                                Text("PhonePe", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }

                            Button(
                                onClick = { launchUpiApp(UpiPaymentApp.OTHER_UPI) },
                                enabled = !isSubmitting,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = IconTeal,
                                    contentColor = PaperWhite
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pay_other_upi_button")
                            ) {
                                Text("Other UPI", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Step 2: Manual UTR / UPI Reference Verification Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PaperWhite.copy(alpha = 0.96f),
                    border = BorderStroke(1.2.dp, SuccessGreen.copy(alpha = 0.45f)),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = IconEmerald,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Completed Payment? Enter 12-Digit UTR",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = InkBlack
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "After paying ₹$OBITURY_ACCESS_FEE_INR via Google Pay / Paytm ($OBITURY_PAYEE_NUMBER) or QR barcode, enter your 12-digit UTR below to continue service for $PAID_SERVICE_MONTHS months.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CharcoalMuted
                        )

                        Spacer(Modifier.height(10.dp))

                        val appOptions = listOf(
                            "Google Pay" to GooglePayBlue,
                            "Paytm" to PaytmNavy,
                            "UPI QR" to IconSaffron,
                            "PhonePe" to PhonePePurple,
                            "Other UPI" to IconTeal
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            appOptions.forEach { (appLabel, chipColor) ->
                                FilterChip(
                                    selected = selectedManualApp == appLabel,
                                    onClick = { selectedManualApp = appLabel },
                                    label = { Text(appLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = chipColor,
                                        selectedLabelColor = PaperWhite,
                                        containerColor = PaperWhite,
                                        labelColor = chipColor
                                    )
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = payerPhoneInput,
                            onValueChange = { next ->
                                val clean = next.filter { it.isDigit() || it == '+' || it == ' ' }
                                if (clean.length <= 15) {
                                    payerPhoneInput = clean
                                    onFeedbackMessage(null)
                                }
                            },
                            label = { Text("Your Mobile Number (Optional for Receipt)") },
                            placeholder = { Text("e.g. 9876543210") },
                            prefix = {
                                Text(
                                    text = "+91 ",
                                    fontWeight = FontWeight.Bold,
                                    color = IconBlue
                                )
                            },
                            singleLine = true,
                            enabled = !isSubmitting,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Next
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = IconBlue,
                                unfocusedBorderColor = BlushBorder,
                                focusedContainerColor = PaperWhite,
                                unfocusedContainerColor = PaperWhite,
                                focusedLabelColor = IconBlue
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("deposit_mobile_input")
                        )

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = utrInput,
                            onValueChange = { next ->
                                val clean = next.filter { it.isLetterOrDigit() || it == '-' || it == '_' || it == '.' }
                                if (clean.length <= 64) {
                                    utrInput = clean
                                    onFeedbackMessage(null)
                                }
                            },
                            label = { Text("UTR / UPI Reference Number") },
                            placeholder = { Text("e.g. 434219876543") },
                            singleLine = true,
                            enabled = !isSubmitting,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Ascii,
                                imeAction = ImeAction.Done
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = IconEmerald,
                                unfocusedBorderColor = BlushBorder,
                                focusedContainerColor = PaperWhite,
                                unfocusedContainerColor = PaperWhite,
                                focusedLabelColor = IconEmerald
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("utr_input")
                        )

                        Spacer(Modifier.height(12.dp))

                        Button(
                            onClick = {
                                val normalizedPhone = UpiPaymentHelper.normalizePhoneToE164(payerPhoneInput)
                                    ?: payerPhoneInput.trim().take(20)
                                onRecordPayment(
                                    activePayeeVpa,
                                    selectedManualApp,
                                    utrInput.trim(),
                                    "MANUAL_UTR_ENTRY",
                                    normalizedPhone
                                )
                            },
                            enabled = !isSubmitting && UpiPaymentHelper.isValidTransactionRef(utrInput),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SuccessGreen,
                                contentColor = PaperWhite
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("confirm_utr_button")
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = PaperWhite
                                )
                                Spacer(Modifier.width(10.dp))
                                Text("Verifying Deposit…", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Confirm ₹$OBITURY_ACCESS_FEE_INR Payment ($PAID_SERVICE_MONTHS Months)",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PaperWhite.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, BlushBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (profile != null) {
                            "Every user gets $FREE_TRIAL_DAYS days free from app upload date. After $FREE_TRIAL_DAYS days, ₹$OBITURY_ACCESS_FEE_INR continues full service for $PAID_SERVICE_MONTHS months (${profile.accountDisplayLabel()})."
                        } else {
                            "Every user gets $FREE_TRIAL_DAYS days free from app upload date. After $FREE_TRIAL_DAYS days, pay ₹$OBITURY_ACCESS_FEE_INR to continue service for $PAID_SERVICE_MONTHS months — no Google account needed."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = InkBlack,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ColoredUpiAppButton(
    title: String,
    subtitle: String,
    startColor: Color,
    endColor: Color,
    iconTint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, PaperWhite.copy(alpha = 0.55f)),
        shadowElevation = 3.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(startColor, endColor)))
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(PaperWhite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = PaperWhite
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = OnColoredSubtitle
                )
            }
        }
    }
}
