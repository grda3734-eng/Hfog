package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.AppLanguage
import com.example.data.NavigationLayoutMode
import com.example.ui.CalculatorViewModel
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.StringsProvider
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.EquationSolverScreen
import com.example.ui.screens.FinancialDateScreen
import com.example.ui.screens.FormulaLibraryScreen
import com.example.ui.screens.GrapherScreen
import com.example.ui.screens.HistoryVariablesScreen
import com.example.ui.screens.MatrixScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProgrammerScreen
import com.example.ui.screens.ScientificScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.UnitConverterScreen
import com.example.ui.theme.AdvancedCalculatorTheme
import kotlinx.coroutines.launch

const val ROUTE_SCIENTIFIC = "scientific"
const val ROUTE_PROGRAMMER = "programmer"
const val ROUTE_GRAPHER = "grapher"
const val ROUTE_EQUATIONS = "equations"
const val ROUTE_MATRICES = "matrices"
const val ROUTE_FORMULAS = "formulas"
const val ROUTE_STATISTICS = "statistics"
const val ROUTE_UNITS = "units"
const val ROUTE_FINANCE_DATE = "finance_date"
const val ROUTE_HISTORY_VARS = "history_vars"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_ABOUT = "about"

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val tag: String,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: CalculatorViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val isLoaded by viewModel.isSettingsLoaded.collectAsStateWithLifecycle()
            val useArabicScriptFont = settings.language == AppLanguage.FA || settings.language == AppLanguage.AR
            val strings = StringsProvider.get(settings.language)
            val layoutDirection = if (settings.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                AdvancedCalculatorTheme(
                    themePreference = settings.themePreference,
                    isPersian = useArabicScriptFont,
                ) {
                    if (!isLoaded) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background,
                        ) {}
                    } else {
                        Crossfade(
                            targetState = settings.hasCompletedOnboarding,
                            label = "onboarding_main_crossfade",
                        ) { completed ->
                            if (!completed) {
                                OnboardingScreen(
                                    viewModel = viewModel,
                                    strings = strings,
                                )
                            } else {
                                AdvancedCalculatorApp(
                                    viewModel = viewModel,
                                    strings = strings,
                                    navLayoutMode = settings.navigationLayout,
                                )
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
fun AdvancedCalculatorApp(
    viewModel: CalculatorViewModel,
    strings: AppStrings,
    navLayoutMode: NavigationLayoutMode,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_SCIENTIFIC
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showModulesSheet by remember { mutableStateOf(false) }

    val primaryModules = listOf(
        NavDestinationItem(ROUTE_SCIENTIFIC, strings.navScientific, Icons.Outlined.Calculate, "nav_scientific"),
        NavDestinationItem(ROUTE_PROGRAMMER, strings.navProgrammer, Icons.Outlined.Code, "nav_programmer"),
        NavDestinationItem(ROUTE_GRAPHER, strings.navGrapher, Icons.Outlined.ShowChart, "nav_grapher"),
        NavDestinationItem(ROUTE_EQUATIONS, strings.navEquations, Icons.Outlined.Functions, "nav_equations"),
        NavDestinationItem(ROUTE_MATRICES, strings.navMatrices, Icons.Outlined.GridOn, "nav_matrices"),
        NavDestinationItem(ROUTE_FORMULAS, strings.navFormulas, Icons.Outlined.Science, "nav_formulas"),
        NavDestinationItem(ROUTE_STATISTICS, strings.navStatistics, Icons.Outlined.Analytics, "nav_statistics"),
        NavDestinationItem(ROUTE_UNITS, strings.navUnits, Icons.Outlined.SwapHoriz, "nav_units"),
        NavDestinationItem(ROUTE_FINANCE_DATE, strings.navFinanceDate, Icons.Outlined.AccountBalance, "nav_finance_date"),
    )

    val utilityModules = listOf(
        NavDestinationItem(ROUTE_HISTORY_VARS, strings.navHistoryVars, Icons.Outlined.History, "nav_history_vars"),
        NavDestinationItem(ROUTE_SETTINGS, strings.navSettings, Icons.Outlined.Settings, "nav_settings"),
        NavDestinationItem(ROUTE_ABOUT, strings.navAbout, Icons.Outlined.Info, "nav_about"),
    )

    val currentTitle = (primaryModules + utilityModules).firstOrNull { it.route == currentRoute }?.label
        ?: strings.appTitle

    fun navigateTo(route: String) {
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(ROUTE_SCIENTIFIC) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        scope.launch { drawerState.close() }
        showModulesSheet = false
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        when {
            navLayoutMode == NavigationLayoutMode.ADAPTIVE && isExpanded -> {
                PermanentNavigationDrawer(
                    drawerContent = {
                        PermanentDrawerSheet(
                            modifier = Modifier.width(276.dp),
                            drawerContainerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            DrawerMenuContent(
                                strings = strings,
                                primaryModules = primaryModules,
                                utilityModules = utilityModules,
                                currentRoute = currentRoute,
                                onSelect = ::navigateTo,
                            )
                        }
                    },
                ) {
                    AppScaffoldContent(
                        navController = navController,
                        viewModel = viewModel,
                        strings = strings,
                        currentTitle = currentTitle,
                        currentRoute = currentRoute,
                        showMenuButton = false,
                        showBottomBar = false,
                        onMenuClick = {},
                        onOpenModulesSheet = { showModulesSheet = true },
                        onNavigate = ::navigateTo,
                    )
                }
            }
            navLayoutMode == NavigationLayoutMode.BOTTOM_BAR -> {
                AppScaffoldContent(
                    navController = navController,
                    viewModel = viewModel,
                    strings = strings,
                    currentTitle = currentTitle,
                    currentRoute = currentRoute,
                    showMenuButton = false,
                    showBottomBar = true,
                    onMenuClick = {},
                    onOpenModulesSheet = { showModulesSheet = true },
                    onNavigate = ::navigateTo,
                )
            }
            else -> {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(
                            modifier = Modifier.width(292.dp),
                            drawerContainerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            DrawerMenuContent(
                                strings = strings,
                                primaryModules = primaryModules,
                                utilityModules = utilityModules,
                                currentRoute = currentRoute,
                                onSelect = ::navigateTo,
                            )
                        }
                    },
                ) {
                    AppScaffoldContent(
                        navController = navController,
                        viewModel = viewModel,
                        strings = strings,
                        currentTitle = currentTitle,
                        currentRoute = currentRoute,
                        showMenuButton = true,
                        showBottomBar = false,
                        onMenuClick = { scope.launch { drawerState.open() } },
                        onOpenModulesSheet = { showModulesSheet = true },
                        onNavigate = ::navigateTo,
                    )
                }
            }
        }
    }

    if (showModulesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showModulesSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = strings.moreTools,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                LazyColumn(
                    modifier = Modifier.height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(primaryModules + utilityModules) { item ->
                        val selected = currentRoute == item.route
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { navigateTo(item.route) }
                                .testTag("sheet_${item.tag}"),
                            color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun DrawerMenuContent(
    strings: AppStrings,
    primaryModules: List<NavDestinationItem>,
    utilityModules: List<NavDestinationItem>,
    currentRoute: String,
    onSelect: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_calc_foreground_1796398041265),
                contentDescription = strings.appTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
            Column {
                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = strings.precisionBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

        primaryModules.forEach { item ->
            val selected = currentRoute == item.route
            NavigationDrawerItem(
                selected = selected,
                onClick = { onSelect(item.route) },
                icon = {
                    Icon(
                        imageVector = if (selected && item.route == ROUTE_SCIENTIFIC) Icons.Filled.Calculate else item.icon,
                        contentDescription = null,
                    )
                },
                label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier
                    .padding(vertical = 2.dp)
                    .testTag(item.tag),
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

        utilityModules.forEach { item ->
            val selected = currentRoute == item.route
            NavigationDrawerItem(
                selected = selected,
                onClick = { onSelect(item.route) },
                icon = { Icon(item.icon, contentDescription = null) },
                label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier
                    .padding(vertical = 2.dp)
                    .testTag(item.tag),
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "${strings.aboutCreatorLabel}: ${strings.aboutCreatorName}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppScaffoldContent(
    navController: NavHostController,
    viewModel: CalculatorViewModel,
    strings: AppStrings,
    currentTitle: String,
    currentRoute: String,
    showMenuButton: Boolean,
    showBottomBar: Boolean,
    onMenuClick: () -> Unit,
    onOpenModulesSheet: () -> Unit,
    onNavigate: (String) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                navigationIcon = {
                    if (showMenuButton) {
                        IconButton(
                            onClick = onMenuClick,
                            modifier = Modifier.testTag("drawer_menu_button"),
                        ) {
                            Icon(Icons.Outlined.Menu, contentDescription = strings.menu)
                        }
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (currentRoute == ROUTE_SCIENTIFIC) "epsilon" else currentTitle,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                        ) {
                            Text(
                                text = strings.precisionBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onNavigate(ROUTE_HISTORY_VARS) },
                        modifier = Modifier.testTag("topbar_history_button"),
                    ) {
                        Icon(Icons.Outlined.History, contentDescription = strings.navHistoryVars)
                    }
                    IconButton(
                        onClick = { onNavigate(ROUTE_SETTINGS) },
                        modifier = Modifier.testTag("topbar_settings_button"),
                    ) {
                        Icon(Icons.Outlined.Settings, contentDescription = strings.navSettings)
                    }
                    IconButton(
                        onClick = { onNavigate(ROUTE_ABOUT) },
                        modifier = Modifier.testTag("topbar_about_button"),
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = strings.navAbout)
                    }
                },
            )
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    windowInsets = WindowInsets.navigationBars,
                ) {
                    val quickItems = listOf(
                        Triple(ROUTE_SCIENTIFIC, strings.navScientific, Icons.Outlined.Calculate),
                        Triple(ROUTE_PROGRAMMER, strings.navProgrammer, Icons.Outlined.Code),
                        Triple(ROUTE_GRAPHER, strings.navGrapher, Icons.Outlined.ShowChart),
                        Triple(ROUTE_UNITS, strings.navUnits, Icons.Outlined.SwapHoriz),
                    )
                    quickItems.forEach { (route, label, icon) ->
                        NavigationBarItem(
                            selected = currentRoute == route,
                            onClick = { onNavigate(route) },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                    NavigationBarItem(
                        selected = currentRoute !in quickItems.map { it.first },
                        onClick = onOpenModulesSheet,
                        icon = { Icon(Icons.Outlined.Apps, contentDescription = strings.moreTools) },
                        label = { Text(strings.moreTools, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("bottom_bar_more_modules"),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = ROUTE_SCIENTIFIC,
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(ROUTE_SCIENTIFIC) {
                    ScientificScreen(viewModel = viewModel, strings = strings)
                }
                composable(ROUTE_PROGRAMMER) {
                    ProgrammerScreen(viewModel = viewModel, strings = strings)
                }
                composable(ROUTE_GRAPHER) {
                    GrapherScreen(viewModel = viewModel, strings = strings)
                }
                composable(ROUTE_EQUATIONS) {
                    EquationSolverScreen(viewModel = viewModel, strings = strings)
                }
                composable(ROUTE_MATRICES) {
                    MatrixScreen(viewModel = viewModel, strings = strings)
                }
                composable(ROUTE_FORMULAS) {
                    FormulaLibraryScreen(viewModel = viewModel, strings = strings)
                }
                composable(ROUTE_STATISTICS) {
                    StatisticsScreen(viewModel = viewModel, strings = strings)
                }
                composable(ROUTE_UNITS) {
                    UnitConverterScreen(viewModel = viewModel, strings = strings)
                }
                composable(ROUTE_FINANCE_DATE) {
                    FinancialDateScreen(viewModel = viewModel, strings = strings)
                }
                composable(ROUTE_HISTORY_VARS) {
                    HistoryVariablesScreen(
                        viewModel = viewModel,
                        strings = strings,
                        onLoadExpressionToScientific = { expr ->
                            viewModel.setExpression(expr)
                            onNavigate(ROUTE_SCIENTIFIC)
                        },
                    )
                }
                composable(ROUTE_SETTINGS) {
                    SettingsScreen(viewModel = viewModel, strings = strings)
                }
                composable(ROUTE_ABOUT) {
                    AboutScreen(viewModel = viewModel, strings = strings)
                }
            }
        }
    }
}
