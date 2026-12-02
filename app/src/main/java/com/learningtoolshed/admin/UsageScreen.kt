package com.learningtoolshed.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/* ============================================================
   The Usage tab.

   Answers "what is actually being used": page views and time
   spent, rolled up per tool and per resource page.

   The rollup happens on the backend (action=usage) because that's
   the only version of this that stays fast as the site grows: the
   app asks for thirty numbers, not thirty thousand rows. When the
   backend is older than API 4 it falls back to reading raw rows and
   doing the sums here, which is what v1.6 did.

   Sorted by views, biggest first, everywhere. That is the order
   the question is asked in: "what's most used?" The daily chart
   stays chronological, because a trend only reads left-to-right.

   The "not in the registry" section at the bottom is deliberate:
   those are pages someone visited that the manifest doesn't know
   about. It's a to-do list, not an error.
   ============================================================ */

@Composable
fun UsageScreen(
    state: InboxState,
    onRefresh: () -> Unit
) {
    val c = MaterialTheme.toolshed
    val usage = state.usage

    WideContainer {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = Space.gutter, end = Space.gutter, top = 8.dp, bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(Space.stack)
        ) {
            item {
                ScreenHeader(
                    title = "Usage",
                    subtitle = "Page views and time spent, from the site's own tracking.",
                    trailing = {
                        if (state.loadingUsage) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp,
                                    color = c.accent,
                                    trackColor = c.surface2
                                )
                            }
                        } else {
                            HeaderIconButton(label = "Refresh", onClick = onRefresh) { IconRefresh() }
                        }
                    }
                )
            }

            /* ---------- nothing yet / error ---------- */

            if (state.loadingUsage && usage.views == 0) {
                item {
                    Card {
                        Text(
                            text = "Reading the usage sheet…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.dim
                        )
                    }
                }
            }

            if (!state.loadingUsage && usage.views == 0) {
                item {
                    ChartCard(
                        title = state.usageError ?: "No visits recorded yet",
                        subtitle = "Usage appears here once the site's tracking has recorded a visit. Open a page on the site and come back.",
                        primary = true
                    ) {}
                }
            }

            if (usage.views > 0) {
                /* ---------- headline numbers ---------- */

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.stack)) {
                        StatCard(
                            label = "Page views",
                            value = usage.views.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            label = "Time spent",
                            value = formatDuration(usage.seconds),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                /* ---------- daily views ---------- */

                item {
                    ChartCard(
                        title = "Views per day",
                        subtitle = "Last 30 days" + dateRange(usage)
                    ) {
                        BarChart(
                            data = usage.perDay,
                            barColor = c.accent,
                            labelColor = c.dim,
                            trackColor = c.surface2
                        )
                    }
                }

                /* ---------- tools ---------- */

                if (usage.byTool.isNotEmpty()) {
                    item {
                        ChartCard(
                            title = "By tool",
                            subtitle = "Every page belonging to each tool, summed."
                        ) {
                            UsageBars(
                                stats = usage.byTool,
                                textColor = c.text,
                                trackColor = c.surface2,
                                barColor = c.accent
                            )
                        }
                    }
                }

                /* ---------- resources ---------- */

                val withViews = usage.byResource.filter { it.views > 0 }
                if (withViews.isNotEmpty()) {
                    item {
                        ChartCard(
                            title = "Resource pages",
                            subtitle = "Staff guides, most-read first. Average time is per view."
                        ) {
                            ResourceRows(
                                stats = withViews,
                                textColor = c.text,
                                dimColor = c.dim
                            )
                        }
                    }
                }

                /* ---------- top pages ---------- */

                item {
                    ChartCard(title = "Most-used pages") {
                        UsageBars(
                            stats = usage.topPages,
                            textColor = c.text,
                            trackColor = c.surface2,
                            barColor = c.accent
                        )
                    }
                }

                /* ---------- pages the registry doesn't know ----------
                   Deliberately visible: each row is a page to add to
                   site-manifest.json. Silently dropping these was the
                   old behaviour, and it hid exactly the pages worth
                   hearing about. */

                if (usage.unmapped.isNotEmpty()) {
                    item {
                        ChartCard(
                            title = "Not in the registry",
                            subtitle = "These paths were visited but aren't in site-manifest.json, so they can't be grouped under a tool. Add them there and they'll file themselves.",
                            primary = true
                        ) {
                            UsageBars(
                                stats = usage.unmapped,
                                textColor = c.text,
                                trackColor = c.surface,
                                barColor = c.accent
                            )
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Time is capped at an hour per visit, so a tab left open overnight counts as an hour, not a day.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.dim
                        )
                        Text(
                            text = usage.sourceLabel + " · registry updated " +
                                (state.manifest.updated.ifBlank { "unknown" }),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.dim
                        )
                    }
                }
            }
        }
    }
}

/** Horizontal bars: label, a pill that is a true fraction of its
    track, and the count. */
@Composable
private fun UsageBars(
    stats: List<UsageStat>,
    textColor: androidx.compose.ui.graphics.Color,
    trackColor: androidx.compose.ui.graphics.Color,
    barColor: androidx.compose.ui.graphics.Color
) {
    val max = stats.maxOfOrNull { it.views }?.coerceAtLeast(1) ?: 1
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        stats.forEach { stat ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stat.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor,
                    modifier = Modifier.width(104.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(trackColor)
                ) {
                    if (stat.views > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(stat.views.toFloat() / max)
                                .height(10.dp)
                                .clip(RoundedCornerShape(Radius.pill))
                                .background(barColor)
                        )
                    }
                }
                Text(
                    text = stat.views.toString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(36.dp)
                )
            }
        }
    }
}

/** Resource pages: one row each, the title on the left, views and
    average time stacked on the right. */
@Composable
private fun ResourceRows(
    stats: List<UsageStat>,
    textColor: androidx.compose.ui.graphics.Color,
    dimColor: androidx.compose.ui.graphics.Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        stats.forEach { stat ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.toolshed.surface2)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stat.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor,
                    modifier = Modifier.weight(1f)
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatDuration(stat.averageSeconds) + " avg",
                        style = MaterialTheme.typography.bodySmall,
                        color = textColor,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${stat.views} views",
                        style = MaterialTheme.typography.bodySmall,
                        color = dimColor
                    )
                }
            }
        }
    }
}

private fun dateRange(usage: Usage): String {
    if (usage.firstDay.isBlank() || usage.lastDay.isBlank()) return ""
    return " · ${usage.firstDay} to ${usage.lastDay}"
}
