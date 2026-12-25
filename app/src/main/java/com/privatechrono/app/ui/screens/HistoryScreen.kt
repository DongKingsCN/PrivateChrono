package com.privatechrono.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.privatechrono.app.data.AppState
import com.privatechrono.app.data.Session
import com.privatechrono.app.domain.DateUtils
import com.privatechrono.app.domain.SessionLogic
import com.privatechrono.app.domain.formatDuration
import com.privatechrono.app.ui.components.ConfirmDialog
import com.privatechrono.app.ui.components.EmptyState
import com.privatechrono.app.ui.components.ModeBadge
import com.privatechrono.app.ui.components.ScreenHeader
import com.privatechrono.app.ui.components.SoftCard

@Composable
fun HistoryScreen(
    state: AppState,
    onDelete: (sessionId: String) -> Unit,
    onClearAll: () -> Unit,
    showMessage: (String) -> Unit,
) {
    val sessions = remember(state.sessions) {
        state.sessions.sortedByDescending { it.startedAt }
    }
    var pendingDelete by remember { mutableStateOf<Session?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
    ) {
        item(key = "header") {
            ScreenHeader(
                eyebrow = "History",
                title = "每一段，都有迹可循。",
                subtitle = "按时间倒序排列，最多保留最近 200 条记录。",
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "共 ${sessions.size} 条",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { showClearDialog = true },
                    enabled = sessions.isNotEmpty(),
                ) {
                    Text("清空全部")
                }
            }
        }

        if (sessions.isEmpty()) {
            item(key = "empty") {
                SoftCard {
                    EmptyState(
                        icon = Icons.Filled.History,
                        title = "还没有记录",
                        description = "回到首页开始计时，结束后会在这里留下第一条记录。",
                    )
                }
            }
        } else {
            items(
                items = sessions,
                key = { it.id },
            ) { session ->
                SessionHistoryCard(
                    session = session,
                    onDeleteRequest = { pendingDelete = session },
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
        }
    }

    pendingDelete?.let { session ->
        ConfirmDialog(
            title = "删除这条记录？",
            text = "删除后无法恢复。该记录计入的累计时长、段位和统计也会同步变化。",
            confirmLabel = "删除",
            onConfirm = {
                onDelete(session.id)
                pendingDelete = null
                showMessage("已删除这条记录")
            },
            onDismiss = { pendingDelete = null },
        )
    }

    if (showClearDialog) {
        ConfirmDialog(
            title = "清空全部历史记录？",
            text = "这会删除全部时长记录，但不会清除打卡、立约或性别信息。删除后无法恢复。",
            confirmLabel = "清空全部",
            onConfirm = {
                onClearAll()
                showClearDialog = false
                showMessage("已清空全部历史记录")
            },
            onDismiss = { showClearDialog = false },
        )
    }
}

@Composable
private fun SessionHistoryCard(
    session: Session,
    onDeleteRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SoftCard(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ModeBadge(mode = session.mode)
                    Text(
                        text = DateUtils.formatDateTime(session.startedAt),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = formatDuration(session.durationMillis),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            IconButton(onClick = onDeleteRequest) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "删除这条记录",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (SessionLogic.hasSupplement(session)) {
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (session.partner.isNotBlank()) {
                    SupplementLine(label = "对象", value = session.partner)
                }
                if (session.place.isNotBlank()) {
                    SupplementLine(label = "地点", value = session.place)
                }
                if (session.note.isNotBlank()) {
                    SupplementLine(label = "备注", value = session.note)
                }
            }
        }
    }
}

@Composable
private fun SupplementLine(
    label: String,
    value: String,
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(36.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}
