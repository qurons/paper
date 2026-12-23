package com.foliomind.onboarding.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.foliomind.locale.AppLocale
import com.foliomind.locale.AppLocales

/**
 * First-launch searchable language selector (docs 29 §3-4, Epic H2 P0). Native names are shown
 * first; search matches both native and English names. RTL locales are indicated.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSelectorScreen(
    selected: AppLocale,
    onSelect: (AppLocale) -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    val results = remember(query) { AppLocales.search(query) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Text(
            "Select your language",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            "Tilni tanlang · Выберите язык · Idioma",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search languages") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(results, key = { it.tag }) { locale ->
                FilterChip(
                    selected = locale.tag == selected.tag,
                    onClick = { onSelect(locale) },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text(
                            text = buildString {
                                append(locale.nativeName)
                                append("  ·  ")
                                append(locale.englishName)
                                if (locale.isRtl) append("  (RTL)")
                            },
                            textAlign = TextAlign.Start
                        )
                    }
                )
            }
        }
        Button(
            onClick = onContinue,
            enabled = results.isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally)
        ) {
            Text("Continue")
        }
    }
}
