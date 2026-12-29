package com.vault365.app.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vault365.app.ui.components.NoticePill
import com.vault365.app.ui.components.TileDetailBottomSheet
import com.vault365.app.ui.screens.KeypadHomeScreen
import com.vault365.app.ui.screens.SavingsGridScreen
import com.vault365.app.ui.screens.StatsAndBackupScreen
import com.vault365.app.ui.theme.VaultTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun VaultApp(viewModel: VaultViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = VaultTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Hoisted so the grid keeps its scroll position when you hop back to the keypad.
    val gridState = rememberLazyGridState()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val json = viewModel.buildExportBackupJson()
                val tileCount = uiState.completedCount
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("Unable to open destination file.")
                }
                viewModel.notifyExportSuccess(tileCount)
            } catch (e: Exception) {
                viewModel.notifyBackupError("Export failed: ${e.localizedMessage ?: "unable to write file"}")
            }
        }
    }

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
                viewModel.notifyBackupError("Import failed: ${e.localizedMessage ?: "unable to read file"}")
            }
        }
    }

    // System back / predictive back gesture always returns to the keypad.
    BackHandler(enabled = uiState.screen != VaultScreen.KEYPAD) {
        viewModel.navigateTo(VaultScreen.KEYPAD)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        AnimatedContent(
            targetState = uiState.screen,
            transitionSpec = {
                // Grid slides in from the right (its icon is top-right); Stats from the left.
                val side = if (targetState == VaultScreen.GRID || initialState == VaultScreen.GRID) 1 else -1
                if (targetState != VaultScreen.KEYPAD) {
                    (fadeIn(tween(220)) + slideInHorizontally(tween(280)) { width -> side * width / 10 }) togetherWith
                        fadeOut(tween(140))
                } else {
                    fadeIn(tween(200)) togetherWith
                        (fadeOut(tween(160)) + slideOutHorizontally(tween(240)) { width -> side * width / 10 })
                }
            },
            label = "screenTransition"
        ) { screen ->
            when (screen) {
                VaultScreen.KEYPAD -> KeypadHomeScreen(
                    totalSavedPkr = uiState.totalSavedPkr,
                    completedCount = uiState.completedCount,
                    keypadInput = uiState.keypadInput,
                    caption = uiState.keypadCaption,
                    canCommit = uiState.canCommitKeypad,
                    onOpenStats = { viewModel.navigateTo(VaultScreen.STATS) },
                    onOpenGrid = { viewModel.navigateTo(VaultScreen.GRID) },
                    onDigit = viewModel::onKeypadDigit,
                    onBackspace = viewModel::onKeypadBackspace,
                    onClear = viewModel::onKeypadClear,
                    onCommit = viewModel::commitKeypad
                )

                VaultScreen.GRID -> SavingsGridScreen(
                    sections = uiState.gridSections,
                    selectedFilter = uiState.gridFilter,
                    gridState = gridState,
                    onBack = { viewModel.navigateTo(VaultScreen.KEYPAD) },
                    onFilterSelected = { filter ->
                        viewModel.selectFilter(filter)
                        scope.launch { gridState.scrollToItem(0) }
                    },
                    onTileTap = viewModel::onGridTileTap,
                    onTileLongPress = { tile -> viewModel.inspectTile(tile.dayIndex) }
                )

                VaultScreen.STATS -> StatsAndBackupScreen(
                    uiState = uiState,
                    onBack = { viewModel.navigateTo(VaultScreen.KEYPAD) },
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
                    onActivityItemClick = viewModel::inspectTile
                )
            }
        }

        // Floats just below the 56dp top bar on every screen.
        NoticePill(
            notice = uiState.notice,
            onUndo = viewModel::undoNotice,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 60.dp)
        )
    }

    uiState.inspectedTile?.let { tile ->
        TileDetailBottomSheet(
            tile = tile,
            onDismiss = viewModel::dismissTileDetail,
            onToggle = viewModel::toggleTileFromDetail
        )
    }
}
