package com.whxinna.app.ui.screens

import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shower
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.whxinna.app.ble.ScannedBleDevice
import com.whxinna.app.ble.WhxinnaBleManager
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
import com.whxinna.kmp.model.DeviceInfo

private val finderModes = listOf("楼栋查找", "编号/MAC", "蓝牙扫描")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceFinderScreen(
    uiState: WhxinnaUiState,
    viewModel: WhxinnaViewModel,
    preferredMode: Int = 0,
    onModeChanged: (Int) -> Unit = {},
    onNavigateBath: () -> Unit,
    onOpenThemeCustomizer: () -> Unit = {},
) {
    var selectedMode by rememberSaveable { mutableIntStateOf(preferredMode.coerceIn(0, 2)) }

    LaunchedEffect(preferredMode) {
        selectedMode = preferredMode.coerceIn(0, 2)
    }

    LaunchedEffect(selectedMode) {
        if (selectedMode == 0 && uiState.buildings.isEmpty() && !uiState.isLoadingFinder) {
            viewModel.loadBuildings()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (uiState.isBleScanning) {
                viewModel.stopBleScan()
            }
        }
    }

    Scaffold(
        containerColor = expressiveCanvasColor(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("找设备", fontWeight = FontWeight.Bold)
                        Text(
                            text = "按楼栋房间、设备编号或附近蓝牙定位花洒",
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
                    if (selectedMode == 0) {
                        IconButton(
                            onClick = { viewModel.loadBuildings() },
                            enabled = !uiState.isLoadingFinder,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "刷新楼栋与设备",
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
            if (uiState.isLoadingFinder || uiState.isLookingUpDevice) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // Segmented Mode Switcher
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                finderModes.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = selectedMode == index,
                        onClick = {
                            selectedMode = index
                            onModeChanged(index)
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = finderModes.size,
                        ),
                        label = {
                            Text(
                                text = label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }

            AnimatedContent(
                targetState = selectedMode,
                transitionSpec = {
                    fadeIn(tween(200, easing = FastOutSlowInEasing))
                        .togetherWith(fadeOut(tween(150)))
                },
                label = "finder_mode_content",
                modifier = Modifier.weight(1f),
            ) { mode ->
                when (mode) {
                    0 -> BuildingCascadeFinderTab(
                        uiState = uiState,
                        viewModel = viewModel,
                        onNavigateBath = onNavigateBath,
                    )
                    1 -> IdMacLookupTab(
                        uiState = uiState,
                        viewModel = viewModel,
                        onNavigateBath = onNavigateBath,
                    )
                    else -> BleScanFinderTab(
                        uiState = uiState,
                        viewModel = viewModel,
                        onNavigateBath = onNavigateBath,
                    )
                }
            }
        }
    }
}

@Composable
private fun BuildingCascadeFinderTab(
    uiState: WhxinnaUiState,
    viewModel: WhxinnaViewModel,
    onNavigateBath: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero summary for current selection
        item(key = "finder_hero") {
            ExpressiveEntrance(delayMillis = 0) {
                ExpressiveHeroCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ExpressiveIconBadge(
                            icon = Icons.Rounded.Search,
                            contentDescription = null,
                            size = 44.dp,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            scalloped = true,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            val loc = listOfNotNull(
                                uiState.selectedBuilding?.displayName,
                                uiState.selectedFloor?.displayName,
                                uiState.selectedRoom?.displayName,
                            ).joinToString(" · ")
                            Text(
                                text = loc.ifBlank { "选择楼栋与房间" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "共找到 ${uiState.roomDevices.size} 台设备 · 点击即可选择洗浴或绑定",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }

        // Cascading selectors card
        item(key = "cascade_selectors") {
            ExpressiveEntrance(delayMillis = 50) {
                ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Buildings
                        Text(
                            text = "楼栋",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (uiState.buildings.isEmpty()) {
                            Text(
                                text = if (uiState.isLoadingFinder) "正在加载楼栋..." else "暂无楼栋数据",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(uiState.buildings, key = { it.id }) { b ->
                                    FilterChip(
                                        selected = uiState.selectedBuilding?.id == b.id,
                                        onClick = { viewModel.selectBuilding(b) },
                                        label = { Text(b.displayName) },
                                    )
                                }
                            }
                        }

                        // Floors
                        if (uiState.floors.isNotEmpty()) {
                            Text(
                                text = "楼层",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(uiState.floors, key = { it.id }) { f ->
                                    FilterChip(
                                        selected = uiState.selectedFloor?.id == f.id,
                                        onClick = { viewModel.selectFloor(f) },
                                        label = { Text(f.displayName) },
                                    )
                                }
                            }
                        }

                        // Rooms
                        if (uiState.rooms.isNotEmpty()) {
                            Text(
                                text = "房间",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(uiState.rooms, key = { it.id }) { r ->
                                    FilterChip(
                                        selected = uiState.selectedRoom?.id == r.id,
                                        onClick = { viewModel.selectRoom(r) },
                                        label = { Text(r.displayName) },
                                    )
                                }
                            }
                        }

                        // Filter chip row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            FilterChip(
                                selected = uiState.bathOnlyFilter,
                                onClick = { viewModel.toggleBathOnlyFilter(!uiState.bathOnlyFilter) },
                                leadingIcon = if (uiState.bathOnlyFilter) {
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
                                label = { Text("仅看洗浴设备") },
                            )
                            Text(
                                text = "共 ${uiState.roomDevices.size} 台设备",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        if (uiState.roomDevices.isEmpty() && !uiState.isLoadingFinder) {
            item(key = "empty_room_devices") {
                ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "当前房间暂无可显示设备，可切换楼层房间或取消「仅看洗浴设备」。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(
                items = uiState.roomDevices,
                key = { it.deviceId },
            ) { device ->
                val isBound = uiState.boundDevices.any { it.deviceId == device.deviceId }
                FinderDeviceCard(
                    device = device,
                    isBound = isBound,
                    onToggleBind = {
                        if (isBound) viewModel.unbindDevice(device.deviceId) else viewModel.bindDevice(device)
                    },
                    onSelectForBath = {
                        viewModel.selectDeviceForBath(device)
                        onNavigateBath()
                    },
                )
            }
        }
    }
}

@Composable
private fun IdMacLookupTab(
    uiState: WhxinnaUiState,
    viewModel: WhxinnaViewModel,
    onNavigateBath: () -> Unit,
) {
    val shapes = LocalExpressiveShapes.current
    var input by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "lookup_form") {
            ExpressiveEntrance(delayMillis = 0) {
                ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "通过设备编号或蓝牙 MAC 查找",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "输入机身编号或蓝牙 MAC 地址（如 AA:BB:CC:11:22:02）快速定位设备。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            label = { Text("设备编号 / 蓝牙 MAC") },
                            placeholder = { Text("输入编号或 MAC 地址") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = shapes.cardShape,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            val idInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = { viewModel.lookupDeviceById(input) },
                                enabled = !uiState.isLookingUpDevice && input.isNotBlank(),
                                interactionSource = idInteraction,
                                shape = shapes.buttonShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .expressivePressScale(idInteraction),
                            ) {
                                Text("按编号查找")
                            }
                            FilledTonalButton(
                                onClick = { viewModel.lookupDeviceByMac(input) },
                                enabled = !uiState.isLookingUpDevice && input.isNotBlank(),
                                shape = shapes.buttonShape,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("按 MAC 查找")
                            }
                        }
                    }
                }
            }
        }

        val result = uiState.lookupResult
        if (result != null) {
            item(key = "lookup_result_${result.deviceId}") {
                val isBound = uiState.boundDevices.any { it.deviceId == result.deviceId }
                FinderDeviceCard(
                    device = result,
                    isBound = isBound,
                    onToggleBind = {
                        if (isBound) viewModel.unbindDevice(result.deviceId) else viewModel.bindDevice(result)
                    },
                    onSelectForBath = {
                        viewModel.selectDeviceForBath(result)
                        onNavigateBath()
                    },
                )
            }
        }
    }
}

@Composable
private fun BleScanFinderTab(
    uiState: WhxinnaUiState,
    viewModel: WhxinnaViewModel,
    onNavigateBath: () -> Unit,
) {
    val context = LocalContext.current
    val shapes = LocalExpressiveShapes.current
    var permissionDeniedTip by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val allGranted = results.values.all { it }
        if (allGranted) {
            permissionDeniedTip = false
            viewModel.startBleScan()
        } else {
            permissionDeniedTip = true
        }
    }

    fun requestOrStartScan() {
        val required = WhxinnaBleManager.requiredBlePermissions()
        val missing = required.filter { perm ->
            ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            permissionDeniedTip = false
            viewModel.startBleScan()
        } else {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "ble_control") {
            ExpressiveEntrance(delayMillis = 0) {
                ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ExpressiveIconBadge(
                                icon = if (uiState.isBleScanning) {
                                    Icons.AutoMirrored.Rounded.BluetoothSearching
                                } else {
                                    Icons.Rounded.Bluetooth
                                },
                                contentDescription = null,
                                size = 46.dp,
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                scalloped = true,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "附近 XN 蓝牙花洒扫描",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (uiState.isBleScanning) {
                                        PulsingStatusDot(
                                            color = MaterialTheme.colorScheme.tertiary,
                                            size = 8.dp,
                                        )
                                    }
                                }
                                Text(
                                    text = "自动过滤名称包含 \"XN\" 的住理蓝牙洗浴设备，点击即可反查并绑定。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (permissionDeniedTip) {
                            Surface(
                                shape = shapes.chipShape,
                                color = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "需要授予蓝牙扫描与位置权限才能搜索附近蓝牙水控设备。",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }

                        val scanInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = {
                                if (uiState.isBleScanning) {
                                    viewModel.stopBleScan()
                                } else {
                                    requestOrStartScan()
                                }
                            },
                            interactionSource = scanInteraction,
                            shape = shapes.buttonShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .expressivePressScale(scanInteraction),
                        ) {
                            if (uiState.isBleScanning) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("停止蓝牙扫描")
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.BluetoothSearching,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("开始扫描附近蓝牙花洒")
                            }
                        }
                    }
                }
            }
        }

        // Show resolved lookup result when user taps a scanned BLE device
        val resolved = uiState.lookupResult
        if (resolved != null) {
            item(key = "ble_resolved_${resolved.deviceId}") {
                val isBound = uiState.boundDevices.any { it.deviceId == resolved.deviceId }
                FinderDeviceCard(
                    device = resolved,
                    isBound = isBound,
                    onToggleBind = {
                        if (isBound) viewModel.unbindDevice(resolved.deviceId) else viewModel.bindDevice(resolved)
                    },
                    onSelectForBath = {
                        viewModel.selectDeviceForBath(resolved)
                        onNavigateBath()
                    },
                )
            }
        }

        if (uiState.scannedBleDevices.isEmpty()) {
            item(key = "ble_empty") {
                ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (uiState.isBleScanning) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                                Text(
                                    text = "正在扫描附近蓝牙设备...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            Text(
                                text = "暂未发现附近 XN 蓝牙花洒，点击上方按钮开始扫描。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        } else {
            items(
                items = uiState.scannedBleDevices,
                key = { it.mac },
            ) { ble ->
                ScannedBleDeviceCard(
                    ble = ble,
                    isLoading = uiState.isLookingUpDevice,
                    onLookup = { viewModel.lookupDeviceByMac(ble.mac) },
                )
            }
        }
    }
}

@Composable
private fun ScannedBleDeviceCard(
    ble: ScannedBleDevice,
    isLoading: Boolean,
    onLookup: () -> Unit,
) {
    val shapes = LocalExpressiveShapes.current
    ExpressiveTonalCard(
        containerColor = expressiveCardSurfaceColor(),
        onClick = if (isLoading) null else onLookup,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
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
                    icon = Icons.Rounded.Bluetooth,
                    contentDescription = null,
                    size = 42.dp,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    scalloped = false,
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = ble.name.ifBlank { "XN 蓝牙设备" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "MAC: ${ble.mac} · ${ble.rssi} dBm",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onLookup,
                enabled = !isLoading,
                shape = shapes.buttonShape,
            ) {
                Text("查询设备")
            }
        }
    }
}

@Composable
private fun FinderDeviceCard(
    device: DeviceInfo,
    isBound: Boolean,
    onToggleBind: () -> Unit,
    onSelectForBath: () -> Unit,
) {
    val shapes = LocalExpressiveShapes.current
    val statusDotColor = when {
        device.isRepairing -> MaterialTheme.colorScheme.error
        device.isBusy -> MaterialTheme.colorScheme.tertiary
        device.isReserved -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
    }

    ExpressiveTonalCard(
        containerColor = expressiveCardSurfaceColor(),
        onClick = onSelectForBath,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ExpressiveIconBadge(
                    icon = Icons.Rounded.Shower,
                    contentDescription = null,
                    size = 44.dp,
                    scalloped = true,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = device.deviceName.ifBlank { "洗浴设备 ${device.deviceId}" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "ID: ${device.deviceId}",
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
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(statusDotColor),
                            )
                            Text(
                                text = device.statusText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                        Text(
                            text = if (device.isBleDevice) "BLE 蓝牙" else "4G/GPRS",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            if (device.locationText.isNotBlank()) {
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
                        text = device.locationText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            val supplyTimeText = device.formattedWaterSupplyTime
            if (supplyTimeText.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "供水时段：$supplyTimeText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onToggleBind,
                    shape = shapes.buttonShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (isBound) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBound) "已绑定" else "绑定设备")
                }

                val selectInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = onSelectForBath,
                    interactionSource = selectInteraction,
                    shape = shapes.buttonShape,
                    modifier = Modifier
                        .weight(1f)
                        .expressivePressScale(selectInteraction),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("选择洗浴")
                }
            }
        }
    }
}
