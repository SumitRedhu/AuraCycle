package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.notifications.PillReminderScheduler
import com.example.security.BiometricAvailability
import com.example.security.BiometricLockHelper
import com.example.ui.navigation.CalendarRoute
import com.example.ui.navigation.InsightsRoute
import com.example.ui.navigation.LogRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.TodayRoute
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DailyLogScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.AuraCycleTheme
import com.example.ui.viewmodel.AuraCycleViewModel

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        PillReminderScheduler.ensureChannel(this)
        setContent {
            AuraCycleTheme {
                AuraCycleApp()
            }
        }
    }
}

private data class NavTab(
    val route: Any,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun AuraCycleApp(
    viewModel: AuraCycleViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearStatusMessage()
        }
    }

    if (!uiState.isReady) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val biometricReady = uiState.preferences.biometricEnabled &&
        BiometricLockHelper.checkAvailability(context) == BiometricAvailability.READY

    val promptTitle = stringResource(R.string.biometric_prompt_title)
    val promptSubtitle = stringResource(R.string.biometric_prompt_subtitle)
    val promptFallback = stringResource(R.string.biometric_prompt_fallback)
    val shareChooserTitle = stringResource(R.string.share_summary_chooser)

    fun launchBiometricPrompt() {
        val host = activity ?: return
        BiometricLockHelper.authenticate(
            activity = host,
            title = promptTitle,
            subtitle = promptSubtitle,
            fallbackPinText = promptFallback,
            onSuccess = viewModel::unlockWithBiometrics,
            onFallbackToPin = {},
            onError = viewModel::onBiometricError
        )
    }

    LaunchedEffect(uiState.isReady, uiState.isLocked, biometricReady) {
        if (uiState.isReady && uiState.isLocked && biometricReady) {
            launchBiometricPrompt()
        }
    }

    Crossfade(targetState = uiState.isLocked, label = "pin_lock_transition") { locked ->
        if (locked) {
            PinLockScreen(
                pinEntry = uiState.pinEntry,
                pinError = uiState.pinError,
                biometricAvailable = biometricReady,
                onBiometricClick = ::launchBiometricPrompt,
                onDigitPressed = viewModel::onPinDigitPressed,
                onBackspace = viewModel::onPinBackspace
            )
        } else {
            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination

            val tabs = remember {
                listOf(
                    NavTab(
                        route = TodayRoute,
                        labelRes = R.string.nav_today,
                        selectedIcon = Icons.Filled.Home,
                        unselectedIcon = Icons.Outlined.Home,
                        testTag = "nav_today"
                    ),
                    NavTab(
                        route = CalendarRoute,
                        labelRes = R.string.nav_calendar,
                        selectedIcon = Icons.Filled.CalendarMonth,
                        unselectedIcon = Icons.Outlined.CalendarMonth,
                        testTag = "nav_calendar"
                    ),
                    NavTab(
                        route = InsightsRoute,
                        labelRes = R.string.nav_insights,
                        selectedIcon = Icons.Filled.AutoGraph,
                        unselectedIcon = Icons.Outlined.AutoGraph,
                        testTag = "nav_insights"
                    ),
                    NavTab(
                        route = LogRoute,
                        labelRes = R.string.nav_log,
                        selectedIcon = Icons.Filled.EditNote,
                        unselectedIcon = Icons.Outlined.EditNote,
                        testTag = "nav_log"
                    ),
                    NavTab(
                        route = SettingsRoute,
                        labelRes = R.string.nav_settings,
                        selectedIcon = Icons.Filled.Settings,
                        unselectedIcon = Icons.Outlined.Settings,
                        testTag = "nav_settings"
                    )
                )
            }

            fun navigateToTab(route: Any) {
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!useNavRail) {
                            NavigationBar {
                                tabs.forEach { tab ->
                                    val selected = when (tab.route) {
                                        TodayRoute -> currentDestination?.hasRoute<TodayRoute>() == true
                                        CalendarRoute -> currentDestination?.hasRoute<CalendarRoute>() == true
                                        InsightsRoute -> currentDestination?.hasRoute<InsightsRoute>() == true
                                        LogRoute -> currentDestination?.hasRoute<LogRoute>() == true
                                        SettingsRoute -> currentDestination?.hasRoute<SettingsRoute>() == true
                                        else -> false
                                    }
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        modifier = Modifier.testTag(tab.testTag)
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
                            NavigationRail {
                                tabs.forEach { tab ->
                                    val selected = when (tab.route) {
                                        TodayRoute -> currentDestination?.hasRoute<TodayRoute>() == true
                                        CalendarRoute -> currentDestination?.hasRoute<CalendarRoute>() == true
                                        InsightsRoute -> currentDestination?.hasRoute<InsightsRoute>() == true
                                        LogRoute -> currentDestination?.hasRoute<LogRoute>() == true
                                        SettingsRoute -> currentDestination?.hasRoute<SettingsRoute>() == true
                                        else -> false
                                    }
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = TodayRoute,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable<TodayRoute> {
                                TodayScreen(
                                    uiState = uiState,
                                    onStartPeriodToday = { viewModel.startPeriodOnDate(uiState.today) },
                                    onEndActivePeriod = {
                                        val active = uiState.snapshot.activePeriod
                                        if (active != null) {
                                            viewModel.endActivePeriod(active, uiState.today)
                                        }
                                    },
                                    onCompleteOnboarding = viewModel::completeOnboarding,
                                    onSkipOnboarding = viewModel::skipOnboarding,
                                    onSelectPhaseTab = viewModel::selectPhaseTab,
                                    onAdjustWater = { delta -> viewModel.adjustWater(uiState.today, delta) },
                                    onTogglePillTaken = { viewModel.togglePillTaken(uiState.today) },
                                    onOpenDailyLog = {
                                        viewModel.selectDate(uiState.today)
                                        navigateToTab(LogRoute)
                                    },
                                    onOpenCalendar = { navigateToTab(CalendarRoute) },
                                    onLockApp = viewModel::lockAppNow
                                )
                            }

                            composable<CalendarRoute> {
                                CalendarScreen(
                                    uiState = uiState,
                                    onShiftMonth = viewModel::shiftMonth,
                                    onJumpToToday = viewModel::jumpToToday,
                                    onSelectDate = viewModel::selectDate,
                                    onTogglePeriodDay = viewModel::togglePeriodOnDate,
                                    onOpenDailyLogForDate = { date ->
                                        viewModel.selectDate(date)
                                        navigateToTab(LogRoute)
                                    },
                                    onUpdatePeriodRange = viewModel::updatePeriodRange,
                                    onDeletePeriod = viewModel::deletePeriod
                                )
                            }

                            composable<InsightsRoute> {
                                InsightsScreen(
                                    uiState = uiState,
                                    onSelectPhaseFilter = viewModel::selectInsightsPhase,
                                    onSelectCycleBar = viewModel::selectCycleBar,
                                    onShareSummary = {
                                        val summary = viewModel.buildClinicalSummaryText()
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "AuraCycle Health Summary")
                                            putExtra(Intent.EXTRA_TEXT, summary)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, shareChooserTitle)
                                        )
                                    },
                                    onOpenCalendar = { navigateToTab(CalendarRoute) },
                                    onOpenDailyLog = {
                                        viewModel.selectDate(uiState.today)
                                        navigateToTab(LogRoute)
                                    }
                                )
                            }

                            composable<LogRoute> {
                                DailyLogScreen(
                                    uiState = uiState,
                                    onSelectDate = viewModel::selectDate,
                                    onSaveLog = viewModel::saveDailyLog
                                )
                            }

                            composable<SettingsRoute> {
                                SettingsScreen(
                                    uiState = uiState,
                                    onUpdateCycleSettings = viewModel::updateCycleSettings,
                                    onUpdatePillReminder = viewModel::updatePillReminder,
                                    onSendTestNotification = viewModel::sendTestPillNotification,
                                    onSetPin = viewModel::setPin,
                                    onToggleBiometric = viewModel::setBiometricEnabled,
                                    onDisablePin = viewModel::disablePin,
                                    onLockAppNow = viewModel::lockAppNow,
                                    onExportBackup = viewModel::exportBackupToUri,
                                    onPickRestoreBackup = viewModel::prepareRestoreFromUri,
                                    onConfirmRestoreBackup = viewModel::confirmRestoreBackup,
                                    onDismissRestoreBackup = viewModel::dismissRestoreBackup
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
