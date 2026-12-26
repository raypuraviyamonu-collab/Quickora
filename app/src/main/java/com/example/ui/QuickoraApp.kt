package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.domain.model.ToolCategoryId
import com.example.ui.navigation.BottomNavDestination
import com.example.ui.navigation.QuickoraRoutes
import com.example.ui.navigation.ToolRouter
import com.example.ui.screens.AboutQuickoraScreen
import com.example.ui.screens.AllToolsScreen
import com.example.ui.screens.CategoryDetailScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HelpFeedbackScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.LanguageSelectionScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PermissionsInfoScreen
import com.example.ui.screens.PremiumScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchToolsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TermsScreen
import com.example.ui.screens.ToolDetailScreen
import com.example.ui.screens.tools.CalculatorSuiteScreen
import com.example.ui.screens.tools.DailyUtilitiesSuiteScreen
import com.example.ui.screens.tools.FileToolsSuiteScreen
import com.example.ui.screens.tools.ImageToolsSuiteScreen
import com.example.ui.screens.tools.PdfUtilitiesScreen
import com.example.ui.screens.tools.calculatorModeForId
import com.example.ui.screens.tools.fileToolModeForId
import com.example.ui.screens.tools.imageToolModeForId
import com.example.ui.screens.tools.pdfToolModeForId
import com.example.ui.screens.tools.utilityModeForId
import com.example.ui.viewmodel.QuickoraViewModel

