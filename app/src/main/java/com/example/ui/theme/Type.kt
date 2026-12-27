package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val VazirmatnFontFamily = FontFamily(
    Font(R.font.vazirmatn, FontWeight.Normal),
    Font(R.font.vazirmatn, FontWeight.Medium),
    Font(R.font.vazirmatn, FontWeight.SemiBold),
    Font(R.font.vazirmatn, FontWeight.Bold)
)

val AmiriFontFamily = FontFamily(
    Font(R.font.amiri, FontWeight.Normal),
    Font(R.font.amiri, FontWeight.Bold)
)

val NotoNaskhFontFamily = FontFamily(
    Font(R.font.noto_naskh_arabic, FontWeight.Normal),
    Font(R.font.noto_naskh_arabic, FontWeight.Bold)
)

val LalezarFontFamily = FontFamily(
    Font(R.font.lalezar, FontWeight.Normal)
)

enum class PersianFontChoice(val key: String, val labelFa: String, val family: FontFamily) {
    AMIRI("amiri", "امیری (کلاسیک دیوانی)", AmiriFontFamily),
    NOTO_NASKH("naskh", "نسخ عربی (خوانا)", NotoNaskhFontFamily),
    VAZIRMATN("vazirmatn", "وزیرمتن (مدرن)", VazirmatnFontFamily);

    companion object {
        fun fromKey(key: String): PersianFontChoice =
            entries.firstOrNull { it.key == key } ?: AMIRI
    }
}

fun buildHafezTypography(
    poemFont: FontFamily = AmiriFontFamily,
    scale: Float = 1f
): Typography {
    val s = scale.coerceIn(0.85f, 1.35f)
    return Typography(
        displayLarge = TextStyle(
            fontFamily = LalezarFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (34f * s).sp,
            lineHeight = (46f * s).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = poemFont,
            fontWeight = FontWeight.Bold,
            fontSize = (28f * s).sp,
            lineHeight = (40f * s).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = poemFont,
            fontWeight = FontWeight.Bold,
            fontSize = (22f * s).sp,
            lineHeight = (34f * s).sp
        ),
        titleLarge = TextStyle(
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (20f * s).sp,
            lineHeight = (30f * s).sp
        ),
        titleMedium = TextStyle(
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (16f * s).sp,
            lineHeight = (24f * s).sp
        ),
        titleSmall = TextStyle(
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (14f * s).sp,
            lineHeight = (22f * s).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = poemFont,
            fontWeight = FontWeight.Normal,
            fontSize = (18f * s).sp,
            lineHeight = (34f * s).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (14f * s).sp,
            lineHeight = (24f * s).sp
        ),
        bodySmall = TextStyle(
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (12f * s).sp,
            lineHeight = (19f * s).sp
        ),
        labelLarge = TextStyle(
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14f * s).sp,
            lineHeight = (20f * s).sp
        ),
        labelMedium = TextStyle(
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (12f * s).sp,
            lineHeight = (18f * s).sp
        ),
        labelSmall = TextStyle(
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (11f * s).sp,
            lineHeight = (16f * s).sp
        )
    )
}
