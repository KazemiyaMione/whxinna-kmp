package com.whxinna.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.net.Uri
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.whxinna.app.R
import com.whxinna.app.pay.AlipayHelper
import com.whxinna.kmp.config.RemoteConfig
import com.whxinna.app.ui.theme.ExpressiveEntrance
import com.whxinna.app.ui.theme.ExpressiveHeroCard
import com.whxinna.app.ui.theme.ExpressiveIconBadge
import com.whxinna.app.ui.theme.ExpressiveThemeButton
import com.whxinna.app.ui.theme.ExpressiveTonalCard
import com.whxinna.app.ui.theme.LocalExpressiveShapes
import com.whxinna.app.ui.theme.expressiveCanvasColor
import com.whxinna.app.ui.theme.expressiveCardSurfaceColor
import com.whxinna.app.ui.theme.expressivePressScale
import com.whxinna.app.viewmodel.WhxinnaUiState
import com.whxinna.app.viewmodel.WhxinnaViewModel
import com.whxinna.kmp.model.ConsumeOrder
import com.whxinna.kmp.model.OauthBindingItem
import com.whxinna.kmp.model.PendingOrderInfo
import com.whxinna.kmp.model.RechargeQuotaItem
import com.whxinna.kmp.model.StaffCardItem
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    uiState: WhxinnaUiState,
    viewModel: WhxinnaViewModel,
    onOpenProjectSwitcher: () -> Unit,
    onOpenThemeCustomizer: () -> Unit,
) {
    val context = LocalContext.current
    val shapes = LocalExpressiveShapes.current

    var actionFeedback by remember { mutableStateOf<String?>(null) }

    // Bottom Sheets
    var showRechargeSheet by remember { mutableStateOf(false) }
    var showRecordsSheet by remember { mutableStateOf(false) }
    var showOauthSheet by remember { mutableStateOf(false) }
    var showCardsSheet by remember { mutableStateOf(false) }

    // Dialogs
    var showWithholdConfirmDialog by remember { mutableStateOf(false) }
    var showBindAlipayDialog by remember { mutableStateOf(false) }
    var showBindCardDialog by remember { mutableStateOf(false) }
    var showEditNicknameDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showLicenseDialog by remember { mutableStateOf(false) }
    var showDisclaimerDialog by remember { mutableStateOf(false) }
    var pendingRemoveOauth by remember { mutableStateOf<OauthBindingItem?>(null) }
    var pendingUnbindCard by remember { mutableStateOf<StaffCardItem?>(null) }
    var pendingCancelOrder by remember { mutableStateOf<PendingOrderInfo?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refreshAccountAndPayData()
    }

    val user = uiState.session?.userInfo
    val project = uiState.session?.projectInfo
    val related = uiState.userRelatedDetails
    val withhold = uiState.withholdStatus

    val displayName = uiState.effectiveDisplayName
    val maskedPhone = uiState.maskedPhone.ifBlank { "已连接住理账户" }
    val boundAlipayAccount = related?.alipayAccount?.ifBlank { user?.alipayAccount.orEmpty() }.orEmpty()
    val boundAlipayRealName = related?.alipayAccountRealName?.ifBlank { user?.alipayAccountRealName.orEmpty() }.orEmpty()
    val boundOauthCount = uiState.oauthBindings.count { it.isBound }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            viewModel.saveLocalAvatarFromUri(context, uri)
        }
    }

    fun launchAlipayWithholdSign() {
        viewModel.requestWithholdAgreement(channel = 1) { signUrl ->
            actionFeedback = AlipayHelper.openAlipayOrCopy(
                context = context,
                urlOrParams = signUrl,
                label = "住理支付宝免密签约",
            )
        }
    }

    // Sheet: Alipay Wallet Recharge
    if (showRechargeSheet) {
        RechargeBottomSheet(
            quotas = uiState.rechargeQuotas,
            isRecharging = uiState.isRecharging,
            onRecharge = { amount, quotaId ->
                val activity = context.findProfileActivity()
                if (activity != null) {
                    viewModel.rechargeWithAlipay(
                        activity = activity,
                        moneyYuan = amount,
                        quotaId = quotaId,
                    )
                    showRechargeSheet = false
                }
            },
            onDismiss = { showRechargeSheet = false },
        )
    }

    // Sheet: Recent Consume Records
    if (showRecordsSheet) {
        ConsumeRecordsBottomSheet(
            records = uiState.consumeRecords,
            onDismiss = { showRecordsSheet = false },
        )
    }

    // Sheet: OAuth Bindings
    if (showOauthSheet) {
        OauthBindingsBottomSheet(
            bindings = uiState.oauthBindings,
            onRemove = { item ->
                showOauthSheet = false
                pendingRemoveOauth = item
            },
            onDismiss = { showOauthSheet = false },
        )
    }

    // Sheet: Cloud Cards
    if (showCardsSheet) {
        CloudCardsBottomSheet(
            cards = uiState.cards,
            onBindCard = {
                showCardsSheet = false
                showBindCardDialog = true
            },
            onUnbindCard = { card ->
                showCardsSheet = false
                pendingUnbindCard = card
            },
            onDismiss = { showCardsSheet = false },
        )
    }

    // Dialog: Alipay Withhold Sign / Re-sign
    if (showWithholdConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showWithholdConfirmDialog = false },
            icon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = {
                Text(
                    text = if (withhold?.isAlipaySigned == true) "支付宝免密代扣已签约" else "签约支付宝免密代扣",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = if (withhold?.isAlipaySigned == true) {
                        "当前账号已开通支付宝免密代扣。如需在支付宝小程序中查看或重新签约，点击下方按钮即可跳转。"
                    } else {
                        "将跳转到支付宝住理小程序完成免密代扣签约，签约后洗浴结束可自动结算。"
                    },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWithholdConfirmDialog = false
                        launchAlipayWithholdSign()
                    },
                    shape = shapes.buttonShape,
                ) {
                    Text(if (withhold?.isAlipaySigned == true) "前往支付宝查看/续签" else "前往支付宝签约")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWithholdConfirmDialog = false }) { Text("取消") }
            },
        )
    }

    // Dialog: Bind / Edit Alipay payout account
    if (showBindAlipayDialog) {
        var alipayAccount by rememberSaveable { mutableStateOf(boundAlipayAccount) }
        var realName by rememberSaveable { mutableStateOf(boundAlipayRealName) }
        AlertDialog(
            onDismissRequest = { showBindAlipayDialog = false },
            icon = { Icon(Icons.Rounded.Payment, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("绑定 / 修改支付宝账号", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = alipayAccount,
                        onValueChange = { alipayAccount = it },
                        label = { Text("支付宝账号（手机号或邮箱）") },
                        singleLine = true,
                        shape = shapes.cardShape,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = realName,
                        onValueChange = { realName = it },
                        label = { Text("实名姓名") },
                        singleLine = true,
                        shape = shapes.cardShape,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.bindAlipayAccount(alipayAccount = alipayAccount, realName = realName)
                        showBindAlipayDialog = false
                    },
                    enabled = alipayAccount.isNotBlank() && realName.isNotBlank() && !uiState.isSubmittingAccountAction,
                    shape = shapes.buttonShape,
                ) {
                    Text("保存")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBindAlipayDialog = false }) { Text("取消") }
            },
        )
    }

    // Dialog: Bind Cloud Card
    if (showBindCardDialog) {
        var cardId by rememberSaveable { mutableStateOf("") }
        var cardCode by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBindCardDialog = false },
            icon = { Icon(Icons.Rounded.CreditCard, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("绑定云卡 / 校园卡", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = cardId,
                        onValueChange = { cardId = it },
                        label = { Text("云卡编号 / 卡号") },
                        singleLine = true,
                        shape = shapes.cardShape,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = cardCode,
                        onValueChange = { cardCode = it },
                        label = { Text("验证码 / 校验码（可选）") },
                        singleLine = true,
                        shape = shapes.cardShape,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.bindCloudCard(cloudCardId = cardId, code = cardCode)
                        showBindCardDialog = false
                    },
                    enabled = cardId.isNotBlank() && !uiState.isSubmittingAccountAction,
                    shape = shapes.buttonShape,
                ) {
                    Text("确认绑定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBindCardDialog = false }) { Text("取消") }
            },
        )
    }

    // Dialog: Unbind Cloud Card
    pendingUnbindCard?.let { card ->
        AlertDialog(
            onDismissRequest = { pendingUnbindCard = null },
            title = { Text("确认解绑卡片？", fontWeight = FontWeight.Bold) },
            text = { Text("确定要解绑「${card.cardName.ifBlank { card.cardNo }}」吗？") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.unbindCloudCard(card.cardNo)
                        pendingUnbindCard = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    shape = shapes.buttonShape,
                ) {
                    Text("确认解绑")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingUnbindCard = null }) { Text("取消") }
            },
        )
    }

    // Dialog: Remove OAuth binding
    pendingRemoveOauth?.let { oauth ->
        var confirmPwd by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pendingRemoveOauth = null },
            title = { Text("解除 ${profileOauthLabel(oauth.oauthType)} 授权", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "请输入登录密码以确认解除第三方授权绑定。",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = confirmPwd,
                        onValueChange = { confirmPwd = it },
                        label = { Text("登录密码") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = shapes.cardShape,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.removeOauthBinding(password = confirmPwd, oauthType = oauth.oauthType)
                        pendingRemoveOauth = null
                    },
                    enabled = confirmPwd.isNotBlank() && !uiState.isSubmittingAccountAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    shape = shapes.buttonShape,
                ) {
                    Text("确认解绑")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoveOauth = null }) { Text("取消") }
            },
        )
    }

    // Dialog: Cancel Pending Order
    pendingCancelOrder?.let { order ->
        AlertDialog(
            onDismissRequest = { pendingCancelOrder = null },
            title = { Text("确认取消待支付订单？", fontWeight = FontWeight.Bold) },
            text = { Text("确定取消订单 ${order.orderId}（¥${formatProfileFen(order.payMoneyFen)}）吗？") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.cancelPendingOrder(order.orderId)
                        pendingCancelOrder = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    shape = shapes.buttonShape,
                ) {
                    Text("确认取消")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCancelOrder = null }) { Text("返回") }
            },
        )
    }

    // Dialog: Customize Local Nickname & Avatar
    if (showEditNicknameDialog) {
        var nickname by rememberSaveable {
            mutableStateOf(uiState.localNickname.ifBlank { uiState.oauthNickname })
        }
        AlertDialog(
            onDismissRequest = { showEditNicknameDialog = false },
            icon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("个性化昵称与头像", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        UserAvatarBadge(
                            localAvatarPath = uiState.localAvatarPath,
                            avatarUrl = uiState.oauthAvatarUrl,
                            displayName = nickname.ifBlank { displayName },
                            size = 54.dp,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(
                                onClick = { avatarPickerLauncher.launch("image/*") },
                                shape = shapes.buttonShape,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("从相册选择头像")
                            }
                            if (uiState.localAvatarPath.isNotBlank() || uiState.localNickname.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        viewModel.clearLocalProfileOverrides()
                                        nickname = uiState.oauthNickname
                                    },
                                ) {
                                    Text("恢复支付宝默认")
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { nickname = it },
                        label = { Text("自定义显示昵称（本机保存）") },
                        placeholder = { Text(uiState.oauthNickname.ifBlank { "输入昵称" }) },
                        singleLine = true,
                        shape = shapes.cardShape,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveLocalNickname(nickname)
                        showEditNicknameDialog = false
                    },
                    shape = shapes.buttonShape,
                ) {
                    Text("保存")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNicknameDialog = false }) { Text("关闭") }
            },
        )
    }

    // Dialog: Change Login Password
    if (showChangePasswordDialog) {
        var oldPwd by rememberSaveable { mutableStateOf("") }
        var newPwd by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            icon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("修改登录密码", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = oldPwd,
                        onValueChange = { oldPwd = it },
                        label = { Text("原登录密码") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = shapes.cardShape,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = newPwd,
                        onValueChange = { newPwd = it },
                        label = { Text("新登录密码（6 位）") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = shapes.cardShape,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.changePassword(oldPwd = oldPwd, newPwd = newPwd)
                        showChangePasswordDialog = false
                    },
                    enabled = oldPwd.isNotBlank() && newPwd.length >= 6 && !uiState.isSubmittingAccountAction,
                    shape = shapes.buttonShape,
                ) {
                    Text("确认修改")
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePasswordDialog = false }) { Text("取消") }
            },
        )
    }

    // Dialog: 发现新版本
    if (showUpdateDialog) {
        val cfg = uiState.remoteConfig
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            icon = { AppLogoImage(size = 48.dp) },
            title = { Text("发现新版本 v${cfg?.latestVersionName.orEmpty()}", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "当前版本 v${uiState.appVersionName} (${uiState.appVersionCode})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(cfg?.changelog?.ifBlank { "包含功能改进与问题修复，建议更新。" }.orEmpty())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUpdateDialog = false
                        openExternalUrl(context, cfg?.downloadUrl?.ifBlank { RemoteConfig.DEFAULT_RELEASE_URL } ?: RemoteConfig.DEFAULT_RELEASE_URL)
                    },
                    shape = shapes.buttonShape,
                ) { Text("前往下载") }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateDialog = false }) { Text("稍后") }
            },
        )
    }

    // Dialog: 开源许可证
    if (showLicenseDialog) {
        AlertDialog(
            onDismissRequest = { showLicenseDialog = false },
            title = { Text("MIT License", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Copyright (c) 2026 KazemiyaMione")
                    Text("Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files, to deal in the Software without restriction, including the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, subject to the condition that the above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.")
                    Text("THE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND.")
                }
            },
            confirmButton = {
                Button(onClick = { showLicenseDialog = false }, shape = shapes.buttonShape) { Text("知道了") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showLicenseDialog = false
                    openExternalUrl(context, "${RemoteConfig.DEFAULT_REPO_URL}/blob/main/LICENSE")
                }) { Text("GitHub 查看") }
            },
        )
    }

    // Dialog: 免责声明
    if (showDisclaimerDialog) {
        AlertDialog(
            onDismissRequest = { showDisclaimerDialog = false },
            title = { Text("免责声明", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("本项目为第三方开源学习项目，与原厂及其关联公司无任何隶属或授权关系。")
                    Text("仅供技术交流与个人学习使用，严禁用于商业盈利、恶意攻击或违反法律法规的用途。")
                    Text("软件按“现状”提供，因使用本软件产生的任何直接或间接后果（账号受限、资金交易异常、设备启停异常等）均由使用者自行承担。")
                    Text("客户端仅在本地保存登录会话与界面偏好，不收集、不上传账号凭据、手机号、支付信息或使用记录。")
                }
            },
            confirmButton = {
                Button(onClick = { showDisclaimerDialog = false }, shape = shapes.buttonShape) { Text("我已知晓") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDisclaimerDialog = false
                    openExternalUrl(context, "${RemoteConfig.DEFAULT_REPO_URL}/blob/main/DISCLAIMER.md")
                }) { Text("完整声明") }
            },
        )
    }

    // Dialog: Confirm Logout
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = { Text("确认退出登录？", fontWeight = FontWeight.Bold) },
            text = { Text("退出后将清除本机登录会话，下次需要重新登录或支付宝快捷登录。") },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        viewModel.logout()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    shape = shapes.buttonShape,
                ) {
                    Text("确认退出")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("取消") }
            },
        )
    }

    Scaffold(
        containerColor = expressiveCanvasColor(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("我的", fontWeight = FontWeight.Bold)
                        Text(
                            text = "钱包余额、支付绑定与个人设置",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = expressiveCanvasColor(),
                ),
                actions = {
                    ExpressiveThemeButton(
                        onClick = onOpenThemeCustomizer,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                    IconButton(
                        onClick = { viewModel.refreshAccountAndPayData() },
                        enabled = !uiState.isRefreshingAccountData,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "刷新我的数据",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (uiState.isRefreshingAccountData || uiState.isSubmittingAccountAction || uiState.isRecharging) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Top Hero Card: User + School + Balance + Recharge/Records actions
                item(key = "profile_hero") {
                    ExpressiveEntrance(delayMillis = 0) {
                        ExpressiveHeroCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        UserAvatarBadge(
                                            localAvatarPath = uiState.localAvatarPath,
                                            avatarUrl = uiState.oauthAvatarUrl,
                                            displayName = displayName,
                                            size = 50.dp,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { avatarPickerLauncher.launch("image/*") },
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = displayName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = maskedPhone,
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = onOpenProjectSwitcher,
                                        shape = shapes.chipShape,
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocationOn,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Text(
                                                text = project?.projectName?.ifBlank { "切换学校" } ?: "切换学校",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.SwapHoriz,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }

                                // Wallet Balance summary
                                Surface(
                                    shape = shapes.cardShape,
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "账户余额",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                text = "¥${formatProfileFen(uiState.effectiveBalanceFen)}",
                                                style = MaterialTheme.typography.headlineMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "补贴 ¥${formatProfileFen(uiState.effectiveGiftBalanceFen)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                text = "代金券 ${uiState.effectiveCouponCount} 张",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }

                                // Two clean hero actions: Recharge + Records
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    val rechargeInteraction = remember { MutableInteractionSource() }
                                    Button(
                                        onClick = { showRechargeSheet = true },
                                        interactionSource = rechargeInteraction,
                                        shape = shapes.buttonShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .expressivePressScale(rechargeInteraction),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountBalanceWallet,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("支付宝充值", fontWeight = FontWeight.SemiBold)
                                    }

                                    FilledTonalButton(
                                        onClick = { showRecordsSheet = true },
                                        shape = shapes.buttonShape,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("消费记录 (${uiState.consumeRecords.size})")
                                    }
                                }
                            }
                        }
                    }
                }

                // Inline feedback banner
                if (!actionFeedback.isNullOrBlank()) {
                    item(key = "profile_feedback") {
                        ExpressiveTonalCard(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            border = null,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = actionFeedback.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { actionFeedback = null }) { Text("知道了") }
                            }
                        }
                    }
                }

                // Pending Unpaid Orders Banner (ONLY when non-empty)
                if (uiState.pendingOrders.isNotEmpty()) {
                    item(key = "profile_pending_orders") {
                        ExpressiveEntrance(delayMillis = 35) {
                            ExpressiveTonalCard(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Warning,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                        Text(
                                            text = "待支付订单 (${uiState.pendingOrders.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                    }
                                    uiState.pendingOrders.forEach { order ->
                                        Surface(
                                            shape = shapes.cardShape,
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = order.deviceName.ifBlank { "订单 ${order.orderId}" },
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                    )
                                                    Text(
                                                        text = "¥${formatProfileFen(order.payMoneyFen)}",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.error,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    TextButton(onClick = { pendingCancelOrder = order }) { Text("取消") }
                                                    Button(
                                                        onClick = {
                                                            viewModel.continuePayPendingOrder(
                                                                orderId = order.orderId,
                                                                payChannelName = "alipay",
                                                                activity = context.findProfileActivity(),
                                                                onPayUrlReady = { url ->
                                                                    actionFeedback = AlipayHelper.openAlipayOrCopy(
                                                                        context = context,
                                                                        urlOrParams = url,
                                                                        label = "住理待支付订单",
                                                                    )
                                                                },
                                                            )
                                                        },
                                                        shape = shapes.buttonShape,
                                                    ) {
                                                        Text("支付")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 1: 支付与绑定 (compact single-row list)
                item(key = "section_pay_bindings") {
                    ExpressiveEntrance(delayMillis = 55) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "支付与绑定",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    ProfileMenuRow(
                                        icon = Icons.Rounded.VerifiedUser,
                                        title = "支付宝免密代扣",
                                        trailingValue = if (withhold?.isAlipaySigned == true) "已签约" else "未签约",
                                        highlightTrailing = withhold?.isAlipaySigned == true,
                                        onClick = { showWithholdConfirmDialog = true },
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                    ProfileMenuRow(
                                        icon = Icons.Rounded.Payment,
                                        title = "支付宝收款账号",
                                        trailingValue = boundAlipayAccount.ifBlank { "未绑定" },
                                        onClick = { showBindAlipayDialog = true },
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                    ProfileMenuRow(
                                        icon = Icons.Rounded.Security,
                                        title = "第三方账号授权",
                                        trailingValue = if (boundOauthCount > 0) "$boundOauthCount 个已授权" else "未授权",
                                        onClick = { showOauthSheet = true },
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                    ProfileMenuRow(
                                        icon = Icons.Rounded.CreditCard,
                                        title = "云卡 / 实体卡",
                                        trailingValue = "${uiState.cards.size} 张卡片",
                                        onClick = { showCardsSheet = true },
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 2: 账号与外观 (compact single-row list)
                item(key = "section_account_appearance") {
                    ExpressiveEntrance(delayMillis = 90) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "账号与外观",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    ProfileMenuRow(
                                        icon = Icons.Rounded.Edit,
                                        title = "个性化昵称与头像",
                                        trailingValue = displayName,
                                        onClick = { showEditNicknameDialog = true },
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                    ProfileMenuRow(
                                        icon = Icons.Rounded.Lock,
                                        title = "修改登录密码",
                                        trailingValue = "6 位密码",
                                        onClick = { showChangePasswordDialog = true },
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                    ProfileMenuRow(
                                        icon = Icons.Rounded.Palette,
                                        title = "主题与外观定制",
                                        trailingValue = "M3 Expressive",
                                        onClick = onOpenThemeCustomizer,
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 3: 关于与开源 (app version / GitHub / update check)
                item(key = "section_about") {
                    ExpressiveEntrance(delayMillis = 110) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "关于与开源",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        AppLogoImage(
                                            size = 46.dp,
                                            modifier = Modifier.clip(RoundedCornerShape(12.dp)),
                                        )
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(
                                                text = "住理洗浴 · whxinna-kmp",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = "v${uiState.appVersionName} (${uiState.appVersionCode}) · Kotlin Multiplatform",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                    ProfileMenuRow(
                                        icon = Icons.Rounded.SystemUpdate,
                                        title = "检查更新",
                                        trailingValue = if (uiState.isCheckingUpdate) "检查中…" else "v${uiState.appVersionName}",
                                        onClick = {
                                            viewModel.checkUpdates { config ->
                                                when {
                                                    config == null -> actionFeedback = "检查更新失败，请检查网络后重试"
                                                    config.hasUpdate(uiState.appVersionCode) -> showUpdateDialog = true
                                                    else -> actionFeedback = "已是最新版本 v${uiState.appVersionName}"
                                                }
                                            }
                                        },
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                    ProfileMenuRow(
                                        icon = Icons.Rounded.Description,
                                        title = "GitHub 开源仓库",
                                        trailingValue = "KazemiyaMione/whxinna-kmp",
                                        onClick = { openExternalUrl(context, RemoteConfig.DEFAULT_REPO_URL) },
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                    ProfileMenuRow(
                                        icon = Icons.Rounded.Verified,
                                        title = "开源许可证",
                                        trailingValue = "MIT License",
                                        onClick = { showLicenseDialog = true },
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                    ProfileMenuRow(
                                        icon = Icons.Rounded.Warning,
                                        title = "免责声明",
                                        trailingValue = "仅供学习研究",
                                        onClick = { showDisclaimerDialog = true },
                                    )
                                }
                            }
                        }
                    }
                }

                // Subtle Logout Button
                item(key = "profile_logout") {
                    ExpressiveEntrance(delayMillis = 120) {
                        OutlinedButton(
                            onClick = { showLogoutDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                            shape = shapes.buttonShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("退出登录", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    trailingValue: String,
    highlightTrailing: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            ExpressiveIconBadge(
                icon = icon,
                contentDescription = null,
                size = 36.dp,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                scalloped = false,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = trailingValue,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (highlightTrailing) FontWeight.SemiBold else FontWeight.Normal,
                color = if (highlightTrailing) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RechargeBottomSheet(
    quotas: List<RechargeQuotaItem>,
    isRecharging: Boolean,
    onRecharge: (moneyYuan: Double, quotaId: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val shapes = LocalExpressiveShapes.current
    val presetQuotas = remember(quotas) {
        val nonCustom = quotas.filter { !it.isCustom && it.quotaYuan > 0.0 }
        if (nonCustom.isNotEmpty()) {
            nonCustom
        } else {
            listOf(
                RechargeQuotaItem(id = "", quotaYuan = 10.0, label = "10元"),
                RechargeQuotaItem(id = "", quotaYuan = 20.0, label = "20元"),
                RechargeQuotaItem(id = "", quotaYuan = 30.0, label = "30元"),
                RechargeQuotaItem(id = "", quotaYuan = 50.0, label = "50元"),
                RechargeQuotaItem(id = "", quotaYuan = 100.0, label = "100元"),
            )
        }
    }

    var selectedQuotaId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedPresetAmount by rememberSaveable { mutableStateOf<Double?>(presetQuotas.firstOrNull()?.quotaYuan ?: 20.0) }
    var customAmountText by rememberSaveable { mutableStateOf("") }
    var useCustom by rememberSaveable { mutableStateOf(false) }

    val effectiveAmount = if (useCustom) customAmountText.trim().toDoubleOrNull() else selectedPresetAmount

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = shapes.heroCardShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ExpressiveIconBadge(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    size = 44.dp,
                    scalloped = true,
                )
                Column {
                    Text(
                        text = "钱包充值（支付宝）",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "拉起支付宝官方 SDK 付款，到账后自动刷新余额",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presetQuotas.forEach { quota ->
                    val isSelected = !useCustom && selectedPresetAmount == quota.quotaYuan
                    val chipText = buildString {
                        append("¥")
                        append(
                            if (quota.quotaYuan % 1.0 == 0.0) {
                                quota.quotaYuan.toInt().toString()
                            } else {
                                String.format(Locale.US, "%.2f", quota.quotaYuan)
                            },
                        )
                        if (quota.giftYuan > 0.0) {
                            append(" 送¥${String.format(Locale.US, "%.1f", quota.giftYuan)}")
                        }
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            useCustom = false
                            selectedPresetAmount = quota.quotaYuan
                            selectedQuotaId = quota.id.takeIf { it.isNotBlank() }
                        },
                        label = { Text(chipText) },
                    )
                }

                FilterChip(
                    selected = useCustom,
                    onClick = {
                        useCustom = true
                        selectedQuotaId = null
                    },
                    label = { Text("自定义金额") },
                )
            }

            if (useCustom) {
                OutlinedTextField(
                    value = customAmountText,
                    onValueChange = { customAmountText = it },
                    label = { Text("充值金额（元）") },
                    placeholder = { Text("例如 25 或 50.00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = shapes.cardShape,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Button(
                onClick = {
                    val amt = effectiveAmount
                    if (amt != null && amt > 0.0) {
                        onRecharge(amt, if (useCustom) null else selectedQuotaId)
                    }
                },
                enabled = !isRecharging && effectiveAmount != null && effectiveAmount > 0.0,
                shape = shapes.buttonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                if (isRecharging) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("正在拉起支付宝...")
                } else {
                    val amtText = effectiveAmount?.let { String.format(Locale.US, "¥%.2f", it) } ?: ""
                    Text(
                        text = if (amtText.isNotBlank()) "支付宝立即充值 $amtText" else "支付宝立即充值",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConsumeRecordsBottomSheet(
    records: List<ConsumeOrder>,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val shapes = LocalExpressiveShapes.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = shapes.heroCardShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "最近消费记录 (${records.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )

            if (records.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "近 30 天暂无消费记录",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(records, key = { it.orderId.ifBlank { it.hashCode().toString() } }) { record ->
                        val statusLabel = when (record.status.lowercase(Locale.ROOT)) {
                            "consuming" -> "进行中"
                            "finished" -> "已完成"
                            "prepare_pay", "waiting_pay" -> "待支付"
                            "cancled", "canceled" -> "已取消"
                            "refund" -> "已退款"
                            else -> record.status.ifBlank { "已记录" }
                        }
                        ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = record.deviceName.ifBlank { "洗浴设备 ${record.deviceId}" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = record.effectiveCreateAt.ifBlank { "订单 ${record.orderId}" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "¥${formatProfileFen(record.effectivePayMoneyFen)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OauthBindingsBottomSheet(
    bindings: List<OauthBindingItem>,
    onRemove: (OauthBindingItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val shapes = LocalExpressiveShapes.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = shapes.heroCardShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "第三方账号授权",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )

            if (bindings.isEmpty()) {
                Text(
                    text = "暂无第三方授权绑定记录",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            } else {
                bindings.forEach { binding ->
                    ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profileOauthLabel(binding.oauthType),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = binding.nickName.ifBlank { if (binding.isBound) "已授权" else "未绑定" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (binding.isBound) {
                                TextButton(onClick = { onRemove(binding) }) {
                                    Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("解绑")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CloudCardsBottomSheet(
    cards: List<StaffCardItem>,
    onBindCard: () -> Unit,
    onUnbindCard: (StaffCardItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val shapes = LocalExpressiveShapes.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = shapes.heroCardShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "云卡 / 实体卡 (${cards.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                FilledTonalButton(onClick = onBindCard, shape = shapes.buttonShape) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("绑定云卡")
                }
            }

            if (cards.isEmpty()) {
                Text(
                    text = "暂未绑定任何云卡或实体卡",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            } else {
                cards.forEach { card ->
                    ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = card.cardName.ifBlank { "云卡 ${card.cardNo}" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "卡号：${card.cardNo} · ${card.statusName} · ¥${formatProfileFen(card.balanceFen)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = { onUnbindCard(card) }) {
                                Text("解绑", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun profileOauthLabel(type: String): String = when (type.lowercase(Locale.ROOT)) {
    "alipay", "ali", "alipay_app" -> "支付宝"
    "wechat", "wx", "weixin" -> "微信"
    "qq" -> "QQ"
    else -> type.ifBlank { "第三方账号" }
}

private fun formatProfileFen(fen: Int): String =
    String.format(Locale.US, "%.2f", fen / 100.0)

private fun maskProfilePhone(phone: String?): String {
    val clean = phone?.trim().orEmpty()
    return if (clean.length == 11) {
        "${clean.take(3)}****${clean.takeLast(4)}"
    } else if (clean.isNotBlank()) {
        clean
    } else {
        "已连接住理账户"
    }
}

private object ProfileAvatarCache {
    private val cache = LruCache<String, Bitmap>(12)

    @Synchronized
    fun get(key: String): Bitmap? = cache.get(key)

    @Synchronized
    fun put(key: String, bitmap: Bitmap) {
        cache.put(key, bitmap)
    }
}

@Composable
internal fun UserAvatarBadge(
    localAvatarPath: String,
    avatarUrl: String,
    displayName: String,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier,
) {
    val localFile = remember(localAvatarPath) {
        localAvatarPath.trim().takeIf { it.isNotEmpty() }?.let { File(it) }?.takeIf { it.exists() && it.isFile }
    }
    val remoteUrl = remember(avatarUrl) {
        avatarUrl.trim().takeIf { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
    }
    val cacheKey = remember(localFile, remoteUrl) {
        when {
            localFile != null -> "local:${localFile.absolutePath}:${localFile.lastModified()}"
            remoteUrl != null -> "url:$remoteUrl"
            else -> null
        }
    }
    var bitmap by remember(cacheKey) {
        mutableStateOf(cacheKey?.let { ProfileAvatarCache.get(it) })
    }

    LaunchedEffect(cacheKey) {
        if (cacheKey != null && bitmap == null) {
            val loaded = withContext(Dispatchers.IO) {
                when {
                    localFile != null -> runCatching { BitmapFactory.decodeFile(localFile.absolutePath) }.getOrNull()
                    remoteUrl != null -> runCatching {
                        val conn = URL(remoteUrl).openConnection() as? HttpURLConnection ?: return@runCatching null
                        try {
                            conn.connectTimeout = 8_000
                            conn.readTimeout = 8_000
                            conn.instanceFollowRedirects = true
                            if (conn.responseCode in 200..299) {
                                val bytes = conn.inputStream.use { it.readBytes() }
                                if (bytes.isNotEmpty()) BitmapFactory.decodeByteArray(bytes, 0, bytes.size) else null
                            } else {
                                null
                            }
                        } finally {
                            conn.disconnect()
                        }
                    }.getOrNull()
                    else -> null
                }
            }
            if (loaded != null) {
                ProfileAvatarCache.put(cacheKey, loaded)
                bitmap = loaded
            }
        }
    }

    val currentBitmap = bitmap
    if (currentBitmap != null) {
        Image(
            bitmap = currentBitmap.asImageBitmap(),
            contentDescription = displayName.ifBlank { "用户头像" },
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape),
        )
    } else {
        ExpressiveIconBadge(
            icon = Icons.Rounded.Person,
            contentDescription = displayName.ifBlank { "用户头像" },
            size = size,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            scalloped = true,
            modifier = modifier,
        )
    }
}

private tailrec fun Context.findProfileActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findProfileActivity()
    else -> null
}

private fun openExternalUrl(context: Context, url: String) {
    if (url.isBlank()) return
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

/** 关于页 logo：直接从资源解码位图，避免 painterResource 对 mipmap 自适应图标 XML 的限制。 */
@Composable
private fun AppLogoImage(size: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap = remember {
        runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.ic_launcher_source)
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "whxinna-kmp 图标",
            modifier = modifier.size(size),
        )
    }
}
