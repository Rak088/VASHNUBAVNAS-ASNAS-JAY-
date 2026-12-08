package com.example.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.NoticeCategory
import com.example.ui.theme.BtnCremationEnd
import com.example.ui.theme.BtnCremationStart
import com.example.ui.theme.BtnKriyeEnd
import com.example.ui.theme.BtnKriyeStart
import com.example.ui.theme.BtnMalyunEnd
import com.example.ui.theme.BtnMalyunStart
import com.example.ui.theme.BtnObituaryEnd
import com.example.ui.theme.BtnObituaryStart
import com.example.ui.theme.BtnRemembranceEnd
import com.example.ui.theme.BtnRemembranceStart
import com.example.ui.theme.BtnShadmosEnd
import com.example.ui.theme.BtnShadmosStart
import com.example.ui.theme.IconAmber
import com.example.ui.theme.IconBlue
import com.example.ui.theme.IconEmerald
import com.example.ui.theme.IconSaffron
import com.example.ui.theme.IconViolet
import com.example.ui.theme.MaroonPrimary
import com.example.ui.theme.SacredIvoryScrim

/**
 * Full-bleed devotional background featuring the golden-dawn Himalayan Lord Shiv Shankar
 * meditation artwork with floating lotus petals beneath a soft luminous warm ivory scrim
 * so foreground app icon buttons, full notices, and typography stay crisp and readable.
 */
@Composable
fun SacredShivBackdrop(
    modifier: Modifier = Modifier,
    scrimIntensity: Float = 0.34f,
    content: @Composable BoxScope.() -> Unit
) {
    val topAlpha = (scrimIntensity * 0.65f).coerceIn(0.14f, 0.72f)
    val midAlpha = (scrimIntensity * 0.85f).coerceIn(0.18f, 0.78f)
    val bottomAlpha = (scrimIntensity * 0.90f).coerceIn(0.22f, 0.82f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SacredIvoryScrim)
    ) {
        Image(
            painter = painterResource(id = R.drawable.sacred_shiva_backdrop_1796751298569),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFFFFF8EE).copy(alpha = topAlpha),
                            0.42f to SacredIvoryScrim.copy(alpha = midAlpha),
                            0.78f to SacredIvoryScrim.copy(alpha = bottomAlpha),
                            1.0f to Color(0xFFFFF3E4).copy(alpha = bottomAlpha)
                        )
                    )
                )
        )
        content()
    }
}

fun categoryGradientColors(category: NoticeCategory): Pair<Color, Color> = when (category) {
    NoticeCategory.OBITUARY -> BtnObituaryStart to BtnObituaryEnd
    NoticeCategory.TENTH_DAY_KRIYE -> BtnKriyeStart to BtnKriyeEnd
    NoticeCategory.CREMATION -> BtnCremationStart to BtnCremationEnd
    NoticeCategory.REMBERANCE -> BtnRemembranceStart to BtnRemembranceEnd
    NoticeCategory.SHADMOS_AND_MASVAR -> BtnShadmosStart to BtnShadmosEnd
    NoticeCategory.MOURNING_FROM_MALYUN_SIDE -> BtnMalyunStart to BtnMalyunEnd
}

/**
 * Returns the custom glossy mobile-app icon drawable and optimal crop zoom scale
 * for each of the 6 notice categories.
 */
data class CategoryAppIconSpec(
    @DrawableRes val drawableRes: Int,
    val cropScale: Float
)

fun categoryAppIconSpec(category: NoticeCategory): CategoryAppIconSpec = when (category) {
    NoticeCategory.OBITUARY -> CategoryAppIconSpec(
        drawableRes = R.drawable.icon_obituary_app_1796751298237,
        cropScale = 1.44f
    )
    NoticeCategory.TENTH_DAY_KRIYE -> CategoryAppIconSpec(
        drawableRes = R.drawable.icon_kriye_app_1796751296260,
        cropScale = 1.36f
    )
    NoticeCategory.CREMATION -> CategoryAppIconSpec(
        drawableRes = R.drawable.icon_cremation_app_1796751296810,
        cropScale = 1.38f
    )
    NoticeCategory.REMBERANCE -> CategoryAppIconSpec(
        drawableRes = R.drawable.icon_remembrance_app_1796751318154,
        cropScale = 1.02f
    )
    NoticeCategory.SHADMOS_AND_MASVAR -> CategoryAppIconSpec(
        drawableRes = R.drawable.icon_shadmos_app_1796751321927,
        cropScale = 1.02f
    )
    NoticeCategory.MOURNING_FROM_MALYUN_SIDE -> CategoryAppIconSpec(
        drawableRes = R.drawable.icon_malyun_app_1796751322607,
        cropScale = 1.04f
    )
}

/**
 * Vibrant distinct icon color for each notice category so every icon stands out
 * in crisp color inside white emblem badges and light surfaces.
 */
fun categoryIconTint(category: NoticeCategory): Color = when (category) {
    NoticeCategory.OBITUARY -> MaroonPrimary
    NoticeCategory.TENTH_DAY_KRIYE -> IconSaffron
    NoticeCategory.CREMATION -> IconAmber
    NoticeCategory.REMBERANCE -> IconViolet
    NoticeCategory.SHADMOS_AND_MASVAR -> IconBlue
    NoticeCategory.MOURNING_FROM_MALYUN_SIDE -> IconEmerald
}
