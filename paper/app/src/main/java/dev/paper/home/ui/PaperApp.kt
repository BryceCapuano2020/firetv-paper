package dev.paper.home.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.paper.home.catalog.DestinationId
import dev.paper.home.home.Entry
import dev.paper.home.home.HomeState

private enum class Screen { Home, AllApps }

@Composable
fun PaperApp(
    state: HomeState,
    palette: Palette,
    quickActions: List<QuickAction>,
    onOpen: (DestinationId) -> Unit,
    onTogglePin: (DestinationId) -> Unit,
) {
    var screen by remember { mutableStateOf(Screen.Home) }
    BackHandler { screen = Screen.Home }

    fun Entry.asRow(note: String? = null) =
        ListRow(id.key, title, note = note, onOpen = { onOpen(id) }, onHold = { onTogglePin(id) })

    val rows = when (screen) {
        Screen.Home -> state.pinned.map { it.asRow() } +
            ListRow("all-apps", "ALL APPS →", isAction = true, onOpen = { screen = Screen.AllApps })
        Screen.AllApps -> state.everything.map { it.asRow(note = if (it.isPinned) "PINNED" else null) }
    }

    CompositionLocalProvider(LocalPalette provides palette) {
        Column(Modifier.fillMaxSize().background(palette.page).padding(top = PaperSpacing.pageTop)) {
            Header(
                title = if (screen == Screen.Home) state.greeting else "All apps",
                time = state.time,
                detail = if (screen == Screen.Home) state.date else "HOLD OK TO PIN",
            )
            Spacer(Modifier.height(PaperSpacing.headerToIndex))
            Row(Modifier.padding(start = PaperSpacing.pageMargin - PaperSpacing.focusBandBleed)) {
                Column(Modifier.weight(1f)) {
                    Hairline(Modifier.padding(horizontal = PaperSpacing.focusBandBleed))
                    key(screen) { AppList(rows) }
                }
                QuickActions(quickActions, Modifier.width(PaperSpacing.railWidth))
            }
        }
    }
}

@Composable
private fun Header(title: String, time: String, detail: String) {
    val palette = LocalPalette.current
    Row(Modifier.fillMaxWidth().padding(start = PaperSpacing.pageMargin, end = PaperSpacing.railIconInset)) {
        BasicText(title, style = PaperType.greeting.copy(color = palette.ink), modifier = Modifier.alignByBaseline())
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.alignByBaseline()) {
            BasicText(time, style = PaperType.clock.copy(color = palette.ink))
            BasicText(detail, style = PaperType.metadata.copy(color = palette.metadata))
        }
    }
}
