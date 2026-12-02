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
   The Toolshed theme, v2.

   Every color still comes from a Palette, so the eleven site
   palettes all work exactly as before — the change is in shape,
   type and weight, not in color.

   What "modern" means here, concretely:

   - Softer, larger shapes. Cards are 20dp, sheets 28dp, every
     control is a full pill. Corners that size read as one family
     and make the palettes look calmer.

   - Tonal surfaces instead of outlines for controls. A secondary
     button is the accent at low alpha, not a 1px ring; a selected
     chip is a solid accent pill. Cards keep their hairline border —
     on the near-white palettes a card with no edge vanishes into
     the page, and the high-contrast palette depends on it.

   - Hierarchy from type, not boxes. Each tab opens with a large
     title; section headings are small spaced capitals ("eyebrows")
     rather than an underlined h2. Numbers that matter are big.

   - One spacing rhythm: 16dp gutters, 12dp between cards, 18dp
     inside them.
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
    val field = 16.dp
    val card = 20.dp
    val sheet = 28.dp
    val pill = 999.dp
}

internal object Space {
    /** Left and right edge of every screen. */
    val gutter = 16.dp
    /** Between cards in a list. */
    val stack = 12.dp
    /** Inside a card. */
    val inset = 18.dp
}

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
   Still the system sans-serif, like the site — the modern feel comes
   from the scale: a big, tight title at the top of each tab, a strong
   card title, and small spaced capitals for labels.

   headlineMedium  the tab titles ("Inbox", "Overview", "Usage")
   titleLarge      the big numbers on stat cards
   titleMedium     card and sheet titles; an open idea
   titleSmall      an unread idea in the list
   bodyLarge       an idea's text in its sheet
   bodyMedium      everything else that is read
   bodySmall       metadata: times, names, counts
   labelMedium     chips and buttons
   labelSmall      eyebrows (section labels), in capitals */
private val ToolshedTypography = androidx.compose.material3.Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.8).sp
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
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.1.sp
    )
)

/* ---------- the card ---------- */

/**
 * The one container. 20dp corners, a hairline edge, 18dp inside.
 *
 * `primary` marks a card that's about the app rather than the data —
 * an empty state, a warning, a headline number. It gets an accent wash
 * instead of the old 2dp accent ring.
 *
 * Tappable cards get the same padding as static ones. Before v2 the
 * clickable variant skipped it, so idea text sat against the border.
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
 * A pill button. `filled` is the one main action in a place — solid
 * accent. Otherwise it is tonal: the accent at low strength, no ring,
 * so a pair of buttons reads as "this one, or that one".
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
    val shape = RoundedCornerShape(Radius.pill)
    val fg = if (filled) c.accentText else c.accent
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (filled) c.accent else c.accentSoft)
            .clickable(onClick = onClick)
            /* 48dp is the Material minimum touch target. */
            .heightIn(min = 48.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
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
            .clip(RoundedCornerShape(Radius.pill))
            .clickable(onClick = onClick)
            .heightIn(min = 40.dp)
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

/** Small spaced capitals that name a group: "STATUS", "YOUR NOTE". */
@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color? = null) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = color ?: MaterialTheme.toolshed.dim,
        modifier = modifier
    )
}

/** A section heading inside a sheet. Was an underlined h2; now an
    eyebrow with room above it, which separates the sections without
    drawing a line between them. */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Eyebrow(
        text = text,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 2.dp)
    )
}

/** The large title each tab opens with, a line under it, and an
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
