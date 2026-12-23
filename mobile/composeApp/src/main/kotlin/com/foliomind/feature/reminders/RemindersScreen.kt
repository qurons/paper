package com.foliomind.feature.reminders

import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.foliomind.core.network.ReminderDto
import com.foliomind.design.FolioColors

@Composable
fun RemindersScreen(
    items: List<ReminderDto>,
    error: String?,
    onCreate: (title: String, dueAtIso: String) -> Unit,
    onComplete: (id: String) -> Unit,
    onDelete: (id: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var title by remember { mutableStateOf("") }
    var due by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp)) {
        Text("Reminders", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(value = title, onValueChange = { title = it }, singleLine = true,
            label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(value = due, onValueChange = { due = it }, singleLine = true,
            label = { Text("Due (YYYY-MM-DDTHH:MM:SSZ)") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Button(onClick = { onCreate(title, due); title = ""; due = "" }, modifier = Modifier.fillMaxWidth()) { Text("Add reminder") }
        error?.let { Spacer(Modifier.height(6.dp)); Text(it, color = FolioColors.Error, style = MaterialTheme.typography.bodySmall) }
        Spacer(Modifier.height(12.dp))

        if (items.isEmpty()) {
            Text("No reminders yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items) { r -> ReminderRow(r, onComplete, onDelete) }
            }
        }
    }
}

@Composable
private fun ReminderRow(r: ReminderDto, onComplete: (String) -> Unit, onDelete: (String) -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium).padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(r.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f))
            Text(r.status, style = MaterialTheme.typography.labelLarge,
                color = if (r.status == "COMPLETED") FolioColors.Success else FolioColors.Info)
        }
        Text("Due ${r.dueAt.substringBefore('T')}", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (r.status != "COMPLETED") TextButton(onClick = { onComplete(r.id) }) { Text("Complete") }
            OutlinedButton(onClick = { onDelete(r.id) }) { Text("Delete") }
        }
    }
}
