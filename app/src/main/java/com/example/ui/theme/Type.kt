package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val InterFontFamily = FontFamily(
  Font(R.font.inter, FontWeight.Normal),
  Font(R.font.inter, FontWeight.Medium),
  Font(R.font.inter, FontWeight.SemiBold),
  Font(R.font.inter, FontWeight.Bold),
  Font(R.font.inter, FontWeight.ExtraBold),
)

val NotoSansKhmerFontFamily = FontFamily(
  Font(R.font.noto_sans_khmer, FontWeight.Normal),
  Font(R.font.noto_sans_khmer, FontWeight.Medium),
  Font(R.font.noto_sans_khmer, FontWeight.SemiBold),
  Font(R.font.noto_sans_khmer, FontWeight.Bold),
  Font(R.font.noto_sans_khmer, FontWeight.ExtraBold),
)

fun buildQrTypography(isKhmer: Boolean): Typography {
  val family = if (isKhmer) NotoSansKhmerFontFamily else InterFontFamily
  val lineMultiplier = if (isKhmer) 1.6f else 1.35f
  return Typography(
    displaySmall = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 30.sp,
      lineHeight = (30 * lineMultiplier).sp,
      letterSpacing = (-0.9).sp,
    ),
    headlineSmall = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 20.sp,
      lineHeight = (20 * lineMultiplier).sp,
      letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Bold,
      fontSize = 17.sp,
      lineHeight = (17 * lineMultiplier).sp,
    ),
    titleMedium = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.SemiBold,
      fontSize = 15.sp,
      lineHeight = (15 * lineMultiplier).sp,
    ),
    bodyLarge = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Medium,
      fontSize = 15.sp,
      lineHeight = (15 * lineMultiplier).sp,
    ),
    bodyMedium = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Normal,
      fontSize = 14.sp,
      lineHeight = (14 * lineMultiplier).sp,
    ),
    labelLarge = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.SemiBold,
      fontSize = 13.5.sp,
      lineHeight = (13.5f * lineMultiplier).sp,
    ),
    labelMedium = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Medium,
      fontSize = 12.5.sp,
      lineHeight = (12.5f * lineMultiplier).sp,
    ),
    bodySmall = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Normal,
      fontSize = 12.sp,
      lineHeight = (12 * lineMultiplier).sp,
    ),
  )
}
