package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.authStateFlow
import com.example.core.configureAppCheck
import com.example.core.isFirebaseConfigured
import com.example.data.model.UserProfile
import com.example.data.repository.FluentlyFirestoreRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearnHubScreen
import com.example.ui.screens.LearnSubTab
import com.example.ui.screens.OnboardingSetupScreen
import com.example.ui.screens.PracticeHubScreen
import com.example.ui.screens.PracticeSubTab
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.theme.FluentlyAiTheme
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.FluentlyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1 (REQUIRED): Configure App Check with launch intent BEFORE UI, ViewModels, or Firebase ops
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            FluentlyRootApp()
        }
    }
}

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    PRACTICE("Practice", Icons.Rounded.Mic, Icons.Outlined.MicNone),
    LEARN("Learn", Icons.AutoMirrored.Rounded.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    PROGRESS("Progress", Icons.Rounded.Insights, Icons.Outlined.Insights),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.PersonOutline)
}

@Composable
private fun FluentlyRootApp() {
    val context = LocalContext.current
    val firebaseConfigured = remember(context) { isFirebaseConfigured(context) }
    if (!firebaseConfigured) {
        FluentlyAiTheme(darkTheme = true) {
            AuthScreen(
                onAuthSuccess = {},
                firebaseConfigured = false
            )
        }
        return
    }

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        FluentlyAiTheme(darkTheme = true) {
            AuthScreen(
                onAuthSuccess = { /* authStateFlow updates automatically */ },
                firebaseConfigured = true
            )
        }
    } else {
        // Key composition & ViewModel strictly by user.uid for multi-account isolation
        key(user.uid) {
            AuthenticatedFluentlyShell(user = user)
        }
    }
}

@Composable
private fun AuthenticatedFluentlyShell(user: FirebaseUser) {
    val viewModel: FluentlyViewModel = viewModel(
        key = user.uid,
        factory = FluentlyViewModel.provideFactory(
            currentUserId = user.uid,
            displayName = user.displayName ?: "English Learner",
            email = user.email ?: ""
        )
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val vocabState by viewModel.vocabularyState.collectAsStateWithLifecycle()
    val dailyState by viewModel.dailyActivityState.collectAsStateWithLifecycle()
    val actionToast by viewModel.actionToast.collectAsStateWithLifecycle()

    val profile = (profileState as? DataUiState.Success)?.data
    val darkTheme = profile?.darkThemeEnabled ?: true

    FluentlyAiTheme(darkTheme = darkTheme) {
        when (val pState = profileState) {
            is DataUiState.Loading -> {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            is DataUiState.Error -> {
                val fallbackProfile = UserProfile(
                    userId = user.uid,
                    displayName = user.displayName ?: "English Learner",
                    email = user.email ?: "",
                    onboardingCompleted = true
                )
                FluentlyMainScaffold(
                    viewModel = viewModel,
                    profile = fallbackProfile,
                    sessionsState = sessionsState,
                    vocabState = vocabState,
                    dailyState = dailyState,
                    actionToast = actionToast,
                    profileError = pState.message
                )
            }

            is DataUiState.Success -> {
                if (!pState.data.onboardingCompleted) {
                    OnboardingSetupScreen(
                        displayName = pState.data.displayName,
                        onComplete = { cefr, goal, accent, mins ->
                            viewModel.completeOnboarding(cefr, goal, accent, mins)
                        }
                    )
                } else {
                    FluentlyMainScaffold(
                        viewModel = viewModel,
                        profile = pState.data,
                        sessionsState = sessionsState,
                        vocabState = vocabState,
                        dailyState = dailyState,
                        actionToast = actionToast,
                        profileError = null
                    )
                }
            }
        }
    }
}

@Composable
private fun FluentlyMainScaffold(
    viewModel: FluentlyViewModel,
    profile: UserProfile,
    sessionsState: DataUiState<List<com.example.data.model.PracticeSession>>,
    vocabState: DataUiState<List<com.example.data.model.VocabularyItem>>,
    dailyState: DataUiState<List<com.example.data.model.DailyActivity>>,
    actionToast: String?,
    profileError: String?
) {
    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var practiceSubTab by remember { mutableStateOf(PracticeSubTab.VOICE) }
    var learnSubTab by remember { mutableStateOf(LearnSubTab.EXPRESSIONS) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionToast) {
        if (!actionToast.isNullOrBlank()) {
            snackbarHostState.showSnackbar(actionToast)
            viewModel.clearToast()
        }
    }

    LaunchedEffect(profileError) {
        if (!profileError.isNullOrBlank()) {
            snackbarHostState.showSnackbar(profileError)
        }
    }

    // Back button from non-Home tabs smoothly returns to Home
    BackHandler(enabled = selectedTab != MainTab.HOME) {
        selectedTab = MainTab.HOME
    }

    val sessions = (sessionsState as? DataUiState.Success)?.data ?: emptyList()
    val vocabList = (vocabState as? DataUiState.Success)?.data ?: emptyList()
    val dailyList = (dailyState as? DataUiState.Success)?.data ?: emptyList()
    val todayActivity = FluentlyFirestoreRepository.findTodayActivity(dailyList, viewModel.todayDateKey())

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                MainTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { selectedTab = tab },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label
                            )
                        },
                        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                MainTab.HOME -> HomeScreen(
                    profile = profile,
                    todayActivity = todayActivity,
                    recentSessions = sessions,
                    vocabCount = vocabList.size,
                    onStartVoiceCoach = {
                        practiceSubTab = PracticeSubTab.VOICE
                        selectedTab = MainTab.PRACTICE
                    },
                    onOpenThinkStudio = {
                        practiceSubTab = PracticeSubTab.THINK_STUDIO
                        selectedTab = MainTab.PRACTICE
                    },
                    onOpenPronunciation = {
                        practiceSubTab = PracticeSubTab.PRONUNCIATION
                        selectedTab = MainTab.PRACTICE
                    },
                    onOpenScenarios = {
                        practiceSubTab = PracticeSubTab.SCENARIOS
                        selectedTab = MainTab.PRACTICE
                    },
                    onOpenNativeExpressions = {
                        learnSubTab = LearnSubTab.EXPRESSIONS
                        selectedTab = MainTab.LEARN
                    },
                    onOpenVocab = {
                        learnSubTab = LearnSubTab.VOCAB
                        selectedTab = MainTab.LEARN
                    },
                    onOpenListening = {
                        learnSubTab = LearnSubTab.LISTENING
                        selectedTab = MainTab.LEARN
                    }
                )

                MainTab.PRACTICE -> PracticeHubScreen(
                    viewModel = viewModel,
                    profile = profile,
                    selectedSubTab = practiceSubTab,
                    onSelectSubTab = { practiceSubTab = it }
                )

                MainTab.LEARN -> LearnHubScreen(
                    viewModel = viewModel,
                    profile = profile,
                    vocabState = vocabState,
                    selectedSubTab = learnSubTab,
                    onSelectSubTab = { learnSubTab = it }
                )

                MainTab.PROGRESS -> ProgressScreen(
                    profile = profile,
                    dailyActivity = dailyList,
                    sessions = sessions,
                    vocabCount = vocabList.size,
                    onUpdateConfidence = { score ->
                        viewModel.updatePreference(mapOf("confidenceScore" to score))
                    },
                    onTakeAssessment = {
                        learnSubTab = LearnSubTab.CEFR
                        selectedTab = MainTab.LEARN
                    }
                )

                MainTab.PROFILE -> ProfileScreen(
                    viewModel = viewModel,
                    profile = profile
                )
            }
        }
    }
}
