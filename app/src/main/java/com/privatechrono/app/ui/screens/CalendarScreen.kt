@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.privatechrono.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.privatechrono.app.R
import com.privatechrono.app.data.AppState
import com.privatechrono.app.data.Commitment
import com.privatechrono.app.data.Session
import com.privatechrono.app.domain.CalendarDay
import com.privatechrono.app.domain.CommitmentLogic
import com.privatechrono.app.domain.CommitmentPhase
import com.privatechrono.app.domain.CommitmentStatus
import com.privatechrono.app.domain.DateUtils
import com.privatechrono.app.domain.formatDuration
import com.privatechrono.app.reminder.NotificationHelper
import com.privatechrono.app.timer.TimerService
import com.privatechrono.app.ui.AppViewModel
import com.privatechrono.app.ui.components.ConfirmDialog
import com.privatechrono.app.ui.components.ModeBadge
import com.privatechrono.app.ui.components.ScreenHeader
import com.privatechrono.app.ui.components.SoftCard
import com.privatechrono.app.ui.components.showTimePickerDialog
import com.privatechrono.app.ui.theme.SuccessGreen
import java.util.Calendar

@Composable
fun CalendarScreen(
    state: AppState,
    todayKey: String,
    viewModel: AppViewModel,
    showMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var permissionGranted by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var notificationsEnabled by remember {
        mutableStateOf(NotificationHelper.notificationsEnabled(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionGranted = NotificationHelper.hasNotificationPermission(context)
                notificationsEnabled = NotificationHelper.notificationsEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionGranted = NotificationHelper.hasNotificationPermission(context)
        notificationsEnabled = NotificationHelper.notificationsEnabled(context)
        if (granted) {
            TimerService.refresh(context)
        }
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            NotificationHelper.openNotificationSettings(context)
        }
    }

    val todayCalendar = remember(todayKey) {
        Calendar.getInstance().apply { time = DateUtils.parseDateKey(todayKey) }
    }
    val todayYear = todayCalendar.get(Calendar.YEAR)
    val todayMonth = todayCalendar.get(Calendar.MONTH)

    var year by rememberSaveable { mutableStateOf(todayYear) }
    var month by rememberSaveable { mutableStateOf(todayMonth) }
    var selectedDate by rememberSaveable { mutableStateOf<String?>(todayKey) }

    val grid = remember(year, month) { DateUtils.monthGrid(year, month) }
    val sessionsByDate = remember(state.sessions) {
        state.sessions.groupBy { DateUtils.dateKey(it.startedAt) }
    }
    val status = CommitmentLogic.evaluate(state.commitment, todayKey, state.checkins)

    fun goToToday() {
        year = todayYear
        month = todayMonth
        selectedDate = todayKey
    }

    fun moveMonth(delta: Int) {
        val total = year * 12 + month + delta
        year = total / 12
        month = ((total % 12) + 12) % 12
        selectedDate = null
    }

    fun toggleTodayCheckin() {
        val checked = viewModel.toggleTodayCheckin()
        showMessage(if (checked) "今日已打卡" else "已取消今日打卡")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        ScreenHeader(
            eyebrow = "Discipline",
            title = "把今天，打上勾。",
            subtitle = "记录所在日期，也记录你为自己守住的每一天。",
        )

        CommitmentCard(
            status = status,
            notificationsEnabled = notificationsEnabled,
            permissionGranted = permissionGranted,
            onSign = { days, hour, minute ->
                val signed = viewModel.signCommitment(days, hour, minute)
                if (signed) {
                    showMessage("已开始停止行为记录 $days 天，每日 ${DateUtils.formatTime(hour, minute)} 提醒")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !NotificationHelper.hasNotificationPermission(context)
                    ) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                } else {
                    showMessage("当前已有进行中的停止行为记录，完成后或解除后再重新开始")
                }
            },
            onUpdateTime = { hour, minute ->
                viewModel.updateReminderTime(hour, minute)
                showMessage("提醒时间已更新为 ${DateUtils.formatTime(hour, minute)}")
            },
            onRelease = {
                viewModel.releaseCommitment()
                showMessage("已解除停止行为记录，每日提醒已取消")
            },
            onToggleTodayCheckin = { toggleTodayCheckin() },
            onRequestNotificationPermission = requestNotificationPermission,
            onOpenNotificationSettings = { NotificationHelper.openNotificationSettings(context) },
        )

        Spacer(Modifier.height(16.dp))
        CalendarCard(
            year = year,
            month = month,
            grid = grid,
            todayKey = todayKey,
            selectedDate = selectedDate,
            sessionsByDate = sessionsByDate,
            checkins = state.checkins,
            onPreviousMonth = { moveMonth(-1) },
            onNextMonth = { moveMonth(1) },
            onSelectDate = { selectedDate = it },
        )

        Spacer(Modifier.height(16.dp))
        SelectedDayCard(
            selectedDate = selectedDate,
            todayKey = todayKey,
            sessions = selectedDate?.let { sessionsByDate[it] }.orEmpty(),
            checked = selectedDate?.let { it in state.checkins } == true,
            onToggleToday = { toggleTodayCheckin() },
            onGoToToday = { goToToday() },
        )

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun CommitmentCard(
    status: CommitmentStatus,
    notificationsEnabled: Boolean,
    permissionGranted: Boolean,
    onSign: (days: Int, hour: Int, minute: Int) -> Unit,
    onUpdateTime: (hour: Int, minute: Int) -> Unit,
    onRelease: () -> Unit,
    onToggleTodayCheckin: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    val context = LocalContext.current
    var selectedDays by rememberSaveable { mutableStateOf(7) }
    var signHour by rememberSaveable { mutableStateOf(21) }
    var signMinute by rememberSaveable { mutableStateOf(0) }
    var showReleaseDialog by remember { mutableStateOf(false) }

    val accent = when (status.phase) {
        CommitmentPhase.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
        CommitmentPhase.ACTIVE -> SuccessGreen
        CommitmentPhase.COMPLETED -> MaterialTheme.colorScheme.tertiary
        CommitmentPhase.BREACHED -> MaterialTheme.colorScheme.error
        CommitmentPhase.RELEASED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val title = when (status.phase) {
        CommitmentPhase.NONE -> "还没有开始停止行为记录"
        CommitmentPhase.ACTIVE -> "停止行为记录进行中"
        CommitmentPhase.COMPLETED -> "本期停止行为记录已到期"
        CommitmentPhase.BREACHED -> "本次自律周期已结束"
        CommitmentPhase.RELEASED -> "已解除停止行为记录"
    }
    val pill = when (status.phase) {
        CommitmentPhase.NONE -> "未开始"
        CommitmentPhase.ACTIVE -> "进行中"
        CommitmentPhase.COMPLETED -> "已到期"
        CommitmentPhase.BREACHED -> "已破戒"
        CommitmentPhase.RELEASED -> "已解除"
    }

    SoftCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "STOP RECORD",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            StatusPill(text = pill, color = accent)
        }

        when (status.phase) {
            CommitmentPhase.NONE -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "把自律变成一段有期限的约定。选择一个期限，每天提醒你完成一次只属于今天的打卡。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                SignCommitmentForm(
                    selectedDays = selectedDays,
                    onDaysSelected = { selectedDays = it },
                    hour = signHour,
                    minute = signMinute,
                    actionLabel = "开始停止行为记录",
                    onPickTime = {
                        showTimePickerDialog(context, signHour, signMinute) { hour, minute ->
                            signHour = hour
                            signMinute = minute
                        }
                    },
                    onSign = { onSign(selectedDays, signHour, signMinute) },
                )
            }

            CommitmentPhase.ACTIVE -> {
                val commitment = status.commitment
                val currentHour = commitment?.reminderHour ?: signHour
                val currentMinute = commitment?.reminderMinute ?: signMinute
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = "第 ${status.currentDay} 天 / 共 ${status.totalDays} 天",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "已打卡 ${status.checkedDays} 天",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { status.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onToggleTodayCheckin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = if (status.todayChecked) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                ) {
                    Icon(
                        painter = painterResource(if (status.todayChecked) R.drawable.ic_close else R.drawable.ic_check),
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(if (status.todayChecked) "取消今日打卡" else "今日打卡")
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_schedule),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "每日 ${DateUtils.formatTime(currentHour, currentMinute)} 提醒",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = if (notificationsEnabled) "通知已开启" else "通知未开启",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (notificationsEnabled) SuccessGreen else MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                if (!notificationsEnabled) {
                    Spacer(Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissionGranted) {
                            TextButton(onClick = onRequestNotificationPermission) {
                                Text("开启通知")
                            }
                        }
                        TextButton(onClick = onOpenNotificationSettings) {
                            Text("通知设置")
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            showTimePickerDialog(context, currentHour, currentMinute) { hour, minute ->
                                onUpdateTime(hour, minute)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_schedule),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("修改时间")
                    }
                    TextButton(
                        onClick = { showReleaseDialog = true },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Text("解除停止行为记录")
                    }
                }
            }

            CommitmentPhase.COMPLETED -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "本期停止行为记录已经到期。本期共打卡 ${status.checkedDays} / ${status.totalDays} 天；打卡记录会继续保留。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                SignCommitmentForm(
                    selectedDays = selectedDays,
                    onDaysSelected = { selectedDays = it },
                    hour = signHour,
                    minute = signMinute,
                    actionLabel = "重新开始",
                    onPickTime = {
                        showTimePickerDialog(context, signHour, signMinute) { hour, minute ->
                            signHour = hour
                            signMinute = minute
                        }
                    },
                    onSign = { onSign(selectedDays, signHour, signMinute) },
                )
            }

            CommitmentPhase.BREACHED -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "破戒，本次自律周期已结束。本期共打卡 ${status.checkedDays} / ${status.totalDays} 天；后续提醒已取消，历史记录和打卡数据保留。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                SignCommitmentForm(
                    selectedDays = selectedDays,
                    onDaysSelected = { selectedDays = it },
                    hour = signHour,
                    minute = signMinute,
                    actionLabel = "重新开始",
                    onPickTime = {
                        showTimePickerDialog(context, signHour, signMinute) { hour, minute ->
                            signHour = hour
                            signMinute = minute
                        }
                    },
                    onSign = { onSign(selectedDays, signHour, signMinute) },
                )
            }

            CommitmentPhase.RELEASED -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "你已解除本次停止行为记录。期间共打卡 ${status.checkedDays} 天；已完成的打卡不会被删除。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                SignCommitmentForm(
                    selectedDays = selectedDays,
                    onDaysSelected = { selectedDays = it },
                    hour = signHour,
                    minute = signMinute,
                    actionLabel = "重新开始",
                    onPickTime = {
                        showTimePickerDialog(context, signHour, signMinute) { hour, minute ->
                            signHour = hour
                            signMinute = minute
                        }
                    },
                    onSign = { onSign(selectedDays, signHour, signMinute) },
                )
            }
        }
    }

    if (showReleaseDialog) {
        ConfirmDialog(
            title = "解除本次停止行为记录？",
            text = "解除后，本次停止行为记录立即结束，每日提醒也会取消。已完成的打卡会保留，之后可以重新开始。",
            confirmLabel = "解除停止行为记录",
            onConfirm = {
                showReleaseDialog = false
                onRelease()
            },
            onDismiss = { showReleaseDialog = false },
        )
    }
}

