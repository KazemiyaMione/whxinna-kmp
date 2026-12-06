package com.whxinna.app.ui.screens

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shower
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Timer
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.whxinna.kmp.model.ChargeRuleInfo
import com.whxinna.kmp.model.ConsumeOrder
import com.whxinna.kmp.model.DeviceInfo
import com.whxinna.kmp.model.PayMethodItem
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BathControlScreen(
    uiState: WhxinnaUiState,
    viewModel: WhxinnaViewModel,
    onNavigateHome: () -> Unit,
    onNavigateFinder: () -> Unit,
    onNavigateAccount: () -> Unit = {},
    onOpenThemeCustomizer: () -> Unit = {},
) {
    val shapes = LocalExpressiveShapes.current
    val device = uiState.selectedDevice
    val activeOrder = uiState.activeOrder?.takeIf { it.isConsuming }
    val isConsuming = activeOrder != null
    val isBound = device != null && uiState.boundDevices.any { it.deviceId == device.deviceId }
    var showForceEndDialog by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        viewModel.setBathScreenVisible(true)
        onDispose {
            viewModel.setBathScreenVisible(false)
        }
    }

    LaunchedEffect(device?.deviceId) {
        if (device != null && uiState.payMethods.isEmpty()) {
            viewModel.refreshPayMethods(device.deviceId)
        }
    }

    if (showForceEndDialog) {
        AlertDialog(
            onDismissRequest = { showForceEndDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = { Text("确认强制结束洗浴？", fontWeight = FontWeight.Bold) },
            text = {
                Text("仅在设备无响应或常规结束失败时使用强制结束，系统将直接向服务端申请强制结算当前订单。")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showForceEndDialog = false
                        viewModel.forceEndBath()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    shape = shapes.buttonShape,
                ) {
                    Text("确认强制结束")
                }
            },
            dismissButton = {
                TextButton(onClick = { showForceEndDialog = false }) {
                    Text("取消")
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
                        Text("洗浴控制", fontWeight = FontWeight.Bold)
                        Text(
                            text = device?.deviceName?.ifBlank { "设备 ${device.deviceId}" } ?: "选择设备并控制水阀",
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
                    if (device != null) {
                        IconButton(
                            onClick = {
                                if (isBound) {
                                    viewModel.unbindDevice(device.deviceId)
                                } else {
                                    viewModel.bindDevice(device)
                                }
                            },
                        ) {
                            Icon(
                                imageVector = if (isBound) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = if (isBound) "取消绑定" else "绑定常用设备",
                                tint = if (isBound) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(
                            onClick = { viewModel.refreshDeviceStatus(device.deviceId) },
                            enabled = !uiState.isLoadingDeviceDetail && !uiState.isRefreshingDeviceStatus,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "刷新设备状态",
                            )
                        }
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
            if (uiState.isLoadingDeviceDetail || uiState.isRefreshingDeviceStatus || uiState.isStartingBath || uiState.isEndingBath) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (device == null && activeOrder == null) {
                    item(key = "no_device_selected") {
                        ExpressiveEntrance(delayMillis = 0) {
                            NoDeviceSelectedCard(
                                onNavigateHome = onNavigateHome,
                                onNavigateFinder = onNavigateFinder,
                            )
                        }
                    }
                } else {
                    // Hero Device Card (shown whenever device is selected)
                    if (device != null) {
                        item(key = "bath_hero") {
                            ExpressiveEntrance(delayMillis = 0) {
                                BathDeviceHeroCard(
                                    device = device,
                                    isConsuming = isConsuming,
                                    isBound = isBound,
                                    isRefreshingStatus = uiState.isRefreshingDeviceStatus,
                                    lastDeviceSyncTime = uiState.lastDeviceSyncTime,
                                    onRefreshStatus = { viewModel.refreshDeviceStatus(device.deviceId) },
                                    onToggleBind = {
                                        if (isBound) viewModel.unbindDevice(device.deviceId) else viewModel.bindDevice(device)
                                    },
                                    onSwitchDevice = onNavigateFinder,
                                )
                            }
                        }
                    }

                    // Inline error card (especially helpful when endBath fails so user sees why & can retry)
                    if (!uiState.errorMessage.isNullOrBlank()) {
                        item(key = "bath_inline_error") {
                            ExpressiveTonalCard(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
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
                                        text = uiState.errorMessage,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = { viewModel.clearError() }) {
                                        Text("关闭", color = MaterialTheme.colorScheme.onErrorContainer)
                                    }
                                }
                            }
                        }
                    }

                    // Live Session Card (when showering or starting/ending or logs exist)
                    if (isConsuming || uiState.isStartingBath || uiState.isEndingBath || uiState.bathProcessLogs.isNotEmpty()) {
                        item(key = "live_session") {
                            ExpressiveEntrance(delayMillis = 45) {
                                LiveBathSessionCard(
                                    activeOrder = activeOrder,
                                    elapsedSeconds = uiState.bathElapsedSeconds,
                                    isStarting = uiState.isStartingBath,
                                    isEnding = uiState.isEndingBath,
                                    isPollingOrder = uiState.isPollingOrder,
                                    lastOrderPollTime = uiState.lastOrderPollTime,
                                    processLogs = uiState.bathProcessLogs,
                                )
                            }
                        }
                    }

                    // Payment Method Selector Strip before starting bath
                    if (!isConsuming && device != null) {
                        item(key = "pay_method_selector") {
                            ExpressiveEntrance(delayMillis = 70) {
                                PayMethodSelectorCard(
                                    payMethods = uiState.payMethods,
                                    selectedPayChannel = uiState.selectedPayChannel,
                                    selectedCardNo = uiState.selectedCardNo,
                                    onSelect = { pm -> viewModel.selectPayMethod(pm.payChannel, pm.cardNo) },
                                    onManagePayments = onNavigateAccount,
                                )
                            }
                        }
                    }

                    // Charge Rule Card
                    uiState.chargeRule?.let { rule ->
                        item(key = "charge_rule") {
                            ExpressiveEntrance(delayMillis = 95) {
                                ChargeRuleCard(rule = rule)
                            }
                        }
                    }

                    // Primary Control Buttons
                    item(key = "bath_actions") {
                        ExpressiveEntrance(delayMillis = 120) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (isConsuming) {
                                    val stopInteraction = remember { MutableInteractionSource() }
                                    Button(
                                        onClick = { viewModel.endBath() },
                                        enabled = !uiState.isEndingBath,
                                        interactionSource = stopInteraction,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.error,
                                            contentColor = MaterialTheme.colorScheme.onError,
                                        ),
                                        shape = shapes.buttonShape,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .expressivePressScale(stopInteraction),
                                    ) {
                                        if (uiState.isEndingBath) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onError,
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("正在结束洗浴...")
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Stop,
                                                contentDescription = null,
                                                modifier = Modifier.size(22.dp),
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "结束洗浴",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = { showForceEndDialog = true },
                                            enabled = !uiState.isEndingBath,
                                            shape = shapes.buttonShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Warning,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("强制结束")
                                        }

                                        FilledTonalButton(
                                            onClick = onNavigateFinder,
                                            shape = shapes.buttonShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SwapHoriz,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("切换设备")
                                        }
                                    }
                                } else if (device != null) {
                                    // Match H5 zn(): only status == 6 (维护中) disables start;
                                    // stale consume_status == 2 ("繁忙") must remain tappable so the
                                    // server refreshes live status via collect_gprs_device_status.
                                    val isInMaintenance = device.status == 6
                                    val startInteraction = remember { MutableInteractionSource() }
                                    Button(
                                        onClick = { viewModel.startBath() },
                                        enabled = !isInMaintenance && !uiState.isStartingBath && !uiState.isEndingBath,
                                        interactionSource = startInteraction,
                                        shape = shapes.buttonShape,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .expressivePressScale(startInteraction),
                                    ) {
                                        if (uiState.isStartingBath) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text("正在下发开阀指令...")
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                modifier = Modifier.size(22.dp),
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = when {
                                                    isInMaintenance -> "设备维护中，暂不可开启"
                                                    device.isBusy -> "开启洗浴（将实时检测状态）"
                                                    else -> "开启洗浴"
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }

                                    FilledTonalButton(
                                        onClick = onNavigateFinder,
                                        shape = shapes.buttonShape,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SwapHoriz,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("切换其他洗浴设备")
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
private fun PayMethodSelectorCard(
    payMethods: List<PayMethodItem>,
    selectedPayChannel: Int?,
    selectedCardNo: String,
    onSelect: (PayMethodItem) -> Unit,
    onManagePayments: () -> Unit,
) {
    ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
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
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "支付方式",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                TextButton(onClick = onManagePayments) {
                    Text("绑定 / 签约 >")
                }
            }

            if (payMethods.isEmpty()) {
                Text(
                    text = "将使用默认账户钱包扣款（可在「钱包/绑定」页配置支付宝免密与云卡）。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        items = payMethods,
                        key = { "${it.payChannel}_${it.cardNo}" },
                    ) { pm ->
                        val selected = selectedPayChannel == pm.payChannel &&
                            (pm.cardNo.isBlank() || pm.cardNo == selectedCardNo)
                        val label = buildString {
                            append(pm.name.ifBlank { "渠道 ${pm.payChannel}" })
                            if (pm.balanceFen > 0) {
                                append(" (¥${String.format(Locale.US, "%.2f", pm.balanceFen / 100.0)})")
                            }
                        }
                        FilterChip(
                            selected = selected,
                            enabled = pm.enabled,
                            onClick = { onSelect(pm) },
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else {
                                null
                            },
                            label = { Text(label) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoDeviceSelectedCard(
    onNavigateHome: () -> Unit,
    onNavigateFinder: () -> Unit,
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
                size = 64.dp,
                scalloped = true,
            )
            Text(
                text = "尚未选择洗浴设备",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "请从首页已绑定设备中点选，或前往找设备页按楼栋、编号或蓝牙扫描选择花洒。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onNavigateHome,
                shape = shapes.buttonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("从已绑定设备选择")
            }
            FilledTonalButton(
                onClick = onNavigateFinder,
                shape = shapes.buttonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("打开设备查找")
            }
        }
    }
}

@Composable
private fun BathDeviceHeroCard(
    device: DeviceInfo,
    isConsuming: Boolean,
    isBound: Boolean,
    isRefreshingStatus: Boolean,
    lastDeviceSyncTime: String,
    onRefreshStatus: () -> Unit,
    onToggleBind: () -> Unit,
    onSwitchDevice: () -> Unit,
) {
    val shapes = LocalExpressiveShapes.current
    ExpressiveHeroCard(
        containerColor = if (isConsuming) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        contentColor = if (isConsuming) {
            MaterialTheme.colorScheme.onTertiaryContainer
        } else {
            MaterialTheme.colorScheme.onPrimaryContainer
        },
        accentColor = if (isConsuming) {
            MaterialTheme.colorScheme.tertiary
        } else {
            MaterialTheme.colorScheme.primary
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                    ExpressiveIconBadge(
                        icon = Icons.Rounded.Shower,
                        contentDescription = null,
                        size = 50.dp,
                        containerColor = if (isConsuming) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        contentColor = if (isConsuming) {
                            MaterialTheme.colorScheme.onTertiary
                        } else {
                            MaterialTheme.colorScheme.onPrimary
                        },
                        scalloped = true,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = device.deviceName.ifBlank { "洗浴设备 ${device.deviceId}" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "编号：${device.deviceId}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (isConsuming) {
                            PulsingStatusDot(
                                color = MaterialTheme.colorScheme.tertiary,
                                size = 8.dp,
                            )
                        }
                        Text(
                            text = if (isConsuming) "洗浴中" else device.statusText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Metadata pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = shapes.chipShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (device.isBleDevice) Icons.Rounded.Bluetooth else Icons.Rounded.CellTower,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = if (device.isBleDevice) "BLE 蓝牙控阀" else "4G/GPRS 远程控阀",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                Surface(
                    onClick = onToggleBind,
                    shape = shapes.chipShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (isBound) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = if (isBound) "已绑定常用" else "绑定为常用",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            if (device.locationText.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = device.locationText,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            val supplyTimeText = device.formattedWaterSupplyTime
            if (supplyTimeText.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "供水时段：$supplyTimeText",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            // Live device status sync row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (lastDeviceSyncTime.isNotBlank()) {
                        "上次同步 $lastDeviceSyncTime · 自动刷新中"
                    } else {
                        "每 10 秒自动同步设备状态"
                    },
                    style = MaterialTheme.typography.labelSmall,
                )
                Surface(
                    onClick = { if (!isRefreshingStatus) onRefreshStatus() },
                    shape = shapes.chipShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (isRefreshingStatus) "同步中..." else "刷新状态",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            if (device.bleMac.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "BLE MAC：${device.bleMac}",
                        style = MaterialTheme.typography.labelSmall,
                    )
                    TextButton(onClick = onSwitchDevice) {
                        Text("更换设备")
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveBathSessionCard(
    activeOrder: ConsumeOrder?,
    elapsedSeconds: Int,
    isStarting: Boolean,
    isEnding: Boolean,
    isPollingOrder: Boolean,
    lastOrderPollTime: String,
    processLogs: List<String>,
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "实时洗浴状态",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Surface(
                    shape = shapes.chipShape,
                    color = when {
                        isEnding -> MaterialTheme.colorScheme.errorContainer
                        isStarting -> MaterialTheme.colorScheme.secondaryContainer
                        activeOrder != null -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                ) {
                    Text(
                        text = when {
                            isEnding -> "正在结束..."
                            isStarting -> "正在开阀..."
                            activeOrder != null -> "出水计费中"
                            else -> "操作记录"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (activeOrder != null) {
                if (isPollingOrder || lastOrderPollTime.isNotBlank()) {
                    Surface(
                        shape = shapes.chipShape,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PulsingStatusDot(
                                color = MaterialTheme.colorScheme.primary,
                                size = 7.dp,
                            )
                            Text(
                                text = if (lastOrderPollTime.isNotBlank()) {
                                    "每 3 秒自动轮询 · 上次同步 $lastOrderPollTime"
                                } else {
                                    "每 3 秒自动轮询订单状态"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column {
                        Text(
                            text = "已洗浴时长",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatTimer(elapsedSeconds),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "订单号：${activeOrder.orderId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val moneyFen = activeOrder.effectivePayMoneyFen
                        if (moneyFen > 0) {
                            Text(
                                text = "当前费用：¥${String.format(Locale.US, "%.2f", moneyFen / 100.0)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            val parsedEntries = activeOrder?.parsedProcessLogs.orEmpty()
            val rawServerLog = activeOrder?.processLog?.takeIf { it.isNotBlank() && parsedEntries.isEmpty() }
            if (parsedEntries.isNotEmpty() || rawServerLog != null || processLogs.isNotEmpty()) {
                HorizontalDivider()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "设备与订单日志",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    parsedEntries.takeLast(6).forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (entry.isWarning) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            contentColor = if (entry.isWarning) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = entry.status.ifBlank { "状态更新" },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    if (entry.time.isNotBlank()) {
                                        Text(
                                            text = entry.time,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                                if (entry.detail.isNotBlank()) {
                                    Text(
                                        text = entry.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                    if (rawServerLog != null) {
                        Text(
                            text = "• 服务端：$rawServerLog",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    processLogs.takeLast(5).forEach { line ->
                        Text(
                            text = "• $line",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChargeRuleCard(rule: ChargeRuleInfo) {
    ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Payments,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = rule.ruleName.ifBlank { "计费规则" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "费率单价",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "¥${String.format(Locale.US, "%.2f", rule.unitPriceFen / 100.0)} ${rule.billingUnit}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (rule.preDeductFen > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "预扣金额",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "¥${String.format(Locale.US, "%.2f", rule.preDeductFen / 100.0)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            if (rule.minBalanceFen > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "最低开阀余额",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "¥${String.format(Locale.US, "%.2f", rule.minBalanceFen / 100.0)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            if (rule.description.isNotBlank()) {
                Text(
                    text = rule.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun formatTimer(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hours = safe / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    return if (hours > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
