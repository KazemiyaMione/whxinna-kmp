package com.whxinna.kmp.repository

import com.whxinna.kmp.model.AgreementRequestResult
import com.whxinna.kmp.model.BleHandshakeResult
import com.whxinna.kmp.model.BleStartResult
import com.whxinna.kmp.model.BuildingItem
import com.whxinna.kmp.model.ChargeRuleInfo
import com.whxinna.kmp.model.ConsumeOrder
import com.whxinna.kmp.model.ContinuePayResult
import com.whxinna.kmp.model.DeviceInfo
import com.whxinna.kmp.model.FloorItem
import com.whxinna.kmp.model.OauthBindingItem
import com.whxinna.kmp.model.PayMethodItem
import com.whxinna.kmp.model.PendingOrderInfo
import com.whxinna.kmp.model.ProjectItem
import com.whxinna.kmp.model.RechargeOrderResult
import com.whxinna.kmp.model.RechargeOrderStatus
import com.whxinna.kmp.model.RechargeQuotaItem
import com.whxinna.kmp.model.RoomItem
import com.whxinna.kmp.model.StaffCardItem
import com.whxinna.kmp.model.UserRelatedDetails
import com.whxinna.kmp.model.WalletInfo
import com.whxinna.kmp.model.WhxinnaSession
import com.whxinna.kmp.model.WithholdStatusInfo
import com.whxinna.kmp.network.WhxinnaApi
import kotlinx.serialization.json.JsonElement

interface WhxinnaRepository {
    fun currentSession(): WhxinnaSession?
    fun setSession(session: WhxinnaSession?)
    fun setDebugLogger(logger: ((String) -> Unit)?)
    fun logout()

    // Platform
    suspend fun login(
        phone: String,
        pwd: String,
        code: String = "",
        deviceModel: String = "Android",
        systemVersion: String = "14",
        deviceToken: String = ""
    ): WhxinnaSession

    suspend fun getLoginCode(phone: String): String
    suspend fun listProjects(name: String = "", isHide: Int? = null): List<ProjectItem>
    suspend fun bindProject(phone: String, projectId: String, referralCode: String = ""): WhxinnaSession
    suspend fun historyProjects(phone: String, pageIndex: Int = 1, pageSize: Int = 20): List<ProjectItem>
    suspend fun getAlipayAuthInfo(): String
    suspend fun removeOauth(phone: String, password: String, oauthType: String)
    suspend fun oauthLogin(
        authCode: String,
        oauthType: String = "alipay_app",
        deviceModel: String = "Android",
        systemVersion: String = "14",
        deviceToken: String = "",
        appVersion: String = "3.11.46"
    ): WhxinnaSession
    suspend fun getOauthBindCode(
        phone: String,
        authCode: String,
        oauthType: String = "alipay_app"
    )
    suspend fun authBindPhoneByCode(
        phone: String,
        smsCode: String,
        authCode: String,
        password: String = "",
        oauthType: String = "alipay_app",
        deviceModel: String = "Android",
        systemVersion: String = "14",
        deviceToken: String = "",
        appVersion: String = "3.11.46"
    )
    suspend fun authBindPhoneByPassword(
        phone: String,
        password: String,
        authCode: String,
        oauthType: String = "alipay_app",
        deviceModel: String = "Android",
        systemVersion: String = "14",
        deviceToken: String = "",
        appVersion: String = "3.11.46"
    )
    suspend fun changePassword(phone: String, oldPwd: String, newPwd: String)
    suspend fun editUserInfo(params: Map<String, Any?>)

    // Buildings & Devices
    suspend fun listBuildings(): List<BuildingItem>
    suspend fun listFloors(buildingId: String): List<FloorItem>
    suspend fun listRooms(floorId: String): List<RoomItem>
    suspend fun listRoomDevices(
        buildingId: String,
        floorId: String,
        roomId: String,
        type: String = "bath",
        pageIndex: Int = 1,
        pageSize: Int = 20
    ): List<DeviceInfo>

    suspend fun getDeviceById(deviceId: String): DeviceInfo
    suspend fun getDeviceByMac(mac: String): DeviceInfo
    suspend fun refreshDeviceStatus(deviceId: String): DeviceInfo
    suspend fun getDeviceChargeRule(deviceId: String, staffGroupId: String = ""): ChargeRuleInfo
    suspend fun collectGprsDeviceStatus(
        deviceId: String,
        staffId: String = "",
        netType: Int = 1,
        extraParams: Map<String, Any?> = emptyMap()
    ): DeviceInfo

