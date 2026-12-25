package dev.ankanbera.berafall.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.ankanbera.berafall.R
import dev.ankanbera.berafall.accessibility.BeraFallAccessibilityService
import dev.ankanbera.berafall.core.model.UserSettings
import dev.ankanbera.berafall.engine.voice.WakeWordForegroundService
import dev.ankanbera.berafall.ui.theme.SkyBlueTint

@Composable
fun HomeScreen(
    settings: UserSettings,
    statusBanner: String?,
    onListenClick: () -> Unit,
    onPreviewOverlay: () -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPermissions: () -> Unit,
    onClearBanner: () -> Unit
) {
    val a11yConnected by BeraFallAccessibilityService.isConnected.collectAsState()
    val wakeRunning by WakeWordForegroundService.isRunning.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_berafall_logo),
                    contentDescription = stringResource(R.string.app_name),
                    tint = Color.Unspecified,
                    modifier = Modifier.size(32.dp)
                )
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                AssistChip(onClick = onOpenSettings, label = { Text(settings.selectedMode.title) })
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Settings")
                }
            }
        }

        if (!a11yConnected) {
            Spacer(Modifier.height(10.dp))
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = SkyBlueTint),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Overlay চালু করতে Accessibility অন করুন", modifier = Modifier.weight(1f))
                    Button(onClick = onOpenPermissions) { Text("চালু করো") }
                }
            }
        }

        if (!statusBanner.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            AssistChip(onClick = onClearBanner, label = { Text(statusBanner) })
        }

        Spacer(Modifier.weight(1f))
        FilledIconButton(
            onClick = onListenClick,
            shape = CircleShape,
            modifier = Modifier.size(96.dp)
        ) {
            Icon(Icons.Rounded.Mic, contentDescription = "Listen", modifier = Modifier.size(44.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.listening_status), style = MaterialTheme.typography.titleMedium)
        Text("বলুন, কি করতে হবে?", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onPreviewOverlay) {
                Text("Pointer & Highlight দেখো")
            }
        }
        Spacer(Modifier.height(12.dp))
        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Wake Word: \"${settings.wakeWord}\"", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (wakeRunning) "Background VAD চালু আছে" else "বন্ধ আছে",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Switch(checked = settings.wakeWordEnabled, onCheckedChange = onToggleWakeWord)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(onClick = { BeraFallAccessibilityService.instance?.runTextCommand("WhatsApp খোলো") }, label = { Text("WhatsApp খোলো") })
            AssistChip(onClick = { BeraFallAccessibilityService.instance?.runTextCommand("Chrome খোলো") }, label = { Text("Chrome খোলো") })
        }
        Spacer(Modifier.weight(1f))
        Text(
            stringResource(R.string.footer_credit),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
