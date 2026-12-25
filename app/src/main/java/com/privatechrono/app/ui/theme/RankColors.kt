package com.privatechrono.app.ui.theme

import androidx.compose.ui.graphics.Color
import com.privatechrono.app.domain.RankTier

fun rankTierColor(tier: RankTier): Color = when (tier) {
    RankTier.BRONZE -> Color(0xFFA97142)
    RankTier.SILVER -> Color(0xFF737D8C)
    RankTier.GOLD -> Color(0xFFB8860B)
    RankTier.PLATINUM -> Color(0xFF547F95)
    RankTier.DIAMOND -> Color(0xFF4F63BF)
    RankTier.MASTER -> Color(0xFF8551BD)
    RankTier.GRANDMASTER -> Color(0xFFC24545)
}
