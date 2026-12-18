package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.RaceDatabase
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.GameRepository
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.RaceScreen
import com.example.ui.theme.ApexCrimson
import com.example.ui.theme.ApexRushTheme
import com.example.ui.theme.CarbonBlack
import com.example.ui.theme.PitSurface
import com.example.ui.viewmodel.MainViewModel

const val ROUTE_HOME = "home"
const val ROUTE_GARAGE = "garage"
const val ROUTE_RANKS = "ranks"
const val ROUTE_RACE = "race"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val TopTabs = listOf(
    NavTab(ROUTE_HOME, R.string.nav_race, Icons.Filled.Flag, Icons.Outlined.Flag),
    NavTab(ROUTE_GARAGE, R.string.nav_garage, Icons.Filled.Build, Icons.Outlined.Build),
    NavTab(ROUTE_RANKS, R.string.nav_ranks, Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(CarbonBlack.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(CarbonBlack.toArgb()),
        )

        val db = RaceDatabase.getInstance(applicationContext)
        val gameRepository = GameRepository(db.raceDao())
        val settingsRepository = SettingsRepository(applicationContext)

        setContent {
            ApexRushTheme {
                val viewModel: MainViewModel = viewModel(
                    factory = MainViewModel.Factory(gameRepository, settingsRepository),
                )
                ApexRushApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun ApexRushApp(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val raceState by viewModel.raceState.collectAsStateWithLifecycle()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME
    val isInRace = currentRoute == ROUTE_RACE

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp && !isInRace

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = CarbonBlack,
            contentWindowInsets = if (isInRace) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
            bottomBar = {
                if (!isInRace && !useRail) {
                    NavigationBar(
                        containerColor = PitSurface,
                        tonalElevation = 0.dp,
                    ) {
                        TopTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ApexCrimson,
                                    selectedTextColor = ApexCrimson,
                                    indicatorColor = ApexCrimson.copy(alpha = 0.16f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = PitSurface,
                    ) {
                        TopTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ApexCrimson,
                                    selectedTextColor = ApexCrimson,
                                    indicatorColor = ApexCrimson.copy(alpha = 0.16f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                uiState = uiState,
                                onSelectTrack = viewModel::selectTrack,
                                onStartRace = {
                                    viewModel.startNewRace()
                                    navController.navigate(ROUTE_RACE)
                                },
                                onOpenGarage = {
                                    navController.navigate(ROUTE_GARAGE) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                            )
                        }
                        composable(ROUTE_GARAGE) {
                            GarageScreen(
                                uiState = uiState,
                                onSelectCar = viewModel::selectCar,
                                onUnlockCar = viewModel::unlockCar,
                                onUpgradeCar = viewModel::upgradeCar,
                            )
                        }
                        composable(ROUTE_RANKS) {
                            LeaderboardScreen(
                                uiState = uiState,
                                onSetControlMode = viewModel::setControlMode,
                                onSetHaptics = viewModel::setHapticsEnabled,
                                onSetSound = viewModel::setSoundEnabled,
                            )
                        }
                        composable(ROUTE_RACE) {
                            RaceScreen(
                                raceState = raceState,
                                controlMode = uiState.settings.controlMode,
                                hapticsEnabled = uiState.settings.hapticsEnabled,
                                soundEnabled = uiState.settings.soundEnabled,
                                onStep = viewModel::stepRace,
                                onPause = viewModel::pauseRace,
                                onResume = viewModel::resumeRace,
                                onRestart = viewModel::startNewRace,
                                onExitToPit = {
                                    viewModel.exitRace()
                                    navController.popBackStack()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
