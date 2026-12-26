package com.restandsip.app.ui.navigation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.restandsip.app.R
import com.restandsip.app.di.AppContainer
import com.restandsip.app.domain.model.AppLanguage
import com.restandsip.app.service.NotificationHelper
import com.restandsip.app.ui.history.HistoryScreen
import com.restandsip.app.ui.history.HistoryViewModel
import com.restandsip.app.ui.home.HomeScreen
import com.restandsip.app.ui.home.HomeViewModel
import com.restandsip.app.ui.settings.SettingsScreen
import com.restandsip.app.ui.settings.SettingsViewModel
import com.restandsip.app.ui.settings.isAppIgnoringBatteryOptimizations
import com.restandsip.app.ui.theme.RestAndSipTheme

enum class AppDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    HOME("home", R.string.nav_home, Icons.Rounded.Home),
    HISTORY("history", R.string.nav_history, Icons.Rounded.History),
    SETTINGS("settings", R.string.nav_settings, Icons.Rounded.Settings)
}

@Composable
fun RestAndSipApp(container: AppContainer) {
    val context = LocalContext.current
    val navController = rememberNavController()

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(
            appContext = context.applicationContext,
            settingsRepository = container.settingsRepository,
            dailyLogRepository = container.dailyLogRepository
        )
    )
    val historyViewModel: HistoryViewModel = viewModel(
        factory = HistoryViewModel.Factory(
            settingsRepository = container.settingsRepository,
            dailyLogRepository = container.dailyLogRepository
        )
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(
            appContext = context.applicationContext,
            settingsRepository = container.settingsRepository,
            dailyLogRepository = container.dailyLogRepository,
            authRepository = container.authRepository,
            remoteSyncRepository = container.remoteSyncRepository
        )
    )

    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val historyState by historyViewModel.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    var hasNotifPermission by remember {
        mutableStateOf(checkNotificationPermission(context))
    }
    var isIgnoringBattery by remember {
        mutableStateOf(isAppIgnoringBatteryOptimizations(context))
    }

    // Re-check notification & battery status whenever user returns from system Settings
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = checkNotificationPermission(context)
                isIgnoringBattery = isAppIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || NotificationHelper.canPostNotifications(context)
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openAppNotificationSettings(context)
        }
    }

    val applyLanguage: (AppLanguage) -> Unit = { language ->
        settingsViewModel.setLanguage(language)
        val localeList = LocaleListCompat.forLanguageTags(language.languageTag)
        AppCompatDelegate.setApplicationLocales(localeList)
    }

    RestAndSipTheme(themeMode = settingsState.settings.themeMode) {
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: AppDestination.HOME.route

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp
                ) {
                    AppDestination.entries.forEach { destination ->
                        val selected = currentRoute == destination.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigate(destination.route) {
                                        popUpTo(AppDestination.HOME.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = stringResource(destination.labelRes),
                                    modifier = Modifier.size(26.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(destination.labelRes),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = AppDestination.HOME.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(AppDestination.HOME.route) {
                    HomeScreen(
                        uiState = homeState,
                        hasNotificationPermission = hasNotifPermission,
                        onRequestNotificationPermission = requestNotificationPermission,
                        onToggleScreenBreak = { enabled ->
                            if (enabled && !hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            homeViewModel.toggleScreenBreakReminder(enabled)
                        },
                        onSelectScreenBreakInterval = homeViewModel::selectScreenBreakInterval,
                        onDismissBreak = homeViewModel::dismissBreakAndResetTimer,
                        onToggleWaterReminder = { enabled ->
                            if (enabled && !hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            homeViewModel.toggleWaterReminder(enabled)
                        },
                        onSelectWaterTarget = homeViewModel::selectWaterTarget,
                        onSelectWaterInterval = homeViewModel::selectWaterInterval,
                        onSelectWaterCupSize = homeViewModel::selectWaterCupSize,
                        onConfirmWater = homeViewModel::confirmWaterIntake,
                        onUndoWater = homeViewModel::undoLastWaterIntake
                    )
                }

                composable(AppDestination.HISTORY.route) {
                    HistoryScreen(uiState = historyState)
                }

                composable(AppDestination.SETTINGS.route) {
                    SettingsScreen(
                        uiState = settingsState,
                        hasNotificationPermission = hasNotifPermission,
                        isIgnoringBatteryOptimizations = isIgnoringBattery,
                        onSelectTheme = settingsViewModel::setThemeMode,
                        onSelectLanguage = applyLanguage,
                        onRequestNotificationPermission = requestNotificationPermission,
                        onOpenNotificationSettings = { openAppNotificationSettings(context) },
                        onGoogleSignIn = { settingsViewModel.signInWithGoogle(context) },
                        onOpenProfileDialog = settingsViewModel::openProfileDialog,
                        onDismissProfileDialog = settingsViewModel::dismissProfileDialog,
                        onSaveProfile = settingsViewModel::saveProfile,
                        onSyncNow = settingsViewModel::syncNow,
                        onSignOut = settingsViewModel::signOut,
                        onClearMessage = settingsViewModel::clearStatusMessage,
                        onRefreshBatteryStatus = {
                            isIgnoringBattery = isAppIgnoringBatteryOptimizations(context)
                        }
                    )
                }
            }
        }
    }
}

private fun checkNotificationPermission(context: android.content.Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED && NotificationHelper.canPostNotifications(context)
    } else {
        NotificationHelper.canPostNotifications(context)
    }
}

private fun openAppNotificationSettings(context: android.content.Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = android.net.Uri.parse("package:${context.packageName}")
        }
    }
    runCatching { context.startActivity(intent) }
}
