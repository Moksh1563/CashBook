package app.cashbook

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import app.cashbook.data.AppDatabase
import app.cashbook.data.Categories
import app.cashbook.data.Entry
import app.cashbook.data.EntryType
import app.cashbook.domain.VoicePhraseParser
import app.cashbook.ui.CashBookTheme
import app.cashbook.ui.VoiceResultDialog
import app.cashbook.ui.VoiceState
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Adds an entry from one spoken sentence, without opening the main screen.
 *
 * Two ways in:
 * - Deep link `cashbook://add?text=500 rupees expense for lunch` (used by the Bixby capsule).
 * - The mic button in the app, which starts the phone's speech recognizer first.
 *
 * The entry is saved immediately and a dialog offers Undo.
 */
class VoiceEntryActivity : ComponentActivity() {

    private val dao by lazy { AppDatabase.get(this).entryDao() }
    private var state by mutableStateOf<VoiceState>(VoiceState.Working)

    /** True while the speech recognizer is open; its result is re-delivered after recreation. */
    private var listening = false

    /** The sentence the current entry came from, used to re-pick the category when flipping type. */
    private var lastText: String? = null

    private val speech = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        listening = false
        val text = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (result.resultCode == RESULT_OK && !text.isNullOrBlank()) handleText(text) else finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CashBookTheme {
                VoiceResultDialog(
                    state = state,
                    onDone = ::finish,
                    onUndo = ::undo,
                    onFlipType = ::flipType,
                    onRetry = ::startListening,
                )
            }
        }
        if (savedInstanceState == null) handleIntent(intent) else restore(savedInstanceState)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_LISTENING, listening)
        outState.putString(KEY_TEXT, lastText)
        when (val current = state) {
            is VoiceState.Saved -> outState.putLong(KEY_SAVED_ID, current.entry.id)
            is VoiceState.NotUnderstood -> outState.putString(KEY_HEARD, current.heard)
            else -> Unit
        }
    }

    /** Rebuilds the dialog after recreation or process death, so no invisible window is left behind. */
    private fun restore(saved: Bundle) {
        listening = saved.getBoolean(KEY_LISTENING)
        lastText = saved.getString(KEY_TEXT)
        val savedId = saved.getLong(KEY_SAVED_ID, NO_ID)
        val heard = saved.getString(KEY_HEARD)
        when {
            savedId != NO_ID -> lifecycleScope.launch {
                val entry = dao.findById(savedId)
                if (entry != null) state = VoiceState.Saved(entry) else finish()
            }
            heard != null -> state = VoiceState.NotUnderstood(heard)
            listening -> Unit // The recognizer result will arrive in the callback.
            else -> finish()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        val data = intent.data
        if (data?.scheme == DEEP_LINK_SCHEME) {
            val text = data.getQueryParameter("text")?.take(MAX_TEXT_LENGTH)
            if (text.isNullOrBlank()) state = VoiceState.NotUnderstood("") else handleText(text)
        } else {
            startListening()
        }
    }

    private fun startListening() {
        state = VoiceState.Working
        val request = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, SPEECH_LANGUAGE)
            .putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.voice_prompt))
        try {
            speech.launch(request)
            listening = true
        } catch (e: ActivityNotFoundException) {
            state = VoiceState.Error(getString(R.string.voice_unavailable))
        }
    }

    private fun handleText(text: String) {
        lastText = text
        val parsed = VoicePhraseParser.parse(text)
        if (parsed == null) {
            state = VoiceState.NotUnderstood(text)
            return
        }
        val entry = Entry(
            type = parsed.type,
            amountMinor = parsed.amountMinor,
            category = parsed.category,
            note = parsed.note,
            timestamp = System.currentTimeMillis(),
        )
        lifecycleScope.launch {
            val id = dao.insert(entry)
            state = VoiceState.Saved(entry.copy(id = id))
        }
    }

    /** Switches the saved entry between Spent and Cash in, re-picking its category for the new type. */
    private fun flipType() {
        val saved = (state as? VoiceState.Saved)?.entry ?: return
        val newType = if (saved.type == EntryType.EXPENSE) EntryType.CASH_IN else EntryType.EXPENSE
        val category = lastText?.let { VoicePhraseParser.parse(it, newType)?.category }
            ?: saved.category.takeIf { it in Categories.forType(newType) }
            ?: FALLBACK_CATEGORY
        val updated = saved.copy(type = newType, category = category)
        lifecycleScope.launch {
            withContext(NonCancellable) { dao.upsert(updated) }
            state = VoiceState.Saved(updated)
        }
    }

    private fun undo() {
        val saved = (state as? VoiceState.Saved)?.entry ?: return finish()
        lifecycleScope.launch {
            // Finish the delete even if the activity is destroyed right after the tap.
            withContext(NonCancellable) { dao.delete(saved) }
            finish()
        }
    }

    companion object {
        const val DEEP_LINK_SCHEME = "cashbook"
        private const val SPEECH_LANGUAGE = "en-IN"
        private const val MAX_TEXT_LENGTH = 200
        private const val NO_ID = -1L
        private const val KEY_LISTENING = "listening"
        private const val KEY_SAVED_ID = "savedId"
        private const val KEY_HEARD = "heard"
        private const val KEY_TEXT = "text"
        private const val FALLBACK_CATEGORY = "Other"

        /** Opens the voice entry flow with the microphone. */
        fun listenIntent(context: Context) = Intent(context, VoiceEntryActivity::class.java)
    }
}
