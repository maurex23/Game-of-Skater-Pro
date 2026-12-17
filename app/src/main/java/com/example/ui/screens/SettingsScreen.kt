package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutUser
import com.example.data.repository.SessionRepository
import com.example.ui.components.ArcadeBadge
import com.example.ui.components.ArcadeTopBar
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BailRed
import com.example.ui.theme.ConcreteDark
import com.example.ui.theme.ConcreteElevated
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HazardYellow
import com.example.ui.theme.MutedConcrete
import com.example.ui.theme.NeonLime
import com.example.ui.theme.SpecialOrange
import com.example.data.firebase.safeFirebaseAuth
import com.example.ui.theme.SteelBorder
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    isOfflineMode: Boolean,
    localSessionsCount: Int,
    onBack: () -> Unit,
    onEnableOfflineMode: () -> Unit,
    onDisableOfflineAndAuthSuccess: suspend (newUid: String) -> String?,
    onSignedOutToAuthScreen: () -> Unit,
    onSyncPendingLocalSessions: suspend (uid: String) -> String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    var isBusy by remember { mutableStateOf(false) }
    val currentUser = safeFirebaseAuth(context)?.currentUser

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        containerColor = AsphaltBlack,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            ArcadeTopBar(
                title = "Configurações",
                subtitle = if (isOfflineMode) "Modo Offline • Local" else "Conta Google Conectada",
                accentColor = ElectricCyan,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = ConcreteElevated,
                        border = BorderStroke(
                            2.dp,
                            if (isOfflineMode) SpecialOrange else NeonLime
                        ),
                        shape = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isOfflineMode) Icons.Default.CloudOff else Icons.Default.CloudDone,
                                        contentDescription = null,
                                        tint = if (isOfflineMode) SpecialOrange else NeonLime
                                    )
                                    Text(
                                        text = if (isOfflineMode) "MODO OFFLINE ATIVO" else "CONECTADO COM GOOGLE",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isOfflineMode) SpecialOrange else NeonLime
                                    )
                                }
                                ArcadeBadge(
                                    text = if (isOfflineMode) "LOCAL" else "NUVEM",
                                    containerColor = if (isOfflineMode) SpecialOrange else NeonLime,
                                    contentColor = AsphaltBlack
                                )
                            }

                            if (isOfflineMode || currentUser == null) {
                                Text(
                                    text = "Suas sessões estão sendo salvas localmente neste aparelho. Você pode entrar com sua conta Google a qualquer momento para ativar backup e sincronização na nuvem.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedConcrete
                                )

                                if (localSessionsCount > 0) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = ConcreteDark,
                                        border = BorderStroke(1.dp, HazardYellow.copy(alpha = 0.6f)),
                                        shape = CutCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "$localSessionsCount sessão(ões) salva(s) localmente serão enviadas para a nuvem ao entrar com o Google.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = HazardYellow,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        isBusy = true
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            onAuthSuccess = {
                                                val uid = safeFirebaseAuth(context)?.currentUser?.uid
                                                scope.launch {
                                                    val syncFeedback = if (uid != null) {
                                                        onDisableOfflineAndAuthSuccess(uid)
                                                    } else null
                                                    isBusy = false
                                                    snackbarHostState.showSnackbar(
                                                        syncFeedback ?: "Conectado com Google!"
                                                    )
                                                }
                                            },
                                            onAuthError = { msg ->
                                                isBusy = false
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            },
                                            scope = scope,
                                            onAuthCancelled = { isBusy = false }
                                        )
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_google_sign_in_button"),
                                    shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = HazardYellow,
                                        contentColor = AsphaltBlack
                                    )
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = AsphaltBlack,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Default.Login, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "ENTRAR COM GOOGLE AGORA",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = ElectricCyan
                                    )
                                    Column {
                                        Text(
                                            text = currentUser.displayName ?: "Skater Conectado",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (!currentUser.email.isNullOrBlank()) {
                                            Text(
                                                text = currentUser.email ?: "",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MutedConcrete
                                            )
                                        }
                                    }
                                }

                                if (localSessionsCount > 0) {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                isBusy = true
                                                val msg = onSyncPendingLocalSessions(currentUser.uid)
                                                isBusy = false
                                                snackbarHostState.showSnackbar(msg)
                                            }
                                        },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .minimumInteractiveComponentSize(),
                                        shape = CutCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ElectricCyan,
                                            contentColor = AsphaltBlack
                                        )
                                    ) {
                                        Icon(Icons.Default.CloudUpload, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "SINCRONIZAR $localSessionsCount SESSÕES LOCAIS",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        isBusy = true
                                        signOutUser(credentialManager, scope) {
                                            isBusy = false
                                            onEnableOfflineMode()
                                        }
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_switch_offline_button"),
                                    shape = CutCornerShape(8.dp),
                                    border = BorderStroke(1.5.dp, SpecialOrange)
                                ) {
                                    Icon(Icons.Default.CloudOff, contentDescription = null, tint = SpecialOrange)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "DESCONECTAR E USAR OFFLINE",
                                        color = SpecialOrange,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        isBusy = true
                                        signOutUser(credentialManager, scope) {
                                            isBusy = false
                                            onSignedOutToAuthScreen()
                                        }
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_sign_out_button"),
                                    shape = CutCornerShape(8.dp),
                                    border = BorderStroke(1.dp, BailRed)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = BailRed)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "SAIR PARA TELA INICIAL",
                                        color = BailRed,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = ConcreteDark,
                        border = BorderStroke(1.dp, SteelBorder),
                        shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "SOBRE O ARMAZENAMENTO",
                                style = MaterialTheme.typography.labelMedium,
                                color = HazardYellow
                            )
                            Text(
                                text = "• Modo Offline: todos os modos (Treino, Game of S.K.A.T.E., Linha, Registro de Sessões e Detector por Giroscópio) funcionam 100% sem internet usando banco de dados local no aparelho.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedConcrete
                            )
                            Text(
                                text = "• Conta Google: ao entrar pelas Configurações, suas sessões locais são enviadas automaticamente para sua conta na nuvem.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedConcrete
                            )
                        }
                    }
                }
            }
        }
    }
}
