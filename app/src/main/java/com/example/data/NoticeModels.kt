package com.example.data

import com.squareup.moshi.JsonClass
import java.net.URLEncoder
import java.util.UUID

@JsonClass(generateAdapter = true)
data class FamilyMemberEntry(
    val id: String = UUID.randomUUID().toString(),
    val relationship: String = "",
    val names: String = ""
)

@JsonClass(generateAdapter = true)
data class ContactNumberEntry(
    val id: String = UUID.randomUUID().toString(),
    val contactPerson: String = "",
    val phoneNumber: String = ""
)

@JsonClass(generateAdapter = true)
data class VenueLocation(
    val id: String = UUID.randomUUID().toString(),
    val roleLabel: String = "Ceremony Venue",
    val venueName: String = "",
    val completeAddress: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val mapsUrl: String = ""
) {
    fun hasContent(): Boolean =
        venueName.isNotBlank() || completeAddress.isNotBlank() || (latitude != null && longitude != null) || mapsUrl.isNotBlank()

    fun hasCoordinates(): Boolean = latitude != null && longitude != null

    fun resolvedMapsUrl(): String {
        if (mapsUrl.isNotBlank()) return mapsUrl.trim()
        if (latitude != null && longitude != null) {
            return buildDirectionsUrl(latitude, longitude)
        }
        val query = listOf(venueName, completeAddress)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(", ")
        return if (query.isNotEmpty()) {
            val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
            "https://www.google.com/maps/search/?api=1&query=$encoded"
        } else {
            ""
        }
    }

    companion object {
        fun buildDirectionsUrl(lat: Double, lng: Double): String {
            val latStr = "%.6f".format(java.util.Locale.US, lat)
            val lngStr = "%.6f".format(java.util.Locale.US, lng)
            return "https://www.google.com/maps/dir/?api=1&destination=$latStr,$lngStr"
        }

        fun buildPinViewUrl(lat: Double, lng: Double): String {
            val latStr = "%.6f".format(java.util.Locale.US, lat)
            val lngStr = "%.6f".format(java.util.Locale.US, lng)
            return "https://www.google.com/maps/search/?api=1&query=$latStr,$lngStr"
        }
    }
}

enum class NoticePaperTheme(val label: String) {
    CLASSIC_BURGUNDY("Classic Burgundy"),
    NEWSPAPER_BLACK("Newspaper Black"),
    ROYAL_NAVY("Royal Navy"),
    SACRED_GOLD("Maroon & Gold")
}

enum class NoticeTopMotif(val label: String, val symbolText: String) {
    AUTO("Auto", ""),
    NONE("None", ""),
    OM_SYMBOL("ॐ (Om)", "ॐ"),
    OM_SHANTI("ॐ शांति", "ॐ शांति"),
    LOTUS("Lotus Emblem", "❀"),
    DIYA("Sacred Diya", "✦")
}

enum class PhotoFrameStyle(val label: String) {
    CLASSIC("Classic Double Frame"),
    FLORAL_GARLAND("Memorial Garland"),
    ARCH_PORTRAIT("Arched Frame")
}

enum class NoticeTextScale(val label: String, val multiplier: Float) {
    COMPACT("Compact", 0.90f),
    NORMAL("Standard", 1.00f),
    LARGE("Large", 1.12f)
}

