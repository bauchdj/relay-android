package com.example.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.ShareScreen

object RelayRoutes {
    const val SHARE = "share"
    const val GROUPS = "groups"
    const val HISTORY = "history"
    const val QUEUE = "queue"
}

private data class NavTabItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val relayTabs = listOf(
    NavTabItem(
        route = RelayRoutes.SHARE,
        labelRes = R.string.nav_share,
        selectedIcon = Icons.Rounded.Collections,
        unselectedIcon = Icons.Outlined.Collections,
        testTag = "nav_tab_share"
    ),
    NavTabItem(
        route = RelayRoutes.GROUPS,
        labelRes = R.string.nav_groups,
        selectedIcon = Icons.Rounded.Groups,
        unselectedIcon = Icons.Outlined.Groups,
        testTag = "nav_tab_groups"
    ),
    NavTabItem(
        route = RelayRoutes.HISTORY,
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Rounded.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_tab_history"
    )
)

@Composable
fun RelayApp(viewModel: RelayViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: RelayRoutes.SHARE

    val composeState by viewModel.composeState.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val batches by viewModel.batches.collectAsStateWithLifecycle()
    val activeBatch by viewModel.activeBatch.collectAsStateWithLifecycle()
    val selectedStepId by viewModel.selectedStepId.collectAsStateWithLifecycle()
    val returnedFromExternalApp by viewModel.returnedFromExternalApp.collectAsStateWithLifecycle()

    // Track ON_RESUME so returning from WhatsApp/Telegram/etc. highlights "Mark Sent & Next"
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onHostResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is RelayUiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is RelayUiEvent.OpenQueue -> {
                    navController.navigate(RelayRoutes.QUEUE) {
                        launchSingleTop = true
                    }
                }
                RelayUiEvent.OpenShareTab -> {
                    navController.navigate(RelayRoutes.SHARE) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        }
    }

    val showChrome = currentRoute != RelayRoutes.QUEUE

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        relayTabs.forEach { tab ->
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
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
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
                if (showChrome && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        relayTabs.forEach { tab ->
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
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = RelayRoutes.SHARE,
                    enterTransition = { fadeIn() },
                    exitTransition = { fadeOut() },
                    modifier = Modifier.weight(1f)
                ) {
                    composable(RelayRoutes.SHARE) {
                        ShareScreen(
                            state = composeState,
                            groups = groups,
                            loadAppIcon = viewModel::loadAppIcon,
                            onAddUris = viewModel::addPickedUris,
                            onRemoveMedia = viewModel::removeDraftMedia,
                            onClearMedia = viewModel::clearDraftMedia,
                            onCaptionChanged = viewModel::updateCaption,
                            onAutoCopyChanged = viewModel::setAutoCopyCaption,
                            onCopyCaption = { viewModel.copyCaptionNow() },
                            onSearchChanged = viewModel::updateSearchQuery,
                            onToggleApp = viewModel::toggleAppInQueue,
                            onAddCustomSlot = viewModel::addCustomSlot,
                            onRemoveSlot = viewModel::removeSlot,
                            onMoveSlot = viewModel::moveSlot,
                            onClearSlots = viewModel::clearSelectedSlots,
                            onApplyGroup = { viewModel.applyGroupToComposer(it, navigateToShare = false) },
                            onRefreshApps = viewModel::refreshShareTargets,
                            onStartQueue = viewModel::startQueue,
                            onNavigateToGroups = {
                                navController.navigate(RelayRoutes.GROUPS) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }

                    composable(RelayRoutes.GROUPS) {
                        GroupsScreen(
                            groups = groups,
                            discoveredApps = composeState.discoveredApps,
                            loadAppIcon = viewModel::loadAppIcon,
                            onLoadGroup = { viewModel.applyGroupToComposer(it, navigateToShare = true) },
                            onSaveGroup = viewModel::saveGroup,
                            onDuplicateGroup = viewModel::duplicateGroup,
                            onDeleteGroup = viewModel::deleteGroup
                        )
                    }

                    composable(RelayRoutes.HISTORY) {
                        HistoryScreen(
                            batches = batches,
                            onResumeQueue = viewModel::openExistingBatchQueue,
                            onResendBatch = viewModel::loadBatchIntoComposer,
                            onDeleteBatch = viewModel::deleteBatch,
                            onClearAll = viewModel::clearAllHistory
                        )
                    }

                    composable(RelayRoutes.QUEUE) {
                        QueueScreen(
                            batch = activeBatch,
                            selectedStepId = selectedStepId,
                            returnedFromExternalApp = returnedFromExternalApp,
                            loadAppIcon = viewModel::loadAppIcon,
                            onBack = {
                                viewModel.closeActiveQueue()
                                navController.popBackStack()
                            },
                            onSelectStep = viewModel::selectQueueStep,
                            onLaunchStep = viewModel::launchQueueStep,
                            onMarkStep = viewModel::markCurrentStepAndAdvance,
                            onCopyCaption = { viewModel.copyCaptionNow(it) },
                            onResendRemaining = viewModel::resendRemainingSteps,
                            onRestartAll = viewModel::restartEntireQueue,
                            onStartNewBatch = {
                                viewModel.closeActiveQueue()
                                viewModel.resetComposerForNewBatch()
                                navController.popBackStack(RelayRoutes.SHARE, inclusive = false)
                            }
                        )
                    }
                }
            }
        }
    }
}
