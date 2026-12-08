package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ContactNumberEntry
import com.example.data.FamilyMemberEntry
import com.example.data.NoticeCategory
import com.example.data.NoticeDraft
import com.example.data.NoticeRepository
import com.example.data.ObituryDatabase
import com.example.data.VenueLocation
import com.example.notice.ExportResult
import com.example.notice.NoticeBitmapRenderer
import com.example.notice.NoticeExporter
import com.example.notice.QrCodeGenerator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Vasnubawans Asnas Jay`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Vasnubawans Asnas Jay", context.getString(R.string.app_name))
        assertEquals("VASNUBAWANS ASNAS JAY", context.getString(R.string.app_masthead))
    }

    @Test
    fun `qr code generation creates crisp square bitmap`() {
        val qr = QrCodeGenerator.generateQrBitmap(
            "https://www.google.com/maps/dir/?api=1&destination=28.665200,77.239500",
            200
        )
        assertNotNull(qr)
        assertEquals(200, qr!!.width)
        assertEquals(200, qr.height)
    }

    @Test
    fun `all six notice categories render newspaper bitmaps with photo and multiple QR locations`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Create a temporary test photograph file
        val photoFile = File(context.cacheDir, "test_photo.jpg")
        val samplePhoto = Bitmap.createBitmap(300, 400, Bitmap.Config.ARGB_8888)
        FileOutputStream(photoFile).use { out ->
            samplePhoto.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }

        NoticeCategory.entries.forEach { category ->
            val draft = NoticeDraft.createBlank(category).copy(
                deceasedName = "Late Shri Mohan Lal Kaul",
                fatherName = "Late Shri P. N. Kaul",
                originallyFrom = "Anantnag, Kashmir",
                presentAddress = "Roop Nagar, Jammu",
                dateOfDemise = "06 December 2026",
                dayOfDemise = "Sunday",
                placeOfDemise = "Jammu",
                ceremonyDate = "15 December 2026",
                ceremonyDay = "Tuesday",
                secondaryCeremonyDate = "16 December 2026",
                secondaryCeremonyDay = "Wednesday",
                ceremonyTime = "10:00 AM",
                ceremonyVenue = "Muthi Ghat, Jammu",
                assemblyAddress = "Community Center, Roop Nagar",
                mourningVenue = "House No. 42, Roop Nagar, Jammu",
                photoPath = photoFile.absolutePath,
                familyMembers = listOf(
                    FamilyMemberEntry(relationship = "Wife", names = "Smt. Kamla Kaul"),
                    FamilyMemberEntry(relationship = "Sons", names = "Rajesh & Sanjay Kaul")
                ),
                contacts = listOf(ContactNumberEntry(contactPerson = "Rajesh", phoneNumber = "9419100001")),
                locations = listOf(
                    VenueLocation(
                        roleLabel = category.defaultLocationRoles.first(),
                        venueName = "Muthi Ghat",
                        completeAddress = "Muthi, Jammu 181205",
                        latitude = 32.7580,
                        longitude = 74.8250
                    ),
                    VenueLocation(
                        roleLabel = category.defaultLocationRoles.last(),
                        venueName = "Roop Nagar Residence",
                        completeAddress = "Sector 4, Roop Nagar, Jammu",
                        latitude = 32.7621,
                        longitude = 74.8412
                    )
                )
            )

            val bitmap = NoticeBitmapRenderer.render(context, draft)
            assertEquals(NoticeBitmapRenderer.CANVAS_WIDTH, bitmap.width)
            assertTrue("Rendered height should fit content for $category", bitmap.height >= 860)

            // Verify JPG, PNG, and PDF exports succeed on the rendered notice
            val jpgResult = NoticeExporter.exportJpg(context, draft, bitmap)
            val pngResult = NoticeExporter.exportPng(context, draft, bitmap)
            val pdfResult = NoticeExporter.exportPdf(context, draft, bitmap)
            assertTrue("JPG export should succeed for $category: $jpgResult", jpgResult is ExportResult.Success)
            assertTrue("PNG export should succeed for $category: $pngResult", pngResult is ExportResult.Success)
            assertTrue("PDF export should succeed for $category: $pdfResult", pdfResult is ExportResult.Success)
        }
    }

    @Test
    fun `room repository saves duplicates and deletes notices locally`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, ObituryDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = NoticeRepository(db.noticeDao())
            val draft = NoticeDraft.createBlank(NoticeCategory.OBITUARY).copy(
                deceasedName = "Smt. Shanta Devi",
                locations = listOf(
                    VenueLocation(
                        roleLabel = "Tenth-Day Kriya Location",
                        venueName = "Har Ki Pauri",
                        completeAddress = "Haridwar, Uttarakhand",
                        latitude = 29.9567,
                        longitude = 78.1710
                    )
                )
            )
            val id = repo.saveNotice(draft)
            assertTrue(id > 0L)

            val fetched = repo.getNoticeById(id)
            assertNotNull(fetched)
            assertEquals("Smt. Shanta Devi", fetched!!.deceasedName)
            assertEquals(1, fetched.activeLocations().size)

            val dupId = repo.duplicateNotice(fetched)
            assertTrue(dupId != id)

            val allAfterDup = repo.allNotices.first()
            assertEquals(2, allAfterDup.size)

            repo.deleteNotice(id)
            val allAfterDelete = repo.allNotices.first()
            assertEquals(1, allAfterDelete.size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `paper themes sacred motifs and photo frames render cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val photoFile = File(context.cacheDir, "garland_photo.jpg")
        val samplePhoto = Bitmap.createBitmap(300, 400, Bitmap.Config.ARGB_8888)
        FileOutputStream(photoFile).use { out ->
            samplePhoto.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }

        com.example.data.NoticePaperTheme.entries.forEach { theme ->
            val draft = NoticeDraft.createBlank(NoticeCategory.REMBERANCE).copy(
                deceasedName = "Smt. Pushpa Wattal",
                paperThemeName = theme.name,
                topMotifName = com.example.data.NoticeTopMotif.LOTUS.name,
                photoFrameStyleName = com.example.data.PhotoFrameStyle.FLORAL_GARLAND.name,
                textScaleName = com.example.data.NoticeTextScale.LARGE.name,
                photoPath = photoFile.absolutePath
            )
            val bmp = NoticeBitmapRenderer.render(context, draft)
            assertEquals(NoticeBitmapRenderer.CANVAS_WIDTH, bmp.width)
            assertTrue(bmp.height >= 860)
        }

        val archDiyaDraft = NoticeDraft.createBlank(NoticeCategory.OBITUARY).copy(
            deceasedName = "Shri Prem Nath",
            topMotifName = com.example.data.NoticeTopMotif.DIYA.name,
            photoFrameStyleName = com.example.data.PhotoFrameStyle.ARCH_PORTRAIT.name,
            photoPath = photoFile.absolutePath
        )
        val archBmp = NoticeBitmapRenderer.render(context, archDiyaDraft)
        assertEquals(NoticeBitmapRenderer.CANVAS_WIDTH, archBmp.width)
    }

    @Test
    fun `upi payment uri targets 9797455459 for 100 INR and parses NPCI callbacks`() {
        val uri = com.example.auth.UpiPaymentHelper.buildUpiPaymentUri(
            payeeVpa = "9797455459@okaxis",
            amountInr = 100,
            txnRef = "OBIT1234567890"
        )
        assertEquals("upi", uri.scheme)
        assertEquals("pay", uri.authority)
        assertEquals("9797455459@okaxis", uri.getQueryParameter("pa"))
        assertEquals("100.00", uri.getQueryParameter("am"))
        assertEquals("INR", uri.getQueryParameter("cu"))
        assertEquals("OBIT1234567890", uri.getQueryParameter("tr"))

        val success = com.example.auth.UpiPaymentHelper.parseUpiResponseString(
            "txnId=UPI99887766&responseCode=00&ApprovalRefNo=434219876543&Status=SUCCESS&txnRef=OBIT1234567890",
            "OBIT1234567890"
        )
        assertTrue(success is com.example.auth.UpiPaymentOutcome.Success)
        assertEquals("434219876543", (success as com.example.auth.UpiPaymentOutcome.Success).transactionRef)

        val failed = com.example.auth.UpiPaymentHelper.parseUpiResponseString(
            "Status=FAILURE&responseCode=ZM",
            "OBIT1234567890"
        )
        assertTrue(failed is com.example.auth.UpiPaymentOutcome.CancelledOrFailed)
    }

    @Test
    fun `all six blank category notices render cleanly with photo box in English and Hindi`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.data.NoticeLanguage.entries.forEach { language ->
            NoticeCategory.entries.forEach { category ->
                val blank = NoticeDraft.createBlank(category, language)
                assertEquals(category, blank.category)
                assertEquals("", blank.deceasedName)
                assertTrue("Photo Box should be enabled by default for $category", blank.showPhotoBox)

                val renderedText = com.example.notice.NoticeTemplateEngine.generate(blank)
                assertTrue("Heading should be populated for $category ($language)", renderedText.heading.isNotBlank())

                val bitmap = NoticeBitmapRenderer.render(context, blank)
                assertEquals(NoticeBitmapRenderer.CANVAS_WIDTH, bitmap.width)
                assertTrue("Bitmap height should fit content for $category ($language)", bitmap.height >= 600)
            }
        }
    }

    @Test
    fun `viewModel enforces direct 100 INR deposit unlock flow without sample showcase`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.ui.ObituryViewModel(app)

        // Starts directly on Home without upfront login wall
        assertEquals(com.example.ui.AppScreen.Home, vm.currentScreen.value)

        // Unpaid user taps a category -> opens direct ₹100 deposit screen (no sample screen)
        vm.openPaymentDeposit(targetCategory = NoticeCategory.TENTH_DAY_KRIYE)
        assertEquals(com.example.ui.AppScreen.PaymentDeposit, vm.currentScreen.value)

        // Navigating back from PaymentDeposit returns directly to Home
        vm.navigateBack()
        assertEquals(com.example.ui.AppScreen.Home, vm.currentScreen.value)

        // Re-opening deposit for a category and recording payment unlocks directly into NoticeForm
        vm.openPaymentDeposit(targetCategory = NoticeCategory.TENTH_DAY_KRIYE)
        vm.onPaymentUnlocked()
        assertEquals(com.example.ui.AppScreen.NoticeForm, vm.currentScreen.value)
        assertEquals(NoticeCategory.TENTH_DAY_KRIYE, vm.currentDraft.value.category)

        // Already-paid or Admin user jumps straight from 1-tap sign-in into NoticeForm
        vm.openQuickSignIn("Sign in", targetCategory = NoticeCategory.SHADMOS_AND_MASVAR)
        vm.onSignedInDetected(hasCreatorAccess = true)
        assertEquals(com.example.ui.AppScreen.NoticeForm, vm.currentScreen.value)
        assertEquals(NoticeCategory.SHADMOS_AND_MASVAR, vm.currentDraft.value.category)
    }

    @Test
    fun `google pay qr barcode generates scannable H-level QR with emblem and round-trips via decoder`() {
        val payload = com.example.auth.UpiPaymentHelper.resolvePaymentQrPayload(
            customQrPayload = "",
            customUpiId = "rakeshhandoo@okaxis",
            amountInr = 100
        )
        assertTrue(payload.startsWith("upi://pay"))
        val gpayQr = QrCodeGenerator.generateGpayStyledQrBitmap(payload, 540)
        assertNotNull(gpayQr)
        assertEquals(540, gpayQr!!.width)
        val decoded = QrCodeGenerator.decodeQrFromBitmap(gpayQr)
        assertEquals(payload, decoded)
    }

    @Test
    fun `photo customizer crops rotates flips and filters bitmap cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = Bitmap.createBitmap(600, 400, Bitmap.Config.ARGB_8888)
        val result = com.example.notice.PhotoStorageHelper.renderAndSaveCustomizedPhoto(
            context = context,
            sourceBitmap = source,
            aspectRatio = com.example.notice.PhotoCropAspect.PORTRAIT_3_4,
            rotationDegrees = 90,
            flipHorizontal = true,
            zoom = 1.6f,
            offsetXFraction = 0.25f,
            offsetYFraction = -0.2f,
            filter = com.example.notice.PhotoToneFilter.BW_PRINT,
            brightness = 10f,
            contrast = 1.15f
        )
        assertNotNull(result)
        val savedFile = File(result!!.filePath)
        assertTrue(savedFile.exists())
        assertTrue(!result.isLandscape)
        val decoded = android.graphics.BitmapFactory.decodeFile(savedFile.absolutePath)
        assertNotNull(decoded)
        assertEquals(1080, decoded.height)
        assertEquals(810, decoded.width)
    }

    @Test
    fun `service plan grants 3 days free from install then requires 100 INR for 5 months`() {
        val installTime = 1_765_000_000_000L // Fixed reference timestamp
        val oneDayMs = com.example.auth.MILLIS_PER_DAY

        // Day 1 (within 3-day free limit): Free access active
        val day1 = com.example.auth.ServicePlanManager.evaluateAccess(
            isAdmin = false,
            appInstalledAtMillis = installTime,
            nowMillis = installTime + oneDayMs
        )
        assertEquals(com.example.auth.ServiceAccessState.FREE_TRIAL_ACTIVE, day1.state)
        assertTrue(day1.hasFullAccess)
        assertTrue(!day1.isPaymentRequiredNow)
        assertEquals(2, day1.remainingWholeDays)

        // After 3 days (Day 4): Trial expired -> payment of ₹100 required
        val day4 = com.example.auth.ServicePlanManager.evaluateAccess(
            isAdmin = false,
            appInstalledAtMillis = installTime,
            nowMillis = installTime + (3L * oneDayMs) + 1000L
        )
        assertEquals(com.example.auth.ServiceAccessState.TRIAL_EXPIRED, day4.state)
        assertTrue(!day4.hasFullAccess)
        assertTrue(day4.isPaymentRequiredNow)

        // User pays ₹100 on Day 4 -> active for 5 calendar months
        val paidTime = installTime + (3L * oneDayMs) + 5_000L
        val month3 = com.example.auth.ServicePlanManager.evaluateAccess(
            isAdmin = false,
            appInstalledAtMillis = installTime,
            localPaidAtMillis = paidTime,
            nowMillis = paidTime + (90L * oneDayMs)
        )
        assertEquals(com.example.auth.ServiceAccessState.PAID_ACTIVE, month3.state)
        assertTrue(month3.hasFullAccess)
        assertTrue(!month3.isPaymentRequiredNow)

        // After 5 calendar months -> subscription expired -> renewal required
        val fiveMonthsLater = com.example.auth.ServicePlanManager.addFiveMonths(paidTime)
        val afterFiveMonths = com.example.auth.ServicePlanManager.evaluateAccess(
            isAdmin = false,
            appInstalledAtMillis = installTime,
            localPaidAtMillis = paidTime,
            nowMillis = fiveMonthsLater + 1000L
        )
        assertEquals(com.example.auth.ServiceAccessState.SUBSCRIPTION_EXPIRED, afterFiveMonths.state)
        assertTrue(!afterFiveMonths.hasFullAccess)
        assertTrue(afterFiveMonths.isPaymentRequiredNow)

        // Admin always has unlimited access
        val adminStatus = com.example.auth.ServicePlanManager.evaluateAccess(
            isAdmin = true,
            appInstalledAtMillis = installTime,
            nowMillis = fiveMonthsLater + 1000L
        )
        assertEquals(com.example.auth.ServiceAccessState.ADMIN_UNLIMITED, adminStatus.state)
        assertTrue(adminStatus.hasFullAccess)
    }
}


