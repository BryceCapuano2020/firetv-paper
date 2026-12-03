package dev.paper.home.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.paper.home.R

data class Palette(
    val page: Color,
    val focusBand: Color,
    val hairline: Color,
    val ink: Color,
    val inkAtRest: Color,
    val metadata: Color,
    val accent: Color,
    val sunCore: Color,
    val moonLit: Color,
    val moonShade: Color,
    val moonGlow: Color,
)

val PaperLight = Palette(
    page = Color(0xFFF6F4EF),
    focusBand = Color(0xFFEDE9E0),
    hairline = Color(0xFFD9D5CC),
    ink = Color(0xFF0A0A0A),
    inkAtRest = Color(0xFF3D3A36),
    metadata = Color(0xFF6B6660),
    accent = Color(0xFFC2410C),
    sunCore = Color(0xFFFFC56B),
    moonLit = Color(0xFFF4F7FD),
    moonShade = Color(0xFFC2CAD8),
    moonGlow = Color(0xFF6F8FCB),
)

val PaperDark = Palette(
    page = Color(0xFF0E0D0C),
    focusBand = Color(0xFF1C1B19),
    hairline = Color(0xFF2B2926),
    ink = Color(0xFFEDE9E1),
    inkAtRest = Color(0xFFA8A29A),
    metadata = Color(0xFF8A847B),
    accent = Color(0xFFE2683A),
    sunCore = Color(0xFFFFCB7A),
    moonLit = Color(0xFFE8EEF9),
    moonShade = Color(0xFF323A48),
    moonGlow = Color(0xFF8FA9DC),
)

val LocalPalette = staticCompositionLocalOf { PaperLight }

private val newsreaderMedium = FontFamily(
    Font(
        R.font.newsreader,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500), FontVariation.Setting("opsz", 36f)),
    ),
)

private val plexMono = FontFamily(Font(R.font.plex_mono_regular))

object PaperType {
    val greeting = TextStyle(fontFamily = newsreaderMedium, fontSize = 39.sp, letterSpacing = (-0.3).sp)
    val entryTitle = TextStyle(fontFamily = newsreaderMedium, fontSize = 26.sp)
    val clock = entryTitle
    val metadata = TextStyle(fontFamily = plexMono, fontSize = 13.sp, letterSpacing = 2.sp)
}

object PaperSpacing {
    val pageMargin = 72.dp
    val pageTop = 48.dp
    val headerToIndex = 22.dp
    val focusBandBleed = 16.dp
    val entryHeight = 58.dp
    val corner = 8.dp
    val hairline = 1.dp
    val focusMarker = 3.dp
    val railWidth = 120.dp
    val railGap = 2.dp
    val actionSize = 52.dp
    val iconSize = 24.dp
    val railIconInset = (railWidth - iconSize) / 2
}
