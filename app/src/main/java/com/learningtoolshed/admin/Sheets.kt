package com.learningtoolshed.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/* ============================================================
   The three sheets: one idea, settings, the palettes.

   They are Dialogs rather than a ModalBottomSheet so they behave the
   same on a phone and a tablet, and so the inbox behind them never
   moves. They take the shape of a bottom sheet anyway: a 24dp top, a
   grab handle, and a header with the sheet's name and a close button.
   Sections inside are divided by the ledger's hairline.
   ============================================================ */

private fun sheetShape() = RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet)

@Composable
private fun SheetFrame(
    onDismiss: () -> Unit,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = MaterialTheme.toolshed
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        /* The box is a fraction of the screen rather than a fixed
           top gap, and the column is bottom-aligned inside it. The
           column can therefore be taller than the screen (a long
           idea with several replies) and scroll, instead of pushing
           its buttons off the bottom where they can't be reached.
           imePadding keeps the field above the keyboard. */
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.94f)
                .padding(top = 24.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .clip(sheetShape())
                    .background(c.surface)
                    .border(1.dp, c.border, sheetShape())
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                /* The grab handle. Decorative — dismissing is a tap
                   outside, back, or the close button — but it says
                   "sheet" at a glance. */
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(c.border)
                )

                if (title != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = c.text,
                            modifier = Modifier.weight(1f)
                        )
                        CloseButton(onDismiss)
                    }
                }

                content()
            }
        }
    }
}

@Composable
private fun CloseButton(onClick: () -> Unit) {
    val c = MaterialTheme.toolshed
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(c.surface2)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Outlined.Close,
            contentDescription = "Close",
            tint = c.text,
            modifier = Modifier.size(20.dp)
        )
    }
}

/* ---------- one idea ---------- */

@Composable
fun IdeaSheet(
    idea: Idea,
    replies: List<Reply>,
    loadingReplies: Boolean,
    onClose: () -> Unit,
    onSetStatus: (String) -> Unit,
    onSaveNote: (String) -> Unit,
    onSendReply: (String) -> Unit,
    /* Recipient, then the text. */
    onShareReply: (String, String) -> Unit,
    /* The manifest can switch replies off (features.replies). The rest
       of the sheet still works; only the thread is hidden. */
    showReplies: Boolean = true
) {
    val c = MaterialTheme.toolshed
    var note by remember(idea.id) { mutableStateOf(idea.note) }
    var replyDraft by remember(idea.id) { mutableStateOf("") }

    val email = EmailLooks.extract(idea.name)

    SheetFrame(onDismiss = onClose) {
        /* Header: what kind of idea, and when — with the close button
           where a thumb expects it. */
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetaChip(
                text = if (idea.isFeature) "Feature" else "Tool",
                accent = true,
                icon = if (idea.isFeature) Icons.Outlined.Lightbulb else Icons.Outlined.Construction
            )
            if (idea.isFeature && idea.tool.isNotBlank()) {
                MetaChip(text = idea.tool, modifier = Modifier.weight(1f, fill = false))
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = Clock.relative(idea.whenIso),
                style = MaterialTheme.typography.bodySmall,
                color = c.dim
            )
            CloseButton(onClose)
        }

        /* The idea is what the sheet was opened for, so it leads, large
           and in the serif, as written. */
        Text(
            text = idea.idea,
            style = IdeaSheetStyle,
            color = c.text
        )

        if (idea.name.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Initial(idea.name, size = 30.dp)
                Column {
                    Eyebrow("From")
                    Text(
                        text = idea.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text
                    )
                }
            }
        }

        SectionHeader("Status")

        /* The five tags hang in a row; the current one wears its own
           look, the rest are plain. They scroll sideways rather than
           squeeze on a small phone. */
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            STATUSES.forEach { status ->
                StatusTag(
                    status = status,
                    large = true,
                    selected = idea.status == status,
                    onClick = { onSetStatus(status) }
                )
            }
        }

        SectionHeader("Your note")

        TextFieldLike(
            value = note,
            onValueChange = { note = it },
            minLines = 3,
            placeholder = "Only you see this. It's kept in the sheet's Note column."
        )

        /* Save only lights up when there's something to save, so a
           tap that does nothing is never offered. */
        if (note != idea.note) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton(text = "Save note", filled = true, onClick = { onSaveNote(note) })
                TextAction(text = "Undo", onClick = { note = idea.note })
            }
        }

        /* ---------- replies ---------- */

        if (showReplies && email != null) {
            SectionHeader("Replies")

            if (loadingReplies) {
                Text(
                    text = "Loading…",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim
                )
            }

            if (replies.isEmpty() && !loadingReplies) {
                Text(
                    text = "No replies yet. Writing one saves it here and opens your mail app addressed to $email.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim
                )
            }

            /* Each reply as a bubble on the second surface: the thread
               reads as a conversation, not a stack of cards. */
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                replies.forEach { reply ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radius.field))
                            .background(c.surface2)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = reply.author,
                                style = MaterialTheme.typography.labelMedium,
                                color = c.accent,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                /* A reply that has no timestamp yet is
                                   the one just written. */
                                text = if (reply.whenIso.isBlank()) "Just now"
                                else Clock.relative(reply.whenIso),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.dim
                            )
                        }
                        Text(
                            text = reply.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.text
                        )
                    }
                }
            }

            TextFieldLike(
                value = replyDraft,
                onValueChange = { replyDraft = it },
                minLines = 3,
                placeholder = "Write a reply to $email"
            )

            /* The Ideas Engine stores replies; it does not send mail. Until
               v1.17 the main button was "Send", which only saved the reply
               to the sheet — nothing reached the person — and "Open in
               mail" opened a blank "To" and skipped saving. Now the main
               action does both: saves the reply to the thread and opens a
               mail app addressed to the sender with the text in place. */
            if (replyDraft.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PillButton(
                        text = "Email reply",
                        filled = true,
                        icon = Icons.AutoMirrored.Outlined.Send,
                        onClick = {
                            val body = replyDraft.trim()
                            onSendReply(body)
                            onShareReply(email, body)
                            replyDraft = ""
                        }
                    )
                    TextAction(
                        text = "Save without emailing",
                        onClick = {
                            onSendReply(replyDraft.trim())
                            replyDraft = ""
                        }
                    )
                }
            }
        }
    }
}

