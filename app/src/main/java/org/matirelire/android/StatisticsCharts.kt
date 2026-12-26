package org.matirelire.android

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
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
import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.atan2
import kotlin.math.sqrt

private val chartColors = listOf(Color(0xFF167F70), Color(0xFFDA9227), Color(0xFF4D83C3),
    Color(0xFFA05287), Color(0xFF747C2A), Color(0xFFBC684B), Color(0xFF527877), Color(0xFF7763AE))

/** Shares of nonnegative income or expenses. Net is presented with divergent bars. */
@Composable
internal fun StatisticsDonut(rows: List<StatisticsDisplayRow>, metric: StatisticsMetric, currency: String,
    selected: String?, onSelect: (String) -> Unit) {
    if (metric == StatisticsMetric.NET) return
    val magnitudes = rows.map { it.metricValue(metric) }
    val total = magnitudes.fold(BigDecimal.ZERO, BigDecimal::add)
    val fractions = magnitudes.map { if (total.signum() == 0) 0f else it.divide(total, MathContext.DECIMAL32).toFloat() }
    val description = stringResource(R.string.statistics_chart_accessible)
    Column {
        Box(Modifier.fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.Center) {
            Canvas(Modifier.size(220.dp).semantics { contentDescription = description }
                .pointerInput(rows, metric) {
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
                                if (angle >= start && angle < end) onSelect(rows[index].key)
                            }
                        }
                    }
                }) {
                val stroke = size.minDimension * .20f
                val padding = stroke / 2
                var start = -90f
                if (total.signum() == 0) drawCircle(Color(0xFFD8DFDC), radius = (size.minDimension - stroke) / 2, style = Stroke(stroke))
                fractions.forEachIndexed { index, fraction ->
                    val sweep = fraction * 360f
                    drawArc(chartColors[index % chartColors.size].copy(alpha = if (selected == null || selected == rows[index].key) 1f else .45f),
                        start, sweep, false, topLeft = Offset(padding,padding),
                        size = androidx.compose.ui.geometry.Size(size.width - stroke,size.height - stroke), style = Stroke(stroke))
                    start += sweep
                }
            }
            Text(money(total, currency), style = MaterialTheme.typography.titleMedium)
        }
        rows.forEachIndexed { index, row ->
            val percentage = java.text.NumberFormat.getPercentInstance().apply { maximumFractionDigits = 1 }
                .format(fractions[index].toDouble())
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .background(if (row.key == selected) Color(0xFFDCECE1) else Color.Transparent)
                .clickable { onSelect(row.key) }.padding(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).background(chartColors[index % chartColors.size]))
                Text(row.label.ifEmpty { stringResource(R.string.statistics_no_party) }, Modifier.weight(1f).padding(horizontal = 8.dp))
                Text(money(row.metricValue(metric), currency) + " · " + percentage)
            }
        }
    }
}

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
