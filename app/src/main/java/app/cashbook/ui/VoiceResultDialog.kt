package app.cashbook.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.cashbook.data.Entry
import app.cashbook.data.EntryType
import app.cashbook.domain.Money

/** Where the voice entry flow is. */
sealed interface VoiceState {
    /** Listening, or saving; nothing to show yet. */
    data object Working : VoiceState
    data class Saved(val entry: Entry) : VoiceState
    data class NotUnderstood(val heard: String) : VoiceState
    data class Error(val message: String) : VoiceState
}

private const val EXAMPLE = "“500 rupees expense for lunch”"

@Composable
fun VoiceResultDialog(
    state: VoiceState,
    onDone: () -> Unit,
    onUndo: () -> Unit,
    onFlipType: () -> Unit,
    onRetry: () -> Unit,
) {
    when (state) {
        VoiceState.Working -> Unit
        is VoiceState.Saved -> SavedDialog(state.entry, onDone, onUndo, onFlipType)
        is VoiceState.NotUnderstood -> AlertDialog(
            onDismissRequest = onDone,
            title = { Text("Couldn't find an amount") },
            text = {
                val heard = if (state.heard.isBlank()) "Nothing was heard." else "Heard: “${state.heard}”"
                Text("$heard\n\nTry something like $EXAMPLE.")
            },
            confirmButton = { TextButton(onClick = onRetry) { Text("Try again") } },
            dismissButton = { TextButton(onClick = onDone) { Text("Close") } },
        )
        is VoiceState.Error -> AlertDialog(
            onDismissRequest = onDone,
            title = { Text("Voice entry unavailable") },
            text = { Text(state.message) },
            confirmButton = { TextButton(onClick = onDone) { Text("OK") } },
        )
    }
}

@Composable
private fun SavedDialog(entry: Entry, onDone: () -> Unit, onUndo: () -> Unit, onFlipType: () -> Unit) {
    val isExpense = entry.type == EntryType.EXPENSE
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(if (isExpense) "Expense saved" else "Cash in saved") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    (if (isExpense) "−" else "+") + Money.format(entry.amountMinor),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isExpense) MaterialTheme.colorScheme.error else incomeColor(),
                )
                Text(listOf(entry.category, entry.note).filter { it.isNotBlank() }.joinToString(" · "))
                TextButton(onClick = onFlipType) {
                    Text(if (isExpense) "Make it Cash in" else "Make it Spent")
                }
            }
        },
        confirmButton = { TextButton(onClick = onDone) { Text("Done") } },
        dismissButton = { TextButton(onClick = onUndo) { Text("Undo") } },
    )
}
