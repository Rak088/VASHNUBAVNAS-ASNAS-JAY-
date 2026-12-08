package com.example

import com.example.community.hasPendingAppUpdate
import com.example.data.ContactNumberEntry
import com.example.data.FamilyMemberEntry
import com.example.data.NoticeCategory
import com.example.data.NoticeDraft
import com.example.data.NoticeLanguage
import com.example.data.VenueLocation
import com.example.location.LocationSearchHelper
import com.example.notice.DateDayUtils
import com.example.notice.NoticeTemplateEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ExampleUnitTest {

    @Test
    fun allSixCategoriesExistInExactRequestedOrder() {
        val titles = NoticeCategory.entries.map { it.displayTitle }
        assertEquals(
            listOf(
                "OBITUARY",
                "TENTH DAY KRIYE",
                "CREMATION",
                "REMBERANCE",
                "SHADMOS AND MASVAR",
                "MOURNING FROM MALYUN SIDE"
            ),
            titles
        )
    }

    @Test
    fun templatesGenerateAuthenticTextWithoutInventingBlankFields() {
        NoticeCategory.entries.forEach { category ->
            val draft = NoticeDraft.createBlank(category).copy(
                deceasedName = "Shri Ramesh Raina",
                relationshipToFamily = "Father",
                fatherName = "Late Shri S. N. Raina",
                spouseRelationPrefix = "W/o Shri",
                spouseName = "Smt. Sunita Raina",
                originallyFrom = "Srinagar, J&K",
                presentAddress = "Sector 15, Jammu",
                dateOfDemise = "05 December 2026",
                dayOfDemise = "Saturday",
                placeOfDemise = "Jammu",
                ceremonyDate = "14 December 2026",
                ceremonyDay = "Monday",
                secondaryCeremonyDate = "15 December 2026",
                secondaryCeremonyDay = "Tuesday",
                ceremonyTime = "10:30 AM",
                ceremonyVenue = "Shastri Nagar Ghat",
                assemblyAddress = "Community Hall, Sector 15",
                mourningVenue = "Residence, Sector 15, Jammu",
                familyMembers = listOf(FamilyMemberEntry(relationship = "Sons", names = "Vikram & Sanjay")),
                grandchildrenNames = "Aarav, Ananya",
                khandanName = "Raina Parivar",
                contacts = listOf(ContactNumberEntry(contactPerson = "Vikram", phoneNumber = "9810012345")),
                personalMessage = "Forever in our hearts."
            )

            val rendered = NoticeTemplateEngine.generate(draft)
            assertTrue("Heading should be present for $category", rendered.heading.isNotBlank())
            assertTrue("Body paragraphs should exist for $category", rendered.bodyParagraphs.isNotEmpty())
            assertTrue("Contacts should be formatted for $category", rendered.contactLine.contains("9810012345"))
            if (category == NoticeCategory.TENTH_DAY_KRIYE) {
                assertEquals("OM SHANTI OM", rendered.topInvocation)
            }
            if (category == NoticeCategory.SHADMOS_AND_MASVAR) {
                assertTrue(rendered.bodyParagraphs.joinToString(" ").contains("Six months have passed"))
            }
        }
    }

    @Test
    fun hindiTemplateAndDateDayCalculationWorkProperly() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 7, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val en = DateDayUtils.formatUtcDateMillis(cal.timeInMillis, NoticeLanguage.ENGLISH)
        assertEquals("07 December 2026", en.formattedDate)
        assertEquals("Monday", en.dayOfWeek)

        val hi = DateDayUtils.formatUtcDateMillis(cal.timeInMillis, NoticeLanguage.HINDI)
        assertEquals("7 दिसंबर 2026", hi.formattedDate)
        assertEquals("सोमवार", hi.dayOfWeek)

        val hindiDraft = NoticeDraft.createBlank(NoticeCategory.TENTH_DAY_KRIYE, NoticeLanguage.HINDI).copy(
            deceasedName = "श्री रमेश शर्मा",
            dateOfDemise = hi.formattedDate,
            dayOfDemise = hi.dayOfWeek
        )
        val rendered = NoticeTemplateEngine.generate(hindiDraft)
        assertEquals("ॐ शांति ॐ", rendered.topInvocation)
        assertTrue(rendered.bodyParagraphs.first().contains("श्री रमेश शर्मा"))
    }

    @Test
    fun googleMapsLinksAndCoordinateParsingWorkAccurately() {
        val pinned = VenueLocation(
            roleLabel = "Kriya Ghat",
            venueName = "Nigambodh Ghat",
            completeAddress = "Ring Road, Delhi",
            latitude = 28.665200,
            longitude = 77.239500
        )
        assertEquals(
            "https://www.google.com/maps/dir/?api=1&destination=28.665200,77.239500",
            pinned.resolvedMapsUrl()
        )

        val manualOnly = VenueLocation(
            roleLabel = "Mourning Venue",
            venueName = "Shastri Nagar",
            completeAddress = "Jammu"
        )
        assertTrue(manualOnly.resolvedMapsUrl().startsWith("https://www.google.com/maps/search/?api=1&query="))

        val parsed = LocationSearchHelper.parseGoogleMapsLinkOrCoords(
            "https://www.google.com/maps/dir/?api=1&destination=32.7266,74.8570"
        )
        assertNotNull(parsed)
        assertEquals(32.7266, parsed!!.first, 0.0001)
        assertEquals(74.8570, parsed.second, 0.0001)
    }

    @Test
    fun ceremonyDateOffsetPrefillPrayerLibraryAndPlainTextWork() {
        val baseMillis = DateDayUtils.parseDateStringToUtcMillis("01 December 2026")
        assertNotNull(baseMillis)

        // 10th Day Kriya (+9 days inclusive) -> 10 December 2026 (Thursday)
        val tenthDay = DateDayUtils.formatUtcDateMillis(DateDayUtils.addDaysUtcMillis(baseMillis!!, 9))
        assertEquals("10 December 2026", tenthDay.formattedDate)
        assertEquals("Thursday", tenthDay.dayOfWeek)

        // 6 Months Shadmos -> 01 June 2027
        val sixMonths = DateDayUtils.formatUtcDateMillis(DateDayUtils.addMonthsUtcMillis(baseMillis, 6))
        assertEquals("01 June 2027", sixMonths.formattedDate)

        // Prefill copies deceased & family data into a new notice category
        val cremation = NoticeDraft.createBlank(NoticeCategory.CREMATION).copy(
            deceasedName = "Shri B. N. Kaul",
            fatherName = "Late Shri P. N. Kaul",
            khandanName = "Kaul Parivar",
            contacts = listOf(ContactNumberEntry(contactPerson = "Amit", phoneNumber = "9811122233"))
        )
        val tenthDayNotice = NoticeDraft.createBlank(NoticeCategory.TENTH_DAY_KRIYE).prefillFrom(cremation)
        assertEquals(NoticeCategory.TENTH_DAY_KRIYE, tenthDayNotice.category)
        assertEquals("Shri B. N. Kaul", tenthDayNotice.deceasedName)
        assertEquals("Kaul Parivar", tenthDayNotice.khandanName)
        assertEquals("9811122233", tenthDayNotice.contacts.first().phoneNumber)

        // Plain text export contains heading, name, and no raw markdown asterisks
        val plainText = NoticeTemplateEngine.buildPlainTextNotice(tenthDayNotice)
        assertTrue(plainText.contains("OM SHANTI OM"))
        assertTrue(plainText.contains("Shri B. N. Kaul"))
        assertTrue(!plainText.contains("**"))

        // Prayer library returns templates for both languages
        assertTrue(com.example.notice.PrayerLibrary.forContext(NoticeCategory.REMBERANCE, NoticeLanguage.ENGLISH).isNotEmpty())
        assertTrue(com.example.notice.PrayerLibrary.forContext(NoticeCategory.OBITUARY, NoticeLanguage.HINDI).isNotEmpty())
    }

    @Test
    fun phoneNormalizationAndUpiValidationWorkCorrectly() {
        assertEquals("+919797455459", com.example.auth.UpiPaymentHelper.normalizePhoneToE164("9797455459"))
        assertEquals("+919797455459", com.example.auth.UpiPaymentHelper.normalizePhoneToE164("97974-55459"))
        assertEquals("+919797455459", com.example.auth.UpiPaymentHelper.normalizePhoneToE164("+91 9797455459"))
        assertEquals("+919797455459", com.example.auth.UpiPaymentHelper.normalizePhoneToE164("09797455459"))
        assertEquals(null, com.example.auth.UpiPaymentHelper.normalizePhoneToE164("12345"))

        assertEquals("9797455459@okaxis", com.example.auth.UpiPaymentHelper.buildPayeeVpa("@okaxis"))
        assertEquals("9797455459@paytm", com.example.auth.UpiPaymentHelper.buildPayeeVpa("paytm"))
        assertTrue(com.example.auth.UpiPaymentHelper.isValidVpa("9797455459@upi"))
        assertTrue(!com.example.auth.UpiPaymentHelper.isValidVpa("invalid-vpa"))

        assertTrue(com.example.auth.UpiPaymentHelper.isValidTransactionRef("434219876543"))
        assertTrue(!com.example.auth.UpiPaymentHelper.isValidTransactionRef("123"))
        assertTrue(!com.example.auth.UpiPaymentHelper.isValidTransactionRef("bad ref!"))
    }

    @Test
    fun captchaGenerationAndVerificationWorkProperly() {
        val challenge = com.example.auth.CaptchaGenerator.generate()
        assertEquals(6, challenge.code.length)
        assertEquals(6, challenge.chars.size)
        assertTrue(challenge.lines.isNotEmpty())
        assertTrue(challenge.dots.isNotEmpty())
        // Must not contain confusing characters 0, O, 1, I
        assertTrue(challenge.code.none { it in setOf('0', 'O', '1', 'I') })
        // Case-insensitive match with trimming
        assertTrue(com.example.auth.CaptchaGenerator.verify(challenge, " ${challenge.code.lowercase()} "))
        assertTrue(!com.example.auth.CaptchaGenerator.verify(challenge, "WRONG1"))
    }

    @Test
    fun adminAccountAndAppUpdateChecksWork() {
        assertTrue(com.example.community.isAdminAccount("rakesh.handoo088@gmail.com"))
        assertTrue(com.example.community.isAdminAccount(" RAKESH.HANDOO088@GMAIL.COM "))
        assertTrue(!com.example.community.isAdminAccount("other@gmail.com"))
        assertTrue(!com.example.community.isAdminAccount(null))

        val noUpdate = com.example.community.AppLiveConfig(latestVersionCode = BuildConfig.VERSION_CODE)
        val hasUpdate = com.example.community.AppLiveConfig(latestVersionCode = BuildConfig.VERSION_CODE + 1)
        assertTrue(!noUpdate.hasPendingAppUpdate())
        assertTrue(hasUpdate.hasPendingAppUpdate())
    }
}
