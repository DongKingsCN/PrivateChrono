package com.privatechrono.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.privatechrono.app.data.Profile
import com.privatechrono.app.domain.GenderLogic
import com.privatechrono.app.ui.components.GenderSelector
import com.privatechrono.app.ui.components.GlassPanel

/**
 * Shown only for upgrades from a v1.0 profile that skipped gender, or after the user
 * clears gender in Settings. It never offers a skip path and does not reset any data.
 */
@Composable
fun RequiredGenderScreen(
    onSubmit: (Profile) -> Unit,
) {
    var selectedGender by rememberSaveable { mutableStateOf<String?>(null) }
    var customGender by rememberSaveable { mutableStateOf("") }
    val profile = GenderLogic.fromSelection(selectedGender, customGender)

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
                    if (profile == null) {
                        Text(
                            text = if (selectedGender == "其他") {
                                "请填写自定义描述（最多 30 字）"
                            } else {
                                "请选择性别后继续"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    Button(
                        onClick = { profile?.let(onSubmit) },
                        enabled = profile != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Text(text = "继续", style = MaterialTheme.typography.titleMedium)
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
            Spacer(Modifier.height(28.dp))
            Text(
                text = "TIME SLOT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "还差一步，\n选择你的性别。",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "旧版中你可能跳过了性别，或刚刚清除了性别信息。v1.2 需要先选择性别，才能确定首页可用的记录模式。原有记录、打卡、主题和补充信息都已保留。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
            GlassPanel(cornerRadius = 28.dp) {
                Text(
                    text = "你的性别（必选）",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "只用于决定可选记录模式，不参与任何统计计算。不能跳过，之后可在设置中修改。",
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
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}
