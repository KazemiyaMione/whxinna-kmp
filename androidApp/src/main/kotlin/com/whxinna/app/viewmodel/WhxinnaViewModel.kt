package com.whxinna.app.viewmodel

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.whxinna.app.BuildConfig
import com.whxinna.app.ble.ScannedBleDevice
import com.whxinna.app.ble.WhxinnaBleManager
import com.whxinna.app.data.AndroidSessionStore
import com.whxinna.app.pay.AlipayLauncher
import com.whxinna.kmp.config.RemoteConfig
import com.whxinna.kmp.config.RemoteConfigClient
import com.whxinna.kmp.model.BoundDevice
import com.whxinna.kmp.model.BuildingItem
import com.whxinna.kmp.model.ChargeRuleInfo
import com.whxinna.kmp.model.ConsumeOrder
import com.whxinna.kmp.model.DeviceInfo
import com.whxinna.kmp.model.FloorItem
import com.whxinna.kmp.model.OauthBindingItem
import com.whxinna.kmp.model.PayMethodItem
import com.whxinna.kmp.model.PendingOrderInfo
import com.whxinna.kmp.model.ProjectItem
import com.whxinna.kmp.model.RechargeQuotaItem
import com.whxinna.kmp.model.RoomItem
import com.whxinna.kmp.model.StaffCardItem
import com.whxinna.kmp.model.UserRelatedDetails
import com.whxinna.kmp.model.WalletInfo
import com.whxinna.kmp.model.WhxinnaApiException
import com.whxinna.kmp.model.WhxinnaSession
import com.whxinna.kmp.model.WithholdStatusInfo
import com.whxinna.kmp.repository.RealWhxinnaRepository
import com.whxinna.kmp.repository.WhxinnaRepository
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

data class WhxinnaUiState(
    // Auth & Session
    val session: WhxinnaSession? = null,
    val isLoading: Boolean = false,
    val isAlipayAuthing: Boolean = false,
    val needsAuthBindPhone: Boolean = false,
    val pendingAlipayAuthCode: String = "",
    val isSendingOauthCode: Boolean = false,
    val requiresCaptcha: Boolean = false,
    val captchaSvg: String = "",
    val errorMessage: String? = null,
    val statusMessage: String? = null,

    // Project Search & Bind
    val projectSearchQuery: String = "",
    val projectList: List<ProjectItem> = emptyList(),
    val historyProjects: List<ProjectItem> = emptyList(),
    val isSearchingProjects: Boolean = false,

    // Home & Wallet & Bound Devices
    val wallet: WalletInfo? = null,
    val boundDevices: List<BoundDevice> = emptyList(),
    val activeOrder: ConsumeOrder? = null,
    val isRefreshingHome: Boolean = false,

    // Device Finder (Cascade + ID/MAC + BLE)
    val buildings: List<BuildingItem> = emptyList(),
    val selectedBuilding: BuildingItem? = null,
    val floors: List<FloorItem> = emptyList(),
    val selectedFloor: FloorItem? = null,
    val rooms: List<RoomItem> = emptyList(),
    val selectedRoom: RoomItem? = null,
    val roomDevices: List<DeviceInfo> = emptyList(),
    val bathOnlyFilter: Boolean = true,
    val isLoadingFinder: Boolean = false,
    val lookupResult: DeviceInfo? = null,
    val isLookingUpDevice: Boolean = false,
    val scannedBleDevices: List<ScannedBleDevice> = emptyList(),
    val isBleScanning: Boolean = false,
    val connectedBleMac: String? = null,

    // Bath Control
    val selectedDevice: DeviceInfo? = null,
    val chargeRule: ChargeRuleInfo? = null,
    val isLoadingDeviceDetail: Boolean = false,
    val isRefreshingDeviceStatus: Boolean = false,
    val lastDeviceSyncTime: String = "",
    val isStartingBath: Boolean = false,
    val isEndingBath: Boolean = false,
    val isPollingOrder: Boolean = false,
    val lastOrderPollTime: String = "",
    val bathElapsedSeconds: Int = 0,
    val bathProcessLogs: List<String> = emptyList(),

    // Payment, Alipay, Withhold, OAuth, Cloud Cards, Recharge & Consume Records
    val payMethods: List<PayMethodItem> = emptyList(),
    val selectedPayChannel: Int? = null,
    val selectedPayChannelCode: String = "",
    val selectedCardNo: String = "",
    val withholdStatus: WithholdStatusInfo? = null,
    val pendingOrders: List<PendingOrderInfo> = emptyList(),
    val consumeRecords: List<ConsumeOrder> = emptyList(),
    val oauthBindings: List<OauthBindingItem> = emptyList(),
    val cards: List<StaffCardItem> = emptyList(),
    val userRelatedDetails: UserRelatedDetails? = null,
    val rechargeQuotas: List<RechargeQuotaItem> = emptyList(),
    val isRecharging: Boolean = false,
    val isRefreshingAccountData: Boolean = false,
    val isSubmittingAccountAction: Boolean = false,

    // About / app version / GitHub release update check
    val appVersionName: String = "",
    val appVersionCode: Int = 0,
    val isCheckingUpdate: Boolean = false,
    val remoteConfig: RemoteConfig? = null,

    // Local Profile Overrides (Privacy-friendly display name & avatar)
    val localNickname: String = "",
    val localAvatarPath: String = "",
) {
    val isLoggedIn: Boolean
        get() = session?.isLoggedIn == true

    val needsProjectBind: Boolean
        get() = isLoggedIn && session?.hasProject != true

    val maskedPhone: String
        get() {
            val raw = session?.userInfo?.phone?.trim().orEmpty()
            return when {
                raw.length == 11 -> "${raw.take(3)}****${raw.takeLast(4)}"
                raw.length >= 7 -> "${raw.take(3)}****${raw.takeLast(2)}"
                else -> raw
            }
        }

    val oauthNickname: String
        get() {
            val rawPhone = session?.userInfo?.phone?.trim().orEmpty()
            return oauthBindings
                .map { it.nickName.trim() }
                .firstOrNull { name ->
                    name.isNotBlank() &&
                        name != rawPhone &&
                        !PHONE_REGEX.matches(name)
                }
                .orEmpty()
        }

    val oauthAvatarUrl: String
        get() = oauthBindings.firstOrNull { it.avatar.isNotBlank() }?.avatar?.trim().orEmpty()

    val effectiveDisplayName: String
        get() = localNickname.trim()
            .ifBlank { oauthNickname }
            .ifBlank { maskedPhone }
            .ifBlank { "住理用户" }

    val effectiveAvatarSource: String
        get() = localAvatarPath.trim().ifBlank { oauthAvatarUrl }

    /** 远端最新版本是否比当前版本新 */
    val hasUpdateAvailable: Boolean
        get() = remoteConfig?.hasUpdate(appVersionCode) == true

    companion object {
        private val PHONE_REGEX = Regex("^1\\d{10}$")
    }

    val effectiveBalanceFen: Int
        get() = listOfNotNull(
            wallet?.effectiveTotalFen?.takeIf { it > 0 },
            userRelatedDetails?.balanceFen?.takeIf { it > 0 },
            payMethods.firstOrNull { it.effectivePayChannel == "balance" }?.balanceFen?.takeIf { it > 0 },
            session?.userInfo?.balanceFen?.takeIf { it > 0 },
        ).firstOrNull() ?: 0

    val effectiveGiftBalanceFen: Int
        get() = wallet?.giftBalanceFen ?: 0

    val effectiveCouponCount: Int
        get() = listOfNotNull(
            wallet?.cashCouponCount?.takeIf { it > 0 },
            userRelatedDetails?.cashCouponCount?.takeIf { it > 0 },
            session?.userInfo?.cashCouponCount?.takeIf { it > 0 },
        ).firstOrNull() ?: 0
}

