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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.StudyRepository
import com.example.ui.AuthScreen
import com.example.ui.MainApp
import com.example.ui.StudyViewModel
import com.example.ui.theme.MohsenDarsKhanTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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
    var authLanguage by rememberSaveable { mutableStateOf("fa") }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        MohsenDarsKhanTheme(language = authLanguage) {
            AuthScreen(
                onToggleLanguage = {
                    authLanguage = if (authLanguage == "fa") "en" else "fa"
                },
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                },
            )
        }
    } else {
        key(user.uid) {
            val viewModel: StudyViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        StudyViewModel(
                            repository = StudyRepository(db),
                            currentUserId = user.uid,
                            initialLanguage = authLanguage,
                        )
                    }
                },
            )
            val activeLang by viewModel.language.collectAsStateWithLifecycle()
            MohsenDarsKhanTheme(language = activeLang) {
                MainApp(
                    viewModel = viewModel,
                    userDisplayName = user.displayName ?: "",
                    userEmail = user.email ?: "",
                )
            }
        }
    }
}
