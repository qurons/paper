package com.foliomind.feature.import

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.foliomind.design.FolioColors

/** Import screen (docs 26 §4.5): system file picker entry, progress, duplicate/error states. */
@Composable
fun ImportScreen(
    state: ImportState,
    progressPercent: Int? = null,
    onPickFile: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Import a document", style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text("PDF, JPEG or PNG · up to 50 MB", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))

        when (state) {
            ImportState.Idle -> Button(onClick = onPickFile) { Text("Choose file") }
            is ImportState.Uploading -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(Modifier.size(36.dp))
                Spacer(Modifier.height(12.dp))
                Text("Uploading ${state.fileName}…", style = MaterialTheme.typography.bodyMedium)
            }
            is ImportState.Success -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Imported. Processing started.", style = MaterialTheme.typography.titleMedium,
                    color = FolioColors.Success)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (progressPercent != null && progressPercent < 100) "Processing… $progressPercent%" else "Ready to view",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onDone) { Text("Back to Documents") }
            }
            is ImportState.Error -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(state.message, style = MaterialTheme.typography.bodyLarge, color = FolioColors.Error,
                    textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = onPickFile) { Text("Try again") }
            }
        }
    }
}
