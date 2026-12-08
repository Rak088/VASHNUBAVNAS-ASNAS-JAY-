package com.example.auth

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import java.util.Locale

enum class UpiPaymentApp(
    val displayName: String,
    val packageName: String?
) {
    GOOGLE_PAY("Google Pay", "com.google.android.apps.nbu.paisa.user"),
    PAYTM("Paytm", "net.one97.paytm"),
    PHONE_PE("PhonePe", "com.phonepe.app"),
    OTHER_UPI("Other UPI", null)
}

sealed interface UpiPaymentOutcome {
    data class Success(val transactionRef: String) : UpiPaymentOutcome
    data class Pending(val message: String) : UpiPaymentOutcome
    data class CancelledOrFailed(val message: String) : UpiPaymentOutcome
}

object UpiPaymentHelper {

    private val VPA_REGEX = Regex("^[^\\s@]+@[^\\s@]+$")
    private val TXN_REF_REGEX = Regex("^[A-Za-z0-9._-]{8,64}$")
    private val INDIAN_10_DIGIT_REGEX = Regex("^[6-9]\\d{9}$")
    private val E164_REGEX = Regex("^\\+[1-9]\\d{7,14}$")

    fun buildPayeeVpa(handle: String): String {
        val cleanHandle = handle.trim().lowercase(Locale.ROOT)
        return when {
            cleanHandle.contains("@") && !cleanHandle.startsWith("@") -> cleanHandle
            cleanHandle.startsWith("@") -> "$OBITURY_PAYEE_NUMBER$cleanHandle"
            cleanHandle.isBlank() -> DEFAULT_PAYEE_VPA
            else -> "$OBITURY_PAYEE_NUMBER@$cleanHandle"
        }
    }

    fun isValidVpa(vpa: String): Boolean {
        val trimmed = vpa.trim()
        return trimmed.length in 3..80 && VPA_REGEX.matches(trimmed)
    }

    fun isValidTransactionRef(ref: String): Boolean {
        val trimmed = ref.trim()
        return TXN_REF_REGEX.matches(trimmed)
    }

    fun normalizePhoneToE164(raw: String): String? {
        val cleaned = raw.trim().replace(" ", "").replace("-", "").replace("(", "").replace(")", "")
        if (INDIAN_10_DIGIT_REGEX.matches(cleaned)) {
            return "+91$cleaned"
        }
        if (cleaned.startsWith("91") && cleaned.length == 12 && INDIAN_10_DIGIT_REGEX.matches(cleaned.substring(2))) {
            return "+$cleaned"
        }
        if (cleaned.startsWith("0") && cleaned.length == 11 && INDIAN_10_DIGIT_REGEX.matches(cleaned.substring(1))) {
            return "+91${cleaned.substring(1)}"
        }
        if (E164_REGEX.matches(cleaned)) {
            return cleaned
        }
        return null
    }

    fun generateTransactionRef(): String {
        val timestamp = System.currentTimeMillis().toString().takeLast(10)
        val suffix = (1000..9999).random()
        return "OBIT${timestamp}${suffix}"
    }

    fun buildUpiPaymentUri(
        payeeVpa: String = DEFAULT_PAYEE_VPA,
        amountInr: Int = OBITURY_ACCESS_FEE_INR,
        txnRef: String = generateTransactionRef(),
        note: String = "Vasnubawans Asnas Jay Access Fee"
    ): Uri {
        val cleanVpa = if (isValidVpa(payeeVpa)) payeeVpa.trim() else DEFAULT_PAYEE_VPA
        return Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", cleanVpa)
            .appendQueryParameter("pn", OBITURY_PAYEE_NAME)
            .appendQueryParameter("tr", txnRef)
            .appendQueryParameter("tn", note)
            .appendQueryParameter("am", String.format(Locale.US, "%d.00", amountInr))
            .appendQueryParameter("cu", "INR")
            .build()
    }

