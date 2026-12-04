package app.cashbook.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.cashbook.data.Entry
import app.cashbook.data.EntryType
import app.cashbook.domain.Money
import app.cashbook.domain.localDate
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
private val dateFormat = DateTimeFormatter.ofPattern("d MMM yyyy")

/** "−₹120.00" for an expense, "+₹500.00" for cash in. */
fun signedAmount(entry: Entry): String =
    (if (entry.type == EntryType.EXPENSE) "−" else "+") + Money.format(entry.amountMinor)

@Composable
fun amountColor(type: EntryType): Color =
    if (type == EntryType.EXPENSE) MaterialTheme.colorScheme.error else incomeColor()

@Composable
fun BalanceCard(balanceMinor: Long, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        Column(Modifier.padding(horizontal = 24.dp, vertical = 20.dp)) {
            Text("Cash in hand", style = MaterialTheme.typography.labelLarge)
            Text(
                Money.format(balanceMinor),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** Section title with its total, e.g. "Expenses · −₹620.00". */
@Composable
fun SectionHeader(title: String, total: String, totalColor: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(total, style = MaterialTheme.typography.titleMedium, color = totalColor, fontWeight = FontWeight.SemiBold)
    }
}

/** One entry: category badge, note (or category), details, and the signed amount. */
@Composable
fun EntryRow(entry: Entry, onClick: () -> Unit, showDate: Boolean = false) {
    val time = Instant.ofEpochMilli(entry.timestamp).atZone(ZoneId.systemDefault()).format(timeFormat)
    val details = buildList {
        if (entry.note.isNotBlank()) add(entry.category)
        add(if (showDate) "${entry.localDate().format(dateFormat)}, $time" else time)
    }.joinToString(" · ")

    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = { CategoryBadge(entry) },
        headlineContent = {
            Text(entry.note.ifBlank { entry.category }, maxLines = 1, fontWeight = FontWeight.Medium)
        },
        supportingContent = { Text(details, maxLines = 1) },
        trailingContent = {
            Text(
                signedAmount(entry),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = amountColor(entry.type),
            )
        },
    )
}

@Composable
private fun CategoryBadge(entry: Entry) {
    val isExpense = entry.type == EntryType.EXPENSE
    val container = if (isExpense) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
    val content = if (isExpense) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
    Box(
        modifier = Modifier.size(40.dp).background(container, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            entry.category.take(1).uppercase(),
            color = content,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** Centered grey hint for empty lists. */
@Composable
fun EmptyHint(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