@Composable
fun QuickoraApp(
    viewModel: QuickoraViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val topLevelRoutes = remember {
        BottomNavDestination.entries.map { it.route }.toSet()
    }
    val showTopLevelChrome = currentRoute in topLevelRoutes

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openTool(toolId: String) {
        navController.navigate(ToolRouter.routeFor(toolId))
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (showTopLevelChrome && useNavigationRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    BottomNavDestination.entries.forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTab(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes),
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(dest.labelRes),
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            modifier = Modifier.testTag(dest.testTag),
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                contentWindowInsets = if (showTopLevelChrome) {
                    WindowInsets.safeDrawing
                } else {
                    WindowInsets(0, 0, 0, 0)
                },
                bottomBar = {
                    if (showTopLevelChrome && !useNavigationRail) {
                        Column {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp,
                            ) {
                                BottomNavDestination.entries.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes),
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(dest.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                        modifier = Modifier.testTag(dest.testTag),
                                    )
                                }
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = QuickoraRoutes.SPLASH,
                        modifier = Modifier
                            .fillMaxSize()
                            .let {
                                if (currentRoute == QuickoraRoutes.SPLASH) it
                                else it.widthIn(max = 840.dp)
                            },
                    ) {
                        composable(QuickoraRoutes.SPLASH) {
                            SplashScreen(
                                isPreferencesLoaded = uiState.isLoaded,
                                onboardingCompleted = uiState.onboardingCompleted,
                                onNavigateNext = { completed ->
                                    val target = if (completed) {
                                        QuickoraRoutes.HOME
                                    } else {
                                        QuickoraRoutes.ONBOARDING
                                    }
                                    navController.navigate(target) {
                                        popUpTo(QuickoraRoutes.SPLASH) { inclusive = true }
                                    }
                                },
                            )
                        }

                        composable(QuickoraRoutes.ONBOARDING) {
                            OnboardingScreen(
                                onFinished = {
                                    viewModel.completeOnboarding()
                                    navController.navigate(QuickoraRoutes.HOME) {
                                        popUpTo(QuickoraRoutes.ONBOARDING) { inclusive = true }
                                    }
                                },
                            )
                        }

                        composable(QuickoraRoutes.HOME) {
                            HomeDashboardScreen(
                                uiState = uiState,
                                onSearchClick = { navController.navigate(QuickoraRoutes.SEARCH) },
                                onCategoryClick = { catId ->
                                    navController.navigate(QuickoraRoutes.categoryRoute(catId.routeKey))
                                },
                                onToolClick = ::openTool,
                                onAllToolsClick = { navController.navigate(QuickoraRoutes.ALL_TOOLS) },
                                onFavoritesClick = { navigateToTab(QuickoraRoutes.FAVORITES) },
                                onHistoryClick = { navController.navigate(QuickoraRoutes.HISTORY) },
                                onPremiumClick = { navController.navigate(QuickoraRoutes.PREMIUM) },
                                onSettingsClick = { navController.navigate(QuickoraRoutes.SETTINGS) },
                            )
                        }

                        composable(QuickoraRoutes.ALL_TOOLS) {
                            AllToolsScreen(
                                uiState = uiState,
                                onToolClick = ::openTool,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onSearchClick = { navController.navigate(QuickoraRoutes.SEARCH) },
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(
                            route = QuickoraRoutes.CATEGORY,
                            arguments = listOf(navArgument("categoryId") { type = NavType.StringType }),
                        ) { entry ->
                            val rawId = entry.arguments?.getString("categoryId")
                            val categoryId = ToolCategoryId.fromKey(rawId) ?: ToolCategoryId.PDF_DOCUMENT
                            CategoryDetailScreen(
                                categoryId = categoryId,
                                uiState = uiState,
                                onBack = { navController.popBackStack() },
                                onToolClick = ::openTool,
                                onToggleFavorite = viewModel::toggleFavorite,
                            )
                        }

                        composable(
                            route = QuickoraRoutes.PDF_UTILITIES,
                            arguments = listOf(navArgument("toolId") { type = NavType.StringType }),
                        ) { entry ->
                            val toolId = entry.arguments?.getString("toolId").orEmpty()
                            PdfUtilitiesScreen(
                                initialMode = pdfToolModeForId(toolId),
                                onBack = { navController.popBackStack() },
                                onRecordActivity = viewModel::recordToolActivity,
                                onShowMessage = viewModel::showMessage,
                            )
                        }

                        composable(
                            route = QuickoraRoutes.IMAGE_TOOLS,
                            arguments = listOf(navArgument("toolId") { type = NavType.StringType }),
                        ) { entry ->
                            val toolId = entry.arguments?.getString("toolId").orEmpty()
                            ImageToolsSuiteScreen(
                                initialMode = imageToolModeForId(toolId),
                                initialFormat = ToolRouter.imageOutputFormatFor(toolId),
                                onBack = { navController.popBackStack() },
                                onRecordActivity = viewModel::recordToolActivity,
                                onShowMessage = viewModel::showMessage,
                            )
                        }

                        composable(
                            route = QuickoraRoutes.CALCULATORS,
                            arguments = listOf(navArgument("toolId") { type = NavType.StringType }),
                        ) { entry ->
                            val toolId = entry.arguments?.getString("toolId").orEmpty()
                            CalculatorSuiteScreen(
                                initialMode = calculatorModeForId(toolId),
                                onBack = { navController.popBackStack() },
                                onRecordActivity = viewModel::recordToolActivity,
                                onShowMessage = viewModel::showMessage,
                            )
                        }

                        composable(
                            route = QuickoraRoutes.FILE_TOOLS,
                            arguments = listOf(navArgument("toolId") { type = NavType.StringType }),
                        ) { entry ->
                            val toolId = entry.arguments?.getString("toolId").orEmpty()
                            FileToolsSuiteScreen(
                                initialMode = fileToolModeForId(toolId),
                                onBack = { navController.popBackStack() },
                                onRecordActivity = viewModel::recordToolActivity,
                                onShowMessage = viewModel::showMessage,
                            )
                        }

                        composable(
                            route = QuickoraRoutes.DAILY_UTILITIES,
                            arguments = listOf(navArgument("toolId") { type = NavType.StringType }),
                        ) { entry ->
                            val toolId = entry.arguments?.getString("toolId").orEmpty()
                            val (mode, unitCat) = utilityModeForId(toolId)
                            DailyUtilitiesSuiteScreen(
                                initialMode = mode,
                                initialUnitCategory = unitCat,
                                onBack = { navController.popBackStack() },
                                onClearCache = viewModel::clearCache,
                                onRecordActivity = viewModel::recordToolActivity,
                                onShowMessage = viewModel::showMessage,
                            )
                        }

                        composable(
                            route = QuickoraRoutes.TOOL_DETAIL,
                            arguments = listOf(navArgument("toolId") { type = NavType.StringType }),
                        ) { entry ->
                            val toolId = entry.arguments?.getString("toolId").orEmpty()
                            ToolDetailScreen(
                                toolId = toolId,
                                isFavorite = toolId in uiState.favoriteToolIds,
                                onBack = { navController.popBackStack() },
                                onToggleFavorite = { viewModel.toggleFavorite(toolId) },
                                onRecordOpened = { viewModel.recordToolOpened(toolId) },
                            )
                        }

                        composable(QuickoraRoutes.SEARCH) {
                            SearchToolsScreen(
                                uiState = uiState,
                                onQueryChange = viewModel::updateSearchQuery,
                                onCategoryFilterChange = viewModel::updateSearchCategory,
                                onToolClick = ::openTool,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(QuickoraRoutes.FAVORITES) {
                            FavoritesScreen(
                                uiState = uiState,
                                onToolClick = ::openTool,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onExploreTools = { navController.navigate(QuickoraRoutes.ALL_TOOLS) },
                            )
                        }

                        composable(QuickoraRoutes.HISTORY) {
                            HistoryScreen(
                                uiState = uiState,
                                onToolClick = ::openTool,
                                onDeleteEntry = viewModel::deleteHistoryEntry,
                                onClearAll = viewModel::clearHistory,
                                onExploreTools = { navController.navigate(QuickoraRoutes.ALL_TOOLS) },
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(QuickoraRoutes.PROFILE) {
                            ProfileScreen(
                                uiState = uiState,
                                onSettingsClick = { navController.navigate(QuickoraRoutes.SETTINGS) },
                                onLanguageClick = { navController.navigate(QuickoraRoutes.LANGUAGE) },
                                onPremiumClick = { navController.navigate(QuickoraRoutes.PREMIUM) },
                                onHelpClick = { navController.navigate(QuickoraRoutes.HELP) },
                                onPrivacyClick = { navController.navigate(QuickoraRoutes.PRIVACY) },
                                onTermsClick = { navController.navigate(QuickoraRoutes.TERMS) },
                                onAboutClick = { navController.navigate(QuickoraRoutes.ABOUT) },
                            )
                        }

                        composable(QuickoraRoutes.SETTINGS) {
                            SettingsScreen(
                                uiState = uiState,
                                onBack = { navController.popBackStack() },
                                onThemeModeChange = viewModel::setThemeMode,
                                onNotificationsChange = viewModel::setNotificationsEnabled,
                                onLanguageClick = { navController.navigate(QuickoraRoutes.LANGUAGE) },
                                onClearHistory = viewModel::clearHistory,
                                onClearCache = viewModel::clearCache,
                                onPermissionsClick = { navController.navigate(QuickoraRoutes.PERMISSIONS) },
                                onHelpClick = { navController.navigate(QuickoraRoutes.HELP) },
                                onPrivacyClick = { navController.navigate(QuickoraRoutes.PRIVACY) },
                                onTermsClick = { navController.navigate(QuickoraRoutes.TERMS) },
                                onAboutClick = { navController.navigate(QuickoraRoutes.ABOUT) },
                                onShowMessage = viewModel::showMessage,
                            )
                        }

                        composable(QuickoraRoutes.LANGUAGE) {
                            LanguageSelectionScreen(
                                selectedLanguage = uiState.selectedLanguage,
                                onSelectLanguage = viewModel::setLanguage,
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(QuickoraRoutes.PREMIUM) {
                            PremiumScreen(onBack = { navController.popBackStack() })
                        }

                        composable(QuickoraRoutes.HELP) {
                            HelpFeedbackScreen(onBack = { navController.popBackStack() })
                        }

                        composable(QuickoraRoutes.PRIVACY) {
                            PrivacyPolicyScreen(onBack = { navController.popBackStack() })
                        }

                        composable(QuickoraRoutes.TERMS) {
                            TermsScreen(onBack = { navController.popBackStack() })
                        }

                        composable(QuickoraRoutes.ABOUT) {
                            AboutQuickoraScreen(onBack = { navController.popBackStack() })
                        }

                        composable(QuickoraRoutes.PERMISSIONS) {
                            PermissionsInfoScreen(onBack = { navController.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}
