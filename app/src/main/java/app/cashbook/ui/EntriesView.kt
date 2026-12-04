package app.cashbook.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.cashbook.data.Entry
import app.cashbook.data.EntryType
import app.cashbook.domain.Money
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val dayFormat = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")

/** One day: balance, day switcher, then separate Expenses and Income sections. */
@Composable
fun EntriesView(
    balanceMinor: Long,
    day: LocalDate,
    entries: List<Entry>,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onPickDay: () -> Unit,
    onToday: () -> Unit,
    onEntryClick: (Entry) -> Unit,
) {
    val (expenses, income) = entries.partition { it.type == EntryType.EXPENSE }
    LazyColumn(contentPadding = PaddingValues(bottom = 140.dp)) {
        item(key = "balance") { BalanceCard(balanceMinor, Modifier.padding(16.dp)) }
        item(key = "day") { DaySelector(day, onPreviousDay, onNextDay, onPickDay, onToday) }
        entrySection(
            key = "expenses",
            title = "Expenses",
            total = "−" + Money.format(expenses.sumOf { it.amountMinor }),
            totalColor = { MaterialTheme.colorScheme.error },
            entries = expenses,
            emptyText = "No expenses on this day.",
            onEntryClick = onEntryClick,
        )
        entrySection(
            key = "income",
            title = "Income",
            total = "+" + Money.format(income.sumOf { it.amountMinor }),
            totalColor = { incomeColor() },
            entries = income,
            emptyText = "No cash in on this day.",
            onEntryClick = onEntryClick,
        )
    }
}

private fun LazyListScope.entrySection(
    key: String,
    title: String,
    total: String,
    totalColor: @Composable () -> Color,
    entries: List<Entry>,
    emptyText: String,
    onEntryClick: (Entry) -> Unit,
) {
    item(key = "$key-header") {
        SectionHeader(title, total, totalColor(), Modifier.padding(top = 12.dp))
    }
    if (entries.isEmpty()) {
        item(key = "$key-empty") { EmptyHint(emptyText) }
    } else {
        items(entries, key = { "$key-${it.id}" }) { entry ->
            EntryRow(entry, onClick = { onEntryClick(entry) })
            HorizontalDivider(Modifier.padding(start = 72.dp))
        }
    }
}

@Composable
private fun DaySelector(
    day: LocalDate,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPick: () -> Unit,
    onToday: () -> Unit,
) {
    val today = LocalDate.now()
    val relative = when (day) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        today.plusDays(1) -> "Tomorrow"
        else -> null
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day")
            }
            Column(
                modifier = Modifier.weight(1f).clickable(onClick = onPick).padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    relative ?: day.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    day.format(dayFormat),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onNext) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day")
            }
        }
        if (day != today) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                TextButton(onClick = onToday) { Text("Back to today") }
            }
        }
    }
}