    /**
     * Resolves the active Google Pay QR barcode payload string from Admin config (custom QR payload
     * or custom Google Pay UPI ID) or falls back cleanly to the default ₹100 Google Pay UPI QR URI.
     */
    fun resolvePaymentQrPayload(
        customQrPayload: String,
        customUpiId: String,
        amountInr: Int = OBITURY_ACCESS_FEE_INR
    ): String {
        val trimmedPayload = customQrPayload.trim()
        if (trimmedPayload.startsWith("upi://pay", ignoreCase = true)) {
            return runCatching {
                val parsed = Uri.parse(trimmedPayload)
                if (parsed.getQueryParameter("am").isNullOrBlank()) {
                    parsed.buildUpon()
                        .appendQueryParameter("am", String.format(Locale.US, "%d.00", amountInr))
                        .appendQueryParameter("cu", "INR")
                        .build()
                        .toString()
                } else {
                    trimmedPayload
                }
            }.getOrDefault(trimmedPayload)
        }
        val activeVpa = if (isValidVpa(customUpiId)) customUpiId.trim() else DEFAULT_PAYEE_VPA
        return buildUpiPaymentUri(
            payeeVpa = activeVpa,
            amountInr = amountInr,
            txnRef = "VAJ100GPAY",
            note = "Vasnubawans Asnas Jay Deposit"
        ).toString()
    }

    fun resolveActivePayeeVpa(customQrPayload: String, customUpiId: String): String {
        if (isValidVpa(customUpiId)) return customUpiId.trim()
        val trimmedPayload = customQrPayload.trim()
        if (trimmedPayload.startsWith("upi://pay", ignoreCase = true)) {
            val pa = runCatching { Uri.parse(trimmedPayload).getQueryParameter("pa") }.getOrNull()
            if (!pa.isNullOrBlank() && isValidVpa(pa)) return pa.trim()
        }
        return DEFAULT_PAYEE_VPA
    }

    fun isAppInstalled(context: Context, packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return false
        return try {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun buildUpiLaunchIntent(
        context: Context,
        app: UpiPaymentApp,
        payeeVpa: String,
        txnRef: String
    ): Pair<Intent, Boolean> {
        val upiUri = buildUpiPaymentUri(payeeVpa = payeeVpa, txnRef = txnRef)
        val baseIntent = Intent(Intent.ACTION_VIEW, upiUri)
        val targetPackage = app.packageName
        if (!targetPackage.isNullOrBlank() && isAppInstalled(context, targetPackage)) {
            baseIntent.setPackage(targetPackage)
            return baseIntent to true
        }
        return Intent.createChooser(baseIntent, "Pay ₹$OBITURY_ACCESS_FEE_INR via UPI") to false
    }

    fun parseUpiIntentResponse(
        data: Intent?,
        fallbackTxnRef: String
    ): UpiPaymentOutcome {
        val response = data?.getStringExtra("response")
            ?: data?.getStringExtra("Status")
            ?: return UpiPaymentOutcome.CancelledOrFailed(
                "No confirmation received from the UPI app. If ₹100 was debited, enter your 12-digit UTR below."
            )

        return parseUpiResponseString(response, fallbackTxnRef)
    }

    fun parseUpiResponseString(
        response: String,
        fallbackTxnRef: String
    ): UpiPaymentOutcome {
        val pairs = response.split("&")
            .mapNotNull { segment ->
                val idx = segment.indexOf('=')
                if (idx <= 0) null
                else segment.substring(0, idx).trim().lowercase(Locale.ROOT) to
                    Uri.decode(segment.substring(idx + 1).trim())
            }
            .toMap()

        val status = pairs["status"]?.uppercase(Locale.ROOT) ?: response.trim().uppercase(Locale.ROOT)
        val responseCode = pairs["responsecode"] ?: ""
        val approvalRef = pairs["approvalrefno"]?.takeIf { isValidTransactionRef(it) }
        val txnId = pairs["txnid"]?.takeIf { isValidTransactionRef(it) }
        val txnRef = pairs["txnref"]?.takeIf { isValidTransactionRef(it) }
        val resolvedRef = approvalRef ?: txnId ?: txnRef ?: fallbackTxnRef

        return when {
            status == "SUCCESS" || (responseCode == "00" && status != "FAILURE" && status != "FAILED") -> {
                UpiPaymentOutcome.Success(transactionRef = resolvedRef)
            }
            status == "SUBMITTED" || status == "PENDING" -> {
                UpiPaymentOutcome.Pending(
                    "Payment is processing in your UPI app. Once completed, enter the 12-digit UTR below to unlock Vasnubawans Asnas Jay."
                )
            }
            else -> {
                UpiPaymentOutcome.CancelledOrFailed(
                    "Payment was not completed. Please retry via Google Pay, Paytm, PhonePe, or enter your UTR if already paid."
                )
            }
        }
    }
}
