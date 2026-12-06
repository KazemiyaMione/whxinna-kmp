package com.whxinna.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shower
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.whxinna.app.ui.screens.BathControlScreen
import com.whxinna.app.ui.screens.DeviceFinderScreen
import com.whxinna.app.ui.screens.HomeBoundDevicesScreen
import com.whxinna.app.ui.screens.LoginScreen
import com.whxinna.app.ui.screens.ProfileScreen
import com.whxinna.app.ui.theme.ExpressiveIconBadge
import com.whxinna.app.ui.theme.ExpressiveTonalCard
import com.whxinna.app.ui.theme.LocalExpressiveShapes
import com.whxinna.app.ui.theme.ThemeCustomizerSheet
import com.whxinna.app.ui.theme.WhxinnaThemeConfig
import com.whxinna.app.ui.theme.expressiveCanvasColor
import com.whxinna.app.ui.theme.expressiveCardSurfaceColor
import com.whxinna.app.viewmodel.WhxinnaUiState
import com.whxinna.app.viewmodel.WhxinnaViewModel
import com.whxinna.kmp.model.ProjectItem

private object WhxinnaRoutes {
    const val HOME = "home"
    const val FINDER = "finder"
    const val BATH = "bath"
    const val PROFILE = "profile"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val whxinnaTabs = listOf(
    BottomNavTab(WhxinnaRoutes.HOME, "首页", Icons.Rounded.Home),
    BottomNavTab(WhxinnaRoutes.FINDER, "找设备", Icons.Rounded.Search),
    BottomNavTab(WhxinnaRoutes.BATH, "洗浴", Icons.Rounded.Shower),
    BottomNavTab(WhxinnaRoutes.PROFILE, "我的", Icons.Rounded.Person),
)

@Composable
fun WhxinnaApp(
    viewModel: WhxinnaViewModel,
    themeConfig: WhxinnaThemeConfig = WhxinnaThemeConfig(),
    onThemeConfigChange: (WhxinnaThemeConfig) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showThemeSheet by remember { mutableStateOf(false) }
    var showProjectSwitcher by remember { mutableStateOf(false) }
    var finderPreferredMode by rememberSaveable { mutableIntStateOf(0) }

    if (showThemeSheet) {
        ThemeCustomizerSheet(
            config = themeConfig,
            onConfigChange = onThemeConfigChange,
            onDismiss = { showThemeSheet = false },
        )
    }

    if (!uiState.isLoggedIn || uiState.needsProjectBind) {
        LoginScreen(
            uiState = uiState,
            viewModel = viewModel,
            onOpenThemeCustomizer = { showThemeSheet = true },
        )
        return
    }

    if (showProjectSwitcher) {
        ProjectSwitcherSheet(
            uiState = uiState,
            onSearch = { viewModel.searchProjects(it) },
            onSelectProject = { project ->
                viewModel.bindProject(project)
                showProjectSwitcher = false
            },
            onDismiss = { showProjectSwitcher = false },
        )
    }

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    LaunchedEffect(uiState.errorMessage, uiState.statusMessage) {
        val err = uiState.errorMessage
        val status = uiState.statusMessage
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            viewModel.clearError()
        } else if (!status.isNullOrBlank()) {
            snackbarHostState.showSnackbar(status)
            viewModel.clearStatus()
        }
    }

