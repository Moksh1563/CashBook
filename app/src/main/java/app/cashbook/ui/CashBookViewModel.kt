package app.cashbook.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.cashbook.data.AppDatabase
import app.cashbook.data.Entry
import app.cashbook.data.EntryDao
import app.cashbook.domain.PeriodSummary
import app.cashbook.domain.summarize
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.ZoneId

private const val STOP_TIMEOUT_MS = 5_000L

@OptIn(ExperimentalCoroutinesApi::class)
class CashBookViewModel(private val dao: EntryDao) : ViewModel() {

    private val _month = MutableStateFlow(YearMonth.now())
    val month: StateFlow<YearMonth> = _month.asStateFlow()

    val balance: StateFlow<Long> = dao.balance()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0L)

    val entries: StateFlow<List<Entry>> = _month
        .flatMapLatest { m -> dao.entriesBetween(m.startMillis(), m.plusMonths(1).startMillis()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val summary: StateFlow<PeriodSummary> = entries
        .map(::summarize)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), summarize(emptyList()))

    fun previousMonth() = _month.update { it.minusMonths(1) }

    fun nextMonth() = _month.update { it.plusMonths(1) }

    fun save(entry: Entry) {
        viewModelScope.launch { dao.upsert(entry) }
    }

    fun delete(entry: Entry) {
        viewModelScope.launch { dao.delete(entry) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                CashBookViewModel(AppDatabase.get(app).entryDao())
            }
        }
    }
}

private fun YearMonth.startMillis(): Long =
    atDay(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
