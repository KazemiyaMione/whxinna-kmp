package com.whxinna.app.pay

import android.app.Activity
import com.alipay.sdk.app.AuthTask
import com.alipay.sdk.app.PayTask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * 支付宝 App 支付封装。
 *
 * 官方流程（H5 recharge 弹窗 → Ua()）：
 *   createorder 返回 { order_id, order_content }
 *   → zl.payment.pay({paymentType:"alipay", orderInfo: order_content})
 *   → 支付宝 SDK 回调 resultCode："9000" 成功 / "6001" 用户取消 / 其它失败
 *   → 成功跳 /pay_result 轮询 get_order_by_out_trade_no 确认到账
 */
data class AlipayResult(
    val success: Boolean,
    val resultCode: String = "",
    val memo: String = "",
)

/** 支付宝一键登录授权结果。 */
data class AlipayAuthResult(
    val success: Boolean,
    val authCode: String = "",
    val userId: String = "",
    val memo: String = "",
)

object AlipayLauncher {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** 注意：PayTask 会阻塞网络+UI 交互，必须在 IO 线程执行。 */
    suspend fun pay(activity: Activity, orderInfo: String): AlipayResult = withContext(Dispatchers.IO) {
        runCatching {
            val result: Map<String, String> = PayTask(activity).payV2(orderInfo, true)
            android.util.Log.i("AlipayAuth", "payV2 result: $result")
            val code = result["resultStatus"].orEmpty().ifBlank { result["resultCode"].orEmpty() }
            val memo = result["memo"].orEmpty()
            AlipayResult(
                success = code == "9000",
                resultCode = code,
                memo = when (code) {
                    "6001" -> "支付已取消"
                    "6002" -> "网络连接错误"
                    "4000" -> "订单支付失败"
                    "" -> memo.ifBlank { "支付失败" }
                    else -> memo.ifBlank { "支付失败($code)" }
                },
            )
        }.getOrElse { e ->
            AlipayResult(success = false, resultCode = "", memo = e.message ?: "支付宝调用失败")
        }
    }

    /**
     * 支付宝一键登录：AuthTask.auth(authInfo) → 解析 auth_code。
     * authInfo 来自 /webapi/oauth/alipay/auth_info；
     * 返回的 result 结构：{"result":"success","resultStatus":"9000","memo":"","result":"auth_code=..&user_id=.."}
     */
    suspend fun auth(activity: Activity, authInfo: String): AlipayAuthResult = withContext(Dispatchers.IO) {
        runCatching {
            // AuthTask.auth 返回两种格式：
            // 1) 新版 SDK：resultStatus={9000};memo={};result={success=true&result_code=200&auth_code=xxx&user_id=xxx}
            // 2) 旧版 SDK（JSON）：{"resultStatus":"9000","memo":"","result":"auth_code=xxx"}
            val raw = AuthTask(activity).auth(authInfo, true).orEmpty()
            android.util.Log.i("AlipayAuth", "auth raw result: $raw")

            fun extractStatus(): String =
                Regex("resultStatus=\"?\\{?([0-9]+)\\}?\"?").find(raw)?.groupValues?.get(1).orEmpty()

            fun extractMemo(): String = Regex("memo=\"?\\{?([^}\"]*)\\}?\"?")
                .find(raw)?.groupValues?.get(1).orEmpty()

            fun extractResultBody(): String {
                Regex("result=\"?\\{([^}]*)\\}?\"?").find(raw)?.let { return it.groupValues[1] }
                val json = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
                return json?.get("result")?.jsonPrimitive?.contentOrNull ?: raw
            }

            val status = extractStatus()
            val memo = extractMemo()
            if (status != "9000") {
                val failMemo: String = when (status) {
                    "6001" -> "已取消授权"
                    "4000" -> "授权失败"
                    else -> {
                        if (status.isBlank()) {
                            if (raw.isBlank()) "支付宝未返回结果（可能未安装或授权被拦截）" else "授权失败：$raw"
                        } else {
                            memo.ifBlank { "授权失败($status)" }
                        }
                    }
                }
                return@runCatching AlipayAuthResult(success = false, memo = failMemo)
            }

            val resultBody = extractResultBody()
            val decoded = runCatching { java.net.URLDecoder.decode(resultBody, "UTF-8") }
                .getOrDefault(resultBody)
            val authCode = Regex("auth_code=([^&}]+)").find(decoded)?.groupValues?.get(1).orEmpty()
            val userId = Regex("user_id=([^&}]+)").find(decoded)?.groupValues?.get(1).orEmpty()
            AlipayAuthResult(
                success = authCode.isNotBlank(),
                authCode = authCode,
                userId = userId,
                memo = if (authCode.isBlank()) "登录信息获取失败" else "",
            )
        }.getOrElse { e ->
            AlipayAuthResult(success = false, memo = e.message ?: "支付宝授权失败")
        }
    }
}
