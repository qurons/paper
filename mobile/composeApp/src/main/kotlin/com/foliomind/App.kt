package com.foliomind

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import com.foliomind.core.UiState
import com.foliomind.core.auth.AuthManager
import com.foliomind.core.auth.InMemoryTokenStore
import com.foliomind.core.auth.TokenStore
import com.foliomind.core.network.FolioApi
import com.foliomind.core.network.KtorFolioApi
import com.foliomind.design.FolioTheme
import com.foliomind.feature.auth.SignInScreen
import com.foliomind.feature.assistant.AssistantScreen
import com.foliomind.feature.assistant.AssistantViewModel
import com.foliomind.feature.documentdetail.DocumentDetailScreen
import com.foliomind.feature.documentdetail.DocumentDetailViewModel
import com.foliomind.feature.import.ImportScreen
import com.foliomind.feature.import.ImportViewModel
import com.foliomind.feature.library.DocumentUiModel
import com.foliomind.feature.library.LibraryScreen
import com.foliomind.feature.library.LibraryViewModel
import com.foliomind.feature.reminders.RemindersScreen
import com.foliomind.feature.reminders.RemindersViewModel
import com.foliomind.feature.search.SearchScreen
import com.foliomind.feature.search.SearchViewModel
import com.foliomind.feature.settings.SettingsScreen
import com.foliomind.feature.settings.SettingsViewModel
import com.foliomind.feature.subscription.PaywallScreen
import com.foliomind.feature.subscription.SubscriptionViewModel
import com.foliomind.feature.translation.TranslationScreen
import com.foliomind.feature.translation.TranslationViewModel
import com.foliomind.onboarding.OnboardingCopy
import com.foliomind.onboarding.OnboardingStep
import com.foliomind.onboarding.ui.LanguageSelectorScreen
import com.foliomind.onboarding.ui.OnboardingScreen

private enum class TopTab { LIBRARY, SEARCH, ASK, ACTIVITY, PROFILE }

/**
 * Root composable: first-launch (language → onboarding), then a 5-destination bottom-nav shell
 * (Documents, Search, Ask, Activity, Profile) plus pushed routes for Import, Document detail,
 * Translation and Paywall. Screens are wired to the backend via [FolioApi].
 */
@Composable
fun App() {
    val systemDark = isSystemInDarkTheme()
    var darkOverride by remember { mutableStateOf<Boolean?>(null) }
    val darkTheme = darkOverride ?: systemDark

    FolioTheme(darkTheme = darkTheme) {
        var step by remember { mutableStateOf(OnboardingStep.LANGUAGE) }
        var selectedLocale by remember { mutableStateOf(com.foliomind.locale.AppLocales.default) }
        var page by remember { mutableStateOf(0) }
        var entered by remember { mutableStateOf(false) }

        if (entered) {
            val tokenStore = remember { InMemoryTokenStore() }
            val api = remember(tokenStore) { KtorFolioApi(tokenProvider = { tokenStore.accessToken() ?: "dev-token" }) }
            var authed by remember { mutableStateOf(tokenStore.isAuthenticated()) }
            if (authed) {
                Shell(api, onLogout = { tokenStore.clear(); authed = false },
                    darkTheme = darkTheme, onToggleDark = { darkOverride = !darkTheme })
            } else {
                AuthGate(tokenStore, onSignedIn = { authed = true })
            }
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
                val c = OnboardingCopy.forStep(OnboardingStep.PRIVACY)
                OnboardingScreen(c.title, c.body, flow.size, flow.size + 1, true,
                    onNext = { entered = true }, onSkip = { entered = true })
            }
            else -> {
                val c = OnboardingCopy.forStep(step)
                val idx = flow.indexOf(step).coerceAtLeast(0)
                OnboardingScreen(c.title, c.body, idx, flow.size + 1, false,
                    onNext = { step = flow.getOrNull(idx + 1) ?: OnboardingStep.PRIVACY },
                    onSkip = { entered = true })
            }
        }
    }
}

