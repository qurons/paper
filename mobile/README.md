# FolioMind — Mobile (Kotlin Multiplatform / Compose)

Android-first, KMP-ready foundation (docs 07, 26, 29).

## Status

This is a **scaffold**, not yet a full build-verified app. It encodes the first-launch
experience and design system from the spec. The Android/iOS Gradle build has not been run in
this environment (heavy toolchain + SDK downloads); completing it is tracked in `TASKS.md`
(Epic A/C/H2).

## What's here

```text
composeApp/src/
  commonMain/kotlin/com/foliomind/
    design/            Premium Minimal tokens: Color.kt, Theme.kt (docs 26 §2)
    locale/            AppLocales.kt — the 27 launch locales (docs 29 §2)
    onboarding/        Onboarding.kt (flow/state) + ui/ screens (docs 29 §3)
    App.kt             First-launch: language selector → onboarding → placeholder home
  androidMain/         MainActivity + AndroidManifest.xml
  iosMain/             MainViewController (framework entry)
```

## Modules to add next (docs 07 §2)

`feature/auth`, `feature/home`, `feature/scanner`, `feature/import`, `feature/library`,
`feature/document-detail`, `feature/search`, `feature/assistant`, `feature/reminders`,
`feature/settings`, `feature/subscription`, `feature/translation`.

## Build (once toolchain is pinned)

```bash
./gradlew :composeApp:assembleDebug        # Android APK
```

## Notes

- Interface language (27 locales) is separate from document-translation language coverage.
- No camera/file permissions during onboarding; request contextually.
- Light theme first; dark theme after contrast validation (docs 26 §9).
- Strings are placeholders until the 27 locale resource sets + CI completeness check land.
