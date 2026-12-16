package com.zer0.smartvoice.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.zer0.smartvoice.model.BluetoothDeviceInfo
import com.zer0.smartvoice.model.BluetoothStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStream
import java.util.UUID

class BluetoothSppManager(
    context: Context,
    private val onStatusChanged: (BluetoothStatus, String?, String?) -> Unit,
    private val onReconnectProgress: (Int, Int) -> Unit,
    private val onLineReceived: (String) -> Unit,
    private val onError: (String) -> Unit
) {
    companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        const val TARGET_DEVICE_NAME = "Zer0-Voice"
        const val MAX_RECONNECT_ATTEMPTS = 5
        private val RECONNECT_BACKOFF_MS = longArrayOf(2000L, 4000L, 6000L, 10000L, 15000L)
    }

    private val appContext = context.applicationContext
    private val bluetoothManager: BluetoothManager? =
        appContext.getSystemService(BluetoothManager::class.java)
    private val adapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var socket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null
    private var readerJob: Job? = null
    private var connectJob: Job? = null
    private var reconnectJob: Job? = null

    @Volatile
    private var autoReconnectEnabled: Boolean = true

    @Volatile
    private var manualDisconnect: Boolean = false

    @Volatile
    private var lastTargetAddress: String? = null

    @Volatile
    private var lastTargetName: String? = null

    @Volatile
    private var reconnectAttempt: Int = 0

    private val btSystemReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    val disconnectedAddr = device?.address
                    if (disconnectedAddr != null && disconnectedAddr == lastTargetAddress && !manualDisconnect) {
                        handleUnexpectedDrop("Sambungan Bluetooth ESP32 terputus (ACL).")
                    }
                }

                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    if (state == BluetoothAdapter.STATE_ON &&
                        autoReconnectEnabled &&
                        !manualDisconnect &&
                        socket?.isConnected != true &&
                        !lastTargetAddress.isNullOrBlank()
                    ) {
                        reconnectAttempt = 0
                        scheduleAutoReconnect(immediate = true)
                    }
                }
            }
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.registerReceiver(btSystemReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                appContext.registerReceiver(btSystemReceiver, filter)
            }
        }
    }

    fun setAutoReconnectEnabled(enabled: Boolean) {
        autoReconnectEnabled = enabled
        if (!enabled) {
            reconnectJob?.cancel()
            reconnectAttempt = 0
            onReconnectProgress(0, MAX_RECONNECT_ATTEMPTS)
        }
    }

    fun hasRequiredPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun isBluetoothAvailableAndEnabled(): Boolean {
        val btAdapter = adapter ?: return false
        return btAdapter.isEnabled
    }

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<BluetoothDeviceInfo> {
        if (!hasRequiredPermissions()) return emptyList()
        val btAdapter = adapter ?: return emptyList()
        return runCatching {
            btAdapter.bondedDevices
                .orEmpty()
                .map { device ->
                    val name = device.name ?: "Unknown Device"
                    BluetoothDeviceInfo(
                        name = name,
                        address = device.address,
                        isZer0Target = name.contains(TARGET_DEVICE_NAME, ignoreCase = true) ||
                            name.contains("Zer0", ignoreCase = true)
                    )
                }
                .sortedWith(
                    compareByDescending<BluetoothDeviceInfo> { it.isZer0Target }
                        .thenBy { it.name.lowercase() }
                )
        }.getOrDefault(emptyList())
    }

    fun connectToAddress(address: String, isReconnectAttempt: Boolean = false) {
        if (!hasRequiredPermissions()) {
            onError("Kebenaran Bluetooth diperlukan / Bluetooth permission required.")
            return
        }
        val btAdapter = adapter
        if (btAdapter == null || !btAdapter.isEnabled) {
            if (isReconnectAttempt && autoReconnectEnabled && !manualDisconnect) {
                scheduleAutoReconnect(immediate = false)
            } else {
                onStatusChanged(BluetoothStatus.ERROR, lastTargetName, address)
                onError("Bluetooth dimatikan / Bluetooth is disabled.")
            }
            return
        }

        val device: BluetoothDevice = runCatching { btAdapter.getRemoteDevice(address) }
            .getOrElse {
                onStatusChanged(BluetoothStatus.ERROR, null, null)
                onError("Alamat peranti tidak sah / Invalid device address.")
                return
            }

        manualDisconnect = false
        if (!isReconnectAttempt) {
            reconnectJob?.cancel()
            reconnectAttempt = 0
            onReconnectProgress(0, MAX_RECONNECT_ATTEMPTS)
        }

        connectJob?.cancel()
        disconnectInternal(notify = false)

        @SuppressLint("MissingPermission")
        val deviceName = runCatching { device.name }.getOrNull() ?: lastTargetName ?: address
        lastTargetAddress = address
        lastTargetName = deviceName

        onStatusChanged(
            if (isReconnectAttempt) BluetoothStatus.RECONNECTING else BluetoothStatus.CONNECTING,
            deviceName,
            address
        )

        connectJob = scope.launch {
            try {
                runCatching {
                    @SuppressLint("MissingPermission")
                    if (btAdapter.isDiscovering) btAdapter.cancelDiscovery()
                }

                var connectedSocket: BluetoothSocket? = null
                try {
                    @SuppressLint("MissingPermission")
                    val secureSocket = device.createRfcommSocketToServiceRecord(SPP_UUID)
                    secureSocket.connect()
                    connectedSocket = secureSocket
                } catch (_: IOException) {
                    @SuppressLint("MissingPermission")
                    val insecureSocket = device.createInsecureRfcommSocketToServiceRecord(SPP_UUID)
                    insecureSocket.connect()
                    connectedSocket = insecureSocket
                }

                val activeSocket = connectedSocket ?: throw IOException("Socket connection failed")
                socket = activeSocket
                outputStream = activeSocket.outputStream
                reconnectAttempt = 0

                withContext(Dispatchers.Main) {
                    onReconnectProgress(0, MAX_RECONNECT_ATTEMPTS)
                    onStatusChanged(BluetoothStatus.CONNECTED, deviceName, address)
                }

                sendCommand("STATUS")
                startReading(activeSocket)
            } catch (e: Exception) {
                disconnectInternal(notify = false)
                if (autoReconnectEnabled && !manualDisconnect) {
                    withContext(Dispatchers.Main) {
                        scheduleAutoReconnect(immediate = false)
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        onStatusChanged(BluetoothStatus.ERROR, deviceName, address)
                        onError("Gagal menyambung ke $deviceName: ${e.localizedMessage ?: "SPP Error"}")
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToPreferredZer0Device(): Boolean {
        val paired = getPairedDevices()
        val zer0 = paired.firstOrNull { it.isZer0Target } ?: return false
        connectToAddress(zer0.address)
        return true
    }

    private fun startReading(activeSocket: BluetoothSocket) {
        readerJob?.cancel()
        readerJob = scope.launch {
            try {
                val reader = BufferedReader(InputStreamReader(activeSocket.inputStream, Charsets.UTF_8))
                while (isActive && activeSocket.isConnected) {
                    val line = reader.readLine() ?: break
                    val cleaned = line.trim()
                    if (cleaned.isNotEmpty()) {
                        withContext(Dispatchers.Main) {
                            onLineReceived(cleaned)
                        }
                    }
                }
            } catch (_: IOException) {
                // Socket lost unexpectedly
            } finally {
                val wasCurrent = (socket === activeSocket)
                if (wasCurrent) {
                    handleUnexpectedDrop("Sambungan Bluetooth terputus.")
                }
            }
        }
    }

    private fun handleUnexpectedDrop(reason: String) {
        disconnectInternal(notify = false)
        if (autoReconnectEnabled && !manualDisconnect && !lastTargetAddress.isNullOrBlank()) {
            scope.launch(Dispatchers.Main) {
                scheduleAutoReconnect(immediate = false)
            }
        } else {
            scope.launch(Dispatchers.Main) {
                onStatusChanged(BluetoothStatus.DISCONNECTED, null, null)
                onError(reason)
            }
        }
    }

    private fun scheduleAutoReconnect(immediate: Boolean) {
        val targetAddr = lastTargetAddress ?: return
        if (!autoReconnectEnabled || manualDisconnect) return
        if (reconnectJob?.isActive == true) return

        if (reconnectAttempt >= MAX_RECONNECT_ATTEMPTS) {
            reconnectAttempt = 0
            onReconnectProgress(0, MAX_RECONNECT_ATTEMPTS)
            onStatusChanged(BluetoothStatus.DISCONNECTED, lastTargetName, targetAddr)
            onError("Gagal menyambung semula selepas $MAX_RECONNECT_ATTEMPTS cubaan.")
            return
        }

        val nextAttempt = reconnectAttempt + 1
        reconnectAttempt = nextAttempt
        val delayMs = if (immediate) 400L else RECONNECT_BACKOFF_MS[(nextAttempt - 1).coerceIn(0, RECONNECT_BACKOFF_MS.lastIndex)]

        onReconnectProgress(nextAttempt, MAX_RECONNECT_ATTEMPTS)
        onStatusChanged(BluetoothStatus.RECONNECTING, lastTargetName, targetAddr)

        reconnectJob = scope.launch {
            delay(delayMs)
            if (isActive && autoReconnectEnabled && !manualDisconnect && socket?.isConnected != true) {
                withContext(Dispatchers.Main) {
                    connectToAddress(targetAddr, isReconnectAttempt = true)
                }
            }
        }
    }

    fun cancelAutoReconnect() {
        manualDisconnect = true
        reconnectJob?.cancel()
        reconnectAttempt = 0
        onReconnectProgress(0, MAX_RECONNECT_ATTEMPTS)
        onStatusChanged(BluetoothStatus.DISCONNECTED, null, null)
    }

    fun sendCommand(command: String): Boolean {
        val stream = outputStream
        val activeSocket = socket
        if (stream == null || activeSocket == null || !activeSocket.isConnected) {
            return false
        }
        scope.launch {
            try {
                val payload = "${command.trim()}\n".toByteArray(Charsets.UTF_8)
                stream.write(payload)
                stream.flush()
            } catch (_: IOException) {
                handleUnexpectedDrop("Sambungan terputus semasa menghantar arahan.")
            }
        }
        return true
    }

    fun disconnect() {
        manualDisconnect = true
        reconnectJob?.cancel()
        connectJob?.cancel()
        reconnectAttempt = 0
        onReconnectProgress(0, MAX_RECONNECT_ATTEMPTS)
        disconnectInternal(notify = true)
    }

    private fun disconnectInternal(notify: Boolean) {
        readerJob?.cancel()
        readerJob = null
        runCatching { outputStream?.close() }
        runCatching { socket?.close() }
        outputStream = null
        socket = null
        if (notify) {
            scope.launch(Dispatchers.Main) {
                onStatusChanged(BluetoothStatus.DISCONNECTED, null, null)
            }
        }
    }

    fun release() {
        manualDisconnect = true
        reconnectJob?.cancel()
        connectJob?.cancel()
        disconnectInternal(notify = false)
        runCatching { appContext.unregisterReceiver(btSystemReceiver) }
        scope.cancel()
    }
}
