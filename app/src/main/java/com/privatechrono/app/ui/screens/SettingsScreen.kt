package com.privatechrono.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.privatechrono.app.domain.SessionLogic
import com.privatechrono.app.ui.AppViewModel
import com.privatechrono.app.ui.components.BulletLine
import com.privatechrono.app.ui.components.ConfirmDialog
import com.privatechrono.app.ui.components.GenderEditor
import com.privatechrono.app.ui.components.ModeSelector
import com.privatechrono.app.ui.components.ScreenHeader
import com.privatechrono.app.ui.components.SectionHeading
import com.privatechrono.app.ui.components.SoftCard

@Composable
fun SettingsScreen(
    state: AppState,
    viewModel: AppViewModel,
    showMessage: (String) -> Unit,
) {
    val supplementCount = remember(state.sessions) {
        state.sessions.count { SessionLogic.hasSupplement(it) }
    }
    var showGenderEditor by remember { mutableStateOf(false) }
    var showClearGenderDialog by remember { mutableStateOf(false) }
    var showClearSupplementsDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        ScreenHeader(
            eyebrow = "Settings",
            title = "把边界，握在自己手里。",
            subtitle = "管理记录模式、个人资料与补充信息。所有改变只发生在这台设备上。",
        )

        SoftCard {
            SectionHeading(
                title = "记录模式",
                subtitle = "切换只影响当前计时或下一笔记录，不会改写历史。",
            )
            Spacer(Modifier.height(14.dp))
            ModeSelector(
                selected = state.currentMode,
                onSelect = { mode ->
                    viewModel.setMode(mode)
                    showMessage("已切换到${mode.label}")
                },
            )
            if (state.activeStart != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "当前有计时进行中，新的模式会同步到本次计时。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        SoftCard {
            SectionHeading(
                title = "性别自我描述",
                subtitle = "可选、可自定义、可跳过、可清除；不参与任何计算。",
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (state.profile.hasGender) state.profile.gender else "尚未填写",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (state.profile.hasGender) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { showGenderEditor = true }) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.size(4.dp))
                    Text("编辑")
                }
            }
            if (state.profile.hasGender) {
                TextButton(
                    onClick = { showClearGenderDialog = true },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text("清除性别信息")
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        SoftCard {
            SectionHeading(
                title = "补充信息",
                subtitle = "对象、地点和备注只用于你自己的回忆。",
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (supplementCount == 0) {
                    "当前没有记录包含补充信息。"
                } else {
                    "当前有 $supplementCount 条记录包含补充信息。清除后只删除这些字段；时长、模式、统计、段位和日历记录全部保留。"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = { showClearSupplementsDialog = true },
                enabled = supplementCount > 0,
                shape = MaterialTheme.shapes.small,
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteSweep,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.size(6.dp))
                Text("清除全部补充信息")
            }
        }

        Spacer(Modifier.height(16.dp))
        SoftCard {
            SectionHeading(
                title = "隐私与权限",
                subtitle = "不联网，不分析，不备份。",
            )
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BulletLine("所有记录仅保存在本机的 SharedPreferences 中，使用 org.json 编码。")
                BulletLine("Manifest 未声明 INTERNET 权限，也没有接入任何分析或广告 SDK。")
                BulletLine("allowBackup=false，并额外排除了云备份与设备迁移。")
                BulletLine("MainActivity 启用 FLAG_SECURE，系统会阻止截屏和录屏。")
                BulletLine("每日提醒由 WorkManager 在本机调度，仅在 Android 13+ 申请 POST_NOTIFICATIONS 权限。")
                BulletLine("卸载应用或清除应用数据会永久删除全部记录。")
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            text = "私享时光 1.0.0 · 本地优先",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    }

    if (showGenderEditor) {
        var draft by remember { mutableStateOf(state.profile.gender) }
        AlertDialog(
            onDismissRequest = { showGenderEditor = false },
            title = { Text("编辑性别自我描述") },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(top = 4.dp),
                ) {
                    Text(
                        text = "可以写任何你想用来描述自己的词，也可以留空跳过。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    GenderEditor(
                        value = draft,
                        onValueChange = { draft = it },
                    )
                    TextButton(onClick = { draft = "" }) {
                        Text("暂不填写")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateGender(draft.trim())
                        showGenderEditor = false
                        showMessage(if (draft.isBlank()) "已清除性别信息" else "已保存性别描述")
                    },
                ) {
                    Text("保存", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showGenderEditor = false }) {
                    Text("取消")
                }
            },
        )
    }

    if (showClearGenderDialog) {
        ConfirmDialog(
            title = "清除性别信息？",
            text = "性别自我描述将从本机删除。它不参与任何计算，所以统计、段位、日历和立约都不会变化。",
            confirmLabel = "清除",
            onConfirm = {
                viewModel.clearGender()
                showClearGenderDialog = false
                showMessage("已清除性别信息")
            },
            onDismiss = { showClearGenderDialog = false },
        )
    }

    if (showClearSupplementsDialog) {
        ConfirmDialog(
            title = "清除全部补充信息？",
            text = "将删除所有记录的“对象”“地点”“备注”字段。时长、模式、统计、段位和日历记录保持不变，操作不可撤销。",
            confirmLabel = "清除补充信息",
            onConfirm = {
                val cleared = viewModel.clearSupplementFields()
                showClearSupplementsDialog = false
                showMessage("已清除 $cleared 条记录的补充信息")
            },
            onDismiss = { showClearSupplementsDialog = false },
        )
    }
}
