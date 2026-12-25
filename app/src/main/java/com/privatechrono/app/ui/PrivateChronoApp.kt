package com.privatechrono.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.privatechrono.app.R
import com.privatechrono.app.data.AppState
import com.privatechrono.app.data.Session
import com.privatechrono.app.data.StopResult
import com.privatechrono.app.domain.DateUtils
import com.privatechrono.app.domain.formatDuration
import com.privatechrono.app.domain.timerCopyFor
import com.privatechrono.app.reminder.NotificationHelper
import com.privatechrono.app.timer.TimerService
import com.privatechrono.app.ui.components.GlassBackdrop
import com.privatechrono.app.ui.components.GlassDialog
import com.privatechrono.app.ui.components.GlassPanel
import com.privatechrono.app.ui.components.rememberTodayKey
import com.privatechrono.app.ui.screens.CalendarScreen
import com.privatechrono.app.ui.screens.HistoryScreen
import com.privatechrono.app.ui.screens.HomeScreen
import com.privatechrono.app.ui.screens.OnboardingScreen
import com.privatechrono.app.ui.screens.RequiredGenderScreen
import com.privatechrono.app.ui.screens.SettingsScreen
import com.privatechrono.app.ui.screens.StatsScreen
import com.privatechrono.app.ui.theme.PrivateChronoTheme
import kotlinx.coroutines.launch

@Composable
fun PrivateChronoApp(
    viewModel: AppViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PrivateChronoTheme(themeMode = state.themeMode) {
        GlassBackdrop {
            when {
                !state.onboardingDone -> OnboardingScreen(
                    onAccept = viewModel::completeOnboarding,
                )

                !state.profile.hasGender -> RequiredGenderScreen(
                    onSubmit = viewModel::completeRequiredGender,
                )

                else -> MainScreen(
                    state = state,
                    viewModel = viewModel,
                )
            }
        }
    }
}

private enum class MainTab(
    val label: String,
    @DrawableRes val iconRes: Int,
) {
    HOME("首页", R.drawable.ic_home),
    HISTORY("历史", R.drawable.ic_history),
    STATS("统计", R.drawable.ic_bar_chart),
    CALENDAR("日历", R.drawable.ic_calendar),
    SETTINGS("设置", R.drawable.ic_settings),
}

@Composable
private fun MainScreen(
    state: AppState,
    viewModel: AppViewModel,
) {
    var selectedTabName by rememberSaveable { mutableStateOf(MainTab.HOME.name) }
    val selectedTab = MainTab.valueOf(selectedTabName)
    val todayKey = rememberTodayKey()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var pendingDetailsSession by remember { mutableStateOf<Session?>(null) }
    var pendingBreach by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            TimerService.refresh(context)
            showMessage("通知栏计时已开启")
        } else {
            showMessage("通知权限未开启：计时仍在运行，但通知栏暂不可见")
        }
    }

    val onStartTimer: () -> Unit = {
        if (viewModel.startTimer() &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            GlassBottomBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTabName = it.name },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (selectedTab) {
                MainTab.HOME -> HomeScreen(
                    state = state,
                    onModeSelected = viewModel::setMode,
                    onStart = onStartTimer,
                    onStop = {
                        val activeMode = state.activeStart?.mode ?: state.currentMode
                        val copy = timerCopyFor(state.profile, activeMode)
                        when (val result = viewModel.stopTimer()) {
                            is StopResult.Saved -> {
                                pendingDetailsSession = result.session
                                pendingBreach = result.breached
                            }

                            StopResult.TooShort -> {
                                showMessage(copy.tooShort)
                            }

                            StopResult.NotRunning -> {
                                showMessage("计时已经结束")
                            }

                            StopResult.Failed -> {
                                showMessage("保存失败，请稍后重试")
                            }
                        }
                    },
                )

                MainTab.HISTORY -> HistoryScreen(
                    state = state,
                    onDelete = { sessionId -> viewModel.deleteSession(sessionId) },
                    onClearAll = { viewModel.clearSessions() },
                    showMessage = showMessage,
                )

                MainTab.STATS -> StatsScreen(state = state)

                MainTab.CALENDAR -> CalendarScreen(
                    state = state,
                    todayKey = todayKey,
                    viewModel = viewModel,
                    showMessage = showMessage,
                )

                MainTab.SETTINGS -> SettingsScreen(
                    state = state,
                    viewModel = viewModel,
                    showMessage = showMessage,
                )
            }
        }
    }

    pendingDetailsSession?.let { session ->
        SessionDetailsDialog(
            session = session,
            breached = pendingBreach,
            onSave = { partner, place, note ->
                viewModel.updateSessionDetails(
                    sessionId = session.id,
                    partner = partner,
                    place = place,
                    note = note,
                )
                val wasBreach = pendingBreach
                pendingDetailsSession = null
                pendingBreach = false
                showMessage(if (wasBreach) "破戒，本次自律周期已结束。" else "补充信息已保存")
            },
            onSkip = {
                val wasBreach = pendingBreach
                pendingDetailsSession = null
                pendingBreach = false
                showMessage(if (wasBreach) "破戒，本次自律周期已结束。" else "本次时长已保存")
            },
        )
    }
}

@Composable
private fun GlassBottomBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        GlassPanel(
            cornerRadius = 30.dp,
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MainTab.entries.forEach { tab ->
                    BottomTabItem(
                        tab = tab,
                        selected = tab == selectedTab,
                        onClick = { onSelectTab(tab) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.BottomTabItem(
    tab: MainTab,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val background by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        } else {
            Color.Transparent
        },
        label = "tabBackground",
    )
    val content by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "tabContent",
    )

    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(20.dp))
            .background(background)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(tab.iconRes),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            color = content,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun SessionDetailsDialog(
    session: Session,
    breached: Boolean,
    onSave: (partner: String, place: String, note: String) -> Unit,
    onSkip: () -> Unit,
) {
    var partner by remember(session.id) { mutableStateOf(session.partner) }
    var place by remember(session.id) { mutableStateOf(session.place) }
    var note by remember(session.id) { mutableStateOf(session.note) }

    GlassDialog(
        onDismissRequest = onSkip,
    ) {
        Text(
            text = "时长已保存",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(10.dp))

        if (breached) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                shape = RoundedCornerShape(18.dp),
                tonalElevation = 0.dp,
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text(
                        text = "破戒，本次自律周期已结束。",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "后续提醒已取消；历史记录和打卡数据仍然保留。",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .fillMaxWidth(),
        ) {
            Text(
                text = "${session.mode.label} · ${DateUtils.formatDateTime(session.startedAt)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = formatDuration(session.durationMillis),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "可以补充一点只属于你的记录，也可以直接离开。所有字段都是可选的。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = partner,
                onValueChange = { if (it.length <= 40) partner = it },
                label = { Text("对象（可选）") },
                placeholder = { Text("例如：伴侣的昵称") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = place,
                onValueChange = { if (it.length <= 40) place = it },
                label = { Text("地点（可选）") },
                placeholder = { Text("例如：家") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 200) note = it },
                label = { Text("备注（可选）") },
                placeholder = { Text("一点感受、状态或想记住的事") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onSkip) {
                Text("仅保存时长")
            }
            TextButton(onClick = { onSave(partner.trim(), place.trim(), note.trim()) }) {
                Text(
                    text = "保存补充信息",
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
