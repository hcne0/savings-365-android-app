package com.vault365.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vault365.app.ui.components.MatchAmountBottomSheet
import com.vault365.app.ui.components.TileDetailBottomSheet
import com.vault365.app.ui.screens.SavingsGridScreen
import com.vault365.app.ui.screens.StatsAndBackupScreen
import com.vault365.app.ui.theme.VaultTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun VaultApp(
    viewModel: VaultViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = VaultTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val gridState = rememberLazyGridState()

    // SAF JSON Backup Export Launcher
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val jsonPayload = viewModel.buildExportBackupJson()
                val tileCount = uiState.completedCount
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(jsonPayload.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("Unable to open destination file.")
                }
                viewModel.notifyExportSuccess(tileCount)
            } catch (e: Exception) {
                viewModel.notifyBackupError("Export failed: ${e.localizedMessage ?: "Unable to write file"}")
            }
        }
    }

    // SAF JSON Backup Import Launcher
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val rawJson = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Unable to read selected file.")
                }
                viewModel.importBackupJson(rawJson)
            } catch (e: Exception) {
                viewModel.notifyBackupError("Import failed: ${e.localizedMessage ?: "Unable to read file"}")
            }
        }
    }

    // Collect one-shot UI events (Undo snackbars & backup status messages)
    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            when (event) {
                is VaultUiEvent.ShowUndoSnackbar -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoSavedTiles(event.dayIndicesToUndo)
                    }
                }
                is VaultUiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        duration = SnackbarDuration.Short
                    )
                }
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = colors.surfaceVariant,
                    contentColor = colors.textPrimary,
                    actionColor = colors.accent,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.border(1.dp, colors.border, RoundedCornerShape(14.dp))
                )
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = uiState.selectedTab == VaultTab.GRID,
                enter = fadeIn(tween(180)) + scaleIn(tween(200), initialScale = 0.85f),
                exit = fadeOut(tween(140)) + scaleOut(tween(150), targetScale = 0.85f)
            ) {
                ExtendedFloatingActionButton(
                    onClick = viewModel::openMatchSheet,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Match Amount",
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    text = {
                        Text(
                            text = "Match Amount",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
            ) {
                HorizontalDivider(color = colors.border, thickness = 1.dp)
                NavigationBar(
                    containerColor = colors.surface,
                    tonalElevation = 0.dp,
                    modifier = Modifier.navigationBarsPadding(),
                    windowInsets = WindowInsets(0, 0, 0, 0)
                ) {
                    VaultTab.entries.forEach { tab ->
                        val selected = uiState.selectedTab == tab
                        val icon = when (tab) {
                            VaultTab.GRID -> Icons.Rounded.GridView
                            VaultTab.STATS -> Icons.Rounded.BarChart
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = colors.accent,
                                selectedTextColor = colors.accent,
                                unselectedIconColor = colors.textMuted,
                                unselectedTextColor = colors.textMuted,
                                indicatorColor = colors.accentSoft
                            )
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
        ) {
            Crossfade(
                targetState = uiState.selectedTab,
                animationSpec = tween(durationMillis = 180),
                label = "mainTabCrossfade"
            ) { activeTab ->
                when (activeTab) {
                    VaultTab.GRID -> {
                        SavingsGridScreen(
                            uiState = uiState,
                            gridState = gridState,
                            onFilterSelected = viewModel::selectFilter,
                            onTileTap = viewModel::onTileTap,
                            onTileLongPress = viewModel::onTileLongPress
                        )
                    }
                    VaultTab.STATS -> {
                        StatsAndBackupScreen(
                            uiState = uiState,
                            onSelectSavingsMode = viewModel::setSavingsMode,
                            onSelectThemeMode = viewModel::setThemeMode,
                            onExportBackupClick = {
                                val stamp = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                                exportLauncher.launch("vault365-backup-$stamp.json")
                            },
                            onImportBackupClick = {
                                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onRequestReset = viewModel::openResetDialog,
                            onDismissReset = viewModel::dismissResetDialog,
                            onConfirmReset = viewModel::confirmResetChallenge,
                            onActivityItemClick = viewModel::inspectCompletedTile
                        )
                    }
                }
            }
        }
    }

    // Tile Detail / Uncheck Bottom Sheet
    uiState.inspectedTile?.let { tile ->
        TileDetailBottomSheet(
            tile = tile,
            onDismiss = viewModel::dismissTileDetail,
            onUncheck = viewModel::uncheckTile
        )
    }

    // Match Amount Bottom Sheet
    if (uiState.isMatchSheetOpen) {
        MatchAmountBottomSheet(
            amountInput = uiState.matchAmountInput,
            matchResult = uiState.matchResult,
            remainingPkr = uiState.remainingPkr,
            onInputChange = viewModel::updateMatchInput,
            onQuickAmountClick = viewModel::applyQuickMatchAmount,
            onConfirmSelection = viewModel::confirmMatchedTiles,
            onDismiss = viewModel::dismissMatchSheet
        )
    }
}
