package com.foliomind.feature.translation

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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.foliomind.core.network.TranslationJobDto
import com.foliomind.core.network.TranslationPageDto
import com.foliomind.design.FolioColors

/** Translation flow UI (docs 25 §6): options → progress → page/segment preview + correction → finalize. */
@Composable
fun TranslationScreen(
    job: TranslationJobDto?,
    pages: List<TranslationPageDto>,
    busy: Boolean,
    error: String?,
    onStart: (targetLanguage: String, mode: String) -> Unit,
    onCorrect: (segmentId: String, text: String) -> Unit,
    onFinalize: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val draft = remember { mutableStateMapOf<String, String>() }
    var target by remember { mutableStateOf("ru") }
    var mode by remember { mutableStateOf("LAYOUT_PRESERVING") }

    Column(
        modifier = modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Back") }
            Text("Translate", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        }

        if (job == null) {
            OutlinedTextField(value = target, onValueChange = { target = it }, label = { Text("Target language") }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModeChip("Preserve layout", mode == "LAYOUT_PRESERVING") { mode = "LAYOUT_PRESERVING" }
                ModeChip("Bilingual", mode == "BILINGUAL") { mode = "BILINGUAL" }
                ModeChip("Text-first", mode == "TEXT_FIRST") { mode = "TEXT_FIRST" }
            }
            Button(onClick = { onStart(target, mode) }, enabled = !busy) { Text("Translate") }
        } else {
            Text("Status: ${job.status} · ${job.progress}% · → ${job.targetLanguage}",
                style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            if (job.warnings.isNotEmpty()) {
                Text("Warnings: ${job.warnings.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall, color = FolioColors.Warning)
            }
            pages.forEach { page -> PageSection(page, draft, onCorrect) }
            Spacer(Modifier.height(4.dp))
            Button(onClick = onFinalize, enabled = !busy && job.status == "REVIEW_REQUIRED") { Text("Finalize") }
        }

        if (busy) CircularProgressIndicator(Modifier.height(28.dp))
        error?.let { Text(it, color = FolioColors.Error, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
private fun PageSection(page: TranslationPageDto, draft: MutableMap<String, String>, onCorrect: (String, String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text("Page ${page.pageNumber} · ${page.fidelityStatus ?: ""}",
            style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        page.segments.forEach { seg ->
            Column(
                Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium).padding(12.dp)
            ) {
                Text("Source", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(seg.sourceText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(6.dp))
                val current = draft[seg.segmentId] ?: seg.translatedText
                OutlinedTextField(value = current, onValueChange = { draft[seg.segmentId] = it }, label = { Text("Translation") })
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { onCorrect(seg.segmentId, draft[seg.segmentId] ?: seg.translatedText) }) { Text("Save") }
                    Text(seg.reviewStatus, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick) { Text(if (selected) "✓ $label" else label) }
}
