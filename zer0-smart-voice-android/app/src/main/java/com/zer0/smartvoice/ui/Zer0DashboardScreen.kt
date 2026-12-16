package com.zer0.smartvoice.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.zer0.smartvoice.model.SmartDeviceId
import com.zer0.smartvoice.model.VoiceLanguage
import com.zer0.smartvoice.ui.theme.LocalZer0Palette
import com.zer0.smartvoice.viewmodel.Zer0UiState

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

            // 5. Protocol & Voice Log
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
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(14.dp),
        color = if (isOn) palette.accentMuted else palette.surface,
        border = BorderStroke(1.dp, if (isOn) palette.accent else palette.border)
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
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isOn) palette.accent else palette.surfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (device.isRelay) Icons.Rounded.Bolt else Icons.Rounded.Lightbulb,
                        contentDescription = device.displayName,
                        tint = if (isOn) palette.onAccent else palette.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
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
                        text = "${device.malayName} · GPIO ${device.gpioPin}",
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
                Text(
                    text = if (isOn) "ON" else "OFF",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (isOn) palette.accent else palette.textSecondary,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    tint = if (isOn) palette.accent else palette.textSecondary,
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
