package com.example.notice

import com.example.data.NoticeCategory
import com.example.data.NoticeDraft
import com.example.data.NoticeLanguage
import com.example.data.VenueLocation

data class RenderedNoticeContent(
    val topInvocation: String,
    val heading: String,
    val subHeading: String,
    val bodyParagraphs: List<String>,
    val familyHeading: String,
    val familyLines: List<String>,
    val contactLine: String,
    val quoteOrPrayer: String,
    val locations: List<VenueLocation>,
    val category: NoticeCategory,
    val language: NoticeLanguage
)

object NoticeTemplateEngine {

    fun generate(draft: NoticeDraft): RenderedNoticeContent {
        val base = when (draft.category) {
            NoticeCategory.OBITUARY -> buildObituary(draft)
            NoticeCategory.TENTH_DAY_KRIYE -> buildTenthDayKriye(draft)
            NoticeCategory.CREMATION -> buildCremation(draft)
            NoticeCategory.REMBERANCE -> buildRemembrance(draft)
            NoticeCategory.SHADMOS_AND_MASVAR -> buildShadmosAndMasvar(draft)
            NoticeCategory.MOURNING_FROM_MALYUN_SIDE -> buildMourningMalyunSide(draft)
        }

        if (!draft.isCustomTextEdited) return base

        return base.copy(
            topInvocation = draft.customTopInvocation,
            heading = draft.customHeading.ifBlank { base.heading },
            bodyParagraphs = draft.customBodyText
                .split("\n\n")
                .map { it.trim() }
                .filter { it.isNotEmpty() },
            familyLines = draft.customFamilyText
                .split("\n")
                .map { it.trim() }
                .filter { it.isNotEmpty() },
            contactLine = draft.customContactsText.trim(),
            quoteOrPrayer = draft.customQuoteText.trim()
        )
    }

    fun draftWithEditableTextPopulated(draft: NoticeDraft): NoticeDraft {
        if (draft.isCustomTextEdited) return draft
        val rendered = generate(draft)
        return draft.copy(
            customTopInvocation = rendered.topInvocation,
            customHeading = rendered.heading,
            customBodyText = rendered.bodyParagraphs.joinToString("\n\n"),
            customFamilyText = rendered.familyLines.joinToString("\n"),
            customContactsText = rendered.contactLine,
            customQuoteText = rendered.quoteOrPrayer
        )
    }

