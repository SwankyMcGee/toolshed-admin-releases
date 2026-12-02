package com.learningtoolshed.admin

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.InsertChart
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/* ============================================================
   The shell.

   Three zones:
     - a slim top bar on the page itself: the logo, and the three
       round buttons (refresh, palette, settings)
     - the current tab, which opens with its own large title
     - a floating tab bar at the bottom: Inbox / Overview / Usage

   The tabs live at the bottom because that's where a thumb rests on
   a phone, and it leaves the full width at the top for the title.
   The bar floats — inset from the edges, rounded, lifted — so it
   reads as a control over the content rather than a strip of chrome.

   The app draws edge to edge (MainActivity), so the top bar pads for
   the status bar and the tab bar for the navigation bar.
   ============================================================ */

private enum class Dialog { None, Settings, Palette }

private enum class Tab(val label: String) {
    Inbox("Inbox"),
    Overview("Overview"),
    Usage("Usage")
}

@Composable
fun ToolshedAppRoot(
    state: InboxState,
    paletteId: String,
    onPaletteChange: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onToggleUnread: () -> Unit,
    onToggleType: (String) -> Unit,
    onClearFilters: () -> Unit,
    onRefresh: () -> Unit,
    onMarkRead: (Int) -> Unit,
    onMarkAllRead: () -> Unit,
    onSetStatus: (Int, String) -> Unit,
    onSaveNote: (Int, String) -> Unit,
    onLoadReplies: (Int) -> Unit,
    onSendReply: (Int, String) -> Unit,
    onShareReply: (String) -> Unit,
    onSaveConnection: (String) -> Unit,
    /* Google sign-in. The button lives in Settings; the work needs an
       Activity, so MainActivity owns it and this only carries the call. */
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onDismissMessage: () -> Unit,
    onLoadUsage: () -> Unit,
    onLoadManifest: () -> Unit,
    /* Drawn above the tab bar, in the layout rather than floating over
       it, so it can never cover the tabs. */
    banner: (@Composable () -> Unit)? = null
) {
    var dialog by remember { mutableStateOf(Dialog.None) }
    var openIdea by remember { mutableStateOf<Idea?>(null) }
    var tab by remember { mutableStateOf(Tab.Inbox) }

    /* When an idea is opened, load its replies once. */
    LaunchedEffect(openIdea?.id) {
        openIdea?.id?.let(onLoadReplies)
    }

    /* The site registry, once: bundled copy immediately, backend answer
       when it arrives. Everything downstream reads state.manifest. */
    LaunchedEffect(Unit) { onLoadManifest() }

    /* Usage rows are fetched the first time the tab is opened, then
       only when the user asks — visits accumulate slowly. */
    var usageLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(tab) {
        if (tab == Tab.Usage && !usageLoaded) {
            usageLoaded = true
            onLoadUsage()
        }
    }

    /* The tabs the manifest allows. A flag off means the screen isn't
       offered at all, rather than opening onto an empty panel. */
    val tabs = Tab.values().filter { candidate ->
        when (candidate) {
            Tab.Usage -> state.showUsage
            Tab.Overview -> state.showAnalytics
            Tab.Inbox -> true
        }
    }

    /* If the tab we're on has been switched off from the backend, fall
       back to the inbox rather than showing nothing. */
    LaunchedEffect(tabs, tab) {
        if (tab !in tabs) tab = Tab.Inbox
    }

    Column(modifier = Modifier.fillMaxSize()) {

        TopBar(
            syncing = state.load == LoadState.Loading,
            onRefresh = onRefresh,
            onSettings = { dialog = Dialog.Settings },
            onPalette = { dialog = Dialog.Palette }
        )

        Box(modifier = Modifier.weight(1f)) {
            /* Tabs cross-fade. The three screens are different shapes,
               and a hard cut between them reads as a glitch; a short
               fade keeps the chrome still and says "same app, other
               view". */
            Crossfade(
                targetState = tab,
                animationSpec = tween(durationMillis = 180),
                modifier = Modifier.fillMaxSize(),
                label = "tab"
            ) { current ->
                when (current) {
                    Tab.Inbox -> InboxScreen(
                        state = state,
                        onQueryChange = onQueryChange,
                        onToggleUnread = onToggleUnread,
                        onToggleType = onToggleType,
                        onClearFilters = onClearFilters,
                        onMarkAllRead = onMarkAllRead,
                        onRefresh = onRefresh,
                        onOpenIdea = { idea ->
                            openIdea = idea
                            if (!idea.read) onMarkRead(idea.id)
                        },
                        onOpenSettings = { dialog = Dialog.Settings }
                    )

                    Tab.Overview -> AnalyticsScreen(
                        ideas = state.ideas,
                        manifest = state.manifest,
                        onRefresh = onRefresh
                    )

                    Tab.Usage -> UsageScreen(
                        state = state,
                        onRefresh = onLoadUsage
                    )
                }
            }

            /* A failure message floats above the list, not in it, so
               it never pushes the content down the page. */
            state.message?.let { msg ->
                MessageBar(
                    text = msg,
                    onDismiss = onDismissMessage,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = Space.gutter, vertical = 12.dp)
                )
            }
        }

        banner?.invoke()

        BottomTabs(
            tabs = tabs,
            selected = tab,
            unread = state.unreadCount,
            onSelect = { tab = it }
        )
    }

    openIdea?.let { idea ->
        IdeaSheet(
            idea = idea,
            replies = state.replies,
            loadingReplies = state.loadingReplies,
            onClose = { openIdea = null },
            onSetStatus = { s -> onSetStatus(idea.id, s); openIdea = idea.copy(status = s) },
            /* Carry the saved note into the open copy too, so the sheet
               knows it's saved and takes the Save button away. */
            onSaveNote = { n -> onSaveNote(idea.id, n); openIdea = idea.copy(note = n) },
            onSendReply = { body -> onSendReply(idea.id, body) },
            onShareReply = { body -> onShareReply(body) },
            showReplies = state.showReplies
        )
    }

    when (dialog) {
        Dialog.Settings -> SettingsSheet(
            onDismiss = { dialog = Dialog.None },
            onSave = { url -> onSaveConnection(url); dialog = Dialog.None },
            signedInEmail = state.signedInEmail,
            googleReady = state.authGoogle,
            signingIn = state.signingIn,
            signInError = state.signInError,
            onSignIn = onSignIn,
            onSignOut = onSignOut
        )

        Dialog.Palette -> PaletteSheet(
            selected = paletteId,
            onPick = { onPaletteChange(it); dialog = Dialog.None },
            onDismiss = { dialog = Dialog.None }
        )

        Dialog.None -> Unit
    }
}

