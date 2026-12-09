package com.logicalladder.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.logicalladder.ui.screens.CertificationExamScreen
import com.logicalladder.ui.screens.KnowledgeBankScreen
import com.logicalladder.ui.screens.LessonScreen
import com.logicalladder.ui.screens.MemoryShieldScreen
import com.logicalladder.ui.screens.PathwayScreen
import com.logicalladder.ui.screens.SandboxScreen
import com.logicalladder.ui.screens.TestBenchScreen
import com.logicalladder.ui.screens.TroubleshootingScreen
import com.logicalladder.ui.theme.GunmetalSurface
import com.logicalladder.ui.theme.LogixGreen
import com.logicalladder.ui.theme.LogixGreenDim
import com.logicalladder.ui.theme.ObsidianBg
import com.logicalladder.ui.theme.OffWhiteText
import com.logicalladder.ui.theme.PanelAmber
import com.logicalladder.ui.theme.SteelMuted
import com.logicalladder.ui.viewmodel.CertificationViewModel
import com.logicalladder.ui.viewmodel.LessonViewModel
import com.logicalladder.ui.viewmodel.MainViewModel
import com.logicalladder.ui.viewmodel.SandboxViewModel
import com.logicalladder.ui.viewmodel.TroubleshootingViewModel

object Routes {
    const val PATHWAY = "pathway"
    const val MEMORY = "memory"
    const val SANDBOX = "sandbox"
    const val BANK = "bank"
    const val TROUBLESHOOTING = "troubleshooting"
    const val CERTIFICATION = "certification"
    const val LESSON_ARG = "nodeId"
    const val LESSON_PATTERN = "lesson/{$LESSON_ARG}"
    const val BENCH_ARG = "templateId"
    const val BENCH_PATTERN = "bench/{$BENCH_ARG}"

    fun lesson(nodeId: String) = "lesson/$nodeId"
    fun bench(templateId: String) = "bench/$templateId"
}

private data class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TOP_TABS = listOf(
    TopTab(
        route = Routes.PATHWAY,
        label = "Missions",
        selectedIcon = Icons.Filled.Route,
        unselectedIcon = Icons.Outlined.Route,
        testTag = "nav_tab_pathway"
    ),
    TopTab(
        route = Routes.MEMORY,
        label = "Drills",
        selectedIcon = Icons.Filled.Shield,
        unselectedIcon = Icons.Outlined.Shield,
        testTag = "nav_tab_memory"
    ),
    TopTab(
        route = Routes.SANDBOX,
        label = "Sandbox",
        selectedIcon = Icons.Filled.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_tab_sandbox"
    ),
    TopTab(
        route = Routes.BANK,
        label = "Catalog",
        selectedIcon = Icons.Filled.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook,
        testTag = "nav_tab_bank"
    )
)