    private fun buildObituary(draft: NoticeDraft): RenderedNoticeContent {
        val isHi = draft.language == NoticeLanguage.HINDI
        val name = draft.deceasedName.trim()
        val demiseDateDay = DateDayUtils.combineDateAndDay(draft.dateOfDemise, draft.dayOfDemise)
        val ceremonyDateDay = DateDayUtils.combineDateAndDay(draft.ceremonyDate, draft.ceremonyDay)

        val parenParts = mutableListOf<String>()
        if (draft.fatherName.isNotBlank()) {
            parenParts.add(if (isHi) "पुत्र/पुत्री ${draft.fatherName.trim()}" else "S/o / D/o ${draft.fatherName.trim()}")
        }
        if (draft.spouseName.isNotBlank()) {
            val prefix = draft.spouseRelationPrefix.trim().ifBlank { if (isHi) "पति/पत्नी" else "W/o / H/o" }
            parenParts.add("$prefix ${draft.spouseName.trim()}")
        }
        if (draft.originallyFrom.isNotBlank()) {
            parenParts.add(if (isHi) "मूल निवासी ${draft.originallyFrom.trim()}" else "originally from ${draft.originallyFrom.trim()}")
        }
        if (draft.presentAddress.isNotBlank()) {
            parenParts.add(if (isHi) "वर्तमान निवास ${draft.presentAddress.trim()}" else "presently residing at ${draft.presentAddress.trim()}")
        }
        if (draft.age.isNotBlank()) {
            parenParts.add(if (isHi) "आयु ${draft.age.trim()} वर्ष" else "aged ${draft.age.trim()} years")
        }

        val paragraphs = mutableListOf<String>()
        val p1 = StringBuilder()
        if (isHi) {
            p1.append("अत्यंत दुःख एवं शोक के साथ सूचित किया जाता है कि ")
            if (name.isNotEmpty()) p1.append("**$name**")
            if (parenParts.isNotEmpty()) p1.append(" (${parenParts.joinToString(", ")})")
            p1.append(" का दुःखद निधन")
            if (demiseDateDay.isNotEmpty()) p1.append(" **$demiseDateDay** को")
            if (draft.placeOfDemise.isNotBlank()) p1.append(" **${draft.placeOfDemise.trim()}** में")
            p1.append(" हो गया।")
        } else {
            p1.append("With profound grief and sorrow, we regret to inform the sad demise of ")
            if (name.isNotEmpty()) p1.append("**$name**")
            if (parenParts.isNotEmpty()) p1.append(" (${parenParts.joinToString(", ")})")
            if (demiseDateDay.isNotEmpty()) p1.append(" on **$demiseDateDay**")
            if (draft.placeOfDemise.isNotBlank()) p1.append(", at **${draft.placeOfDemise.trim()}**")
            p1.append(".")
        }
        if (name.isNotEmpty() || demiseDateDay.isNotEmpty()) {
            paragraphs.add(p1.toString())
        }

        if (draft.ceremonyVenue.isNotBlank() || draft.assemblyAddress.isNotBlank() || ceremonyDateDay.isNotEmpty() || draft.ceremonyTime.isNotBlank()) {
            val p2 = StringBuilder()
            if (isHi) {
                p2.append("दशगात्र क्रिया")
                if (draft.ceremonyVenue.isNotBlank()) p2.append(" **${draft.ceremonyVenue.trim()}** पर")
                if (draft.assemblyAddress.isNotBlank()) p2.append(", तत्पश्चात शोक सभा **${draft.assemblyAddress.trim()}** पर")
                if (draft.ceremonyTime.isNotBlank()) p2.append(", **${draft.ceremonyTime.trim()}** से")
                if (ceremonyDateDay.isNotEmpty()) p2.append(", **$ceremonyDateDay** को")
                p2.append(" संपन्न होगी।")
            } else {
                p2.append("Tenth-Day Kriya will be performed")
                if (draft.ceremonyVenue.isNotBlank()) p2.append(" at **${draft.ceremonyVenue.trim()}**")
                if (draft.assemblyAddress.isNotBlank()) p2.append(", followed by assembly at **${draft.assemblyAddress.trim()}**")
                if (draft.ceremonyTime.isNotBlank()) p2.append(", from **${draft.ceremonyTime.trim()}** onwards")
                if (ceremonyDateDay.isNotEmpty()) p2.append(", on **$ceremonyDateDay**")
                p2.append(".")
            }
            paragraphs.add(p2.toString())
        }

        if (draft.mourningVenue.isNotBlank()) {
            paragraphs.add(
                if (isHi) "शोक बैठक स्थल: **${draft.mourningVenue.trim()}**।"
                else "Mourning at **${draft.mourningVenue.trim()}**."
            )
        }

        val familyLines = collectFamilyLines(draft, includeKhandan = true, includeBusiness = true, isHi = isHi)
        val contacts = formatContacts(draft, if (isHi) "संपर्क (RSVP):" else "RSVP:")

        return RenderedNoticeContent(
            topInvocation = "",
            heading = if (isHi) "शोक संदेश" else "OBITUARY",
            subHeading = "",
            bodyParagraphs = paragraphs,
            familyHeading = if (isHi) "शोकाकुल एवं स्मृतिशेष" else "Deeply Missed and Remembered By",
            familyLines = familyLines,
            contactLine = contacts,
            quoteOrPrayer = draft.personalMessage.trim(),
            locations = draft.activeLocations(),
            category = draft.category,
            language = draft.language
        )
    }

