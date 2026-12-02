package com.learningtoolshed.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/* ============================================================
   The Toolshed theme, v3 ("ledger").

   Every color still comes from a Palette, so the eleven site palettes
   work exactly as before. What changed is the voice:

   - The ideas are the content, and they are set like it: a serif for
     the idea text and for each tab's title, the way a suggestion card
     or a ledger entry reads. Everything you press stays in the sans.

   - Shapes follow rank instead of one radius on everything. Sheets
     24dp, panels 14dp, controls 10dp. Full pills are kept for counts
     only. The status of an idea is a shop tag (see StatusTag in
     Bits.kt) — the one shape in the app that isn't a rectangle.

   - Labels are sentence case and quiet. v2's spaced capitals above
     every group read as chrome; a semibold line in the dim color
     names a group without shouting.

   - The accent is spent in three places: unread, the "new" tag, and
     the one main action on a screen.
   ============================================================ */

@Immutable
internal data class ToolshedColors(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val text: Color,
    val dim: Color,
    val border: Color,
    val accent: Color,
    val accentText: Color,
    /* The accent at low strength, pre-mixed over the surface so it
       stays the same tint wherever it sits. Tonal buttons, selected
       rows, the unread wash on a card. */
    val accentSoft: Color,
    /* A step stronger: tracks, outlines of tinted things. */
    val accentMuted: Color,
    val dark: Boolean
)

private fun colorsFor(palette: Palette): ToolshedColors {
    val dark = isDark(palette.bg)
    return ToolshedColors(
        bg = palette.bg,
        surface = palette.surface,
        surface2 = palette.surface2,
        text = palette.text,
        dim = palette.dim,
        border = palette.border,
        accent = palette.accent,
        accentText = if (dark) palette.bg else palette.surface,
        accentSoft = palette.accent.copy(alpha = if (dark) 0.18f else 0.11f)
            .compositeOver(palette.surface),
        accentMuted = palette.accent.copy(alpha = if (dark) 0.34f else 0.24f)
            .compositeOver(palette.surface),
        dark = dark
    )
}

private val LocalToolshedColors = staticCompositionLocalOf { colorsFor(PALETTES.first()) }

internal val MaterialTheme.toolshed: ToolshedColors
    @Composable get() = LocalToolshedColors.current

/* ---------- shape and spacing tokens ---------- */

internal object Radius {
    /** Buttons, fields, chips. */
    val field = 10.dp
    /** Panels: a chart, a notice, a group of settings. */
    val card = 14.dp
    /** The top of a sheet. */
    val sheet = 24.dp
    /** Counts and badges only. */
    val pill = 999.dp
}

internal object Space {
    /** Left and right edge of every screen. */
    val gutter = 20.dp
    /** Between panels in a list. */
    val stack = 12.dp
    /** Inside a panel. */
    val inset = 18.dp
}

/* The serif. FontFamily.Serif is the phone's own (Noto Serif on most
   Android builds), so there is no font file to ship or license, and it
   carries every script the sheet might hold. */
internal val Serif = FontFamily.Serif

/** An idea's text in the inbox. */
internal val IdeaListStyle = TextStyle(
    fontFamily = Serif,
    fontSize = 17.sp,
    lineHeight = 25.sp
)

/** An idea's text in its own sheet, where it is the whole point. */
internal val IdeaSheetStyle = TextStyle(
    fontFamily = Serif,
    fontSize = 21.sp,
    lineHeight = 31.sp
)

@Composable
fun ToolshedTheme(paletteId: String, content: @Composable () -> Unit) {
    val colors = colorsFor(paletteById(paletteId))

    val scheme = if (colors.dark) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.accentText,
            primaryContainer = colors.accentSoft,
            onPrimaryContainer = colors.accent,
            background = colors.bg,
            onBackground = colors.text,
            surface = colors.surface,
            onSurface = colors.text,
            surfaceVariant = colors.surface2,
            onSurfaceVariant = colors.dim,
            outline = colors.border,
            error = Color(0xFFC25F7E)
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.accentText,
            primaryContainer = colors.accentSoft,
            onPrimaryContainer = colors.accent,
            background = colors.bg,
            onBackground = colors.text,
            surface = colors.surface,
            onSurface = colors.text,
            surfaceVariant = colors.surface2,
            onSurfaceVariant = colors.dim,
            outline = colors.border,
            error = Color(0xFFC25F7E)
        )
    }

    CompositionLocalProvider(
        LocalToolshedColors provides colors
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = ToolshedTypography,
            shapes = androidx.compose.material3.Shapes(
                small = RoundedCornerShape(12.dp),
                medium = RoundedCornerShape(Radius.field),
                large = RoundedCornerShape(Radius.card),
                extraLarge = RoundedCornerShape(Radius.sheet)
            ),
            content = {
                Surface(color = colors.bg, content = content)
            }
        )
    }
}

