package com.learningtoolshed.admin

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

/* Small shared pieces: header buttons, chips, fields, and the icons
   that stand in for the site's emoji (⏱ 🧮 💡 🎨).

   v2: controls are tonal fills rather than outlines, every chip is a
   full pill, and a selected chip is solid accent so the current
   filter can be read from across the room. */

@Composable
internal fun HeaderIconButton(
    label: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    val c = MaterialTheme.toolshed
    Box(
        modifier = Modifier
            /* 44dp visible, inside the 48dp target the padding gives. */
            .padding(2.dp)
            .size(44.dp)
            .clip(CircleShape)
            .background(c.surface2)
            /* One label for the whole button, rather than whatever the
               icon inside happens to say — the icons carry their own
               descriptions and TalkBack would otherwise read them twice. */
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Button
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides c.text,
            content = icon
        )
    }
}

@Composable internal fun IconRefresh() =
    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh",
        tint = MaterialTheme.toolshed.text, modifier = Modifier.size(22.dp))

@Composable internal fun IconPalette() =
    Icon(Icons.Outlined.Palette, contentDescription = "Palette",
        tint = MaterialTheme.toolshed.text, modifier = Modifier.size(22.dp))

@Composable internal fun IconGear() =
    Icon(Icons.Outlined.Settings, contentDescription = "Settings",
        tint = MaterialTheme.toolshed.text, modifier = Modifier.size(22.dp))

/* ---------- the status chips ---------- */

val STATUS_ICONS: Map<String, ImageVector> = mapOf(
    "new" to Icons.Outlined.Create,
    "reading" to Icons.Outlined.Visibility,
    "planned" to Icons.Outlined.CheckCircle,
    "done" to Icons.Outlined.Inventory2,
    "shelved" to Icons.Outlined.Archive
)

/** One step of an idea's status. The selected one is solid accent; the
    color change is animated so a tap visibly lands. */
@Composable
internal fun StatusChip(
    status: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = MaterialTheme.toolshed
    val bg by animateColorAsState(
        if (selected) c.accent else c.surface2, tween(160), label = "statusBg"
    )
    val fg by animateColorAsState(
        if (selected) c.accentText else c.text, tween(160), label = "statusFg"
    )
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(Radius.pill))
            .background(bg)
            .semantics { this.selected = selected }
            .clickable(onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val icon = STATUS_ICONS[status]
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(17.dp))
        }
        Text(
            text = status.replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.labelMedium,
            color = fg
        )
    }
}

/* ---------- text fields ---------- */

/** A multi-line field. The page tone as its fill, a hairline edge
    that turns accent while the field has focus, and an optional
    placeholder drawn as the field's own text. */
@Composable
internal fun TextFieldLike(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    minLines: Int = 1,
    placeholder: String? = null,
    leading: (@Composable () -> Unit)? = null
) {
    val c = MaterialTheme.toolshed
    val shape = RoundedCornerShape(Radius.field)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val edge by animateColorAsState(
        if (focused) c.accent else c.border, tween(160), label = "fieldEdge"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.bg)
            .border(if (focused) 1.5.dp else 1.dp, edge, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (leading != null) {
            CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides c.dim,
                content = leading
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty() && placeholder != null) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.dim
                )
            }
            androidx.compose.foundation.text.BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                textStyle = TextStyle(
                    color = c.text,
                    fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                    lineHeight = MaterialTheme.typography.bodyMedium.lineHeight
                ),
                cursorBrush = SolidColor(c.accent),
                minLines = minLines,
                interactionSource = interaction
            )
        }
    }
}

/** A small tinted label — type, tool, status on an idea. `accent` is
    the accent at low strength; otherwise it is the quiet second
    surface. No outline: a row of these should read as one band. */
@Composable
internal fun MetaChip(
    text: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    icon: ImageVector? = null
) {
    val c = MaterialTheme.toolshed
    val fg = if (accent) c.accent else c.dim
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.pill))
            .background(if (accent) c.accentSoft else c.surface2)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontSize = MaterialTheme.typography.labelSmall.fontSize,
            color = fg,
            maxLines = 1
        )
    }
}

/** A filter. Off: the card surface with a hairline. On: solid accent,
    so which filter is active is obvious at a glance. */
@Composable
internal fun FilterChip(
    text: String,
    selected: Boolean,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val c = MaterialTheme.toolshed
    val shape = RoundedCornerShape(Radius.pill)
    val bg by animateColorAsState(
        if (selected) c.accent else c.surface, tween(160), label = "filterBg"
    )
    val fg by animateColorAsState(
        if (selected) c.accentText else c.text, tween(160), label = "filterFg"
    )
    Row(
        modifier = Modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, if (selected) c.accent else c.border, shape)
            .semantics { this.selected = selected }
            .clickable(onClick = onClick)
            .heightIn(min = 40.dp)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (selected) fg else c.dim,
            modifier = Modifier.size(16.dp)
        )
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = fg)
    }
}

/** The search pill: one shape, the placeholder is the field itself,
    and the edge turns accent while typing. */
@Composable
internal fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    val c = MaterialTheme.toolshed
    val shape = RoundedCornerShape(Radius.pill)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val edge by animateColorAsState(
        if (focused) c.accent else c.border, tween(160), label = "searchEdge"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface)
            .border(if (focused) 1.5.dp else 1.dp, edge, shape)
            .heightIn(min = 50.dp)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            Icons.Outlined.Search,
            contentDescription = null,
            tint = if (focused || query.isNotEmpty()) c.accent else c.dim,
            modifier = Modifier.size(20.dp)
        )
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = "Search ideas, names, tools",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.dim,
                    maxLines = 1
                )
            }
            androidx.compose.foundation.text.BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = TextStyle(
                    color = c.text,
                    fontSize = MaterialTheme.typography.bodyMedium.fontSize
                ),
                cursorBrush = SolidColor(c.accent),
                interactionSource = interaction
            )
        }
        /* Clearing is a tap, not three taps of backspace. Only drawn
           when there is something to clear, so the field never carries
           a dead button. */
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(c.surface2)
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = "Clear search",
                    tint = c.dim,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