    private fun buildTenthDayKriye(draft: NoticeDraft): RenderedNoticeContent {
        val isHi = draft.language == NoticeLanguage.HINDI
        val name = draft.deceasedName.trim()
        val demiseDateDay = DateDayUtils.combineDateAndDay(draft.dateOfDemise, draft.dayOfDemise)
        val ceremonyDateDay = DateDayUtils.combineDateAndDay(draft.ceremonyDate, draft.ceremonyDay)

        val paragraphs = mutableListOf<String>()

        val p1 = StringBuilder()
        if (isHi) {
            p1.append("अत्यंत दुःख एवं शोक के साथ सूचित किया जाता है कि ")
            if (name.isNotEmpty()) p1.append("**$name**")
            if (draft.fatherName.isNotBlank()) p1.append(", पिता ${draft.fatherName.trim()}")
            if (draft.spouseName.isNotBlank()) {
                val prefix = draft.spouseRelationPrefix.trim().ifBlank { "पति/पत्नी" }
                p1.append(", $prefix ${draft.spouseName.trim()}")
            }
            if (draft.originallyFrom.isNotBlank()) p1.append(", मूल निवासी ${draft.originallyFrom.trim()}")
            if (draft.presentAddress.isNotBlank()) p1.append(" एवं वर्तमान निवास ${draft.presentAddress.trim()}")
            p1.append(" का असामयिक निधन हो गया।")
        } else {
            p1.append("With profound grief and sorrow, we inform the untimely demise of ")
            if (name.isNotEmpty()) p1.append("**$name**")
            val relParts = mutableListOf<String>()
            if (draft.fatherName.isNotBlank()) relParts.add(draft.fatherName.trim())
            if (draft.spouseName.isNotBlank()) {
                val prefix = draft.spouseRelationPrefix.trim()
                relParts.add(if (prefix.isNotEmpty()) "$prefix ${draft.spouseName.trim()}" else draft.spouseName.trim())
            }
            if (relParts.isNotEmpty()) p1.append(", ${relParts.joinToString(", ")}")
            if (draft.originallyFrom.isNotBlank()) p1.append(", originally from ${draft.originallyFrom.trim()}")
            if (draft.presentAddress.isNotBlank()) p1.append(", and presently residing at ${draft.presentAddress.trim()}")
            if (draft.age.isNotBlank()) p1.append(" (aged ${draft.age.trim()})")
            p1.append(".")
        }
        if (name.isNotEmpty()) paragraphs.add(p1.toString())

        if (demiseDateDay.isNotEmpty() || draft.placeOfDemise.isNotBlank()) {
            val p2 = StringBuilder()
            if (isHi) {
                p2.append("दिवंगत आत्मा")
                if (demiseDateDay.isNotEmpty()) p2.append(" **$demiseDateDay** को")
                if (draft.placeOfDemise.isNotBlank()) p2.append(" ${draft.placeOfDemise.trim()} में")
                p2.append(" अपने स्वर्गलोक सिधार गई।")
            } else {
                p2.append("The departed soul has left for ${draft.pronoun.possessiveEn} heavenly abode")
                if (demiseDateDay.isNotEmpty()) p2.append(" on **$demiseDateDay**")
                if (draft.placeOfDemise.isNotBlank()) p2.append(" at ${draft.placeOfDemise.trim()}")
                p2.append(".")
            }
            paragraphs.add(p2.toString())
        }

        if (ceremonyDateDay.isNotEmpty() || draft.ceremonyTime.isNotBlank() || draft.ceremonyVenue.isNotBlank()) {
            val p3 = StringBuilder()
            if (isHi) {
                p3.append("दशगात्र क्रिया")
                if (ceremonyDateDay.isNotEmpty()) p3.append(" **$ceremonyDateDay** को")
                if (draft.ceremonyTime.isNotBlank()) p3.append(" **${draft.ceremonyTime.trim()}**")
                if (draft.ceremonyVenue.isNotBlank()) p3.append(" **${draft.ceremonyVenue.trim()}** पर")
                p3.append(" संपन्न होगी।")
            } else {
                p3.append("Tenth Day Kriya will be performed")
                if (ceremonyDateDay.isNotEmpty()) p3.append(" on **$ceremonyDateDay**")
                if (draft.ceremonyTime.isNotBlank()) p3.append(" at **${draft.ceremonyTime.trim()}**")
                if (draft.ceremonyVenue.isNotBlank()) p3.append(" at **${draft.ceremonyVenue.trim()}**")
                p3.append(".")
            }
            paragraphs.add(p3.toString())
        }

        if (draft.assemblyAddress.isNotBlank()) {
            paragraphs.add(
                if (isHi) "सभा स्थल: **${draft.assemblyAddress.trim()}**।"
                else "Assembly at **${draft.assemblyAddress.trim()}**."
            )
        }

        if (draft.mourningVenue.isNotBlank()) {
            paragraphs.add(
                if (isHi) "तत्पश्चात शोक बैठक **${draft.mourningVenue.trim()}** पर होगी।"
                else "Thereafter Mourning at **${draft.mourningVenue.trim()}**."
            )
        }

        val familyLines = collectFamilyLines(draft, includeGrandchildren = true, includeKhandan = true, isHi = isHi)
        val contacts = formatContacts(draft, if (isHi) "मोबाइल:" else "Mobile:")

        return RenderedNoticeContent(
            topInvocation = if (isHi) "ॐ शांति ॐ" else "OM SHANTI OM",
            heading = if (isHi) "दशगात्र क्रिया सूचना" else "TENTH DAY KRIYA",
            subHeading = "",
            bodyParagraphs = paragraphs,
            familyHeading = if (isHi) "शोकाकुल:" else "GRIEF STRICKEN:",
            familyLines = familyLines,
            contactLine = contacts,
            quoteOrPrayer = draft.personalMessage.trim(),
            locations = draft.activeLocations(),
            category = draft.category,
            language = draft.language
        )
    }

