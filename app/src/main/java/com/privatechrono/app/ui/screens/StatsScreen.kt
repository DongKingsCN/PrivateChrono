@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.privatechrono.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.privatechrono.app.R
import com.privatechrono.app.data.AppState
import com.privatechrono.app.data.RecordMode
import com.privatechrono.app.data.Session
import com.privatechrono.app.domain.DateUtils
import com.privatechrono.app.domain.SessionLogic
import com.privatechrono.app.domain.calculateRankProgress
import com.privatechrono.app.domain.formatCompactDuration
import com.privatechrono.app.domain.formatDuration
import com.privatechrono.app.ui.components.EmptyState
import com.privatechrono.app.ui.components.GlassPanel
import com.privatechrono.app.ui.components.RankOverviewDialog
import com.privatechrono.app.ui.components.ScreenHeader
import com.privatechrono.app.ui.components.SectionHeading
import com.privatechrono.app.ui.components.SoftCard
import com.privatechrono.app.ui.theme.rankTierColor

@Composable
fun StatsScreen(state: AppState) {
    var filterKey by rememberSaveable { mutableStateOf("ALL") }
    val filter = RecordMode.entries.firstOrNull { it.storageValue == filterKey }
    val stats = remember(state.sessions, filterKey) {
        SessionLogic.calculateStats(state.sessions, filter)
    }
    val bars = remember(state.sessions, filterKey) {
        SessionLogic.lastSevenChronological(state.sessions, filter)
    }
    val rankProgress = remember(state.sessions) {
        calculateRankProgress(state.sessions.sumOf { it.durationMillis })
    }
    val rankColor = rankTierColor(rankProgress.tier)
    var showRankDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        ScreenHeader(
            eyebrow = "Insights",
            title = "看见累积的力量。",
            subtitle = "统计全部保存在本机的记录；模式筛选不会改变历史数据。",
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = filter == null,
                onClick = { filterKey = "ALL" },
                label = { Text("全部") },
            )
            RecordMode.entries.forEach { mode ->
                FilterChip(
                    selected = filter == mode,
                    onClick = { filterKey = mode.storageValue },
                    label = { Text(mode.label) },
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        SoftCard {
            Text(
                text = "总次数与平均时长",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${stats.count} 次",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "总次数",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(18.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatDuration(stats.averageMillis),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "平均时长",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "总时长",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = formatDuration(stats.totalMillis),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Spacer(Modifier.height(16.dp))
        GlassPanel(
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(20.dp),
            onClick = { showRankDialog = true },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(rankColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_star),
                        contentDescription = null,
                        tint = rankColor,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "本地段位（全部模式累计）",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = rankProgress.tier.label,
                        style = MaterialTheme.typography.headlineMedium,
                        color = rankColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "累计 ${rankProgress.totalMinutes} 分钟",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = { rankProgress.fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50)),
                color = rankColor,
                trackColor = rankColor.copy(alpha = 0.14f),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (rankProgress.nextTier != null) {
                    "距离${rankProgress.nextTier.label}还需 ${rankProgress.minutesToNext} 分钟。继续记录，慢慢累积。"
                } else {
                    "你已经到达最高段位。继续按照自己的节奏记录吧。"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "点击查看完整段位列表",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Spacer(Modifier.height(16.dp))
        SoftCard {
            SectionHeading(
                title = "最近 7 条",
                subtitle = "${filter?.label ?: "全部模式"} · 迷你柱状图",
            )
            Spacer(Modifier.height(16.dp))
            if (bars.isEmpty()) {
                EmptyState(
                    iconRes = R.drawable.ic_bar_chart,
                    title = "暂时没有可画的柱子",
                    description = "结束一次计时后，这里会显示最近 7 条记录的长度对比。",
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                MiniBarChart(bars = bars)
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showRankDialog) {
        RankOverviewDialog(
            rankProgress = rankProgress,
            onDismiss = { showRankDialog = false },
        )
    }
}

@Composable
private fun MiniBarChart(bars: List<Session>) {
    val maxDuration = bars.maxOf { it.durationMillis }.coerceAtLeast(1L)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            bars.forEach { session ->
                val fraction = (session.durationMillis.toFloat() / maxDuration.toFloat())
                    .coerceIn(0.05f, 1f)
                val barColor = when (session.mode) {
                    RecordMode.A -> MaterialTheme.colorScheme.primary
                    RecordMode.B -> MaterialTheme.colorScheme.secondary
                    RecordMode.DURATION_ONLY -> MaterialTheme.colorScheme.tertiary
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Text(
                        text = formatCompactDuration(session.durationMillis),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Spacer(Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height((86f * fraction).dp)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 10.dp,
                                    topEnd = 10.dp,
                                    bottomStart = 4.dp,
                                    bottomEnd = 4.dp,
                                ),
                            )
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        barColor,
                                        barColor.copy(alpha = 0.58f),
                                    ),
                                ),
                            ),
                    )
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            bars.forEach { session ->
                Text(
                    text = DateUtils.formatShortDate(session.startedAt),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
