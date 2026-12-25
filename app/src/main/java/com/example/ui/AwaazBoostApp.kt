package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppTab
import com.example.ui.screens.BoostScreen
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.HighBoostWarningDialog
import com.example.ui.screens.MixerScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.strings.LocalizedCopy
import com.example.ui.theme.StudioTheme

@Composable
fun AwaazBoostApp(viewModel: AudioViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val copy = remember(state.settings.language) { LocalizedCopy(state.settings.language) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val resources = LocalResources.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = StudioTheme.palette

    // Sync hardware volumes and DND permission status whenever user returns to app
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.refreshOnResume()
                Lifecycle.Event.ON_STOP -> viewModel.flushPendingSave()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back from secondary tabs returns cleanly to Boost tab
    BackHandler(enabled = state.activeTab != AppTab.BOOST) {
        viewModel.selectTab(AppTab.BOOST)
    }

    // Runtime POST_NOTIFICATIONS launcher for Android 13+ foreground service toggle
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setBackgroundServiceEnabled(true)
        } else {
            viewModel.notifyNotificationPermissionDenied()
        }
    }

    LaunchedEffect(state.snackbarEvent?.id) {
        val event = state.snackbarEvent ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(resources.getString(copy.snackbarRes(event.kind)))
        viewModel.clearSnackbar()
    }

    val bgBrush = Brush.verticalGradient(
        colors = listOf(palette.bgTop, palette.bgBottom)
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = if (isWideScreen) {
                        Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    } else {
                        Modifier
                    }
                )
            },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!isWideScreen) {
                    AppBottomBar(
                        activeTab = state.activeTab,
                        copy = copy,
                        onSelectTab = viewModel::selectTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    AppNavRail(
                        activeTab = state.activeTab,
                        copy = copy,
                        onSelectTab = viewModel::selectTab
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding()
                ) {
                    AppTopBar(
                        appName = copy.appName,
                        boostEnabled = state.settings.boostEnabled,
                        powerCd = copy.powerOnCd,
                        settingsCd = copy.settingsCd,
                        onTogglePower = viewModel::toggleBoostPower,
                        onOpenSettings = { viewModel.toggleSettingsSheet(true) }
                    )

                    Crossfade(
                        targetState = state.activeTab,
                        animationSpec = tween(durationMillis = 200),
                        label = "tabTransition",
                        modifier = Modifier.weight(1f)
                    ) { tab ->
                        when (tab) {
                            AppTab.BOOST -> BoostScreen(
                                state = state,
                                copy = copy,
                                onBoostChange = { viewModel.setBoostPercent(it) },
                                onResetBoost = viewModel::resetBoost,
                                onMediaVolumeChange = { level ->
                                    viewModel.setStreamVolume(com.example.model.AudioStreamType.MEDIA, level)
                                },
                                onToggleMediaMute = {
                                    viewModel.toggleStreamMute(com.example.model.AudioStreamType.MEDIA)
                                },
                                onToggleTestTone = viewModel::toggleTestTone,
                                onSelectPreset = viewModel::applyPreset,
                                onOpenSettings = { viewModel.toggleSettingsSheet(true) }
                            )

                            AppTab.EQUALIZER -> EqualizerScreen(
                                state = state,
                                copy = copy,
                                onBassChange = viewModel::setBassPercent,
                                onVirtualizerChange = viewModel::setVirtualizerPercent,
                                onBandChange = viewModel::setEqBandNormalized,
                                onResetFlat = viewModel::resetEqualizerFlat,
                                onSelectPreset = viewModel::applyPreset
                            )

                            AppTab.MIXER -> MixerScreen(
                                state = state,
                                copy = copy,
                                canRestore = viewModel.canRestoreVolumes(),
                                onSetStreamVolume = viewModel::setStreamVolume,
                                onToggleMute = viewModel::toggleStreamMute,
                                onSetRingerMode = viewModel::setRingerMode,
                                onMaxAll = viewModel::maxAllStreams,
                                onRestore = viewModel::restoreSavedStreams,
                                onOpenDndSettings = viewModel::openDndSettings
                            )
                        }
                    }
                }
            }
        }
    }

    state.pendingHighBoostPercent?.let { pendingExtra ->
        HighBoostWarningDialog(
            targetTotalPercent = 100 + pendingExtra,
            copy = copy,
            onConfirm = viewModel::confirmHighBoostWarning,
            onDismiss = viewModel::dismissHighBoostWarning
        )
    }

    if (state.showSettingsSheet) {
        SettingsSheet(
            state = state,
            copy = copy,
            onDismiss = { viewModel.toggleSettingsSheet(false) },
            onSafetyCapChange = viewModel::setSafetyCapTotalPercent,
            onAutoSafeChange = viewModel::setAutoSafeHeadphones,
            onBackgroundServiceChange = { enable ->
                if (!enable) {
                    viewModel.setBackgroundServiceEnabled(false)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val hasPerm = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPerm) {
                        viewModel.setBackgroundServiceEnabled(true)
                    } else {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                } else {
                    viewModel.setBackgroundServiceEnabled(true)
                }
            },
            onLanguageChange = viewModel::setLanguage,
            onThemeChange = viewModel::setThemeMode,
            onRecheckEngine = viewModel::recheckAudioEngine
        )
    }
}

