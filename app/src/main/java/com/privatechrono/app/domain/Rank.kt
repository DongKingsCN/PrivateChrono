package com.privatechrono.app.domain

enum class RankTier(
    val label: String,
    val minMinutes: Long,
) {
    BRONZE("青铜", 0),
    SILVER("白银", 60),
    GOLD("黄金", 180),
    PLATINUM("铂金", 360),
    DIAMOND("钻石", 720),
    MASTER("大师", 1_440),
    GRANDMASTER("宗师", 2_880),
    ;

    companion object {
        fun forTotalMinutes(totalMinutes: Long): RankTier =
            entries.last { totalMinutes >= it.minMinutes }
    }
}

data class RankProgress(
    val tier: RankTier,
    val totalMinutes: Long,
    val nextTier: RankTier?,
    val minutesToNext: Long?,
    val fraction: Float,
)

fun calculateRankProgress(totalMillis: Long): RankProgress {
    val totalMinutes = totalMillis.coerceAtLeast(0L) / 60_000L
    val tier = RankTier.forTotalMinutes(totalMinutes)
    val nextTier = RankTier.entries.firstOrNull { it.minMinutes > totalMinutes }
    val minutesToNext = nextTier?.let { it.minMinutes - totalMinutes }
    val fraction = if (nextTier == null) {
        1f
    } else {
        val span = (nextTier.minMinutes - tier.minMinutes).toFloat()
        ((totalMinutes - tier.minMinutes).toFloat() / span).coerceIn(0f, 1f)
    }
    return RankProgress(
        tier = tier,
        totalMinutes = totalMinutes,
        nextTier = nextTier,
        minutesToNext = minutesToNext,
        fraction = fraction,
    )
}
