package org.matirelire.android

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.cos
import kotlin.math.sin
import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.atan2
import kotlin.math.sqrt

private val chartColors = listOf(Color(0xFF167F70), Color(0xFFDA9227), Color(0xFF4D83C3),
    Color(0xFFA05287), Color(0xFF747C2A), Color(0xFFBC684B), Color(0xFF527877), Color(0xFF7763AE))

/** Sector areas use magnitudes; net amounts retain their signs in the center and legend. */
@Composable
internal fun StatisticsDonut(rows: List<StatisticsDisplayRow>, metric: StatisticsMetric, currency: String,
    selected: String?, showZeros: Boolean = false, onSelect: (String) -> Unit) {
    val displayRows = if (showZeros) rows else rows.filter { it.pieMagnitude(metric).signum() > 0 }
    val magnitudes = displayRows.map { it.pieMagnitude(metric) }
    val signedTotal = displayRows.fold(BigDecimal.ZERO) { sum, row -> sum + row.metricValue(metric) }
    @Composable fun signedAmount(value: BigDecimal) = (if (metric == StatisticsMetric.NET && value.signum() > 0) "+" else "") + money(value, currency)
    val total = magnitudes.fold(BigDecimal.ZERO, BigDecimal::add)
    val fractions = magnitudes.map { if (total.signum() == 0) 0f else it.divide(total, MathContext.DECIMAL32).toFloat() }
    val description = stringResource(R.string.statistics_chart_accessible)
    val textMeasurer = rememberTextMeasurer()
    val percentageStyles = listOf(MaterialTheme.typography.labelMedium, MaterialTheme.typography.labelSmall)
        .map { it.copy(color = Color.White, fontWeight = FontWeight.Bold) }
    val percentageLabels = magnitudes.map {
        java.text.NumberFormat.getPercentInstance().apply { maximumFractionDigits = 0 }
            .format(if (total.signum() == 0) 0.0 else it.divide(total, MathContext.DECIMAL32).toDouble())
            .filterNot(Char::isWhitespace)
    }
    val chartWeight = if (LocalDensity.current.fontScale > 1.3f) .58f else .48f
    Column {
    if (metric == StatisticsMetric.NET) Text(stringResource(R.string.statistics_net_pie_basis),
        style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("statistics-net-pie-basis"))
    Row(Modifier.fillMaxWidth().heightIn(min = 200.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        BoxWithConstraints(Modifier.weight(chartWeight), contentAlignment = androidx.compose.ui.Alignment.Center) {
            val diameter = maxWidth.coerceIn(140.dp, 220.dp)
            Canvas(Modifier.size(diameter).semantics { contentDescription = description }.testTag("statistics-chart")
                .pointerInput(displayRows, metric) {
                    detectTapGestures { point ->
                        val dx = point.x - size.width / 2f
                        val dy = point.y - size.height / 2f
                        val distance = sqrt(dx * dx + dy * dy)
                        val radius = minOf(size.width, size.height) / 2f
                        if (distance in radius * .52f..radius) {
                            val angle = ((Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 450) % 360).toFloat()
                            var end = 0f
                            fractions.forEachIndexed { index, fraction ->
                                val start = end
                                end += fraction * 360f
                                if (angle >= start && angle < end) onSelect(displayRows[index].key)
                            }
                        }
                    }
                }) {
                val stroke = size.minDimension * .24f
                val padding = stroke / 2
                var start = -90f
                if (total.signum() == 0) drawCircle(Color(0xFFD8DFDC), radius = (size.minDimension - stroke) / 2, style = Stroke(stroke))
                fractions.forEachIndexed { index, fraction ->
                    val sweep = fraction * 360f
                    drawArc(chartColors[index % chartColors.size].copy(alpha = if (selected == null || selected == displayRows[index].key) 1f else .45f),
                        start, sweep, false, topLeft = Offset(padding,padding),
                        size = androidx.compose.ui.geometry.Size(size.width - stroke,size.height - stroke), style = Stroke(stroke))
                    val radius = (size.minDimension - stroke) / 2f
                    // Use short rounded percentages on the chart; exact shares remain in the legend.
                    // Try both theme label sizes and nearby radial positions before omitting a label.
                    for (style in percentageStyles) {
                        val label = textMeasurer.measure(percentageLabels[index], style)
                        val angle = Math.toRadians((start + sweep / 2f).toDouble())
                        val center = listOf(radius, radius - stroke * .1f, radius + stroke * .1f)
                            .map { Offset(cos(angle).toFloat() * it, sin(angle).toFloat() * it) }
                            .firstOrNull { percentageFits(it, label.size.width / 2f + 1.dp.toPx(),
                                label.size.height / 2f + 1.dp.toPx(), radius, stroke, start, sweep) }
                        if (center != null && fraction > 0f) {
                            drawText(label, topLeft = Offset(
                                size.width / 2f + center.x - label.size.width / 2f,
                                size.height / 2f + center.y - label.size.height / 2f))
                            break
                        }
                    }
                    start += sweep
                }
            }
            Column(Modifier.widthIn(max = diameter * .50f), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                Text(signedAmount(signedTotal), modifier = Modifier.testTag("statistics-chart-total"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Text(stringResource(when (metric) {
                    StatisticsMetric.EXPENSE -> R.string.statistics_expenses_label
                    StatisticsMetric.INCOME -> R.string.statistics_income_label
                    StatisticsMetric.NET -> R.string.statistics_net_label
                }), style = MaterialTheme.typography.bodySmall)
            }
        }
        LazyColumn(Modifier.weight(1f - chartWeight).height(220.dp).testTag("statistics-legend")) {
            itemsIndexed(displayRows) { index, row ->
                val percentage = statisticsPercent(row.pieMagnitude(metric), total)
                val label = row.label.ifEmpty { stringResource(R.string.statistics_no_party) }
                val amount = signedAmount(row.metricValue(metric))
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("statistics-legend-$index")
                    .semantics { contentDescription = label + " · " + amount + " · " + percentage }
                    .background(if (row.key == selected) Color(0xFFDCECE1) else Color.Transparent)
                    .clickable { onSelect(row.key) }.padding(vertical = 4.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).background(chartColors[index % chartColors.size], CircleShape))
                    Text(label, Modifier.weight(1f).padding(horizontal = 6.dp), fontSize = 14.sp)
                    Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                        if (metric == StatisticsMetric.NET) Text(amount, style = MaterialTheme.typography.bodySmall,
                            color = if (row.net.signum() < 0) Color(0xFF944C3C) else MaterialTheme.colorScheme.primary)
                        Text(percentage, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

}

/** Keep the full label rectangle within its annular sector, including the inner edge. */
private fun percentageFits(center: Offset, halfWidth: Float, halfHeight: Float, radius: Float,
    stroke: Float, start: Float, sweep: Float): Boolean {
    val nearestX = (kotlin.math.abs(center.x) - halfWidth).coerceAtLeast(0f)
    val nearestY = (kotlin.math.abs(center.y) - halfHeight).coerceAtLeast(0f)
    if (sqrt(nearestX * nearestX + nearestY * nearestY) < radius - stroke / 2f) return false
    return listOf(-halfWidth, halfWidth).all { x ->
        listOf(-halfHeight, halfHeight).all { y ->
            val point = center + Offset(x, y)
            val distance = sqrt(point.x * point.x + point.y * point.y)
            val degrees = Math.toDegrees(atan2(point.y.toDouble(), point.x.toDouble())).toFloat()
            val relative = ((degrees - start) % 360f + 360f) % 360f
            distance <= radius + stroke / 2f && relative <= sweep
        }
    }
}

internal fun statisticsPercent(value: BigDecimal, total: BigDecimal): String =
    java.text.NumberFormat.getPercentInstance().apply { maximumFractionDigits = 1 }.format(
        if (total.signum() <= 0) 0.0 else value.divide(total, MathContext.DECIMAL32).toDouble())

@Composable
internal fun StatisticsDivergingBar(value: BigDecimal, maximum: BigDecimal) {
    val ratio = if (maximum.signum() == 0) 0f else value.abs().divide(maximum, MathContext.DECIMAL32).toFloat().coerceIn(0f,1f)
    val positive = MaterialTheme.colorScheme.primary
    val negative = Color(0xFFB15137)
    Canvas(Modifier.fillMaxWidth().height(16.dp)) {
        val half = size.width / 2
        drawLine(Color.Gray, Offset(half,0f), Offset(half,size.height), strokeWidth = 1.dp.toPx())
        if (ratio > 0) drawRect(if (value.signum() < 0) negative else positive,
            topLeft = Offset(if (value.signum() < 0) half - half * ratio else half, 2.dp.toPx()),
            size = androidx.compose.ui.geometry.Size(half * ratio,size.height - 4.dp.toPx()))
    }
}
