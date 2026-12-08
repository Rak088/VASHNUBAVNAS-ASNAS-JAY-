package com.example.auth

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

const val FREE_TRIAL_DAYS = 3
const val PAID_SERVICE_MONTHS = 5
const val MILLIS_PER_HOUR = 60L * 60L * 1000L
const val MILLIS_PER_DAY = 24L * MILLIS_PER_HOUR
const val FREE_TRIAL_DURATION_MILLIS = FREE_TRIAL_DAYS * MILLIS_PER_DAY

enum class ServiceAccessState {
    ADMIN_UNLIMITED,
    PAID_ACTIVE,
    FREE_TRIAL_ACTIVE,
    TRIAL_EXPIRED,
    SUBSCRIPTION_EXPIRED
}

data class ServiceAccessStatus(
    val state: ServiceAccessState,
    val appInstalledAtMillis: Long,
    val trialEndsAtMillis: Long,
    val paidAtMillis: Long? = null,
    val paidEndsAtMillis: Long? = null,
    val remainingMillis: Long = 0L
) {
    val hasFullAccess: Boolean
        get() = state == ServiceAccessState.ADMIN_UNLIMITED ||
            state == ServiceAccessState.PAID_ACTIVE ||
            state == ServiceAccessState.FREE_TRIAL_ACTIVE

    val isPaymentRequiredNow: Boolean
        get() = state == ServiceAccessState.TRIAL_EXPIRED ||
            state == ServiceAccessState.SUBSCRIPTION_EXPIRED

    val remainingWholeDays: Int
        get() = if (remainingMillis <= 0L) 0 else ceil(remainingMillis.toDouble() / MILLIS_PER_DAY.toDouble()).toInt()

    fun formattedCountdown(): String {
        if (remainingMillis <= 0L) return "Expired"
        val totalHours = remainingMillis / MILLIS_PER_HOUR
        val days = totalHours / 24L
        val hours = totalHours % 24L
        return when {
            days > 0L && hours > 0L -> "${days}d ${hours}h left"
            days > 0L -> "${days}d left"
            hours > 0L -> "${hours}h left"
            else -> "< 1h left"
        }
    }

    fun formattedDate(millis: Long): String {
        val fmt = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
        return fmt.format(Date(millis))
    }

    fun formattedDateTime(millis: Long): String {
        val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
        return fmt.format(Date(millis))
    }
}

/**
 * Manages the 3-day free limit from the date the app is uploaded/installed,
 * followed by ₹100 payment to continue full service for 5 calendar months.
 */
object ServicePlanManager {

    private const val PREFS_NAME = "vasnubawans_service_plan"
    private const val KEY_FIRST_LAUNCH_MILLIS = "first_launch_at_millis"