@Composable
private fun StatusPill(
    text: String,
    color: Color,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.13f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun SignCommitmentForm(
    selectedDays: Int,
    onDaysSelected: (Int) -> Unit,
    hour: Int,
    minute: Int,
    actionLabel: String,
    onPickTime: () -> Unit,
    onSign: () -> Unit,
) {
    Text(
        text = "选择记录周期",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(7, 14, 30).forEach { days ->
            FilterChip(
                selected = selectedDays == days,
                onClick = { onDaysSelected(days) },
                label = { Text("$days 天") },
            )
        }
    }
    Spacer(Modifier.height(10.dp))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onPickTime)
            .padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.ic_schedule),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "每日提醒时间",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "点击修改",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = DateUtils.formatTime(hour, minute),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }

    Spacer(Modifier.height(12.dp))
    Button(
        onClick = onSign,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(18.dp),
    ) {
        Text(actionLabel, style = MaterialTheme.typography.titleMedium)
    }
    Spacer(Modifier.height(8.dp))
    Text(
        text = "停止行为记录从今天开始计算。首次开始会请求通知权限，拒绝不影响打卡和记录。",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun CalendarCard(
    year: Int,
    month: Int,
    grid: List<CalendarDay?>,
    todayKey: String,
    selectedDate: String?,
    sessionsByDate: Map<String, List<Session>>,
    checkins: Set<String>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (String) -> Unit,
) {
    SoftCard(contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onPreviousMonth) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = "上个月",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = DateUtils.monthTitle(year, month),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onNextMonth) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = "下个月",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            DateUtils.weekdayLabels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            grid.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        CalendarDayCell(
                            day = day,
                            isToday = day?.dateKey == todayKey,
                            isSelected = day?.dateKey == selectedDate,
                            hasRecord = day?.let { sessionsByDate[it.dateKey]?.isNotEmpty() == true } == true,
                            isChecked = day?.let { it.dateKey in checkins } == true,
                            onClick = { day?.let { onSelectDate(it.dateKey) } },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "有记录",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(14.dp))
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = SuccessGreen,
                modifier = Modifier.size(12.dp),
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = "已打卡",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(14.dp))
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(4.dp),
                    ),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "今天",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RowScope.CalendarDayCell(
    day: CalendarDay?,
    isToday: Boolean,
    isSelected: Boolean,
    hasRecord: Boolean,
    isChecked: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(42.dp)
            .padding(1.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (day != null) {
            val background = when {
                isSelected -> MaterialTheme.colorScheme.primary
                isChecked -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                else -> Color.Transparent
            }
            val textColor = when {
                isSelected -> MaterialTheme.colorScheme.onPrimary
                isToday -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            }
            val dotColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.secondary
            val checkColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else SuccessGreen

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(13.dp))
                    .background(background)
                    .then(
                        if (isToday && !isSelected) {
                            Modifier.border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(13.dp),
                            )
                        } else {
                            Modifier
                        },
                    )
                    .clickable(onClick = onClick)
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = day.dayOfMonth.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = textColor,
                        fontWeight = if (isToday || isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                    Row(
                        modifier = Modifier.height(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (hasRecord) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(dotColor),
                            )
                        }
                        if (isChecked) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = "已打卡",
                                tint = checkColor,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedDayCard(
    selectedDate: String?,
    todayKey: String,
    sessions: List<Session>,
    checked: Boolean,
    onToggleToday: () -> Unit,
    onGoToToday: () -> Unit,
) {
    SoftCard {
        if (selectedDate == null) {
            Text(
                text = "选择一天",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "点选日历上的日期，查看当天的记录与打卡状态。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onGoToToday) {
                Text("回到今天")
            }
            return@SoftCard
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = DateUtils.formatDateTitle(selectedDate),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (sessions.isEmpty()) {
                        "这天没有时长记录"
                    } else {
                        "${sessions.size} 条记录 · ${formatDuration(sessions.sumOf { it.durationMillis })}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (checked) {
                StatusPill(text = "已打卡", color = SuccessGreen)
            }
        }

        if (sessions.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sessions.forEach { session ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ModeBadge(mode = session.mode)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = DateUtils.formatClock(session.startedAt),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = formatDuration(session.durationMillis),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        if (selectedDate == todayKey) {
            Button(
                onClick = onToggleToday,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = if (checked) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Icon(
                    painter = painterResource(if (checked) R.drawable.ic_close else R.drawable.ic_check),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(7.dp))
                Text(if (checked) "取消今日打卡" else "今日打卡")
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = "每天只能为“今天”打卡或取消。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                text = "仅支持今天打卡或取消。其他日期只能查看记录。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            TextButton(onClick = onGoToToday) {
                Text("回到今天")
            }
        }
    }
}