/* ---------- the inbox ---------- */

@Composable
private fun InboxScreen(
    state: InboxState,
    onQueryChange: (String) -> Unit,
    onToggleUnread: () -> Unit,
    onToggleType: (String) -> Unit,
    onClearFilters: () -> Unit,
    onMarkAllRead: () -> Unit,
    onRefresh: () -> Unit,
    onOpenIdea: (Idea) -> Unit,
    onOpenSettings: () -> Unit
) {
    /* Filtering the inbox is the one piece of real work a screen does:
       it lowercases every searchable field of every idea. Doing that on
       each recomposition — every keystroke, every mark-read — is how a
       list that takes a millisecond starts to feel slow. Keyed on the
       two things the result depends on, so it runs when the data or the
       filters change and not otherwise. */
    val visible = remember(state.ideas, state.filters) { state.visible }

    WideContainer {
        Column(modifier = Modifier.fillMaxSize()) {
            InboxHeader(
                state = state,
                shown = visible.size,
                onQueryChange = onQueryChange,
                onToggleUnread = onToggleUnread,
                onToggleType = onToggleType,
                onClearFilters = onClearFilters,
                onMarkAllRead = onMarkAllRead
            )

            /* The backend has asked for a newer build. Say so once, at
               the top, rather than letting an old app misread a newer
               shape. */
            if (state.tooOld) {
                Box(modifier = Modifier.padding(horizontal = Space.gutter, vertical = 6.dp)) {
                    Card(primary = true) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(
                                Icons.Outlined.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.toolshed.accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "This build is out of date",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.toolshed.text
                                )
                                Text(
                                    text = "The Ideas Engine now needs a newer version of this app. Update from the releases page; everything you see here is the older format.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.toolshed.dim
                                )
                            }
                        }
                    }
                }
            }

            when {
                state.load == LoadState.NotConfigured ->
                    CenteredMessage(
                        title = "Not connected yet",
                        body = "Add the Ideas Engine URL and sign in with Google to start reading ideas.",
                        action = "Open settings",
                        onAction = onOpenSettings,
                        showLogo = true
                    )

                state.ideas.isEmpty() && state.load == LoadState.Loading ->
                    CenteredMessage(
                        title = "Looking…",
                        body = "Reading the Ideas Engine sheet.",
                        showLogo = true,
                        logoLoading = true
                    )

                state.ideas.isEmpty() && state.load == LoadState.Failed ->
                    CenteredMessage(
                        title = "Couldn't read the ideas",
                        body = state.message ?: "Check the connection and try again.",
                        action = "Try again",
                        onAction = onRefresh,
                        showLogo = true
                    )

                state.ideas.isEmpty() ->
                    CenteredMessage(
                        title = "Nothing in the shed yet",
                        body = "Ideas from the site land here the moment someone sends one.",
                        showLogo = true
                    )

                visible.isEmpty() ->
                    CenteredMessage(
                        title = "No ideas match",
                        body = "Try clearing the filters, or search for something else.",
                        action = "Clear filters",
                        onAction = onClearFilters
                    )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = Space.gutter, end = Space.gutter, top = 4.dp, bottom = 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(Space.stack)
                ) {
                    items(visible, key = { it.id }) { idea ->
                        IdeaCard(idea = idea, onClick = { onOpenIdea(idea) })
                    }
                }
            }
        }
    }
}