    fun addFiveMonths(startMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = startMillis
            add(Calendar.MONTH, PAID_SERVICE_MONTHS)
        }
        return cal.timeInMillis
    }

    fun isPaidSubscriptionActive(paidAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (paidAtMillis <= 0L) return false
        return nowMillis < addFiveMonths(paidAtMillis)
    }

    /**
     * Returns the persistent app upload/install start timestamp for this device,
     * choosing the earliest valid value between PackageManager.firstInstallTime
     * and the stored first-open timestamp.
     */
    fun resolveInstallTimestampMillis(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stored = prefs.getLong(KEY_FIRST_LAUNCH_MILLIS, 0L)
        val pkgInstallTime = readPackageFirstInstallTime(context)

        val candidates = listOf(stored, pkgInstallTime).filter { it > 0L && it <= nowMillis + MILLIS_PER_DAY }
        val resolved = candidates.minOrNull() ?: nowMillis

        if (stored <= 0L || resolved < stored) {
            prefs.edit().putLong(KEY_FIRST_LAUNCH_MILLIS, resolved).apply()
        }
        return resolved
    }

    private fun readPackageFirstInstallTime(context: Context): Long {
        return try {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            info.firstInstallTime
        } catch (_: Exception) {
            0L
        }
    }

    /**
     * Evaluates the user's current service access status:
     * 1. Admin always has unlimited access.
     * 2. Paid ₹100 users get 5 calendar months of full service from their latest payment date.
     * 3. Otherwise, users get a 3-day free limit starting from the app install/upload date
     *    (clamped to the earlier of local install date and account createdAt if signed in).
     * 4. After 3 days (or after 5 paid months expire), ₹100 payment is required for another 5 months.
     */
    fun evaluateAccess(
        isAdmin: Boolean,
        appInstalledAtMillis: Long,
        profileCreatedAtMillis: Long? = null,
        localPaidAtMillis: Long? = null,
        profilePaidAtMillis: Long? = null,
        hasUnstampedPaidProfile: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ): ServiceAccessStatus {
        val effectiveStartMillis = listOfNotNull(
            appInstalledAtMillis.takeIf { it > 0L },
            profileCreatedAtMillis?.takeIf { it > 0L }
        ).minOrNull() ?: nowMillis

        val trialEndsAtMillis = effectiveStartMillis + FREE_TRIAL_DURATION_MILLIS

        val latestPaidAtMillis = listOfNotNull(
            localPaidAtMillis?.takeIf { it > 0L },
            profilePaidAtMillis?.takeIf { it > 0L }
        ).maxOrNull() ?: if (hasUnstampedPaidProfile) nowMillis else null

        if (isAdmin) {
            return ServiceAccessStatus(
                state = ServiceAccessState.ADMIN_UNLIMITED,
                appInstalledAtMillis = effectiveStartMillis,
                trialEndsAtMillis = trialEndsAtMillis,
                paidAtMillis = latestPaidAtMillis,
                paidEndsAtMillis = latestPaidAtMillis?.let { addFiveMonths(it) },
                remainingMillis = Long.MAX_VALUE
            )
        }

        if (latestPaidAtMillis != null) {
            val paidEndsAt = addFiveMonths(latestPaidAtMillis)
            if (nowMillis < paidEndsAt) {
                return ServiceAccessStatus(
                    state = ServiceAccessState.PAID_ACTIVE,
                    appInstalledAtMillis = effectiveStartMillis,
                    trialEndsAtMillis = trialEndsAtMillis,
                    paidAtMillis = latestPaidAtMillis,
                    paidEndsAtMillis = paidEndsAt,
                    remainingMillis = (paidEndsAt - nowMillis).coerceAtLeast(0L)
                )
            }
            // Paid 5-month period expired — check if somehow still inside initial 3-day window, otherwise expired
            if (nowMillis < trialEndsAtMillis) {
                return ServiceAccessStatus(
                    state = ServiceAccessState.FREE_TRIAL_ACTIVE,
                    appInstalledAtMillis = effectiveStartMillis,
                    trialEndsAtMillis = trialEndsAtMillis,
                    paidAtMillis = latestPaidAtMillis,
                    paidEndsAtMillis = paidEndsAt,
                    remainingMillis = (trialEndsAtMillis - nowMillis).coerceAtLeast(0L)
                )
            }
            return ServiceAccessStatus(
                state = ServiceAccessState.SUBSCRIPTION_EXPIRED,
                appInstalledAtMillis = effectiveStartMillis,
                trialEndsAtMillis = trialEndsAtMillis,
                paidAtMillis = latestPaidAtMillis,
                paidEndsAtMillis = paidEndsAt,
                remainingMillis = 0L
            )
        }

        if (nowMillis < trialEndsAtMillis) {
            return ServiceAccessStatus(
                state = ServiceAccessState.FREE_TRIAL_ACTIVE,
                appInstalledAtMillis = effectiveStartMillis,
                trialEndsAtMillis = trialEndsAtMillis,
                remainingMillis = (trialEndsAtMillis - nowMillis).coerceAtLeast(0L)
            )
        }

        return ServiceAccessStatus(
            state = ServiceAccessState.TRIAL_EXPIRED,
            appInstalledAtMillis = effectiveStartMillis,
            trialEndsAtMillis = trialEndsAtMillis,
            remainingMillis = 0L
        )
    }
}