    private fun buildCremation(draft: NoticeDraft): RenderedNoticeContent {
        val isHi = draft.language == NoticeLanguage.HINDI
        val name = draft.deceasedName.trim()
        val demiseDateDay = DateDayUtils.combineDateAndDay(draft.dateOfDemise, draft.dayOfDemise)
        val ceremonyDateDay = DateDayUtils.combineDateAndDay(draft.ceremonyDate, draft.ceremonyDay)

        val paragraphs = mutableListOf<String>()

        val p1 = StringBuilder()
        if (isHi) {
            p1.append("अत्यंत दुःख एवं शोक के साथ सूचित किया जाता है कि हमारे प्रिय ")
            if (name.isNotEmpty()) p1.append("**$name**")
            val extras = buildShortIdentityExtras(draft, isHi)
            if (extras.isNotEmpty()) p1.append(" ($extras)")
            if (demiseDateDay.isNotEmpty()) p1.append(" का **$demiseDateDay** को")
            p1.append(" स्वर्गवास हो गया।")
        } else {
            p1.append("With profound grief and sorrow, we wish to inform you that our beloved ")
            if (name.isNotEmpty()) p1.append("**$name**")
            val extras = buildShortIdentityExtras(draft, isHi)
            if (extras.isNotEmpty()) p1.append(" ($extras)")
            p1.append(" left for ${draft.pronoun.possessiveEn} heavenly abode")
            if (demiseDateDay.isNotEmpty()) p1.append(" on **$demiseDateDay**")
            if (draft.placeOfDemise.isNotBlank()) p1.append(" at ${draft.placeOfDemise.trim()}")
            p1.append(".")
        }
        if (name.isNotEmpty() || demiseDateDay.isNotEmpty()) paragraphs.add(p1.toString())

        if (draft.ceremonyVenue.isNotBlank() || draft.ceremonyTime.isNotBlank() || ceremonyDateDay.isNotEmpty()) {
            val p2 = StringBuilder()
            if (isHi) {
                p2.append("अंतिम संस्कार")
                if (draft.ceremonyVenue.isNotBlank()) p2.append(" **${draft.ceremonyVenue.trim()}** पर")
                if (draft.ceremonyTime.isNotBlank()) p2.append(" **${draft.ceremonyTime.trim()}**")
                if (ceremonyDateDay.isNotEmpty()) p2.append(" **$ceremonyDateDay** को")
                p2.append(" किया जाएगा।")
            } else {
                p2.append("The Cremation will take place")
                if (draft.ceremonyVenue.isNotBlank()) p2.append(" at **${draft.ceremonyVenue.trim()}**")
                if (draft.ceremonyTime.isNotBlank()) p2.append(" at **${draft.ceremonyTime.trim()}**")
                if (ceremonyDateDay.isNotEmpty()) p2.append(" on **$ceremonyDateDay**")
                p2.append(".")
            }
            paragraphs.add(p2.toString())
        }

        if (draft.assemblyAddress.isNotBlank()) {
            paragraphs.add(
                if (isHi) "अंतिम यात्रा प्रस्थान स्थल: **${draft.assemblyAddress.trim()}**।"
                else "Funeral procession / assembly from **${draft.assemblyAddress.trim()}**."
            )
        }

        val familyLines = collectFamilyLines(draft, includeKhandan = true, includeBusiness = true, isHi = isHi)
        val contacts = formatContacts(draft, if (isHi) "संपर्क:" else "Contact:")

        return RenderedNoticeContent(
            topInvocation = if (isHi) "ॐ शांति" else "",
            heading = if (isHi) "अंतिम संस्कार सूचना" else "CREMATION",
            subHeading = "",
            bodyParagraphs = paragraphs,
            familyHeading = if (isHi) "शोकाकुल:" else "Grief Stricken:",
            familyLines = familyLines,
            contactLine = contacts,
            quoteOrPrayer = draft.personalMessage.trim(),
            locations = draft.activeLocations(),
            category = draft.category,
            language = draft.language
        )
    }

