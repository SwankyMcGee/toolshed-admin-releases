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
import androidx.compose.foundation.shape.GenericShape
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
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.sp

/* Small shared pieces: header buttons, the status tag, chips, fields,
   and the icons that stand in for the site's emoji (⏱ 🧮 💡 🎨).

   v3: header buttons are bare icons on the page (the circles behind
   them were decoration), chips and fields are squared to 10dp, and an
   idea's status is a shop tag. */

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
            .size(48.dp)
            .clip(CircleShape)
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

/* ---------- the status tag ----------

   A shop tag: square on the right, pointed on the left, with a punched
   hole. It is the toolshed's own label for "where has this got to",
   and the only shape in the app that isn't a rectangle — so the eye
   finds an idea's status before anything else on the row.

   Each status is a weight of the accent, strongest where something
   is still waiting on you:

     new       solid accent
     reading   accent wash
     planned   outlined in accent
     done      quiet second surface
     shelved   outline only, dim

   The look is in tagLook(), so the list and the sheet can't drift. */

internal val TagShape = GenericShape { size, _ ->
    val point = size.height * 0.42f
    moveTo(point, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height)
    lineTo(point, size.height)
    lineTo(0f, size.height / 2f)
    close()
}

private data class TagLook(val fill: Color, val edge: Color, val text: Color)

@Composable
private fun tagLook(status: String): TagLook {
    val c = MaterialTheme.toolshed
    return when (status) {
        "new" -> TagLook(c.accent, c.accent, c.accentText)
        "reading" -> TagLook(c.accentSoft, c.accentSoft, c.accent)
        "planned" -> TagLook(c.surface, c.accent, c.accent)
        "done" -> TagLook(c.surface2, c.surface2, c.text)
        else -> TagLook(c.surface, c.border, c.dim)
    }
}

/** An idea's status as a tag. `onClick` makes it one choice in the
    sheet's picker, where `selected` decides whether it wears its own
    look or the neutral one every unchosen tag shares. */
@Composable
internal fun StatusTag(
    status: String,
    modifier: Modifier = Modifier,
    large: Boolean = false,
    selected: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val c = MaterialTheme.toolshed
    val own = tagLook(status)
    val look = if (selected) own else TagLook(c.surface, c.border, c.dim)
    val fill by animateColorAsState(look.fill, tween(160), label = "tagFill")
    val ink by animateColorAsState(look.text, tween(160), label = "tagInk")

    var m = modifier
        .clip(TagShape)
        .background(fill)
        .border(1.dp, look.edge, TagShape)
    if (onClick != null) {
        m = m
            .semantics { this.selected = selected }
            .clickable(onClick = onClick, role = Role.RadioButton)
            .heightIn(min = 44.dp)
    }
    Row(
        modifier = m.padding(
            start = if (large) 14.dp else 11.dp,
            end = if (large) 14.dp else 9.dp,
            top = if (large) 9.dp else 3.dp,
            bottom = if (large) 9.dp else 3.dp
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (large) 8.dp else 6.dp)
    ) {
        /* The punched hole: the page showing through. */
        Box(
            modifier = Modifier
                .size(if (large) 6.dp else 5.dp)
                .clip(CircleShape)
                .background(c.bg)
                .border(0.75.dp, look.edge, CircleShape)
        )
        if (large && selected) {
            STATUS_ICONS[status]?.let { icon ->
                Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(16.dp))
            }
        }
        Text(
            text = status.replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.labelMedium,
            fontSize = if (large) 14.sp else 12.sp,
            color = ink,
            maxLines = 1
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

/** A small label — the type of an idea, its tool. `accent` is the
    accent at low strength; otherwise it is the quiet second surface. */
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
            .clip(RoundedCornerShape(6.dp))
            .background(if (accent) c.accentSoft else c.surface2)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 12.sp,
            color = fg,
            maxLines = 1
        )
    }
}

/** A filter. Off: the page with a hairline. On: an accent wash with an
    accent edge — clear at a glance, without a block of solid color
    competing with the "new" tags in the list below it. */
@Composable
internal fun FilterChip(
    text: String,
    selected: Boolean,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val c = MaterialTheme.toolshed
    val shape = RoundedCornerShape(Radius.field)
    val bg by animateColorAsState(
        if (selected) c.accentSoft else c.bg, tween(160), label = "filterBg"
    )
    val fg by animateColorAsState(
        if (selected) c.accent else c.text, tween(160), label = "filterFg"
    )
    Row(
        modifier = Modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, if (selected) c.accent else c.border, shape)
            .semantics { this.selected = selected }
            .clickable(onClick = onClick)
            .heightIn(min = 40.dp)
            .padding(horizontal = 12.dp, vertical = 9.dp),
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

/** The search field: the placeholder is the field itself, and the edge
    turns accent while typing. */
@Composable
internal fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    val c = MaterialTheme.toolshed
    val shape = RoundedCornerShape(Radius.field)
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
            .heightIn(min = 48.dp)
            .padding(start = 14.dp, end = 6.dp),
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
