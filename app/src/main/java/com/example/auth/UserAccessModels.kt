package com.example.auth

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val OBITURY_ACCESS_FEE_INR = 100
const val OBITURY_PAYEE_NUMBER = "9797455459"
const val OBITURY_PAYEE_NAME = "Vasnubawans Asnas Jay"
const val DEFAULT_PAYEE_VPA = "9797455459@okaxis"

val SUPPORTED_UPI_HANDLES = listOf(
    "@upi",
    "@okaxis",
    "@oksbi",
    "@okhdfcbank",
    "@okicici",
    "@paytm",
    "@ybl",
    "@ibl"
)

@Keep
@IgnoreExtraProperties
data class UserAccessProfile(
    @DocumentId val documentId: String = "",
    val userId: String = "",
    val phoneNumber: String = "",
    val email: String = "",
    val displayName: String = "",
    val authMethod: String = "CAPTCHA_GOOGLE",
    val paymentStatus: String = "UNPAID",
    val amountPaidInr: Int = 0,
    val paidViaApp: String = "",
    val upiTransactionRef: String = "",
    val payeeNumber: String = OBITURY_PAYEE_NUMBER,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @ServerTimestamp val paidAt: Timestamp? = null
)

fun UserAccessProfile.hasPaidAccess(nowMillis: Long = System.currentTimeMillis()): Boolean {
    if (paymentStatus != "PAID" || amountPaidInr < OBITURY_ACCESS_FEE_INR) return false
    val paidMillis = paidAt?.toDate()?.time ?: return true
    return ServicePlanManager.isPaidSubscriptionActive(paidMillis, nowMillis)
}

fun UserAccessProfile.accountDisplayLabel(): String = when {
    phoneNumber.isNotBlank() -> phoneNumber
    email.isNotBlank() -> email
    displayName.isNotBlank() -> displayName
    else -> "Registered User"
}

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val documentId: String = "",
    val userId: String = "",
    val amountInr: Int = OBITURY_ACCESS_FEE_INR,
    val currency: String = "INR",
    val payeeNumber: String = OBITURY_PAYEE_NUMBER,
    val payeeVpa: String = DEFAULT_PAYEE_VPA,
    val upiApp: String = "Google Pay",
    val transactionRef: String = "",
    val verificationMethod: String = "UPI_INTENT_CALLBACK",
    val status: String = "PAID",
    val payerPhone: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
