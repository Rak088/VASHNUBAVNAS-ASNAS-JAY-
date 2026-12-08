package com.example.data

enum class NoticeLanguage(val label: String, val nativeLabel: String) {
    ENGLISH("English", "English"),
    HINDI("Hindi", "हिन्दी")
}

enum class GenderPronoun(val possessiveEn: String, val labelEn: String, val labelHi: String) {
    HIS("his", "He / His (Shri / Late)", "उनके (श्री / स्व.)"),
    HER("her", "She / Her (Smt. / Late)", "उनकी (श्रीमती / स्व.)"),
    THEIR("his/her", "Neutral (his/her)", "तटस्थ")
}

enum class NoticeCategory(
    val displayTitle: String,
    val displayTitleHindi: String,
    val subtitle: String,
    val subtitleHindi: String,
    val newspaperHeadingEn: String,
    val newspaperHeadingHi: String,
    val defaultLocationRoles: List<String>,
    val defaultFamilyRoles: List<String>
) {
    OBITUARY(
        displayTitle = "OBITUARY",
        displayTitleHindi = "शोक संदेश (OBITUARY)",
        subtitle = "Demise & Tenth-Day Kriya notice",
        subtitleHindi = "निधन एवं दशगात्र क्रिया सूचना",
        newspaperHeadingEn = "OBITUARY",
        newspaperHeadingHi = "शोक संदेश",
        defaultLocationRoles = listOf(
            "Tenth-Day Kriya Location",
            "Assembly Location",
            "Mourning Location"
        ),
        defaultFamilyRoles = listOf(
            "Wife / Husband",
            "Son(s) & Daughter(s)-in-law",
            "Daughter(s) & Son(s)-in-law",
            "Grandchildren"
        )
    ),
    TENTH_DAY_KRIYE(
        displayTitle = "TENTH DAY KRIYE",
        displayTitleHindi = "दशगात्र क्रिया (TENTH DAY KRIYE)",
        subtitle = "Om Shanti, Ghat & mourning",
        subtitleHindi = "ॐ शांति, घाट एवं शोक सभा",
        newspaperHeadingEn = "TENTH DAY KRIYA",
        newspaperHeadingHi = "दशगात्र क्रिया सूचना",
        defaultLocationRoles = listOf(
            "Kriya Ghat",
            "Assembly Location",
            "Mourning Venue"
        ),
        defaultFamilyRoles = listOf(
            "Wife / Husband",
            "Sons & Daughters-in-law",
            "Daughters & Sons-in-law",
            "Brothers & Sisters"
        )
    ),
    CREMATION(
        displayTitle = "CREMATION",
        displayTitleHindi = "अंतिम संस्कार (CREMATION)",
        subtitle = "Antim Sanskar ground & time",
        subtitleHindi = "अंतिम संस्कार स्थल एवं समय",
        newspaperHeadingEn = "CREMATION",
        newspaperHeadingHi = "अंतिम संस्कार सूचना",
        defaultLocationRoles = listOf(
            "Cremation Ground",
            "Exact Meeting Point / Entrance"
        ),
        defaultFamilyRoles = listOf(
            "Wife / Husband",
            "Sons & Daughters",
            "Brothers & Family"
        )
    ),
    REMBERANCE(
        displayTitle = "REMBERANCE",
        displayTitleHindi = "पुण्यतिथि स्मरण (REMBERANCE)",
        subtitle = "Death anniversary tribute",
        subtitleHindi = "पुण्यतिथि श्रद्धांजलि संदेश",
        newspaperHeadingEn = "IN LOVING REMEMBRANCE",
        newspaperHeadingHi = "भावभीनी श्रद्धांजलि",
        defaultLocationRoles = listOf(
            "Memorial Gathering Location",
            "Ceremony Venue"
        ),
        defaultFamilyRoles = listOf(
            "Wife / Husband",
            "Son & Daughter-in-law",
            "Daughter & Son-in-law",
            "Grandchildren",
            "Great-grandchildren",
            "Other Family Members"
        )
    ),
    SHADMOS_AND_MASVAR(
        displayTitle = "SHADMOS AND MASVAR",
        displayTitleHindi = "षडमास एवं मासवार (SHADMOS & MASVAR)",
        subtitle = "Six-month & monthly memorial",
        subtitleHindi = "छह माह एवं मासिक स्मृति संस्कार",
        newspaperHeadingEn = "SHADMOS & MASVAR",
        newspaperHeadingHi = "षडमास एवं मासवार सूचना",
        defaultLocationRoles = listOf(
            "Shadmos Location",
            "Masvar Location",
            "Residence Location"
        ),
        defaultFamilyRoles = listOf(
            "Wife / Husband",
            "Sons & Daughters-in-law",
            "Daughters & Sons-in-law",
            "Grandchildren"
        )
    ),
    MOURNING_FROM_MALYUN_SIDE(
        displayTitle = "MOURNING FROM MALYUN SIDE",
        displayTitleHindi = "मायका पक्ष शोक संदेश (MALYUN SIDE)",
        subtitle = "Maternal family & Parivar",
        subtitleHindi = "मातृपक्ष एवं समस्त परिवार",
        newspaperHeadingEn = "OBITUARY",
        newspaperHeadingHi = "शोक संदेश (मायका पक्ष)",
        defaultLocationRoles = listOf(
            "Mourning Residence",
            "Family Gathering Location"
        ),
        defaultFamilyRoles = listOf(
            "Sister & Brother-in-law",
            "Brother & Bhabhi",
            "Other Family Members"
        )
    );

    companion object {
        fun fromNameOrDefault(name: String): NoticeCategory =
            entries.firstOrNull { it.name == name } ?: OBITUARY
    }
}
