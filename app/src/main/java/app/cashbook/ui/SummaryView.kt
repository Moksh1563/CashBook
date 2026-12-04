package app.cashbook.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.cashbook.domain.Money
import app.cashbook.domain.PeriodSummary

@Composable
fun SummaryView(summary: PeriodSummary) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TotalCard("Cash in", summary.cashInMinor, incomeColor(), Modifier.weight(1f))
                TotalCard("Spent", summary.spentMinor, MaterialTheme.colorScheme.error, Modifier.weight(1f))
            }
        }
        item {
            Text(
                "Net this month: " + Money.format(summary.netMinor),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        if (summary.spendingByCategory.isEmpty()) {
            item {
                Text(
                    "No spending this month.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            item { Text("Spending by category", style = MaterialTheme.typography.titleSmall) }
            items(summary.spendingByCategory, key = { it.category }) { total ->
                val share = total.amountMinor.toFloat() / summary.spentMinor
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(total.category)
                        Text("${Money.format(total.amountMinor)}  ·  ${(share * 100).toInt()}%")
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(progress = { share }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun TotalCard(label: String, amountMinor: Long, color: Color, modifier: Modifier) {
    Card(modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(
                Money.format(amountMinor),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = color,
            )
        }
    }
}
