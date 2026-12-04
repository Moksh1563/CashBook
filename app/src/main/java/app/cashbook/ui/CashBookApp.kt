package app.cashbook.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.cashbook.R
import app.cashbook.VoiceEntryActivity
import app.cashbook.data.Entry
import app.cashbook.data.EntryType
import app.cashbook.domain.Money
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy")
private val dayFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CashBookApp(vm: CashBookViewModel = viewModel(factory = CashBookViewModel.Factory)) {
    val month by vm.month.collectAsStateWithLifecycle()
    val balance by vm.balance.collectAsStateWithLifecycle()
    val entries by vm.entries.collectAsStateWithLifecycle()
    val summary by vm.summary.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Entry?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Cash Book") }) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                    label = { Text("Entries") },
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Filled.Info, contentDescription = null) },
                    label = { Text("Summary") },
                )
            }
        },
        floatingActionButton = {
            val context = LocalContext.current
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SmallFloatingActionButton(
                    onClick = { context.startActivity(VoiceEntryActivity.listenIntent(context)) },
                ) {
                    Icon(painterResource(R.drawable.ic_mic), contentDescription = stringResource(R.string.voice_entry))
                }
                ExtendedFloatingActionButton(
                    onClick = { editing = null; showEditor = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Add") },
                )
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            BalanceCard(balance)
            MonthSelector(month, onPrevious = vm::previousMonth, onNext = vm::nextMonth)
            when (tab) {
                0 -> EntryList(entries, onEntryClick = { editing = it; showEditor = true })
                else -> SummaryView(summary)
            }
        }
    }

    if (showEditor) {
        EntryEditorSheet(
            initial = editing,
            onDismiss = { showEditor = false },
            onSave = { vm.save(it); showEditor = false },
            onDelete = { vm.delete(it); showEditor = false },
        )
    }
}

@Composable
private fun BalanceCard(balanceMinor: Long) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("Cash in hand", style = MaterialTheme.typography.labelLarge)
            Text(
                Money.format(balanceMinor),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = if (balanceMinor < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun MonthSelector(month: YearMonth, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
        }
        Text(month.format(monthFormat), style = MaterialTheme.typography.titleMedium)
        IconButton(onClick = onNext) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
        }
    }
}

@Composable
private fun EntryList(entries: List<Entry>, onEntryClick: (Entry) -> Unit) {
    if (entries.isEmpty()) {
        Text(
            "No entries this month.\nTap Add to record cash you spent or received.",
            modifier = Modifier.fillMaxWidth().padding(32.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val byDay = entries.groupBy { it.localDate() }
    LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
        byDay.forEach { (day, dayEntries) ->
            item(key = "header-$day") {
                Text(
                    day.format(dayFormat),
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            items(dayEntries, key = { it.id }) { entry ->
                EntryRow(entry, onClick = { onEntryClick(entry) })
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun EntryRow(entry: Entry, onClick: () -> Unit) {
    val isExpense = entry.type == EntryType.EXPENSE
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = { Text(entry.category) },
        supportingContent = if (entry.note.isNotBlank()) {
            { Text(entry.note) }
        } else {
            null
        },
        trailingContent = {
            Text(
                (if (isExpense) "−" else "+") + Money.format(entry.amountMinor),
                style = MaterialTheme.typography.titleMedium,
                color = if (isExpense) MaterialTheme.colorScheme.error else incomeColor(),
            )
        },
    )
}

internal fun Entry.localDate(): LocalDate =
    Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
