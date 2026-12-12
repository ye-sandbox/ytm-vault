@file:Suppress("MatchingDeclarationName")

package dev.yesandbox.ytmvault.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object VaultRadii {
    val Hairline = 2.dp
    val Small = 8.dp
    val Medium = 12.dp
    val Large = 14.dp
    val Sheet = 18.dp
}

val VaultShapes =
    Shapes(
        extraSmall = RoundedCornerShape(VaultRadii.Hairline),
        small = RoundedCornerShape(VaultRadii.Small),
        medium = RoundedCornerShape(VaultRadii.Medium),
        large = RoundedCornerShape(VaultRadii.Large),
        extraLarge = RoundedCornerShape(VaultRadii.Sheet),
    )
