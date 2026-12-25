package com.privatechrono.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.privatechrono.app.domain.RankTier

private fun lightRankColor(tier: RankTier): Color = when (tier) {
    RankTier.BRONZE -> Color(0xFFA97142)
    RankTier.NOVICE -> Color(0xFF5C8A78)
    RankTier.PROFICIENT -> Color(0xFFB07A2A)
    RankTier.SKILLED -> Color(0xFF547F95)
    RankTier.DOUZONG -> Color(0xFF8551BD)
    RankTier.VETERAN -> Color(0xFFC24545)
}

private fun darkRankColor(tier: RankTier): Color = when (tier) {
    RankTier.BRONZE -> Color(0xFFD5A16B)
    RankTier.NOVICE -> Color(0xFF8DC4AF)
    RankTier.PROFICIENT -> Color(0xFFE2B56B)
    RankTier.SKILLED -> Color(0xFF8AB6CB)
    RankTier.DOUZONG -> Color(0xFFC39BE8)
    RankTier.VETERAN -> Color(0xFFF08D8D)
}

@Composable
fun rankTierColor(tier: RankTier): Color =
    if (MaterialTheme.colorScheme.background.luminanceIsDark()) darkRankColor(tier) else lightRankColor(tier)

private fun Color.luminanceIsDark(): Boolean {
    val r = red
    val g = green
    val b = blue
    return (0.299f * r + 0.587f * g + 0.114f * b) < 0.4f
}
