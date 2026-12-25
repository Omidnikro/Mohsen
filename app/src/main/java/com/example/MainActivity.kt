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
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.LocalStudyStore
import com.example.data.StudyRepository
import com.example.ui.MainApp
import com.example.ui.StudyViewModel
import com.example.ui.theme.MohsenDarsKhanTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MohsenDarsKhanRoot()
        }
    }
}

@Composable
fun MohsenDarsKhanRoot() {
    val context = LocalContext.current
    val isFirebaseReady = remember(context) { FirebaseApp.getApps(context).isNotEmpty() }
    var currentUser by remember {
        mutableStateOf<FirebaseUser?>(if (isFirebaseReady) Firebase.auth.currentUser else null)
    }

    DisposableEffect(isFirebaseReady) {
        if (!isFirebaseReady) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            Firebase.auth.addAuthStateListener(listener)
            onDispose { Firebase.auth.removeAuthStateListener(listener) }
        }
    }

    val user = currentUser
    val sessionKey = user?.uid ?: "guest_offline"

    // Open straight into the full app! Google Sign-In is 100% optional.
    key(sessionKey) {
        val viewModel: StudyViewModel = viewModel(
            key = sessionKey,
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY]) {
                        "APPLICATION_KEY missing from CreationExtras"
                    }
                    val localStore = LocalStudyStore(app)
                    val cloudRepo = if (user != null) {
                        val databaseId = app.getString(R.string.firestore_database_id)
                        StudyRepository(FirebaseFirestore.getInstance(databaseId))
                    } else {
                        null
                    }
                    StudyViewModel(
                        localStore = localStore,
                        cloudRepository = cloudRepo,
                        currentUserId = user?.uid,
                    )
                }
            },
        )
        val activeLang by viewModel.language.collectAsStateWithLifecycle()
        MohsenDarsKhanTheme(language = activeLang) {
            MainApp(
                viewModel = viewModel,
                isSignedIn = user != null,
                userDisplayName = user?.displayName ?: "",
                userEmail = user?.email ?: "",
            )
        }
    }
}
