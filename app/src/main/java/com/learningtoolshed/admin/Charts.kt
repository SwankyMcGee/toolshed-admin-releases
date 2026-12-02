package com.learningtoolshed.admin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/* ============================================================
   Charts, hand-rolled with Canvas.

   No chart library: the screens need bars and one donut, and
   Compose's Canvas draws both in a few lines. Every chart takes its
   colors from the palette, so it looks like the rest of the app.

   v2: taller column chart with a faint track behind every bar (so an
   empty week still has a place), pill-shaped horizontal bars that
   are a true fraction of their track, and a donut with a gap between
   slices. Plus the two shared cards the stats screens are built from.
   ============================================================ */

/** Vertical bar chart. `data` is oldest-first; labels are short. */
@Composable
fun BarChart(
    data: List<Bucket>,
    barColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier,
    barMax: Int = 96,
    trackColor: Color? = null
) {
    val max = (data.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(barMax.dp)
        ) {
            val count = data.size
            if (count == 0) return@Canvas
            val gap = (size.width * 0.3f / count).coerceAtMost(10.dp.toPx())
            val slot = (size.width - gap * (count - 1)) / count
            val radius = CornerRadius(
                (slot / 2f).coerceAtMost(6.dp.toPx()),
                (slot / 2f).coerceAtMost(6.dp.toPx())
            )
            data.forEachIndexed { i, bucket ->
                val x = i * (slot + gap)
                if (trackColor != null) {
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(x, 0f),
                        size = Size(slot, size.height),
                        cornerRadius = radius
                    )
                }
                val h = (bucket.count.toFloat() / max) * size.height
                if (h > 0f) {
                    /* Never shorter than its own corner, so a 1 next to
                       a 40 is still a visible bar, not a sliver. */
                    val drawn = h.coerceAtLeast(radius.x * 2f).coerceAtMost(size.height)
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, size.height - drawn),
                        size = Size(slot, drawn),
                        cornerRadius = radius
                    )
                }
            }
        }
        if (data.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = data.first().label,
                    style = MaterialTheme.typography.bodySmall,
                    color = labelColor
                )
                if (data.size > 1) {
                    Text(
                        text = data.last().label,
                        style = MaterialTheme.typography.bodySmall,
                        color = labelColor
                    )
                }
            }
        }
    }
}

/** Horizontal bars with labels — used for status and tools.

    The bar is a fraction of its track. Before v2 it was `count / max ×
    100` dp, so the biggest bar was always 100dp whatever the track's
    real width — on a phone about a third of the way across. */
@Composable
fun HBars(
    data: List<Bucket>,
    barColor: Color,
    trackColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val max = (data.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        data.forEach { bucket ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = bucket.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor,
                    modifier = Modifier.width(96.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(trackColor)
                ) {
                    if (bucket.count > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(bucket.count.toFloat() / max)
                                .height(10.dp)
                                .clip(RoundedCornerShape(Radius.pill))
                                .background(barColor)
                        )
                    }
                }
                Text(
                    text = bucket.count.toString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(32.dp)
                )
            }
        }
    }
}

/** Donut chart — for the tool/feature split. `slices` are
    (label, count, color) in draw order. */
@Composable
fun Donut(
    slices: List<Triple<String, Int, Color>>,
    modifier: Modifier = Modifier,
    holeRatio: Float = 0.62f
) {
    val total = slices.sumOf { it.second }
    val drawn = slices.count { it.second > 0 }
    Canvas(modifier = modifier) {
        if (total <= 0) return@Canvas
        val stroke = size.minDimension * (1f - holeRatio) / 2f
        val diameter = size.minDimension - stroke
        val topLeft = Offset(
            (size.width - diameter) / 2f,
            (size.height - diameter) / 2f
        )
        val arcSize = Size(diameter, diameter)
        /* A thin gap between slices, only when there's more than one. */
        val gap = if (drawn > 1) 3f else 0f
        var startAngle = -90f
        slices.forEach { (_, count, color) ->
            val sweep = (count.toFloat() / total) * 360f
            if (sweep > 0f) {
                drawArc(
                    color = color,
                    startAngle = startAngle + gap / 2f,
                    sweepAngle = (sweep - gap).coerceAtLeast(0.5f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke)
                )
            }
            startAngle += sweep
        }
    }
}

/** A legend: a swatch, a label, a count. */
@Composable
fun Legend(
    items: List<Triple<String, Int, Color>>,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { (label, count, color) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(color)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/* ---------- shared cards for the stats screens ---------- */

/** A headline number: the number first, large and in the serif, and
    what it counts under it — read like a tally, not a dashboard tile. */
@Composable
internal fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.toolshed
    Card(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = c.text,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = c.dim,
                maxLines = 1
            )
        }
    }
}

/** One chart in a card, with its title and an optional line under it. */
@Composable
internal fun ChartCard(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    content: @Composable () -> Unit
) {
    val c = MaterialTheme.toolshed
    Card(modifier = modifier, primary = primary) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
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
            content()
        }
    }
}
