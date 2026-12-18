package com.zer0.smartvoice

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zer0.smartvoice.model.AppThemeMode
import com.zer0.smartvoice.ui.SettingsScreen
import com.zer0.smartvoice.ui.Zer0DashboardScreen
import com.zer0.smartvoice.ui.theme.Zer0SmartVoiceTheme
import com.zer0.smartvoice.viewmodel.Zer0ViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: Zer0ViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val context = LocalContext.current
            val lifecycleOwner = LocalLifecycleOwner.current
            var showSettings by remember { mutableStateOf(false) }

            LaunchedEffect(state.themeMode) {
                val isDark = state.themeMode != AppThemeMode.LIGHT_EMERALD
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
            }

            val requiredPermissions = buildList {
                add(Manifest.permission.RECORD_AUDIO)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    add(Manifest.permission.BLUETOOTH_CONNECT)
                    add(Manifest.permission.BLUETOOTH_SCAN)
                } else {
                    add(Manifest.permission.BLUETOOTH)
                    add(Manifest.permission.BLUETOOTH_ADMIN)
                    add(Manifest.permission.ACCESS_FINE_LOCATION)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                viewModel.refreshPairedDevices()
            }

            LaunchedEffect(Unit) {
                val missing = requiredPermissions.any { perm ->
                    ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED
                }
                if (missing) {
                    permissionLauncher.launch(requiredPermissions)
                }
            }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> viewModel.onAppForegrounded()
                        Lifecycle.Event.ON_PAUSE -> viewModel.onAppBackgrounded()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            Zer0SmartVoiceTheme(themeMode = state.themeMode) {
                if (showSettings) {
                    SettingsScreen(
                        state = state,
                        onBack = { showSettings = false },
                        onSaveWakeWord = viewModel::updateCustomWakeWord,
                        onResetWakeWord = viewModel::resetWakeWordToDefault,
                        onWakeWordToggled = viewModel::setWakeWordEnabled,
                        onBackgroundListeningToggled = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                permissionLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                            }
                            viewModel.setBackgroundListeningEnabled(enabled)
                        },
                        onTtsFeedbackToggled = viewModel::setTtsFeedbackEnabled,
                        onPreferOfflineToggled = viewModel::setPreferOfflineSpeech,
                        onInstallVoicePack = viewModel::installVoicePack,
                        onInstallTtsData = viewModel::installTtsVoiceData,
                        onAutoReconnectToggled = viewModel::setAutoReconnectEnabled,
                        onUseLlamaNluToggled = viewModel::setUseLlamaNlu,
                        onChristmasAutoScheduleToggled = viewModel::setChristmasAutoScheduleEnabled,
                        onLanguageSelected = viewModel::setVoiceLanguage,
                        onThemeSelected = viewModel::setTheme
                    )
                } else {
                    Zer0DashboardScreen(
                        state = state,
                        onToggleTheme = viewModel::toggleTheme,
                        onQuickConnectBluetooth = {
                            val missingBt = requiredPermissions.any { perm ->
                                ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED
                            }
                            if (missingBt) {
                                permissionLauncher.launch(requiredPermissions)
                            } else {
                                viewModel.quickConnectZer0()
                            }
                        },
                        onOpenDevicePicker = viewModel::openDevicePicker,
                        onCloseDevicePicker = viewModel::closeDevicePicker,
                        onSelectBluetoothDevice = viewModel::connectToDevice,
                        onDisconnectBluetooth = viewModel::disconnectBluetooth,
                        onRefreshPairedDevices = viewModel::refreshPairedDevices,
                        onToggleListening = {
                            val missingAudio = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) != PackageManager.PERMISSION_GRANTED
                            if (missingAudio) {
                                permissionLauncher.launch(requiredPermissions)
                            } else {
                                viewModel.toggleListening()
                            }
                        },
                        onDirectCommandListen = {
                            val missingAudio = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) != PackageManager.PERMISSION_GRANTED
                            if (missingAudio) {
                                permissionLauncher.launch(requiredPermissions)
                            } else {
                                viewModel.startListening(directCommand = true)
                            }
                        },
                        onLanguageSelected = viewModel::setVoiceLanguage,
                        onWakeWordToggled = viewModel::setWakeWordEnabled,
                        onBackgroundListeningToggled = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                permissionLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                            }
                            viewModel.setBackgroundListeningEnabled(enabled)
                        },
                        onTtsFeedbackToggled = viewModel::setTtsFeedbackEnabled,
                        onInstallVoicePack = viewModel::installVoicePack,
                        onEnableHybridAndListen = viewModel::enableHybridAndListen,
                        onToggleDevice = viewModel::toggleDevice,
                        onSetAllDevices = viewModel::setAllDevices,
                        onSendPing = viewModel::sendPing,
                        onSendStatus = viewModel::sendStatusQuery,
                        onSendRawCommand = viewModel::sendRawCommand,
                        onOpenAddSchedule = viewModel::openAddScheduleDialog,
                        onDismissAddSchedule = viewModel::closeAddScheduleDialog,
                        onAddSchedule = viewModel::addSchedule,
                        onToggleSchedule = viewModel::toggleScheduleEnabled,
                        onDeleteSchedule = viewModel::deleteSchedule,
                        onSetVoiceHistoryReview = viewModel::setVoiceHistoryReview,
                        onClearVoiceHistory = viewModel::clearVoiceHistory,
                        onRunVoiceBenchmark = viewModel::runVoiceBenchmarkSuite,
                        onToggleChristmasMode = viewModel::toggleChristmasMode,
                        onChristmasAutoScheduleToggled = viewModel::setChristmasAutoScheduleEnabled,
                        onDismissBanner = viewModel::clearStatusMessage,
                        onOpenSettings = { showSettings = true },
                        onCancelAutoReconnect = viewModel::cancelAutoReconnect
                    )
                }
            }
        }
    }
}