@Composable
private fun Shell(api: FolioApi, onLogout: () -> Unit, darkTheme: Boolean, onToggleDark: (Boolean) -> Unit) {
    var tab by remember { mutableStateOf(TopTab.LIBRARY) }
    var openDoc by remember { mutableStateOf<DocumentUiModel?>(null) }
    var translatingDoc by remember { mutableStateOf<DocumentUiModel?>(null) }
    var showPaywall by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    val ioScope = rememberCoroutineScope()

    val libraryVm = remember { LibraryViewModel(api) }
    val searchVm = remember { SearchViewModel(api) }
    val assistantVm = remember { AssistantViewModel(api) }
    val importVm = remember { ImportViewModel(api) }
    val remindersVm = remember { RemindersViewModel(api) }
    val settingsVm = remember { SettingsViewModel(api) }

    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "document"
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull() ?: ByteArray(0)
            importVm.import(name, mime, bytes)
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = tab == TopTab.LIBRARY, onClick = { tab = TopTab.LIBRARY },
                    icon = { Text("Docs") }, label = { Text("Documents") })
                NavigationBarItem(selected = tab == TopTab.SEARCH, onClick = { tab = TopTab.SEARCH },
                    icon = { Text("🔍") }, label = { Text("Search") })
                NavigationBarItem(selected = tab == TopTab.ASK, onClick = { tab = TopTab.ASK },
                    icon = { Text("AI") }, label = { Text("Ask") })
                NavigationBarItem(selected = tab == TopTab.ACTIVITY, onClick = { tab = TopTab.ACTIVITY },
                    icon = { Text("⏰") }, label = { Text("Activity") })
                NavigationBarItem(selected = tab == TopTab.PROFILE, onClick = { tab = TopTab.PROFILE },
                    icon = { Text("⚙") }, label = { Text("Profile") })
            }
        }
    ) { contentPadding ->
        val pad = Modifier.padding(contentPadding)
        val doc = openDoc
        when {
            showPaywall -> PaywallRoute(api, onBack = { showPaywall = false }, modifier = pad)
            showImport -> ImportRoute(importVm,
                onPick = { picker.launch("*/*") },
                onDone = { importVm.reset(); libraryVm.refresh(); showImport = false }, modifier = pad)
            translatingDoc != null -> TranslationRoute(api, translatingDoc!!.id,
                onBack = { translatingDoc = null }, modifier = pad)
            doc != null -> DocumentDetailRoute(api, doc, onBack = { openDoc = null },
                onTranslate = { translatingDoc = doc }, modifier = pad)
            tab == TopTab.SEARCH -> SearchRoute(searchVm, onOpen = { openDoc = null }, modifier = pad)
            tab == TopTab.ACTIVITY -> RemindersRoute(remindersVm, modifier = pad)
            tab == TopTab.ASK -> AssistantRoute(assistantVm, libraryVm, modifier = pad)
            tab == TopTab.PROFILE -> SettingsRoute(settingsVm,
                onManageSubscription = { showPaywall = true },
                onLogout = { ioScope.launch { runCatching { api.logout() }; onLogout() } },
                isDark = darkTheme, onToggleDark = onToggleDark, modifier = pad)
            else -> LibraryRoute(libraryVm, onOpen = { openDoc = it },
                onImport = { showImport = true }, modifier = pad)
        }
    }
}

@Composable
private fun LibraryRoute(vm: LibraryViewModel, onOpen: (DocumentUiModel) -> Unit, onImport: () -> Unit, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsState()
    val query by vm.query.collectAsState()
    when (val s = state) {
        UiState.Loading -> Centered { CircularProgressIndicator() }
        is UiState.Error -> Centered {
            Text("Couldn't load documents")
            TextButton(onClick = vm::refresh) { Text("Retry") }
        }
        is UiState.Success -> LibraryScreen(
            documents = s.data, query = query, onQueryChange = vm::setQuery,
            onOpenDocument = onOpen, onScan = onImport, onImport = onImport, modifier = modifier
        )
    }
}

@Composable
private fun SearchRoute(vm: SearchViewModel, onOpen: (String) -> Unit, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsState()
    var query by remember { mutableStateOf("") }
    SearchScreen(state = state, query = query, onQueryChange = { query = it; vm.search(it) },
        onOpen = onOpen, modifier = modifier)
}

