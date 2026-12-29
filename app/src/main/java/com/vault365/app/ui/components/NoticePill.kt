package com.vault365.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vault365.app.ui.VaultNotice
import com.vault365.app.ui.theme.VaultTheme

/** Slim floating pill shown just below the top bar for ~3 seconds, with an optional Undo action. */
@Composable
fun NoticePill(
    notice: VaultNotice?,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VaultTheme.colors
    AnimatedContent(
        targetState = notice,
        contentKey = { it?.id },
        transitionSpec = {
            (fadeIn(tween(180)) + slideInVertically(tween(220)) { height -> -height / 2 }) togetherWith
                (fadeOut(tween(160)) + slideOutVertically(tween(200)) { height -> -height / 2 })
        },
        contentAlignment = Alignment.TopCenter,
        modifier = modifier,
        label = "noticePill"
    ) { current ->
        if (current != null) {
            val hasUndo = current.undoAction != null
            Row(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.pillBackground)
                    .heightIn(min = 40.dp)
                    .padding(start = 18.dp, end = if (hasUndo) 4.dp else 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = current.message,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = colors.pillText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (hasUndo) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Undo",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.pillAction,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(role = Role.Button, onClick = onUndo)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}
