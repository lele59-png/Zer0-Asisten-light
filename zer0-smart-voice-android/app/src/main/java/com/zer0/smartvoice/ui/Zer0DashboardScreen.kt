package com.zer0.smartvoice.ui

import android.app.TimePickerDialog
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.zer0.smartvoice.model.AccuracyReview
import com.zer0.smartvoice.model.AppThemeMode
import com.zer0.smartvoice.model.BluetoothDeviceInfo
import com.zer0.smartvoice.model.BluetoothStatus
import com.zer0.smartvoice.model.DashboardTab
import com.zer0.smartvoice.model.LlamaEngineStatus
import com.zer0.smartvoice.model.LogDirection
import com.zer0.smartvoice.model.LogEntry
import com.zer0.smartvoice.model.MicStatus
import com.zer0.smartvoice.model.ScheduleRule
import com.zer0.smartvoice.model.SmartDeviceId
import com.zer0.smartvoice.model.VoiceHistoryEntry
import com.zer0.smartvoice.model.VoiceLanguage
import com.zer0.smartvoice.ui.theme.LocalZer0Palette
import com.zer0.smartvoice.viewmodel.Zer0UiState
import java.util.Calendar

@Composable
fun Zer0DashboardScreen(
    state: Zer0UiState,
    onToggleTheme: () -> Unit,
    onQuickConnectBluetooth: () -> Unit,
    onOpenDevicePicker: () -> Unit,
    onCloseDevicePicker: () -> Unit,
    onSelectBluetoothDevice: (BluetoothDeviceInfo) -> Unit,
    onDisconnectBluetooth: () -> Unit,
    onRefreshPairedDevices: () -> Unit,
    onToggleListening: () -> Unit,
    onDirectCommandListen: () -> Unit,
    onLanguageSelected: (VoiceLanguage) -> Unit,
    onWakeWordToggled: (Boolean) -> Unit,
    onBackgroundListeningToggled: (Boolean) -> Unit,
    onTtsFeedbackToggled: (Boolean) -> Unit,
    onInstallVoicePack: (String) -> Unit,
    onEnableHybridAndListen: () -> Unit,
    onToggleDevice: (SmartDeviceId) -> Unit,
    onSetAllDevices: (Boolean) -> Unit,
    onSendPing: () -> Unit,
    onSendStatus: () -> Unit,
    onSendRawCommand: (String) -> Unit,
    onOpenAddSchedule: () -> Unit,
    onDismissAddSchedule: () -> Unit,
    onAddSchedule: (targetKey: String, turnOn: Boolean, hour: Int, minute: Int, repeatDaily: Boolean) -> Unit,
    onToggleSchedule: (String) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onSetVoiceHistoryReview: (Long, AccuracyReview) -> Unit,
    onClearVoiceHistory: () -> Unit,
    onRunVoiceBenchmark: () -> Unit,
    onToggleChristmasMode: () -> Unit,
    onChristmasAutoScheduleToggled: (Boolean) -> Unit,
    onDismissBanner: () -> Unit,
    onOpenSettings: () -> Unit,
    onCancelAutoReconnect: () -> Unit
) {
    val palette = LocalZer0Palette.current
    var selectedTab by remember { mutableStateOf(DashboardTab.KAWALAN) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surface)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Zer0 Smart Voice",
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when (state.themeMode) {
                            AppThemeMode.DARK_CRIMSON -> "Hitam-Merah-Putih · ESP32 SPP"
                            AppThemeMode.LIGHT_EMERALD -> "Putih-Hijau · ESP32 SPP"
                            AppThemeMode.CHRISTMAS -> "Tema Krismas (25/12) · ESP32 SPP"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = onToggleTheme,
                        shape = RoundedCornerShape(10.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = when (state.themeMode) {
                                    AppThemeMode.DARK_CRIMSON -> Icons.Rounded.LightMode
                                    AppThemeMode.LIGHT_EMERALD -> Icons.Rounded.GraphicEq
                                    AppThemeMode.CHRISTMAS -> Icons.Rounded.DarkMode
                                },
                                contentDescription = "Tukar Tema",
                                tint = palette.accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = when (state.themeMode) {
                                    AppThemeMode.DARK_CRIMSON -> "Putih-Hijau"
                                    AppThemeMode.LIGHT_EMERALD -> "Krismas"
                                    AppThemeMode.CHRISTMAS -> "Hitam-Merah"
                                },
                                color = palette.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(10.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Box(
                            modifier = Modifier.padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Tetapan",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = palette.surface,
                contentColor = palette.textPrimary,
                tonalElevation = 0.dp,
                windowInsets = WindowInsets.navigationBars
            ) {
                DashboardTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { selectedTab = tab },
                        icon = {
                            Icon(
                                imageVector = when (tab) {
                                    DashboardTab.KAWALAN -> Icons.Rounded.Home
                                    DashboardTab.PROTOKOL -> Icons.Rounded.Bolt
                                    DashboardTab.SEJARAH -> Icons.Rounded.History
                                    DashboardTab.FIRMWARE -> Icons.Rounded.Code
                                },
                                contentDescription = tab.label
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = palette.onAccent,
                            selectedTextColor = palette.accent,
                            indicatorColor = palette.accent,
                            unselectedIconColor = palette.textSecondary,
                            unselectedTextColor = palette.textSecondary
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
        ) {
            val deviceChunks: List<List<SmartDeviceId>> = when {
                maxWidth >= 640.dp -> listOf(
                    listOf(SmartDeviceId.LED1, SmartDeviceId.LED2, SmartDeviceId.LED3),
                    listOf(SmartDeviceId.RELAY1, SmartDeviceId.RELAY2)
                )
                maxWidth >= 360.dp -> listOf(
                    listOf(SmartDeviceId.LED1, SmartDeviceId.LED2),
                    listOf(SmartDeviceId.LED3, SmartDeviceId.RELAY1),
                    listOf(SmartDeviceId.RELAY2)
                )
                else -> SmartDeviceId.entries.map { listOf(it) }
            }

            if (selectedTab == DashboardTab.PROTOKOL) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Esp32ProtocolCard(
                            onSendRawCommand = onSendRawCommand,
                            defaultExpandedCode = true
                        )
                    }
                    item { Spacer(modifier = Modifier.height(8.dp)) }
                }
            } else if (selectedTab == DashboardTab.SEJARAH) {
                VoiceHistoryScreenSection(
                    entries = state.voiceHistory,
                    onSetReview = onSetVoiceHistoryReview,
                    onRunBenchmark = onRunVoiceBenchmark,
                    onClear = onClearVoiceHistory
                )
            } else if (selectedTab == DashboardTab.FIRMWARE) {
                FirmwareExportScreenSection()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
            if (!state.statusMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(0.dp),
                        color = palette.accentMuted,
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = state.statusMessage,
                                    color = palette.textPrimary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onDismissBanner) {
                                    Text("Tutup", color = palette.accent, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            if (state.missingVoicePackLocale != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onInstallVoicePack("ms-MY") },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.accent,
                                            contentColor = palette.onAccent
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Pasang MS", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Button(
                                        onClick = { onInstallVoicePack("en-US") },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.accent,
                                            contentColor = palette.onAccent
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Pasang ENG", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(
                                        onClick = onEnableHybridAndListen,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, palette.accent),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Mod Biasa", fontSize = 11.sp, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1. Bluetooth Classic SPP Status Card
            item {
                BluetoothStatusCard(
                    state = state,
                    onQuickConnect = onQuickConnectBluetooth,
                    onOpenPicker = onOpenDevicePicker,
                    onDisconnect = onDisconnectBluetooth,
                    onCancelReconnect = onCancelAutoReconnect,
                    onPing = onSendPing,
                    onStatus = onSendStatus
                )
            }

            // 2. Microphone, Wake Word & Start/Stop Listening Control
            item {
                VoiceControlCard(
                    state = state,
                    onToggleListening = onToggleListening,
                    onDirectCommandListen = onDirectCommandListen,
                    onLanguageSelected = onLanguageSelected,
                    onWakeWordToggled = onWakeWordToggled,
                    onBackgroundListeningToggled = onBackgroundListeningToggled,
                    onTtsFeedbackToggled = onTtsFeedbackToggled,
                    onInstallVoicePack = onInstallVoicePack
                )
            }

            // 2b. Tema & Lagu Krismas (25/12 @ 00:00 · Buzzer + LED Beat Sync)
            item {
                ChristmasThemeCard(
                    isPlaying = state.isChristmasPlaying,
                    autoScheduleEnabled = state.christmasAutoScheduleEnabled,
                    onTogglePlay = onToggleChristmasMode,
                    onToggleAutoSchedule = onChristmasAutoScheduleToggled
                )
            }

            // 3. Devices Header + Quick All On/Off
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Kawalan Peranti ESP32",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val activeCount = state.deviceStates.values.count { it }
                        Text(
                            text = "$activeCount daripada ${SmartDeviceId.entries.size} peranti aktif",
                            fontSize = 12.sp,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { onSetAllDevices(true) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.border),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Semua ON", fontSize = 11.sp, color = palette.textPrimary, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onSetAllDevices(false) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.border),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Semua OFF", fontSize = 11.sp, color = palette.textSecondary, maxLines = 1)
                        }
                    }
                }
            }

            // 4. Individual Device Rows (edge-to-edge, zero empty slots)
            items(deviceChunks) { rowDevices ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    rowDevices.forEach { device ->
                        val isOn = state.deviceStates[device] ?: false
                        Box(modifier = Modifier.weight(1f)) {
                            DeviceControlRow(
                                device = device,
                                isOn = isOn,
                                onToggle = { onToggleDevice(device) }
                            )
                        }
                    }
                }
            }

            // 5. Jadual Masa (Timer Automatik ON/OFF mengikut jam tertentu)
            item {
                ScheduleTimerCard(
                    currentTimeDisplay = state.currentTimeDisplay,
                    schedules = state.schedules,
                    onOpenAdd = onOpenAddSchedule,
                    onToggleEnabled = onToggleSchedule,
                    onDelete = onDeleteSchedule
                )
            }

            // 6. Protokol ESP32 & Kod C++
            item {
                Esp32ProtocolCard(
                    onSendRawCommand = onSendRawCommand,
                    defaultExpandedCode = false
                )
            }

            // 7. Protocol & Voice Log
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Log Komunikasi & Suara",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            if (state.logs.isEmpty()) {
                item {
                    Text(
                        text = "Belum ada log arahan.",
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            } else {
                items(state.logs.take(15), key = { it.id }) { entry ->
                    LogEntryRow(entry = entry)
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
            }
        }
    }

    if (state.showDevicePicker) {
        PairedDevicePickerDialog(
            devices = state.pairedDevices,
            onRefresh = onRefreshPairedDevices,
            onSelect = onSelectBluetoothDevice,
            onDismiss = onCloseDevicePicker
        )
    }

    if (state.showAddScheduleDialog) {
        AddScheduleDialog(
            onConfirm = onAddSchedule,
            onDismiss = onDismissAddSchedule
        )
    }
}

