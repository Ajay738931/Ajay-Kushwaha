package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.core.configureAppCheck
import com.example.data.model.AppLanguage
import com.example.data.repository.AiAssistantRepository
import com.example.data.repository.DemoSchoolRepository
import com.example.data.repository.FirestoreSchoolRepository
import com.example.localization.LanguagePreferences
import com.example.localization.LocalAppStrings
import com.example.localization.stringsFor
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MainShell
import com.example.ui.theme.SunriseSchoolTheme
import com.example.ui.viewmodel.SchoolViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before setContent, ViewModels, or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            SunriseSchoolTheme {
                AppRoot()
            }
        }
    }
}

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val languagePrefs = remember(context) { LanguagePreferences(context.applicationContext) }
    val currentLanguage by languagePrefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.EN)

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isDemoMode by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isDemoMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val localizedStrings = remember(currentLanguage) { stringsFor(currentLanguage) }

    CompositionLocalProvider(LocalAppStrings provides localizedStrings) {
        val activeUser = currentUser
        when {
            activeUser != null -> {
                val uid = activeUser.uid
                key(uid) {
                    val schoolViewModel: SchoolViewModel = viewModel(
                        key = uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY]) {
                                    "APPLICATION_KEY missing from CreationExtras"
                                }
                                val databaseId = app.getString(R.string.firestore_database_id)
                                val db = FirebaseFirestore.getInstance(databaseId)
                                SchoolViewModel(
                                    repository = FirestoreSchoolRepository(db),
                                    aiRepository = AiAssistantRepository(),
                                    currentUserId = uid,
                                    initialFirebaseUser = activeUser,
                                    initialLanguage = currentLanguage
                                )
                            }
                        }
                    )
                    MainShell(
                        viewModel = schoolViewModel,
                        isDemoMode = false,
                        currentLanguage = currentLanguage,
                        onLanguageChange = { lang -> scope.launch { languagePrefs.setLanguage(lang) } },
                        onSignOutOrExitDemo = {
                            signOut(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = { currentUser = null }
                            )
                        }
                    )
                }
            }
            isDemoMode -> {
                key("demo_mode") {
                    val demoViewModel: SchoolViewModel = viewModel(
                        key = "demo_mode",
                        factory = viewModelFactory {
                            initializer {
                                SchoolViewModel(
                                    repository = DemoSchoolRepository(),
                                    aiRepository = AiAssistantRepository(),
                                    currentUserId = "demo_admin_uid",
                                    initialFirebaseUser = null,
                                    initialLanguage = currentLanguage
                                )
                            }
                        }
                    )
                    MainShell(
                        viewModel = demoViewModel,
                        isDemoMode = true,
                        currentLanguage = currentLanguage,
                        onLanguageChange = { lang -> scope.launch { languagePrefs.setLanguage(lang) } },
                        onSignOutOrExitDemo = { isDemoMode = false }
                    )
                }
            }
            else -> {
                LoginScreen(
                    currentLanguage = currentLanguage,
                    onLanguageChange = { lang -> scope.launch { languagePrefs.setLanguage(lang) } },
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                    onEnterDemoMode = { isDemoMode = true }
                )
            }
        }
    }
}
