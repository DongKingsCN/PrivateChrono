package com.privatechrono.app.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.privatechrono.app.R
import com.privatechrono.app.data.AppState
import com.privatechrono.app.data.GenderOption
import com.privatechrono.app.data.Profile
import com.privatechrono.app.data.ThemeMode
import com.privatechrono.app.domain.GenderLogic
import com.privatechrono.app.domain.SessionLogic
import com.privatechrono.app.ui.AppViewModel
import com.privatechrono.app.ui.components.APP_REPO_URL
import com.privatechrono.app.ui.components.BulletLine
import com.privatechrono.app.ui.components.ConfirmDialog
import com.privatechrono.app.ui.components.GenderSelector
import com.privatechrono.app.ui.components.GlassDialog
import com.privatechrono.app.ui.components.ModeSelector
import com.privatechrono.app.ui.components.PRISMAL_REPO_URL
import com.privatechrono.app.ui.components.SectionHeading
import com.privatechrono.app.ui.components.SoftCard
import com.privatechrono.app.ui.components.openUrl

@Composable
fun SettingsScreen(
    state: AppState,
    viewModel: AppViewModel,
    showMessage: (String) -> Unit,
) {
    val supplementCount = remember(state.sessions) {
        state.sessions.count { SessionLogic.hasSupplement(it) }
    }
    val context = LocalContext.current
    var showGenderEditor by remember { mutableStateOf(false) }
    var showClearGenderDialog by remember { mutableStateOf(false) }
    var showClearSupplementsDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        // The left-most GitHub icon opens the PrismalAGSL component repository.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { openUrl(context, PRISMAL_REPO_URL) },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_github),
                    contentDescription = "GitHub：PrismalAGSL 开源组件仓库",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
            ) {
                Text(
                    text = "SETTINGS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.6.sp,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "设置",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "调整记录模式、外观与隐私。所有改变只发生在这台设备上。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(18.dp))

        SoftCard {
            SectionHeading(
                title = "开源与项目",
                subtitle = "左侧 GitHub 图标打开 PrismalAGSL 组件仓库；本应用仓库地址也在下方。",
            )
            Spacer(Modifier.height(12.dp))
            RepoLinkRow(
                title = "PrismalAGSL · 液态玻璃组件",
                url = "github.com/styropyr0/PrismalAGSL",
                onClick = { openUrl(context, PRISMAL_REPO_URL) },
            )
            Spacer(Modifier.height(8.dp))
            RepoLinkRow(
                title = "时隙 · 本应用仓库",
                url = "github.com/DongKingsCN/PrivateChrono",
                onClick = { openUrl(context, APP_REPO_URL) },
            )
        }

        Spacer(Modifier.height(16.dp))
        SoftCard {
            SectionHeading(
                title = "外观",
                subtitle = "手动切换浅色或深色主题，重启后保持；所有页面、弹窗和玻璃效果同步适配。",
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.themeMode == mode,
                        onClick = {
                            viewModel.setThemeMode(mode)
                            showMessage(if (mode == ThemeMode.DARK) "已切换为深色主题" else "已切换为浅色主题")
                        },
                        label = {
                            Text(if (mode == ThemeMode.DARK) "深色主题" else "浅色主题")
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        SoftCard {
            SectionHeading(
                title = "记录模式",
                subtitle = "只显示当前性别可用的模式；切换只影响当前计时或下一笔记录，不会改写历史。",
            )
            Spacer(Modifier.height(14.dp))
            ModeSelector(
                selected = state.currentMode,
                onSelect = { mode ->
                    viewModel.setMode(mode)
                    showMessage("已切换到${mode.label}")
                },
                modes = GenderLogic.availableModes(state.profile.genderGroup),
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
                title = "性别",
                subtitle = "决定可选记录模式；不参与时长、段位、日历或任何统计计算。",
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (state.profile.gender == GenderOption.OTHER.label) {
                        "其他 · ${state.profile.displayGender}"
                    } else {
                        state.profile.displayGender.ifBlank { "尚未填写" }
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { showGenderEditor = true }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_edit),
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
                    painter = painterResource(R.drawable.ic_delete),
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
                BulletLine("计时期间使用前台服务显示通知栏 chronometer；停止计时即关闭通知，不进行任何网络通信。")
                BulletLine("停止行为记录的每日提醒由 WorkManager 在本机调度；仅在 Android 13+ 申请 POST_NOTIFICATIONS。")
                BulletLine("卸载应用或清除应用数据会永久删除全部记录。")
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            text = "时隙 1.2 · 本地优先",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    }

    if (showGenderEditor) {
        var draftLabel by remember(state.profile.gender) {
            mutableStateOf(state.profile.gender.takeIf { it.isNotBlank() })
        }
        var draftCustom by remember(state.profile.customGender) {
            mutableStateOf(state.profile.customGender)
        }
        val draftProfile = GenderLogic.fromSelection(draftLabel, draftCustom)

        GlassDialog(onDismissRequest = { showGenderEditor = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "编辑性别",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "不能跳过。选择“其他”时必须填写自定义描述（最多 30 字）。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                GenderSelector(
                    selectedLabel = draftLabel,
                    customText = draftCustom,
                    onSelect = { draftLabel = it },
                    onCustomTextChange = { draftCustom = it },
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { showGenderEditor = false }) {
                        Text("取消")
                    }
                    TextButton(
                        onClick = {
                            val profile: Profile = draftProfile ?: return@TextButton
                            val wasModeAllowed = state.currentMode in
                                GenderLogic.availableModes(state.profile.genderGroup)
                            val isModeAllowed = state.currentMode in
                                GenderLogic.availableModes(profile.genderGroup)
                            viewModel.updateGender(profile)
                            showGenderEditor = false
                            showMessage(
                                if (wasModeAllowed && !isModeAllowed) {
                                    "性别已更新，当前模式已切换为仅记录时长"
                                } else {
                                    "性别已更新"
                                },
                            )
                        },
                        enabled = draftProfile != null,
                    ) {
                        Text("保存", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showClearGenderDialog) {
        ConfirmDialog(
            title = "清除性别信息？",
            text = "清除后将立即要求重新选择性别，无法跳过。历史记录、打卡、停止行为记录数据和主题设置都不会删除。",
            confirmLabel = "清除",
            onConfirm = {
                showClearGenderDialog = false
                viewModel.clearGender()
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

@Composable
private fun RepoLinkRow(
    title: String,
    url: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_github),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.size(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = url,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}