    private fun buildRemembrance(draft: NoticeDraft): RenderedNoticeContent {
        val isHi = draft.language == NoticeLanguage.HINDI
        val name = draft.deceasedName.trim()
        val annivNum = draft.anniversaryNumber.trim()
        val annivDateDay = DateDayUtils.combineDateAndDay(
            draft.ceremonyDate.ifBlank { draft.dateOfDemise },
            draft.ceremonyDay.ifBlank { draft.dayOfDemise }
        )

        val heading = if (isHi) {
            when {
                annivNum.isNotEmpty() && annivDateDay.isNotEmpty() -> "$annivNum पुण्यतिथि — $annivDateDay"
                annivNum.isNotEmpty() -> "$annivNum पुण्यतिथि स्मरण"
                else -> "भावभीनी श्रद्धांजलि"
            }
        } else {
            when {
                annivNum.isNotEmpty() && annivDateDay.isNotEmpty() -> "$annivNum Death Anniversary on $annivDateDay"
                annivNum.isNotEmpty() -> "$annivNum Death Anniversary"
                annivDateDay.isNotEmpty() -> "Death Anniversary on $annivDateDay"
                else -> "IN LOVING REMEMBRANCE"
            }
        }

        val subHeading = buildString {
            if (name.isNotEmpty()) append(name)
            if (draft.dateOfDemise.isNotBlank()) {
                if (isNotEmpty()) append("  •  ")
                append(if (isHi) "स्वर्गवास: ${draft.dateOfDemise.trim()}" else "Left for Heavenly Abode: ${draft.dateOfDemise.trim()}")
            }
        }

        val paragraphs = mutableListOf<String>()
        if (draft.personalMessage.isNotBlank()) {
            draft.personalMessage.trim().split("\n\n").forEach { para ->
                if (para.isNotBlank()) paragraphs.add(para.trim())
            }
        } else if (name.isNotEmpty()) {
            val rel = draft.relationshipToFamily.trim()
            val fallbackLine = if (isHi) {
                "हमारे प्रिय ${if (rel.isNotEmpty()) "$rel " else ""}**$name** की पावन स्मृति में भावभीनी श्रद्धांजलि। आपकी प्रेरणा एवं स्नेह सदैव हमारे हृदयों में जीवित रहेंगे।"
            } else {
                "In loving memory of our beloved ${if (rel.isNotEmpty()) "$rel, " else ""}**$name**. Your warmth, wisdom, and blessings remain forever in our hearts."
            }
            paragraphs.add(fallbackLine)
        }

        if (draft.ceremonyVenue.isNotBlank() || draft.ceremonyTime.isNotBlank()) {
            val pVenue = StringBuilder()
            if (isHi) {
                pVenue.append("श्रद्धांजलि / प्रार्थना सभा")
                if (annivDateDay.isNotEmpty()) pVenue.append(" **$annivDateDay** को")
                if (draft.ceremonyTime.isNotBlank()) pVenue.append(" **${draft.ceremonyTime.trim()}**")
                if (draft.ceremonyVenue.isNotBlank()) pVenue.append(" **${draft.ceremonyVenue.trim()}** पर")
                pVenue.append(" आयोजित की जाएगी।")
            } else {
                pVenue.append("Memorial prayer gathering will be held")
                if (draft.ceremonyTime.isNotBlank()) pVenue.append(" at **${draft.ceremonyTime.trim()}**")
                if (draft.ceremonyVenue.isNotBlank()) pVenue.append(" at **${draft.ceremonyVenue.trim()}**")
                pVenue.append(".")
            }
            paragraphs.add(pVenue.toString())
        }

        val familyLines = collectFamilyLines(draft, includeGrandchildren = true, includeKhandan = true, isHi = isHi)
        val contacts = formatContacts(draft, if (isHi) "संपर्क नंबर:" else "Contact numbers:")

        return RenderedNoticeContent(
            topInvocation = if (isHi) "भावभीनी श्रद्धांजलि" else "IN LOVING MEMORY",
            heading = heading,
            subHeading = subHeading,
            bodyParagraphs = paragraphs,
            familyHeading = if (isHi) "स्मृतिशेष एवं शोकाकुल:" else "Deeply Missed & Remembered:",
            familyLines = familyLines,
            contactLine = contacts,
            quoteOrPrayer = "",
            locations = draft.activeLocations(),
            category = draft.category,
            language = draft.language
        )
    }

