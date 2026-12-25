package com.privatechrono.app.domain

/**
 * v1.2 rank ladder.
 *
 * The spec lists both "600 分钟 -> 斗宗强者" and "600 分钟以上 -> 老司机",
 * followed by the explicit note that 600 minutes reaches 老司机. 老司机 therefore
 * wins at 600 minutes and above. The 斗宗强者 entry is kept in the ladder as the
 * 600-minute milestone name; the current tier at that same boundary is 老司机.
 */
enum class RankTier(
    val label: String,
    val minMinutes: Long,
    val requirementLabel: String,
) {
    BRONZE("青铜选手", 0, "0 分钟"),
    NOVICE("初出茅庐", 10, "10 分钟"),
    PROFICIENT("炉火纯青", 60, "60 分钟"),
    SKILLED("熟练选手", 300, "300 分钟"),
    DOUZONG("斗宗强者", 600, "600 分钟"),
    VETERAN("老司机", 600, "600 分钟以上"),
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

/** Minutes still needed to reach every rung, including the current one (0). */
fun minutesNeededForTier(totalMinutes: Long, tier: RankTier): Long =
    (tier.minMinutes - totalMinutes).coerceAtLeast(0L)
