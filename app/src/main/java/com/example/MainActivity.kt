package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.model.IslandMorphState
import com.example.ui.island.DynamicIslandOverlay
import com.example.ui.screens.HubScreen
import com.example.ui.screens.InspectorScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.CapsuleTheme
import com.example.viewmodel.DynamicIslandViewModel

const val ROUTE_HUB = "hub"
const val ROUTE_STUDIO = "studio"
const val ROUTE_INSPECTOR = "inspector"

private data class CapsuleDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val Destinations = listOf(
    CapsuleDestination(
        route = ROUTE_HUB,
        labelRes = R.string.nav_hub,
        selectedIcon = Icons.Filled.Bolt,
        unselectedIcon = Icons.Outlined.Bolt,
        testTag = "nav_tab_hub"
    ),
    CapsuleDestination(
        route = ROUTE_STUDIO,
        labelRes = R.string.nav_studio,
        selectedIcon = Icons.Filled.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_tab_studio"
    ),
    CapsuleDestination(
        route = ROUTE_INSPECTOR,
        labelRes = R.string.nav_inspector,
        selectedIcon = Icons.Filled.Gesture,
        unselectedIcon = Icons.Outlined.Gesture,
        testTag = "nav_tab_inspector"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: DynamicIslandViewModel = viewModel()
            CapsuleApp(viewModel = viewModel)
        }
    }
}

@Composable
fun CapsuleApp(viewModel: DynamicIslandViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HUB
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusBannerMessage) {
        val msg = state.statusBannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusBanner()
    }

    CapsuleTheme(
        darkTheme = state.config.darkTheme,
        useDynamicColor = state.config.useDynamicColor
    ) {
        BackHandler(enabled = state.morphState == IslandMorphState.EXPANDED) {
            viewModel.onOutsideTouchCollapse()
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(dest.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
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
                        .padding(bottom = innerPadding.calculateBottomPadding())
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.statusBarsPadding().padding(top = 64.dp)
                        ) {
                            Destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(dest.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    // Main screen area reserves top safe space for the Dynamic Island capsule
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HUB,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(top = 58.dp)
                    ) {
                        composable(ROUTE_HUB) {
                            HubScreen(
                                state = state,
                                onSetMorphState = viewModel::setMorphStateDirect,
                                onLaunchSplitDemo = viewModel::launchSplitDualDemo,
                                onClearAll = viewModel::clearAllActivities,
                                onStartTrack = { idx -> viewModel.startMediaPlayback(idx) },
                                onToggleMedia = { viewModel.toggleMediaSession(true) },
                                onToggleSynthAudio = viewModel::toggleSynthAudioOutput,
                                onVolumeChange = viewModel::setVolumePercent,
                                onStartTimer = viewModel::startFocusTimer,
                                onToggleTimerPause = viewModel::toggleTimerPause,
                                onTriggerCall = { viewModel.triggerIncomingCall() },
                                onStartDelivery = { viewModel.startDeliveryTracker() },
                                onToggleBatteryBanner = { viewModel.toggleBatteryBanner() },
                                onToggleHardwareHud = { viewModel.toggleHardwareHud() },
                                onToggleMirrorNotifications = viewModel::updateMirrorNotifications,
                                onNotificationPermissionResult = { viewModel.refreshNotificationPermission() }
                            )
                        }
                        composable(ROUTE_STUDIO) {
                            StudioScreen(
                                state = state,
                                onApplyPreset = viewModel::applyCutoutPreset,
                                onOffsetXChange = viewModel::updateHorizontalOffset,
                                onOffsetYChange = viewModel::updateVerticalOffset,
                                onIdleWidthChange = viewModel::updateIdleWidth,
                                onIdleHeightChange = viewModel::updateIdleHeight,
                                onCornerRadiusChange = viewModel::updateCornerRadius,
                                onAccentStyleChange = viewModel::updateAccentStyle,
                                onEdgeGlowChange = viewModel::updateEdgeGlow,
                                onHapticsChange = viewModel::updateHaptics,
                                onAutoCollapseChange = viewModel::updateAutoCollapse,
                                onDarkThemeChange = viewModel::updateDarkTheme,
                                onDynamicColorChange = viewModel::updateDynamicColor,
                                onResetDefaults = viewModel::resetStudioDefaults
                            )
                        }
                        composable(ROUTE_INSPECTOR) {
                            InspectorScreen(
                                state = state,
                                onTap = viewModel::onIslandTap,
                                onLongPress = viewModel::onIslandLongPress,
                                onSwipeHorizontal = viewModel::onIslandSwipeHorizontal,
                                onSwipeUpCollapse = viewModel::onIslandSwipeUpCollapse
                            )
                        }
                    }
                }
            }

            // Outside-touch scrim collapses expanded Dynamic Island
            AnimatedVisibility(
                visible = state.morphState == IslandMorphState.EXPANDED,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.34f))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = viewModel::onOutsideTouchCollapse
                        )
                        .testTag("island_outside_scrim")
                )
            }

            // Floating Dynamic Island Overlay pinned at the top cutout region
            DynamicIslandOverlay(
                state = state,
                onTap = viewModel::onIslandTap,
                onLongPress = viewModel::onIslandLongPress,
                onSwipeHorizontal = viewModel::onIslandSwipeHorizontal,
                onSwipeUpCollapse = viewModel::onIslandSwipeUpCollapse,
                onFocusSecondaryBubble = viewModel::focusSecondaryBubble,
                onTogglePlay = { viewModel.toggleMediaSession(false) },
                onPrevTrack = viewModel::prevTrack,
                onNextTrack = viewModel::nextTrack,
                onSeekMedia = viewModel::seekMediaTo,
                onToggleTimerPause = viewModel::toggleTimerPause,
                onAddTimerMinute = viewModel::addOneMinuteToTimer,
                onAcceptCall = viewModel::acceptCall,
                onEndCall = viewModel::endCall,
                onToggleCallMute = viewModel::toggleCallMute,
                onToggleCallSpeaker = viewModel::toggleCallSpeaker,
                onToggleTorch = viewModel::toggleTorch,
                onVolumeChange = viewModel::setVolumePercent,
                onDismissSlot = viewModel::dismissActiveSlot,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}
