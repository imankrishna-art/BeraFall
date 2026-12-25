package dev.ankanbera.berafall.ui.screens

import android.Manifest
import android.os.Build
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.ankanbera.berafall.core.permissions.PermissionStatusHelper
import dev.ankanbera.berafall.ui.theme.SkyBlueTint

@Composable
fun PermissionsScreen(
    onBack: () -> Unit,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var status by remember { mutableStateOf(PermissionStatusHelper.snapshot(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                status = PermissionStatusHelper.snapshot(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        status = PermissionStatusHelper.snapshot(context)
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        status = PermissionStatusHelper.snapshot(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Permissions Setup", style = MaterialTheme.typography.displayLarge)
        Text(
            "কোনো READ_SMS, NotificationListener বা SYSTEM_ALERT_WINDOW পারমিশন নেওয়া হয় না।",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        PermissionActionCard(
            title = "Accessibility Service",
            summary = "স্ক্রিন কন্ট্রোল পড়া ও TYPE_ACCESSIBILITY_OVERLAY বাবল/পয়েন্টার দেখানোর জন্য।",
            granted = status.accessibilityEnabled,
            actionLabel = "Settings খোলো",
            onAction = { PermissionStatusHelper.openAccessibilitySettings(context) }
        )

        PermissionActionCard(
            title = "Microphone",
            summary = "বাংলা Voice কমান্ড ও 2-Layer Wake Word (VAD + KWS) এর জন্য।",
            granted = status.microphoneGranted,
            actionLabel = "Allow Mic",
            onAction = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
        )

        PermissionActionCard(
            title = "Notifications",
            summary = "Android 14+ এ ব্যাকগ্রাউন্ড Wake Word চালু রাখতে স্থায়ী নোটিফিকেশন দরকার।",
            granted = status.notificationsGranted,
            actionLabel = "Allow",
            onAction = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    PermissionStatusHelper.openNotificationSettings(context)
                }
            }
        )

        PermissionActionCard(
            title = "Battery Optimization",
            summary = "ঐচ্ছিক — ব্যাকগ্রাউন্ড Wake Word লিসেনার যেন ফোন বন্ধ না করে দেয়।",
            granted = status.batteryOptimizationIgnored,
            actionLabel = "Exempt করো",
            onAction = { PermissionStatusHelper.requestIgnoreBatteryOptimization(context) }
        )

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                Text("Back")
            }
            Button(onClick = onContinue, modifier = Modifier.weight(1f)) {
                Text("Next: Choose Mode")
            }
        }
    }
}

@Composable
private fun PermissionActionCard(
    title: String,
    summary: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (granted) SkyBlueTint else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(summary, style = MaterialTheme.typography.bodyMedium)
            }
            if (granted) {
                Text("চালু / On", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            } else {
                Button(onClick = onAction) { Text(actionLabel) }
            }
        }
    }
}
