package com.example.auth

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UserAccessRepository(
    private val db: FirebaseFirestore
) {
    private fun requireUserId(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Authentication required before accessing user profile")

    fun observeUserProfile(uid: String): Flow<UserAccessProfile?> {
        return db.collection("users")
            .document(uid)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) {
                    null
                } else {
                    snapshot.toObject(
                        UserAccessProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
    }

    suspend fun ensureUserProfile(
        user: FirebaseUser,
        verifiedPhoneNumber: String? = null
    ): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val resolvedPhone = (verifiedPhoneNumber?.takeIf { it.isNotBlank() } ?: user.phoneNumber.orEmpty()).take(20)
            val authMethod = if (resolvedPhone.isNotBlank()) "CAPTCHA_GOOGLE" else "GOOGLE"

            if (!existing.exists()) {
                val payload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "phoneNumber" to resolvedPhone,
                    "email" to (user.email ?: "").take(120),
                    "displayName" to (user.displayName ?: "").take(80),
                    "authMethod" to authMethod,
                    "paymentStatus" to "UNPAID",
                    "amountPaidInr" to 0,
                    "paidViaApp" to "",
                    "upiTransactionRef" to "",
                    "payeeNumber" to OBITURY_PAYEE_NUMBER,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val currentPhone = existing.getString("phoneNumber").orEmpty()
                val currentEmail = existing.getString("email").orEmpty()
                val currentName = existing.getString("displayName").orEmpty()
                val updates = hashMapOf<String, Any>()
                if (resolvedPhone.isNotBlank() && currentPhone != resolvedPhone) {
                    updates["phoneNumber"] = resolvedPhone
                }
                if (currentEmail.isBlank() && !user.email.isNullOrBlank()) {
                    updates["email"] = user.email!!.take(120)
                }
                if (currentName.isBlank() && !user.displayName.isNullOrBlank()) {
                    updates["displayName"] = user.displayName!!.take(80)
                }
                if (updates.isNotEmpty()) {
                    updates["updatedAt"] = FieldValue.serverTimestamp()
                    docRef.update(updates).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            try {
                handleFirestoreError(e, OperationType.WRITE, path)
            } catch (logged: Exception) {
                Result.failure(logged)
            }
        }
    }

    suspend fun recordUpiPayment(
        payeeVpa: String,
        upiApp: String,
        transactionRef: String,
        verificationMethod: String,
        payerPhone: String
    ): Result<Unit> {
        val uid = requireUserId()
        val userPath = "users/$uid"
        val cleanRef = transactionRef.trim()
        val cleanVpa = payeeVpa.trim()
        val allowedApps = setOf("Google Pay", "Paytm", "PhonePe", "Other UPI", "UPI QR")
        val normalizedApp = if (upiApp in allowedApps) upiApp else "Other UPI"

        if (!UpiPaymentHelper.isValidTransactionRef(cleanRef)) {
            return Result.failure(
                IllegalArgumentException("Enter a valid 12-digit UTR or UPI transaction reference (8-64 characters).")
            )
        }
        if (!UpiPaymentHelper.isValidVpa(cleanVpa)) {
            return Result.failure(
                IllegalArgumentException("Enter a valid UPI ID (for example, $DEFAULT_PAYEE_VPA).")
            )
        }

        return try {
            val currentUser = Firebase.auth.currentUser
                ?: return Result.failure(IllegalStateException("Please sign in again."))

            val userRef = db.collection("users").document(uid)
            val snapshot = userRef.get().await()
            if (!snapshot.exists()) {
                val created = ensureUserProfile(currentUser)
                if (created.isFailure) return created
            }

            val paymentRef = userRef.collection("payments").document()
            val batch = db.batch()

            batch.update(
                userRef,
                mapOf(
                    "paymentStatus" to "PAID",
                    "amountPaidInr" to OBITURY_ACCESS_FEE_INR,
                    "paidViaApp" to normalizedApp,
                    "upiTransactionRef" to cleanRef,
                    "payeeNumber" to OBITURY_PAYEE_NUMBER,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "paidAt" to FieldValue.serverTimestamp()
                )
            )

            batch.set(
                paymentRef,
                hashMapOf<String, Any>(
                    "userId" to uid,
                    "amountInr" to OBITURY_ACCESS_FEE_INR,
                    "currency" to "INR",
                    "payeeNumber" to OBITURY_PAYEE_NUMBER,
                    "payeeVpa" to cleanVpa,
                    "upiApp" to normalizedApp,
                    "transactionRef" to cleanRef,
                    "verificationMethod" to verificationMethod,
                    "status" to "PAID",
                    "payerPhone" to payerPhone.take(20),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            try {
                handleFirestoreError(e, OperationType.WRITE, userPath)
            } catch (logged: Exception) {
                Result.failure(logged)
            }
        }
    }
}