/* ---------- top bar ---------- */

@Composable
private fun TopBar(
    syncing: Boolean,
    onRefresh: () -> Unit,
    onSettings: () -> Unit,
    onPalette: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = Space.gutter, end = 10.dp, top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        /* The site's logo, not a text title — the logo carries the
           words. The tab's own large title says where you are. */
        BrandMarkH(height = 30.dp)
        Spacer(Modifier.weight(1f))

        /* While a sync is running the refresh icon itself becomes the
           logo, turning — the same mark, doing the work. */
        HeaderIconButton(label = "Refresh", onClick = onRefresh) {
            if (syncing) BrandSpinner() else IconRefresh()
        }
        HeaderIconButton(label = "Palette", onClick = onPalette) { IconPalette() }
        HeaderIconButton(label = "Settings", onClick = onSettings) { IconGear() }
    }
}

/* ---------- inbox header: title, search, filters ---------- */

@Composable
private fun InboxHeader(
    state: InboxState,
    shown: Int,
    onQueryChange: (String) -> Unit,
    onToggleUnread: () -> Unit,
    onToggleType: (String) -> Unit,
    onClearFilters: () -> Unit,
    onMarkAllRead: () -> Unit
) {
    val filters = state.filters
    val total = state.ideas.size
    val unread = state.unreadCount
    val filtering = filters.query.isNotEmpty() ||
        filters.onlyUnread || filters.onlyTool || filters.onlyFeature

    /* One line under the title says everything the old count row and
       "Synced …" line did: how many, how many shown, how fresh. */
    val count = when {
        total == 0 -> null
        shown == total -> if (unread > 0) "$total ideas · $unread unread" else "$total ideas"
        else -> "$shown of $total"
    }
    val synced = if (state.lastSyncAt == 0L) "not synced yet"
    else "synced " + Clock.format(state.lastSyncAt)
    val subtitle = listOfNotNull(count, synced).joinToString(" · ")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Space.gutter, end = Space.gutter, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader(
            title = "Inbox",
            subtitle = subtitle,
            trailing = {
                /* "All read" sits with the count it clears, and only
                   while there is something to clear. */
                if (unread > 0) TextAction(text = "All read", onClick = onMarkAllRead)
            }
        )

        SearchField(query = filters.query, onQueryChange = onQueryChange)

        /* One scrolling row, not a wrapping block: the filters stay a
           single line on any width, and "Clear" joins the end of it
           only while something is filtered. */
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                text = if (unread > 0) "Unread · $unread" else "Unread",
                selected = filters.onlyUnread,
                icon = Icons.Outlined.MarkEmailUnread,
                onClick = onToggleUnread
            )
            FilterChip(
                text = "Tools",
                selected = filters.onlyTool,
                icon = Icons.Outlined.Construction,
                onClick = { onToggleType("tool") }
            )
            FilterChip(
                text = "Features",
                selected = filters.onlyFeature,
                icon = Icons.Outlined.Lightbulb,
                onClick = { onToggleType("feature") }
            )
            if (filtering) {
                FilterChip(
                    text = "Clear",
                    selected = false,
                    icon = Icons.Outlined.FilterAltOff,
                    onClick = onClearFilters
                )
            }
        }
    }
}

/* ---------- bottom navigation ---------- */

/** A floating pill of tabs. Each tab is icon over label; the current
    one sits in a tinted pill of its own. */
@Composable
private fun BottomTabs(
    tabs: List<Tab>,
    selected: Tab,
    unread: Int,
    onSelect: (Tab) -> Unit
) {
    val c = MaterialTheme.toolshed
    val shape = RoundedCornerShape(Radius.pill)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = Space.gutter, end = Space.gutter, top = 8.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                /* Shadow before clip, or the clip cuts it off. */
                .shadow(elevation = if (c.dark) 0.dp else 10.dp, shape = shape)
                .clip(shape)
                .background(c.surface)
                .border(1.dp, c.border, shape)
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEach { tab ->
                val on = tab == selected
                val bg by animateColorAsState(
                    if (on) c.accentSoft else c.surface, tween(180), label = "tabBg"
                )
                val fg by animateColorAsState(
                    if (on) c.accent else c.dim, tween(180), label = "tabFg"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(bg)
                        .selectable(
                            selected = on,
                            onClick = { onSelect(tab) },
                            role = Role.Tab
                        )
                        .heightIn(min = 54.dp)
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    /* A count on Inbox rather than a dot: a dot says
                       "something", a number says how much, and the
                       point of the inbox is the size of the pile. */
                    val badge = if (tab == Tab.Inbox) unread else 0
                    Box {
                        Icon(
                            imageVector = tab.icon(),
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(22.dp)
                        )
                        if (badge > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 12.dp, y = (-6).dp)
                                    .heightIn(min = 16.dp)
                                    .clip(RoundedCornerShape(Radius.pill))
                                    .background(c.accent)
                                    .border(1.5.dp, c.surface, RoundedCornerShape(Radius.pill))
                                    .padding(horizontal = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (badge > 99) "99+" else badge.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.accentText
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = MaterialTheme.typography.labelSmall.fontSize,
                        color = fg
                    )
                }
            }
        }
    }
}

