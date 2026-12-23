package com.foliomind.feature.subscription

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.foliomind.core.network.EntitlementDto
import com.foliomind.design.FolioColors

/** Paywall (docs 30): current plan, Pro $1/mo, Premium $10/yr, restore, ad-free benefit. */
@Composable
fun PaywallScreen(
    entitlement: EntitlementDto?,
    busy: Boolean,
    error: String?,
    onPurchase: (productId: String) -> Unit,
    onRestore: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Back") }
            Text("Subscription", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        }
        Text(
            "Current plan: ${entitlement?.tier ?: "FREE"}${if (entitlement?.adFree == true) " · ad-free" else ""}",
            style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface
        )

        PlanCard("Pro", "$1 / month", "Ad-free + higher AI/translation limits",
            enabled = !busy, onClick = { onPurchase("pro_monthly") })
        PlanCard("Premium", "$10 / year", "Ad-free, best value vs 12× Pro",
            enabled = !busy, onClick = { onPurchase("premium_yearly") })

        OutlinedButton(onClick = onRestore, enabled = !busy) { Text("Restore purchases") }

        if (busy) CircularProgressIndicator(Modifier.height(28.dp))
        error?.let { Text(it, color = FolioColors.Error, style = MaterialTheme.typography.bodyMedium) }
        Spacer(Modifier.height(8.dp))
        Text(
            "Prices are planning baselines and may vary by store, tax and region. Cancel anytime in Google Play.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PlanCard(name: String, price: String, benefit: String, enabled: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium).padding(16.dp)
    ) {
        Text(name, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        Text(price, style = MaterialTheme.typography.titleMedium, color = FolioColors.Primary)
        Text(benefit, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Button(onClick = onClick, enabled = enabled) { Text("Choose $name") }
    }
}
