package com.learningtoolshed.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

/* ============================================================
   The update cards.

   Two states of the same story:

   - UpdateBanner: a newer release exists. One tap starts the download.
   - DownloadProgressCard: the download is running. No tap needed — the
     installer opens itself when the bytes land.
   - UpdateFailedCard: it didn't, and says why.

   The download is not auto-started, because an app quietly pulling an
   APK over someone's mobile data is worse than one tap. Everything
   after that tap is automatic: no browser, no file manager, no digging
   the APK out of Downloads.

   What the user still sees at the end is Android's own install prompt,
   with its Install button. That one is not ours to remove: Android
   requires the user to approve an install that didn't come from Play,
   and the package installer enforces it no matter how the app asks.
   Play Protect may scan it too, for the same reason.
   ============================================================ */

/** A card the update cards share: accent wash, an icon in a soft
    circle, a title and a line, and room for actions under them. */
@Composable
private fun UpdateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    extra: (@Composable () -> Unit)? = null
) {
    val c = MaterialTheme.toolshed
    Card(modifier = modifier, primary = primary, contentPadding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (primary) c.surface else c.accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = c.text
                    )
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.dim
                    )
                }
            }
            extra?.invoke()
        }
    }
}

/** The download is running. The bar is indeterminate: DownloadManager
    is only asked whether it has finished, not how far it has got, so a
    bar drawn full (as before v2) claimed a progress nobody measured. */
@Composable
fun DownloadProgressCard(
    onCancel: () -> Unit
) {
    val c = MaterialTheme.toolshed
    UpdateCard(
        icon = Icons.Outlined.Download,
        title = "Downloading the update…",
        body = "The installer opens on its own when it finishes."
    ) {
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(Radius.pill)),
            color = c.accent,
            trackColor = c.surface
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.weight(1f))
            TextAction(text = "Cancel", onClick = onCancel)
        }
    }
}

@Composable
fun UpdateFailedCard(
    reason: String,
    onDismiss: () -> Unit
) {
    UpdateCard(
        icon = Icons.Outlined.ErrorOutline,
        title = "The update didn't download",
        body = reason,
        primary = false
    ) {
        PillButton(text = "Dismiss", onClick = onDismiss)
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun UpdateBanner(
    versionName: String,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    UpdateCard(
        icon = Icons.Outlined.SystemUpdate,
        title = "Update available — v$versionName",
        body = "One tap downloads it; Android asks you to confirm the install.",
        modifier = modifier
    ) {
        /* The two actions sit on their own line and wrap when the
           screen is narrow. Beside the message they needed ~220dp,
           which a phone in portrait doesn't have. */
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PillButton(
                text = "Download",
                filled = true,
                icon = Icons.Outlined.Download,
                onClick = onDownload
            )
            TextAction(text = "Not now", onClick = onDismiss)
        }
    }
}