    Scaffold(
        containerColor = expressiveCanvasColor(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 8.dp,
            ) {
                whxinnaTabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = { navigateToTab(navController, tab.route) },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = WhxinnaRoutes.HOME,
            modifier = Modifier.padding(innerPadding),
            enterTransition = {
                fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                    scaleIn(
                        initialScale = 0.965f,
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                    )
            },
            exitTransition = {
                fadeOut(tween(150, easing = FastOutSlowInEasing))
            },
            popEnterTransition = {
                fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                    scaleIn(
                        initialScale = 0.975f,
                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                    )
            },
            popExitTransition = {
                fadeOut(tween(150, easing = FastOutSlowInEasing))
            },
        ) {
            composable(WhxinnaRoutes.HOME) {
                HomeBoundDevicesScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onNavigateFinder = { mode ->
                        finderPreferredMode = mode
                        navigateToTab(navController, WhxinnaRoutes.FINDER)
                    },
                    onNavigateBath = {
                        navigateToTab(navController, WhxinnaRoutes.BATH)
                    },
                    onNavigateAccount = {
                        navigateToTab(navController, WhxinnaRoutes.PROFILE)
                    },
                    onOpenThemeCustomizer = { showThemeSheet = true },
                    onOpenProjectSwitcher = {
                        viewModel.loadHistoryProjects()
                        viewModel.searchProjects("")
                        showProjectSwitcher = true
                    },
                )
            }

            composable(WhxinnaRoutes.FINDER) {
                DeviceFinderScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    preferredMode = finderPreferredMode,
                    onModeChanged = { finderPreferredMode = it },
                    onNavigateBath = {
                        navigateToTab(navController, WhxinnaRoutes.BATH)
                    },
                    onOpenThemeCustomizer = { showThemeSheet = true },
                )
            }

            composable(WhxinnaRoutes.BATH) {
                BathControlScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onNavigateHome = {
                        navigateToTab(navController, WhxinnaRoutes.HOME)
                    },
                    onNavigateFinder = {
                        finderPreferredMode = 0
                        navigateToTab(navController, WhxinnaRoutes.FINDER)
                    },
                    onNavigateAccount = {
                        navigateToTab(navController, WhxinnaRoutes.PROFILE)
                    },
                    onOpenThemeCustomizer = { showThemeSheet = true },
                )
            }

            composable(WhxinnaRoutes.PROFILE) {
                ProfileScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onOpenProjectSwitcher = {
                        viewModel.loadHistoryProjects()
                        viewModel.searchProjects("")
                        showProjectSwitcher = true
                    },
                    onOpenThemeCustomizer = { showThemeSheet = true },
                )
            }
        }
    }
}

private fun navigateToTab(
    navController: NavHostController,
    route: String,
) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectSwitcherSheet(
    uiState: WhxinnaUiState,
    onSearch: (String) -> Unit,
    onSelectProject: (ProjectItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val shapes = LocalExpressiveShapes.current
    var query by rememberSaveable { mutableStateOf(uiState.projectSearchQuery) }
    val currentProjectId = uiState.session?.projectInfo?.projectId.orEmpty()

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ExpressiveIconBadge(
                    icon = Icons.Rounded.LocationCity,
                    contentDescription = "切换学校或项目",
                    size = 44.dp,
                    scalloped = true,
                )
                Column {
                    Text(
                        text = "切换学校 / 项目",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "当前：${uiState.session?.projectInfo?.projectName?.ifBlank { "未绑定" } ?: "未绑定"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("搜索学校或校区名称") },
                    singleLine = true,
                    shape = shapes.cardShape,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = { onSearch(query) },
                    enabled = !uiState.isSearchingProjects,
                    shape = shapes.buttonShape,
                    modifier = Modifier.height(54.dp),
                ) {
                    if (uiState.isSearchingProjects) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text("搜索")
                    }
                }
            }

            if (uiState.historyProjects.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "最近使用",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.historyProjects, key = { "hist_${it.id}" }) { proj ->
                            AssistChip(
                                onClick = { onSelectProject(proj) },
                                label = { Text(proj.name.ifBlank { proj.id }) },
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(uiState.projectList, key = { it.id.ifBlank { it.name } }) { project ->
                    val isCurrent = currentProjectId.isNotBlank() && project.id == currentProjectId
                    ExpressiveTonalCard(
                        containerColor = expressiveCardSurfaceColor(),
                        onClick = { onSelectProject(project) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = project.name.ifBlank { "项目 #${project.id}" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val subtitle = listOf(project.areaName, project.address)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · ")
                                if (subtitle.isNotBlank()) {
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (isCurrent) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "当前项目",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            } else {
                                FilledTonalButton(
                                    onClick = { onSelectProject(project) },
                                    shape = shapes.buttonShape,
                                ) {
                                    Text("切换")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
