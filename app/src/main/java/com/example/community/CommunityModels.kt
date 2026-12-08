package com.example.community

import androidx.annotation.Keep
import com.example.BuildConfig
import com.example.data.NoticeCategory
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_EMAIL = "rakesh.handoo088@gmail.com"
const val DEFAULT_PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.aistudio.obitury.mkrpvn"

fun isAdminAccount(email: String?): Boolean =
    email?.trim()?.equals(ADMIN_EMAIL, ignoreCase = true) == true

@Keep
@IgnoreExtraProperties
data class AppLiveConfig(
    @DocumentId val documentId: String = "global",
    val announcementTitle: String = "",
    val announcementMessage: String = "",
    val announcementActive: Boolean = false,
    val latestVersionName: String = BuildConfig.VERSION_NAME,
    val latestVersionCode: Int = BuildConfig.VERSION_CODE,
    val updateNotes: String = "",
    val playStoreUrl: String = DEFAULT_PLAY_STORE_URL,
    val supportMessage: String = "",
    val gpayUpiId: String = "",
    val gpayQrPayload: String = "",
    val updatedByEmail: String = ADMIN_EMAIL,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun AppLiveConfig.hasPendingAppUpdate(): Boolean =
    latestVersionCode > BuildConfig.VERSION_CODE

@Keep
@IgnoreExtraProperties
data class PublicNotice(
    @DocumentId val documentId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val category: String = NoticeCategory.OBITUARY.name,
    val language: String = "ENGLISH",
    val deceasedName: String = "",
    val heading: String = "",
    val bodyText: String = "",
    val ceremonySummary: String = "",
    val cityOrArea: String = "",
    val contactNumbers: String = "",
    val mapsUrl: String = "",
    val photoBase64: String = "",
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun PublicNotice.resolvedCategory(): NoticeCategory =
    NoticeCategory.entries.firstOrNull { it.name == category } ?: NoticeCategory.OBITUARY

fun PublicNotice.isPostedToday(nowMillis: Long = System.currentTimeMillis()): Boolean {
    val tsMillis = createdAt?.toDate()?.time ?: return true
    val calNow = java.util.Calendar.getInstance().apply { timeInMillis = nowMillis }
    val calPost = java.util.Calendar.getInstance().apply { timeInMillis = tsMillis }
    return calNow.get(java.util.Calendar.YEAR) == calPost.get(java.util.Calendar.YEAR) &&
        calNow.get(java.util.Calendar.DAY_OF_YEAR) == calPost.get(java.util.Calendar.DAY_OF_YEAR)
}

@Keep
@IgnoreExtraProperties
data class NoticeComment(
    @DocumentId val documentId: String = "",
    val noticeId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
