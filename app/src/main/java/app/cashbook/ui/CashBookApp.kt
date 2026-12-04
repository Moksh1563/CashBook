package app.cashbook.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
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
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.cashbook.R
import app.cashbook.VoiceEntryActivity
import app.cashbook.data.Entry
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private const val TAB_ENTRIES = 0
private const val TAB_SUMMARY = 1

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CashBookApp(
    appLockEnabled: Boolean,
    onAppLockChange: (Boolean) -> Unit,
    vm: CashBookViewModel = viewModel(factory = CashBookViewModel.Factory),
) {
    val balance by vm.balance.collectAsStateWithLifecycle()
    val day by vm.day.collectAsStateWithLifecycle()
    val dayEntries by vm.dayEntries.collectAsStateWithLifecycle()
    val period by vm.period.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val searchResults by vm.searchResults.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableIntStateOf(TAB_ENTRIES) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showDayPicker by rememberSaveable { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Entry?>(null) }
    val openEntry: (Entry) -> Unit = { editing = it; showEditor = true }
    val closeSearch = { searching = false; vm.setQuery("") }

    BackHandler(enabled = searching, onBack = closeSearch)
    LifecycleResumeEffect(vm) {
        vm.onResumed()
        onPauseOrDispose { }
    }

    Scaffold(
        topBar = {
            if (searching) {
                SearchTopBar(query, vm::setQuery, onClose = closeSearch)
            } else {
                TopAppBar(
                    title = { Text("Cash Book", fontWeight = FontWeight.SemiBold) },
                    actions = {
                        IconButton(onClick = { searching = true }) {
                            Icon(Icons.Filled.Search, contentDescription = "Search entries")
                        }
                        IconButton(onClick = { showSettings = true }) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings")
                        }
                    },
                )
            }
        },
        bottomBar = {
            if (!searching) {
                NavigationBar {
                    NavigationBarItem(
                        selected = tab == TAB_ENTRIES,
                        onClick = { tab = TAB_ENTRIES },
                        icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                        label = { Text("Entries") },
                    )
                    NavigationBarItem(
                        selected = tab == TAB_SUMMARY,
                        onClick = { tab = TAB_SUMMARY },
                        icon = { Icon(painterResource(R.drawable.ic_bar_chart), contentDescription = null) },
                        label = { Text("Summary") },
                    )
                }
            }
        },
        floatingActionButton = {
            if (!searching) AddButtons(onAdd = { editing = null; showEditor = true })
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                searching -> SearchView(query, searchResults, onEntryClick = openEntry)
                tab == TAB_ENTRIES -> EntriesView(
                    balanceMinor = balance,
                    day = day,
                    entries = dayEntries,
                    onPreviousDay = vm::previousDay,
                    onNextDay = vm::nextDay,
                    onPickDay = { showDayPicker = true },
                    onToday = { vm.selectDay(LocalDate.now()) },
                    onEntryClick = openEntry,
                )
                else -> SummaryView(
                    period = period,
                    stats = stats,
                    onTypeChange = vm::setPeriodType,
                    onPrevious = vm::previousPeriod,
                    onNext = vm::nextPeriod,
                )
            }
        }
    }

    if (showEditor) {
        EntryEditorSheet(
            initial = editing,
            defaultDate = day,
            onDismiss = { showEditor = false },
            onSave = { vm.save(it); showEditor = false },
            onDelete = { vm.delete(it); showEditor = false },
        )
    }
    if (showSettings) {
        SettingsSheet(appLockEnabled, onAppLockChange, onDismiss = { showSettings = false })
    }
    if (showDayPicker) {
        DayPickerDialog(day, onPick = { vm.selectDay(it); showDayPicker = false }, onDismiss = { showDayPicker = false })
    }
}

@Composable
private fun AddButtons(onAdd: () -> Unit) {
    val context = LocalContext.current
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SmallFloatingActionButton(onClick = { context.startActivity(VoiceEntryActivity.listenIntent(context)) }) {
            Icon(painterResource(R.drawable.ic_mic), contentDescription = stringResource(R.string.voice_entry))
        }
        ExtendedFloatingActionButton(
            onClick = onAdd,
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("Add") },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayPickerDialog(day: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    // DatePicker works in UTC midnight millis, independent of the device zone.
    val state = rememberDatePickerState(initialSelectedDateMillis = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    ?: onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) {
        DatePicker(state = state)
    }
}
