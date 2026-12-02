package com.learningtoolshed.admin

import android.Manifest
import android.app.DownloadManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    /* Android 13+ needs a runtime grant for the one notification that
       matters: "an idea just landed". If refused, the app still works —
       the inbox is the point, the ping is a convenience. */
    private val askForNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        /* Start the periodic background sync (idempotent) and request
           a one-shot sync now, so the inbox is fresh the moment the
           app opens. */
        SyncScheduler.schedulePeriodic(this)
        SyncScheduler.requestNow(this)

        val vm = InboxViewModel(application)

        /* Edge to edge: the app draws behind the status and navigation
           bars, and Compose pads its own top bar and tab bar. Before
           this, the theme painted the status bar the calm palette's white
           whatever palette was picked — a white strip with dark icons
           over the top of the dark and midnight palettes. */
        applySystemBars(vm.paletteId)

        setContent {
            val state by vm.state.collectAsStateWithLifecycle()

            /* The palette is app-local, so it survives rotation but is
               read straight from the ViewModel to keep one source. */
            var palette by remember { mutableStateOf(vm.paletteId) }

            /* Light or dark bar icons follow the palette, not the phone's
               dark-mode setting: it's the palette that's behind them. */
            LaunchedEffect(palette) { applySystemBars(palette) }

            /* Update check: on launch, and again whenever the refresh
               button is pressed. A release published while the app is
               open should be findable without force-quitting it. */
            var update by remember { mutableStateOf<UpdateInfo?>(null) }
            var lastUpdateCheck by remember { mutableStateOf(0L) }
            val scope = rememberCoroutineScope()

            suspend fun fetchUpdate(): UpdateInfo? = withContext(Dispatchers.IO) {
                UpdateChecker.check(BuildConfig.VERSION_CODE)
            }

            /* Refresh: the inbox, and a look for a newer build. Throttled,
               because the GitHub releases API is unauthenticated and
               allows 60 requests an hour per address — a run of
               refreshes would otherwise spend them all. */
            fun refresh() {
                vm.refresh()
                scope.launch {
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastUpdateCheck < UPDATE_CHECK_GAP_MS) return@launch
                    lastUpdateCheck = now
                    val info = fetchUpdate()
                    if (info != null) update = info
                }
            }

            /* A download is in flight. The banner's button clears itself
               when this is set, and a small card says what's happening. */
            var downloading by remember { mutableStateOf(false) }
            var downloadFailed by remember { mutableStateOf<String?>(null) }

            /* Android 10+ won't let a background app launch the
               installer, so installing waits until we're in front.
               Nothing is lost by waiting: the download carries on, and
               the status is still there when we resume. */
            var resumed by remember { mutableStateOf(false) }
            DisposableEffect(Unit) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> resumed = true
                        Lifecycle.Event.ON_PAUSE,
                        Lifecycle.Event.ON_STOP -> resumed = false
                        else -> Unit
                    }
                }
                this@MainActivity.lifecycle.addObserver(observer)
                onDispose { this@MainActivity.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(Unit) {
                /* Stamp before the call, so a refresh that lands while
                   this one is in flight doesn't start a second. */
                lastUpdateCheck = SystemClock.elapsedRealtime()
                val info = fetchUpdate()

                /* A download that finished while the app wasn't running
                   leaves an APK on disk. If an update is still on offer,
                   install it now rather than making the user find it; if
                   not, the file is a leftover from an install that
                   already happened and can go. */
                val apk = UpdateDownloader.apkFile(this@MainActivity)
                if (apk.exists()) {
                    /* Only a complete APK that is newer than this build
                       goes to the installer. A half-finished download
                       (the app was closed mid-way) or one that's already
                       been installed is deleted instead. */
                    val usable = withContext(Dispatchers.IO) {
                        UpdateInstaller.isUsableUpdate(this@MainActivity, apk)
                    }
                    if (info != null && usable) {
                        UpdateInstaller.install(this@MainActivity, apk)
                    } else {
                        apk.delete()
                    }
                }

                if (info != null) update = info
            }

            /* Watch the download. Polling rather than waiting for a
               broadcast: the broadcast needs an exported receiver on
               Android 13+, which is exactly the sort of thing that
               silently stops arriving. */
            LaunchedEffect(downloading, resumed) {
                if (!downloading) return@LaunchedEffect
                /* No point asking while we're in the background — but no
                   harm either, since we check again on resume. */
                while (downloading && resumed) {
                    /* One of DownloadManager.STATUS_*: 1 pending, 2
                       running, 8 successful, 16 failed. */
                    when (UpdateDownloader.statusOf(this@MainActivity)) {
                        DownloadManager.STATUS_SUCCESSFUL -> {
                            /* The APK is on disk and we're in the
                               foreground: open the installer now — once
                               it has been checked to be a whole, newer
                               copy of this app.

                               The check comes before `downloading = false`
                               on purpose: that flag is this effect's key,
                               so flipping it first would cancel the effect
                               at the check's suspension point and the
                               installer would never open. */
                            val apk = UpdateDownloader.apkFile(this@MainActivity)
                            val usable = withContext(Dispatchers.IO) {
                                UpdateInstaller.isUsableUpdate(this@MainActivity, apk)
                            }
                            downloading = false
                            UpdateDownloader.clear()
                            if (usable) {
                                UpdateInstaller.install(this@MainActivity, apk)
                            } else {
                                apk.delete()
                                downloadFailed =
                                    "The file that came down isn't a newer Toolshed Admin. Try again from the releases page."
                            }
                        }

                        DownloadManager.STATUS_FAILED -> {
                            downloading = false
                            downloadFailed =
                                UpdateDownloader.failureReason(this@MainActivity)
                        }

                        else -> delay(1000)
                    }
                }
            }

            /* ---------- Google sign-in ----------

               The credential picker is a piece of Google's UI, and it
               has to be launched from an Activity — so the button is
               here even though the button itself is drawn in Settings.
               The ViewModel keeps the token and does the asking. */
            fun signIn() {
                scope.launch {
                    val cfg = withContext(Dispatchers.IO) { vm.authConfigNow() }
                    if (cfg == null || cfg.clientId.isBlank()) {
                        vm.onSignInFailed(
                            "Couldn't ask the server how to sign in. " +
                                "Check the connection and try again."
                        )
                        return@launch
                    }
                    if (!cfg.google) {
                        vm.onSignInFailed("This server has no Google sign-in set up.")
                        return@launch
                    }
                    vm.markSigningIn()
                    GoogleAuth.signIn(
                        this@MainActivity,
                        cfg.clientId,
                        scope,
                        onResult = { result ->
                            when (result) {
                                is GoogleAuth.Result.SignedIn -> vm.onSignedIn(result.idToken)
                                is GoogleAuth.Result.Failed -> vm.onSignInFailed(result.message)
                                GoogleAuth.Result.Cancelled -> vm.onSignInCancelled()
                            }
                        }
                    )
                }
            }

            /* On launch: ask the server how it wants to be signed in
               to, and if a Google session is already known, use it
               without showing anything. A failure here is ordinary —
               a fresh install has no granted account yet — so it is
               swallowed and the Settings button is left to do the
               work. */
            LaunchedEffect(Unit) {
                /* One call: it both fills in what Settings shows and
                   tells us whether a silent attempt can work. */
                val cfg = vm.loadAuth()
                if (vm.hasStoredSession()) return@LaunchedEffect
                if (cfg == null || !cfg.google || cfg.clientId.isBlank()) return@LaunchedEffect
                GoogleAuth.trySilent(this@MainActivity, cfg.clientId, scope) { result ->
                    if (result is GoogleAuth.Result.SignedIn) vm.onSignedIn(result.idToken)
                }
            }

            ToolshedTheme(paletteId = palette) {
                ToolshedAppRoot(
                    state = state,
                    paletteId = palette,
                    onPaletteChange = { vm.setPalette(it); palette = it },
                    onQueryChange = vm::setQuery,
                    onToggleUnread = vm::toggleUnread,
                    onToggleType = vm::toggleType,
                    onClearFilters = vm::clearFilters,
                    onRefresh = { refresh() },
                    onMarkRead = vm::markRead,
                    onMarkAllRead = vm::markAllRead,
                    onSetStatus = vm::setStatus,
                    onSaveNote = vm::saveNote,
                    onLoadReplies = vm::loadReplies,
                    onSendReply = { id, body -> vm.addReply(id, body) },
                    onShareReply = { body -> shareReply(body) },
                    onSaveConnection = vm::saveConnection,
                    onSignIn = { signIn() },
                    onSignOut = { vm.signOut() },
                    onDismissMessage = vm::dismissMessage,
                    onLoadUsage = vm::loadUsage,
                    onLoadManifest = vm::loadManifest,
                    /* The update cards are part of the layout, above the
                       tabs, so they can't cover them. */
                    banner = {
                        Column(
                            modifier = Modifier.padding(
                                start = Space.gutter, end = Space.gutter, top = 8.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (downloading) {
                                DownloadProgressCard(
                                    onCancel = {
                                        downloading = false
                                        UpdateDownloader.clear()
                                    }
                                )
                            } else {
                                update?.let { info ->
                                    UpdateBanner(
                                        versionName = info.versionName,
                                        onDismiss = { update = null },
                                        onDownload = {
                                            downloadFailed = null
                                            downloading = UpdateDownloader.download(
                                                this@MainActivity, info.downloadUrl
                                            ) > 0L
                                            if (!downloading) {
                                                downloadFailed = "The download didn't start."
                                            }
                                        }
                                    )
                                }
                            }

                            /* A failed download says why, next to the
                               card that will retry it. */
                            downloadFailed?.let { reason ->
                                UpdateFailedCard(
                                    reason = reason,
                                    onDismiss = { downloadFailed = null }
                                )
                            }
                        }
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        /* Coming back to the app: sync if it's been a little while.
           The periodic job covers the long gaps; this covers "I was
           in another app for 30 seconds and something may have
           arrived." */
        SyncScheduler.requestNow(this)
    }

    /** Transparent bars, with icons that read against the palette. */
    private fun applySystemBars(paletteId: String) {
        val transparent = android.graphics.Color.TRANSPARENT
        val style = if (isDark(paletteById(paletteId).bg)) {
            SystemBarStyle.dark(transparent)
        } else {
            SystemBarStyle.light(transparent, transparent)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    /** Open the admin's mail app with a pre-filled reply. The reply
        is saved in the thread first (by the ViewModel); this just
        hands the text to the mail client. */
    private fun shareReply(body: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "message/rfc822"
            putExtra(Intent.EXTRA_SUBJECT, "Re: The Learning Toolshed — your idea")
            putExtra(Intent.EXTRA_TEXT, body)
        }
        startActivity(Intent.createChooser(send, "Send reply"))
    }

    private companion object {
        /* The GitHub releases API allows 60 unauthenticated requests an
           hour per address. One check per launch is nothing; one per
           refresh could be. */
        const val UPDATE_CHECK_GAP_MS = 60_000L
    }
}