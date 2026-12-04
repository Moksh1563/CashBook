package app.cashbook.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.cashbook.data.AppDatabase
import app.cashbook.data.Entry
import app.cashbook.data.EntryDao
import app.cashbook.domain.Period
import app.cashbook.domain.PeriodStats
import app.cashbook.domain.PeriodType
import app.cashbook.domain.Search
import app.cashbook.domain.periodStats
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

private const val STOP_TIMEOUT_MS = 5_000L
private const val SEARCH_DEBOUNCE_MS = 250L

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class CashBookViewModel(private val dao: EntryDao) : ViewModel() {

    val balance: StateFlow<Long> = dao.balance().stateIn(0L)

    // Entries: one day at a time.
    private val _day = MutableStateFlow(LocalDate.now())
    val day: StateFlow<LocalDate> = _day.asStateFlow()

    val dayEntries: StateFlow<List<Entry>> = _day
        .flatMapLatest { entriesIn(Period.containing(PeriodType.DAY, it)) }
        .stateIn(emptyList())

    fun previousDay() = _day.update { it.minusDays(1) }
    fun nextDay() = _day.update { it.plusDays(1) }
    fun selectDay(date: LocalDate) {
        _day.value = date
    }

    // Summary: day, week or month.
    private val _period = MutableStateFlow(Period.containing(PeriodType.MONTH, LocalDate.now()))
    val period: StateFlow<Period> = _period.asStateFlow()

    val stats: StateFlow<PeriodStats?> = _period
        .flatMapLatest { p ->
            combine(entriesIn(p), entriesIn(p.previous())) { current, previous ->
                periodStats(p, current, previous, today = LocalDate.now(), zone = ZoneId.systemDefault())
            }
        }
        .stateIn(null)

    /** Switches Day/Week/Month, keeping today in view when the current period contains it. */
    fun setPeriodType(type: PeriodType) = _period.update { current ->
        val today = LocalDate.now()
        // For a past/future period use its last day, so a week spanning two months maps to the later one.
        Period.containing(type, if (today in current) today else current.endExclusive.minusDays(1))
    }

    fun previousPeriod() = _period.update { it.previous() }
    fun nextPeriod() = _period.update { it.next() }

    private var lastSeenToday = LocalDate.now()

    /** Call on resume: if the date changed while the app was open, move views that showed today to the new today. */
    fun onResumed() {
        val now = LocalDate.now()
        if (now == lastSeenToday) return
        if (_day.value == lastSeenToday) _day.value = now
        _period.update { if (lastSeenToday in it) Period.containing(it.type, now) else it }
        lastSeenToday = now
    }

    // Search across all entries.
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val searchResults: StateFlow<List<Entry>> = _query
        .debounce(SEARCH_DEBOUNCE_MS)
        .flatMapLatest { q ->
            if (q.isBlank()) flowOf(emptyList()) else dao.search(Search.likePattern(q), Search.amountMinor(q))
        }
        .stateIn(emptyList())

    fun setQuery(text: String) {
        _query.value = text
    }

    fun save(entry: Entry) {
        viewModelScope.launch { dao.upsert(entry) }
    }

    fun delete(entry: Entry) {
        viewModelScope.launch { dao.delete(entry) }
    }

    private fun entriesIn(period: Period): Flow<List<Entry>> =
        dao.entriesBetween(period.start.startMillis(), period.endExclusive.startMillis())

    private fun LocalDate.startMillis(): Long = atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun <T> Flow<T>.stateIn(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), initial)

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                CashBookViewModel(AppDatabase.get(app).entryDao())
            }
        }
    }
}
