package com.vault365.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.vault365.app.domain.SavingsMath
import com.vault365.app.domain.SavingsTile
import com.vault365.app.ui.theme.VaultTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val savedAtFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy 'at' h:mm a", Locale.US)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TileDetailBottomSheet(
    tile: SavingsTile,
    onDismiss: () -> Unit,
    onToggle: (Int) -> Unit
) {
    val colors = VaultTheme.colors
    val view = LocalView.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val savedLabel = remember(tile.completedAtMillis) {
        val ts = tile.completedAtMillis
        if (ts != null && ts > 0L) {
            "Saved " + Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).format(savedAtFormatter)
        } else {
            "Not saved yet"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceRaised,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.textMuted.copy(alpha = 0.35f)) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "#${tile.dayIndex}",
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = colors.textMuted
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = SavingsMath.formatPkr(tile.amountPkr),
                style = MaterialTheme.typography.headlineMedium,
                color = if (tile.isCompleted) colors.completedText else colors.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = savedLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted
            )
            Spacer(modifier = Modifier.height(28.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SheetButton(
                    text = "Close",
                    background = colors.surface,
                    content = colors.textPrimary,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                if (tile.isCompleted) {
                    SheetButton(
                        text = "Uncheck",
                        background = colors.surface,
                        content = colors.danger,
                        onClick = {
                            view.keyTick()
                            onToggle(tile.dayIndex)
                        },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    SheetButton(
                        text = "Mark saved",
                        background = colors.accent,
                        content = colors.onAccent,
                        onClick = {
                            view.confirmTick()
                            onToggle(tile.dayIndex)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetButton(
    text: String,
    background: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(50))
            .background(background)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = content)
    }
}
