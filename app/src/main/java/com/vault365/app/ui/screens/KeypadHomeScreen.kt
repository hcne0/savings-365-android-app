package com.vault365.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vault365.app.domain.SavingsMath
import com.vault365.app.ui.components.confirmTick
import com.vault365.app.ui.components.keyTick
import com.vault365.app.ui.theme.VaultTheme

private val KeyHeight = 68.dp
private val digitRows = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9))

@Composable
fun KeypadHomeScreen(
    totalSavedPkr: Int,
    completedCount: Int,
    keypadInput: String,
    caption: String,
    canCommit: Boolean,
    onOpenStats: () -> Unit,
    onOpenGrid: () -> Unit,
    onDigit: (Int) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onCommit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VaultTheme.colors
    val animatedTotal by animateIntAsState(
        targetValue = totalSavedPkr,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "runningTotal"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding()
    ) {
        // Whisper-quiet top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(start = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = colors.textPrimary.copy(alpha = 0.78f))) {
                        append(SavingsMath.formatPkr(animatedTotal))
                    }
                    withStyle(SpanStyle(color = colors.textMuted)) {
                        append("  ·  $completedCount/${SavingsMath.TOTAL_DAYS}")
                    }
                },
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClickLabel = "Open stats", role = Role.Button, onClick = onOpenStats)
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            )
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onOpenGrid, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = "Open 365 grid",
                    tint = colors.tileText,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Center stage
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val isEmpty = keypadInput.isEmpty()
                val amountColor by animateColorAsState(
                    targetValue = if (isEmpty) colors.textMuted.copy(alpha = 0.45f) else colors.textPrimary,
                    animationSpec = tween(160),
                    label = "amountColor"
                )
                Text(
                    text = if (isEmpty) "0" else SavingsMath.formatNumber(keypadInput.toInt()),
                    style = MaterialTheme.typography.displayLarge,
                    color = amountColor,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp)
                )
            }
        }

        NumericKeypad(
            canCommit = canCommit,
            onDigit = onDigit,
            onBackspace = onBackspace,
            onClear = onClear,
            onCommit = onCommit
        )
    }
}

@Composable
private fun NumericKeypad(
    canCommit: Boolean,
    onDigit: (Int) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onCommit: () -> Unit
) {
    val colors = VaultTheme.colors
    val view = LocalView.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp)
    ) {
        digitRows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { digit ->
                    DigitKey(digit = digit, modifier = Modifier.weight(1f)) {
                        view.keyTick()
                        onDigit(digit)
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KeySlot(
                modifier = Modifier.weight(1f),
                onClickLabel = "Delete last digit",
                onLongClickLabel = "Clear amount",
                onClick = {
                    view.keyTick()
                    onBackspace()
                },
                onLongClick = onClear
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                    contentDescription = "Backspace",
                    tint = colors.tileText,
                    modifier = Modifier.size(24.dp)
                )
            }
            DigitKey(digit = 0, modifier = Modifier.weight(1f)) {
                view.keyTick()
                onDigit(0)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(KeyHeight),
                contentAlignment = Alignment.Center
            ) {
                OkPill(enabled = canCommit) {
                    view.confirmTick()
                    onCommit()
                }
            }
        }
    }
}

@Composable
private fun DigitKey(digit: Int, modifier: Modifier, onClick: () -> Unit) {
    val colors = VaultTheme.colors
    KeySlot(modifier = modifier, onClickLabel = "Type $digit", onClick = onClick) {
        Text(
            text = digit.toString(),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.textPrimary
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeySlot(
    modifier: Modifier,
    onClickLabel: String,
    onClick: () -> Unit,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = VaultTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .height(KeyHeight)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 34.dp, color = colors.textPrimary),
                role = Role.Button,
                onClickLabel = onClickLabel,
                onLongClickLabel = onLongClickLabel,
                onLongClick = onLongClick,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun OkPill(enabled: Boolean, onClick: () -> Unit) {
    val colors = VaultTheme.colors
    val background by animateColorAsState(
        targetValue = if (enabled) colors.accent else colors.surface,
        animationSpec = tween(180),
        label = "okBackground"
    )
    val content by animateColorAsState(
        targetValue = if (enabled) colors.onAccent else colors.textMuted.copy(alpha = 0.6f),
        animationSpec = tween(180),
        label = "okContent"
    )
    Box(
        modifier = Modifier
            .width(92.dp)
            .height(50.dp)
            .clip(RoundedCornerShape(50))
            .background(background)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = "Save matched tiles",
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "OK",
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
            fontWeight = FontWeight.SemiBold,
            color = content
        )
    }
}
