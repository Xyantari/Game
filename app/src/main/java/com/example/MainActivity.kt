package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ReefRepository
import com.example.data.authStateFlow
import com.example.data.signOut
import com.example.game.GamePhase
import com.example.ui.AuthScreen
import com.example.ui.GameScreen
import com.example.ui.GameViewModel
import com.example.ui.HubScreen
import com.example.ui.ReefViewModel
import com.example.ui.theme.AbyssalReefTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AbyssalReefTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
private fun AppNavigation() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* authStateFlow automatically transitions to authenticated hub */ })
    } else {
        key(user.uid) {
            AuthenticatedAbyssalApp(
                currentUserId = user.uid,
                displayName = user.displayName
            )
        }
    }
}

@Composable
private fun AuthenticatedAbyssalApp(
    currentUserId: String,
    displayName: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val reefViewModel: ReefViewModel = viewModel(
        key = "reef_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ReefViewModel(
                    repository = ReefRepository(db),
                    currentUserId = currentUserId,
                    displayName = displayName
                )
            }
        }
    )

    val gameViewModel: GameViewModel = viewModel(
        key = "game_$currentUserId",
        factory = viewModelFactory {
            initializer { GameViewModel() }
        }
    )

    var inBattle by remember { mutableStateOf(false) }

    if (inBattle) {
        GameScreen(
            gameViewModel = gameViewModel,
            onExitToHub = { inBattle = false }
        )
    } else {
        HubScreen(
            reefViewModel = reefViewModel,
            onLaunchExpedition = { mapId, difficulty, profile ->
                gameViewModel.startNewExpedition(
                    mapId = mapId,
                    difficulty = difficulty,
                    profile = profile,
                    onPersistRun = { snapshot ->
                        reefViewModel.saveRunResult(
                            map = snapshot.mapId,
                            difficulty = snapshot.difficulty,
                            waveReached = snapshot.waveNumber,
                            victory = snapshot.phase == GamePhase.VICTORY || snapshot.endlessMode,
                            pearlsEarned = snapshot.pearlsFarmed,
                            monstersKilled = snapshot.monstersKilled,
                            score = snapshot.score,
                            relicCount = snapshot.activeRelics.size
                        )
                    }
                )
                inBattle = true
            },
            onSignOut = {
                gameViewModel.stopLoop()
                signOut(credentialManager = credentialManager, scope = scope)
            }
        )
    }
}
