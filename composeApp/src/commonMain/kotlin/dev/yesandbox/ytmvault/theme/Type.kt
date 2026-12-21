package dev.yesandbox.ytmvault.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.jetbrains_mono
import ytm_vault.composeapp.generated.resources.plus_jakarta_sans

@Composable
fun vaultSansFontFamily(): FontFamily =
    FontFamily(
        Font(Res.font.plus_jakarta_sans, FontWeight.Normal),
        Font(Res.font.plus_jakarta_sans, FontWeight.Medium),
        Font(Res.font.plus_jakarta_sans, FontWeight.SemiBold),
        Font(Res.font.plus_jakarta_sans, FontWeight.Bold),
    )

@Composable
fun vaultMonoFontFamily(): FontFamily =
    FontFamily(
        Font(Res.font.jetbrains_mono, FontWeight.Normal),
        Font(Res.font.jetbrains_mono, FontWeight.Medium),
        Font(Res.font.jetbrains_mono, FontWeight.SemiBold),
    )

@Composable
fun rememberVaultTypography(): Typography {
    val sans = vaultSansFontFamily()
    val mono = vaultMonoFontFamily()
    return Typography(
        displaySmall =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                lineHeight = 36.sp,
                letterSpacing = (-0.5).sp,
            ),
        headlineMedium =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                letterSpacing = (-0.35).sp,
            ),
        headlineSmall =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 21.sp,
                lineHeight = 27.sp,
                letterSpacing = (-0.25).sp,
            ),
        titleLarge =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                lineHeight = 24.sp,
                letterSpacing = (-0.15).sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                letterSpacing = (-0.05).sp,
            ),
        titleSmall =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Medium,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                fontFeatureSettings = "tnum",
            ),
        bodyLarge =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                lineHeight = 22.sp,
            ),
        bodyMedium =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
            ),
        bodySmall =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                fontFeatureSettings = "tnum",
            ),
        labelLarge =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontFeatureSettings = "tnum",
            ),
        labelMedium =
            TextStyle(
                fontFamily = mono,
                fontWeight = FontWeight.Medium,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                letterSpacing = 0.15.sp,
                fontFeatureSettings = "tnum",
            ),
        labelSmall =
            TextStyle(
                fontFamily = mono,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                letterSpacing = 0.25.sp,
                fontFeatureSettings = "tnum",
            ),
    )
}

@Composable
fun vaultMetricNumberStyle(): TextStyle =
    TextStyle(
        fontFamily = vaultMonoFontFamily(),
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum",
    )

@Composable
fun vaultMetricNumberStyle(
    sizeSp: Float,
    weight: FontWeight = FontWeight.Medium,
): TextStyle =
    TextStyle(
        fontFamily = vaultMonoFontFamily(),
        fontWeight = weight,
        fontSize = sizeSp.sp,
        lineHeight = (sizeSp + 4f).sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    )
