package com.example.community

import com.example.auth.OperationType
import com.example.auth.handleFirestoreError
import com.example.data.NoticeDraft
import com.example.notice.NoticeTemplateEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CommunityRepository(
    private val db: FirebaseFirestore,
    private val guestAuthorIdProvider: () -> String = { "guest_device_default" }
) {
    private fun requireUid(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in to perform this action.")

    private fun resolveAuthorUid(): String =
        Firebase.auth.currentUser?.uid ?: guestAuthorIdProvider()

    fun observeAppConfig(): Flow<AppLiveConfig> {
        return db.collection("appConfig")
            .document("global")
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) {
                    AppLiveConfig()
                } else {
                    snapshot.toObject(
                        AppLiveConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: AppLiveConfig()
                }
            }
    }

    fun observePublicNotices(): Flow<List<PublicNotice>> {
        return db.collection("publicNotices")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(80)
            .snapshots()
            .map { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        PublicNotice::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                // Keep admin-pinned notices cleanly at the top without requiring a composite index
                list.sortedWith(
                    compareByDescending<PublicNotice> { it.pinned }
                        .thenByDescending { it.createdAt?.seconds ?: 0L }
                )
            }
    }

    suspend fun publishNotice(
        draft: NoticeDraft,
        authorDisplayName: String
    ): Result<String> {
        val uid = resolveAuthorUid()
        val rendered = NoticeTemplateEngine.generate(draft)
        val fullBody = NoticeTemplateEngine.buildPlainTextNotice(draft).trim().take(3500)
        val deceased = draft.deceasedName.trim()
            .ifBlank { draft.customHeading.trim() }
            .ifBlank { draft.category.displayTitle }
            .take(120)
        val ceremonyParts = buildList {
            if (draft.ceremonyDate.isNotBlank()) add(draft.ceremonyDate.trim())
            if (draft.ceremonyTime.isNotBlank()) add(draft.ceremonyTime.trim())
            val venue = draft.ceremonyVenue.ifBlank { draft.mourningVenue }.ifBlank { draft.assemblyAddress }
            if (venue.isNotBlank()) add(venue.trim())
        }
        val ceremonySummary = ceremonyParts.joinToString(" • ").take(300)
        val cityOrArea = draft.presentAddress.ifBlank { draft.originallyFrom }.ifBlank { draft.placeOfDemise }.trim().take(120)
        val contacts = draft.contacts
            .mapNotNull { c -> c.phoneNumber.trim().takeIf { it.isNotBlank() } }
            .joinToString(", ")
            .take(160)

        val primaryMapsUrl = draft.activeLocations()
            .firstOrNull()
            ?.resolvedMapsUrl()
            ?.takeIf { it.startsWith("https://www.google.com/maps/") }
            ?.take(300)
            ?: ""

        val encodedPhoto = encodePhotoThumbnailBase64(draft.photoPath)

        val payload = hashMapOf<String, Any>(
            "authorUid" to uid,
            "authorName" to authorDisplayName.trim().ifBlank { "Community Member" }.take(80),
            "category" to draft.category.name,
            "language" to draft.language.name,
            "deceasedName" to deceased,
            "heading" to rendered.heading.ifBlank { draft.category.displayTitle }.trim().take(160),
            "bodyText" to fullBody.ifBlank { rendered.heading.ifBlank { deceased } },
            "ceremonySummary" to ceremonySummary,
            "cityOrArea" to cityOrArea,
            "contactNumbers" to contacts,
            "mapsUrl" to primaryMapsUrl,
            "pinned" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (encodedPhoto.isNotEmpty()) {
            payload["photoBase64"] = encodedPhoto
        }

        return try {
            val ref = db.collection("publicNotices").document()
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            try {
                handleFirestoreError(e, OperationType.CREATE, "publicNotices")
            } catch (logged: Exception) {
                Result.failure(logged)
            }
        }
    }

    private suspend fun encodePhotoThumbnailBase64(photoPath: String?): String {
        if (photoPath.isNullOrBlank()) return ""
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val file = java.io.File(photoPath)
                if (!file.exists() || !file.canRead()) return@withContext ""
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeFile(file.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext ""

                val maxDim = 760
                var sample = 1
                while ((bounds.outWidth / sample) > maxDim * 2 || (bounds.outHeight / sample) > maxDim * 2) {
                    sample *= 2
                }
                val decodeOpts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                val decoded = android.graphics.BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
                    ?: return@withContext ""

                val scale = minOf(
                    maxDim.toFloat() / decoded.width.toFloat(),
                    maxDim.toFloat() / decoded.height.toFloat(),
                    1f
                )
                val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
                val scaled = if (scale < 1f) {
                    android.graphics.Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                        if (it !== decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }

                val out = java.io.ByteArrayOutputStream()
                var quality = 82
                scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, quality, out)
                var base64 = android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
                while (base64.length > 330_000 && quality > 38) {
                    out.reset()
                    quality -= 10
                    scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, quality, out)
                    base64 = android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
                }
                scaled.recycle()
                if (base64.length <= 355_000) base64 else ""
            } catch (_: Exception) {
                ""
            }
        }
    }

    suspend fun deletePublicNotice(noticeId: String): Result<Unit> {
        requireUid()
        val path = "publicNotices/$noticeId"
        return try {
            db.collection("publicNotices").document(noticeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            try {
                handleFirestoreError(e, OperationType.DELETE, path)
            } catch (logged: Exception) {
                Result.failure(logged)
            }
        }
    }

    suspend fun setNoticePinned(noticeId: String, pinned: Boolean): Result<Unit> {
        val currentEmail = Firebase.auth.currentUser?.email
        if (!isAdminAccount(currentEmail)) {
            return Result.failure(SecurityException("Only the app admin can pin or unpin notices."))
        }
        val path = "publicNotices/$noticeId"
        return try {
            db.collection("publicNotices").document(noticeId)
                .update(
                    mapOf(
                        "pinned" to pinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            try {
                handleFirestoreError(e, OperationType.UPDATE, path)
            } catch (logged: Exception) {
                Result.failure(logged)
            }
        }
    }

    suspend fun updatePublicNotice(
        noticeId: String,
        heading: String,
        deceasedName: String,
        bodyText: String,
        cityOrArea: String,
        contactNumbers: String
    ): Result<Unit> {
        val currentEmail = Firebase.auth.currentUser?.email
        if (!isAdminAccount(currentEmail)) {
            return Result.failure(SecurityException("Only the app admin ($ADMIN_EMAIL) can edit public notices."))
        }
        val cleanHeading = heading.trim().take(160)
        val cleanName = deceasedName.trim().take(120)
        val cleanBody = bodyText.trim().take(3500)
        if (cleanHeading.isEmpty() || cleanName.isEmpty() || cleanBody.isEmpty()) {
            return Result.failure(IllegalArgumentException("Heading, name, and full notice text cannot be empty."))
        }
        val path = "publicNotices/$noticeId"
        return try {
            db.collection("publicNotices").document(noticeId)
                .update(
                    mapOf(
                        "heading" to cleanHeading,
                        "deceasedName" to cleanName,
                        "bodyText" to cleanBody,
                        "cityOrArea" to cityOrArea.trim().take(120),
                        "contactNumbers" to contactNumbers.trim().take(160),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            try {
                handleFirestoreError(e, OperationType.UPDATE, path)
            } catch (logged: Exception) {
                Result.failure(logged)
            }
        }
    }

    fun observeComments(noticeId: String): Flow<List<NoticeComment>> {
        return db.collection("publicNotices")
            .document(noticeId)
            .collection("comments")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limit(100)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        NoticeComment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
    }

    suspend fun addComment(
        noticeId: String,
        authorDisplayName: String,
        rawMessage: String
    ): Result<String> {
        val uid = resolveAuthorUid()
        val cleanMessage = rawMessage.trim().take(500)
        if (cleanMessage.isBlank()) {
            return Result.failure(IllegalArgumentException("Please type a condolence or comment message first."))
        }
        val cleanName = authorDisplayName.trim().ifBlank { "Community Member" }.take(80)
        val payload = hashMapOf<String, Any>(
            "noticeId" to noticeId,
            "authorUid" to uid,
            "authorName" to cleanName,
            "message" to cleanMessage,
            "createdAt" to FieldValue.serverTimestamp()
        )
        val path = "publicNotices/$noticeId/comments"
        return try {
            val ref = db.collection("publicNotices")
                .document(noticeId)
                .collection("comments")
                .document()
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            try {
                handleFirestoreError(e, OperationType.CREATE, path)
            } catch (logged: Exception) {
                Result.failure(logged)
            }
        }
    }

    suspend fun deleteComment(noticeId: String, commentId: String): Result<Unit> {
        requireUid()
        val path = "publicNotices/$noticeId/comments/$commentId"
        return try {
            db.collection("publicNotices")
                .document(noticeId)
                .collection("comments")
                .document(commentId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            try {
                handleFirestoreError(e, OperationType.DELETE, path)
            } catch (logged: Exception) {
                Result.failure(logged)
            }
        }
    }

    suspend fun saveAppConfig(config: AppLiveConfig): Result<Unit> {
        val currentEmail = Firebase.auth.currentUser?.email
        if (!isAdminAccount(currentEmail)) {
            return Result.failure(SecurityException("Only the app admin ($ADMIN_EMAIL) can publish app updates."))
        }

        val cleanUrl = config.playStoreUrl.trim()
        if (cleanUrl.isNotEmpty() && !cleanUrl.startsWith("https://play.google.com/")) {
            return Result.failure(
                IllegalArgumentException("Play Store URL must start with https://play.google.com/ or be left empty.")
            )
        }

        val cleanGpayUpi = config.gpayUpiId.trim()
        if (cleanGpayUpi.isNotEmpty() && !com.example.auth.UpiPaymentHelper.isValidVpa(cleanGpayUpi)) {
            return Result.failure(
                IllegalArgumentException("Google Pay UPI ID must look like name@okaxis or be left empty.")
            )
        }
        val cleanGpayQr = config.gpayQrPayload.trim()
        if (cleanGpayQr.isNotEmpty() && !cleanGpayQr.startsWith("upi://pay", ignoreCase = true)) {
            return Result.failure(
                IllegalArgumentException("Google Pay QR payload must be a valid UPI QR link (upi://pay?...).")
            )
        }

        val payload = hashMapOf<String, Any>(
            "announcementTitle" to config.announcementTitle.trim().take(100),
            "announcementMessage" to config.announcementMessage.trim().take(500),
            "announcementActive" to config.announcementActive,
            "latestVersionName" to config.latestVersionName.trim().ifBlank { "1.0" }.take(24),
            "latestVersionCode" to config.latestVersionCode.coerceIn(1, 9999),
            "updateNotes" to config.updateNotes.trim().take(400),
            "playStoreUrl" to cleanUrl.take(240),
            "supportMessage" to config.supportMessage.trim().take(240),
            "gpayUpiId" to cleanGpayUpi.take(120),
            "gpayQrPayload" to cleanGpayQr.take(400),
            "updatedByEmail" to ADMIN_EMAIL,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return try {
            db.collection("appConfig").document("global").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            try {
                handleFirestoreError(e, OperationType.WRITE, "appConfig/global")
            } catch (logged: Exception) {
                Result.failure(logged)
            }
        }
    }
}
