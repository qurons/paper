package com.foliomind.feature.documentdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.foliomind.design.FolioColors
import com.foliomind.feature.library.DocumentUiModel

enum class DetailTab { OVERVIEW, PAGES, AI_INSIGHTS, ACTIVITY }

/** A grounded AI answer with a page citation (docs 26 §4.7). */
data class AiAnswer(val text: String, val page: Int)

/**
 * Document detail / viewer (docs 26 §4.7): tabs Overview, Pages, AI Insights, Activity and a
 * contextual action row. AI answers cite a page; tapping a citation would open that page region.
 */
@Composable
fun DocumentDetailScreen(
    document: DocumentUiModel,
    summary: String?,
    answers: List<AiAnswer>,
    tags: List<com.foliomind.core.network.TagDto> = emptyList(),
    processing: com.foliomind.core.network.ProcessingStatusDto? = null,
    onBack: () -> Unit,
    onSummarize: () -> Unit,
    onAsk: () -> Unit,
    onTranslate: () -> Unit,
    onExport: () -> Unit,
    onAddTag: (String) -> Unit = {},
    onRemoveTag: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var tab by remember { mutableStateOf(DetailTab.OVERVIEW) }

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("‹", style = MaterialTheme.typography.headlineMedium, color = FolioColors.Primary,
                modifier = Modifier.clickable { onBack() })
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(document.title, style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface)
                Text("${document.pageCount} pages", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        ActionRow(onSummarize, onAsk, onTranslate, onExport)

        TagsSection(tags, onAddTag, onRemoveTag)

        TabRow(
            selectedTabIndex = tab.ordinal,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            DetailTab.entries.forEach { t ->
                Tab(
                    selected = tab == t,
                    onClick = { tab = t },
                    text = { Text(t.label()) }
                )
            }
        }

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tab) {
                DetailTab.OVERVIEW -> Overview(document, summary, processing)
                DetailTab.PAGES -> Pages(document)
                DetailTab.AI_INSIGHTS -> AiInsights(answers)
                DetailTab.ACTIVITY -> Activity(document)
            }
        }
    }
}

@Composable
private fun ActionRow(onSummarize: () -> Unit, onAsk: () -> Unit, onTranslate: () -> Unit, onExport: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ActionButton("Summarize", onSummarize)
        ActionButton("Ask", onAsk)
        ActionButton("Translate", onTranslate)
        ActionButton("Export", onExport)
    }
}

@Composable
private fun ActionButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(FolioColors.SoftAccent, MaterialTheme.shapes.small)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = FolioColors.Primary)
    }
}

@Composable
private fun Overview(doc: DocumentUiModel, summary: String?, processing: com.foliomind.core.network.ProcessingStatusDto?) {
    Text("Overview", style = MaterialTheme.typography.titleMedium)
    Text("Type: ${doc.fileType}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (processing != null && !processing.terminal) {
        Text("Processing… ${processing.progress}% (${processing.status})",
            style = MaterialTheme.typography.bodyMedium, color = FolioColors.Info)
    }
    if (summary.isNullOrBlank()) {
        Text("No summary yet. Tap Summarize to generate one grounded in this document.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        Text(summary, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun Pages(doc: DocumentUiModel) {
    Text("Pages", style = MaterialTheme.typography.titleMedium)
    repeat(doc.pageCount.coerceAtMost(6)) { i ->
        Box(
            Modifier.fillMaxWidth().height(120.dp)
                .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium),
            contentAlignment = Alignment.Center
        ) { Text("Page ${i + 1}", color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun AiInsights(answers: List<AiAnswer>) {
    Text("AI Insights", style = MaterialTheme.typography.titleMedium)
    if (answers.isEmpty()) {
        Text("Ask a question — answers cite the supporting page.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    answers.forEach { a ->
        Column(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium).padding(14.dp)
        ) {
            Text(a.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(6.dp))
            Text("Source: page ${a.page}", style = MaterialTheme.typography.labelLarge, color = FolioColors.Info)
        }
    }
}

@Composable
private fun Activity(doc: DocumentUiModel) {
    Text("Activity", style = MaterialTheme.typography.titleMedium)
    listOf("Imported", "OCR complete", "Ready").forEach {
        Text("• $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun DetailTab.label() = when (this) {
    DetailTab.OVERVIEW -> "Overview"
    DetailTab.PAGES -> "Pages"
    DetailTab.AI_INSIGHTS -> "AI"
    DetailTab.ACTIVITY -> "Activity"
}

@Composable
private fun TagsSection(
    tags: List<com.foliomind.core.network.TagDto>,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Text("Tags", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.OutlinedTextField(
                value = input, onValueChange = { input = it }, singleLine = true,
                placeholder = { Text("Add tag") }, modifier = Modifier.weight(1f)
            )
            androidx.compose.material3.Button(onClick = { onAddTag(input); input = "" }) { Text("Add") }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tags.forEach { t ->
                androidx.compose.material3.AssistChip(
                    label = { Text(t.name) },
                    onClick = { onRemoveTag(t.id) }
                )
            }
            if (tags.isEmpty()) Text("No tags", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
