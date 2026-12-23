package com.foliomind

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.foliomind.design.FolioTheme
import com.foliomind.feature.documentdetail.AiAnswer
import com.foliomind.feature.documentdetail.DocumentDetailScreen
import com.foliomind.feature.library.DocumentUiModel
import com.foliomind.feature.library.LibraryScreen
import com.foliomind.feature.library.ProcessingStatus
import com.foliomind.onboarding.OnboardingCopy
import com.foliomind.onboarding.OnboardingStep
import com.foliomind.onboarding.ui.LanguageSelectorScreen
import com.foliomind.onboarding.ui.OnboardingScreen

/**
 * Root composable: first-launch (language → onboarding), then the document workspace with a
 * Library → Document detail flow. Bottom navigation (docs 26 §3) is a tracked follow-up; this
 * wires the two requested feature modules.
 */
@Composable
fun App() {
    FolioTheme {
        var step by remember { mutableStateOf(OnboardingStep.LANGUAGE) }
        var selectedLocale by remember { mutableStateOf(com.foliomind.locale.AppLocales.default) }
        var page by remember { mutableStateOf(0) }
        var entered by remember { mutableStateOf(false) }

        if (entered) {
            Workspace()
            return@FolioTheme
        }

        val flow = OnboardingCopy.flow
        when (step) {
            OnboardingStep.LANGUAGE -> LanguageSelectorScreen(
                selected = selectedLocale,
                onSelect = { selectedLocale = it },
                onContinue = { step = OnboardingStep.WELCOME; page = 0 }
            )
            OnboardingStep.PRIVACY -> {
                val content = OnboardingCopy.forStep(OnboardingStep.PRIVACY)
                OnboardingScreen(
                    title = content.title, body = content.body,
                    page = flow.size, pageCount = flow.size + 1, isLast = true,
                    onNext = { entered = true }, onSkip = { entered = true }
                )
            }
            else -> {
                val content = OnboardingCopy.forStep(step)
                val currentIndex = flow.indexOf(step).coerceAtLeast(0)
                OnboardingScreen(
                    title = content.title, body = content.body,
                    page = currentIndex, pageCount = flow.size + 1, isLast = false,
                    onNext = { step = flow.getOrNull(currentIndex + 1) ?: OnboardingStep.PRIVACY },
                    onSkip = { entered = true }
                )
            }
        }
    }
}

@Composable
private fun Workspace() {
    // Placeholder data until the network layer is wired to the backend API.
    val documents = remember {
        listOf(
            DocumentUiModel("d1", "Car Warranty", "PDF", 3, "Today", ProcessingStatus.READY),
            DocumentUiModel("d2", "Electricity Bill", "JPG", 1, "Yesterday", ProcessingStatus.NEEDS_REVIEW),
            DocumentUiModel("d3", "Rental Agreement", "PDF", 8, "Mar 3", ProcessingStatus.PROCESSING)
        )
    }
    var query by remember { mutableStateOf("") }
    var openDoc by remember { mutableStateOf<DocumentUiModel?>(null) }

    val doc = openDoc
    if (doc == null) {
        LibraryScreen(
            documents = documents,
            query = query,
            onQueryChange = { query = it },
            onOpenDocument = { openDoc = it },
            onScan = {},
            onImport = {}
        )
    } else {
        DocumentDetailScreen(
            document = doc,
            summary = if (doc.status == ProcessingStatus.READY) "Warranty covers the drivetrain for 36 months from purchase." else null,
            answers = listOf(AiAnswer("Coverage ends 36 months after purchase.", 2)),
            onBack = { openDoc = null },
            onSummarize = {},
            onAsk = {},
            onTranslate = {},
            onExport = {}
        )
    }
}