/* ---------- settings ---------- */

@Composable
fun SettingsSheet(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    signedInEmail: String? = null,
    googleReady: Boolean = false,
    signingIn: Boolean = false,
    signInError: String? = null,
    onSignIn: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    val app = LocalContext.current.applicationContext
    val client = remember { AdminClient(app) }
    var url by remember { mutableStateOf(client.endpoint) }
    val c = MaterialTheme.toolshed

    SheetFrame(onDismiss = onDismiss, title = "Settings") {

        /* ---------- Google sign-in ----------
           The only way in. The button is offered only when the server
           says it will accept one — a deployment that has not set up
           Google gets an explanation instead of a dead button. */
        Eyebrow("Account")

        if (googleReady) {
            if (signedInEmail != null) {
                /* The account as a row: an initial in a tinted circle,
                   the address beside it, and sign-out as a quiet verb
                   rather than a button that competes with the address. */
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.field))
                        .background(c.surface2)
                        .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Initial(signedInEmail, size = 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Signed in",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.dim
                        )
                        Text(
                            text = signedInEmail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.text,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                    TextAction(text = "Sign out", onClick = onSignOut)
                }
            } else {
                Text(
                    text = "Your Google account is sent as a short-lived token, not stored. The server checks it against its list of allowed addresses.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim
                )
                PillButton(
                    text = if (signingIn) "Waiting for Google…" else "Sign in with Google",
                    filled = !signingIn,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onSignIn
                )
            }

            signInError?.let { message ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.field))
                        .background(c.accentSoft)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = c.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.text
                    )
                }
            }
        } else {
            Text(
                text = "This server has no Google sign-in configured. The Apps Script needs OAUTH_CLIENT_ID and an allowlist before it will let anyone in.",
                style = MaterialTheme.typography.bodySmall,
                color = c.dim
            )
        }

        SectionHeader("Ideas Engine endpoint")
        TextFieldLike(
            value = url,
            onValueChange = { url = it },
            minLines = 2,
            placeholder = "https://script.google.com/macros/s/…/exec"
        )

        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PillButton(
                text = "Save",
                filled = true,
                onClick = { onSave(url.trim()) }
            )
            TextAction(text = "Cancel", onClick = onDismiss)

            /* The build, quietly, at the end: the one thing to read out
               when someone reports a problem. */
            Spacer(Modifier.weight(1f))
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodySmall,
                color = c.dim
            )
        }
    }
}

/* ---------- palettes ---------- */

/** The eleven palettes as preview tiles, two to a row: each tile is a
    tiny picture of the app in that palette — page, a card, an accent
    button — so you choose by how it looks rather than by its name. */
@Composable
fun PaletteSheet(
    selected: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val c = MaterialTheme.toolshed
    SheetFrame(onDismiss = onDismiss, title = "Palette") {
        Text(
            text = "The same eleven as the site and the timer.",
            style = MaterialTheme.typography.bodySmall,
            color = c.dim
        )

        PALETTES.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { p ->
                    PaletteTile(
                        palette = p,
                        selected = p.id == selected,
                        onClick = { onPick(p.id) },
                        modifier = Modifier.weight(1f)
                    )
                }
                /* An odd count leaves a gap the size of a tile, so the
                   last tile doesn't stretch to the full width. */
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PaletteTile(
    palette: Palette,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.toolshed
    val shape = RoundedCornerShape(Radius.field)
    val name = palette.name.substringBefore(" (")
    val hint = palette.name.substringAfter("(", "").removeSuffix(")")

    Column(
        modifier = modifier
            .clip(shape)
            .background(c.surface)
            .border(if (selected) 2.dp else 1.dp, if (selected) c.accent else c.border, shape)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        /* The preview: the palette's page, with a card on it holding a
           line of "text" and an accent pill. */
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.bg)
                .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.7f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(palette.text)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(9.dp)
                            .clip(RoundedCornerShape(Radius.pill))
                            .background(palette.accent)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(Radius.pill))
                            .background(palette.dim)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(start = 2.dp)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) c.accent else c.text,
                    maxLines = 1
                )
                if (hint.isNotBlank()) {
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = MaterialTheme.typography.labelSmall.fontSize,
                        color = c.dim,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(c.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.Check,
                        contentDescription = "Selected",
                        tint = c.accentText,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
