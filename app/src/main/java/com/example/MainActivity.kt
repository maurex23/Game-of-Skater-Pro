package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.firebase.safeFirebaseAuth
import com.example.data.firebase.safeFirestore
import com.example.data.local.SkateDatabase
import com.example.data.preferences.AppPreferences
import com.example.data.repository.SessionRepository
import com.example.ui.navigation.Routes
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GameOfSkateScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LineModeScreen
import com.example.ui.screens.SessionsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TrainingScreen
import com.example.ui.theme.SkateparkProTheme
import com.example.ui.viewmodel.GameOfSkateViewModel
import com.example.ui.viewmodel.LineModeViewModel
import com.example.ui.viewmodel.SessionsViewModel
import com.example.ui.viewmodel.TrainingViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SkateparkProTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { AppPreferences(context) }
    val offlineModeEnabled by prefs.offlineModeEnabled.collectAsStateWithLifecycle(initialValue = false)

    val firebaseAuth = remember(context) { safeFirebaseAuth(context) }
    var currentUser by remember(firebaseAuth) { mutableStateOf(firebaseAuth?.currentUser) }

    DisposableEffect(firebaseAuth) {
        if (firebaseAuth == null) {
            onDispose {}
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            firebaseAuth.addAuthStateListener(listener)
            onDispose {
                firebaseAuth.removeAuthStateListener(listener)
            }
        }
    }

    val user = currentUser
    when {
        user != null -> {
            val uid = user.uid
            key(uid) {
                AuthenticatedSkateApp(
                    currentUserId = uid,
                    isOfflineMode = false,
                    onEnableOfflineMode = {
                        scope.launch { prefs.setOfflineModeEnabled(true) }
                    },
                    onDisableOfflineMode = {
                        scope.launch { prefs.setOfflineModeEnabled(false) }
                    },
                    onSignedOutToAuth = {
                        scope.launch { prefs.setOfflineModeEnabled(false) }
                    }
                )
            }
        }

        offlineModeEnabled -> {
            key(SessionRepository.OFFLINE_USER_ID) {
                AuthenticatedSkateApp(
                    currentUserId = SessionRepository.OFFLINE_USER_ID,
                    isOfflineMode = true,
                    onEnableOfflineMode = {
                        scope.launch { prefs.setOfflineModeEnabled(true) }
                    },
                    onDisableOfflineMode = {
                        scope.launch { prefs.setOfflineModeEnabled(false) }
                    },
                    onSignedOutToAuth = {
                        scope.launch { prefs.setOfflineModeEnabled(false) }
                    }
                )
            }
        }

        else -> {
            AuthScreen(
                onAuthSuccess = {
                    scope.launch {
                        prefs.setOfflineModeEnabled(false)
                        currentUser = safeFirebaseAuth(context)?.currentUser
                    }
                },
                onContinueOffline = {
                    scope.launch {
                        prefs.setOfflineModeEnabled(true)
                    }
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedSkateApp(
    currentUserId: String,
    isOfflineMode: Boolean,
    onEnableOfflineMode: () -> Unit,
    onDisableOfflineMode: () -> Unit,
    onSignedOutToAuth: () -> Unit
) {
    val navController = rememberNavController()
    val appContext = LocalContext.current.applicationContext

    val sharedRepository = remember(appContext) {
        val db = safeFirestore(appContext)
        val auth = safeFirebaseAuth(appContext)
        val dao = SkateDatabase.getInstance(appContext).sessionDao()
        SessionRepository(db, dao, auth)
    }

    val localSessionsCount by sharedRepository.observeLocalSessionCount()
        .collectAsStateWithLifecycle(initialValue = 0)

    val sessionsViewModel: SessionsViewModel = viewModel(
        key = "${currentUserId}_sessions",
        factory = viewModelFactory {
            initializer {
                SessionsViewModel(sharedRepository, currentUserId)
            }
        }
    )

    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                isOfflineMode = isOfflineMode,
                onNavigateToMode = { route ->
                    navController.navigate(route) {
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(Routes.TRAINING) {
            val trainingViewModel: TrainingViewModel = viewModel(
                key = "${currentUserId}_training",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        TrainingViewModel(sharedRepository, currentUserId, app.applicationContext)
                    }
                }
            )
            TrainingScreen(
                viewModel = trainingViewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.GAME_OF_SKATE) {
            val gameOfSkateViewModel: GameOfSkateViewModel = viewModel(
                key = "${currentUserId}_gos",
                factory = viewModelFactory {
                    initializer {
                        GameOfSkateViewModel(sharedRepository, currentUserId)
                    }
                }
            )
            GameOfSkateScreen(
                viewModel = gameOfSkateViewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.LINE_MODE) {
            val lineModeViewModel: LineModeViewModel = viewModel(
                key = "${currentUserId}_line",
                factory = viewModelFactory {
                    initializer {
                        LineModeViewModel(sharedRepository, currentUserId)
                    }
                }
            )
            LineModeScreen(
                viewModel = lineModeViewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SESSIONS) {
            SessionsScreen(
                viewModel = sessionsViewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                isOfflineMode = isOfflineMode,
                localSessionsCount = localSessionsCount,
                onBack = { navController.popBackStack() },
                onEnableOfflineMode = onEnableOfflineMode,
                onDisableOfflineAndAuthSuccess = { newUid ->
                    onDisableOfflineMode()
                    val syncRes = sharedRepository.syncOfflineSessionsToCloud(newUid)
                    val count = syncRes.getOrNull() ?: 0
                    if (syncRes.isSuccess && count > 0) {
                        "Conectado! $count sessão(ões) offline sincronizadas na nuvem."
                    } else if (syncRes.isFailure) {
                        "Conectado! Sincronize suas sessões locais nas Configurações."
                    } else {
                        "Conectado com Google!"
                    }
                },
                onSignedOutToAuthScreen = onSignedOutToAuth,
                onSyncPendingLocalSessions = { uid ->
                    val syncRes = sharedRepository.syncOfflineSessionsToCloud(uid)
                    val count = syncRes.getOrNull() ?: 0
                    if (syncRes.isSuccess) {
                        "$count sessão(ões) locais sincronizadas!"
                    } else {
                        syncRes.exceptionOrNull()?.localizedMessage ?: "Falha ao sincronizar."
                    }
                }
            )
        }
    }
}