    private fun buildShadmosAndMasvar(draft: NoticeDraft): RenderedNoticeContent {
        val isHi = draft.language == NoticeLanguage.HINDI
        val name = draft.deceasedName.trim()
        val rel = draft.relationshipToFamily.trim().ifBlank { if (isHi) "प्रियजन" else "loved one" }
        val shadmosDateDay = DateDayUtils.combineDateAndDay(draft.ceremonyDate, draft.ceremonyDay)
        val masvarDateDay = DateDayUtils.combineDateAndDay(draft.secondaryCeremonyDate, draft.secondaryCeremonyDay)
        val residenceOrVenue = draft.ceremonyVenue.trim().ifBlank { draft.presentAddress.trim() }

        val paragraphs = mutableListOf<String>()
        if (name.isNotEmpty() || draft.relationshipToFamily.isNotBlank()) {
            val p1 = if (isHi) {
                "हमारे पूजनीय $rel **${name.ifBlank { "" }}** को स्वर्गलोक सिधारे छह माह व्यतीत हो गए हैं, जिनका अभाव न समय और न ही शब्द कभी भर सकते हैं।"
            } else {
                "Six months have passed since our revered $rel, **${name.ifBlank { "" }}**, left for ${draft.pronoun.possessiveEn} heavenly abode, leaving behind a void that neither time nor words can ever fill."
            }
            paragraphs.add(p1.replace("****, ", "").replace(" ** **", ""))
        }

        if (draft.personalMessage.isNotBlank()) {
            draft.personalMessage.trim().split("\n\n").forEach { para ->
                if (para.isNotBlank()) paragraphs.add(para.trim())
            }
        }

        if (shadmosDateDay.isNotEmpty() || masvarDateDay.isNotEmpty() || residenceOrVenue.isNotEmpty()) {
            val p3 = StringBuilder()
            if (isHi) {
                p3.append("हमारे प्रिय $rel का षडमास एवं मासवार संस्कार")
                when {
                    shadmosDateDay.isNotEmpty() && masvarDateDay.isNotEmpty() ->
                        p3.append(" क्रमशः **$shadmosDateDay** एवं **$masvarDateDay** को")
                    shadmosDateDay.isNotEmpty() -> p3.append(" **$shadmosDateDay** को")
                    masvarDateDay.isNotEmpty() -> p3.append(" **$masvarDateDay** को")
                }
                if (draft.ceremonyTime.isNotBlank()) p3.append(" **${draft.ceremonyTime.trim()}**")
                if (residenceOrVenue.isNotEmpty()) p3.append(" **$residenceOrVenue** पर")
                p3.append(" संपन्न होगा।")
            } else {
                p3.append("The Shadmos and Masvar of our beloved $rel shall be performed")
                when {
                    shadmosDateDay.isNotEmpty() && masvarDateDay.isNotEmpty() ->
                        p3.append(" on **$shadmosDateDay** and **$masvarDateDay**, respectively")
                    shadmosDateDay.isNotEmpty() -> p3.append(" on **$shadmosDateDay**")
                    masvarDateDay.isNotEmpty() -> p3.append(" on **$masvarDateDay**")
                }
                if (draft.ceremonyTime.isNotBlank()) p3.append(", at **${draft.ceremonyTime.trim()}**")
                if (residenceOrVenue.isNotEmpty()) p3.append(", at **$residenceOrVenue**")
                p3.append(".")
            }
            paragraphs.add(p3.toString())
        }

        val familyLines = collectFamilyLines(draft, includeGrandchildren = true, includeKhandan = true, isHi = isHi)
        val contacts = formatContacts(draft, if (isHi) "फोन:" else "Phone:")

        return RenderedNoticeContent(
            topInvocation = if (isHi) "ॐ शांति" else "OM SHANTI",
            heading = if (isHi) "षडमास एवं मासवार" else "SHADMOS & MASVAR",
            subHeading = if (draft.dateOfDemise.isNotBlank()) {
                if (isHi) "स्वर्गवास: ${draft.dateOfDemise.trim()}" else "Left for Heavenly Abode: ${draft.dateOfDemise.trim()}"
            } else "",
            bodyParagraphs = paragraphs,
            familyHeading = if (isHi) "शोकाकुल एवं स्नेहपूर्ण स्मरण:" else "Deeply Missed and Fondly Remembered By:",
            familyLines = familyLines,
            contactLine = contacts,
            quoteOrPrayer = "",
            locations = draft.activeLocations(),
            category = draft.category,
            language = draft.language
        )
    }

