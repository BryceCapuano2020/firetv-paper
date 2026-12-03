package dev.paper.home.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter

class QuickAction(val label: String, val icon: ImageVector, val run: () -> Unit)

@Composable
fun QuickActions(actions: List<QuickAction>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(PaperSpacing.railGap),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        actions.forEach { QuickActionButton(it) }
    }
}

@Composable
private fun QuickActionButton(action: QuickAction) {
    val palette = LocalPalette.current
    var isFocused by remember { mutableStateOf(false) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(PaperSpacing.actionSize)
                .background(if (isFocused) palette.focusBand else palette.page, RoundedCornerShape(PaperSpacing.corner))
                .onFocusChanged { isFocused = it.isFocused }
                .clickable(interactionSource = null, indication = null, onClick = action.run),
        ) {
            Image(
                painter = rememberVectorPainter(action.icon),
                contentDescription = action.label,
                colorFilter = ColorFilter.tint(if (isFocused) palette.ink else palette.metadata),
                modifier = Modifier.size(PaperSpacing.iconSize),
            )
        }
        BasicText(
            action.label.uppercase(),
            style = PaperType.metadata.copy(color = palette.accent),
            modifier = Modifier.alpha(if (isFocused) 1f else 0f),
        )
    }
}