@Composable
fun LogicalApp(
    mainViewModel: MainViewModel,
    lessonViewModel: LessonViewModel,
    sandboxViewModel: SandboxViewModel,
    troubleshootingViewModel: TroubleshootingViewModel,
    certificationViewModel: CertificationViewModel
) {
    val navController = rememberNavController()
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in TOP_TABS.map { it.route }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val useRail = maxWidth >= 600.dp

        val navigateTab: (String) -> Unit = { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        if (useRail && showTopLevelNav) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                NavigationRail(
                    containerColor = GunmetalSurface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    TOP_TABS.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTab(tab.route) },
                            icon = {
                                TabIcon(
                                    tab = tab,
                                    selected = selected,
                                    dueCount = uiState.dueConceptsCount
                                )
                            },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = LogixGreen,
                                selectedTextColor = LogixGreen,
                                indicatorColor = LogixGreenDim,
                                unselectedIconColor = SteelMuted,
                                unselectedTextColor = SteelMuted
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight().imePadding()) {
                    LogicalNavHost(
                        navController = navController,
                        mainViewModel = mainViewModel,
                        lessonViewModel = lessonViewModel,
                        sandboxViewModel = sandboxViewModel,
                        troubleshootingViewModel = troubleshootingViewModel,
                        certificationViewModel = certificationViewModel,
                        onOpenMemoryTab = { navigateTab(Routes.MEMORY) },
                        onOpenSandboxTab = { navigateTab(Routes.SANDBOX) }
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = ObsidianBg,
                contentWindowInsets = if (showTopLevelNav) WindowInsets.statusBars else WindowInsets(0),
                bottomBar = {
                    if (showTopLevelNav) {
                        NavigationBar(
                            containerColor = GunmetalSurface,
                            tonalElevation = 0.dp
                        ) {
                            TOP_TABS.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTab(tab.route) },
                                    icon = {
                                        TabIcon(
                                            tab = tab,
                                            selected = selected,
                                            dueCount = uiState.dueConceptsCount
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = LogixGreen,
                                        selectedTextColor = OffWhiteText,
                                        indicatorColor = LogixGreenDim,
                                        unselectedIconColor = SteelMuted,
                                        unselectedTextColor = SteelMuted
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .imePadding()
                ) {
                    LogicalNavHost(
                        navController = navController,
                        mainViewModel = mainViewModel,
                        lessonViewModel = lessonViewModel,
                        sandboxViewModel = sandboxViewModel,
                        troubleshootingViewModel = troubleshootingViewModel,
                        certificationViewModel = certificationViewModel,
                        onOpenMemoryTab = { navigateTab(Routes.MEMORY) },
                        onOpenSandboxTab = { navigateTab(Routes.SANDBOX) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TabIcon(
    tab: TopTab,
    selected: Boolean,
    dueCount: Int
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab.route == Routes.MEMORY && dueCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = PanelAmber, contentColor = ObsidianBg) {
                    Text(dueCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = tab.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.label)
    }
}

@Composable
private fun LogicalNavHost(
    navController: androidx.navigation.NavHostController,
    mainViewModel: MainViewModel,
    lessonViewModel: LessonViewModel,
    sandboxViewModel: SandboxViewModel,
    troubleshootingViewModel: TroubleshootingViewModel,
    certificationViewModel: CertificationViewModel,
    onOpenMemoryTab: () -> Unit,
    onOpenSandboxTab: () -> Unit
) {
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = Routes.PATHWAY
    ) {
        composable(Routes.PATHWAY) {
            PathwayScreen(
                uiState = uiState,
                onOpenLesson = { nodeId -> navController.navigate(Routes.lesson(nodeId)) },
                onOpenMemoryTab = onOpenMemoryTab,
                onOpenTroubleshooting = { navController.navigate(Routes.TROUBLESHOOTING) },
                onOpenCertification = { navController.navigate(Routes.CERTIFICATION) }
            )
        }
        composable(Routes.MEMORY) {
            MemoryShieldScreen(
                uiState = uiState,
                onStartSession = mainViewModel::startMemoryShieldSession,
                onSelectOption = mainViewModel::selectMemoryOption,
                onSubmitAnswer = mainViewModel::submitMemoryAnswer,
                onNextQuestion = mainViewModel::nextMemoryQuestion,
                onCloseSession = mainViewModel::closeMemorySession,
                onOpenLesson = { nodeId -> navController.navigate(Routes.lesson(nodeId)) },
                onOpenPathway = {
                    navController.navigate(Routes.PATHWAY) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
        composable(Routes.SANDBOX) {
            SandboxScreen(viewModel = sandboxViewModel)
        }
        composable(Routes.BANK) {
            KnowledgeBankScreen(
                uiState = uiState,
                onSelectCategory = mainViewModel::selectBankCategory,
                onOpenTestBench = { templateId -> navController.navigate(Routes.bench(templateId)) },
                onOpenTroubleshooting = { navController.navigate(Routes.TROUBLESHOOTING) },
                onLoadTemplateIntoSandbox = { template ->
                    sandboxViewModel.loadKnowledgeTemplate(template)
                    onOpenSandboxTab()
                }
            )
        }
        composable(Routes.TROUBLESHOOTING) {
            TroubleshootingScreen(
                viewModel = troubleshootingViewModel,
                onBack = { navController.popBackStack() },
                onOpenLesson = { nodeId -> navController.navigate(Routes.lesson(nodeId)) },
                onOpenMemory = onOpenMemoryTab
            )
        }
        composable(Routes.CERTIFICATION) {
            CertificationExamScreen(
                viewModel = certificationViewModel,
                onBack = { navController.popBackStack() },
                onOpenLesson = { nodeId ->
                    navController.popBackStack()
                    navController.navigate(Routes.lesson(nodeId))
                },
                onOpenMemory = {
                    navController.popBackStack()
                    onOpenMemoryTab()
                }
            )
        }
        composable(
            route = Routes.LESSON_PATTERN,
            arguments = listOf(navArgument(Routes.LESSON_ARG) { type = NavType.StringType })
        ) { backStackEntry ->
            val nodeId = backStackEntry.arguments?.getString(Routes.LESSON_ARG) ?: return@composable
            LessonScreen(
                nodeId = nodeId,
                viewModel = lessonViewModel,
                onClose = { navController.popBackStack() }
            )
        }
        composable(
            route = Routes.BENCH_PATTERN,
            arguments = listOf(navArgument(Routes.BENCH_ARG) { type = NavType.StringType })
        ) { backStackEntry ->
            val templateId = backStackEntry.arguments?.getString(Routes.BENCH_ARG) ?: "bench_seal_in"
            TestBenchScreen(
                initialTemplateId = templateId,
                viewModel = lessonViewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
