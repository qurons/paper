package com.foliomind.feature.settings

import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.foliomind.core.network.ConsentStatus
import com.foliomind.core.network.UsageDto
import com.foliomind.design.FolioColors

/** Profile / settings (docs 26 §4.11): AI-processing consent controls + transparent usage. */
@Composable
fun SettingsScreen(
    consent: ConsentStatus,
    usage: UsageDto?,
    error: String?,
    accountMessage: String? = null,
    isDark: Boolean = false,
    onToggleDark: (Boolean) -> Unit = {},
    onAiConsent: (Boolean) -> Unit,
    onTranslationConsent: (Boolean) -> Unit,
    onManageSubscription: () -> Unit,
    onLogout: () -> Unit,
    onExport: () -> Unit = {},
    onDeleteAccount: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)

        SectionCard("AI processing") {
            ConsentRow(
                title = "Cloud AI processing",
                subtitle = "Allow sending document text to a provider for summaries and answers.",
                checked = consent.aiProcessing,
                onChecked = onAiConsent
            )
            ConsentRow(
                title = "Document translation",
                subtitle = "Allow sending text to a provider for translation.",
                checked = consent.translation,
                onChecked = onTranslationConsent
            )
        }

        if (usage != null) {
            SectionCard("Usage") {
                Text("Plan: ${usage.tier}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(6.dp))
                Text("AI today: ${usage.aiUsedToday} / ${usage.aiLimitPerDay}",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Translation this month: ${usage.translationUnitsThisMonth} / ${usage.translationLimitPerMonth}",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        error?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = FolioColors.Error)
        }

        SectionCard("Appearance") {
            ConsentRow(
                title = "Dark theme",
                subtitle = "Follows the system by default; toggle to override.",
                checked = isDark,
                onChecked = onToggleDark
            )
        }

        SectionCard("Account") {
            Button(onClick = onManageSubscription, modifier = Modifier.fillMaxWidth()) { Text("Manage subscription") }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onExport, modifier = Modifier.fillMaxWidth()) { Text("Export my data") }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onDeleteAccount, modifier = Modifier.fillMaxWidth()) { Text("Delete account") }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text("Log out") }
            accountMessage?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Text(
            "Your documents are never used for ad targeting or model training without explicit opt-in.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
            .padding(16.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun ConsentRow(title: String, subtitle: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(0.dp))
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}
