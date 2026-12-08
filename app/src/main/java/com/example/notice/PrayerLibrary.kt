package com.example.notice

import com.example.data.NoticeCategory
import com.example.data.NoticeLanguage

data class PrayerTemplate(
    val title: String,
    val text: String,
    val language: NoticeLanguage,
    val recommendedCategories: Set<NoticeCategory> = NoticeCategory.entries.toSet()
)

object PrayerLibrary {

    val allTemplates: List<PrayerTemplate> = listOf(
        PrayerTemplate(
            title = "Eternal Peace & Blessings",
            text = "May the Almighty grant eternal peace to the departed noble soul and give strength to the bereaved family to bear this irreparable loss. Om Shanti.",
            language = NoticeLanguage.ENGLISH
        ),
        PrayerTemplate(
            title = "Bhagavad Gita — Eternal Soul",
            text = "For the soul there is neither birth nor death. It is unborn, eternal, ever-existing, and primeval. — Bhagavad Gita (2.20)",
            language = NoticeLanguage.ENGLISH
        ),
        PrayerTemplate(
            title = "Loving Remembrance Tribute",
            text = "Though you have left this earthly abode, your boundless love, wisdom, and noble values continue to guide us every single day. You are deeply missed and forever cherished in our hearts.",
            language = NoticeLanguage.ENGLISH,
            recommendedCategories = setOf(NoticeCategory.REMBERANCE, NoticeCategory.SHADMOS_AND_MASVAR)
        ),
        PrayerTemplate(
            title = "Shadmos Six-Month Tribute",
            text = "Six months have gone by, yet not a single day passes without remembering your gentle smile, selfless affection, and blessings. Your memory remains our guiding light.",
            language = NoticeLanguage.ENGLISH,
            recommendedCategories = setOf(NoticeCategory.SHADMOS_AND_MASVAR, NoticeCategory.REMBERANCE)
        ),
        PrayerTemplate(
            title = "Short Respectful Condolence",
            text = "Those we love don't go away; they walk beside us every day — unseen, unheard, yet always near. Rest in eternal peace.",
            language = NoticeLanguage.ENGLISH
        ),
        PrayerTemplate(
            title = "ॐ शांति — आत्मा की सद्गति",
            text = "ईश्वर दिवंगत पुण्यात्मा को अपने श्रीचरणों में स्थान प्रदान करें तथा शोकाकुल परिवार को इस अपूरणीय क्षति को सहन करने की शक्ति दें। ॐ शांति ॐ।",
            language = NoticeLanguage.HINDI
        ),
        PrayerTemplate(
            title = "श्रीमद्भगवद्गीता — आत्मा अमर है",
            text = "नैनं छिन्दन्ति शस्त्राणि नैनं दहति पावकः। न चैनं क्लेदयन्त्यापो न शोषयति मारुतः॥ — श्रीमद्भगवद्गीता (2.23)",
            language = NoticeLanguage.HINDI
        ),
        PrayerTemplate(
            title = "भावभीनी पुण्यतिथि श्रद्धांजलि",
            text = "आपका स्नेह, संस्कार और आशीर्वाद सदैव हमारे जीवन का मार्गदर्शन करते रहेंगे। आप हमारी स्मृतियों में सदा जीवित हैं। कोटि-कोटि नमन।",
            language = NoticeLanguage.HINDI,
            recommendedCategories = setOf(NoticeCategory.REMBERANCE, NoticeCategory.SHADMOS_AND_MASVAR)
        ),
        PrayerTemplate(
            title = "षडमास स्मृति श्रद्धांजलि",
            text = "आपके बिना बीते यह छह माह अत्यंत कठिन रहे हैं। आपकी करुणा, स्नेह और स्मृतियाँ सदा हमारे हृदयों में अमर रहेंगी। ईश्वर आपकी आत्मा को परम शांति प्रदान करें।",
            language = NoticeLanguage.HINDI,
            recommendedCategories = setOf(NoticeCategory.SHADMOS_AND_MASVAR, NoticeCategory.REMBERANCE)
        )
    )

    fun forContext(category: NoticeCategory, language: NoticeLanguage): List<PrayerTemplate> {
        val sorted = allTemplates.sortedByDescending { tpl ->
            var score = 0
            if (tpl.language == language) score += 2
            if (category in tpl.recommendedCategories) score += 1
            score
        }
        return sorted
    }
}
