package com.privatechrono.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.privatechrono.app.domain.RankProgress
import com.privatechrono.app.domain.RankTier
import com.privatechrono.app.domain.minutesNeededForTier
import com.privatechrono.app.ui.theme.rankTierColor

/**
 * Full rank ladder. Rows above the current tier show the remaining minutes, while
 * reached tiers are marked as achieved; the current tier is highlighted.
 */
@Composable
fun RankOverviewDialog(
    rankProgress: RankProgress,
    onDismiss: () -> Unit,
) {
    GlassDialog(onDismissRequest = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "段位一览",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "累计 ${rankProgress.totalMinutes} 分钟 · 当前 ${rankProgress.tier.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onDismiss) {
                Text("关闭")
            }
        }
        Spacer(Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 430.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RankTier.entries.forEach { tier ->
                val current = tier == rankProgress.tier
                val reached = rankProgress.totalMinutes >= tier.minMinutes
                val needed = minutesNeededForTier(rankProgress.totalMinutes, tier)
                val shape = RoundedCornerShape(18.dp)
                val background = if (current) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.58f)
                }
                val border = if (current) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                }
                val status = when {
                    current -> "当前段位"
                    reached -> "已达成"
                    else -> "还差 $needed 分钟"
                }
                val statusColor = when {
                    current -> MaterialTheme.colorScheme.primary
                    reached -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(background)
                        .border(1.dp, border, shape)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tier.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (current) rankTierColor(tier) else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (current) FontWeight.SemiBold else FontWeight.Medium,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "累计 ${tier.requirementLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "累计时长只来自已保存的记录，不受性别、模式和补充字段影响。累计达到 600 分钟即为最高段位「老司机」。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
