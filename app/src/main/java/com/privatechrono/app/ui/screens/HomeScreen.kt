@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.privatechrono.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.privatechrono.app.data.AppState
import com.privatechrono.app.data.RecordMode
import com.privatechrono.app.domain.DateUtils
import com.privatechrono.app.domain.calculateRankProgress
import com.privatechrono.app.domain.formatTimer
import com.privatechrono.app.ui.components.ModeBadge
import com.privatechrono.app.ui.components.ModeSelector
import com.privatechrono.app.ui.components.ScreenHeader
import com.privatechrono.app.ui.components.SectionHeading
import com.privatechrono.app.ui.components.SoftCard
import com.privatechrono.app.ui.theme.rankTierColor
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    state: AppState,
    onModeSelected: (RecordMode) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
) {
    val active = state.activeStart
    val isRunning = active != null
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(active?.startedAt) {
        if (active != null) {
            while (true) {
                now = System.currentTimeMillis()
                delay(250L)
            }
        }
    }

    val elapsed = if (active == null) 0L else (now - active.startedAt).coerceAtLeast(0L)
    val rankProgress = calculateRankProgress(state.sessions.sumOf { it.durationMillis })
    val rankColor = rankTierColor(rankProgress.tier)
    val heroGradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            Color(0xFF5B2A4A),
            MaterialTheme.colorScheme.secondary,
        ),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        ScreenHeader(
            eyebrow = "Private Chrono",
            title = "今天，慢一点。",
            subtitle = "选择一个记录模式，开始一段只属于你的时间。",
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(heroGradient),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 58.dp, y = (-62).dp)
                    .size(190.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.07f)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-64).dp, y = 56.dp)
                    .size(170.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.045f)),
            )

            Column(modifier = Modifier.padding(24.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isRunning) Color(0xFF9DF3C2) else Color.White.copy(alpha = 0.55f)),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = if (isRunning) "正在记录" else "准备好开始",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.92f),
                    )
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.15f))
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = state.currentMode.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Spacer(Modifier.height(26.dp))
                Text(
                    text = formatTimer(elapsed),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 46.sp,
                        lineHeight = 52.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = 1.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White,
                    maxLines = 1,
                    textAlign = TextAlign.Start,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (active != null) {
                        "开始于 ${DateUtils.formatDateTime(active.startedAt)}"
                    } else {
                        "每一秒，都只记录在你自己的设备上。"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.74f),
                )

                Spacer(Modifier.height(22.dp))
                Button(
                    onClick = { if (isRunning) onStop() else onStart() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp),
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.size(9.dp))
                    Text(
                        text = if (isRunning) "停止并保存" else "开始计时",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (isRunning) {
                    Spacer(Modifier.height(9.dp))
                    Text(
                        text = "不足 1 秒结束时不会保存本次记录",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.66f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        SoftCard(contentPadding = PaddingValues(20.dp)) {
            SectionHeading(
                title = "记录模式",
                subtitle = "可随时切换；不会改写任何历史记录。",
            )
            Spacer(Modifier.height(14.dp))
            ModeSelector(
                selected = state.currentMode,
                onSelect = onModeSelected,
            )
            if (isRunning) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "计时进行中，切换模式会同步到本次计时。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        SoftCard(contentPadding = PaddingValues(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(rankColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = rankColor,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.size(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "当前段位 · ${rankProgress.tier.label}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "累计 ${rankProgress.totalMinutes} 分钟",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (rankProgress.nextTier != null) {
                    Text(
                        text = "距${rankProgress.nextTier.label}\n${rankProgress.minutesToNext} 分钟",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                    )
                } else {
                    Text(
                        text = "已到最高段位",
                        style = MaterialTheme.typography.labelSmall,
                        color = rankColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { rankProgress.fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50)),
                color = rankColor,
                trackColor = rankColor.copy(alpha = 0.14f),
            )
        }

        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.size(6.dp))
            Text(
                text = "本地存储 · 不联网 · 无分析 SDK",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
