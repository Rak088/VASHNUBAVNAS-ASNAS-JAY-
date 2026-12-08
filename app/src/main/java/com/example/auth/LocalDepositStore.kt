package com.example.auth

import android.content.Context

data class LocalDepositRecord(
    val payeeVpa: String,
    val upiApp: String,
    val transactionRef: String,
    val verificationMethod: String,
    val payerPhone: String,
    val paidAtMillis: Long
) {
    fun isActiveForFiveMonths(nowMillis: Long = System.currentTimeMillis()): Boolean =
        ServicePlanManager.isPaidSubscriptionActive(paidAtMillis, nowMillis)
}

/**
 * Persists a verified ₹100 deposit receipt locally on-device so users can scan the
 * Google Pay QR barcode, enter their mobile number & 12-digit UTR, and unlock all 6
 * notice creators immediately without being forced into Google account creation.
 * If the user later signs in with Google, MainActivity syncs this receipt to Firestore.
 */
object LocalDepositStore {

    private const val PREFS_NAME = "vasnubawans_local_deposit"
    private const val KEY_IS_PAID = "is_paid"
    private const val KEY_PAYEE_VPA = "payee_vpa"
    private const val KEY_UPI_APP = "upi_app"
    private const val KEY_TXN_REF = "txn_ref"
    private const val KEY_METHOD = "method"
    private const val KEY_PAYER_PHONE = "payer_phone"
    private const val KEY_PAID_AT = "paid_at"

    fun load(context: Context): LocalDepositRecord? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_IS_PAID, false)) return null
        val txnRef = prefs.getString(KEY_TXN_REF, "").orEmpty()
        if (!UpiPaymentHelper.isValidTransactionRef(txnRef)) return null
        return LocalDepositRecord(
            payeeVpa = prefs.getString(KEY_PAYEE_VPA, DEFAULT_PAYEE_VPA).orEmpty()
                .ifBlank { DEFAULT_PAYEE_VPA },
            upiApp = prefs.getString(KEY_UPI_APP, "Google Pay").orEmpty().ifBlank { "Google Pay" },
            transactionRef = txnRef,
            verificationMethod = prefs.getString(KEY_METHOD, "MANUAL_UTR_ENTRY").orEmpty()
                .ifBlank { "MANUAL_UTR_ENTRY" },
            payerPhone = prefs.getString(KEY_PAYER_PHONE, "").orEmpty(),
            paidAtMillis = prefs.getLong(KEY_PAID_AT, System.currentTimeMillis())
        )
    }

    fun save(context: Context, record: LocalDepositRecord) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_IS_PAID, true)
            .putString(KEY_PAYEE_VPA, record.payeeVpa)
            .putString(KEY_UPI_APP, record.upiApp)
            .putString(KEY_TXN_REF, record.transactionRef)
            .putString(KEY_METHOD, record.verificationMethod)
            .putString(KEY_PAYER_PHONE, record.payerPhone)
            .putLong(KEY_PAID_AT, record.paidAtMillis)
            .apply()
    }
}
