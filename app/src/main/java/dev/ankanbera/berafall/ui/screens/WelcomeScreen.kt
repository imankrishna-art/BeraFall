package dev.ankanbera.berafall.ui.screens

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.ankanbera.berafall.R
import dev.ankanbera.berafall.core.config.LanguageOption
import dev.ankanbera.berafall.ui.theme.SkyBlueTint

@Composable
fun WelcomeScreen(
    languages: List<LanguageOption>,
    selectedTag: String,
    onSelectLanguage: (String) -> Unit,
    onContinue: () -> Unit
) {
    val selected = languages.firstOrNull { it.tag == selectedTag } ?: languages.first()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_berafall_logo),
            contentDescription = stringResource(R.string.app_name),
            tint = androidx.compose.ui.graphics.Color.Unspecified
        )
        Spacer(Modifier.height(12.dp))
        Text("Welcome to BeraFall", style = MaterialTheme.typography.displayLarge)
        Text(
            stringResource(R.string.developer_credit),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            stringResource(R.string.organization_credit),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(16.dp))
        Text(
            "Select Language (${languages.size} languages)",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(languages, key = { it.tag }) { lang ->
                val isSelected = lang.tag == selectedTag
                Card(
                    onClick = { onSelectLanguage(lang.tag) },
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) SkyBlueTint else MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lang.nativeName, style = MaterialTheme.typography.titleMedium)
                            Text(lang.englishName, style = MaterialTheme.typography.bodyMedium)
                        }
                        RadioButton(selected = isSelected, onClick = { onSelectLanguage(lang.tag) })
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onContinue,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Continue in ${selected.nativeName}")
        }
    }
}
