package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ShowChart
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppTab
import com.example.ui.GoldViewModel
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.CompareScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.GoldPulseTheme
import com.example.widget.GoldPriceWidgetProvider
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: GoldViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.isDarkTheme) {
                if (uiState.isDarkTheme) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    )
                }
            }

            GoldPulseTheme(darkTheme = uiState.isDarkTheme) {
                GoldPulseAppShell(viewModel = viewModel)
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
private fun GoldPulseAppShell(viewModel: GoldViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val pinSuccessMsg = stringResource(R.string.widget_pin_success)
    val pinUnsupportedMsg = stringResource(R.string.widget_pin_unsupported)

    val onPinWidget: () -> Unit = {
        val sent = GoldPriceWidgetProvider.requestPinWidget(context)
        coroutineScope.launch {
            snackbarHostState.showSnackbar(if (sent) pinSuccessMsg else pinUnsupportedMsg)
        }
    }

    // Return to Home screen on back press from secondary tabs
    BackHandler(enabled = uiState.activeTab != AppTab.HOME) {
        viewModel.selectTab(AppTab.HOME)
    }

    val destinations = remember {
        listOf(
            NavDestination(
                tab = AppTab.HOME,
                labelRes = R.string.nav_home,
                selectedIcon = Icons.Rounded.ShowChart,
                unselectedIcon = Icons.Outlined.ShowChart,
                testTag = "nav_home"
            ),
            NavDestination(
                tab = AppTab.COMPARE,
                labelRes = R.string.nav_compare,
                selectedIcon = Icons.Rounded.CompareArrows,
                unselectedIcon = Icons.Outlined.CompareArrows,
                testTag = "nav_compare"
            ),
            NavDestination(
                tab = AppTab.CALCULATOR,
                labelRes = R.string.nav_calculator,
                selectedIcon = Icons.Rounded.Calculate,
                unselectedIcon = Icons.Outlined.Calculate,
                testTag = "nav_calculator"
            )
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 640.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        destinations.forEach { dest ->
                            val selected = uiState.activeTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        destinations.forEach { dest ->
                            val selected = uiState.activeTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                when (uiState.activeTab) {
                    AppTab.HOME -> HomeScreen(
                        uiState = uiState,
                        onSelectMarket = viewModel::selectMarket,
                        onToggleIndiaTax = viewModel::toggleIndiaTax,
                        onToggleTheme = viewModel::toggleTheme,
                        onRefresh = { viewModel.refreshAll(forceHistory = true) },
                        onSelectRange = viewModel::selectChartRange,
                        onSelectChartKarat = viewModel::selectChartKarat,
                        onSelectChartWeight = viewModel::selectChartWeight,
                        onTapPriceCard = viewModel::openCalculatorWith,
                        onPinWidget = onPinWidget,
                        modifier = Modifier.weight(1f)
                    )

                    AppTab.COMPARE -> CompareScreen(
                        uiState = uiState,
                        onToggleIndiaTax = viewModel::toggleIndiaTax,
                        modifier = Modifier.weight(1f)
                    )

                    AppTab.CALCULATOR -> CalculatorScreen(
                        uiState = uiState,
                        onSelectMarket = viewModel::updateCalcMarket,
                        onSelectKarat = viewModel::updateCalcKarat,
                        onUpdateGrams = viewModel::updateCalcGrams,
                        onUpdateMakingPercent = viewModel::updateCalcMakingPercent,
                        onUpdateTaxPercent = viewModel::updateCalcTaxPercent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
