package dev.ankanbera.berafall.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.ankanbera.berafall.R
import dev.ankanbera.berafall.core.model.SttEngineChoice
import dev.ankanbera.berafall.core.model.UserSettings
import dev.ankanbera.berafall.core.safety.SafetyGuard

@Composable
fun SettingsScreen(
    settings: UserSettings,
    usedModelBytes: Long,
    availableBytes: Long,
    onSelectStt: (SttEngineChoice) -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onUpdateWakePhrase: (String) -> Unit,
    onSetBatterySaver: (Boolean) -> Unit,
    onAddBlockedPackage: (String) -> Unit,
    onRemoveBlockedPackage: (String) -> Unit,
    onBack: () -> Unit,
    onOpenModeManager: () -> Unit,
    onOpenPermissions: () -> Unit
) {
    var wakeDraft by remember(settings.wakeWord) { mutableStateOf(settings.wakeWord) }
    var pkgDraft by remember { mutableStateOf("") }

    val usedGb = String.format("%.2f GB", usedModelBytes / (1024.0 * 1024.0 * 1024.0))
    val freeGb = String.format("%.2f GB", availableBytes / (1024.0 * 1024.0 * 1024.0))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.displayLarge)

        // Wake Word
        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Wake Up Word (2-Layer VAD + KWS)", style = MaterialTheme.typography.titleMedium)
                    Switch(
                        checked = settings.wakeWordEnabled,
                        onCheckedChange = onToggleWakeWord
                    )
                }
                OutlinedTextField(
                    value = wakeDraft,
                    onValueChange = { wakeDraft = it },
                    label = { Text("Wake Word (BeraFall, Nova, Jarvis, Hey Bera)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Button(onClick = { onUpdateWakePhrase(wakeDraft) }) {
                    Text("Save Wake Word")
                }
            }
        }

        // STT Engine choice (A vs B)
        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Voice Input (STT)", style = MaterialTheme.typography.titleMedium)
                SttEngineChoice.entries.forEach { choice ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        RadioButton(
                            selected = settings.sttEngine == choice,
                            onClick = { onSelectStt(choice) }
                        )
                        Column {
                            Text(choice.displayName, style = MaterialTheme.typography.bodyLarge)
                            Text(choice.sizeHint, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // Battery Saver
        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Battery Saver", style = MaterialTheme.typography.titleMedium)
                    Text("LLM শুধু Wake Word মিললেই লোড হবে।", style = MaterialTheme.typography.bodyMedium)
                }
                Switch(
                    checked = settings.batterySaverMode,
                    onCheckedChange = onSetBatterySaver
                )
            }
        }

        // Blocked Apps & Privacy
        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Blocked Apps & Privacy", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Core blocked apps: ${SafetyGuard.defaultBlockedPackages.size} (UPI, Banking, Password Managers). " +
                        "isPassword(), CAPTCHA, OTP ও PIN হার্ড-ব্লকড। Wake Word ছাড়া কোনো অডিও সেভ বা সার্ভারে যায় না।",
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = pkgDraft,
                        onValueChange = { pkgDraft = it },
                        label = { Text("Custom package (e.g. com.example.bank)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Button(onClick = {
                        onAddBlockedPackage(pkgDraft)
                        pkgDraft = ""
                    }) { Text("Add") }
                }
                settings.customBlockedPackages.forEach { pkg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(pkg, style = MaterialTheme.typography.labelMedium)
                        OutlinedButton(onClick = { onRemoveBlockedPackage(pkg) }) {
                            Text("Remove")
                        }
                    }
                }
            }
        }

        // Model Manager & Permissions
        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Model Storage", style = MaterialTheme.typography.titleMedium)
                Text("ব্যবহৃত: $usedGb • খালি: $freeGb", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onOpenModeManager, modifier = Modifier.weight(1f)) {
                        Text("Model Manager")
                    }
                    OutlinedButton(onClick = onOpenPermissions, modifier = Modifier.weight(1f)) {
                        Text("Permissions")
                    }
                }
            }
        }

        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back")
        }
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.footer_credit),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