/* ---------- typography ----------
   Two families with separate jobs: the serif for what was written by
   a person (ideas, tab titles, the numbers worth reading), the sans
   for the interface around it.

   headlineMedium  the tab titles ("Inbox", "Overview", "Usage") — serif
   titleLarge      the big numbers on stat panels — serif
   titleMedium     panel and sheet titles
   titleSmall      a strong line inside a panel
   bodyLarge       longer reading in the sans
   bodyMedium      everything else that is read
   bodySmall       metadata: times, names, counts
   labelMedium     chips and buttons
   labelSmall      group labels, sentence case */
private val ToolshedTypography = androidx.compose.material3.Typography(
    headlineMedium = TextStyle(
        fontFamily = Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.4).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 17.sp,
        lineHeight = 26.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    )
)

/* ---------- the card ---------- */

/**
 * A panel: 14dp corners, a hairline edge, 18dp inside. The inbox no
 * longer uses these (it is a ledger of rows); the panels are for the
 * things that are boxes — a chart, a notice, a stat.
 *
 * `primary` marks a panel that's about the app rather than the data —
 * a warning, a headline number. It gets an accent wash.
 */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = Space.inset,
    content: @Composable () -> Unit
) {
    val c = MaterialTheme.toolshed
    val shape = RoundedCornerShape(Radius.card)
    val fill = if (primary) c.accentSoft else c.surface
    val edge = if (primary) c.accentMuted else c.border

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = fill,
            contentColor = c.text,
            border = BorderStroke(1.dp, edge)
        ) {
            Box(modifier = Modifier.padding(contentPadding)) { content() }
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                .background(fill)
                .border(1.dp, edge, shape)
                .padding(contentPadding)
        ) { content() }
    }
}

/* ---------- buttons ---------- */

/**
 * A button. `filled` is the one main action in a place — solid accent.
 * Otherwise it is tonal: the accent at low strength, no ring. Squared
 * to 10dp in v3; the name stays so nothing that calls it moves.
 */
@Composable
fun PillButton(
    text: String,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    val c = MaterialTheme.toolshed
    val shape = RoundedCornerShape(Radius.field)
    val fg = if (filled) c.accentText else c.accent
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (filled) c.accent else c.accentSoft)
            .clickable(onClick = onClick)
            /* 48dp is the Material minimum touch target. */
            .heightIn(min = 48.dp)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 15.sp,
            color = fg
        )
    }
}

/** A quiet text action — the accent, no fill. For the verbs that
    belong to something else: "Clear" beside a count, "Sign out"
    beside an address. */
@Composable
fun TextAction(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = MaterialTheme.toolshed
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.field))
            .clickable(onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = c.accent
        )
    }
}

/* ---------- headings ---------- */

/** The name of a group: "Status", "Your note". Sentence case and
    semibold in the dim color — v2 set these in spaced capitals. The
    name is kept so the screens that call it don't change. */
@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color? = null) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color ?: MaterialTheme.toolshed.dim,
        modifier = modifier
    )
}

/** A section heading inside a sheet: a hairline across the sheet with
    the group's name under it. The rule is the ledger's — it divides the
    sheet into entries the way the inbox divides ideas. */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    val c = MaterialTheme.toolshed
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(c.border)
        )
        Eyebrow(text = text)
    }
}

/** The large serif title each tab opens with, a line under it, and an
    optional control on the right (Overview and Usage put refresh
    there). */
@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val c = MaterialTheme.toolshed
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = c.text
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim
                )
            }
        }
        trailing?.invoke()
    }
}

internal fun isDark(color: Color): Boolean {
    val l = 0.299 * color.red + 0.587 * color.green + 0.114 * color.blue
    return l < 0.5f
}
