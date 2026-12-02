package com.learningtoolshed.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/* ============================================================
   The analytics screen: "Overview."

   A grid of cards. Each card is one chart or number, computed on-
   device from the ideas already in memory — no extra fetch.

   The grid is adaptive: one column on a phone, two or three on a
   tablet, with the title and the footnote spanning the full width.
   The two headline numbers sit side by side on a phone too.

   "Ideas per tool" has one row per tool in site-manifest.json, so a
   new tool appears here on the next sync with no app release. Ideas
   naming a tool the registry doesn't know get their own card at the
   bottom — the same to-do list the Usage tab shows for unknown pages.

   v1 answers "what's in the inbox now". Status history (for
   "how fast do we close things") is in expanding_the_project.md.
   ============================================================ */

@Composable
fun AnalyticsScreen(
    ideas: List<Idea>,
    manifest: SiteManifest,
    onRefresh: () -> Unit
) {
    val stats = remember(ideas, manifest) { Stats.of(ideas, manifest) }
    val c = MaterialTheme.toolshed

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 340.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Space.gutter, end = Space.gutter, top = 8.dp, bottom = 28.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(Space.stack),
        verticalArrangement = Arrangement.spacedBy(Space.stack)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            ScreenHeader(
                title = "Overview",
                subtitle = "Worked out on this phone from the ideas in the inbox.",
                trailing = {
                    HeaderIconButton(label = "Refresh", onClick = onRefresh) { IconRefresh() }
                }
            )
        }

        /* ---------- headline numbers ---------- */

        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.stack)) {
                StatCard("Ideas", stats.total.toString(), Modifier.weight(1f))
                StatCard("Unread", stats.unread.toString(), Modifier.weight(1f))
            }
        }

        /* ---------- ideas per week ---------- */

        item(span = { GridItemSpan(maxLineSpan) }) {
            ChartCard(title = "Ideas per week", subtitle = "Last 12 weeks") {
                BarChart(
                    data = stats.perWeek,
                    barColor = c.accent,
                    labelColor = c.dim,
                    trackColor = c.surface2
                )
            }
        }

        /* ---------- tool vs feature ----------
           Feature was drawn in surface2 — the card's own second tone,
           close to invisible on most palettes. It is the accent's
           muted step now, so both slices read against the card. */

        item {
            val split = listOf(
                Triple("Tool ideas", stats.byType[0].count, c.accent),
                Triple("Feature ideas", stats.byType[1].count, c.accentMuted)
            )
            ChartCard(title = "Tool vs feature") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Donut(slices = split, modifier = Modifier.size(104.dp))
                    Legend(items = split, textColor = c.text, modifier = Modifier.weight(1f))
                }
            }
        }

        /* ---------- status breakdown ---------- */

        item {
            ChartCard(title = "By status") {
                HBars(
                    data = stats.byStatus,
                    barColor = c.accent,
                    trackColor = c.surface2,
                    textColor = c.text
                )
            }
        }

        /* ---------- every tool in the registry ----------
           Generated from the manifest. A zero row is deliberate: it
           says nobody has asked for that tool yet, which is a
           different fact from the tool not existing. */

        if (stats.byTool.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ChartCard(
                    title = "Ideas per tool",
                    subtitle = "Every tool in the site registry, biggest first."
                ) {
                    HBars(
                        data = stats.byTool,
                        barColor = c.accent,
                        trackColor = c.surface2,
                        textColor = c.text
                    )
                }
            }
        }

        /* ---------- ideas naming a tool we don't know ----------
           Either the site is missing a tool someone wants, or the
           name in the form doesn't match the manifest. Both are
           worth seeing, and neither should vanish. */

        if (stats.hasUnmapped) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ChartCard(
                    title = "Not in the registry",
                    subtitle = "These ideas name a tool the site doesn't list — either a tool someone is asking for, or a name that doesn't match site-manifest.json.",
                    primary = true
                ) {
                    HBars(
                        data = stats.unmapped,
                        barColor = c.accent,
                        trackColor = c.surface,
                        textColor = c.text
                    )
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = "Charts show what's in the inbox right now. For how fast ideas move from new to done, see the status-history note in expanding_the_project.md.",
                style = MaterialTheme.typography.bodySmall,
                color = c.dim
            )
        }
    }
}
