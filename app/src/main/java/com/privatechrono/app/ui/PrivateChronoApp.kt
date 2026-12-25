package com.privatechrono.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.privatechrono.app.data.AppState
import com.privatechrono.app.data.Session
import com.privatechrono.app.data.StopResult
import com.privatechrono.app.domain.DateUtils
import com.privatechrono.app.domain.formatDuration
import com.privatechrono.app.ui.components.rememberTodayKey
import com.privatechrono.app.ui.screens.CalendarScreen
import com.privatechrono.app.ui.screens.HistoryScreen
import com.privatechrono.app.ui.screens.HomeScreen
import com.privatechrono.app.ui.screens.OnboardingScreen
import com.privatechrono.app.ui.screens.SettingsScreen
import com.privatechrono.app.ui.screens.StatsScreen
import kotlinx.coroutines.launch

@Composable
fun PrivateChronoApp(
    viewModel: AppViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (!state.onboardingDone) {
        OnboardingScreen(onAccept = viewModel::completeOnboarding)
    } else {
        MainScreen(
            state = state,
            viewModel = viewModel,
        )
    }
}

private enum class MainTab(
    val label: String,
    val icon: ImageVector,
) {
    HOME("首页", Icons.Filled.Home),
    HISTORY("历史", Icons.Filled.History),
    STATS("统计", Icons.Filled.BarChart),
    CALENDAR("日历", Icons.Filled.CalendarMonth),
    SETTINGS("设置", Icons.Filled.Settings),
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

    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 0.dp,
            ) {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTabName = tab.name },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                            )
                        },
                        label = { Text(tab.label) },
                    )
                }
            }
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
                    onStart = { viewModel.startTimer() },
                    onStop = {
                        when (val result = viewModel.stopTimer()) {
                            is StopResult.Saved -> {
                                pendingDetailsSession = result.session
                            }

                            StopResult.TooShort -> {
                                showMessage("不足 1 秒，本次没有保存")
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
            onSave = { partner, place, note ->
                viewModel.updateSessionDetails(
                    sessionId = session.id,
                    partner = partner,
                    place = place,
                    note = note,
                )
                pendingDetailsSession = null
                showMessage("补充信息已保存")
            },
            onSkip = {
                pendingDetailsSession = null
                showMessage("本次时长已保存")
            },
        )
    }
}

@Composable
private fun SessionDetailsDialog(
    session: Session,
    onSave: (partner: String, place: String, note: String) -> Unit,
    onSkip: () -> Unit,
) {
    var partner by remember(session.id) { mutableStateOf(session.partner) }
    var place by remember(session.id) { mutableStateOf(session.place) }
    var note by remember(session.id) { mutableStateOf(session.note) }

    AlertDialog(
        onDismissRequest = onSkip,
        title = { Text("时长已保存") },
        text = {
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
                    shape = MaterialTheme.shapes.small,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = place,
                    onValueChange = { if (it.length <= 40) place = it },
                    label = { Text("地点（可选）") },
                    placeholder = { Text("例如：家") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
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
                    shape = MaterialTheme.shapes.small,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(partner.trim(), place.trim(), note.trim()) },
            ) {
                Text("保存补充信息", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onSkip) {
                Text("仅保存时长")
            }
        },
    )
}