    private fun buildMourningMalyunSide(draft: NoticeDraft): RenderedNoticeContent {
        val isHi = draft.language == NoticeLanguage.HINDI
        val name = draft.deceasedName.trim()
        val rel = draft.relationshipToFamily.trim()
        val demiseDateDay = DateDayUtils.combineDateAndDay(draft.dateOfDemise, draft.dayOfDemise)
        val place = draft.placeOfDemise.trim().ifBlank { draft.presentAddress.trim() }

        val paragraphs = mutableListOf<String>()
        val p1 = StringBuilder()
        if (isHi) {
            p1.append("अत्यंत दुःख एवं शोक के साथ सूचित किया जाता है कि हमारी प्रिय ")
            if (rel.isNotEmpty()) p1.append("$rel ")
            if (name.isNotEmpty()) p1.append("**$name**")
            if (draft.spouseName.isNotBlank()) {
                val prefix = draft.spouseRelationPrefix.trim().ifBlank { "पत्नी श्री" }
                p1.append(", $prefix ${draft.spouseName.trim()}")
            }
            val parents = draft.parentsNames.trim().ifBlank { draft.fatherName.trim() }
            if (parents.isNotEmpty()) p1.append(", पुत्री/पुत्र $parents")
            if (demiseDateDay.isNotEmpty()) p1.append(", का **$demiseDateDay** को")
            if (place.isNotEmpty()) p1.append(" **$place** में")
            p1.append(" दुःखद निधन हो गया।")
        } else {
            p1.append("With profound grief and sorrow, we regret to inform the sad demise of our beloved ")
            if (rel.isNotEmpty()) p1.append("$rel, ")
            if (name.isNotEmpty()) p1.append("**$name**")
            if (draft.spouseName.isNotBlank()) {
                val prefix = draft.spouseRelationPrefix.trim().ifBlank { "W/o Shri" }
                p1.append(", $prefix ${draft.spouseName.trim()}")
            }
            val parents = draft.parentsNames.trim().ifBlank { draft.fatherName.trim() }
            if (parents.isNotEmpty()) p1.append(", D/o / S/o $parents")
            p1.append(", who left for heavenly abode")
            if (demiseDateDay.isNotEmpty()) p1.append(" on **$demiseDateDay**")
            if (place.isNotEmpty()) p1.append(" at **$place**")
            p1.append(".")
        }
        if (name.isNotEmpty() || demiseDateDay.isNotEmpty()) paragraphs.add(p1.toString())

        if (draft.mourningVenue.isNotBlank()) {
            paragraphs.add(
                if (isHi) "शोक बैठक: **${draft.mourningVenue.trim()}**।"
                else "Mourning at **${draft.mourningVenue.trim()}**."
            )
        }

        val familyLines = mutableListOf<String>()
        draft.familyMembers.forEach { entry ->
            val names = entry.names.trim()
            val role = entry.relationship.trim()
            if (names.isNotEmpty()) {
                if (role.isNotEmpty()) {
                    familyLines.add("**$role:** $names")
                } else {
                    familyLines.add(names)
                }
            }
        }
        if (draft.deeplyMissedBy.isNotBlank()) {
            familyLines.add(draft.deeplyMissedBy.trim())
        }
        if (draft.khandanName.isNotBlank()) {
            familyLines.add(
                if (isHi) "एवं समस्त **${draft.khandanName.trim()}**।"
                else "And Samast **${draft.khandanName.trim()}**."
            )
        }

        val contacts = formatContacts(draft, if (isHi) "मोबाइल नं.:" else "Mobile No:")

        return RenderedNoticeContent(
            topInvocation = if (isHi) "ॐ शांति" else "OM SHANTI",
            heading = if (isHi) "शोक संदेश (मायका पक्ष)" else "OBITUARY",
            subHeading = if (isHi) "मायका पक्ष (मल्युन परिवार)" else "MOURNING FROM MALYUN SIDE",
            bodyParagraphs = paragraphs,
            familyHeading = if (isHi) "शोकाकुल:" else "GRIEF STRICKEN:",
            familyLines = familyLines,
            contactLine = contacts,
            quoteOrPrayer = draft.personalMessage.trim(),
            locations = draft.activeLocations(),
            category = draft.category,
            language = draft.language
        )
    }

    private fun buildShortIdentityExtras(draft: NoticeDraft, isHi: Boolean): String {
        val parts = mutableListOf<String>()
        if (draft.fatherName.isNotBlank()) {
            parts.add(if (isHi) "पिता ${draft.fatherName.trim()}" else "S/o / D/o ${draft.fatherName.trim()}")
        }
        if (draft.spouseName.isNotBlank()) {
            val prefix = draft.spouseRelationPrefix.trim().ifBlank { if (isHi) "पति/पत्नी" else "W/o / H/o" }
            parts.add("$prefix ${draft.spouseName.trim()}")
        }
        if (draft.presentAddress.isNotBlank()) {
            parts.add(draft.presentAddress.trim())
        }
        if (draft.age.isNotBlank()) {
            parts.add(if (isHi) "आयु ${draft.age.trim()} वर्ष" else "Age ${draft.age.trim()}")
        }
        return parts.joinToString(", ")
    }

    private fun collectFamilyLines(
        draft: NoticeDraft,
        includeGrandchildren: Boolean = false,
        includeKhandan: Boolean = false,
        includeBusiness: Boolean = false,
        isHi: Boolean = false
    ): List<String> {
        val lines = mutableListOf<String>()
        draft.familyMembers.forEach { entry ->
            val names = entry.names.trim()
            val role = entry.relationship.trim()
            if (names.isNotEmpty()) {
                if (role.isNotEmpty()) {
                    lines.add("**$role:** $names")
                } else {
                    lines.add(names)
                }
            }
        }
        if (includeGrandchildren && draft.grandchildrenNames.isNotBlank()) {
            val label = if (isHi) "पोते-पोतियाँ / नाती-नातिन:" else "Grandchildren:"
            lines.add("**$label** ${draft.grandchildrenNames.trim()}")
        }
        if (draft.deeplyMissedBy.isNotBlank()) {
            lines.add(draft.deeplyMissedBy.trim())
        }
        if (includeKhandan && draft.khandanName.isNotBlank()) {
            lines.add("**${draft.khandanName.trim()}**")
        }
        if (includeBusiness && draft.businessOrFamilyInfo.isNotBlank()) {
            lines.add(draft.businessOrFamilyInfo.trim())
        }
        return lines
    }