    // Wallet & Consume Orders (Start / Poll / Stop / Force-End)
    suspend fun queryStaffWallet(): WalletInfo
    suspend fun getStaffConsuming(): List<ConsumeOrder>
    suspend fun createConsumeOrder(params: Map<String, Any?>): ConsumeOrder
    suspend fun getBillDetailById(billId: String, useType: String = "consume"): ConsumeOrder
    suspend fun getConsumeRecordById(orderId: String): ConsumeOrder
    suspend fun remoteEndConsumeOrder(orderId: String, deviceId: String): ConsumeOrder
    suspend fun forceEndConsumeOrder(orderId: String): ConsumeOrder

    // Alipay, Payment Methods, Withhold, Pending Orders, OAuth & Cloud Cards
    suspend fun setAlipayAccount(
        alipayAccount: String,
        alipayAccountRealName: String,
        alipayUserId: String = ""
    )
    suspend fun setPayAccount(params: Map<String, Any?>)
    suspend fun getUserRelatedDetails(staffId: String = ""): UserRelatedDetails
    suspend fun queryPayMethods(deviceId: String = "", consumeType: String = "bath"): List<PayMethodItem>
    suspend fun queryWithholdStatus(): WithholdStatusInfo
    suspend fun requestWithholdAgreement(channel: Int, method: Int? = null): AgreementRequestResult
    fun buildAlipayWithholdSignUrl(type: String = "alipayWithhold"): String
    suspend fun createAlipayAgreementSignParameters(
        extraParams: Map<String, Any?> = emptyMap()
    ): AgreementRequestResult
    suspend fun queryOauthList(): List<OauthBindingItem>
    suspend fun queryPendingOrders(): List<PendingOrderInfo>
    suspend fun continuePayOrder(
        orderId: String,
        payChannelName: String = "",
        cardNo: String = "",
        isMiniProgram: Int = 0,
        usePlatform: String = "app",
        act: String = "consume"
    ): ContinuePayResult
    suspend fun cancelConsumeOrder(orderId: String)
    suspend fun listConsumeRecords(
        staffId: String = "",
        pageIndex: Int = 1,
        pageSize: Int = 20
    ): List<ConsumeOrder>
    suspend fun listStaffCards(
        category: String = "cloud_card",
        status: String = "0,1,8",
        staffId: String = ""
    ): List<StaffCardItem>
    suspend fun bindCloudCard(
        cloudCardId: String,
        type: String = "",
        code: String = "",
        staffId: String = ""
    )
    suspend fun unbindCloudCard(cardNo: String, staffId: String = "")

    // Wallet Recharge
    suspend fun listRechargeQuotas(): List<RechargeQuotaItem>
    suspend fun createRechargeOrder(
        moneyYuan: Double,
        rechargeMethod: String = "alipay",
        quotaId: String? = null,
        staffId: String = ""
    ): RechargeOrderResult
    suspend fun getRechargeOrderByOutTradeNo(
        outTradeNo: String,
        staffId: String = ""
    ): RechargeOrderStatus

    // BLE
    suspend fun bleCreateHandShakeCmd(
        deviceId: String,
        mac: String = "",
        extraParams: Map<String, Any?> = emptyMap()
    ): BleHandshakeResult

    suspend fun bleHeartSharkResponse(
        deviceId: String,
        responseHex: String,
        extraParams: Map<String, Any?> = emptyMap()
    ): JsonElement

    suspend fun bleStartConsumeResponse(
        orderId: String,
        deviceId: String,
        responseHex: String,
        extraParams: Map<String, Any?> = emptyMap()
    ): BleStartResult

    suspend fun bleCreateEndConsumeCmd(
        orderId: String,
        deviceId: String,
        extraParams: Map<String, Any?> = emptyMap()
    ): BleHandshakeResult

    suspend fun bleEndConsumeResponse(
        orderId: String,
        deviceId: String,
        responseHex: String,
        extraParams: Map<String, Any?> = emptyMap()
    ): ConsumeOrder
}

