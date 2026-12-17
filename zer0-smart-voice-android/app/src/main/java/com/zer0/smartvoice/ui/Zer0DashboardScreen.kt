package com.zer0.smartvoice.ui

import android.app.TimePickerDialog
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.zer0.smartvoice.model.AppThemeMode
import com.zer0.smartvoice.model.BluetoothDeviceInfo
import com.zer0.smartvoice.model.BluetoothStatus
import com.zer0.smartvoice.model.LlamaEngineStatus
import com.zer0.smartvoice.model.LogDirection
import com.zer0.smartvoice.model.LogEntry
import com.zer0.smartvoice.model.MicStatus
import com.zer0.smartvoice.model.ScheduleRule
import com.zer0.smartvoice.model.SmartDeviceId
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
    onDismissBanner: () -> Unit,
    onOpenSettings: () -> Unit,
    onCancelAutoReconnect: () -> Unit
) {
    val palette = LocalZer0Palette.current

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    )
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Zer0 Smart Voice",
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (state.themeMode == AppThemeMode.DARK_CRIMSON) {
                            "Tema Hitam-Merah-Putih · ESP32 SPP"
                        } else {
                            "Tema Putih-Hijau · ESP32 SPP"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onToggleTheme,
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (state.themeMode == AppThemeMode.DARK_CRIMSON) {
                                    Icons.Rounded.LightMode
                                } else {
                                    Icons.Rounded.DarkMode
                                },
                                contentDescription = "Tukar Tema",
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (state.themeMode == AppThemeMode.DARK_CRIMSON) "Putih-Hijau" else "Hitam-Merah",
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
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Box(
                            modifier = Modifier.padding(9.dp),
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
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                )
        ) {
            val horizontalPad = if (maxWidth < 400.dp) 8.dp else 12.dp
            val deviceChunks: List<List<SmartDeviceId>> = when {
                maxWidth >= 720.dp -> listOf(
                    listOf(SmartDeviceId.LED1, SmartDeviceId.LED2, SmartDeviceId.LED3),
                    listOf(SmartDeviceId.RELAY1, SmartDeviceId.RELAY2)
                )
                maxWidth >= 520.dp -> SmartDeviceId.entries.chunked(2)
                else -> SmartDeviceId.entries.map { listOf(it) }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            if (!state.statusMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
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

            // 2. Microphone, Wake Word "Hey Zer0" & Start/Stop Listening Control
            item {
                VoiceControlCard(
                    state = state,
                    onToggleListening = onToggleListening,
                    onDirectCommandListen = onDirectCommandListen,
                    onLanguageSelected = onLanguageSelected,
                    onWakeWordToggled = onWakeWordToggled,
                    onTtsFeedbackToggled = onTtsFeedbackToggled,
                    onInstallVoicePack = onInstallVoicePack
                )
            }

            // 3. Devices Header + Quick All On/Off
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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

            // 4. Individual Device Rows (adaptive 1/2/3-col with zero empty side slots)
            items(deviceChunks) { rowDevices ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                    onSendRawCommand = onSendRawCommand
                )
            }

            // 7. Protocol & Voice Log
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Log Komunikasi & Suara",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
            }

            if (state.logs.isEmpty()) {
                item {
                    Text(
                        text = "Belum ada log arahan.",
                        color = palette.textSecondary,
                        fontSize = 13.sp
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
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, if (isConnected || isReconnecting) palette.accent else palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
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
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, if (state.isListeningActive) palette.accent.copy(alpha = 0.7f) else palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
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

            // Wake Word & TTS Switches
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Wake Word \"${state.customWakeWord}\"",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Hanya aktif semasa aplikasi dibuka",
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
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(borderStrokeWidth, animatedBorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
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
            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
            .background(palette.surface, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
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
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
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
    onSendRawCommand: (String) -> Unit
) {
    val palette = LocalZer0Palette.current
    val clipboard = LocalClipboardManager.current
    var showCppCode by remember { mutableStateOf(false) }
    var copiedCode by remember { mutableStateOf(false) }

    val protocolRows = remember {
        listOf(
            Triple("PING", "PONG", "Semak sambungan BluetoothSerial"),
            Triple("STATUS", "Zer0-Voice:READY", "Sahkan ESP32 sedia menerima arahan"),
            Triple("LED1:ON / OFF", "GPIO 23", "Lampu satu (LED 1)"),
            Triple("LED2:ON / OFF", "GPIO 22", "Lampu dua (LED 2)"),
            Triple("LED3:ON / OFF", "GPIO 21", "Lampu tiga (LED 3)"),
            Triple("RELAY1:ON / OFF", "GPIO 19", "Geganti satu (Relay 1)"),
            Triple("RELAY2:ON / OFF", "GPIO 18", "Geganti dua (Relay 2)")
        )
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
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
BluetoothSerial SerialBT;

#define LED1 23
#define LED2 22
#define LED3 21
#define RELAY1 19
#define RELAY2 18

String input = "";

void setDevice(String device, bool state) {
  int value = state ? HIGH : LOW;
  if (device == "LED1") digitalWrite(LED1, value);
  else if (device == "LED2") digitalWrite(LED2, value);
  else if (device == "LED3") digitalWrite(LED3, value);
  else if (device == "RELAY1") digitalWrite(RELAY1, value);
  else if (device == "RELAY2") digitalWrite(RELAY2, value);
  else { SerialBT.println("ERROR:UNKNOWN_DEVICE"); return; }
  SerialBT.println(device + String(state ? ":ON" : ":OFF"));
}

void processCommand(String cmd) {
  cmd.trim(); cmd.toUpperCase();
  if (cmd == "PING") { SerialBT.println("PONG"); return; }
  if (cmd == "STATUS") { SerialBT.println("Zer0-Voice:READY"); return; }
  int sep = cmd.indexOf(':');
  if (sep < 0) { SerialBT.println("ERROR:INVALID_COMMAND"); return; }
  String dev = cmd.substring(0, sep), act = cmd.substring(sep + 1);
  if (act == "ON") setDevice(dev, true);
  else if (act == "OFF") setDevice(dev, false);
  else SerialBT.println("ERROR:INVALID_ACTION");
}

void setup() {
  Serial.begin(115200);
  int pins[] = {LED1, LED2, LED3, RELAY1, RELAY2};
  for (int p : pins) { pinMode(p, OUTPUT); digitalWrite(p, LOW); }
  SerialBT.begin("Zer0-Voice");
}

void loop() {
  while (SerialBT.available()) {
    char c = SerialBT.read();
    if (c == '\n') { processCommand(input); input = ""; }
    else if (c != '\r') input += c;
  }
}"""