@Composable
private fun BluetoothStatusCard(
    state: Zer0UiState,
    onQuickConnect: () -> Unit,
    onOpenPicker: () -> Unit,
    onDisconnect: () -> Unit,
    onCancelReconnect: () -> Unit,
    onPing: () -> Unit,
    onStatus: () -> Unit
) {
    val palette = LocalZer0Palette.current
    val isConnected = state.bluetoothStatus == BluetoothStatus.CONNECTED
    val isConnecting = state.bluetoothStatus == BluetoothStatus.CONNECTING
    val isReconnecting = state.bluetoothStatus == BluetoothStatus.RECONNECTING

    Surface(
        shape = RoundedCornerShape(0.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, if (isConnected || isReconnecting) palette.accent else palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isConnected) palette.accent else palette.surfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (state.bluetoothStatus) {
                            BluetoothStatus.CONNECTED -> Icons.Rounded.BluetoothConnected
                            BluetoothStatus.ERROR -> Icons.Rounded.BluetoothDisabled
                            else -> Icons.Rounded.Bluetooth
                        },
                        contentDescription = "Status Bluetooth",
                        tint = if (isConnected) palette.onAccent else palette.accent
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (state.bluetoothStatus) {
                            BluetoothStatus.CONNECTED -> "Bluetooth Bersambung · ${state.connectedDeviceName ?: "Zer0-Voice"}"
                            BluetoothStatus.CONNECTING -> "Menyambung ke ${state.connectedDeviceName ?: "Zer0-Voice"}..."
                            BluetoothStatus.RECONNECTING -> "Menyambung Semula (${state.reconnectAttempt}/${state.maxReconnectAttempts})..."
                            BluetoothStatus.ERROR -> "Bluetooth Ralat Sambungan"
                            BluetoothStatus.DISCONNECTED -> "Bluetooth Terputus"
                        },
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = palette.textPrimary
                    )
                    Text(
                        text = when {
                            isConnected && !state.esp32ReadyBanner.isNullOrBlank() ->
                                "${state.connectedDeviceAddress ?: ""} · ${state.esp32ReadyBanner}"
                            isConnected -> "${state.connectedDeviceAddress ?: ""} · Auto-Reconnect ${if (state.autoReconnectEnabled) "Aktif" else "Off"}"
                            isReconnecting -> "Cubaan automatik ke ${state.connectedDeviceName ?: "Zer0-Voice"}..."
                            else -> "Sasaran ESP32: Zer0-Voice (Bluetooth Classic SPP)"
                        },
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when {
                    isConnected -> {
                        OutlinedButton(
                            onClick = onPing,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("PING", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = palette.textPrimary)
                        }
                        OutlinedButton(
                            onClick = onStatus,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("STATUS", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = palette.textPrimary)
                        }
                        Button(
                            onClick = onDisconnect,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.surfaceElevated,
                                contentColor = palette.accent
                            ),
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Text("Putus", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    isReconnecting -> {
                        Button(
                            onClick = onCancelReconnect,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.surfaceElevated,
                                contentColor = palette.accent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Batal Auto-Reconnect", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    else -> {
                        Button(
                            onClick = onQuickConnect,
                            enabled = !isConnecting,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1.3f)
                        ) {
                            Text(
                                text = if (isConnecting) "Menyambung..." else "Sambung Zer0-Voice",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenPicker,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.border),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Pilih Peranti",
                                fontSize = 12.sp,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceControlCard(
    state: Zer0UiState,
    onToggleListening: () -> Unit,
    onDirectCommandListen: () -> Unit,
    onLanguageSelected: (VoiceLanguage) -> Unit,
    onWakeWordToggled: (Boolean) -> Unit,
    onBackgroundListeningToggled: (Boolean) -> Unit,
    onTtsFeedbackToggled: (Boolean) -> Unit,
    onInstallVoicePack: (String) -> Unit
) {
    val palette = LocalZer0Palette.current
    val animatedRms by animateFloatAsState(targetValue = state.micRmsLevel, label = "rms")

    val micLabel = when (state.micStatus) {
        MicStatus.STOPPED -> "Mikrofon Berhenti"
        MicStatus.WAITING_WAKE_WORD -> "Menunggu Wake Word \"${state.customWakeWord}\""
        MicStatus.LISTENING_COMMAND -> "Mendengar Arahan Suara (BM / EN)..."
        MicStatus.SPEAKING_TTS -> "Memberi Maklum Balas Suara (TTS)..."
        MicStatus.PAUSED_BACKGROUND -> "Dijeda (Aplikasi di Latar Belakang)"
        MicStatus.ERROR -> "Ralat Mikrofon"
    }

    val micButtonColor by animateColorAsState(
        targetValue = if (state.isListeningActive) palette.accent else palette.surfaceElevated,
        label = "micBtn"
    )

    Surface(
        shape = RoundedCornerShape(0.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, if (state.isListeningActive) palette.accent.copy(alpha = 0.7f) else palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(micButtonColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (state.micStatus) {
                            MicStatus.STOPPED, MicStatus.PAUSED_BACKGROUND, MicStatus.ERROR -> Icons.Rounded.MicOff
                            MicStatus.SPEAKING_TTS -> Icons.Rounded.VolumeUp
                            MicStatus.LISTENING_COMMAND -> Icons.Rounded.GraphicEq
                            MicStatus.WAITING_WAKE_WORD -> Icons.Rounded.Mic
                        },
                        contentDescription = "Status Mikrofon",
                        tint = if (state.isListeningActive) palette.onAccent else palette.textSecondary
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = micLabel,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = palette.textPrimary
                    )
                    val transcriptText = when {
                        state.partialTranscript.isNotBlank() -> state.partialTranscript
                        state.lastTranscript.isNotBlank() -> "Terkini: \"${state.lastTranscript}\""
                        else -> "Contoh: \"${state.customWakeWord} hidupkan lampu satu\" atau \"Turn off relay 2\""
                    }
                    Text(
                        text = transcriptText,
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Live Microphone RMS Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(palette.surfaceElevated)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = animatedRms.coerceIn(0.02f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (state.isListeningActive) palette.accent else palette.border)
                )
            }

            // Primary Start / Stop Listening Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onToggleListening,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isListeningActive) palette.surfaceElevated else palette.accent,
                        contentColor = if (state.isListeningActive) palette.accent else palette.onAccent
                    ),
                    border = if (state.isListeningActive) BorderStroke(1.dp, palette.accent) else null,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = if (state.isListeningActive) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.isListeningActive) "Stop Listening" else "Start Listening",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (state.wakeWordEnabled) {
                    OutlinedButton(
                        onClick = onDirectCommandListen,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.border),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(
                            text = "Arahan Terus",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider(color = palette.border)

            // Language Selector (Offline BM / EN)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoiceLanguage.entries.forEach { lang ->
                    val selected = state.voiceLanguage == lang
                    Surface(
                        onClick = { onLanguageSelected(lang) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) palette.accent else palette.surfaceElevated,
                        border = BorderStroke(1.dp, if (selected) palette.accent else palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lang.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) palette.onAccent else palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Install Offline Voice Pack Buttons (ms-MY & en-US)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onInstallVoicePack("ms-MY") },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.border),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.isTtsMalayReady) "Pasang Pek MS (Sedia)" else "Pasang Pek MS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = { onInstallVoicePack("en-US") },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.border),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.isTtsEnglishReady) "Pasang Pek ENG (Sedia)" else "Pasang Pek ENG",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Wake Word, Background Listening & TTS Switches
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Wake Word \"${state.customWakeWord}\"",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (state.backgroundListeningEnabled) {
                            "Aktif di hadapan & latar belakang"
                        } else {
                            "Hanya aktif semasa aplikasi dibuka"
                        },
                        fontSize = 11.sp,
                        color = palette.textSecondary
                    )
                }
                Switch(
                    checked = state.wakeWordEnabled,
                    onCheckedChange = onWakeWordToggled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onAccent,
                        checkedTrackColor = palette.accent
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Pemanggilan di Latar Belakang",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (state.backgroundListeningEnabled) {
                            "ON · Mikrofon kekal aktif apabila aplikasi ditutup"
                        } else {
                            "OFF · Mikrofon dijeda apabila aplikasi ditutup"
                        },
                        fontSize = 11.sp,
                        color = palette.textSecondary
                    )
                }
                Switch(
                    checked = state.backgroundListeningEnabled,
                    onCheckedChange = onBackgroundListeningToggled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onAccent,
                        checkedTrackColor = palette.accent
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Maklum Balas Suara (TTS)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "TextToSpeech BM & English",
                        fontSize = 11.sp,
                        color = palette.textSecondary
                    )
                }
                Switch(
                    checked = state.ttsFeedbackEnabled,
                    onCheckedChange = onTtsFeedbackToggled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onAccent,
                        checkedTrackColor = palette.accent
                    )
                )
            }

            HorizontalDivider(color = palette.border)

            Text(
                text = when (state.llamaStatus) {
                    LlamaEngineStatus.READY -> "AI Percakapan: llama.cpp · SmolLM2-135M (Sedia)"
                    LlamaEngineStatus.LOADING -> "AI Percakapan: Memuatkan model llama.cpp..."
                    LlamaEngineStatus.UNAVAILABLE -> "AI Percakapan: Enjin semantik ringan aktif"
                    LlamaEngineStatus.IDLE -> "AI Percakapan: Menunggu"
                },
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun DeviceControlRow(
    device: SmartDeviceId,
    isOn: Boolean,
    onToggle: () -> Unit
) {
    val palette = LocalZer0Palette.current

    val containerColor by animateColorAsState(
        targetValue = if (isOn) palette.accentMuted else palette.surface,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "deviceContainerColor"
    )
    val baseBorderColor by animateColorAsState(
        targetValue = if (isOn) palette.accent else palette.border,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "deviceBorderColor"
    )
    val iconBgColor by animateColorAsState(
        targetValue = if (isOn) palette.accent else palette.surfaceElevated,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "deviceIconBgColor"
    )
    val iconTintColor by animateColorAsState(
        targetValue = if (isOn) palette.onAccent else palette.textSecondary,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "deviceIconTintColor"
    )
    val statusTextColor by animateColorAsState(
        targetValue = if (isOn) palette.accent else palette.textSecondary,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "deviceStatusTextColor"
    )

    val infinitePulse = rememberInfiniteTransition(label = "deviceOnPulse")
    val pulsePhase by infinitePulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulsePhase"
    )
    val activeWeight by animateFloatAsState(
        targetValue = if (isOn) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "activeWeight"
    )

    val borderStrokeWidth = (1f + 0.9f * activeWeight * pulsePhase).dp
    val animatedBorderColor = baseBorderColor.copy(
        alpha = if (isOn) (0.62f + 0.38f * pulsePhase) else 1f
    )
    val iconPulseScale = 1f + (0.08f * activeWeight * pulsePhase)

    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(0.dp),
        color = containerColor,
        border = BorderStroke(borderStrokeWidth, animatedBorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier.size(42.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (activeWeight > 0.01f) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .graphicsLayer {
                                    val haloScale = 1f + (0.18f * pulsePhase)
                                    scaleX = haloScale
                                    scaleY = haloScale
                                    alpha = activeWeight * (0.34f * (1f - pulsePhase * 0.45f))
                                }
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.accent)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .graphicsLayer {
                                scaleX = iconPulseScale
                                scaleY = iconPulseScale
                            }
                            .clip(RoundedCornerShape(10.dp))
                            .background(iconBgColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (device.isRelay) Icons.Rounded.Bolt else Icons.Rounded.Lightbulb,
                            contentDescription = device.displayName,
                            tint = iconTintColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = device.displayName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${device.malayName} · GPIO ${device.gpioPin} · ${device.protocolKey}:${if (isOn) "ON" else "OFF"}",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.padding(start = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (activeWeight > 0.05f) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .graphicsLayer {
                                val dotScale = 0.85f + (0.35f * pulsePhase)
                                scaleX = dotScale
                                scaleY = dotScale
                                alpha = activeWeight * (0.5f + 0.5f * pulsePhase)
                            }
                            .clip(CircleShape)
                            .background(palette.accent)
                    )
                }
                Text(
                    text = if (isOn) "ON" else "OFF",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = statusTextColor,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    tint = statusTextColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun LogEntryRow(entry: LogEntry) {
    val palette = LocalZer0Palette.current
    val tagColor = when (entry.direction) {
        LogDirection.TX -> palette.accent
        LogDirection.RX -> palette.positive
        LogDirection.VOICE -> palette.textPrimary
        LogDirection.AI -> palette.warning
        LogDirection.SYSTEM -> palette.textSecondary
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, palette.border)
            .background(palette.surface)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = entry.timestamp,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = palette.textSecondary
        )
        Text(
            text = entry.direction.name,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = tagColor
        )
        Text(
            text = entry.message,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PairedDevicePickerDialog(
    devices: List<BluetoothDeviceInfo>,
    onRefresh: () -> Unit,
    onSelect: (BluetoothDeviceInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalZer0Palette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        containerColor = palette.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pilih Peranti Bluetooth", color = palette.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Segar semula", tint = palette.accent)
                }
            }
        },
        text = {
            if (devices.isEmpty()) {
                Text(
                    text = "Tiada peranti paired ditemui. Sila pair 'Zer0-Voice' dalam Tetapan Bluetooth telefon terlebih dahulu.",
                    color = palette.textSecondary,
                    fontSize = 13.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    devices.forEach { dev ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    1.dp,
                                    if (dev.isZer0Target) palette.accent else palette.border,
                                    RoundedCornerShape(10.dp)
                                )
                                .background(if (dev.isZer0Target) palette.accentMuted else palette.surfaceElevated)
                                .clickable { onSelect(dev) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dev.name,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = dev.address,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            if (dev.isZer0Target) {
                                Text(
                                    text = "ESP32",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = palette.accent
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", color = palette.accent)
            }
        }
    )
}

@Composable
private fun ScheduleTimerCard(
    currentTimeDisplay: String,
    schedules: List<ScheduleRule>,
    onOpenAdd: () -> Unit,
    onToggleEnabled: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    val palette = LocalZer0Palette.current
    Surface(
        shape = RoundedCornerShape(0.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(palette.surfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = "Jadual Masa",
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Jadual Masa (Timer)",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Jam sekarang: ${currentTimeDisplay.ifEmpty { "--:--" }} · Automatik ON/OFF",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = onOpenAdd,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tambah", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }

            if (schedules.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceElevated)
                        .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "Belum ada jadual masa. Tekan '+ Tambah' untuk tetapkan jam automatik hidup atau matikan peranti ESP32.",
                        fontSize = 12.sp,
                        color = palette.textSecondary
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    schedules.forEach { rule ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (rule.enabled) palette.accentMuted else palette.surfaceElevated)
                                .border(
                                    1.dp,
                                    if (rule.enabled) palette.accent.copy(alpha = 0.6f) else palette.border,
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = rule.formattedTime,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = palette.textPrimary
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (rule.turnOn) palette.accent else palette.surface,
                                        border = BorderStroke(1.dp, if (rule.turnOn) palette.accent else palette.border)
                                    ) {
                                        Text(
                                            text = if (rule.turnOn) "ON" else "OFF",
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = if (rule.turnOn) palette.onAccent else palette.textSecondary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${rule.targetDisplayName} · ${if (rule.repeatDaily) "Setiap Hari" else "Sekali"}",
                                    fontSize = 12.sp,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Switch(
                                    checked = rule.enabled,
                                    onCheckedChange = { onToggleEnabled(rule.id) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = palette.onAccent,
                                        checkedTrackColor = palette.accent
                                    )
                                )
                                IconButton(onClick = { onDelete(rule.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Padam Jadual",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddScheduleDialog(
    onConfirm: (targetKey: String, turnOn: Boolean, hour: Int, minute: Int, repeatDaily: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalZer0Palette.current
    val context = LocalContext.current
    val nowCal = remember { Calendar.getInstance() }
    var selectedTarget by remember { mutableStateOf("LED1") }
    var turnOn by remember { mutableStateOf(true) }
    var hour by remember { mutableIntStateOf(nowCal.get(Calendar.HOUR_OF_DAY)) }
    var minute by remember { mutableIntStateOf((nowCal.get(Calendar.MINUTE) + 1) % 60) }
    var repeatDaily by remember { mutableStateOf(true) }

    val targetOptions = listOf(
        "ALL" to "Semua",
        "LED1" to "LED 1",
        "LED2" to "LED 2",
        "LED3" to "LED 3",
        "RELAY1" to "RELAY 1",
        "RELAY2" to "RELAY 2"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        containerColor = palette.surface,
        title = {
            Text(
                text = "Tambah Jadual Masa",
                color = palette.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Pilih Peranti ESP32",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textSecondary
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    targetOptions.forEach { (key, label) ->
                        val active = selectedTarget == key
                        Surface(
                            onClick = { selectedTarget = key },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) palette.accent else palette.surfaceElevated,
                            border = BorderStroke(1.dp, if (active) palette.accent else palette.border)
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) palette.onAccent else palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "Tindakan Automatik",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(true to "Hidupkan (ON)", false to "Matikan (OFF)").forEach { (value, label) ->
                        val active = turnOn == value
                        Surface(
                            onClick = { turnOn = value },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) palette.accent else palette.surfaceElevated,
                            border = BorderStroke(1.dp, if (active) palette.accent else palette.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) palette.onAccent else palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Tetapkan Jam & Minit (Format 24 Jam)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textSecondary
                )

                Surface(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, pickedH, pickedM ->
                                hour = pickedH
                                minute = pickedM
                            },
                            hour,
                            minute,
                            true
                        ).show()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "%02d : %02d".format(hour, minute),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Pilih Jam",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { hour = (hour + 23) % 24 },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.border),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("-1 Jam", fontSize = 11.sp, color = palette.textPrimary, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { hour = (hour + 1) % 24 },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.border),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+1 Jam", fontSize = 11.sp, color = palette.textPrimary, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { minute = (minute + 59) % 60 },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.border),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("-1 Min", fontSize = 11.sp, color = palette.textPrimary, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { minute = (minute + 1) % 60 },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.border),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+1 Min", fontSize = 11.sp, color = palette.textPrimary, maxLines = 1)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(true to "Setiap Hari", false to "Sekali Sahaja").forEach { (daily, label) ->
                        val active = repeatDaily == daily
                        Surface(
                            onClick = { repeatDaily = daily },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) palette.accent else palette.surfaceElevated,
                            border = BorderStroke(1.dp, if (active) palette.accent else palette.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (active) palette.onAccent else palette.textPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedTarget, turnOn, hour, minute, repeatDaily) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                )
            ) {
                Text("Simpan", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = palette.textSecondary)
            }
        }
    )
}

@Composable
private fun Esp32ProtocolCard(
    onSendRawCommand: (String) -> Unit,
    defaultExpandedCode: Boolean = false
) {
    val palette = LocalZer0Palette.current
    val clipboard = LocalClipboardManager.current
    var showCppCode by remember(defaultExpandedCode) { mutableStateOf(defaultExpandedCode) }
    var copiedCode by remember { mutableStateOf(false) }

    val protocolRows = remember {
        listOf(
            Triple("PING", "PONG", "Semak sambungan BluetoothSerial"),
            Triple("STATUS", "Zer0-Voice:READY", "Sahkan ESP32 sedia menerima arahan"),
            Triple("LED1:ON / OFF", "GPIO 23", "Lampu satu (LED 1)"),
            Triple("LED2:ON / OFF", "GPIO 22", "Lampu dua (LED 2)"),
            Triple("LED3:ON / OFF", "GPIO 21", "Lampu tiga (LED 3)"),
            Triple("RELAY1:ON / OFF", "GPIO 19", "Geganti satu (Relay 1)"),
            Triple("RELAY2:ON / OFF", "GPIO 18", "Geganti dua (Relay 2)"),
            Triple("CHRISTMAS:ON / OFF", "GPIO 25 · Buzzer", "Lagu Krismas buzzer + beat LED1–LED3")
        )
    }

    Surface(
        shape = RoundedCornerShape(0.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(palette.surfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = "Protokol ESP32",
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Protokol ESP32 (Bluetooth SPP)",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "SerialBT(\"Zer0-Voice\") · 115200 baud · Tamat dengan \\n",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                protocolRows.forEach { (cmd, info, desc) ->
                    val isSystem = cmd == "PING" || cmd == "STATUS"
                    val key = cmd.substringBefore(":")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.surfaceElevated)
                            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = cmd,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = palette.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$info · $desc",
                                fontSize = 11.sp,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isSystem) {
                            OutlinedButton(
                                onClick = { onSendRawCommand(cmd) },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.border),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("Uji", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(
                                    onClick = { onSendRawCommand("$key:ON") },
                                    shape = RoundedCornerShape(7.dp),
                                    color = palette.accent
                                ) {
                                    Text(
                                        text = "ON",
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = palette.onAccent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                                Surface(
                                    onClick = { onSendRawCommand("$key:OFF") },
                                    shape = RoundedCornerShape(7.dp),
                                    color = palette.surface,
                                    border = BorderStroke(1.dp, palette.border)
                                ) {
                                    Text(
                                        text = "OFF",
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = palette.textSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showCppCode = !showCppCode },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.border),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1.3f)
                ) {
                    Icon(
                        imageVector = if (showCppCode) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (showCppCode) "Tutup Kod C++" else "Kod C++ ESP32 (.ino)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(ESP32_ARDUINO_CPP_SNIPPET))
                        copiedCode = true
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.border),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (copiedCode) "Disalin" else "Salin C++",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (showCppCode) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.background)
                        .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(
                        text = ESP32_ARDUINO_CPP_SNIPPET,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = palette.textPrimary
                    )
                }
            }
        }
    }
}

private const val ESP32_ARDUINO_CPP_SNIPPET = """#include "BluetoothSerial.h"

#if !defined(CONFIG_BT_ENABLED) || !defined(CONFIG_BLUEDROID_ENABLED)
#error Bluetooth is not enabled! Please run `make menuconfig` to enable it.
#endif

BluetoothSerial SerialBT;

// ============================================================
// 1. PEMETAAN PIN GPIO (LED, RELAY & BUZZER PWM)
// ============================================================
#define BT_DEVICE_NAME    "Zer0-Voice"
#define LED1_PIN          23
#define LED2_PIN          22
#define LED3_PIN          21
#define RELAY1_PIN        19
#define RELAY2_PIN        18
#define BUZZER_PIN        25
#define BUZZER_PWM_CH     0
#define BUZZER_PWM_RES    8

struct DeviceGpioMap {
  const char* key;
  uint8_t pin;
  bool isRelay;
};

const DeviceGpioMap DEVICE_MAP[] = {
  { "LED1",   LED1_PIN,   false },
  { "LED2",   LED2_PIN,   false },
  { "LED3",   LED3_PIN,   false },
  { "RELAY1", RELAY1_PIN, true  },
  { "RELAY2", RELAY2_PIN, true  }
};
const size_t DEVICE_COUNT = sizeof(DEVICE_MAP) / sizeof(DEVICE_MAP[0]);

// ============================================================
// 2. PEMAIN MELODI BUZZER PWM (ESP32 LEDC) + BEAT LED
// ============================================================
#define NOTE_REST 0
#define NOTE_C5   523
#define NOTE_D5   587
#define NOTE_E5   659
#define NOTE_F5   698
#define NOTE_G5   784

bool christmasPlaying = false;
int christmasNoteIndex = 0;
unsigned long christmasStepStartMs = 0;
bool christmasNoteActive = false;

const int CHRISTMAS_MELODY[] = {
  NOTE_E5, NOTE_E5, NOTE_E5,
  NOTE_E5, NOTE_E5, NOTE_E5,
  NOTE_E5, NOTE_G5, NOTE_C5, NOTE_D5, NOTE_E5,
  NOTE_F5, NOTE_F5, NOTE_F5, NOTE_F5,
  NOTE_F5, NOTE_E5, NOTE_E5, NOTE_E5, NOTE_E5,
  NOTE_E5, NOTE_D5, NOTE_D5, NOTE_E5, NOTE_D5, NOTE_G5,
  NOTE_REST
};

const int CHRISTMAS_DURATIONS_MS[] = {
  240, 240, 480,
  240, 240, 480,
  240, 240, 320, 160, 640,
  240, 240, 320, 160,
  240, 240, 240, 120, 120,
  240, 240, 240, 240, 480, 560,
  450
};

// Bitmask beat LED: bit 0 = LED1, bit 1 = LED2, bit 2 = LED3
const uint8_t CHRISTMAS_LED_BEAT[] = {
  0b001, 0b010, 0b111,
  0b100, 0b010, 0b111,
  0b001, 0b011, 0b110, 0b101, 0b111,
  0b010, 0b100, 0b001, 0b011,
  0b110, 0b101, 0b010, 0b001, 0b100,
  0b011, 0b110, 0b101, 0b010, 0b100, 0b111,
  0b000
};

const int CHRISTMAS_TOTAL_NOTES = sizeof(CHRISTMAS_MELODY) / sizeof(CHRISTMAS_MELODY[0]);

void initBuzzerPwm() {
#if defined(ESP_ARDUINO_VERSION_MAJOR) && ESP_ARDUINO_VERSION_MAJOR >= 3
  ledcAttach(BUZZER_PIN, 2000, BUZZER_PWM_RES);
  ledcWriteTone(BUZZER_PIN, 0);
#else
  ledcSetup(BUZZER_PWM_CH, 2000, BUZZER_PWM_RES);
  ledcAttachPin(BUZZER_PIN, BUZZER_PWM_CH);
  ledcWriteTone(BUZZER_PWM_CH, 0);
#endif
}

void playBuzzerPwmTone(int freqHz) {
#if defined(ESP_ARDUINO_VERSION_MAJOR) && ESP_ARDUINO_VERSION_MAJOR >= 3
  ledcWriteTone(BUZZER_PIN, (uint32_t)freqHz);
#else
  ledcWriteTone(BUZZER_PWM_CH, (double)freqHz);
#endif
}

void stopBuzzerPwm() {
#if defined(ESP_ARDUINO_VERSION_MAJOR) && ESP_ARDUINO_VERSION_MAJOR >= 3
  ledcWriteTone(BUZZER_PIN, 0);
  ledcWrite(BUZZER_PIN, 0);
#else
  ledcWriteTone(BUZZER_PWM_CH, 0);
  ledcWrite(BUZZER_PWM_CH, 0);
#endif
}

void applyChristmasLedBeat(uint8_t mask) {
  digitalWrite(LED1_PIN, (mask & 0b001) ? HIGH : LOW);
  digitalWrite(LED2_PIN, (mask & 0b010) ? HIGH : LOW);
  digitalWrite(LED3_PIN, (mask & 0b100) ? HIGH : LOW);
}

void startChristmasTheme() {
  christmasPlaying = true;
  christmasNoteIndex = 0;
  christmasNoteActive = false;
  christmasStepStartMs = millis();
  SerialBT.println("CHRISTMAS:ON");
}

void stopChristmasTheme() {
  christmasPlaying = false;
  christmasNoteActive = false;
  stopBuzzerPwm();
  applyChristmasLedBeat(0);
  SerialBT.println("CHRISTMAS:OFF");
}

void updateChristmasPwmPlayer() {
  if (!christmasPlaying) return;

  unsigned long now = millis();
  int noteHz = CHRISTMAS_MELODY[christmasNoteIndex];
  int durationMs = CHRISTMAS_DURATIONS_MS[christmasNoteIndex];
  const int gapMs = 55;

  if (!christmasNoteActive) {
    christmasNoteActive = true;
    christmasStepStartMs = now;
    if (noteHz > 0) {
      playBuzzerPwmTone(noteHz);
    } else {
      stopBuzzerPwm();
    }
    applyChristmasLedBeat(CHRISTMAS_LED_BEAT[christmasNoteIndex]);
  } else if (now - christmasStepStartMs >= (unsigned long)durationMs) {
    stopBuzzerPwm();
    applyChristmasLedBeat(0);
    if (now - christmasStepStartMs >= (unsigned long)(durationMs + gapMs)) {
      christmasNoteActive = false;
      christmasNoteIndex = (christmasNoteIndex + 1) % CHRISTMAS_TOTAL_NOTES;
    }
  }
}

// ============================================================
// 3. PENGENDALI SERIAL BLUETOOTH & KAWALAN GPIO
// ============================================================
String btRxBuffer = "";

void setDeviceState(const String& device, bool state) {
  for (size_t i = 0; i < DEVICE_COUNT; i++) {
    if (device == DEVICE_MAP[i].key) {
      digitalWrite(DEVICE_MAP[i].pin, state ? HIGH : LOW);
      SerialBT.println(device + String(state ? ":ON" : ":OFF"));
      return;
    }
  }
  SerialBT.println("ERROR:UNKNOWN_DEVICE");
}

void setAllDevices(bool state) {
  for (size_t i = 0; i < DEVICE_COUNT; i++) {
    digitalWrite(DEVICE_MAP[i].pin, state ? HIGH : LOW);
    SerialBT.println(String(DEVICE_MAP[i].key) + String(state ? ":ON" : ":OFF"));
  }
}

void processBluetoothCommand(String cmd) {
  cmd.trim();
  cmd.toUpperCase();
  if (cmd.isEmpty()) return;

  if (cmd == "PING") {
    SerialBT.println("PONG");
    return;
  }
  if (cmd == "STATUS") {
    SerialBT.println("Zer0-Voice:READY");
    return;
  }
  if (cmd == "CHRISTMAS:ON") {
    startChristmasTheme();
    return;
  }
  if (cmd == "CHRISTMAS:OFF") {
    stopChristmasTheme();
    return;
  }

  int separator = cmd.indexOf(':');
  if (separator < 0) {
    SerialBT.println("ERROR:INVALID_COMMAND");
    return;
  }

  String device = cmd.substring(0, separator);
  String action = cmd.substring(separator + 1);
  if (action != "ON" && action != "OFF") {
    SerialBT.println("ERROR:INVALID_ACTION");
    return;
  }

  bool turnOn = (action == "ON");
  if (device == "ALL") {
    setAllDevices(turnOn);
  } else {
    setDeviceState(device, turnOn);
  }
}

void handleBluetoothSerial() {
  while (SerialBT.available()) {
    char c = (char)SerialBT.read();
    if (c == '\n') {
      processBluetoothCommand(btRxBuffer);
      btRxBuffer = "";
    } else if (c != '\r') {
      if (btRxBuffer.length() < 80) {
        btRxBuffer += c;
      } else {
        btRxBuffer = "";
        SerialBT.println("ERROR:COMMAND_TOO_LONG");
      }
    }
  }
}

void setup() {
  Serial.begin(115200);

  for (size_t i = 0; i < DEVICE_COUNT; i++) {
    pinMode(DEVICE_MAP[i].pin, OUTPUT);
    digitalWrite(DEVICE_MAP[i].pin, LOW);
  }

  initBuzzerPwm();

  SerialBT.begin(BT_DEVICE_NAME);
  Serial.println("Zer0 Smart Voice Ready");
}

void loop() {
  handleBluetoothSerial();
  updateChristmasPwmPlayer();
}"""

@Composable
private fun ChristmasThemeCard(
    isPlaying: Boolean,
    autoScheduleEnabled: Boolean,
    onTogglePlay: () -> Unit,
    onToggleAutoSchedule: (Boolean) -> Unit
) {
    val palette = LocalZer0Palette.current
    Surface(
        shape = RoundedCornerShape(0.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, if (isPlaying) palette.accent else palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (isPlaying) palette.accent else palette.surfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Tema Krismas",
                            tint = if (isPlaying) palette.onAccent else palette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tema Krismas (25/12 · 00:00)",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isPlaying) {
                                "Aktif · Buzzer GPIO 25 & LED1–LED3 ikut beat lagu"
                            } else {
                                "Sebut \"It's Christmas\" untuk lagu buzzer + beat LED"
                            },
                            fontSize = 11.sp,
                            color = palette.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = onTogglePlay,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPlaying) palette.surfaceElevated else palette.accent,
                        contentColor = if (isPlaying) palette.accent else palette.onAccent
                    ),
                    border = if (isPlaying) BorderStroke(1.dp, palette.accent) else null,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Close else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isPlaying) "Henti" else "It's Christmas",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            HorizontalDivider(color = palette.border)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Auto-Aktif Pada Tarikh Krismas",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Ditetapkan pada 25/12 jam 00:00 secara automatik",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = palette.textSecondary
                    )
                }
                Switch(
                    checked = autoScheduleEnabled,
                    onCheckedChange = onToggleAutoSchedule,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onAccent,
                        checkedTrackColor = palette.accent
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VoiceHistoryScreenSection(
    entries: List<VoiceHistoryEntry>,
    onSetReview: (Long, AccuracyReview) -> Unit,
    onRunBenchmark: () -> Unit,
    onClear: () -> Unit
) {
    val palette = LocalZer0Palette.current
    var searchQuery by remember { mutableStateOf("") }
    var outcomeFilter by remember { mutableStateOf("ALL") } // ALL, RECOGNIZED, AI, UNRECOGNIZED
    var langFilter by remember { mutableStateOf("ALL") } // ALL, BM, EN
    var reviewFilter by remember { mutableStateOf("ALL") } // ALL, ACCURATE, INACCURATE, UNVERIFIED

    val filtered = remember(entries, searchQuery, outcomeFilter, langFilter, reviewFilter) {
        val q = searchQuery.trim().lowercase()
        entries.filter { item ->
            val matchOutcome = when (outcomeFilter) {
                "RECOGNIZED" -> item.isRecognized
                "AI" -> item.engine.contains("AI", ignoreCase = true) || item.engine.contains("llama", ignoreCase = true)
                "UNRECOGNIZED" -> !item.isRecognized
                else -> true
            }
            val matchLang = when (langFilter) {
                "BM" -> item.isMalay
                "EN" -> !item.isMalay
                else -> true
            }
            val matchReview = when (reviewFilter) {
                "ACCURATE" -> item.review == AccuracyReview.ACCURATE
                "INACCURATE" -> item.review == AccuracyReview.INACCURATE
                "UNVERIFIED" -> item.review == AccuracyReview.UNVERIFIED
                else -> true
            }
            val matchQuery = if (q.isEmpty()) {
                true
            } else {
                item.rawTranscript.lowercase().contains(q) ||
                    item.resolvedCommand.lowercase().contains(q) ||
                    item.engine.lowercase().contains(q)
            }
            matchOutcome && matchLang && matchReview && matchQuery
        }
    }

    val totalCount = filtered.size
    val recognizedCount = filtered.count { it.isRecognized }
    val recognitionPct = if (totalCount > 0) (recognizedCount * 100 / totalCount) else 0
    val reviewedItems = filtered.filter { it.review != AccuracyReview.UNVERIFIED }
    val manualAccuracyPct = if (reviewedItems.isNotEmpty()) {
        reviewedItems.count { it.review == AccuracyReview.ACCURATE } * 100 / reviewedItems.size
    } else null
    val avgLatencyMs = if (totalCount > 0) {
        filtered.sumOf { it.latencyMs } / totalCount
    } else 0L
    val sortedLatencies = filtered.map { it.latencyMs }.sorted()
    val p95LatencyMs = if (sortedLatencies.isNotEmpty()) {
        val idx = ((sortedLatencies.size * 95) / 100).coerceAtMost(sortedLatencies.lastIndex)
        sortedLatencies[idx]
    } else 0L
    val aiCount = filtered.count {
        it.engine.contains("AI", ignoreCase = true) || it.engine.contains("llama", ignoreCase = true)
    }
    val aiPct = if (totalCount > 0) (aiCount * 100 / totalCount) else 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(0.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Sejarah & Analisis Arahan Suara",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Semak ketepatan pengecaman niat (intent) & kependaman enjin tempatan",
                                fontSize = 11.sp,
                                color = palette.textSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onRunBenchmark,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1.3f)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ujian Sampel", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onClear,
                            enabled = entries.isNotEmpty(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.border),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Kosongkan", fontSize = 12.sp, color = palette.textPrimary, maxLines = 1)
                        }
                    }
                }
            }
        }

        // 4-Metric Analytics Strip
        item {
            Surface(
                shape = RoundedCornerShape(0.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HistoryKpiBox(
                            label = "Jumlah Rekod",
                            value = "$totalCount",
                            sub = "daripada ${entries.size} jumlah",
                            modifier = Modifier.weight(1f)
                        )
                        HistoryKpiBox(
                            label = "Pengecaman Niat",
                            value = "$recognitionPct%",
                            sub = manualAccuracyPct?.let { "Semakan tepat: $it%" } ?: "$recognizedCount berjaya",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HistoryKpiBox(
                            label = "Purata Latensi",
                            value = "${avgLatencyMs}ms",
                            sub = "P95: ${p95LatencyMs}ms",
                            modifier = Modifier.weight(1f)
                        )
                        HistoryKpiBox(
                            label = "Penggunaan AI NLU",
                            value = "$aiPct%",
                            sub = "$aiCount arahan llama.cpp",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Filter Controls
        item {
            Surface(
                shape = RoundedCornerShape(0.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Cari transkrip, arahan ESP32 atau enjin...", fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Padam carian", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "ALL" to "Semua Hasil",
                            "RECOGNIZED" to "Berjaya",
                            "AI" to "AI NLU",
                            "UNRECOGNIZED" to "Gagal"
                        ).forEach { (key, label) ->
                            val selected = outcomeFilter == key
                            Surface(
                                onClick = { outcomeFilter = key },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) palette.accent else palette.surfaceElevated,
                                border = BorderStroke(1.dp, if (selected) palette.accent else palette.border)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) palette.onAccent else palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("ALL" to "BM + EN", "BM" to "BM", "EN" to "EN").forEach { (key, label) ->
                            val selected = langFilter == key
                            Surface(
                                onClick = { langFilter = key },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) palette.accent else palette.surfaceElevated,
                                border = BorderStroke(1.dp, if (selected) palette.accent else palette.border)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) palette.onAccent else palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        listOf(
                            "ALL" to "Semua Semakan",
                            "ACCURATE" to "Tepat",
                            "INACCURATE" to "Salah",
                            "UNVERIFIED" to "Belum Semak"
                        ).forEach { (key, label) ->
                            val selected = reviewFilter == key
                            Surface(
                                onClick = { reviewFilter = key },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) palette.accent else palette.surfaceElevated,
                                border = BorderStroke(1.dp, if (selected) palette.accent else palette.border)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) palette.onAccent else palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(0.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Text(
                        text = if (entries.isEmpty()) {
                            "Belum ada sejarah suara direkodkan. Gunakan mikrofon atau tekan 'Ujian Sampel' di atas untuk menganalisis ketepatan & latensi."
                        } else {
                            "Tiada rekod suara sepadan dengan penapis yang dipilih."
                        },
                        fontSize = 13.sp,
                        color = palette.textSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 20.dp)
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { entry ->
                Surface(
                    shape = RoundedCornerShape(0.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${entry.timestamp} · ${if (entry.isMalay) "BM" else "EN"} · ${entry.engine}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Text(
                                text = "${entry.latencyMs} ms",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = palette.accent
                            )
                        }

                        Text(
                            text = "\"${entry.rawTranscript}\"",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textPrimary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Niat: ${entry.resolvedCommand}",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (entry.isRecognized) palette.positive else palette.warning,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val isAccurate = entry.review == AccuracyReview.ACCURATE
                                val isInaccurate = entry.review == AccuracyReview.INACCURATE
                                Surface(
                                    onClick = {
                                        onSetReview(
                                            entry.id,
                                            if (isAccurate) AccuracyReview.UNVERIFIED else AccuracyReview.ACCURATE
                                        )
                                    },
                                    shape = RoundedCornerShape(7.dp),
                                    color = if (isAccurate) palette.positive else palette.surfaceElevated,
                                    border = BorderStroke(1.dp, if (isAccurate) palette.positive else palette.border)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Tepat",
                                            tint = if (isAccurate) palette.onAccent else palette.textPrimary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Tepat",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isAccurate) palette.onAccent else palette.textPrimary
                                        )
                                    }
                                }
                                Surface(
                                    onClick = {
                                        onSetReview(
                                            entry.id,
                                            if (isInaccurate) AccuracyReview.UNVERIFIED else AccuracyReview.INACCURATE
                                        )
                                    },
                                    shape = RoundedCornerShape(7.dp),
                                    color = if (isInaccurate) palette.accent else palette.surfaceElevated,
                                    border = BorderStroke(1.dp, if (isInaccurate) palette.accent else palette.border)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Salah",
                                            tint = if (isInaccurate) palette.onAccent else palette.textSecondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Salah",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isInaccurate) palette.onAccent else palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun HistoryKpiBox(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalZer0Palette.current
    Column(
        modifier = modifier
            .background(palette.surfaceElevated)
            .border(1.dp, palette.border)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = palette.textPrimary,
            maxLines = 1
        )
        Text(
            text = sub,
            fontSize = 10.sp,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FirmwareExportScreenSection() {
    val palette = LocalZer0Palette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copiedFirmware by remember { mutableStateOf(false) }

    val saveInoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(ESP32_ARDUINO_CPP_SNIPPET.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                Toast.makeText(
                    context,
                    "Firmware Zer0_Smart_Voice_ESP32.ino berjaya disimpan",
                    Toast.LENGTH_SHORT
                ).show()
            }.onFailure { err ->
                Toast.makeText(
                    context,
                    "Gagal simpan firmware: ${err.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(0.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Eksport Firmware Arduino ESP32 C++",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Kod penuh Zer0_Smart_Voice_ESP32.ino termasuk pengendali BluetoothSerial SPP, pemain melodi buzzer LEDC PWM, dan pemetaan pin GPIO LED/Relay.",
                        fontSize = 12.sp,
                        color = palette.textSecondary
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { saveInoLauncher.launch("Zer0_Smart_Voice_ESP32.ino") },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Muat Turun .ino",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Zer0_Smart_Voice_ESP32.ino")
                                    putExtra(Intent.EXTRA_TEXT, ESP32_ARDUINO_CPP_SNIPPET)
                                }
                                context.startActivity(
                                    Intent.createChooser(sendIntent, "Kongsi Firmware ESP32")
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.border),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Kongsi .ino",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(ESP32_ARDUINO_CPP_SNIPPET))
                                copiedFirmware = true
                                Toast.makeText(
                                    context,
                                    "Kod firmware C++ disalin ke papan keratan",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.border),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Icon(
                                imageVector = if (copiedFirmware) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (copiedFirmware) "Disalin" else "Salin C++",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(0.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Ringkasan Modul Firmware",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = palette.textPrimary
                    )
                    listOf(
                        "Bluetooth Serial" to "SerialBT.begin(\"Zer0-Voice\") · 115200 baud · \\n delimiter (PING, STATUS, ALL, CHRISTMAS)",
                        "Buzzer LEDC PWM" to "GPIO 25 (Ch 0, 8-bit) · ledcAttach / ledcWriteTone serasi Core 2.x & 3.x + beat LED1–3",
                        "Pemetaan GPIO" to "LED1=23, LED2=22, LED3=21, RELAY1=19, RELAY2=18 (DEVICE_MAP[])"
                    ).forEach { (title, desc) ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.surfaceElevated)
                                .border(1.dp, palette.border)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accent
                            )
                            Text(
                                text = desc,
                                fontSize = 11.sp,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(0.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Zer0_Smart_Voice_ESP32.ino",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${ESP32_ARDUINO_CPP_SNIPPET.lines().size} baris",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = palette.textSecondary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.background)
                            .border(1.dp, palette.border)
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        Text(
                            text = ESP32_ARDUINO_CPP_SNIPPET,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
