package com.privatechrono.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.privatechrono.app.ui.components.BulletLine
import com.privatechrono.app.ui.components.GenderEditor
import com.privatechrono.app.ui.components.SoftCard

@Composable
fun OnboardingScreen(
    onAccept: (gender: String) -> Unit,
) {
    var agreed by rememberSaveable { mutableStateOf(false) }
    var gender by rememberSaveable { mutableStateOf("") }
    var skipped by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 0.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    if (!agreed) {
                        Text(
                            text = "请先勾选同意，才能开始使用",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    Button(
                        onClick = { onAccept(if (skipped) "" else gender.trim()) },
                        enabled = agreed,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Text(
                            text = "同意并开始",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(22.dp))

            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "PRIVATE CHRONO",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "先约定边界，\n再开始记录",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "一个只属于你的本地私密时长记录工具。开始前，请先确认以下边界与隐私说明。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(22.dp))
            SoftCard {
                Text(
                    text = "成年人使用边界",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "请确认你已理解并接受",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                BulletLine("仅限 18 周岁及以上成年人使用。")
                Spacer(Modifier.height(10.dp))
                BulletLine("只记录双方知情、自愿、合法的私人活动，不记录、不传播任何违法或未经同意的内容。")
                Spacer(Modifier.height(10.dp))
                BulletLine("本应用不是医疗、避孕或健康建议工具；如有健康疑问，请咨询专业人士。")
                Spacer(Modifier.height(10.dp))
                BulletLine("尊重彼此意愿：任何时候都可以说不，并立即停止。")
            }

            Spacer(Modifier.height(14.dp))
            SoftCard {
                Text(
                    text = "隐私说明",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "只留在你的手机里",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                BulletLine("全部数据只保存在本机，不申请 INTERNET 权限，不接入分析或广告 SDK。")
                Spacer(Modifier.height(10.dp))
                BulletLine("系统备份与设备迁移已关闭；界面启用 FLAG_SECURE，禁止截屏和录屏。")
                Spacer(Modifier.height(10.dp))
                BulletLine("卸载应用或清除应用数据会永久删除全部记录，无法恢复。")
                Spacer(Modifier.height(10.dp))
                BulletLine("立约提醒只在本机生成和展示，不发送任何网络请求。")
            }

            Spacer(Modifier.height(14.dp))
            SoftCard {
                Text(
                    text = "关于你（可选）",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "性别自我描述仅用于表达你自己，不参与时长、段位、日历或任何统计计算。你可以自定义、跳过、之后再填写或清除。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                GenderEditor(
                    value = gender,
                    onValueChange = { newValue ->
                        gender = newValue
                        skipped = false
                    },
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "不想填写？可以直接跳过。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            gender = ""
                            skipped = true
                        },
                    ) {
                        Text("暂不填写")
                    }
                }
                if (skipped) {
                    Text(
                        text = "已选择跳过。你之后可以在“设置”中补充或清除。",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Checkbox(
                    checked = agreed,
                    onCheckedChange = { agreed = it },
                    modifier = Modifier.padding(top = 1.dp),
                )
                Text(
                    text = "我已年满 18 周岁，并已阅读、理解并同意上述使用边界与隐私说明。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 11.dp),
                )
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}
