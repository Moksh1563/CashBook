package app.cashbook.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.cashbook.domain.DaySpend
import app.cashbook.domain.Money
import app.cashbook.domain.Period
import app.cashbook.domain.PeriodStats
import app.cashbook.domain.PeriodType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val dayLabel = DateTimeFormatter.ofPattern("EEE, d MMM yyyy")
private val shortDay = DateTimeFormatter.ofPattern("d MMM")
private val longDay = DateTimeFormatter.ofPattern("d MMM yyyy")
private val monthLabel = DateTimeFormatter.ofPattern("MMMM yyyy")
private const val MONTH_LABEL_EVERY = 5
private const val MIN_BAR_FRACTION = 0.02f

@Composable
fun SummaryView(
    period: Period,
    stats: PeriodStats?,
    onTypeChange: (PeriodType) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "type") { PeriodTypeSwitch(period.type, onTypeChange) }
        item(key = "nav") { PeriodNavigator(period, onPrevious, onNext) }
        if (stats != null) {
            item(key = "totals") { Totals(stats) }
            item(key = "average") { AverageCard(period.type, stats) }
            if (period.type != PeriodType.DAY) {
                item(key = "chart") { DailyChart(period.type, stats.dailySpending) }
            }
        }
    }
}

@Composable
private fun PeriodTypeSwitch(selected: PeriodType, onSelect: (PeriodType) -> Unit) {
    val options = listOf(PeriodType.DAY to "Day", PeriodType.WEEK to "Week", PeriodType.MONTH to "Month")
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (type, label) ->
            SegmentedButton(
                selected = type == selected,
                onClick = { onSelect(type) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
            ) { Text(label) }
        }
    }
}

@Composable
private fun PeriodNavigator(period: Period, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous ${noun(period.type)}")
        }
        Text(
            periodLabel(period),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        IconButton(onClick = onNext) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next ${noun(period.type)}")
        }
    }
}

@Composable
private fun Totals(stats: PeriodStats) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Cash in", "+" + Money.format(stats.cashInMinor), incomeColor(), Modifier.weight(1f))
            StatCard("Spent", "−" + Money.format(stats.spentMinor), MaterialTheme.colorScheme.error, Modifier.weight(1f))
        }
        val net = stats.netMinor
        StatCard(
            label = "Net",
            value = (if (net < 0) "−" else "+") + Money.format(kotlin.math.abs(net)),
            color = if (net < 0) MaterialTheme.colorScheme.error else incomeColor(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, color: Color, modifier: Modifier) {
    Card(modifier, shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
private fun AverageCard(type: PeriodType, stats: PeriodStats) {
    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                if (type == PeriodType.DAY) "Spent this day" else "Average spent per day",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                Money.format(stats.averagePerDayMinor),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Comparison(type, stats.averagePerDayMinor, stats.previousAveragePerDayMinor)
        }
    }
}

/** "▲ 12% more than the previous week (₹350.00/day)": red when spending went up. */
@Composable
private fun Comparison(type: PeriodType, current: Long, previous: Long) {
    val previousText = if (type == PeriodType.DAY) Money.format(previous) else "${Money.format(previous)}/day"
    val (text, spentMore) = when {
        previous == 0L && current == 0L -> "No spending in this or the previous ${noun(type)}." to null
        previous == 0L -> "No spending in the previous ${noun(type)}." to null
        current == previous -> "Same as the previous ${noun(type)}." to null
        else -> {
            val percent = kotlin.math.abs(current - previous) * 100 / previous
            val more = current > previous
            "${if (more) "▲" else "▼"} $percent% ${if (more) "more" else "less"} than the previous ${noun(type)} ($previousText)" to more
        }
    }
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = when (spentMore) {
            true -> MaterialTheme.colorScheme.error
            false -> incomeColor()
            null -> MaterialTheme.colorScheme.onSurfaceVariant
        },
    )
}

@Composable
private fun DailyChart(type: PeriodType, days: List<DaySpend>) {
    val max = days.maxOfOrNull { it.spentMinor } ?: 0L
    val highest = days.filter { it.spentMinor > 0 }.maxByOrNull { it.spentMinor }
    val today = LocalDate.now()
    val gap = if (type == PeriodType.MONTH) 2.dp else 8.dp

    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Daily spending", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth().height(140.dp),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.Bottom,
            ) {
                days.forEach { day ->
                    val fraction = if (max == 0L) 0f else day.spentMinor.toFloat() / max
                    val color = when {
                        day.spentMinor == 0L -> MaterialTheme.colorScheme.surfaceVariant
                        day.date == today -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(fraction.coerceAtLeast(MIN_BAR_FRACTION))
                            .background(color, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)),
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                days.forEach { day ->
                    Text(
                        barLabel(type, day.date, isLast = day == days.last()),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Text(
                highest?.let { "Highest: ${Money.format(it.spentMinor)} on ${it.date.format(shortDay)}" }
                    ?: "No spending yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun barLabel(type: PeriodType, date: LocalDate, isLast: Boolean): String = when (type) {
    PeriodType.WEEK -> date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2)
    else -> if (date.dayOfMonth == 1 || date.dayOfMonth % MONTH_LABEL_EVERY == 0 || isLast) "${date.dayOfMonth}" else ""
}

private fun noun(type: PeriodType) = when (type) {
    PeriodType.DAY -> "day"
    PeriodType.WEEK -> "week"
    PeriodType.MONTH -> "month"
}

private fun periodLabel(period: Period): String = when (period.type) {
    PeriodType.DAY -> period.start.format(dayLabel)
    PeriodType.WEEK -> "${period.start.format(shortDay)} – ${period.endExclusive.minusDays(1).format(longDay)}"
    PeriodType.MONTH -> period.start.format(monthLabel)
}
