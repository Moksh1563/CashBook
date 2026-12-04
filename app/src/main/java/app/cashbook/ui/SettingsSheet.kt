package app.cashbook.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Settings: currently just the app lock switch. Turning it on or off asks for unlock first. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(appLockEnabled: Boolean, onAppLockChange: (Boolean) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(bottom = 32.dp)) {
            Text(
                "Settings",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            ListItem(
                leadingContent = { Icon(Icons.Filled.Lock, contentDescription = null) },
                headlineContent = { Text("App lock") },
                supportingContent = {
                    Text(
                        "Ask for fingerprint, face or screen lock when opening Cash Book. " +
                            "Locks again after 30 seconds away. Also hides the app in recent apps.",
                    )
                },
                trailingContent = { Switch(checked = appLockEnabled, onCheckedChange = onAppLockChange) },
            )
        }
    }
}
