package com.foliomind.onboarding

import com.foliomind.locale.AppLocale
import com.foliomind.locale.AppLocales

/**
 * First-launch flow (docs 29 §3): language selection happens BEFORE onboarding and is persisted
 * locally (before sign-in). Default target is five screens; screens 3 and 4 may be combined.
 */
enum class OnboardingStep {
    LANGUAGE,
    WELCOME,
    WORKSPACE,
    AI_TRANSLATION,
    PRIVACY
}

data class OnboardingContent(val title: String, val body: String)

/**
 * Placeholder copy. Real UI strings will come from 27 locale resource sets with a completeness
 * check in CI (docs 29 §5). Kept here so the flow is navigable before localisation lands.
 */
object OnboardingCopy {

    fun forStep(step: OnboardingStep): OnboardingContent = when (step) {
        OnboardingStep.LANGUAGE -> OnboardingContent("Choose your language", "Select the app language. You can change it later in Settings.")
        OnboardingStep.WELCOME -> OnboardingContent("Your Documents. Understood.", "Capture, organise and understand your files in one private workspace.")
        OnboardingStep.WORKSPACE -> OnboardingContent("A smart document workspace", "Import or scan, run OCR, and search across everything you store.")
        OnboardingStep.AI_TRANSLATION -> OnboardingContent("AI understanding & translation", "Get grounded summaries and answers, and translate documents while preserving layout.")
        OnboardingStep.PRIVACY -> OnboardingContent("Private and under your control", "You decide what is processed in the cloud. Export or delete your data at any time.")
    }

    /** Ordered onboarding screens shown after the language choice. */
    val flow: List<OnboardingStep> = listOf(
        OnboardingStep.WELCOME,
        OnboardingStep.WORKSPACE,
        OnboardingStep.AI_TRANSLATION,
        OnboardingStep.PRIVACY
    )
}

/**
 * Holds first-run state. Language is chosen before onboarding and remembered across screens.
 * A production build persists this to platform secure storage before authentication (docs 29 §5).
 */
class OnboardingState(
    var selectedLocale: AppLocale = AppLocales.default,
    var step: OnboardingStep = OnboardingStep.LANGUAGE,
    var page: Int = 0,
    var completed: Boolean = false
)
