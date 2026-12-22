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
import com.foliomind.onboarding.OnboardingCopy
import com.foliomind.onboarding.OnboardingStep
import com.foliomind.onboarding.ui.LanguageSelectorScreen
import com.foliomind.onboarding.ui.OnboardingScreen

/**
 * Root composable for the first-launch experience: language selection, then the onboarding flow,
 * then a placeholder home. In production this is replaced by bottom navigation (docs 26 §3).
 */
@Composable
fun App() {
    FolioTheme {
        var step by remember { mutableStateOf(OnboardingStep.LANGUAGE) }
        var selectedLocale by remember { mutableStateOf(com.foliomind.locale.AppLocales.default) }
        var page by remember { mutableStateOf(0) }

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
                    title = content.title,
                    body = content.body,
                    page = flow.size,
                    pageCount = flow.size + 1,
                    isLast = true,
                    onNext = { step = OnboardingStep.LANGUAGE /* -> open Home / sign-in */ },
                    onSkip = { step = OnboardingStep.LANGUAGE }
                )
            }
            else -> {
                val content = OnboardingCopy.forStep(step)
                val currentIndex = flow.indexOf(step).coerceAtLeast(0)
                OnboardingScreen(
                    title = content.title,
                    body = content.body,
                    page = currentIndex,
                    pageCount = flow.size + 1,
                    isLast = false,
                    onNext = {
                        val next = flow.getOrNull(currentIndex + 1) ?: OnboardingStep.PRIVACY
                        step = next
                    },
                    onSkip = { step = OnboardingStep.LANGUAGE }
                )
            }
        }
    }
}