@Composable
private fun RemindersRoute(vm: RemindersViewModel, modifier: Modifier = Modifier) {
    val items by vm.items.collectAsState()
    val error by vm.error.collectAsState()
    RemindersScreen(items = items, error = error,
        onCreate = vm::create, onComplete = { vm.setStatus(it, "COMPLETED") }, onDelete = vm::delete, modifier = modifier)
}

@Composable
private fun ImportRoute(vm: ImportViewModel, onPick: () -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsState()
    val progress by vm.progress.collectAsState()
    ImportScreen(state = state, progressPercent = progress?.percent, onPickFile = onPick, onDone = onDone, modifier = modifier)
}

@Composable
private fun DocumentDetailRoute(api: FolioApi, doc: DocumentUiModel, onBack: () -> Unit, onTranslate: () -> Unit, modifier: Modifier = Modifier) {
    val vm = remember(doc.id) { DocumentDetailViewModel(api, doc.id) }
    val summary by vm.summary.collectAsState()
    val answers by vm.answers.collectAsState()
    val tags by vm.tags.collectAsState()
    val processing by vm.processing.collectAsState()
    DocumentDetailScreen(
        document = doc, summary = summary, answers = answers, tags = tags, processing = processing,
        onBack = onBack,
        onSummarize = vm::summarize, onAsk = {}, onTranslate = onTranslate, onExport = {},
        onAddTag = vm::addTag, onRemoveTag = vm::removeTag, modifier = modifier
    )
}

@Composable
private fun TranslationRoute(api: FolioApi, documentId: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val vm = remember(documentId) { TranslationViewModel(api, documentId) }
    val job by vm.job.collectAsState()
    val pages by vm.pages.collectAsState()
    val busy by vm.busy.collectAsState()
    val error by vm.error.collectAsState()
    TranslationScreen(job = job, pages = pages, busy = busy, error = error,
        onStart = vm::start, onCorrect = vm::correct, onFinalize = vm::finalize, onBack = onBack, modifier = modifier)
}

@Composable
private fun AssistantRoute(assistantVm: AssistantViewModel, libraryVm: LibraryViewModel, modifier: Modifier = Modifier) {
    val turns by assistantVm.turns.collectAsState()
    val busy by assistantVm.busy.collectAsState()
    var input by remember { mutableStateOf("") }
    val docIds = (libraryVm.state.value as? UiState.Success)?.data?.map { it.id } ?: emptyList()
    AssistantScreen(turns = turns, input = input, busy = busy, onInputChange = { input = it },
        onSend = { assistantVm.ask(docIds, input); input = "" }, modifier = modifier)
}

@Composable
private fun SettingsRoute(vm: SettingsViewModel, onManageSubscription: () -> Unit, onLogout: () -> Unit, isDark: Boolean, onToggleDark: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsState()
    val accountMessage by vm.accountMessage.collectAsState()
    SettingsScreen(consent = state.consent, usage = state.usage, error = state.error,
        accountMessage = accountMessage, isDark = isDark, onToggleDark = onToggleDark,
        onAiConsent = vm::setAiConsent, onTranslationConsent = vm::setTranslationConsent,
        onManageSubscription = onManageSubscription, onLogout = onLogout,
        onExport = vm::exportAccount, onDeleteAccount = vm::deleteAccount, modifier = modifier)
}

@Composable
private fun PaywallRoute(api: FolioApi, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val vm = remember { SubscriptionViewModel(api) }
    val entitlement by vm.entitlement.collectAsState()
    val busy by vm.busy.collectAsState()
    val error by vm.error.collectAsState()
    PaywallScreen(entitlement = entitlement, busy = busy, error = error,
        onPurchase = vm::purchase, onRestore = vm::restore, onBack = onBack, modifier = modifier)
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun AuthGate(tokenStore: TokenStore, onSignedIn: () -> Unit) {
    val context = LocalContext.current
    val authManager = remember(context) { AuthManager(context, tokenStore) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    SignInScreen(
        busy = busy, error = error,
        onSignIn = {
            val activity = context as? Activity
            if (activity == null) { error = "Sign-in needs an Activity"; return@SignInScreen }
            busy = true; error = null
            authManager.start(activity) { ok ->
                busy = false
                if (ok) onSignedIn() else error = "Sign-in failed or was cancelled"
            }
        }
    )
}
