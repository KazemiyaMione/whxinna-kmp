package com.whxinna.app.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

data class ScannedBleDevice(
    val name: String,
    val mac: String,
    val rssi: Int,
)

class WhxinnaBleManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val bluetoothManager: BluetoothManager? =
        appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val _scannedDevices = MutableStateFlow<List<ScannedBleDevice>>(emptyList())
    val scannedDevices: StateFlow<List<ScannedBleDevice>> = _scannedDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _connectedMac = MutableStateFlow<String?>(null)
    val connectedMac: StateFlow<String?> = _connectedMac.asStateFlow()

    private val _bleError = MutableStateFlow<String?>(null)
    val bleError: StateFlow<String?> = _bleError.asStateFlow()

    var onUnsolicitedEndConsume: ((String) -> Unit)? = null

    private val discoveredMap = ConcurrentHashMap<String, ScannedBleDevice>()
    private var scanJob: Job? = null
    private var activeScanner: BluetoothLeScanner? = null

    private val gattMutex = Mutex()
    private var bluetoothGatt: BluetoothGatt? = null
    private var writeCharacteristic: BluetoothGattCharacteristic? = null
    private var notifyCharacteristic: BluetoothGattCharacteristic? = null

    @Volatile
    private var connectDeferred: CompletableDeferred<Boolean>? = null

    @Volatile
    private var expectedCmdBytes: Set<Int> = emptySet()

    @Volatile
    private var notifyDeferred: CompletableDeferred<String?>? = null

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            val mac = device.address ?: return
            val advName = result.scanRecord?.deviceName
            val devName = try {
                device.name
            } catch (_: SecurityException) {
                null
            }
            val name = advName?.takeIf { it.isNotBlank() }
                ?: devName?.takeIf { it.isNotBlank() }
                ?: return
            if (!name.contains("XN", ignoreCase = true)) return

            discoveredMap[mac] = ScannedBleDevice(
                name = name,
                mac = mac,
                rssi = result.rssi,
            )
            _scannedDevices.value = discoveredMap.values.sortedByDescending { it.rssi }
        }

        override fun onScanFailed(errorCode: Int) {
            _isScanning.value = false
            _bleError.value = "蓝牙扫描失败 (错误码: $errorCode)"
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                _connectedMac.value = null
                connectDeferred?.complete(false)
                notifyDeferred?.complete(null)
                gatt.close()
                if (bluetoothGatt === gatt) {
                    bluetoothGatt = null
                    writeCharacteristic = null
                    notifyCharacteristic = null
                }
                return
            }

            if (newState == BluetoothProfile.STATE_CONNECTED) {
                gatt.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                _connectedMac.value = null
                connectDeferred?.complete(false)
                notifyDeferred?.complete(null)
                gatt.close()
                if (bluetoothGatt === gatt) {
                    bluetoothGatt = null
                    writeCharacteristic = null
                    notifyCharacteristic = null
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                connectDeferred?.complete(false)
                return
            }
            val service = gatt.getService(SERVICE_UUID)
            val writeChar = service?.getCharacteristic(WRITE_UUID)
            val readChar = service?.getCharacteristic(READ_NOTIFY_UUID)
            if (service == null || writeChar == null || readChar == null) {
                _bleError.value = "未找到住理蓝牙服务特征 (FF12/FF01/FF02)"
                connectDeferred?.complete(false)
                return
            }
            writeCharacteristic = writeChar
            notifyCharacteristic = readChar

            val notifSet = gatt.setCharacteristicNotification(readChar, true)
            if (!notifSet) {
                _connectedMac.value = gatt.device?.address
                connectDeferred?.complete(true)
                return
            }

            val cccd = readChar.getDescriptor(CCCD_UUID)
            if (cccd != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    gatt.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                } else {
                    @Suppress("DEPRECATION")
                    cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                    @Suppress("DEPRECATION")
                    gatt.writeDescriptor(cccd)
                }
            } else {
                _connectedMac.value = gatt.device?.address
                connectDeferred?.complete(true)
            }
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int,
        ) {
            if (descriptor.uuid == CCCD_UUID) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    _connectedMac.value = gatt.device?.address
                    connectDeferred?.complete(true)
                } else {
                    connectDeferred?.complete(false)
                }
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
        ) {
            handleNotificationBytes(value)
        }

        @Deprecated("Deprecated in API 33")
        @Suppress("DEPRECATION")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
        ) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                characteristic.value?.let { handleNotificationBytes(it) }
            }
        }
    }

    private fun handleNotificationBytes(bytes: ByteArray) {
        if (bytes.size < 3) return
        val hex = bytes.toHexString()
        val cmdByte = bytes[2].toInt() and 0xFF

        // Unsolicited end-consume event from device (0x06 or 0x42)
        if (cmdByte == CMD_END_EVENT_1 || cmdByte == CMD_END_EVENT_2) {
            // 如果正在等"结束消费"的响应（0x04/0x05/0x41），设备用 0x06/0x42 回执也算成功
            val pendingEnd = notifyDeferred != null &&
                expectedCmdBytes.any { it in CMD_END_CONSUME }
            if (pendingEnd) {
                notifyDeferred?.complete(hex)
                return
            }
            onUnsolicitedEndConsume?.invoke(hex)
            if (expectedCmdBytes.contains(cmdByte)) {
                notifyDeferred?.complete(hex)
            }
            return
        }

        // CRC error (0xF0)
        if (cmdByte == CMD_CRC_ERROR) {
            _bleError.value = "蓝牙指令校验失败 (CRC error)"
            notifyDeferred?.complete(null)
            return
        }

        if (expectedCmdBytes.isEmpty() || expectedCmdBytes.contains(cmdByte)) {
            notifyDeferred?.complete(hex)
        }
    }

    fun hasBlePermissions(): Boolean = requiredBlePermissions().all { perm ->
        ContextCompat.checkSelfPermission(appContext, perm) == PackageManager.PERMISSION_GRANTED
    }

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun startScan(durationMs: Long = 10_000L): Boolean {
        _bleError.value = null
        if (!hasBlePermissions()) {
            _bleError.value = "请先授予蓝牙扫描与连接权限"
            return false
        }
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _bleError.value = "请先开启手机蓝牙"
            return false
        }
        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            _bleError.value = "当前设备不支持低功耗蓝牙 (BLE)"
            return false
        }

        stopScan()
        discoveredMap.clear()
        _scannedDevices.value = emptyList()
        activeScanner = scanner

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        return try {
            scanner.startScan(null, settings, scanCallback)
            _isScanning.value = true
            scanJob = scope.launch {
                delay(durationMs)
                stopScan()
            }
            true
        } catch (e: SecurityException) {
            _bleError.value = "缺少蓝牙权限: ${e.message}"
            _isScanning.value = false
            false
        } catch (e: Exception) {
            _bleError.value = "启动蓝牙扫描失败: ${e.message}"
            _isScanning.value = false
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        scanJob?.cancel()
        scanJob = null
        if (_isScanning.value) {
            try {
                activeScanner?.stopScan(scanCallback)
            } catch (_: Exception) {
            }
            _isScanning.value = false
        }
    }

    /**
     * Connect to a Whxinna BLE device by MAC address (or BLE broadcast name if found in scan cache).
     */
    @SuppressLint("MissingPermission")
    suspend fun connect(macOrName: String, timeoutMs: Long = 8_000L): Boolean = gattMutex.withLock {
        _bleError.value = null
        if (!hasBlePermissions()) {
            _bleError.value = "请先授予蓝牙连接权限"
            return false
        }
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _bleError.value = "请先开启手机蓝牙"
            return false
        }

        stopScan()

        val targetMac = resolveMac(macOrName)
        if (targetMac == null) {
            _bleError.value = "无法解析设备蓝牙地址: $macOrName"
            return false
        }

        if (_connectedMac.value.equals(targetMac, ignoreCase = true) &&
            bluetoothGatt != null &&
            writeCharacteristic != null &&
            notifyCharacteristic != null
        ) {
            return true
        }

        disconnectInternal()

        val remoteDevice: BluetoothDevice = try {
            adapter.getRemoteDevice(targetMac.uppercase())
        } catch (e: IllegalArgumentException) {
            _bleError.value = "无效的蓝牙 MAC 地址: $targetMac"
            return false
        }

        val deferred = CompletableDeferred<Boolean>()
        connectDeferred = deferred

        bluetoothGatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            remoteDevice.connectGatt(appContext, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } else {
            remoteDevice.connectGatt(appContext, false, gattCallback)
        }

        val connected = withTimeoutOrNull(timeoutMs) { deferred.await() } ?: false
        if (!connected) {
            if (_bleError.value == null) {
                _bleError.value = "蓝牙连接超时，请靠近设备后重试"
            }
            disconnectInternal()
        }
        connected
    }

    /**
     * Write hex command to FF01 and wait for notification on FF02 matching [expectedCmdBytes].
     */
    @SuppressLint("MissingPermission")
    suspend fun writeAndAwaitResponse(
        hexCommand: String,
        expectedCmdBytes: Set<Int>,
        timeoutMs: Long = 4_000L,
        maxRetries: Int = 2,
    ): String? = gattMutex.withLock {
        val gatt = bluetoothGatt
        val writeChar = writeCharacteristic
        if (gatt == null || writeChar == null) {
            _bleError.value = "蓝牙尚未连接"
            return null
        }

        val payload = hexCommand.hexToBytes()
        if (payload.isEmpty()) {
            _bleError.value = "无效的蓝牙指令数据"
            return null
        }

        repeat(maxRetries) { attempt ->
            val deferred = CompletableDeferred<String?>()
            this.expectedCmdBytes = expectedCmdBytes
            notifyDeferred = deferred

            val writeOk = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    gatt.writeCharacteristic(
                        writeChar,
                        payload,
                        BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT,
                    ) == BluetoothGatt.GATT_SUCCESS
                } else {
                    @Suppress("DEPRECATION")
                    writeChar.value = payload
                    @Suppress("DEPRECATION")
                    writeChar.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                    @Suppress("DEPRECATION")
                    gatt.writeCharacteristic(writeChar)
                }
            } catch (e: Exception) {
                _bleError.value = "写入蓝牙特征失败: ${e.message}"
                false
            }

            if (writeOk) {
                val result = withTimeoutOrNull(timeoutMs) { deferred.await() }
                if (!result.isNullOrBlank()) {
                    this.expectedCmdBytes = emptySet()
                    notifyDeferred = null
                    return result
                }
            }

            if (attempt < maxRetries - 1) {
                delay(300L)
            }
        }

        this.expectedCmdBytes = emptySet()
        notifyDeferred = null
        if (_bleError.value == null) {
            _bleError.value = "等待蓝牙设备响应超时"
        }
        null
    }

    fun clearError() {
        _bleError.value = null
    }

    fun disconnect() {
        stopScan()
        disconnectInternal()
    }

    @SuppressLint("MissingPermission")
    private fun disconnectInternal() {
        connectDeferred?.complete(false)
        connectDeferred = null
        notifyDeferred?.complete(null)
        notifyDeferred = null
        expectedCmdBytes = emptySet()
        try {
            bluetoothGatt?.disconnect()
            bluetoothGatt?.close()
        } catch (_: Exception) {
        }
        bluetoothGatt = null
        writeCharacteristic = null
        notifyCharacteristic = null
        _connectedMac.value = null
    }

    private fun resolveMac(macOrName: String): String? {
        val trimmed = macOrName.trim()
        if (MAC_REGEX.matches(trimmed)) {
            return trimmed.uppercase()
        }
        val compact = trimmed.replace(":", "").replace("-", "")
        if (compact.length == 12 && compact.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
            return compact.chunked(2).joinToString(":").uppercase()
        }
        val matched = discoveredMap.values.firstOrNull {
            it.name.equals(trimmed, ignoreCase = true) ||
                it.mac.equals(trimmed, ignoreCase = true)
        }
        return matched?.mac
    }

    companion object {
        val SERVICE_UUID: UUID = UUID.fromString("0000ff12-0000-1000-8000-00805f9b34fb")
        val WRITE_UUID: UUID = UUID.fromString("0000ff01-0000-1000-8000-00805f9b34fb")
        val READ_NOTIFY_UUID: UUID = UUID.fromString("0000ff02-0000-1000-8000-00805f9b34fb")
        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

        // Command bytes from bleCommon.5gm-X9wz.js (byte index 2)
        val CMD_HANDSHAKE = setOf(0x01)
        val CMD_HISTORY_ORDER = setOf(0x02, 0x43)
        val CMD_START_ORDER = setOf(0x03, 0x40)
        val CMD_END_CONSUME = setOf(0x04, 0x05, 0x41)
        val CMD_SET_RATE = setOf(0x10)
        const val CMD_END_EVENT_1 = 0x06
        const val CMD_END_EVENT_2 = 0x42
        const val CMD_CRC_ERROR = 0xF0

        private val MAC_REGEX = Regex("^([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}$")

        fun requiredBlePermissions(): Array<String> =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                arrayOf(
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT,
                )
            } else {
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                )
            }

        private fun ByteArray.toHexString(): String =
            joinToString("") { "%02X".format(it.toInt() and 0xFF) }

        private fun String.hexToBytes(): ByteArray {
            val clean = trim().replace(" ", "")
            if (clean.length % 2 != 0) return ByteArray(0)
            return ByteArray(clean.length / 2) { i ->
                clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        }
    }
}