@JsonClass(generateAdapter = true)
data class NoticeDraft(
    val id: Long = 0L,
    val categoryName: String = NoticeCategory.OBITUARY.name,
    val languageName: String = NoticeLanguage.ENGLISH.name,
    val pronounName: String = GenderPronoun.HIS.name,

    // Newspaper Visual Styling
    val paperThemeName: String = NoticePaperTheme.CLASSIC_BURGUNDY.name,
    val topMotifName: String = NoticeTopMotif.AUTO.name,
    val photoFrameStyleName: String = PhotoFrameStyle.CLASSIC.name,
    val textScaleName: String = NoticeTextScale.NORMAL.name,

    // Deceased Person Details
    val deceasedName: String = "",
    val relationshipToFamily: String = "", // e.g., Father, Mother, Sister
    val fatherName: String = "",
    val spouseRelationPrefix: String = "", // e.g., W/o, H/o, S/o, D/o
    val spouseName: String = "",
    val parentsNames: String = "", // Used in Malyun Side (D/o or S/o)
    val originallyFrom: String = "",
    val presentAddress: String = "",
    val age: String = "",
    val photoPath: String? = null,
    val photoIsLandscape: Boolean = false,
    val showPhotoBox: Boolean = true,

    // Demise & Anniversary Details
    val dateOfDemise: String = "",
    val dayOfDemise: String = "",
    val dateOfDemiseUtcMillis: Long? = null,
    val placeOfDemise: String = "",
    val anniversaryNumber: String = "", // e.g., 1st, 2nd, 5th

    // Ceremony Details
    val ceremonyDate: String = "",
    val ceremonyDay: String = "",
    val ceremonyDateUtcMillis: Long? = null,
    val ceremonyTime: String = "",
    val secondaryCeremonyDate: String = "", // Masvar date for Shadmos & Masvar
    val secondaryCeremonyDay: String = "",
    val ceremonyVenue: String = "",
    val assemblyAddress: String = "",
    val mourningVenue: String = "",

    // Family, Khandan & Contacts
    val familyMembers: List<FamilyMemberEntry> = emptyList(),
    val grandchildrenNames: String = "",
    val deeplyMissedBy: String = "",
    val khandanName: String = "",
    val businessOrFamilyInfo: String = "",
    val contacts: List<ContactNumberEntry> = emptyList(),

    // Tribute / Personal Message / Quotation
    val personalMessage: String = "",

    // Locations
    val locations: List<VenueLocation> = emptyList(),

    // Manual Full-Text Overrides (user can edit every sentence!)
    val isCustomTextEdited: Boolean = false,
    val customTopInvocation: String = "",
    val customHeading: String = "",
    val customBodyText: String = "",
    val customFamilyText: String = "",
    val customContactsText: String = "",
    val customQuoteText: String = "",

    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val category: NoticeCategory
        get() = NoticeCategory.fromNameOrDefault(categoryName)

    val language: NoticeLanguage
        get() = NoticeLanguage.entries.firstOrNull { it.name == languageName } ?: NoticeLanguage.ENGLISH

    val pronoun: GenderPronoun
        get() = GenderPronoun.entries.firstOrNull { it.name == pronounName } ?: GenderPronoun.HIS

    val paperTheme: NoticePaperTheme
        get() = NoticePaperTheme.entries.firstOrNull { it.name == paperThemeName } ?: NoticePaperTheme.CLASSIC_BURGUNDY

    val topMotif: NoticeTopMotif
        get() = NoticeTopMotif.entries.firstOrNull { it.name == topMotifName } ?: NoticeTopMotif.AUTO

    val photoFrameStyle: PhotoFrameStyle
        get() = PhotoFrameStyle.entries.firstOrNull { it.name == photoFrameStyleName } ?: PhotoFrameStyle.CLASSIC

    val textScale: NoticeTextScale
        get() = NoticeTextScale.entries.firstOrNull { it.name == textScaleName } ?: NoticeTextScale.NORMAL

    fun activeLocations(): List<VenueLocation> = locations.filter { it.hasContent() }

    /**
     * Copies shared deceased & family details from an earlier saved notice into this notice's category.
     */
    fun prefillFrom(source: NoticeDraft): NoticeDraft {
        return copy(
            languageName = source.languageName,
            pronounName = source.pronounName,
            deceasedName = source.deceasedName,
            relationshipToFamily = source.relationshipToFamily,
            fatherName = source.fatherName,
            spouseRelationPrefix = source.spouseRelationPrefix,
            spouseName = source.spouseName,
            parentsNames = source.parentsNames,
            originallyFrom = source.originallyFrom,
            presentAddress = source.presentAddress,
            age = source.age,
            photoPath = source.photoPath,
            photoIsLandscape = source.photoIsLandscape,
            dateOfDemise = source.dateOfDemise,
            dayOfDemise = source.dayOfDemise,
            dateOfDemiseUtcMillis = source.dateOfDemiseUtcMillis,
            placeOfDemise = source.placeOfDemise,
            familyMembers = if (source.familyMembers.any { it.names.isNotBlank() }) source.familyMembers else familyMembers,
            grandchildrenNames = source.grandchildrenNames,
            deeplyMissedBy = source.deeplyMissedBy,
            khandanName = source.khandanName,
            businessOrFamilyInfo = source.businessOrFamilyInfo,
            contacts = if (source.contacts.any { it.phoneNumber.isNotBlank() }) source.contacts else contacts
        )
    }

    companion object {
        fun createBlank(category: NoticeCategory, language: NoticeLanguage = NoticeLanguage.ENGLISH): NoticeDraft {
            val defaultLocations = category.defaultLocationRoles.map { role ->
                VenueLocation(roleLabel = role)
            }
            val defaultFamily = category.defaultFamilyRoles.map { role ->
                FamilyMemberEntry(relationship = role, names = "")
            }
            return NoticeDraft(
                categoryName = category.name,
                languageName = language.name,
                familyMembers = defaultFamily,
                contacts = listOf(ContactNumberEntry()),
                locations = defaultLocations,
                anniversaryNumber = if (category == NoticeCategory.REMBERANCE) "1st" else ""
            )
        }
    }
}
