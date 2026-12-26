package com.caduco.music.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.caduco.music.R

val Titulo = FontFamily(Font(R.font.titulo, FontWeight.Bold))
val Texto = FontFamily(
    Font(R.font.texto, FontWeight.Normal),
    Font(R.font.texto_forte, FontWeight.SemiBold)
)

val Typography = Typography(
    headlineLarge = TextStyle(
        fontFamily = Titulo,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        color = TextPrimary
    ),
    headlineMedium = TextStyle(
        fontFamily = Titulo,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        color = TextPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = Texto,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        color = TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = Texto,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        color = TextPrimary
    ),
    bodyLarge = TextStyle(
        fontFamily = Texto,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        color = TextSecondary
    ),
    bodyMedium = TextStyle(
        fontFamily = Texto,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        color = TextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = Texto,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        color = TextTertiary
    )
)