private fun Tab.icon(): ImageVector = when (this) {
    Tab.Inbox -> Icons.Outlined.Inbox
    Tab.Overview -> Icons.Outlined.Insights
    Tab.Usage -> Icons.Outlined.InsertChart
}

/* ---------- one idea ---------- */

@Composable
private fun IdeaCard(idea: Idea, onClick: () -> Unit) {
    val c = MaterialTheme.toolshed
    Card(onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            /* Meta line: unread dot, type, tool … time. The tool name
               shrinks first, so a long one never pushes the time off. */
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                /* Unread is a dot plus a heavier headline. A dot divides
                   the list into seen and not-yet without tinting whole
                   cards — a column of coloured cards stops meaning
                   anything by the fourth one. */
                if (!idea.read) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(c.accent)
                    )
                }
                MetaChip(
                    text = if (idea.isFeature) "Feature" else "Tool",
                    accent = !idea.read,
                    icon = if (idea.isFeature) Icons.Outlined.Lightbulb
                    else Icons.Outlined.Construction
                )
                if (idea.isFeature && idea.tool.isNotBlank()) {
                    Text(
                        text = idea.tool,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.dim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = Clock.relative(idea.whenIso),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim,
                    maxLines = 1
                )
            }

            Text(
                text = idea.idea,
                /* The idea is the headline of its own card, so an
                   unread one is set as one. */
                style = if (idea.read) MaterialTheme.typography.bodyMedium
                else MaterialTheme.typography.titleSmall,
                color = c.text,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )

            /* Footer: who sent it, and where it's got to. */
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (idea.name.isNotBlank()) {
                    Initial(idea.name)
                    Text(
                        text = idea.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.dim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Spacer(Modifier.weight(1f))
                MetaChip(
                    text = idea.status.replaceFirstChar { it.uppercase() },
                    icon = STATUS_ICONS[idea.status]
                )
            }
        }
    }
}

/** A name's first letter in a small tinted circle — a face for the
    sender without asking anyone for a photo. */
@Composable
internal fun Initial(name: String, size: Dp = 22.dp) {
    val c = MaterialTheme.toolshed
    val letter = name.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar() ?: '?'
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(c.accentSoft),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter.toString(),
            style = MaterialTheme.typography.labelSmall,
            fontSize = (size.value * 0.48f).sp,
            color = c.accent
        )
    }
}

/* ---------- messages ---------- */

/** An empty or waiting state: centred, no box around it. The logo
    leads on the states about the app itself (not connected, waiting,
    failed); "No ideas match" is about the filter, so it stays text. */
@Composable
private fun CenteredMessage(
    title: String,
    body: String,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    showLogo: Boolean = false,
    logoLoading: Boolean = false
) {
    val c = MaterialTheme.toolshed
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (showLogo) {
                BrandMarkH(
                    height = if (logoLoading) 64.dp else 52.dp,
                    loading = logoLoading
                )
                Spacer(Modifier.height(4.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = c.text,
                textAlign = TextAlign.Center
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = c.dim,
                textAlign = TextAlign.Center
            )
            if (action != null && onAction != null) {
                Spacer(Modifier.height(6.dp))
                PillButton(text = action, filled = true, onClick = onAction)
            }
        }
    }
}

/** A notice that floats over the list, in the inverse of the page —
    text color as the fill — so it stands apart from every card under
    it on any palette. */
@Composable
private fun MessageBar(
    text: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.toolshed
    val shape = RoundedCornerShape(Radius.field)
    Row(
        modifier = modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            /* Shadow first: drawn after the clip, as before v2, it was
               clipped away and never showed. */
            .shadow(8.dp, shape)
            .clip(shape)
            .background(c.text)
            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = c.bg,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = c.bg,
            modifier = Modifier.weight(1f)
        )
        /* A close, not a button: the bar is a notice, and "Dismiss" made
           it look like something that needed confirming. */
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Close,
                contentDescription = "Dismiss",
                tint = c.bg,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