@Composable
private fun AppTopBar(
    appName: String,
    boostEnabled: Boolean,
    powerCd: String,
    settingsCd: String,
    onTogglePower: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = StudioTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(
                        color = if (boostEnabled) palette.safeAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        shape = CircleShape
                    )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = appName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = onTogglePower,
                shape = RoundedCornerShape(999.dp),
                color = if (boostEnabled) palette.safeAccentContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    1.dp,
                    if (boostEnabled) palette.safeAccent.copy(alpha = 0.65f) else palette.deckStroke
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("master_power_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = powerCd,
                        tint = if (boostEnabled) palette.safeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("settings_open_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = settingsCd,
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun AppBottomBar(
    activeTab: AppTab,
    copy: LocalizedCopy,
    onSelectTab: (AppTab) -> Unit
) {
    val palette = StudioTheme.palette
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
        windowInsets = WindowInsets.navigationBars,
        tonalElevation = 0.dp
    ) {
        AppTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val label = when (tab) {
                AppTab.BOOST -> copy.navBoost
                AppTab.EQUALIZER -> copy.navEq
                AppTab.MIXER -> copy.navMixer
            }
            val icon = when (tab) {
                AppTab.BOOST -> if (selected) Icons.Rounded.Speed else Icons.Outlined.Speed
                AppTab.EQUALIZER -> if (selected) Icons.Rounded.Equalizer else Icons.Outlined.Equalizer
                AppTab.MIXER -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
            }
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = { Icon(imageVector = icon, contentDescription = label) },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = palette.safeAccent,
                    selectedTextColor = palette.safeAccent,
                    indicatorColor = palette.safeAccentContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun AppNavRail(
    activeTab: AppTab,
    copy: LocalizedCopy,
    onSelectTab: (AppTab) -> Unit
) {
    val palette = StudioTheme.palette
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Spacer(modifier = Modifier.weight(1f))
        AppTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val label = when (tab) {
                AppTab.BOOST -> copy.navBoost
                AppTab.EQUALIZER -> copy.navEq
                AppTab.MIXER -> copy.navMixer
            }
            val icon = when (tab) {
                AppTab.BOOST -> if (selected) Icons.Rounded.Speed else Icons.Outlined.Speed
                AppTab.EQUALIZER -> if (selected) Icons.Rounded.Equalizer else Icons.Outlined.Equalizer
                AppTab.MIXER -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
            }
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = { Icon(imageVector = icon, contentDescription = label) },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = palette.safeAccent,
                    selectedTextColor = palette.safeAccent,
                    indicatorColor = palette.safeAccentContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
            )
        }
        Spacer(modifier = Modifier.weight(1f))
    }
}
