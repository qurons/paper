# FolioMind — Mobile (Android / Compose)

Android-first client (docs 07, 26, 29).

## Build status

**The Android debug build works on this machine** (verified):

```bash
cd mobile
./gradlew :composeApp:assembleDebug
# -> composeApp/build/outputs/apk/debug/composeApp-debug.apk
```

Proven toolchain (matches the reference project on this PC):
Gradle 9.3.1 · AGP 9.1.0 · Kotlin 2.2.10 · Compose BOM 2024.09.00 · compileSdk 36.1 · minSdk 24 · JDK 21.

> Note: AGP 9.x bundles Kotlin support, so the separate `org.jetbrains.kotlin.android` plugin must NOT
> be applied (it conflicts with AGP's `kotlin` extension).

## KMP / iOS status

The docs target Kotlin Multiplatform with shared iOS-ready domain/data layers. On Windows the iOS
targets cannot be built (Kotlin/Native for Apple needs macOS), so the module is currently a plain
Android Compose app with sources under `src/main/kotlin`. Reintroducing the KMP structure (shared
`commonMain`, iOS targets, Compose Multiplatform plugin) is tracked in `TASKS.md` and should be done
on a macOS host or when the CM/Kotlin/AGP version matrix is pinned.

## What's here

```text
composeApp/src/main/kotlin/com/foliomind/
  design/                 Premium Minimal tokens: Color.kt, Theme.kt (docs 26 §2)
  locale/                 AppLocales.kt — the 27 launch locales (docs 29 §2)
  onboarding/             Onboarding.kt + ui/ screens (docs 29 §3)
  feature/library/        DocumentUiModel.kt, LibraryScreen.kt (docs 26 §4.6)
  feature/documentdetail/ DocumentDetailScreen.kt — tabs + actions + citations (docs 26 §4.7)
  App.kt                  First-launch → Library → Document detail flow
  MainActivity.kt         Android entry
```

## Next (mobile)

- Wire the network layer (Ktor client) to the backend `/api/v1` (upload-intents, library, detail,
  assistant, translations, billing).
- Add remaining feature modules: scanner, import, search, assistant, reminders, settings, subscription, translation.
- Bottom navigation shell (docs 26 §3) and ViewModels + repository interfaces.
