package dev.paper.home.ui

import android.view.KeyEvent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.launch

class ListRow(
    val key: String,
    val title: String,
    val isAction: Boolean = false,
    val note: String? = null,
    val onOpen: () -> Unit,
    val onHold: (() -> Unit)? = null,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppList(rows: List<ListRow>, modifier: Modifier = Modifier) {
    val focusRestorer = remember { FocusRequester() }
    var focusedKey by remember { mutableStateOf<String?>(null) }
    var focusedPosition by remember { mutableIntStateOf(0) }
    val positionToRefocus = focusedPosition.coerceAtMost(rows.lastIndex).takeIf { rows.none { it.key == focusedKey } }
    val listState = rememberLazyListState()
    val scrollScope = rememberCoroutineScope()
    val rowPitchPx = with(LocalDensity.current) { (PaperSpacing.entryHeight + PaperSpacing.hairline).toPx() }
    var window by remember { mutableStateOf(ScrollWindow(firstVisible = 0, capacity = 1)) }

    fun reveal(position: Int) {
        window = window.withCapacity((listState.layoutInfo.viewportSize.height / rowPitchPx).toInt()).following(position)
        scrollScope.launch { listState.animateScrollToItem(window.firstVisible) }
    }

    CompositionLocalProvider(LocalBringIntoViewSpec provides ScrollingOwnedByScrollWindow) {
        LazyColumn(
            state = listState,
            modifier = modifier,
            contentPadding = PaddingValues(bottom = PaperSpacing.pageTop),
        ) {
            itemsIndexed(rows, key = { _, row -> row.key }) { position, row ->
                ListRowItem(
                    row = row,
                    onFocused = {
                        focusedKey = row.key
                        focusedPosition = position
                        reveal(position)
                    },
                    modifier = if (position == positionToRefocus) Modifier.focusRequester(focusRestorer) else Modifier,
                )
                Hairline(Modifier.padding(horizontal = PaperSpacing.focusBandBleed))
            }
        }
    }
    LaunchedEffect(positionToRefocus, rows.size) {
        if (positionToRefocus != null && positionToRefocus >= 0) focusRestorer.requestFocus()
    }
}

@Composable
private fun ListRowItem(row: ListRow, onFocused: () -> Unit, modifier: Modifier) {
    val palette = LocalPalette.current
    var isFocused by remember { mutableStateOf(false) }
    var isHolding by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(PaperSpacing.entryHeight)
            .background(if (isFocused) palette.focusBand else palette.page, RoundedCornerShape(PaperSpacing.corner))
            .drawBehind { if (isFocused) drawFocusMarker(palette.accent, PaperSpacing.focusMarker.toPx()) }
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .onPreviewKeyEvent { event ->
                val key = event.nativeKeyEvent
                val onHold = row.onHold
                when {
                    onHold == null || key.keyCode !in selectKeys -> false
                    key.action == KeyEvent.ACTION_DOWN && key.repeatCount == 1 -> { isHolding = true; onHold(); true }
                    key.action == KeyEvent.ACTION_DOWN && key.repeatCount > 1 -> true
                    key.action == KeyEvent.ACTION_UP && isHolding -> { isHolding = false; true }
                    else -> false
                }
            }
            .clickable(interactionSource = null, indication = null, onClick = row.onOpen)
            .padding(horizontal = PaperSpacing.focusBandBleed),
    ) {
        val titleColor = if (isFocused) palette.ink else palette.inkAtRest
        val titleStyle = if (row.isAction) PaperType.metadata.copy(color = titleColor) else PaperType.entryTitle.copy(color = titleColor)
        BasicText(row.title, style = titleStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.weight(1f))
        row.note?.let { BasicText(it, style = PaperType.metadata.copy(color = palette.metadata)) }
    }
}

private val selectKeys = setOf(KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER)

private fun DrawScope.drawFocusMarker(color: Color, width: Float) {
    val markerHeight = size.height * 0.4f
    drawRect(color, topLeft = Offset(width * 2, (size.height - markerHeight) / 2), size = Size(width, markerHeight))
}

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(PaperSpacing.hairline).background(LocalPalette.current.hairline))
}

private object ScrollingOwnedByScrollWindow : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = 0f
}
