package dev.ankanbera.berafall.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.ankanbera.berafall.R
import dev.ankanbera.berafall.core.model.AssistantMode
import dev.ankanbera.berafall.data.models.DownloadState
import dev.ankanbera.berafall.ui.theme.SkyBlueTint

@Composable
fun ChooseModeScreen(
    selectedMode: AssistantMode,
    readyModes: Set<AssistantMode>,
    downloadState: DownloadState,
    availableBytes: Long,
    statusBanner: String?,
    onSelectMode: (AssistantMode) -> Unit,
    onStartDownload: (AssistantMode) -> Unit,
    onPauseDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onImportSaf: (AssistantMode, Uri, Boolean) -> Unit,
    onLoadModel: () -> Unit,
    onDeleteMode: (AssistantMode) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit
) {
    var pendingSafMode by remember { mutableStateOf(AssistantMode.LITE) }
    var pendingSafMmproj by remember { mutableStateOf(false) }

    val safLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportSaf(pendingSafMode, uri, pendingSafMmproj)
    }

    val freeGb = String.format("%.2f GB", availableBytes / (1024.0 * 1024.0 * 1024.0))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Text("Choose Your Mode", style = MaterialTheme.typography.displayLarge)
        Text(
            "কোনো API Key লাগবে না — সব Local LLM (llama.cpp)। খালি জায়গা: $freeGb (SAF কপিতে ২× জায়গা লাগতে পারে)।",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))

        when (downloadState) {
            is DownloadState.Downloading -> {
                val frac = if (downloadState.totalBytes > 0L) {
                    (downloadState.receivedBytes.toFloat() / downloadState.totalBytes.toFloat()).coerceIn(0f, 1f)
                } else 0f
                Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("চলছে: ${downloadState.fileName} (${(frac * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
                        LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onPauseDownload) { Text("Pause") }
                            OutlinedButton(onClick = onCancelDownload) { Text("Cancel") }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            is DownloadState.Verifying -> {
                Text("SHA-256 যাচাই হচ্ছে: ${downloadState.fileName}…", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(8.dp))
            }
            is DownloadState.Paused -> {
                Text("বিরতি: ${downloadState.fileName}", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(8.dp))
            }
            is DownloadState.Failed -> {
                Text(
                    downloadState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(8.dp))
            }
            else -> Unit
        }

        if (!statusBanner.isNullOrBlank()) {
            Text(statusBanner, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(AssistantMode.entries) { mode ->
                val active = mode == selectedMode
                val isReady = mode in readyModes
                Card(
                    onClick = { onSelectMode(mode) },
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (active) SkyBlueTint else MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (isReady) "${mode.title} ✓ Ready" else mode.title,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(mode.subtitle, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${mode.modelDisplayName} • ${mode.sizeLabel} • ${mode.recommendedRamGb} GB+ RAM",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (mode.requiresMmproj) {
                            Text(
                                "Paired mmproj download + SHA-256 verification required.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onStartDownload(mode) }) {
                                Text("Download Link")
                            }
                            OutlinedButton(onClick = {
                                pendingSafMode = mode
                                pendingSafMmproj = false
                                safLauncher.launch(arrayOf("*/*"))
                            }) {
                                Text("Folder থেকে Select করো")
                            }
                        }
                        if (mode.requiresMmproj) {
                            OutlinedButton(onClick = {
                                pendingSafMode = mode
                                pendingSafMmproj = true
                                safLauncher.launch(arrayOf("*/*"))
                            }) {
                                Text("mmproj ফাইল Select করো")
                            }
                        }
                        if (isReady) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    onSelectMode(mode)
                                    onLoadModel()
                                }) {
                                    Text("মডেল লোড করো")
                                }
                                OutlinedButton(onClick = { onDeleteMode(mode) }) {
                                    Text("Delete")
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("Back") }
            Button(onClick = onContinue, modifier = Modifier.weight(1f)) { Text("Continue") }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.organization_credit),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
