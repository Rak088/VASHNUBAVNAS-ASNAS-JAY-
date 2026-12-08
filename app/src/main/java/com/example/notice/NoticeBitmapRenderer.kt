package com.example.notice

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.StyleSpan
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.NoticeCategory
import com.example.data.NoticeDraft
import com.example.data.NoticeLanguage
import com.example.data.NoticePaperTheme
import com.example.data.NoticeTopMotif
import com.example.data.PhotoFrameStyle
import com.example.data.VenueLocation
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Renders an authentic Indian newspaper-style obituary / memorial announcement onto an Android Bitmap.
 * Supports multiple dignified color themes, sacred top motifs, classic/garland/arched photo frames,
 * adaptive text scaling, and embedded QR codes for every venue.
 */
object NoticeBitmapRenderer {

    const val CANVAS_WIDTH = 1240

    private data class PaperPalette(
        val paper: Int,
        val primaryBorder: Int,
        val secondaryBorder: Int,
        val cardTint: Int,
        val cardBorder: Int,
        val ink: Int,
        val muted: Int,
        val headingInk: Int
    )

    private fun paletteFor(theme: NoticePaperTheme): PaperPalette = when (theme) {
        NoticePaperTheme.CLASSIC_BURGUNDY -> PaperPalette(
            paper = Color.WHITE,
            primaryBorder = Color.rgb(122, 16, 48),
            secondaryBorder = Color.rgb(156, 27, 71),
            cardTint = Color.rgb(253, 245, 247),
            cardBorder = Color.rgb(229, 198, 208),
            ink = Color.rgb(18, 14, 16),
            muted = Color.rgb(86, 74, 78),
            headingInk = Color.rgb(18, 14, 16)
        )
        NoticePaperTheme.NEWSPAPER_BLACK -> PaperPalette(
            paper = Color.WHITE,
            primaryBorder = Color.rgb(22, 22, 22),
            secondaryBorder = Color.rgb(75, 75, 75),
            cardTint = Color.rgb(247, 247, 247),
            cardBorder = Color.rgb(205, 205, 205),
            ink = Color.rgb(15, 15, 15),
            muted = Color.rgb(78, 78, 78),
            headingInk = Color.rgb(15, 15, 15)
        )
        NoticePaperTheme.ROYAL_NAVY -> PaperPalette(
            paper = Color.WHITE,
            primaryBorder = Color.rgb(22, 48, 86),
            secondaryBorder = Color.rgb(55, 86, 130),
            cardTint = Color.rgb(244, 247, 252),
            cardBorder = Color.rgb(198, 211, 232),
            ink = Color.rgb(18, 22, 30),
            muted = Color.rgb(74, 84, 98),
            headingInk = Color.rgb(20, 36, 64)
        )
        NoticePaperTheme.SACRED_GOLD -> PaperPalette(
            paper = Color.rgb(255, 253, 248),
            primaryBorder = Color.rgb(122, 16, 48),
            secondaryBorder = Color.rgb(181, 138, 61),
            cardTint = Color.rgb(252, 247, 236),
            cardBorder = Color.rgb(222, 198, 150),
            ink = Color.rgb(26, 18, 16),
            muted = Color.rgb(98, 82, 66),
            headingInk = Color.rgb(104, 16, 40)
        )
    }