class WhxinnaViewModel(
    private val sessionStore: AndroidSessionStore,
    private val bleManager: WhxinnaBleManager,
) : ViewModel() {

    private val repository: WhxinnaRepository = RealWhxinnaRepository()

    private val _uiState = MutableStateFlow(
        WhxinnaUiState(
            session = sessionStore.session,
            boundDevices = sessionStore.boundDevices,
            localNickname = sessionStore.localNickname,
            localAvatarPath = sessionStore.localAvatarPath,
            appVersionName = BuildConfig.VERSION_NAME,
            appVersionCode = BuildConfig.VERSION_CODE,
        ),
    )
    val uiState: StateFlow<WhxinnaUiState> = _uiState.asStateFlow()

    private var orderPollJob: Job? = null
    private var elapsedTimerJob: Job? = null
    private var idleDevicePollJob: Job? = null
    private var isBathScreenVisible: Boolean = false
    private var lastBleIsn: String = ""
    private var lastSeenProcessLog: String = ""

    init {
        repository.setDebugLogger { msg -> Log.i(TAG, msg) }
        val restored = _uiState.value.session
        if (restored != null) {
            repository.setSession(restored)
        }

        // Observe BLE flows into UiState
        viewModelScope.launch {
            bleManager.scannedDevices.collect { devices ->
                _uiState.update { it.copy(scannedBleDevices = devices) }
            }
        }
        viewModelScope.launch {
            bleManager.isScanning.collect { scanning ->
                _uiState.update { it.copy(isBleScanning = scanning) }
            }
        }
        viewModelScope.launch {
            bleManager.connectedMac.collect { mac ->
                _uiState.update { it.copy(connectedBleMac = mac) }
            }
        }
        viewModelScope.launch {
            bleManager.bleError.collect { err ->
                if (!err.isNullOrBlank()) {
                    _uiState.update { it.copy(errorMessage = err) }
                }
            }
        }

        bleManager.onUnsolicitedEndConsume = { hex ->
            val currentOrder = _uiState.value.activeOrder
            if (currentOrder != null && currentOrder.isConsuming) {
                viewModelScope.launch {
                    runCatching {
                        val ended = repository.bleEndConsumeResponse(
                            orderId = currentOrder.orderId,
                            deviceId = currentOrder.deviceId,
                            responseHex = hex,
                        )
                        appendProcessLog("收到蓝牙设备自动结束通知，正在同步订单状态...")
                        if (!ended.isConsuming && ended.status.isNotBlank()) {
                            handleOrderNonConsuming(ended)
                        } else {
                            startOrderPolling(currentOrder.orderId)
                        }
                    }
                }
            }
        }

        if (restored != null && restored.isLoggedIn) {
            if (restored.hasProject) {
                refreshHomeData()
                refreshAccountAndPayData()
            } else {
                loadHistoryProjects()
                searchProjects("")
            }
        }
    }

    // -------------------------------------------------------------------------
    // Auth & Project Bind
    // -------------------------------------------------------------------------

    fun login(phone: String, pwd: String, code: String = "") {
        val trimmedPhone = phone.trim()
        val trimmedPwd = pwd.trim()
        if (trimmedPhone.isBlank()) {
            _uiState.update { it.copy(errorMessage = "请输入手机号") }
            return
        }
        if (trimmedPwd.isBlank()) {
            _uiState.update { it.copy(errorMessage = "请输入密码") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            try {
                val session = repository.login(
                    phone = trimmedPhone,
                    pwd = trimmedPwd,
                    code = code.trim(),
                    deviceModel = Build.MODEL ?: "Android",
                    systemVersion = Build.VERSION.RELEASE ?: "14",
                )
                sessionStore.session = session
                _uiState.update {
                    it.copy(
                        session = session,
                        isLoading = false,
                        requiresCaptcha = false,
                        captchaSvg = "",
                        statusMessage = if (session.hasProject) "登录成功" else "登录成功，请绑定学校/项目",
                    )
                }
                if (session.hasProject) {
                    refreshHomeData()
                    refreshAccountAndPayData()
                } else {
                    loadHistoryProjects()
                    searchProjects("")
                }
            } catch (e: WhxinnaApiException) {
                val alreadyRequiresCaptcha = _uiState.value.requiresCaptcha
                val needCaptcha = alreadyRequiresCaptcha ||
                    e.message.contains("验证") ||
                    e.errMsg.contains("验证") ||
                    e.message.contains("CAPTCHA", ignoreCase = true) ||
                    e.errMsg.contains("CAPTCHA", ignoreCase = true) ||
                    e.errMsg.contains("code", ignoreCase = true)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        requiresCaptcha = needCaptcha,
                        errorMessage = e.message,
                    )
                }
                if (needCaptcha) {
                    refreshCaptcha(trimmedPhone)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = e.message ?: "登录失败，请检查网络")
                }
            }
        }
    }

    fun refreshCaptcha(phone: String) {
        val trimmedPhone = phone.trim()
        if (trimmedPhone.isBlank()) {
            _uiState.update { it.copy(errorMessage = "请先输入手机号再获取验证码") }
            return
        }
        viewModelScope.launch {
            try {
                val svg = repository.getLoginCode(trimmedPhone)
                _uiState.update {
                    it.copy(
                        requiresCaptcha = true,
                        captchaSvg = svg,
                        statusMessage = "已刷新图形验证码",
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(errorMessage = e.message ?: "获取验证码失败")
                }
            }
        }
    }

    fun loginWithAlipay(activity: Activity) {
        if (_uiState.value.isLoading || _uiState.value.isAlipayAuthing) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAlipayAuthing = true,
                    errorMessage = null,
                    statusMessage = null,
                )
            }
            try {
                Log.i(TAG, "Alipay login: requesting /webapi/oauth/alipay/auth_info")
                val authInfo = repository.getAlipayAuthInfo()
                if (authInfo.isBlank()) {
                    throw IllegalStateException("服务器未返回支付宝授权参数")
                }
                Log.i(TAG, "Alipay login: launching AuthTask (len=${authInfo.length})")
                val authResult = AlipayLauncher.auth(activity, authInfo)
                Log.i(TAG, "Alipay login: AuthTask success=${authResult.success}, memo=${authResult.memo}")
                if (!authResult.success || authResult.authCode.isBlank()) {
                    _uiState.update {
                        it.copy(
                            isAlipayAuthing = false,
                            errorMessage = authResult.memo.ifBlank { "支付宝授权取消或失败" },
                        )
                    }
                    return@launch
                }
                completeAlipayOauthLogin(authResult.authCode)
            } catch (e: Exception) {
                Log.e(TAG, "Alipay login failed: ${e.message}", e)
                _uiState.update {
                    it.copy(
                        isAlipayAuthing = false,
                        errorMessage = e.message ?: "支付宝登录失败",
                    )
                }
            }
        }
    }

    private suspend fun completeAlipayOauthLogin(authCode: String) {
        try {
            Log.i(TAG, "Alipay login: calling /webapi/oauth/login")
            val session = repository.oauthLogin(
                authCode = authCode,
                oauthType = "alipay_app",
                deviceModel = Build.MODEL ?: "Android",
                systemVersion = Build.VERSION.RELEASE ?: "14",
            )
            sessionStore.session = session
            Log.i(TAG, "Alipay login succeeded: user=${session.userInfo.phone}, hasProject=${session.hasProject}")
            _uiState.update {
                it.copy(
                    session = session,
                    isAlipayAuthing = false,
                    isLoading = false,
                    needsAuthBindPhone = false,
                    pendingAlipayAuthCode = "",
                    statusMessage = if (session.hasProject) "支付宝登录成功" else "支付宝登录成功，请绑定学校/项目",
                )
            }
            if (session.hasProject) {
                refreshHomeData()
                refreshAccountAndPayData()
            } else {
                loadHistoryProjects()
                searchProjects("")
            }
        } catch (e: WhxinnaApiException) {
            val msg = e.message
            val err = e.errMsg
            val needsBind = msg.contains("授权信息未找到") ||
                msg.contains("openid错误", ignoreCase = true) ||
                msg.contains("未绑定") ||
                err.contains("not_found", ignoreCase = true) ||
                err.contains("openid", ignoreCase = true) ||
                err.contains("unbind", ignoreCase = true)
            Log.e(TAG, "Alipay oauthLogin error: msg=$msg err=$err needsBind=$needsBind")
            if (needsBind) {
                _uiState.update {
                    it.copy(
                        isAlipayAuthing = false,
                        isLoading = false,
                        needsAuthBindPhone = true,
                        pendingAlipayAuthCode = authCode,
                        statusMessage = "首次使用支付宝登录，请先绑定手机号",
                        errorMessage = null,
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isAlipayAuthing = false,
                        isLoading = false,
                        errorMessage = msg.ifBlank { "支付宝登录失败" },
                    )
                }
            }
        }
    }

    fun sendOauthBindCode(phone: String) {
        val trimmedPhone = phone.trim()
        val authCode = _uiState.value.pendingAlipayAuthCode
        if (trimmedPhone.isBlank()) {
            _uiState.update { it.copy(errorMessage = "请输入手机号") }
            return
        }
        if (authCode.isBlank()) {
            _uiState.update { it.copy(errorMessage = "支付宝授权已失效，请重新点击支付宝登录") }
            return
        }
        if (_uiState.value.isSendingOauthCode) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSendingOauthCode = true, errorMessage = null) }
            try {
                repository.getOauthBindCode(
                    phone = trimmedPhone,
                    authCode = authCode,
                    oauthType = "alipay_app",
                )
                _uiState.update {
                    it.copy(
                        isSendingOauthCode = false,
                        statusMessage = "短信验证码已发送至 $trimmedPhone",
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "sendOauthBindCode failed: ${e.message}", e)
                _uiState.update {
                    it.copy(
                        isSendingOauthCode = false,
                        errorMessage = e.message ?: "发送短信验证码失败",
                    )
                }
            }
        }
    }

    fun bindPhoneByCode(phone: String, smsCode: String, password: String = "") {
        val trimmedPhone = phone.trim()
        val trimmedCode = smsCode.trim()
        val authCode = _uiState.value.pendingAlipayAuthCode
        if (trimmedPhone.isBlank() || trimmedCode.isBlank()) {
            _uiState.update { it.copy(errorMessage = "请输入手机号和短信验证码") }
            return
        }
        if (authCode.isBlank()) {
            _uiState.update { it.copy(errorMessage = "支付宝授权已失效，请重新登录") }
            return
        }
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                repository.authBindPhoneByCode(
                    phone = trimmedPhone,
                    smsCode = trimmedCode,
                    authCode = authCode,
                    password = password.trim(),
                    oauthType = "alipay_app",
                    deviceModel = Build.MODEL ?: "Android",
                    systemVersion = Build.VERSION.RELEASE ?: "14",
                )
                completeAlipayOauthLogin(authCode)
            } catch (e: Exception) {
                Log.e(TAG, "bindPhoneByCode failed: ${e.message}", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "手机号验证码绑定失败",
                    )
                }
            }
        }
    }

    fun bindPhoneByPassword(phone: String, password: String) {
        val trimmedPhone = phone.trim()
        val trimmedPwd = password.trim()
        val authCode = _uiState.value.pendingAlipayAuthCode
        if (trimmedPhone.isBlank() || trimmedPwd.isBlank()) {
            _uiState.update { it.copy(errorMessage = "请输入手机号和账号密码") }
            return
        }
        if (authCode.isBlank()) {
            _uiState.update { it.copy(errorMessage = "支付宝授权已失效，请重新登录") }
            return
        }
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                repository.authBindPhoneByPassword(
                    phone = trimmedPhone,
                    password = trimmedPwd,
                    authCode = authCode,
                    oauthType = "alipay_app",
                    deviceModel = Build.MODEL ?: "Android",
                    systemVersion = Build.VERSION.RELEASE ?: "14",
                )
                completeAlipayOauthLogin(authCode)
            } catch (e: Exception) {
                Log.e(TAG, "bindPhoneByPassword failed: ${e.message}", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "手机号密码绑定失败",
                    )
                }
            }
        }
    }

    fun cancelAuthBindPhone() {
        _uiState.update {
            it.copy(
                needsAuthBindPhone = false,
                pendingAlipayAuthCode = "",
                errorMessage = null,
            )
        }
    }

    fun logout() {
        stopOrderPolling()
        stopIdleDevicePolling()
        bleManager.disconnect()
        repository.logout()
        sessionStore.clearSession()
        lastBleIsn = ""
        lastSeenProcessLog = ""
        _uiState.update {
            WhxinnaUiState(
                boundDevices = sessionStore.boundDevices,
                statusMessage = "已退出登录",
            )
        }
    }

    fun searchProjects(query: String) {
        _uiState.update { it.copy(projectSearchQuery = query, isSearchingProjects = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val list = repository.listProjects(name = query.trim())
                _uiState.update {
                    it.copy(projectList = list, isSearchingProjects = false)
                }
            } catch (e: Exception) {
                handleError(e, fallback = "搜索学校/项目失败")
                _uiState.update { it.copy(isSearchingProjects = false) }
            }
        }
    }

    fun loadHistoryProjects() {
        val phone = _uiState.value.session?.userInfo?.phone.orEmpty()
        if (phone.isBlank()) return
        viewModelScope.launch {
            runCatching {
                val list = repository.historyProjects(phone = phone)
                _uiState.update { it.copy(historyProjects = list) }
            }
        }
    }

    fun bindProject(project: ProjectItem, referralCode: String = "") {
        val phone = _uiState.value.session?.userInfo?.phone.orEmpty()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val updatedSession = repository.bindProject(
                    phone = phone,
                    projectId = project.id,
                    referralCode = referralCode.trim(),
                )
                sessionStore.session = updatedSession
                _uiState.update {
                    it.copy(
                        session = updatedSession,
                        isLoading = false,
                        statusMessage = "已绑定 ${project.name}",
                    )
                }
                refreshHomeData()
                refreshAccountAndPayData()
            } catch (e: Exception) {
                handleError(e, fallback = "绑定项目失败")
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Home Data & Bound Devices
    // -------------------------------------------------------------------------

    fun refreshHomeData() {
        val session = _uiState.value.session ?: return
        if (!session.hasProject) return

        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingHome = true) }
            try {
                val staffId = session.userInfo.effectiveStaffId
                val primaryDeviceId = _uiState.value.selectedDevice?.deviceId
                    ?: _uiState.value.boundDevices.firstOrNull()?.deviceId.orEmpty()

                val wallet = runCatching { repository.queryStaffWallet() }.getOrNull()
                val methods = runCatching {
                    repository.queryPayMethods(deviceId = primaryDeviceId, consumeType = "bath")
                }.getOrNull()
                val details = runCatching { repository.getUserRelatedDetails(staffId = staffId) }.getOrNull()
                val oauth = runCatching { repository.queryOauthList() }.getOrNull()
                val consumingList = runCatching { repository.getStaffConsuming() }.getOrDefault(emptyList())
                val active = consumingList.firstOrNull { it.isConsuming }
                val pending = runCatching { repository.queryPendingOrders() }.getOrNull()
                val records = runCatching { repository.listConsumeRecords(staffId = staffId) }.getOrNull()

                // Refresh status for bound devices (best effort)
                val refreshedBound = _uiState.value.boundDevices.map { bound ->
                    val latest = runCatching { repository.getDeviceById(bound.deviceId) }.getOrNull()
                    if (latest != null) {
                        bound.copy(
                            deviceName = latest.deviceName.ifBlank { bound.deviceName },
                            deviceType = latest.deviceType,
                            bleMac = latest.bleMac.ifBlank { bound.bleMac },
                            bleName = latest.bleName.ifBlank { bound.bleName },
                            locationText = latest.locationText.ifBlank { bound.locationText },
                            deviceInfo = latest,
                        )
                    } else {
                        bound
                    }
                }
                sessionStore.boundDevices = refreshedBound

                _uiState.update { state ->
                    val effectiveActive = active ?: state.activeOrder?.takeIf { it.isConsuming }
                    val effectiveMethods = methods ?: state.payMethods
                    val currentMethod = effectiveMethods.firstOrNull {
                        (state.selectedPayChannelCode.isNotBlank() && it.effectivePayChannel == state.selectedPayChannelCode && it.cardNo == state.selectedCardNo) ||
                            (state.selectedPayChannel != null && it.payChannel == state.selectedPayChannel && it.cardNo == state.selectedCardNo)
                    }
                    val chosen = currentMethod
                        ?: effectiveMethods.firstOrNull { it.isDefault && it.enabled }
                        ?: effectiveMethods.firstOrNull { it.enabled }
                        ?: effectiveMethods.firstOrNull()

                    state.copy(
                        wallet = wallet ?: state.wallet,
                        payMethods = effectiveMethods,
                        selectedPayChannel = chosen?.payChannel,
                        selectedPayChannelCode = chosen?.effectivePayChannel.orEmpty(),
                        selectedCardNo = chosen?.cardNo.orEmpty(),
                        userRelatedDetails = details ?: state.userRelatedDetails,
                        oauthBindings = oauth ?: state.oauthBindings,
                        activeOrder = effectiveActive,
                        pendingOrders = pending ?: state.pendingOrders,
                        consumeRecords = records ?: state.consumeRecords,
                        boundDevices = refreshedBound,
                        lastDeviceSyncTime = currentTimeHms(),
                        bathElapsedSeconds = effectiveActive?.let {
                            maxOf(state.bathElapsedSeconds, it.durationSeconds)
                        } ?: 0,
                        isRefreshingHome = false,
                    )
                }

                val currentActive = _uiState.value.activeOrder
                if (currentActive != null && currentActive.isConsuming) {
                    if (_uiState.value.selectedDevice == null ||
                        _uiState.value.selectedDevice?.deviceId != currentActive.deviceId
                    ) {
                        runCatching { repository.getDeviceById(currentActive.deviceId) }.getOrNull()?.let { dev ->
                            _uiState.update { it.copy(selectedDevice = dev) }
                        }
                    }
                    startOrderPolling(currentActive.orderId)
                } else {
                    stopOrderPolling()
                }
            } catch (e: Exception) {
                handleError(e, fallback = "刷新主页数据失败")
                _uiState.update { it.copy(isRefreshingHome = false) }
            }
        }
    }

    fun isDeviceBound(deviceId: String): Boolean =
        _uiState.value.boundDevices.any { it.deviceId == deviceId }

    fun bindDevice(device: DeviceInfo) {
        val existing = _uiState.value.boundDevices
        val newEntry = device.toBoundDevice()
        val updated = listOf(newEntry) + existing.filterNot { it.deviceId == device.deviceId }
        sessionStore.boundDevices = updated
        _uiState.update {
            it.copy(
                boundDevices = updated,
                statusMessage = "已绑定常用设备：${device.deviceName.ifBlank { device.deviceId }}",
            )
        }
    }

    fun unbindDevice(deviceId: String) {
        val updated = _uiState.value.boundDevices.filterNot { it.deviceId == deviceId }
        sessionStore.boundDevices = updated
        _uiState.update {
            it.copy(
                boundDevices = updated,
                statusMessage = "已解绑设备 $deviceId",
            )
        }
    }

    fun selectBoundDeviceForBath(bound: BoundDevice) {
        val fallbackDevice = bound.deviceInfo ?: DeviceInfo(
            deviceId = bound.deviceId,
            deviceName = bound.deviceName,
            deviceType = bound.deviceType,
            bleMac = bound.bleMac,
            bleName = bound.bleName,
            roomName = bound.locationText,
        )
        selectDeviceForBath(fallbackDevice)
    }

    fun selectDeviceForBath(device: DeviceInfo) {
        val updatedBound = _uiState.value.boundDevices.map { b ->
            if (b.deviceId == device.deviceId) {
                b.copy(lastUsedAt = System.currentTimeMillis(), deviceInfo = device)
            } else {
                b
            }
        }
        sessionStore.boundDevices = updatedBound

        _uiState.update {
            it.copy(
                selectedDevice = device,
                boundDevices = updatedBound,
                chargeRule = null,
                isLoadingDeviceDetail = true,
                errorMessage = null,
            )
        }
        refreshSelectedDevice()
        refreshPayMethods(device.deviceId)
        maybeStartIdleDevicePolling()
    }

    fun clearSelectedDevice() {
        _uiState.update {
            it.copy(selectedDevice = null, chargeRule = null)
        }
    }

    // -------------------------------------------------------------------------
    // Device Finder (Building -> Floor -> Room, ID/MAC Lookup, BLE Scan)
    // -------------------------------------------------------------------------

    fun loadBuildings() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingFinder = true, errorMessage = null) }
            try {
                val list = repository.listBuildings()
                _uiState.update {
                    it.copy(
                        buildings = list,
                        isLoadingFinder = false,
                    )
                }
                if (list.isNotEmpty() && _uiState.value.selectedBuilding == null) {
                    selectBuilding(list.first())
                }
            } catch (e: Exception) {
                handleError(e, fallback = "加载楼栋列表失败")
                _uiState.update { it.copy(isLoadingFinder = false) }
            }
        }
    }

    fun selectBuilding(building: BuildingItem) {
        _uiState.update {
            it.copy(
                selectedBuilding = building,
                floors = emptyList(),
                selectedFloor = null,
                rooms = emptyList(),
                selectedRoom = null,
                roomDevices = emptyList(),
                isLoadingFinder = true,
                errorMessage = null,
            )
        }
        viewModelScope.launch {
            try {
                val floors = repository.listFloors(building.id)
                _uiState.update { it.copy(floors = floors, isLoadingFinder = false) }
                if (floors.isNotEmpty()) {
                    selectFloor(floors.first())
                }
            } catch (e: Exception) {
                handleError(e, fallback = "加载楼层失败")
                _uiState.update { it.copy(isLoadingFinder = false) }
            }
        }
    }

    fun selectFloor(floor: FloorItem) {
        _uiState.update {
            it.copy(
                selectedFloor = floor,
                rooms = emptyList(),
                selectedRoom = null,
                roomDevices = emptyList(),
                isLoadingFinder = true,
                errorMessage = null,
            )
        }
        viewModelScope.launch {
            try {
                val rooms = repository.listRooms(floor.id)
                _uiState.update { it.copy(rooms = rooms, isLoadingFinder = false) }
                if (rooms.isNotEmpty()) {
                    selectRoom(rooms.first())
                }
            } catch (e: Exception) {
                handleError(e, fallback = "加载房间失败")
                _uiState.update { it.copy(isLoadingFinder = false) }
            }
        }
    }

    fun selectRoom(room: RoomItem) {
        _uiState.update {
            it.copy(
                selectedRoom = room,
                roomDevices = emptyList(),
                isLoadingFinder = true,
                errorMessage = null,
            )
        }
        fetchDevicesForCurrentRoom()
    }

    fun toggleBathOnlyFilter(bathOnly: Boolean) {
        if (_uiState.value.bathOnlyFilter == bathOnly) return
        _uiState.update { it.copy(bathOnlyFilter = bathOnly) }
        fetchDevicesForCurrentRoom()
    }

    private fun fetchDevicesForCurrentRoom() {
        val state = _uiState.value
        val buildingId = state.selectedBuilding?.id.orEmpty()
        val floorId = state.selectedFloor?.id.orEmpty()
        val roomId = state.selectedRoom?.id.orEmpty()
        if (roomId.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingFinder = true) }
            try {
                val typeParam = if (state.bathOnlyFilter) "bath" else ""
                val devices = repository.listRoomDevices(
                    buildingId = buildingId,
                    floorId = floorId,
                    roomId = roomId,
                    type = typeParam,
                )
                _uiState.update {
                    it.copy(roomDevices = devices, isLoadingFinder = false)
                }
            } catch (e: Exception) {
                handleError(e, fallback = "加载房间设备失败")
                _uiState.update { it.copy(isLoadingFinder = false) }
            }
        }
    }

    fun lookupDeviceById(deviceId: String) {
        val trimmed = deviceId.trim()
        if (trimmed.isBlank()) {
            _uiState.update { it.copy(errorMessage = "请输入设备编号") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLookingUpDevice = true, lookupResult = null, errorMessage = null) }
            try {
                val device = repository.getDeviceById(trimmed)
                _uiState.update {
                    it.copy(
                        lookupResult = device,
                        isLookingUpDevice = false,
                        statusMessage = "已找到设备：${device.deviceName.ifBlank { device.deviceId }}",
                    )
                }
            } catch (e: Exception) {
                handleError(e, fallback = "未找到编号为 $trimmed 的设备")
                _uiState.update { it.copy(isLookingUpDevice = false) }
            }
        }
    }

    fun lookupDeviceByMac(mac: String) {
        val trimmed = mac.trim()
        if (trimmed.isBlank()) {
            _uiState.update { it.copy(errorMessage = "请输入蓝牙 MAC 地址") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLookingUpDevice = true, lookupResult = null, errorMessage = null) }
            try {
                val device = repository.getDeviceByMac(trimmed)
                _uiState.update {
                    it.copy(
                        lookupResult = device,
                        isLookingUpDevice = false,
                        statusMessage = "已找到蓝牙设备：${device.deviceName.ifBlank { device.deviceId }}",
                    )
                }
            } catch (e: Exception) {
                handleError(e, fallback = "未找到 MAC 为 $trimmed 的设备")
                _uiState.update { it.copy(isLookingUpDevice = false) }
            }
        }
    }

    fun clearLookupResult() {
        _uiState.update { it.copy(lookupResult = null) }
    }

    fun startBleScan() {
        bleManager.startScan()
    }

    fun stopBleScan() {
        bleManager.stopScan()
        _uiState.update { it.copy(isBleScanning = false) }
    }

    // -------------------------------------------------------------------------
    // Bath Control (GPRS & BLE Start / Poll / End / Force End — H5 Parity)
    // -------------------------------------------------------------------------

    fun refreshSelectedDevice() {
        val deviceId = _uiState.value.selectedDevice?.deviceId ?: return
        val staffGroupId = _uiState.value.session?.userInfo?.staffGroupId.orEmpty()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDeviceDetail = true) }
            try {
                val latest = runCatching { repository.getDeviceById(deviceId) }.getOrNull()
                val rule = runCatching { repository.getDeviceChargeRule(deviceId, staffGroupId) }.getOrNull()
                _uiState.update { state ->
                    state.copy(
                        selectedDevice = latest ?: state.selectedDevice,
                        chargeRule = rule ?: state.chargeRule,
                        lastDeviceSyncTime = if (latest != null) currentTimeHms() else state.lastDeviceSyncTime,
                        isLoadingDeviceDetail = false,
                    )
                }
            } catch (e: Exception) {
                handleError(e, fallback = "获取设备详情失败")
                _uiState.update { it.copy(isLoadingDeviceDetail = false) }
            }
        }
    }

    fun refreshDeviceStatus(deviceId: String) {
        val trimmedId = deviceId.trim()
        if (trimmedId.isBlank() || _uiState.value.isRefreshingDeviceStatus) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingDeviceStatus = true) }
            try {
                val latest = repository.refreshDeviceStatus(trimmedId)
                val updatedBound = _uiState.value.boundDevices.map { bound ->
                    if (bound.deviceId == trimmedId) {
                        bound.copy(
                            deviceName = latest.deviceName.ifBlank { bound.deviceName },
                            deviceType = latest.deviceType,
                            bleMac = latest.bleMac.ifBlank { bound.bleMac },
                            bleName = latest.bleName.ifBlank { bound.bleName },
                            locationText = latest.locationText.ifBlank { bound.locationText },
                            deviceInfo = latest,
                        )
                    } else {
                        bound
                    }
                }
                sessionStore.boundDevices = updatedBound
                _uiState.update { state ->
                    state.copy(
                        selectedDevice = if (state.selectedDevice?.deviceId == trimmedId) latest else state.selectedDevice,
                        boundDevices = updatedBound,
                        lastDeviceSyncTime = currentTimeHms(),
                        isRefreshingDeviceStatus = false,
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "refreshDeviceStatus($trimmedId) failed: ${e.message}")
                _uiState.update { it.copy(isRefreshingDeviceStatus = false) }
            }
        }
    }

    fun setBathScreenVisible(visible: Boolean) {
        isBathScreenVisible = visible
        if (visible) {
            maybeStartIdleDevicePolling()
        } else {
            stopIdleDevicePolling()
        }
    }

    private fun maybeStartIdleDevicePolling() {
        stopIdleDevicePolling()
        if (!isBathScreenVisible) return
        val state = _uiState.value
        if (state.selectedDevice == null || state.activeOrder != null) return

        idleDevicePollJob = viewModelScope.launch {
            while (isActive && isBathScreenVisible) {
                val cur = _uiState.value
                val dev = cur.selectedDevice
                if (dev == null || cur.activeOrder != null) break
                runCatching {
                    val latest = repository.refreshDeviceStatus(dev.deviceId)
                    val updatedBound = _uiState.value.boundDevices.map { b ->
                        if (b.deviceId == dev.deviceId) b.copy(deviceInfo = latest) else b
                    }
                    sessionStore.boundDevices = updatedBound
                    _uiState.update { s ->
                        s.copy(
                            selectedDevice = if (s.selectedDevice?.deviceId == dev.deviceId) latest else s.selectedDevice,
                            boundDevices = updatedBound,
                            lastDeviceSyncTime = currentTimeHms(),
                        )
                    }
                }
                delay(10_000L)
            }
        }
    }

    private fun stopIdleDevicePolling() {
        idleDevicePollJob?.cancel()
        idleDevicePollJob = null
    }

    fun startBath() {
        val device = _uiState.value.selectedDevice
        if (device == null) {
            _uiState.update { it.copy(errorMessage = "请先选择洗浴设备") }
            return
        }
        if (_uiState.value.isStartingBath || _uiState.value.isEndingBath) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isStartingBath = true,
                    errorMessage = null,
                    statusMessage = null,
                    bathProcessLogs = emptyList(),
                )
            }
            lastSeenProcessLog = ""
            try {
                val order = if (device.isBleDevice) {
                    startBleBathFlow(device)
                } else {
                    startGprsBathFlow(device)
                }

                // Ensure order carries deviceId even if server returned minimal payload
                val normalizedOrder = order.copy(
                    deviceId = order.deviceId.ifBlank { device.deviceId },
                    deviceName = order.deviceName.ifBlank { device.deviceName },
                    status = order.status.ifBlank { "consuming" },
                    netType = if (order.netType != 0) order.netType else device.preferredConsumeNetType,
                )

                _uiState.update {
                    it.copy(
                        activeOrder = normalizedOrder,
                        isStartingBath = false,
                        bathElapsedSeconds = normalizedOrder.durationSeconds,
                        statusMessage = "洗浴已开启，祝您洗浴愉快",
                    )
                }
                startOrderPolling(normalizedOrder.orderId)
                refreshSelectedDevice()
            } catch (e: Exception) {
                handleError(e, fallback = "开启洗浴失败")
                appendProcessLog("开启失败：${e.message ?: "未知错误"}")
                _uiState.update { it.copy(isStartingBath = false) }
            }
        }
    }

    private fun resolveSelectedPayChannelCode(state: WhxinnaUiState): String {
        if (state.selectedPayChannelCode.isNotBlank()) return state.selectedPayChannelCode
        val matched = state.payMethods.firstOrNull {
            state.selectedPayChannel != null &&
                it.payChannel == state.selectedPayChannel &&
                it.cardNo == state.selectedCardNo
        } ?: state.payMethods.firstOrNull {
            state.selectedPayChannel != null && it.payChannel == state.selectedPayChannel
        }
        return matched?.effectivePayChannel.orEmpty()
    }

    private suspend fun startGprsBathFlow(device: DeviceInfo): ConsumeOrder {
        val state = _uiState.value
        val staffId = state.session?.userInfo?.effectiveStaffId.orEmpty()
        var consumeNetType = device.preferredConsumeNetType
        val payChannelCode = resolveSelectedPayChannelCode(state)
        val cardNo = state.selectedCardNo.trim()

        val payExtras = buildMap<String, Any?> {
            if (payChannelCode.isNotBlank()) put("pay_channel", payChannelCode)
            if (cardNo.isNotBlank()) put("card_no", cardNo)
        }

        Log.i(TAG, "startGprsBathFlow: deviceId=${device.deviceId}, netType=$consumeNetType, modules=${device.netModules}, payChannel='$payChannelCode'")
        appendProcessLog("1/3 正在查询网络设备在线状态 (net_type=$consumeNetType)...")
        try {
            repository.collectGprsDeviceStatus(
                deviceId = device.deviceId,
                staffId = staffId,
                netType = consumeNetType,
                extraParams = payExtras,
            )
        } catch (firstErr: Exception) {
            // Mirror H5 index.B8zC7RFC.js dn(): if net_module includes 7, fallback to net_type=7 once
            if (consumeNetType != 7 && device.netModules.contains(7)) {
                Log.w(TAG, "collectGprsDeviceStatus failed on netType=$consumeNetType (${firstErr.message}), retrying with netType=7")
                appendProcessLog("主通道 $consumeNetType 无响应，正在切换至通道 7 重试...")
                consumeNetType = 7
                repository.collectGprsDeviceStatus(
                    deviceId = device.deviceId,
                    staffId = staffId,
                    netType = 7,
                    extraParams = payExtras,
                )
            } else {
                throw firstErr
            }
        }

        appendProcessLog("2/3 正在下发远程开阀指令并创建洗浴订单...")
        val params = buildMap<String, Any?> {
            put("device_id", device.deviceId)
            put("send_to_device", 1)
            put("staff_id", staffId)
            put("act", "consume")
            put("net_type", consumeNetType)
            put("port_name", 0)
            put("type", "bath")
            putAll(payExtras)
        }
        val order = repository.createConsumeOrder(params)
        Log.i(TAG, "startGprsBathFlow: order created orderId=${order.orderId}, deviceId=${order.deviceId}, status=${order.status}")
        appendProcessLog("3/3 订单 ${order.orderId} 已创建，开始实时轮询状态")
        return order
    }

    private suspend fun startBleBathFlow(device: DeviceInfo): ConsumeOrder {
        val state = _uiState.value
        val staffId = state.session?.userInfo?.effectiveStaffId.orEmpty()
        val bleTarget = device.bleMac.ifBlank { device.bleName }
        val payChannelCode = resolveSelectedPayChannelCode(state)
        val cardNo = state.selectedCardNo.trim()

        appendProcessLog("1/5 正在连接蓝牙花洒 ($bleTarget)...")
        val connected = bleManager.connect(bleTarget)
        if (!connected) {
            throw IllegalStateException(bleManager.bleError.value ?: "蓝牙连接失败")
        }

        appendProcessLog("2/5 正在向服务器请求蓝牙握手指令...")
        val handshake = repository.bleCreateHandShakeCmd(device.deviceId, device.bleMac)
        val handshakeRespHex = bleManager.writeAndAwaitResponse(
            hexCommand = handshake.cmd,
            expectedCmdBytes = WhxinnaBleManager.CMD_HANDSHAKE,
        ) ?: throw IllegalStateException(bleManager.bleError.value ?: "蓝牙握手无响应")

        appendProcessLog("3/5 正在校验蓝牙握手响应...")
        val hsJson = repository.bleHeartSharkResponse(device.deviceId, handshakeRespHex)
        val hsObj = hsJson as? JsonObject
        val isn = hsObj?.get("isn")?.jsonPrimitive?.contentOrNull.orEmpty()
        val rateCmd = hsObj?.get("ratecmd")?.jsonPrimitive?.contentOrNull.orEmpty()
        lastBleIsn = isn

        if (rateCmd.isNotBlank()) {
            appendProcessLog("下发蓝牙费率配置...")
            bleManager.writeAndAwaitResponse(
                hexCommand = rateCmd,
                expectedCmdBytes = WhxinnaBleManager.CMD_SET_RATE,
            )
        }

        appendProcessLog("4/5 正在创建洗浴订单并获取开阀指令...")
        val params = buildMap<String, Any?> {
            put("device_id", device.deviceId)
            put("staff_id", staffId)
            put("net_type", 4)
            put("type", "bath")
            if (isn.isNotBlank()) put("isn", isn)
            if (payChannelCode.isNotBlank()) put("pay_channel", payChannelCode)
            if (cardNo.isNotBlank()) put("card_no", cardNo)
        }
        val order = repository.createConsumeOrder(params)

        appendProcessLog("5/5 正在写入蓝牙开阀指令并确认...")
        if (order.bleStartCmd.isNotBlank()) {
            val startRespHex = bleManager.writeAndAwaitResponse(
                hexCommand = order.bleStartCmd,
                expectedCmdBytes = WhxinnaBleManager.CMD_START_ORDER,
            ) ?: throw IllegalStateException(bleManager.bleError.value ?: "蓝牙开阀指令无响应")

            repository.bleStartConsumeResponse(
                orderId = order.orderId,
                deviceId = device.deviceId,
                responseHex = startRespHex,
            )
        }
        appendProcessLog("蓝牙开阀成功，订单 ${order.orderId} 进行中")
        return order
    }

    /**
     * Mirrors H5 `index.Dsr0DzCE.js` `Na() / Ha() / Ta() / Ra()`:
     * - Always sends the ORDER's `order_id` and `device_id`.
     * - Never clears `activeOrder` optimistically or on error; keeps 3s polling until server confirms
     *   a non-`consuming` status.
     * - On failure (except `"设备繁忙,请稍后重试"`), if the device has multiple `netModules`,
     *   re-fetches the order and retries once on the alternate module (BLE only if module == 4).
     */
    fun endBath() {
        val order = _uiState.value.activeOrder ?: return
        if (_uiState.value.isEndingBath || _uiState.value.isStartingBath) return

        val orderId = order.orderId
        val orderDeviceId = order.deviceId.ifBlank { _uiState.value.selectedDevice?.deviceId.orEmpty() }
        if (orderId.isBlank() || orderDeviceId.isBlank()) {
            _uiState.update { it.copy(errorMessage = "订单缺少编号或设备ID，无法结束") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isEndingBath = true, errorMessage = null) }
            stopOrderPolling()

            val device = _uiState.value.selectedDevice?.takeIf { it.deviceId == orderDeviceId }
                ?: runCatching { repository.getDeviceById(orderDeviceId) }.getOrNull()
                    ?.also { fetched -> _uiState.update { it.copy(selectedDevice = fetched) } }

            val initialNetType = when {
                order.netType != 0 -> order.netType
                device != null -> device.preferredConsumeNetType
                else -> 1
            }
            Log.i(TAG, "endBath: orderId=$orderId, orderDeviceId=$orderDeviceId, initialNetType=$initialNetType, modules=${device?.netModules}")

            try {
                val resultOrder = executeStopViaModule(
                    orderId = orderId,
                    deviceId = orderDeviceId,
                    device = device,
                    netType = initialNetType,
                )
                Log.i(TAG, "endBath succeeded: orderId=$orderId, returnedStatus=${resultOrder.status}")
                onStopRequestSucceeded(orderId, resultOrder)
            } catch (firstError: Exception) {
                val firstMsg = firstError.message.orEmpty()
                Log.e(TAG, "endBath attempt 1 failed (netType=$initialNetType): $firstMsg", firstError)
                val modules = device?.netModules.orEmpty()
                val otherModule = if (modules.size > 1 && firstMsg != "设备繁忙,请稍后重试") {
                    modules.firstOrNull { it != initialNetType }
                } else {
                    null
                }

                if (otherModule != null) {
                    appendProcessLog("通道 $initialNetType 结束失败 ($firstMsg)，正在查询订单并切换至通道 $otherModule 重试...")
                    try {
                        val refetched = repository.getBillDetailById(orderId)
                        if (!refetched.isConsuming && refetched.status.isNotBlank()) {
                            handleOrderNonConsuming(refetched)
                            _uiState.update { it.copy(isEndingBath = false) }
                            return@launch
                        }
                        val retryResult = executeStopViaModule(
                            orderId = orderId,
                            deviceId = orderDeviceId,
                            device = device,
                            netType = otherModule,
                        )
                        onStopRequestSucceeded(orderId, retryResult)
                        return@launch
                    } catch (retryError: Exception) {
                        handleError(retryError, fallback = firstMsg.ifBlank { "结束洗浴失败，请稍后重试" })
                        appendProcessLog("备用通道 $otherModule 结束失败：${retryError.message ?: "未知错误"}")
                    }
                } else {
                    handleError(firstError, fallback = "结束洗浴失败，请稍后重试")
                    appendProcessLog("结束失败：${firstMsg.ifBlank { "未知错误" }}")
                }

                // Never clear activeOrder on failure — keep polling and leave button enabled for retry
                _uiState.update { it.copy(isEndingBath = false) }
                if (_uiState.value.activeOrder != null) {
                    startOrderPolling(orderId)
                }
            }
        }
    }

    private suspend fun executeStopViaModule(
        orderId: String,
        deviceId: String,
        device: DeviceInfo?,
        netType: Int,
    ): ConsumeOrder {
        return if (netType == 4) {
            appendProcessLog("正在通过蓝牙通道结束洗浴...")
            val bleTarget = device?.bleMac?.takeIf { it.isNotBlank() }
                ?: device?.bleName?.takeIf { it.isNotBlank() }
                ?: _uiState.value.activeOrder?.bleMac.orEmpty()
            if (bleManager.connectedMac.value == null && bleTarget.isNotBlank()) {
                val connected = bleManager.connect(bleTarget)
                if (!connected) {
                    throw IllegalStateException(bleManager.bleError.value ?: "蓝牙重连失败")
                }
            }
            val endCmd = repository.bleCreateEndConsumeCmd(
                orderId = orderId,
                deviceId = deviceId,
                extraParams = if (lastBleIsn.isNotBlank()) mapOf("isn" to lastBleIsn) else emptyMap(),
            )
            val endRespHex = bleManager.writeAndAwaitResponse(
                hexCommand = endCmd.cmd,
                expectedCmdBytes = WhxinnaBleManager.CMD_END_CONSUME,
            ) ?: throw IllegalStateException(bleManager.bleError.value ?: "蓝牙关阀无响应，请重试或尝试强制结束")
            val result = repository.bleEndConsumeResponse(
                orderId = orderId,
                deviceId = deviceId,
                responseHex = endRespHex,
            )
            bleManager.disconnect()
            result
        } else {
            appendProcessLog("正在通过网络通道 ($netType) 发送远程结束洗浴指令...")
            repository.remoteEndConsumeOrder(orderId = orderId, deviceId = deviceId)
        }
    }

    private suspend fun onStopRequestSucceeded(orderId: String, returnedOrder: ConsumeOrder) {
        if (!returnedOrder.isConsuming && returnedOrder.status.isNotBlank()) {
            handleOrderNonConsuming(returnedOrder)
            _uiState.update { it.copy(isEndingBath = false) }
            return
        }
        // Server accepted the stop command, but order status is still not confirmed non-consuming.
        // Immediately check bill detail once; if still consuming, keep polling every 3s.
        appendProcessLog("结束指令已下发，正在等待服务器确认结算...")
        val checked = runCatching { repository.getBillDetailById(orderId) }.getOrNull()
        if (checked != null && !checked.isConsuming && checked.status.isNotBlank()) {
            handleOrderNonConsuming(checked)
            _uiState.update { it.copy(isEndingBath = false) }
        } else {
            _uiState.update {
                it.copy(
                    activeOrder = checked ?: it.activeOrder,
                    isEndingBath = false,
                    statusMessage = "已发送结束指令，等待设备关阀结算...",
                )
            }
            startOrderPolling(orderId)
        }
    }

    fun forceEndBath() {
        val order = _uiState.value.activeOrder ?: return
        if (_uiState.value.isEndingBath || _uiState.value.isStartingBath) return

        val orderId = order.orderId
        viewModelScope.launch {
            _uiState.update { it.copy(isEndingBath = true, errorMessage = null) }
            stopOrderPolling()
            try {
                Log.i(TAG, "forceEndBath: orderId=$orderId")
                appendProcessLog("正在执行强制结束洗浴...")
                val result = repository.forceEndConsumeOrder(orderId)
                Log.i(TAG, "forceEndBath returned: orderId=$orderId, status=${result.status}")
                bleManager.disconnect()
                onStopRequestSucceeded(orderId, result)
            } catch (e: Exception) {
                Log.e(TAG, "forceEndBath failed: ${e.message}", e)
                handleError(e, fallback = "强制结束洗浴失败")
                appendProcessLog("强制结束失败：${e.message ?: "未知错误"}")
                _uiState.update { it.copy(isEndingBath = false) }
                if (_uiState.value.activeOrder != null) {
                    startOrderPolling(orderId)
                }
            }
        }
    }

    private fun startOrderPolling(orderId: String) {
        if (orderId.isBlank()) return
        stopIdleDevicePolling()
        orderPollJob?.cancel()
        elapsedTimerJob?.cancel()
        _uiState.update { it.copy(isPollingOrder = true) }

        elapsedTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000L)
                val active = _uiState.value.activeOrder
                if (active != null && active.isConsuming) {
                    _uiState.update { it.copy(bathElapsedSeconds = it.bathElapsedSeconds + 1) }
                } else {
                    break
                }
            }
        }

        orderPollJob = viewModelScope.launch {
            while (isActive) {
                delay(3_000L)
                try {
                    val latest = repository.getBillDetailById(orderId)
                    val syncAt = currentTimeHms()
                    Log.i(TAG, "poll orderId=$orderId status=${latest.status} payMoneyFen=${latest.effectivePayMoneyFen} duration=${latest.durationSeconds}")
                    if (latest.processLog.isNotBlank() && latest.processLog != lastSeenProcessLog) {
                        lastSeenProcessLog = latest.processLog
                        appendProcessLog(latest.processLog)
                    }
                    if (!latest.isConsuming && latest.status.isNotBlank()) {
                        _uiState.update { it.copy(lastOrderPollTime = syncAt) }
                        handleOrderNonConsuming(latest)
                        break
                    } else {
                        _uiState.update { state ->
                            state.copy(
                                activeOrder = latest,
                                lastOrderPollTime = syncAt,
                                bathElapsedSeconds = maxOf(state.bathElapsedSeconds, latest.durationSeconds),
                            )
                        }
                    }
                } catch (e: WhxinnaApiException) {
                    Log.e(TAG, "poll error orderId=$orderId: ${e.message}")
                    if (e.requiresLogout) {
                        handleError(e, fallback = "登录已过期")
                        break
                    }
                    // Keep polling on transient errors
                } catch (e: Exception) {
                    Log.e(TAG, "poll transient error orderId=$orderId: ${e.message}")
                    // Keep polling on transient network errors
                }
            }
        }
    }

    private fun handleOrderNonConsuming(finalOrder: ConsumeOrder) {
        stopOrderPolling()
        bleManager.disconnect()
        val amountYuan = finalOrder.effectivePayMoneyFen / 100.0
        val summary = when {
            finalOrder.isPendingPay -> "洗浴已结束，有待支付金额 ¥%.2f，请前往「钱包」完成支付".format(amountYuan)
            finalOrder.status.equals("cancled", ignoreCase = true) -> "订单已取消"
            finalOrder.status.equals("refund", ignoreCase = true) -> "订单已退款 (¥%.2f)".format(amountYuan)
            else -> "洗浴已结束，本次消费 ¥%.2f".format(amountYuan)
        }
        appendProcessLog("订单状态变更为 ${finalOrder.status}：$summary")
        _uiState.update {
            it.copy(
                activeOrder = null,
                bathElapsedSeconds = 0,
                statusMessage = summary,
            )
        }
        refreshHomeData()
        refreshSelectedDevice()
        refreshAccountAndPayData()
        maybeStartIdleDevicePolling()
    }

    private fun stopOrderPolling() {
        orderPollJob?.cancel()
        orderPollJob = null
        elapsedTimerJob?.cancel()
        elapsedTimerJob = null
        _uiState.update { it.copy(isPollingOrder = false) }
    }

    private fun appendProcessLog(entry: String) {
        _uiState.update { state ->
            state.copy(bathProcessLogs = (state.bathProcessLogs + entry).takeLast(12))
        }
    }

    // -------------------------------------------------------------------------
    // Payment Methods, Alipay Binding, Withhold, OAuth, Cloud Cards & Records
    // -------------------------------------------------------------------------

    fun selectPayMethod(payChannel: Int, cardNo: String = "") {
        val matched = _uiState.value.payMethods.firstOrNull {
            it.payChannel == payChannel && it.cardNo == cardNo
        } ?: _uiState.value.payMethods.firstOrNull { it.payChannel == payChannel }
        _uiState.update {
            it.copy(
                selectedPayChannel = payChannel,
                selectedPayChannelCode = matched?.effectivePayChannel.orEmpty(),
                selectedCardNo = cardNo,
            )
        }
    }

    fun selectPayMethod(method: PayMethodItem) {
        _uiState.update {
            it.copy(
                selectedPayChannel = method.payChannel,
                selectedPayChannelCode = method.effectivePayChannel,
                selectedCardNo = method.cardNo,
            )
        }
    }

    fun refreshPayMethods(deviceId: String = "") {
        if (_uiState.value.session?.hasProject != true) return
        viewModelScope.launch {
            runCatching {
                val methods = repository.queryPayMethods(deviceId = deviceId, consumeType = "bath")
                _uiState.update { state ->
                    val currentMethod = methods.firstOrNull {
                        (state.selectedPayChannelCode.isNotBlank() && it.effectivePayChannel == state.selectedPayChannelCode && it.cardNo == state.selectedCardNo) ||
                            (state.selectedPayChannel != null && it.payChannel == state.selectedPayChannel && it.cardNo == state.selectedCardNo)
                    }
                    val chosen = currentMethod
                        ?: methods.firstOrNull { it.isDefault && it.enabled }
                        ?: methods.firstOrNull { it.enabled }
                        ?: methods.firstOrNull()
                    state.copy(
                        payMethods = methods,
                        selectedPayChannel = chosen?.payChannel,
                        selectedPayChannelCode = chosen?.effectivePayChannel.orEmpty(),
                        selectedCardNo = chosen?.cardNo.orEmpty(),
                    )
                }
            }
        }
    }

    fun refreshAccountAndPayData() {
        val session = _uiState.value.session ?: return
        if (!session.hasProject) return

        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingAccountData = true) }
            try {
                val staffId = session.userInfo.effectiveStaffId
                val primaryDeviceId = _uiState.value.selectedDevice?.deviceId
                    ?: _uiState.value.boundDevices.firstOrNull()?.deviceId.orEmpty()
                val wallet = runCatching { repository.queryStaffWallet() }.getOrNull()
                val methods = runCatching {
                    repository.queryPayMethods(deviceId = primaryDeviceId, consumeType = "bath")
                }.getOrNull()
                val withhold = runCatching { repository.queryWithholdStatus() }.getOrNull()
                val pending = runCatching { repository.queryPendingOrders() }.getOrNull()
                val records = runCatching { repository.listConsumeRecords(staffId = staffId) }.getOrNull()
                val oauth = runCatching { repository.queryOauthList() }.getOrNull()
                val cards = runCatching { repository.listStaffCards(staffId = staffId) }.getOrNull()
                val details = runCatching { repository.getUserRelatedDetails(staffId = staffId) }.getOrNull()
                val quotas = runCatching { repository.listRechargeQuotas() }.getOrNull()

                _uiState.update { state ->
                    val effectiveMethods = methods ?: state.payMethods
                    val currentMethod = effectiveMethods.firstOrNull {
                        (state.selectedPayChannelCode.isNotBlank() && it.effectivePayChannel == state.selectedPayChannelCode && it.cardNo == state.selectedCardNo) ||
                            (state.selectedPayChannel != null && it.payChannel == state.selectedPayChannel && it.cardNo == state.selectedCardNo)
                    }
                    val chosen = currentMethod
                        ?: effectiveMethods.firstOrNull { it.isDefault && it.enabled }
                        ?: effectiveMethods.firstOrNull { it.enabled }
                        ?: effectiveMethods.firstOrNull()

                    state.copy(
                        wallet = wallet ?: state.wallet,
                        payMethods = effectiveMethods,
                        selectedPayChannel = chosen?.payChannel,
                        selectedPayChannelCode = chosen?.effectivePayChannel.orEmpty(),
                        selectedCardNo = chosen?.cardNo.orEmpty(),
                        withholdStatus = withhold ?: state.withholdStatus,
                        pendingOrders = pending ?: state.pendingOrders,
                        consumeRecords = records ?: state.consumeRecords,
                        oauthBindings = oauth ?: state.oauthBindings,
                        cards = cards ?: state.cards,
                        userRelatedDetails = details ?: state.userRelatedDetails,
                        rechargeQuotas = quotas ?: state.rechargeQuotas,
                        isRefreshingAccountData = false,
                    )
                }
            } catch (e: Exception) {
                handleError(e, fallback = "刷新钱包与绑定数据失败")
                _uiState.update { it.copy(isRefreshingAccountData = false) }
            }
        }
    }

    fun bindAlipayAccount(
        alipayAccount: String,
        realName: String,
        alipayUserId: String = "",
    ) {
        val acc = alipayAccount.trim()
        val name = realName.trim()
        if (acc.isBlank() || name.isBlank()) {
            _uiState.update { it.copy(errorMessage = "请输入支付宝账号和真实姓名") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAccountAction = true, errorMessage = null) }
            try {
                repository.setAlipayAccount(
                    alipayAccount = acc,
                    alipayAccountRealName = name,
                    alipayUserId = alipayUserId.trim(),
                )
                _uiState.update {
                    it.copy(
                        isSubmittingAccountAction = false,
                        statusMessage = "支付宝账号绑定成功",
                    )
                }
                refreshAccountAndPayData()
            } catch (e: Exception) {
                handleError(e, fallback = "绑定支付宝账号失败")
                _uiState.update { it.copy(isSubmittingAccountAction = false) }
            }
        }
    }

    fun requestWithholdAgreement(
        channel: Int,
        method: Int? = null,
        onSignUrlReady: (String) -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAccountAction = true, errorMessage = null) }
            try {
                val res = repository.requestWithholdAgreement(channel = channel, method = method)
                val target = res.signUrl.ifBlank { res.respContent.ifBlank { res.orderStr } }
                _uiState.update {
                    it.copy(
                        isSubmittingAccountAction = false,
                        statusMessage = if (target.isNotBlank()) "已获取签约链接，正在跳转支付宝..." else "签约请求已提交",
                    )
                }
                if (target.isNotBlank()) {
                    onSignUrlReady(target)
                }
            } catch (e: Exception) {
                handleError(e, fallback = "获取免密/代扣签约链接失败")
                _uiState.update { it.copy(isSubmittingAccountAction = false) }
            }
        }
    }

    fun requestAlipayAgreementSignParams(onSignUrlReady: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAccountAction = true, errorMessage = null) }
            try {
                val res = repository.createAlipayAgreementSignParameters()
                val target = res.signUrl.ifBlank { res.respContent.ifBlank { res.orderStr } }
                _uiState.update {
                    it.copy(
                        isSubmittingAccountAction = false,
                        statusMessage = if (target.isNotBlank()) "已获取支付宝免密签约参数" else "签约参数为空",
                    )
                }
                if (target.isNotBlank()) {
                    onSignUrlReady(target)
                }
            } catch (e: Exception) {
                handleError(e, fallback = "创建支付宝签约参数失败")
                _uiState.update { it.copy(isSubmittingAccountAction = false) }
            }
        }
    }

    fun removeOauthBinding(password: String, oauthType: String) {
        val phone = _uiState.value.session?.userInfo?.phone.orEmpty()
        if (phone.isBlank()) {
            _uiState.update { it.copy(errorMessage = "当前账号缺少手机号信息") }
            return
        }
        if (password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "请输入登录密码以确认解绑") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAccountAction = true, errorMessage = null) }
            try {
                repository.removeOauth(phone = phone, password = password.trim(), oauthType = oauthType)
                _uiState.update {
                    it.copy(
                        isSubmittingAccountAction = false,
                        statusMessage = "已解除第三方授权绑定",
                    )
                }
                refreshAccountAndPayData()
            } catch (e: Exception) {
                handleError(e, fallback = "解除第三方授权失败")
                _uiState.update { it.copy(isSubmittingAccountAction = false) }
            }
        }
    }

    fun bindCloudCard(cloudCardId: String, type: String = "", code: String = "") {
        val cardId = cloudCardId.trim()
        if (cardId.isBlank()) {
            _uiState.update { it.copy(errorMessage = "请输入云卡号/卡号") }
            return
        }
        val staffId = _uiState.value.session?.userInfo?.effectiveStaffId.orEmpty()
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAccountAction = true, errorMessage = null) }
            try {
                repository.bindCloudCard(
                    cloudCardId = cardId,
                    type = type.trim(),
                    code = code.trim(),
                    staffId = staffId,
                )
                _uiState.update {
                    it.copy(
                        isSubmittingAccountAction = false,
                        statusMessage = "云卡绑定成功",
                    )
                }
                refreshAccountAndPayData()
            } catch (e: Exception) {
                handleError(e, fallback = "绑定云卡失败")
                _uiState.update { it.copy(isSubmittingAccountAction = false) }
            }
        }
    }

    fun unbindCloudCard(cardNo: String) {
        val trimmed = cardNo.trim()
        if (trimmed.isBlank()) return
        val staffId = _uiState.value.session?.userInfo?.effectiveStaffId.orEmpty()
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAccountAction = true, errorMessage = null) }
            try {
                repository.unbindCloudCard(cardNo = trimmed, staffId = staffId)
                _uiState.update {
                    it.copy(
                        isSubmittingAccountAction = false,
                        statusMessage = "已解绑卡片 $trimmed",
                    )
                }
                refreshAccountAndPayData()
            } catch (e: Exception) {
                handleError(e, fallback = "解绑云卡失败")
                _uiState.update { it.copy(isSubmittingAccountAction = false) }
            }
        }
    }

    fun cancelPendingOrder(orderId: String) {
        if (orderId.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAccountAction = true, errorMessage = null) }
            try {
                repository.cancelConsumeOrder(orderId)
                _uiState.update {
                    it.copy(
                        isSubmittingAccountAction = false,
                        statusMessage = "已取消待支付订单",
                    )
                }
                refreshAccountAndPayData()
                refreshHomeData()
            } catch (e: Exception) {
                handleError(e, fallback = "取消待支付订单失败")
                _uiState.update { it.copy(isSubmittingAccountAction = false) }
            }
        }
    }

    fun loadRechargeQuotas() {
        if (_uiState.value.session?.hasProject != true) return
        viewModelScope.launch {
            runCatching {
                val quotas = repository.listRechargeQuotas()
                _uiState.update { it.copy(rechargeQuotas = quotas) }
            }.onFailure { e ->
                Log.e(TAG, "loadRechargeQuotas failed: ${e.message}")
            }
        }
    }

    fun rechargeWithAlipay(
        activity: Activity,
        moneyYuan: Double,
        quotaId: String? = null,
    ) {
        if (moneyYuan <= 0.0) {
            _uiState.update { it.copy(errorMessage = "请输入大于 0 的充值金额") }
            return
        }
        if (_uiState.value.isRecharging) return
        val staffId = _uiState.value.session?.userInfo?.effectiveStaffId.orEmpty()

        viewModelScope.launch {
            _uiState.update { it.copy(isRecharging = true, errorMessage = null, statusMessage = null) }
            try {
                Log.i(TAG, "rechargeWithAlipay: moneyYuan=$moneyYuan, quotaId=$quotaId")
                val order = repository.createRechargeOrder(
                    moneyYuan = moneyYuan,
                    rechargeMethod = "alipay",
                    quotaId = quotaId,
                    staffId = staffId,
                )
                if (order.orderContent.isBlank()) {
                    throw IllegalStateException("服务器未返回支付宝支付参数")
                }
                Log.i(TAG, "rechargeWithAlipay: launching PayTask outTradeNo=${order.outTradeNo}")
                val payResult = AlipayLauncher.pay(activity, order.orderContent)
                Log.i(TAG, "rechargeWithAlipay: PayTask success=${payResult.success}, code=${payResult.resultCode}, memo=${payResult.memo}")
                if (!payResult.success) {
                    _uiState.update {
                        it.copy(
                            isRecharging = false,
                            errorMessage = payResult.memo.ifBlank { "支付宝充值未完成" },
                        )
                    }
                    return@launch
                }

                // Poll get_order_by_out_trade_no to confirm wallet credit
                val tradeNo = order.outTradeNo.ifBlank { order.orderId }
                var confirmed = false
                if (tradeNo.isNotBlank()) {
                    repeat(6) { attempt ->
                        val status = runCatching {
                            repository.getRechargeOrderByOutTradeNo(tradeNo, staffId)
                        }.getOrNull()
                        Log.i(TAG, "recharge poll #${attempt + 1}: tradeNo=$tradeNo status=${status?.tradeStatus} isPaid=${status?.isPaid}")
                        if (status?.isPaid == true) {
                            confirmed = true
                            return@repeat
                        }
                        delay(2_000L)
                    }
                }

                _uiState.update {
                    it.copy(
                        isRecharging = false,
                        statusMessage = if (confirmed) {
                            "充值 ¥%.2f 成功，余额已到账".format(moneyYuan)
                        } else {
                            "支付宝支付已提交，余额稍后自动刷新"
                        },
                    )
                }
                refreshAccountAndPayData()
                refreshHomeData()
            } catch (e: Exception) {
                Log.e(TAG, "rechargeWithAlipay failed: ${e.message}", e)
                handleError(e, fallback = "支付宝充值失败")
                _uiState.update { it.copy(isRecharging = false) }
            }
        }
    }

    fun continuePayPendingOrder(
        orderId: String,
        payChannelName: String = "",
        cardNo: String = "",
        activity: Activity? = null,
        onPayUrlReady: (String) -> Unit = {},
    ) {
        if (orderId.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAccountAction = true, errorMessage = null) }
            try {
                Log.i(TAG, "continuePayPendingOrder: orderId=$orderId, channel=$payChannelName")
                val res = repository.continuePayOrder(
                    orderId = orderId,
                    payChannelName = payChannelName,
                    cardNo = cardNo,
                )
                if (res.isPaid) {
                    _uiState.update {
                        it.copy(
                            isSubmittingAccountAction = false,
                            statusMessage = "订单已支付完成",
                        )
                    }
                } else if (res.payQrStr.isNotBlank()) {
                    val isUrl = res.payQrStr.startsWith("http://", ignoreCase = true) ||
                        res.payQrStr.startsWith("https://", ignoreCase = true) ||
                        res.payQrStr.startsWith("alipays://", ignoreCase = true)
                    if (activity != null && payChannelName.equals("alipay", ignoreCase = true) && !isUrl) {
                        Log.i(TAG, "continuePayPendingOrder: launching AlipayLauncher.pay for orderId=$orderId")
                        val payResult = AlipayLauncher.pay(activity, res.payQrStr)
                        Log.i(TAG, "continuePayPendingOrder: PayTask success=${payResult.success}, code=${payResult.resultCode}")
                        _uiState.update {
                            it.copy(
                                isSubmittingAccountAction = false,
                                statusMessage = if (payResult.success) "支付宝补缴成功" else null,
                                errorMessage = if (payResult.success) null else payResult.memo.ifBlank { "支付宝支付未完成" },
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isSubmittingAccountAction = false,
                                statusMessage = "已获取继续支付参数",
                            )
                        }
                        onPayUrlReady(res.payQrStr)
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isSubmittingAccountAction = false,
                            statusMessage = "支付请求已提交",
                        )
                    }
                }
                refreshAccountAndPayData()
                refreshHomeData()
            } catch (e: Exception) {
                Log.e(TAG, "continuePayPendingOrder failed: ${e.message}", e)
                handleError(e, fallback = "继续支付订单失败")
                _uiState.update { it.copy(isSubmittingAccountAction = false) }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Profile Actions (Change Password & Update Nickname)
    // -------------------------------------------------------------------------

    fun changePassword(oldPwd: String, newPwd: String) {
        val phone = _uiState.value.session?.userInfo?.phone.orEmpty()
        val oldTrimmed = oldPwd.trim()
        val newTrimmed = newPwd.trim()
        if (phone.isBlank()) {
            _uiState.update { it.copy(errorMessage = "当前账号缺少手机号信息") }
            return
        }
        if (oldTrimmed.isBlank() || newTrimmed.length < 6) {
            _uiState.update { it.copy(errorMessage = "请输入原密码以及至少 6 位的新密码") }
            return
        }
        if (_uiState.value.isSubmittingAccountAction) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAccountAction = true, errorMessage = null) }
            try {
                repository.changePassword(phone = phone, oldPwd = oldTrimmed, newPwd = newTrimmed)
                _uiState.update {
                    it.copy(
                        isSubmittingAccountAction = false,
                        statusMessage = "登录密码修改成功",
                    )
                }
            } catch (e: Exception) {
                handleError(e, fallback = "修改密码失败")
                _uiState.update { it.copy(isSubmittingAccountAction = false) }
            }
        }
    }

    fun updateUserNickname(nickname: String) {
        val trimmed = nickname.trim()
        val currentSession = _uiState.value.session
        if (trimmed.isBlank()) {
            _uiState.update { it.copy(errorMessage = "昵称不能为空") }
            return
        }
        if (currentSession == null) {
            _uiState.update { it.copy(errorMessage = "尚未登录") }
            return
        }
        if (_uiState.value.isSubmittingAccountAction) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAccountAction = true, errorMessage = null) }
            try {
                val userId = currentSession.userInfo.id
                repository.editUserInfo(
                    buildMap {
                        put("nickname", trimmed)
                        put("name", trimmed)
                        if (userId.isNotBlank()) put("id", userId)
                    },
                )
                val updatedSession = currentSession.copy(
                    userInfo = currentSession.userInfo.copy(
                        nickname = trimmed,
                        name = trimmed,
                    ),
                )
                repository.setSession(updatedSession)
                sessionStore.session = updatedSession
                _uiState.update {
                    it.copy(
                        session = updatedSession,
                        isSubmittingAccountAction = false,
                        statusMessage = "昵称已更新为 $trimmed",
                    )
                }
            } catch (e: Exception) {
                handleError(e, fallback = "修改昵称失败")
                _uiState.update { it.copy(isSubmittingAccountAction = false) }
            }
        }
    }

    fun saveLocalNickname(nickname: String) {
        val trimmed = nickname.trim()
        sessionStore.localNickname = trimmed
        _uiState.update {
            it.copy(
                localNickname = trimmed,
                statusMessage = if (trimmed.isNotBlank()) "已保存个性化昵称：$trimmed" else "已清除自定义昵称",
            )
        }
    }

    fun saveLocalAvatarFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val oldPath = _uiState.value.localAvatarPath
                val savedPath = withContext(Dispatchers.IO) {
                    val destFile = File(context.filesDir, "local_avatar_${System.currentTimeMillis()}.jpg")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        destFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    } ?: throw IllegalStateException("无法读取所选图片")
                    if (oldPath.isNotBlank() && oldPath != destFile.absolutePath) {
                        runCatching { File(oldPath).delete() }
                    }
                    destFile.absolutePath
                }
                sessionStore.localAvatarPath = savedPath
                _uiState.update {
                    it.copy(
                        localAvatarPath = savedPath,
                        statusMessage = "已更新本地自定义头像",
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "saveLocalAvatarFromUri failed: ${e.message}", e)
                _uiState.update {
                    it.copy(errorMessage = e.message ?: "保存本地头像失败")
                }
            }
        }
    }

    fun clearLocalProfileOverrides() {
        val oldPath = _uiState.value.localAvatarPath
        if (oldPath.isNotBlank()) {
            viewModelScope.launch(Dispatchers.IO) {
                runCatching { File(oldPath).delete() }
            }
        }
        sessionStore.localNickname = ""
        sessionStore.localAvatarPath = ""
        _uiState.update {
            it.copy(
                localNickname = "",
                localAvatarPath = "",
                statusMessage = "已恢复支付宝/默认资料",
            )
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun currentTimeHms(): String =
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

    fun clearError() {
        bleManager.clearError()
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    /**
     * 从 GitHub / jsDelivr 读取 remote-config.json，检查是否有新版本。
     * 结果写入 uiState.remoteConfig，UI 依据 hasUpdateAvailable 弹出更新对话框。
     */
    fun checkUpdates(onResult: (RemoteConfig?) -> Unit = {}) {
        if (_uiState.value.isCheckingUpdate) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingUpdate = true) }
            val client = RemoteConfigClient()
            val config = try {
                client.fetch().getOrNull()
            } catch (e: Exception) {
                Log.w(TAG, "fetch remote config failed: ${e.message}")
                null
            } finally {
                client.close()
            }
            _uiState.update { state ->
                state.copy(isCheckingUpdate = false, remoteConfig = config ?: state.remoteConfig)
            }
            onResult(config)
        }
    }

    private fun handleError(e: Exception, fallback: String) {
        if (e is WhxinnaApiException && e.requiresLogout) {
            logout()
            _uiState.update { it.copy(errorMessage = e.message.ifBlank { "登录已过期，请重新登录" }) }
            return
        }
        _uiState.update { it.copy(errorMessage = e.message?.takeIf { m -> m.isNotBlank() } ?: fallback) }
    }

    private fun DeviceInfo.toBoundDevice(): BoundDevice = BoundDevice(
        deviceId = deviceId,
        deviceName = deviceName.ifBlank { "设备 $deviceId" },
        deviceType = deviceType,
        bleMac = bleMac,
        bleName = bleName,
        locationText = locationText,
        lastUsedAt = System.currentTimeMillis(),
        deviceInfo = this,
    )

    override fun onCleared() {
        super.onCleared()
        stopOrderPolling()
        stopIdleDevicePolling()
        bleManager.disconnect()
    }

    class Factory(
        private val sessionStore: AndroidSessionStore,
        private val bleManager: WhxinnaBleManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(WhxinnaViewModel::class.java)) {
                return WhxinnaViewModel(sessionStore = sessionStore, bleManager = bleManager) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }

    private companion object {
        const val TAG = "WhxinnaBath"
    }
}