    private fun formatContacts(draft: NoticeDraft, prefix: String): String {
        val items = draft.contacts.mapNotNull { entry ->
            val phone = entry.phoneNumber.trim()
            val person = entry.contactPerson.trim()
            when {
                person.isNotEmpty() && phone.isNotEmpty() -> "$person ($phone)"
                phone.isNotEmpty() -> phone
                person.isNotEmpty() -> person
                else -> null
            }
        }
        return if (items.isNotEmpty()) "$prefix ${items.joinToString(", ")}" else ""
    }

    fun buildShareableLocationMessage(draft: NoticeDraft): String {
        val locations = draft.activeLocations()
        val sb = StringBuilder()
        val name = draft.deceasedName.trim()
        sb.append(draft.category.displayTitle)
        if (name.isNotEmpty()) sb.append(" — $name")
        sb.append("\n")
        val ceremonyDateDay = DateDayUtils.combineDateAndDay(draft.ceremonyDate, draft.ceremonyDay)
        if (ceremonyDateDay.isNotEmpty()) {
            sb.append("Date: $ceremonyDateDay")
            if (draft.ceremonyTime.isNotBlank()) sb.append(" | Time: ${draft.ceremonyTime.trim()}")
            sb.append("\n")
        }
        if (locations.isNotEmpty()) {
            sb.append("\nVENUE LOCATION")
            if (locations.size > 1) sb.append("S")
            sb.append(":\n")
            locations.forEachIndexed { index, loc ->
                if (locations.size > 1) sb.append("\n${index + 1}. ") else sb.append("\n")
                if (loc.roleLabel.isNotBlank()) sb.append("[${loc.roleLabel.trim()}] ")
                if (loc.venueName.isNotBlank()) sb.append("${loc.venueName.trim()}\n")
                if (loc.completeAddress.isNotBlank()) sb.append("${loc.completeAddress.trim()}\n")
                val url = loc.resolvedMapsUrl()
                if (url.isNotBlank()) {
                    sb.append("GET DIRECTIONS – Google Maps:\n$url\n")
                }
            }
        }
        return sb.toString().trim()
    }

    fun buildPlainTextNotice(draft: NoticeDraft): String {
        val content = generate(draft)
        val sb = StringBuilder()
        if (content.topInvocation.isNotBlank()) {
            sb.append(content.topInvocation).append("\n")
        }
        sb.append(content.heading).append("\n")
        if (content.subHeading.isNotBlank()) {
            sb.append(content.subHeading).append("\n")
        }
        sb.append("────────────────────\n\n")
        content.bodyParagraphs.forEach { para ->
            sb.append(para.replace("**", "")).append("\n\n")
        }
        if (content.familyLines.isNotEmpty()) {
            if (content.familyHeading.isNotBlank()) {
                sb.append(content.familyHeading).append("\n")
            }
            content.familyLines.forEach { line ->
                sb.append(line.replace("**", "")).append("\n")
            }
            sb.append("\n")
        }
        if (content.contactLine.isNotBlank()) {
            sb.append(content.contactLine).append("\n\n")
        }
        if (content.quoteOrPrayer.isNotBlank()) {
            sb.append("\"${content.quoteOrPrayer}\"\n\n")
        }
        if (content.locations.isNotEmpty()) {
            sb.append("VENUE LOCATION")
            if (content.locations.size > 1) sb.append("S")
            sb.append(":\n")
            content.locations.forEachIndexed { index, loc ->
                if (content.locations.size > 1) sb.append("${index + 1}. ")
                if (loc.roleLabel.isNotBlank()) sb.append("[${loc.roleLabel}] ")
                if (loc.venueName.isNotBlank()) sb.append(loc.venueName).append("\n")
                if (loc.completeAddress.isNotBlank()) sb.append(loc.completeAddress).append("\n")
                val url = loc.resolvedMapsUrl()
                if (url.isNotBlank()) sb.append("GET DIRECTIONS – Google Maps: $url\n")
                sb.append("\n")
            }
        }
        return sb.toString().trim()
    }
}
