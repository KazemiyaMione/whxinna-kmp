package com.whxinna.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.whxinna.app.pay.AlipayHelper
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
import com.whxinna.kmp.model.WithholdStatusInfo
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WalletBindingsScreen(
    uiState: WhxinnaUiState,
    viewModel: WhxinnaViewModel,
    onNavigateProfile: () -> Unit = {},
    onOpenThemeCustomizer: () -> Unit = {},
) {
    val context = LocalContext.current
    val shapes = LocalExpressiveShapes.current

    var actionFeedback by remember { mutableStateOf<String?>(null) }
    var showBindAlipayDialog by remember { mutableStateOf(false) }
    var showBindCardDialog by remember { mutableStateOf(false) }
    var pendingUnbindCard by remember { mutableStateOf<StaffCardItem?>(null) }
    var pendingRemoveOauth by remember { mutableStateOf<OauthBindingItem?>(null) }
    var pendingCancelOrder by remember { mutableStateOf<PendingOrderInfo?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refreshAccountAndPayData()
    }

    val wallet = uiState.wallet
    val related = uiState.userRelatedDetails
    val withhold = uiState.withholdStatus

    // Dialog: Bind / Edit Alipay payout account
    if (showBindAlipayDialog) {
        var alipayAccount by rememberSaveable {
            mutableStateOf(related?.alipayAccount ?: uiState.session?.userInfo?.alipayAccount.orEmpty())
        }
        var realName by rememberSaveable {
            mutableStateOf(related?.alipayAccountRealName ?: uiState.session?.userInfo?.alipayAccountRealName.orEmpty())
        }
        AlertDialog(
            onDismissRequest = { showBindAlipayDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Payment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = { Text("绑定 / 修改支付宝账号", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "用于账户余额退款与收款校验，请填写真实支付宝登录号与实名姓名。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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
                    Text("保存绑定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBindAlipayDialog = false }) {
                    Text("取消")
                }
            },
        )
    }

    // Dialog: Bind Cloud Card
    if (showBindCardDialog) {
        var cardId by rememberSaveable { mutableStateOf("") }
        var cardCode by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBindCardDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.CreditCard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = { Text("绑定云卡 / 校园卡", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                TextButton(onClick = { showBindCardDialog = false }) {
                    Text("取消")
                }
            },
        )
    }

    // Dialog: Unbind Cloud Card confirmation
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
                TextButton(onClick = { pendingUnbindCard = null }) {
                    Text("取消")
                }
            },
        )
    }

    // Dialog: Remove OAuth binding (requires 6-digit password)
    pendingRemoveOauth?.let { oauth ->
        var confirmPwd by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pendingRemoveOauth = null },
            title = { Text("解除 ${oauthDisplayName(oauth.oauthType)} 授权", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "请输入住理登录密码以确认解除「${oauth.nickName.ifBlank { oauthDisplayName(oauth.oauthType) }}」的第三方绑定。",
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
                TextButton(onClick = { pendingRemoveOauth = null }) {
                    Text("取消")
                }
            },
        )
    }

    // Dialog: Cancel pending unpaid order
    pendingCancelOrder?.let { order ->
        AlertDialog(
            onDismissRequest = { pendingCancelOrder = null },
            title = { Text("确认取消待支付订单？", fontWeight = FontWeight.Bold) },
            text = { Text("确定取消订单 ${order.orderId}（¥${formatFenMoney(order.payMoneyFen)}）吗？") },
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
                TextButton(onClick = { pendingCancelOrder = null }) {
                    Text("返回")
                }
            },
        )
    }

    Scaffold(
        containerColor = expressiveCanvasColor(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("钱包", fontWeight = FontWeight.Bold)
                        Text(
                            text = "余额、支付宝充值、云卡与消费账单",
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
                            contentDescription = "刷新钱包与绑定数据",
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
                // Hero Wallet Card
                item(key = "wallet_hero") {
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
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        ExpressiveIconBadge(
                                            icon = Icons.Rounded.AccountBalanceWallet,
                                            contentDescription = null,
                                            size = 46.dp,
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                            scalloped = true,
                                        )
                                        Column {
                                            Text(
                                                text = "账户总余额",
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                            Text(
                                                text = "¥${formatFenMoney(uiState.effectiveBalanceFen)}",
                                                style = MaterialTheme.typography.headlineMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                    FilledTonalButton(
                                        onClick = { viewModel.refreshAccountAndPayData() },
                                        enabled = !uiState.isRefreshingAccountData,
                                        shape = shapes.buttonShape,
                                    ) {
                                        Text("刷新")
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        shape = shapes.chipShape,
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CardGiftcard,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = if (uiState.effectiveCouponCount > 0 && uiState.effectiveGiftBalanceFen == 0) {
                                                    "代金券 ${uiState.effectiveCouponCount} 张"
                                                } else {
                                                    "补贴 ¥${formatFenMoney(uiState.effectiveGiftBalanceFen)}"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = onNavigateProfile,
                                        shape = shapes.chipShape,
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.VerifiedUser,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = if (withhold?.isAlipaySigned == true) "已签支付宝免密" else "未签免密代扣",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Inline feedback from Alipay launcher
                if (!actionFeedback.isNullOrBlank()) {
                    item(key = "alipay_feedback") {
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
                                TextButton(onClick = { actionFeedback = null }) {
                                    Text("知道了")
                                }
                            }
                        }
                    }
                }

                // Pending Unpaid Orders Warning Banner
                if (uiState.pendingOrders.isNotEmpty()) {
                    item(key = "pending_orders_section") {
                        ExpressiveEntrance(delayMillis = 40) {
                            ExpressiveTonalCard(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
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
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                    }

                                    uiState.pendingOrders.forEach { order ->
                                        Surface(
                                            shape = shapes.cardShape,
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Text(
                                                        text = order.deviceName.ifBlank { "订单 ${order.orderId}" },
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                    )
                                                    Text(
                                                        text = "¥${formatFenMoney(order.payMoneyFen)}",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.error,
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Button(
                                                        onClick = {
                                                            viewModel.continuePayPendingOrder(
                                                                orderId = order.orderId,
                                                                payChannelName = "alipay",
                                                                activity = context.findWalletActivity(),
                                                                onPayUrlReady = { url ->
                                                                    actionFeedback = AlipayHelper.openAlipayOrCopy(
                                                                        context = context,
                                                                        urlOrParams = url,
                                                                        label = "住理待支付订单",
                                                                    )
                                                                },
                                                            )
                                                        },
                                                        enabled = !uiState.isSubmittingAccountAction,
                                                        shape = shapes.buttonShape,
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Text("支付宝支付")
                                                    }
                                                    OutlinedButton(
                                                        onClick = { pendingCancelOrder = order },
                                                        enabled = !uiState.isSubmittingAccountAction,
                                                        shape = shapes.buttonShape,
                                                    ) {
                                                        Text("取消")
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

                // Section 0: Wallet Recharge (Alipay SDK)
                item(key = "wallet_recharge_section") {
                    ExpressiveEntrance(delayMillis = 55) {
                        WalletRechargeCard(
                            quotas = uiState.rechargeQuotas,
                            isRecharging = uiState.isRecharging,
                            onRecharge = { moneyYuan, quotaId ->
                                val activity = context.findWalletActivity()
                                if (activity != null) {
                                    viewModel.rechargeWithAlipay(
                                        activity = activity,
                                        moneyYuan = moneyYuan,
                                        quotaId = quotaId,
                                    )
                                }
                            },
                        )
                    }
                }

                // Section 1: Alipay & Withhold Agreement + OAuth Bindings
                item(key = "alipay_withhold_section") {
                    ExpressiveEntrance(delayMillis = 70) {
                        AlipayAndWithholdCard(
                            withhold = withhold,
                            boundAlipayAccount = related?.alipayAccount?.ifBlank {
                                uiState.session?.userInfo?.alipayAccount.orEmpty()
                            }.orEmpty(),
                            boundAlipayRealName = related?.alipayAccountRealName?.ifBlank {
                                uiState.session?.userInfo?.alipayAccountRealName.orEmpty()
                            }.orEmpty(),
                            oauthBindings = uiState.oauthBindings,
                            isSubmitting = uiState.isSubmittingAccountAction,
                            onSignAlipayWithhold = {
                                viewModel.requestAlipayAgreementSignParams { signUrl ->
                                    actionFeedback = AlipayHelper.openAlipayOrCopy(
                                        context = context,
                                        urlOrParams = signUrl,
                                        label = "住理支付宝免密签约",
                                    )
                                }
                            },
                            onRequestAgreementChannel = { channel ->
                                viewModel.requestWithholdAgreement(channel = channel) { signUrl ->
                                    actionFeedback = AlipayHelper.openAlipayOrCopy(
                                        context = context,
                                        urlOrParams = signUrl,
                                        label = "住理代扣签约",
                                    )
                                }
                            },
                            onEditAlipayAccount = { showBindAlipayDialog = true },
                            onRemoveOauth = { pendingRemoveOauth = it },
                        )
                    }
                }

                // Section 2: Cloud Cards / Campus Cards
                item(key = "cloud_cards_section") {
                    ExpressiveEntrance(delayMillis = 100) {
                        CloudCardsSection(
                            cards = uiState.cards,
                            onBindCard = { showBindCardDialog = true },
                            onUnbindCard = { pendingUnbindCard = it },
                        )
                    }
                }

                // Section 3: Consume Records Header
                item(key = "records_header") {
                    ExpressiveEntrance(delayMillis = 130) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "最近消费记录 (${uiState.consumeRecords.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                if (uiState.consumeRecords.isEmpty()) {
                    item(key = "records_empty") {
                        ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "暂无消费记录",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = uiState.consumeRecords,
                        key = { it.orderId.ifBlank { it.hashCode().toString() } },
                    ) { record ->
                        ConsumeRecordCard(record = record)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlipayAndWithholdCard(
    withhold: WithholdStatusInfo?,
    boundAlipayAccount: String,
    boundAlipayRealName: String,
    oauthBindings: List<OauthBindingItem>,
    isSubmitting: Boolean,
    onSignAlipayWithhold: () -> Unit,
    onRequestAgreementChannel: (Int) -> Unit,
    onEditAlipayAccount: () -> Unit,
    onRemoveOauth: (OauthBindingItem) -> Unit,
) {
    val shapes = LocalExpressiveShapes.current
    ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ExpressiveIconBadge(
                    icon = Icons.Rounded.Payment,
                    contentDescription = null,
                    size = 42.dp,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    scalloped = true,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "支付宝与免密代扣",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "签约后洗浴结束自动结算，无需手动补缴",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Withhold Status Pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatusPill(
                    label = if (withhold?.isAlipaySigned == true) "支付宝免密：已签约" else "支付宝免密：未签约",
                    active = withhold?.isAlipaySigned == true,
                )
                StatusPill(
                    label = if (withhold?.isWechatSigned == true || withhold?.isWxPayScoreSigned == true) {
                        "微信代扣/支付分：已签约"
                    } else {
                        "微信代扣：未签约"
                    },
                    active = withhold?.isWechatSigned == true || withhold?.isWxPayScoreSigned == true,
                )
                if (withhold?.isUnionPaySigned == true) {
                    StatusPill(label = "云闪付：已签约", active = true)
                }
            }

            // Primary Sign Alipay Withhold button
            val signInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = onSignAlipayWithhold,
                enabled = !isSubmitting,
                interactionSource = signInteraction,
                shape = shapes.buttonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .expressivePressScale(signInteraction),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (withhold?.isAlipaySigned == true) "重新拉起支付宝免密签约" else "签约支付宝免密 / 代扣",
                    fontWeight = FontWeight.SemiBold,
                )
            }

            FilledTonalButton(
                onClick = { onRequestAgreementChannel(1) },
                enabled = !isSubmitting,
                shape = shapes.buttonShape,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("通过标准代扣协议签约（支付宝渠道）")
            }

            HorizontalDivider()

            // Bound Alipay Payout Account
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "支付宝收款 / 退款账号",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (boundAlipayAccount.isNotBlank()) {
                            "$boundAlipayAccount${if (boundAlipayRealName.isNotBlank()) " ($boundAlipayRealName)" else ""}"
                        } else {
                            "未绑定"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = onEditAlipayAccount,
                    shape = shapes.buttonShape,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (boundAlipayAccount.isNotBlank()) "修改" else "绑定")
                }
            }

            // Third-Party OAuth Bindings
            HorizontalDivider()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "第三方账号授权 (${oauthBindings.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (oauthBindings.isEmpty()) {
                Text(
                    text = "暂无第三方授权绑定记录",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    oauthBindings.forEach { binding ->
                        Surface(
                            shape = shapes.cardShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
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
                                        text = oauthDisplayName(binding.oauthType),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = binding.nickName.ifBlank {
                                            if (binding.isBound) "已授权绑定" else "未绑定"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (binding.isBound) {
                                    TextButton(onClick = { onRemoveOauth(binding) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.LinkOff,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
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
}

@Composable
private fun CloudCardsSection(
    cards: List<StaffCardItem>,
    onBindCard: () -> Unit,
    onUnbindCard: (StaffCardItem) -> Unit,
) {
    val shapes = LocalExpressiveShapes.current
    ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ExpressiveIconBadge(
                        icon = Icons.Rounded.CreditCard,
                        contentDescription = null,
                        size = 40.dp,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        scalloped = true,
                    )
                    Column {
                        Text(
                            text = "云卡 / 实体卡 (${cards.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "管理已绑定的校园云卡与水控卡",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onBindCard,
                    shape = shapes.buttonShape,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("绑定云卡")
                }
            }

            if (cards.isEmpty()) {
                Text(
                    text = "暂未绑定任何云卡或实体卡",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    cards.forEach { card ->
                        Surface(
                            shape = shapes.cardShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = card.cardName.ifBlank { "云卡 ${card.cardNo}" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "卡号：${card.cardNo} · ${card.statusName} · ¥${formatFenMoney(card.balanceFen)}",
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
}

@Composable
private fun ConsumeRecordCard(record: ConsumeOrder) {
    val statusLabel = when (record.status.lowercase(Locale.ROOT)) {
        "consuming" -> "进行中"
        "finished" -> "已完成"
        "prepare_pay", "waiting_pay" -> "待支付"
        "cancled", "canceled" -> "已取消"
        "refund" -> "已退款"
        else -> record.status.ifBlank { "已记录" }
    }
    val statusContainer = when {
        record.isConsuming -> MaterialTheme.colorScheme.tertiaryContainer
        record.isPendingPay -> MaterialTheme.colorScheme.errorContainer
        record.isTerminal -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val statusContent = when {
        record.isConsuming -> MaterialTheme.colorScheme.onTertiaryContainer
        record.isPendingPay -> MaterialTheme.colorScheme.onErrorContainer
        record.isTerminal -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = record.deviceName.ifBlank { "洗浴设备 ${record.deviceId}" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = record.effectiveCreateAt.ifBlank { "订单号 ${record.orderId}" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "¥${formatFenMoney(record.effectivePayMoneyFen)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusContainer,
                    contentColor = statusContent,
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPill(label: String, active: Boolean) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        contentColor = if (active) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

private fun oauthDisplayName(type: String): String = when (type.lowercase(Locale.ROOT)) {
    "alipay", "ali" -> "支付宝"
    "wechat", "wx", "weixin" -> "微信"
    "qq" -> "QQ"
    else -> type.ifBlank { "第三方账号" }
}

private fun formatFenMoney(fen: Int): String =
    String.format(Locale.US, "%.2f", fen / 100.0)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalletRechargeCard(
    quotas: List<RechargeQuotaItem>,
    isRecharging: Boolean,
    onRecharge: (moneyYuan: Double, quotaId: String?) -> Unit,
) {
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

    val effectiveAmount = if (useCustom) {
        customAmountText.trim().toDoubleOrNull()
    } else {
        selectedPresetAmount
    }

    ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ExpressiveIconBadge(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    size = 42.dp,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    scalloped = true,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "钱包充值（支付宝）",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "调用支付宝客户端安全支付，到账后自动刷新余额",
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

            val rechargeInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = {
                    val amt = effectiveAmount
                    if (amt != null && amt > 0.0) {
                        onRecharge(amt, if (useCustom) null else selectedQuotaId)
                    }
                },
                enabled = !isRecharging && effectiveAmount != null && effectiveAmount > 0.0,
                interactionSource = rechargeInteraction,
                shape = shapes.buttonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .expressivePressScale(rechargeInteraction),
            ) {
                if (isRecharging) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("正在拉起支付宝充值...")
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Payment,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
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

private tailrec fun Context.findWalletActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findWalletActivity()
    else -> null
}