class RealWhxinnaRepository(
    private val api: WhxinnaApi = WhxinnaApi()
) : WhxinnaRepository {
    override fun currentSession(): WhxinnaSession? = api.currentSession()

    override fun setSession(session: WhxinnaSession?) {
        api.updateSession(session)
    }

    override fun setDebugLogger(logger: ((String) -> Unit)?) {
        api.debugLogger = logger
    }

    override fun logout() {
        api.updateSession(null)
    }

    override suspend fun login(
        phone: String,
        pwd: String,
        code: String,
        deviceModel: String,
        systemVersion: String,
        deviceToken: String
    ): WhxinnaSession = api.login(phone, pwd, code, deviceModel, systemVersion, deviceToken)

    override suspend fun getLoginCode(phone: String): String = api.getLoginCode(phone)

    override suspend fun listProjects(name: String, isHide: Int?): List<ProjectItem> =
        api.listProjects(name, isHide)

    override suspend fun bindProject(
        phone: String,
        projectId: String,
        referralCode: String
    ): WhxinnaSession = api.bindProject(phone, projectId, referralCode)

    override suspend fun historyProjects(
        phone: String,
        pageIndex: Int,
        pageSize: Int
    ): List<ProjectItem> = api.historyProjects(phone, pageIndex, pageSize)

    override suspend fun getAlipayAuthInfo(): String = api.getAlipayAuthInfo()

    override suspend fun removeOauth(phone: String, password: String, oauthType: String) =
        api.removeOauth(phone, password, oauthType)

    override suspend fun oauthLogin(
        authCode: String,
        oauthType: String,
        deviceModel: String,
        systemVersion: String,
        deviceToken: String,
        appVersion: String
    ): WhxinnaSession = api.oauthLogin(authCode, oauthType, deviceModel, systemVersion, deviceToken, appVersion)

    override suspend fun getOauthBindCode(
        phone: String,
        authCode: String,
        oauthType: String
    ) = api.getOauthBindCode(phone, authCode, oauthType)

    override suspend fun authBindPhoneByCode(
        phone: String,
        smsCode: String,
        authCode: String,
        password: String,
        oauthType: String,
        deviceModel: String,
        systemVersion: String,
        deviceToken: String,
        appVersion: String
    ) = api.authBindPhoneByCode(phone, smsCode, authCode, password, oauthType, deviceModel, systemVersion, deviceToken, appVersion)

    override suspend fun authBindPhoneByPassword(
        phone: String,
        password: String,
        authCode: String,
        oauthType: String,
        deviceModel: String,
        systemVersion: String,
        deviceToken: String,
        appVersion: String
    ) = api.authBindPhoneByPassword(phone, password, authCode, oauthType, deviceModel, systemVersion, deviceToken, appVersion)

    override suspend fun changePassword(phone: String, oldPwd: String, newPwd: String) =
        api.changePassword(phone, oldPwd, newPwd)

    override suspend fun editUserInfo(params: Map<String, Any?>) = api.editUserInfo(params)

    override suspend fun listBuildings(): List<BuildingItem> = api.listBuildings()

    override suspend fun listFloors(buildingId: String): List<FloorItem> = api.listFloors(buildingId)

    override suspend fun listRooms(floorId: String): List<RoomItem> = api.listRooms(floorId)

    override suspend fun listRoomDevices(
        buildingId: String,
        floorId: String,
        roomId: String,
        type: String,
        pageIndex: Int,
        pageSize: Int
    ): List<DeviceInfo> = api.listRoomDevices(buildingId, floorId, roomId, type, pageIndex, pageSize)

    override suspend fun getDeviceById(deviceId: String): DeviceInfo = api.getDeviceById(deviceId)

    override suspend fun getDeviceByMac(mac: String): DeviceInfo = api.getDeviceByMac(mac)

    override suspend fun refreshDeviceStatus(deviceId: String): DeviceInfo = api.refreshDeviceStatus(deviceId)

    override suspend fun getDeviceChargeRule(deviceId: String, staffGroupId: String): ChargeRuleInfo =
        api.getDeviceChargeRule(deviceId, staffGroupId)

    override suspend fun collectGprsDeviceStatus(
        deviceId: String,
        staffId: String,
        netType: Int,
        extraParams: Map<String, Any?>
    ): DeviceInfo = api.collectGprsDeviceStatus(deviceId, staffId, netType, extraParams)

    override suspend fun queryStaffWallet(): WalletInfo = api.queryStaffWallet()

    override suspend fun getStaffConsuming(): List<ConsumeOrder> = api.getStaffConsuming()

    override suspend fun createConsumeOrder(params: Map<String, Any?>): ConsumeOrder =
        api.createConsumeOrder(params)

    override suspend fun getBillDetailById(billId: String, useType: String): ConsumeOrder =
        api.getBillDetailById(billId, useType)

    override suspend fun getConsumeRecordById(orderId: String): ConsumeOrder =
        api.getConsumeRecordById(orderId)

    override suspend fun remoteEndConsumeOrder(orderId: String, deviceId: String): ConsumeOrder =
        api.remoteEndConsumeOrder(orderId, deviceId)

    override suspend fun forceEndConsumeOrder(orderId: String): ConsumeOrder =
        api.forceEndConsumeOrder(orderId)

    override suspend fun setAlipayAccount(
        alipayAccount: String,
        alipayAccountRealName: String,
        alipayUserId: String
    ) = api.setAlipayAccount(alipayAccount, alipayAccountRealName, alipayUserId)

    override suspend fun setPayAccount(params: Map<String, Any?>) = api.setPayAccount(params)

    override suspend fun getUserRelatedDetails(staffId: String): UserRelatedDetails =
        api.getUserRelatedDetails(staffId)

    override suspend fun queryPayMethods(deviceId: String, consumeType: String): List<PayMethodItem> =
        api.queryPayMethods(deviceId, consumeType)

    override suspend fun queryWithholdStatus(): WithholdStatusInfo = api.queryWithholdStatus()

    override suspend fun requestWithholdAgreement(channel: Int, method: Int?): AgreementRequestResult =
        api.requestWithholdAgreement(channel, method)

    override fun buildAlipayWithholdSignUrl(type: String): String =
        api.buildAlipayWithholdSignUrl(type)

    override suspend fun createAlipayAgreementSignParameters(
        extraParams: Map<String, Any?>
    ): AgreementRequestResult = api.createAlipayAgreementSignParameters(extraParams)

    override suspend fun queryOauthList(): List<OauthBindingItem> = api.queryOauthList()

    override suspend fun queryPendingOrders(): List<PendingOrderInfo> = api.queryPendingOrders()

    override suspend fun continuePayOrder(
        orderId: String,
        payChannelName: String,
        cardNo: String,
        isMiniProgram: Int,
        usePlatform: String,
        act: String
    ): ContinuePayResult = api.continuePayOrder(orderId, payChannelName, cardNo, isMiniProgram, usePlatform, act)

    override suspend fun cancelConsumeOrder(orderId: String) = api.cancelConsumeOrder(orderId)

    override suspend fun listConsumeRecords(
        staffId: String,
        pageIndex: Int,
        pageSize: Int
    ): List<ConsumeOrder> = api.listConsumeRecords(staffId, pageIndex, pageSize)

    override suspend fun listStaffCards(
        category: String,
        status: String,
        staffId: String
    ): List<StaffCardItem> = api.listStaffCards(category, status, staffId)

    override suspend fun bindCloudCard(
        cloudCardId: String,
        type: String,
        code: String,
        staffId: String
    ) = api.bindCloudCard(cloudCardId, type, code, staffId)

    override suspend fun unbindCloudCard(cardNo: String, staffId: String) =
        api.unbindCloudCard(cardNo, staffId)

    override suspend fun listRechargeQuotas(): List<RechargeQuotaItem> = api.listRechargeQuotas()

    override suspend fun createRechargeOrder(
        moneyYuan: Double,
        rechargeMethod: String,
        quotaId: String?,
        staffId: String
    ): RechargeOrderResult = api.createRechargeOrder(moneyYuan, rechargeMethod, quotaId, staffId)

    override suspend fun getRechargeOrderByOutTradeNo(
        outTradeNo: String,
        staffId: String
    ): RechargeOrderStatus = api.getRechargeOrderByOutTradeNo(outTradeNo, staffId)

    override suspend fun bleCreateHandShakeCmd(
        deviceId: String,
        mac: String,
        extraParams: Map<String, Any?>
    ): BleHandshakeResult = api.bleCreateHandShakeCmd(deviceId, mac, extraParams)

    override suspend fun bleHeartSharkResponse(
        deviceId: String,
        responseHex: String,
        extraParams: Map<String, Any?>
    ): JsonElement = api.bleHeartSharkResponse(deviceId, responseHex, extraParams)

    override suspend fun bleStartConsumeResponse(
        orderId: String,
        deviceId: String,
        responseHex: String,
        extraParams: Map<String, Any?>
    ): BleStartResult = api.bleStartConsumeResponse(orderId, deviceId, responseHex, extraParams)

    override suspend fun bleCreateEndConsumeCmd(
        orderId: String,
        deviceId: String,
        extraParams: Map<String, Any?>
    ): BleHandshakeResult = api.bleCreateEndConsumeCmd(orderId, deviceId, extraParams)

    override suspend fun bleEndConsumeResponse(
        orderId: String,
        deviceId: String,
        responseHex: String,
        extraParams: Map<String, Any?>
    ): ConsumeOrder = api.bleEndConsumeResponse(orderId, deviceId, responseHex, extraParams)
}
