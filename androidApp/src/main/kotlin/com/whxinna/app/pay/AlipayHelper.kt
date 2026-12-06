package com.whxinna.app.pay

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import java.net.URLDecoder

object AlipayHelper {

    private const val ALIPAY_PACKAGE = "com.eg.android.AlipayGphone"
    private const val ALIPAY_H5_APP_ID = "20000067"
    private const val ALIPAY_SIGN_APP_ID = "60000157"

    fun isAlipayInstalled(context: Context): Boolean {
        val pm = context.packageManager
        val hasPackage = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(ALIPAY_PACKAGE, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(ALIPAY_PACKAGE, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
        if (hasPackage) return true

        val probeIntent = Intent(Intent.ACTION_VIEW, Uri.parse("alipays://platformapi/startapp"))
        return probeIntent.resolveActivity(pm) != null
    }

    /**
     * Opens an Alipay agreement / sign / pay URL in the Alipay app via
     * `alipays://platformapi/startapp?appId=20000067&url=...` (or directly if already `alipays://`),
     * falling back to system browser for `http(s)://` URLs if Alipay is not installed.
     */
    fun openAlipayUrl(context: Context, urlOrParams: String): Result<Unit> {
        val trimmed = urlOrParams.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("支付宝签约/支付链接为空"))
        }

        val decoded = runCatching { URLDecoder.decode(trimmed, "UTF-8") }.getOrDefault(trimmed)
        val installed = isAlipayInstalled(context)

        return when {
            trimmed.startsWith("alipays://", ignoreCase = true) -> {
                if (!installed) {
                    Result.failure(IllegalStateException("未检测到支付宝客户端，请先安装支付宝后重试"))
                } else {
                    launchViewIntent(context, trimmed)
                }
            }

            decoded.startsWith("alipays://", ignoreCase = true) -> {
                if (!installed) {
                    Result.failure(IllegalStateException("未检测到支付宝客户端，请先安装支付宝后重试"))
                } else {
                    launchViewIntent(context, decoded)
                }
            }

            trimmed.startsWith("https://", ignoreCase = true) ||
                trimmed.startsWith("http://", ignoreCase = true) -> {
                if (installed) {
                    val alipayScheme = "alipays://platformapi/startapp?appId=$ALIPAY_H5_APP_ID" +
                        "&url=${Uri.encode(trimmed)}"
                    launchViewIntent(context, alipayScheme).recoverCatching {
                        launchViewIntent(context, trimmed).getOrThrow()
                    }
                } else {
                    launchViewIntent(context, trimmed)
                }
            }

            decoded.startsWith("https://", ignoreCase = true) ||
                decoded.startsWith("http://", ignoreCase = true) -> {
                if (installed) {
                    val alipayScheme = "alipays://platformapi/startapp?appId=$ALIPAY_H5_APP_ID" +
                        "&url=${Uri.encode(decoded)}"
                    launchViewIntent(context, alipayScheme).recoverCatching {
                        launchViewIntent(context, decoded).getOrThrow()
                    }
                } else {
                    launchViewIntent(context, decoded)
                }
            }

            else -> {
                if (!installed) {
                    Result.failure(IllegalStateException("未检测到支付宝客户端，签约参数已可复制"))
                } else {
                    val signUri = "alipays://platformapi/startapp?appId=$ALIPAY_SIGN_APP_ID" +
                        "&appClearTop=false&startMultApp=YES&sign_params=${Uri.encode(trimmed)}"
                    launchViewIntent(context, signUri)
                }
            }
        }
    }

    /**
     * Copies [urlOrParams] to clipboard and attempts to launch Alipay / browser.
     * Returns a concise user-facing status string.
     */
    fun openAlipayOrCopy(
        context: Context,
        urlOrParams: String,
        label: String = "住理支付宝参数",
    ): String {
        val trimmed = urlOrParams.trim()
        if (trimmed.isEmpty()) return "签约/支付参数为空"
        copyToClipboard(context, label, trimmed)
        val result = openAlipayUrl(context, trimmed)
        return if (result.isSuccess) {
            "已拉起支付宝（参数已同时复制到剪贴板）"
        } else {
            "已复制参数到剪贴板（${result.exceptionOrNull()?.message ?: "无法自动拉起支付宝"}）"
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    private fun launchViewIntent(context: Context, uriString: String): Result<Unit> {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (_: ActivityNotFoundException) {
            Result.failure(IllegalStateException("未找到可处理该链接的应用"))
        } catch (t: Throwable) {
            Result.failure(IllegalStateException("拉起失败：${t.message ?: "未知错误"}", t))
        }
    }
}
