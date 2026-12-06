package com.whxinna.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shower
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.whxinna.app.ui.theme.ExpressiveActionTile
import com.whxinna.app.ui.theme.ExpressiveEntrance
import com.whxinna.app.ui.theme.ExpressiveHeroCard
import com.whxinna.app.ui.theme.ExpressiveIconBadge
import com.whxinna.app.ui.theme.ExpressiveThemeButton
import com.whxinna.app.ui.theme.ExpressiveTonalCard
import com.whxinna.app.ui.theme.LocalExpressiveShapes
import com.whxinna.app.ui.theme.PulsingStatusDot
import com.whxinna.app.ui.theme.expressiveCanvasColor
import com.whxinna.app.ui.theme.expressiveCardSurfaceColor
import com.whxinna.app.ui.theme.expressivePressScale
import com.whxinna.app.viewmodel.WhxinnaUiState
import com.whxinna.app.viewmodel.WhxinnaViewModel
import com.whxinna.kmp.model.BoundDevice
import com.whxinna.kmp.model.ConsumeOrder
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeBoundDevicesScreen(
    uiState: WhxinnaUiState,
    viewModel: WhxinnaViewModel,
    onNavigateFinder: (mode: Int) -> Unit,
    onNavigateBath: () -> Unit,
    onNavigateAccount: () -> Unit,
    onOpenThemeCustomizer: () -> Unit,
    onOpenProjectSwitcher: () -> Unit,
) {
    LaunchedEffect(Unit) {
        if (uiState.wallet == null && !uiState.isRefreshingHome) {
            viewModel.refreshHomeData()
        }
    }

    val project = uiState.session?.projectInfo
    val activeOrder = uiState.activeOrder?.takeIf { it.isConsuming }

    Scaffold(
        containerColor = expressiveCanvasColor(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("住理洗浴", fontWeight = FontWeight.Bold)
                        Text(
                            text = project?.projectName?.ifBlank { "校园智慧洗浴" } ?: "校园智慧洗浴",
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
                        onClick = { viewModel.refreshHomeData() },
                        enabled = !uiState.isRefreshingHome,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "刷新首页",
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
            if (uiState.isRefreshingHome) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Hero Account & Wallet Card
                item(key = "hero_account") {
                    ExpressiveEntrance(delayMillis = 0) {
                        AccountHeroCard(
                            displayName = uiState.effectiveDisplayName,
                            maskedPhone = uiState.maskedPhone.ifBlank { "已连接住理账户" },
                            localAvatarPath = uiState.localAvatarPath,
                            avatarUrl = uiState.oauthAvatarUrl,
                            projectName = project?.projectName?.ifBlank { "未绑定学校/项目" } ?: "未绑定学校/项目",
                            totalBalanceFen = uiState.effectiveBalanceFen,
                            giftBalanceFen = uiState.effectiveGiftBalanceFen,
                            couponCount = uiState.effectiveCouponCount,
                            pendingOrderCount = uiState.pendingOrders.size,
                            onSwitchProject = onOpenProjectSwitcher,
                            onOpenWallet = onNavigateAccount,
                            onLogout = { viewModel.logout() },
                        )
                    }
                }

                // Active Bath Session Banner with direct Stop button
                if (activeOrder != null) {
                    item(key = "active_bath_banner") {
                        ExpressiveEntrance(delayMillis = 40) {
                            ActiveBathBanner(
                                order = activeOrder,
                                elapsedSeconds = uiState.bathElapsedSeconds,
                                isEnding = uiState.isEndingBath,
                                onStopBath = { viewModel.endBath() },
                                onOpenBath = onNavigateBath,
                            )
                        }
                    }
                }

                // Quick Actions Row
                item(key = "quick_actions") {
                    ExpressiveEntrance(delayMillis = 65) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ExpressiveActionTile(
                                title = "楼栋查找",
                                subtitle = "按楼层房间",
                                icon = Icons.Rounded.Apartment,
                                onClick = { onNavigateFinder(0) },
                                badgeColor = MaterialTheme.colorScheme.primaryContainer,
                                badgeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            ExpressiveActionTile(
                                title = "编号绑定",
                                subtitle = "设备号/MAC",
                                icon = Icons.Rounded.Pin,
                                onClick = { onNavigateFinder(1) },
                                badgeColor = MaterialTheme.colorScheme.secondaryContainer,
                                badgeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            ExpressiveActionTile(
                                title = "蓝牙扫描",
                                subtitle = "附近 XN 花洒",
                                icon = Icons.Rounded.Bluetooth,
                                onClick = { onNavigateFinder(2) },
                                badgeColor = MaterialTheme.colorScheme.tertiaryContainer,
                                badgeContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Bound Devices Section Header
                item(key = "bound_header") {
                    ExpressiveEntrance(delayMillis = 100) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "已绑定设备 (${uiState.boundDevices.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            if (uiState.boundDevices.isNotEmpty()) {
                                AssistChip(
                                    onClick = { onNavigateFinder(0) },
                                    label = { Text("添加设备") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                )
                            }
                        }
                    }
                }

                if (uiState.boundDevices.isEmpty()) {
                    item(key = "empty_bound") {
                        ExpressiveEntrance(delayMillis = 130) {
                            EmptyBoundDevicesCard(
                                onFindAndBind = { onNavigateFinder(0) },
                                onBindById = { onNavigateFinder(1) },
                            )
                        }
                    }
                } else {
                    items(
                        items = uiState.boundDevices,
                        key = { it.deviceId },
                    ) { bound ->
                        BoundDeviceCard(
                            bound = bound,
                            isActiveSession = activeOrder?.deviceId == bound.deviceId,
                            isRefreshingStatus = uiState.isRefreshingDeviceStatus,
                            onStartBath = {
                                viewModel.selectBoundDeviceForBath(bound)
                                onNavigateBath()
                            },
                            onRefreshStatus = { viewModel.refreshDeviceStatus(bound.deviceId) },
                            onUnbind = { viewModel.unbindDevice(bound.deviceId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountHeroCard(
    displayName: String,
    maskedPhone: String,
    localAvatarPath: String,
    avatarUrl: String,
    projectName: String,
    totalBalanceFen: Int,
    giftBalanceFen: Int,
    couponCount: Int,
    pendingOrderCount: Int,
    onSwitchProject: () -> Unit,
    onOpenWallet: () -> Unit,
    onLogout: () -> Unit,
) {
    val shapes = LocalExpressiveShapes.current

    ExpressiveHeroCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // User Info + Logout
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
                        localAvatarPath = localAvatarPath,
                        avatarUrl = avatarUrl,
                        displayName = displayName,
                        size = 48.dp,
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
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
                        )
                    }
                }

                IconButton(onClick = onLogout) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "退出登录",
                    )
                }
            }

            // School / Project pill with Switch action
            Surface(
                onClick = onSwitchProject,
                shape = shapes.chipShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = projectName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "切换",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // Wallet Balance & Gift/Subsidy Row (clickable to Wallet/Bindings tab)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = onOpenWallet,
                    shape = shapes.cardShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = "钱包余额",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "¥${formatFen(totalBalanceFen)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Surface(
                    onClick = onOpenWallet,
                    shape = shapes.cardShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = if (couponCount > 0) "补贴 / 代金券" else "补贴 / 赠金",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = if (couponCount > 0 && giftBalanceFen == 0) {
                                    "${couponCount} 张"
                                } else {
                                    "¥${formatFen(giftBalanceFen)}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            if (pendingOrderCount > 0) {
                Surface(
                    onClick = onOpenWallet,
                    shape = shapes.chipShape,
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "有 $pendingOrderCount 笔待支付订单",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Text(
                            text = "去处理 >",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveBathBanner(
    order: ConsumeOrder,
    elapsedSeconds: Int,
    isEnding: Boolean,
    onStopBath: () -> Unit,
    onOpenBath: () -> Unit,
) {
    val shapes = LocalExpressiveShapes.current
    ExpressiveTonalCard(
        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
        onClick = onOpenBath,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PulsingStatusDot(
                    color = MaterialTheme.colorScheme.tertiary,
                    size = 10.dp,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "正在洗浴中 · ${formatElapsed(elapsedSeconds)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Text(
                        text = order.deviceName.ifBlank { "设备 ${order.deviceId}" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val stopInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = onStopBath,
                    enabled = !isEnding,
                    interactionSource = stopInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    shape = shapes.buttonShape,
                    modifier = Modifier
                        .weight(1f)
                        .expressivePressScale(stopInteraction),
                ) {
                    if (isEnding) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onError,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("正在结束...")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("结束洗浴", fontWeight = FontWeight.Bold)
                    }
                }

                FilledTonalButton(
                    onClick = onOpenBath,
                    shape = shapes.buttonShape,
                ) {
                    Text("进入控制")
                }
            }
        }
    }
}

@Composable
private fun BoundDeviceCard(
    bound: BoundDevice,
    isActiveSession: Boolean,
    isRefreshingStatus: Boolean,
    onStartBath: () -> Unit,
    onRefreshStatus: () -> Unit,
    onUnbind: () -> Unit,
) {
    val shapes = LocalExpressiveShapes.current
    val info = bound.deviceInfo
    val isBle = info?.isBleDevice == true
    val statusText = when {
        isActiveSession -> "洗浴中"
        info != null -> info.statusText
        else -> "就绪"
    }
    val statusContainer = when {
        isActiveSession -> MaterialTheme.colorScheme.tertiaryContainer
        info?.isRepairing == true -> MaterialTheme.colorScheme.errorContainer
        info?.isBusy == true || info?.isReserved == true -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val statusContent = when {
        isActiveSession -> MaterialTheme.colorScheme.onTertiaryContainer
        info?.isRepairing == true -> MaterialTheme.colorScheme.onErrorContainer
        info?.isBusy == true || info?.isReserved == true -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    val location = info?.locationText?.ifBlank { bound.locationText } ?: bound.locationText

    ExpressiveTonalCard(
        containerColor = expressiveCardSurfaceColor(),
        onClick = onStartBath,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ExpressiveIconBadge(
                    icon = Icons.Rounded.Shower,
                    contentDescription = null,
                    size = 46.dp,
                    containerColor = if (isActiveSession) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (isActiveSession) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    scalloped = true,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = bound.deviceName.ifBlank { "洗浴设备 ${bound.deviceId}" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "编号：${bound.deviceId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = statusContainer,
                        contentColor = statusContent,
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ) {
                        Text(
                            text = if (isBle) "BLE 蓝牙" else "4G/GPRS",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            if (location.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = location,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val startInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = onStartBath,
                    interactionSource = startInteraction,
                    shape = shapes.buttonShape,
                    modifier = Modifier
                        .weight(1f)
                        .expressivePressScale(startInteraction),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isActiveSession) "查看洗浴" else "开启洗浴")
                }

                IconButton(
                    onClick = onRefreshStatus,
                    enabled = !isRefreshingStatus,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "刷新设备状态",
                    )
                }

                OutlinedButton(
                    onClick = onUnbind,
                    shape = shapes.buttonShape,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("解绑")
                }
            }
        }
    }
}

@Composable
private fun EmptyBoundDevicesCard(
    onFindAndBind: () -> Unit,
    onBindById: () -> Unit,
) {
    val shapes = LocalExpressiveShapes.current
    ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ExpressiveIconBadge(
                icon = Icons.Rounded.Shower,
                contentDescription = null,
                size = 56.dp,
                scalloped = true,
            )
            Text(
                text = "暂无已绑定洗浴设备",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "绑定宿舍或常用洗浴设备后，下次可从首页一键开启洗浴。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onFindAndBind,
                    shape = shapes.buttonShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("查找并绑定")
                }
                FilledTonalButton(
                    onClick = onBindById,
                    shape = shapes.buttonShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pin,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("按编号绑定")
                }
            }
        }
    }
}

private fun formatFen(fen: Int): String =
    String.format(Locale.US, "%.2f", fen / 100.0)

private fun formatElapsed(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

private fun maskPhone(phone: String?): String {
    val clean = phone?.trim().orEmpty()
    return if (clean.length == 11) {
        "${clean.take(3)}****${clean.takeLast(4)}"
    } else if (clean.isNotBlank()) {
        clean
    } else {
        "已连接住理账户"
    }
}