    fun render(context: Context, draft: NoticeDraft): Bitmap {
        val content = NoticeTemplateEngine.generate(draft)
        val palette = paletteFor(draft.paperTheme)
        val isDevanagari = draft.language == NoticeLanguage.HINDI || containsDevanagari(content)

        val headingTypeface = loadTypefaceSafe(
            context,
            if (isDevanagari) R.font.noto_serif_devanagari else R.font.cinzel,
            Typeface.SERIF
        )
        val bodyTypeface = loadTypefaceSafe(
            context,
            if (isDevanagari) R.font.noto_serif_devanagari else R.font.merriweather,
            Typeface.SERIF
        )
        val uiTypeface = loadTypefaceSafe(
            context,
            if (isDevanagari) R.font.noto_serif_devanagari else R.font.poppins,
            Typeface.SANS_SERIF
        )
        val devanagariTypeface = loadTypefaceSafe(context, R.font.noto_serif_devanagari, Typeface.SERIF)

        val photoBitmap = loadPhotoBitmap(draft.photoPath)

        // Adaptive typography scaling combined with user's chosen textScale
        val totalChars = content.bodyParagraphs.sumOf { it.length } +
            content.familyLines.sumOf { it.length } +
            content.quoteOrPrayer.length
        val autoBaseSize = when {
            totalChars > 1100 -> 28f
            totalChars > 700 -> 31f
            else -> 34f
        }
        val bodyTextSize = (autoBaseSize * draft.textScale.multiplier).coerceIn(24f, 40f)

        val outerMargin = 28f
        val borderGap = 10f
        val innerPad = 46f
        val contentLeft = outerMargin + borderGap + innerPad
        val contentRight = CANVAS_WIDTH - contentLeft
        val contentWidth = (contentRight - contentLeft).roundToInt()

        // Resolve top invocation / sacred motif
        val resolvedInvocation = when (draft.topMotif) {
            NoticeTopMotif.AUTO -> content.topInvocation
            NoticeTopMotif.NONE -> ""
            NoticeTopMotif.OM_SYMBOL -> "ॐ"
            NoticeTopMotif.OM_SHANTI -> "ॐ शांति ॐ"
            NoticeTopMotif.LOTUS, NoticeTopMotif.DIYA -> content.topInvocation
        }
        val showVectorLotus = draft.topMotif == NoticeTopMotif.LOTUS
        val showVectorDiya = draft.topMotif == NoticeTopMotif.DIYA

        val invocationUsesDevanagari = resolvedInvocation.any { it in '\u0900'..'\u097F' }
        val invocationPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryBorder
            textSize = if (resolvedInvocation == "ॐ") 46f else 30f
            typeface = Typeface.create(
                if (invocationUsesDevanagari) devanagariTypeface else headingTypeface,
                Typeface.BOLD
            )
            letterSpacing = if (invocationUsesDevanagari) 0f else 0.14f
        }
        val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.headingInk
            textSize = (if (content.heading.length > 26) 44f else 54f) * (0.95f + (draft.textScale.multiplier - 1f) * 0.5f)
            typeface = Typeface.create(headingTypeface, Typeface.BOLD)
            letterSpacing = if (isDevanagari) 0f else 0.05f
        }
        val subHeadingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryBorder
            textSize = 31f
            typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink
            textSize = bodyTextSize
            typeface = bodyTypeface
        }
        val familyHeadingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryBorder
            textSize = 33f * draft.textScale.multiplier.coerceAtMost(1.06f)
            typeface = Typeface.create(headingTypeface, Typeface.BOLD)
        }
        val familyBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink
            textSize = bodyTextSize - 2f
            typeface = bodyTypeface
        }
        val contactPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink
            textSize = bodyTextSize - 1f
            typeface = Typeface.create(uiTypeface, Typeface.BOLD)
        }
        val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.muted
            textSize = bodyTextSize - 3f
            typeface = Typeface.create(bodyTypeface, Typeface.ITALIC)
        }
        val photoCaptionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink
            textSize = 24f
            typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
        }

        // Photo geometry (upper right) — rendered on all 6 categories whenever a photo exists or Photo Box is enabled
        val hasPhotoBitmap = photoBitmap != null
        val hasPhoto = hasPhotoBitmap || draft.showPhotoBox
        val photoIsWide = if (hasPhotoBitmap && photoBitmap != null) {
            draft.photoIsLandscape || photoBitmap.width > photoBitmap.height * 1.15f
        } else {
            draft.photoIsLandscape
        }
        val photoBoxWidth = if (photoIsWide) 350f else 285f
        val photoBoxHeight = if (photoIsWide) 250f else 355f
        val photoGap = 32f
        val textColWidth = if (hasPhoto) (contentWidth - photoBoxWidth - photoGap).roundToInt() else contentWidth

        // Pre-build layouts
        val invocationLayout = if (resolvedInvocation.isNotBlank()) {
            buildStaticLayout(resolvedInvocation, invocationPaint, contentWidth, Layout.Alignment.ALIGN_CENTER)
        } else null

        val headingLayout = buildStaticLayout(content.heading, headingPaint, contentWidth, Layout.Alignment.ALIGN_CENTER)

        val subHeadingLayout = if (content.subHeading.isNotBlank()) {
            buildStaticLayout(content.subHeading, subHeadingPaint, contentWidth, Layout.Alignment.ALIGN_CENTER)
        } else null

        val cleanedCaptionName = draft.deceasedName.trim()
        val captionLayout = if (hasPhotoBitmap && cleanedCaptionName.isNotBlank()) {
            buildStaticLayout(cleanedCaptionName, photoCaptionPaint, photoBoxWidth.roundToInt(), Layout.Alignment.ALIGN_CENTER)
        } else null
        val garlandExtraSpace = if (hasPhoto && draft.photoFrameStyle == PhotoFrameStyle.FLORAL_GARLAND) 16f else 0f
        val totalPhotoBlockHeight = if (hasPhoto) {
            photoBoxHeight + 16f + garlandExtraSpace + (captionLayout?.height?.toFloat() ?: 0f) + 12f
        } else 0f

        val topParagraphLayouts = mutableListOf<StaticLayout>()
        val overflowParagraphLayouts = mutableListOf<StaticLayout>()
        var accumulatedSideHeight = 0f

        content.bodyParagraphs.forEachIndexed { idx, para ->
            val spanned = parseBoldMarkdown(para)
            if (hasPhoto && (idx == 0 || accumulatedSideHeight < totalPhotoBlockHeight - 40f)) {
                val layout = buildStaticLayout(spanned, bodyPaint, textColWidth, Layout.Alignment.ALIGN_NORMAL)
                topParagraphLayouts.add(layout)
                accumulatedSideHeight += layout.height + 22f
            } else {
                val layout = buildStaticLayout(spanned, bodyPaint, contentWidth, Layout.Alignment.ALIGN_NORMAL)
                overflowParagraphLayouts.add(layout)
            }
        }

        val familyAlignment = if (content.category == NoticeCategory.OBITUARY || content.category == NoticeCategory.REMBERANCE) {
            Layout.Alignment.ALIGN_CENTER
        } else {
            Layout.Alignment.ALIGN_NORMAL
        }
        val familyHeadingLayout = if (content.familyLines.isNotEmpty() && content.familyHeading.isNotBlank()) {
            buildStaticLayout(content.familyHeading, familyHeadingPaint, contentWidth, familyAlignment)
        } else null

        val familyLineLayouts = content.familyLines.map { line ->
            buildStaticLayout(parseBoldMarkdown(line), familyBodyPaint, contentWidth, familyAlignment)
        }

        val contactLayout = if (content.contactLine.isNotBlank()) {
            buildStaticLayout(content.contactLine, contactPaint, contentWidth, Layout.Alignment.ALIGN_CENTER)
        } else null

        val quoteLayout = if (content.quoteOrPrayer.isNotBlank()) {
            buildStaticLayout("“${content.quoteOrPrayer}”", quotePaint, contentWidth - 40, Layout.Alignment.ALIGN_CENTER)
        } else null

        // Location blocks with QR codes
        val locationRenderBlocks = content.locations.map { loc ->
            prepareLocationBlock(loc, contentWidth, uiTypeface, palette)
        }

        // PASS 1: Measure total canvas height
        var y = contentLeft
        if (showVectorLotus || showVectorDiya) {
            y += 58f
        }
        if (invocationLayout != null) {
            y += invocationLayout.height + 12f
        }
        y += headingLayout.height + 10f
        if (subHeadingLayout != null) {
            y += subHeadingLayout.height + 10f
        }
        y += 28f

        val sideTextHeight = topParagraphLayouts.sumOf { it.height + 22 }.toFloat()
        y += max(sideTextHeight, totalPhotoBlockHeight) + 12f

        overflowParagraphLayouts.forEach { layout ->
            y += layout.height + 22f
        }

        if (familyHeadingLayout != null || familyLineLayouts.isNotEmpty()) {
            y += 24f
            if (familyHeadingLayout != null) {
                y += familyHeadingLayout.height + 14f
            }
            familyLineLayouts.forEach { layout ->
                y += layout.height + 10f
            }
        }

        if (contactLayout != null) {
            y += 20f + contactLayout.height + 8f
        }

        if (quoteLayout != null) {
            y += 20f + quoteLayout.height + 10f
        }

        if (locationRenderBlocks.isNotEmpty()) {
            y += 32f
            y += 46f
            locationRenderBlocks.forEach { block ->
                y += block.cardHeight + 18f
            }
        }

        val totalHeight = max(860, (y + contentLeft + 10f).roundToInt())

        // PASS 2: Draw crisp newspaper notice
        val bitmap = Bitmap.createBitmap(CANVAS_WIDTH, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(palette.paper)

        drawNewspaperDoubleBorder(canvas, CANVAS_WIDTH.toFloat(), totalHeight.toFloat(), outerMargin, borderGap, palette)

        var curY = contentLeft

        // Optional drawn sacred lotus or diya vector emblem
        if (showVectorLotus) {
            drawLotusMotif(canvas, CANVAS_WIDTH / 2f, curY + 28f, palette)
            curY += 58f
        } else if (showVectorDiya) {
            drawDiyaMotif(canvas, CANVAS_WIDTH / 2f, curY + 28f, palette)
            curY += 58f
        }

        // Top invocation (e.g., OM SHANTI OM / ॐ)
        if (invocationLayout != null) {
            drawDecorativeLinesAroundCenter(
                canvas,
                contentLeft,
                contentRight,
                curY + invocationLayout.height / 2f,
                invocationLayout.getLineWidth(0) + 46f,
                palette
            )
            drawLayoutAt(canvas, invocationLayout, contentLeft, curY)
            curY += invocationLayout.height + 12f
        }

        // Main Heading
        drawLayoutAt(canvas, headingLayout, contentLeft, curY)
        curY += headingLayout.height + 10f

        if (subHeadingLayout != null) {
            drawLayoutAt(canvas, subHeadingLayout, contentLeft, curY)
            curY += subHeadingLayout.height + 10f
        }

        // Classic double horizontal rule under heading
        drawDoubleHeaderRule(canvas, contentLeft, contentRight, curY + 4f, palette)
        curY += 28f

        // Two-column body & upper-right photo
        val bodyStartY = curY
        var leftY = bodyStartY
        topParagraphLayouts.forEach { layout ->
            drawLayoutAt(canvas, layout, contentLeft, leftY)
            leftY += layout.height + 22f
        }

        if (hasPhoto) {
            val photoLeft = contentRight - photoBoxWidth
            val photoRect = RectF(photoLeft, bodyStartY, contentRight, bodyStartY + photoBoxHeight)
            if (photoBitmap != null) {
                drawFramedPhoto(canvas, photoBitmap, photoRect, draft.photoFrameStyle, palette)
                if (captionLayout != null) {
                    drawLayoutAt(canvas, captionLayout, photoLeft, photoRect.bottom + 12f + garlandExtraSpace)
                }
            } else {
                drawPhotoPlaceholderBox(
                    canvas = canvas,
                    dest = photoRect,
                    frameStyle = draft.photoFrameStyle,
                    palette = palette,
                    uiTypeface = uiTypeface,
                    isHindi = isDevanagari
                )
            }
        }

        curY = max(leftY, bodyStartY + totalPhotoBlockHeight) + 12f

        // Full-width overflow paragraphs
        overflowParagraphLayouts.forEach { layout ->
            drawLayoutAt(canvas, layout, contentLeft, curY)
            curY += layout.height + 22f
        }

        // Family / Grief Stricken Section
        if (familyHeadingLayout != null || familyLineLayouts.isNotEmpty()) {
            drawSubtleDivider(canvas, contentLeft + 60f, contentRight - 60f, curY + 4f, palette)
            curY += 24f
            if (familyHeadingLayout != null) {
                drawLayoutAt(canvas, familyHeadingLayout, contentLeft, curY)
                curY += familyHeadingLayout.height + 14f
            }
            familyLineLayouts.forEach { layout ->
                drawLayoutAt(canvas, layout, contentLeft, curY)
                curY += layout.height + 10f
            }
        }

        // Contact / RSVP
        if (contactLayout != null) {
            curY += 16f
            val pillRect = RectF(
                contentLeft + 24f,
                curY - 8f,
                contentRight - 24f,
                curY + contactLayout.height + 12f
            )
            val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardTint }
            val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.cardBorder
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            canvas.drawRoundRect(pillRect, 10f, 10f, pillBg)
            canvas.drawRoundRect(pillRect, 10f, 10f, pillStroke)
            drawLayoutAt(canvas, contactLayout, contentLeft, curY + 2f)
            curY += contactLayout.height + 16f
        }

        // Optional Quote / Prayer
        if (quoteLayout != null) {
            curY += 16f
            drawLayoutAt(canvas, quoteLayout, contentLeft + 20f, curY)
            curY += quoteLayout.height + 12f
        }

        // Venue Location & QR Footer
        if (locationRenderBlocks.isNotEmpty()) {
            drawSubtleDivider(canvas, contentLeft, contentRight, curY + 10f, palette)
            curY += 32f

            val headerTitle = if (locationRenderBlocks.size > 1) "VENUE LOCATIONS" else "VENUE LOCATION"
            drawPinIcon(canvas, contentLeft + 14f, curY + 18f, 13f, palette)
            val locTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.primaryBorder
                textSize = 28f
                typeface = Typeface.create(uiTypeface, Typeface.BOLD)
                letterSpacing = 0.08f
            }
            canvas.drawText(headerTitle, contentLeft + 40f, curY + 28f, locTitlePaint)
            curY += 46f

            locationRenderBlocks.forEach { block ->
                drawLocationBlock(canvas, block, contentLeft, curY, contentWidth.toFloat(), uiTypeface, palette)
                curY += block.cardHeight + 18f
            }
        }

        return bitmap
    }

    private data class LocationRenderBlock(
        val location: VenueLocation,
        val roleLayout: StaticLayout?,
        val nameLayout: StaticLayout?,
        val addressLayout: StaticLayout?,
        val directionsLayout: StaticLayout,
        val qrBitmap: Bitmap?,
        val cardHeight: Float
    )

    private fun prepareLocationBlock(
        loc: VenueLocation,
        contentWidth: Int,
        uiTypeface: Typeface,
        palette: PaperPalette
    ): LocationRenderBlock {
        val cardPad = 22f
        val qrSize = 156
        val textWidth = (contentWidth - cardPad * 3 - qrSize).roundToInt().coerceAtLeast(300)

        val rolePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryBorder
            textSize = 21f
            typeface = Typeface.create(uiTypeface, Typeface.BOLD)
            letterSpacing = 0.06f
        }
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink
            textSize = 26f
            typeface = Typeface.create(uiTypeface, Typeface.BOLD)
        }
        val addrPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.muted
            textSize = 23f
            typeface = uiTypeface
        }
        val dirPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryBorder
            textSize = 22f
            typeface = Typeface.create(uiTypeface, Typeface.BOLD)
            isUnderlineText = true
        }

        val roleLayout = if (loc.roleLabel.isNotBlank()) {
            buildStaticLayout(loc.roleLabel.uppercase(), rolePaint, textWidth, Layout.Alignment.ALIGN_NORMAL)
        } else null
        val nameLayout = if (loc.venueName.isNotBlank()) {
            buildStaticLayout(loc.venueName.trim(), namePaint, textWidth, Layout.Alignment.ALIGN_NORMAL)
        } else null
        val addressLayout = if (loc.completeAddress.isNotBlank()) {
            buildStaticLayout(loc.completeAddress.trim(), addrPaint, textWidth, Layout.Alignment.ALIGN_NORMAL)
        } else null
        val dirLayout = buildStaticLayout("GET DIRECTIONS – Google Maps", dirPaint, textWidth, Layout.Alignment.ALIGN_NORMAL)

        val mapsUrl = loc.resolvedMapsUrl()
        val qrBitmap = if (mapsUrl.isNotBlank()) QrCodeGenerator.generateQrBitmap(mapsUrl, qrSize) else null

        var textHeight = 0f
        if (roleLayout != null) textHeight += roleLayout.height + 6f
        if (nameLayout != null) textHeight += nameLayout.height + 6f
        if (addressLayout != null) textHeight += addressLayout.height + 10f
        textHeight += dirLayout.height + 6f

        val qrColHeight = if (qrBitmap != null) qrSize + 28f else 0f
        val cardHeight = max(textHeight, qrColHeight) + cardPad * 2

        return LocationRenderBlock(
            location = loc,
            roleLayout = roleLayout,
            nameLayout = nameLayout,
            addressLayout = addressLayout,
            directionsLayout = dirLayout,
            qrBitmap = qrBitmap,
            cardHeight = cardHeight
        )
    }

    private fun drawLocationBlock(
        canvas: Canvas,
        block: LocationRenderBlock,
        left: Float,
        top: Float,
        width: Float,
        uiTypeface: Typeface,
        palette: PaperPalette
    ) {
        val cardPad = 22f
        val rect = RectF(left, top, left + width, top + block.cardHeight)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardTint }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cardBorder
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(rect, 12f, 12f, bgPaint)
        canvas.drawRoundRect(rect, 12f, 12f, strokePaint)

        var y = top + cardPad
        val textLeft = left + cardPad
        block.roleLayout?.let {
            drawLayoutAt(canvas, it, textLeft, y)
            y += it.height + 6f
        }
        block.nameLayout?.let {
            drawLayoutAt(canvas, it, textLeft, y)
            y += it.height + 6f
        }
        block.addressLayout?.let {
            drawLayoutAt(canvas, it, textLeft, y)
            y += it.height + 10f
        }
        drawLayoutAt(canvas, block.directionsLayout, textLeft, y)

        block.qrBitmap?.let { qr ->
            val qrLeft = left + width - cardPad - qr.width
            val qrTop = top + (block.cardHeight - (qr.height + 24f)) / 2f
            val qrFrame = RectF(qrLeft - 5f, qrTop - 5f, qrLeft + qr.width + 5f, qrTop + qr.height + 5f)
            val whitePaint = Paint().apply { color = Color.WHITE }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.primaryBorder
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            canvas.drawRect(qrFrame, whitePaint)
            canvas.drawBitmap(qr, qrLeft, qrTop, null)
            canvas.drawRect(qrFrame, borderPaint)

            val scanPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.muted
                textSize = 18f
                typeface = Typeface.create(uiTypeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Scan for Map", qrLeft + qr.width / 2f, qrTop + qr.height + 22f, scanPaint)
        }
    }

    private fun drawNewspaperDoubleBorder(
        canvas: Canvas,
        w: Float,
        h: Float,
        outerMargin: Float,
        gap: Float,
        palette: PaperPalette
    ) {
        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryBorder
            style = Paint.Style.STROKE
            strokeWidth = 7f
        }
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryBorder
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRect(outerMargin, outerMargin, w - outerMargin, h - outerMargin, outerPaint)
        val inner = outerMargin + gap
        canvas.drawRect(inner, inner, w - inner, h - inner, innerPaint)
    }

    private fun drawDoubleHeaderRule(canvas: Canvas, left: Float, right: Float, y: Float, palette: PaperPalette) {
        val thick = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryBorder
            strokeWidth = 3.5f
        }
        val thin = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryBorder
            strokeWidth = 1.5f
        }
        canvas.drawLine(left, y, right, y, thick)
        canvas.drawLine(left, y + 7f, right, y + 7f, thin)
    }

    private fun drawSubtleDivider(canvas: Canvas, left: Float, right: Float, y: Float, palette: PaperPalette) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cardBorder
            strokeWidth = 2f
        }
        canvas.drawLine(left, y, right, y, paint)
    }

    private fun drawDecorativeLinesAroundCenter(
        canvas: Canvas,
        left: Float,
        right: Float,
        centerY: Float,
        centerGapWidth: Float,
        palette: PaperPalette
    ) {
        val mid = (left + right) / 2f
        val halfGap = (centerGapWidth / 2f).coerceAtLeast(80f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cardBorder
            strokeWidth = 2f
        }
        if (mid - halfGap > left + 20f) {
            canvas.drawLine(left + 20f, centerY, mid - halfGap, centerY, paint)
            canvas.drawLine(mid + halfGap, centerY, right - 20f, centerY, paint)
        }
    }

    private fun drawLotusMotif(canvas: Canvas, cx: Float, cy: Float, palette: PaperPalette) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryBorder
            style = Paint.Style.FILL
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryBorder
            style = Paint.Style.FILL
        }
        // Center petal
        val centerPetal = Path().apply {
            moveTo(cx, cy - 22f)
            quadTo(cx + 12f, cy - 4f, cx, cy + 12f)
            quadTo(cx - 12f, cy - 4f, cx, cy - 22f)
            close()
        }
        canvas.drawPath(centerPetal, fillPaint)
        // Left & right petals
        listOf(-1f, 1f).forEach { dir ->
            val innerSide = Path().apply {
                moveTo(cx + dir * 4f, cy + 11f)
                quadTo(cx + dir * 24f, cy - 12f, cx + dir * 22f, cy - 16f)
                quadTo(cx + dir * 8f, cy - 6f, cx + dir * 4f, cy + 11f)
                close()
            }
            val outerSide = Path().apply {
                moveTo(cx + dir * 8f, cy + 13f)
                quadTo(cx + dir * 36f, cy + 4f, cx + dir * 34f, cy - 5f)
                quadTo(cx + dir * 18f, cy + 2f, cx + dir * 8f, cy + 13f)
                close()
            }
            canvas.drawPath(innerSide, accentPaint)
            canvas.drawPath(outerSide, fillPaint)
        }
        // Base line
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryBorder
            strokeWidth = 2.5f
        }
        canvas.drawLine(cx - 28f, cy + 18f, cx + 28f, cy + 18f, basePaint)
    }

    private fun drawDiyaMotif(canvas: Canvas, cx: Float, cy: Float, palette: PaperPalette) {
        // Flame
        val flamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(212, 134, 24)
            style = Paint.Style.FILL
        }
        val flamePath = Path().apply {
            moveTo(cx, cy - 24f)
            quadTo(cx + 11f, cy - 8f, cx, cy + 1f)
            quadTo(cx - 11f, cy - 8f, cx, cy - 24f)
            close()
        }
        canvas.drawPath(flamePath, flamePaint)
        // Diya bowl
        val bowlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryBorder
            style = Paint.Style.FILL
        }
        val bowlPath = Path().apply {
            moveTo(cx - 26f, cy + 4f)
            lineTo(cx + 26f, cy + 4f)
            quadTo(cx + 16f, cy + 20f, cx, cy + 20f)
            quadTo(cx - 16f, cy + 20f, cx - 26f, cy + 4f)
            close()
        }
        canvas.drawPath(bowlPath, bowlPaint)
    }

    private fun drawFramedPhoto(
        canvas: Canvas,
        photo: Bitmap,
        dest: RectF,
        frameStyle: PhotoFrameStyle,
        palette: PaperPalette
    ) {
        val srcAspect = photo.width.toFloat() / photo.height.toFloat()
        val dstAspect = dest.width() / dest.height()
        val srcRect = if (srcAspect > dstAspect) {
            val newW = (photo.height * dstAspect).roundToInt()
            val xOff = (photo.width - newW) / 2
            Rect(xOff, 0, xOff + newW, photo.height)
        } else {
            val newH = (photo.width / dstAspect).roundToInt()
            val yOff = ((photo.height - newH) * 0.25f).roundToInt().coerceAtLeast(0)
            Rect(0, yOff, photo.width, (yOff + newH).coerceAtMost(photo.height))
        }

        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        if (frameStyle == PhotoFrameStyle.ARCH_PORTRAIT) {
            val archRadius = dest.width() * 0.42f
            val archPath = Path().apply {
                addRoundRect(
                    dest,
                    floatArrayOf(archRadius, archRadius, archRadius, archRadius, 8f, 8f, 8f, 8f),
                    Path.Direction.CW
                )
            }
            canvas.save()
            canvas.clipPath(archPath)
            canvas.drawBitmap(photo, srcRect, dest, bitmapPaint)
            canvas.restore()

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.primaryBorder
                style = Paint.Style.STROKE
                strokeWidth = 3.5f
            }
            canvas.drawPath(archPath, borderPaint)
            val outerRect = RectF(dest.left - 6f, dest.top - 6f, dest.right + 6f, dest.bottom + 6f)
            val outerArch = Path().apply {
                addRoundRect(
                    outerRect,
                    floatArrayOf(archRadius + 5f, archRadius + 5f, archRadius + 5f, archRadius + 5f, 10f, 10f, 10f, 10f),
                    Path.Direction.CW
                )
            }
            val secondaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.secondaryBorder
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            canvas.drawPath(outerArch, secondaryPaint)
            return
        }

        canvas.drawBitmap(photo, srcRect, dest, bitmapPaint)

        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryBorder
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        }
        canvas.drawRect(dest, innerBorder)
        canvas.drawRect(dest.left - 6f, dest.top - 6f, dest.right + 6f, dest.bottom + 6f, outerBorder)

        if (frameStyle == PhotoFrameStyle.FLORAL_GARLAND) {
            drawMemorialGarlandOverlay(canvas, dest)
        }
    }

    private fun drawPhotoPlaceholderBox(
        canvas: Canvas,
        dest: RectF,
        frameStyle: PhotoFrameStyle,
        palette: PaperPalette,
        uiTypeface: Typeface,
        isHindi: Boolean
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cardTint
            style = Paint.Style.FILL
        }
        val dashedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryBorder
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            pathEffect = DashPathEffect(floatArrayOf(12f, 8f), 0f)
        }
        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryBorder
            style = Paint.Style.STROKE
            strokeWidth = 3.2f
        }
        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryBorder
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }

        if (frameStyle == PhotoFrameStyle.ARCH_PORTRAIT) {
            val archRadius = dest.width() * 0.42f
            val archPath = Path().apply {
                addRoundRect(
                    dest,
                    floatArrayOf(archRadius, archRadius, archRadius, archRadius, 8f, 8f, 8f, 8f),
                    Path.Direction.CW
                )
            }
            canvas.drawPath(archPath, bgPaint)
            canvas.drawPath(archPath, innerBorder)
            val outerRect = RectF(dest.left - 6f, dest.top - 6f, dest.right + 6f, dest.bottom + 6f)
            val outerArch = Path().apply {
                addRoundRect(
                    outerRect,
                    floatArrayOf(archRadius + 5f, archRadius + 5f, archRadius + 5f, archRadius + 5f, 10f, 10f, 10f, 10f),
                    Path.Direction.CW
                )
            }
            canvas.drawPath(outerArch, outerBorder)
        } else {
            canvas.drawRect(dest, bgPaint)
            canvas.drawRect(dest, innerBorder)
            canvas.drawRect(dest.left - 6f, dest.top - 6f, dest.right + 6f, dest.bottom + 6f, outerBorder)
            val inset = RectF(dest.left + 14f, dest.top + 14f, dest.right - 14f, dest.bottom - 14f)
            canvas.drawRoundRect(inset, 8f, 8f, dashedPaint)
        }

        // Respectful centered portrait silhouette inside Photo Box
        val cx = dest.centerX()
        val cy = dest.top + dest.height() * 0.41f
        val silhouettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cardBorder
            style = Paint.Style.FILL
        }
        val silhouetteStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryBorder
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
        }
        val headRadius = (dest.width() * 0.145f).coerceIn(28f, 44f)
        canvas.drawCircle(cx, cy - headRadius * 0.55f, headRadius, silhouettePaint)
        canvas.drawCircle(cx, cy - headRadius * 0.55f, headRadius, silhouetteStroke)

        val shoulderW = headRadius * 2.15f
        val shoulderTop = cy + headRadius * 0.65f
        val shoulderBottom = shoulderTop + headRadius * 1.45f
        val shoulderPath = Path().apply {
            moveTo(cx - shoulderW, shoulderBottom)
            quadTo(cx - shoulderW, shoulderTop, cx, shoulderTop)
            quadTo(cx + shoulderW, shoulderTop, cx + shoulderW, shoulderBottom)
            close()
        }
        canvas.drawPath(shoulderPath, silhouettePaint)
        canvas.drawPath(shoulderPath, silhouetteStroke)

        // Crisp "PHOTO BOX" label & helper subtitle
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryBorder
            textSize = 24f
            typeface = Typeface.create(uiTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = if (isHindi) 0f else 0.08f
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.muted
            textSize = 18f
            typeface = Typeface.create(uiTypeface, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val titleY = dest.bottom - (if (frameStyle == PhotoFrameStyle.FLORAL_GARLAND) 64f else 52f)
        canvas.drawText(if (isHindi) "फोटो बॉक्स" else "PHOTO BOX", cx, titleY, titlePaint)
        canvas.drawText(if (isHindi) "दिवंगत का चित्र" else "Portrait Photo", cx, titleY + 26f, subPaint)

        if (frameStyle == PhotoFrameStyle.FLORAL_GARLAND) {
            drawMemorialGarlandOverlay(canvas, dest)
        }
    }

    private fun drawMemorialGarlandOverlay(canvas: Canvas, dest: RectF) {
        // Respectful traditional cream-jasmine, marigold & subtle rose garland along lower U-curve of portrait
        val creamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(252, 246, 232) }
        val marigoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(229, 152, 42) }
        val rosePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(168, 38, 68) }
        val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(66, 114, 62) }
        val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(90, 60, 40, 20)
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
        }

        val count = 17
        val startX = dest.left + 8f
        val endX = dest.right - 8f
        val topAnchorY = dest.top + dest.height() * 0.56f
        val bottomDipY = dest.bottom + 4f

        for (i in 0 until count) {
            val t = i.toFloat() / (count - 1).toFloat()
            val x = startX + (endX - startX) * t
            val curve = sin(t * PI).toFloat()
            val y = topAnchorY + (bottomDipY - topAnchorY) * curve

            // Small subtle green leaf behind alternate blooms
            if (i % 3 == 1) {
                canvas.drawCircle(x, y + 6f, 8.5f, leafPaint)
            }
            val bloomPaint = when {
                i == count / 2 -> rosePaint
                i % 3 == 0 -> marigoldPaint
                else -> creamPaint
            }
            val radius = if (i == count / 2) 12.5f else 9.5f
            canvas.drawCircle(x, y, radius, bloomPaint)
            canvas.drawCircle(x, y, radius, outlinePaint)
        }
    }

    private fun drawPinIcon(canvas: Canvas, cx: Float, cy: Float, r: Float, palette: PaperPalette) {
        val pinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryBorder
            style = Paint.Style.FILL
        }
        val path = Path().apply {
            moveTo(cx, cy + r * 1.45f)
            cubicTo(cx - r * 1.25f, cy + r * 0.2f, cx - r * 1.1f, cy - r * 1.0f, cx, cy - r * 1.0f)
            cubicTo(cx + r * 1.1f, cy - r * 1.0f, cx + r * 1.25f, cy + r * 0.2f, cx, cy + r * 1.45f)
            close()
        }
        canvas.drawPath(path, pinPaint)
        val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.paper
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy - r * 0.15f, r * 0.36f, holePaint)
    }

    private fun drawLayoutAt(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun buildStaticLayout(
        text: CharSequence,
        paint: TextPaint,
        width: Int,
        alignment: Layout.Alignment
    ): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
            .setAlignment(alignment)
            .setLineSpacing(6f, 1.15f)
            .setIncludePad(false)
            .build()
    }

    fun parseBoldMarkdown(input: String): CharSequence {
        val builder = SpannableStringBuilder()
        var index = 0
        while (index < input.length) {
            val start = input.indexOf("**", index)
            if (start == -1) {
                builder.append(input.substring(index))
                break
            }
            if (start > index) {
                builder.append(input.substring(index, start))
            }
            val end = input.indexOf("**", start + 2)
            if (end == -1) {
                builder.append(input.substring(start + 2))
                break
            }
            val spanStart = builder.length
            builder.append(input.substring(start + 2, end))
            builder.setSpan(
                StyleSpan(Typeface.BOLD),
                spanStart,
                builder.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            index = end + 2
        }
        return builder
    }

    private fun containsDevanagari(content: RenderedNoticeContent): Boolean {
        val combined = buildString {
            append(content.topInvocation)
            append(content.heading)
            content.bodyParagraphs.forEach { append(it) }
            content.familyLines.forEach { append(it) }
            append(content.quoteOrPrayer)
        }
        return combined.any { ch -> ch in '\u0900'..'\u097F' }
    }

    private fun loadTypefaceSafe(context: Context, fontRes: Int, fallback: Typeface): Typeface {
        return try {
            ResourcesCompat.getFont(context, fontRes) ?: fallback
        } catch (_: Exception) {
            fallback
        }
    }

    private fun loadPhotoBitmap(photoPath: String?): Bitmap? {
        if (photoPath.isNullOrBlank()) return null
        val file = File(photoPath)
        if (!file.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val maxDim = 900
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } catch (_: Exception) {
            null
        }
    }
}
