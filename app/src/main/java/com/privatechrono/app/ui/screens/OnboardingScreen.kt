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
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.privatechrono.app.R
import com.privatechrono.app.data.Profile
import com.privatechrono.app.domain.GenderLogic
import com.privatechrono.app.ui.components.BulletLine
import com.privatechrono.app.ui.components.GenderSelector
import com.privatechrono.app.ui.components.SoftCard

@Composable
fun OnboardingScreen(
    onAccept: (Profile) -> Unit,
) {
    var agreed by rememberSaveable { mutableStateOf(false) }
    var selectedGender by rememberSaveable { mutableStateOf<String?>(null) }
    var customGender by rememberSaveable { mutableStateOf("") }
    val genderProfile = GenderLogic.fromSelection(selectedGender, customGender)
    val canContinue = agreed && genderProfile != null

    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = Color.Transparent,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f),
                tonalElevation = 0.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    if (!canContinue) {
                        Text(
                            text = if (genderProfile == null) "请选择性别，并勾选同意后才能开始" else "请勾选同意后才能开始",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    Button(
                        onClick = {
                            val profile = GenderLogic.fromSelection(selectedGender, customGender)
                                ?: return@Button
                            onAccept(profile)
                        },
                        enabled = canContinue,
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
                    painter = painterResource(R.drawable.ic_lock),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "TIME SLOT",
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
                text = "时隙是一个只属于你的本地私密时长记录工具。开始前，请确认下面的边界、隐私与性别信息。",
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
                BulletLine("通知栏计时和停止行为记录提醒都只在本机生成和展示，不发送任何网络请求。")
            }

            Spacer(Modifier.height(14.dp))
            SoftCard {
                Text(
                    text = "你的性别（必选）",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "性别只决定首页可以选择的记录模式，不参与时长、段位、日历或任何统计计算。首次启动不能跳过；之后可在设置中修改。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                GenderSelector(
                    selectedLabel = selectedGender,
                    customText = customGender,
                    onSelect = { selectedGender = it },
                    onCustomTextChange = { customGender = it },
                )
                if (selectedGender == null) {
                    Text(
                        text = "请选择一项",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else if (genderProfile == null) {
                    Text(
                        text = "选择“其他”时，请填写自定义描述（最多 30 字）",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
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
