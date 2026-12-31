package com.steven.smartrehab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.steven.smartrehab.analysis.SessionQuality
import com.steven.smartrehab.camera.CameraScreen
import com.steven.smartrehab.presentation.auth.AccountScreen
import com.steven.smartrehab.presentation.auth.LoginScreen
import com.steven.smartrehab.presentation.auth.RegisterScreen
import com.steven.smartrehab.presentation.exercise.ExerciseScreen
import com.steven.smartrehab.presentation.exercise.GuideScreen
import com.steven.smartrehab.presentation.exercise.exerciseFullName
import com.steven.smartrehab.presentation.history.HistoryScreen
import com.steven.smartrehab.presentation.home.HomeScreen
import com.steven.smartrehab.presentation.profile.ProfileScreen
import com.steven.smartrehab.presentation.session.SessionSummaryScreen
import com.steven.smartrehab.presentation.therapist.PatientDetailScreen
import com.steven.smartrehab.presentation.therapist.TherapistHomeScreen
import com.steven.smartrehab.remote.AuthRepository
import com.steven.smartrehab.remote.Services
import com.steven.smartrehab.ui.theme.SmartRehabAITheme

enum class AppScreen {
    LOGIN, REGISTER, ACCOUNT,
    HOME, EXERCISES, GUIDE, CAMERA, SESSION_SUMMARY, HISTORY, PROFILE,
    PATIENT_DETAIL
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmartRehabAITheme {
                val auth = remember {
                    AuthRepository(applicationContext, Services.apiClient(applicationContext))
                }
                var user by remember { mutableStateOf(auth.currentUser()) }
                var currentScreen by remember {
                    mutableStateOf(
                        if (user != null || auth.isGuest()) AppScreen.HOME else AppScreen.LOGIN
                    )
                }

                // Envoie les seances en attente au lancement et a chaque connexion
                LaunchedEffect(user?.id) {
                    if (user != null) Services.syncManager(applicationContext).syncSoon()
                }

                var selectedExerciseId by remember { mutableStateOf("knee_flexion") }
                var selectedSide by remember { mutableStateOf("left") }
                var lastDuration by remember { mutableStateOf(0) }
                var lastTotalReps by remember { mutableStateOf(0) }
                var lastCorrectReps by remember { mutableStateOf(0) }
                var lastIncorrectReps by remember { mutableStateOf(0) }
                var lastAverageAngle by remember { mutableStateOf(0.0) }
                var lastQuality by remember { mutableStateOf<SessionQuality?>(null) }

                // Bouton retour du telephone : revient a l'ecran precedent au lieu de quitter l'application.
                // Pendant une seance (camera) il est ignore : seul STOP enregistre la seance.
                BackHandler(
                    enabled = currentScreen != AppScreen.HOME && currentScreen != AppScreen.LOGIN
                ) {
                    when (currentScreen) {
                        AppScreen.REGISTER -> currentScreen = AppScreen.LOGIN
                        AppScreen.GUIDE -> currentScreen = AppScreen.EXERCISES
                        AppScreen.CAMERA -> Unit
                        else -> currentScreen = AppScreen.HOME
                    }
                }

                // Patient ouvert depuis l'accueil kine
                var selectedPatientId by remember { mutableStateOf("") }
                var selectedPatientName by remember { mutableStateOf("") }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // La camera occupe tout l'ecran, les autres ecrans respectent les barres systeme
                    Box(
                        modifier = if (currentScreen == AppScreen.CAMERA) {
                            Modifier.fillMaxSize()
                        } else {
                            Modifier.fillMaxSize().systemBarsPadding()
                        }
                    ) {
                        when (currentScreen) {
                            AppScreen.LOGIN -> LoginScreen(
                                auth = auth,
                                onLoggedIn = {
                                    user = it
                                    currentScreen = AppScreen.HOME
                                },
                                onRegisterClick = { currentScreen = AppScreen.REGISTER },
                                onGuestClick = {
                                    auth.continueAsGuest()
                                    currentScreen = AppScreen.HOME
                                }
                            )
                            AppScreen.REGISTER -> RegisterScreen(
                                auth = auth,
                                onRegistered = {
                                    user = it
                                    currentScreen = AppScreen.HOME
                                },
                                onBack = { currentScreen = AppScreen.LOGIN }
                            )
                            AppScreen.ACCOUNT -> AccountScreen(
                                auth = auth,
                                user = user,
                                onLoggedOut = {
                                    user = null
                                    currentScreen = AppScreen.LOGIN
                                },
                                onLoginClick = { currentScreen = AppScreen.LOGIN },
                                onBack = { currentScreen = AppScreen.HOME }
                            )
                            AppScreen.HOME -> {
                                val accountLabel = user?.displayName ?: "Se connecter"
                                if (user?.role == "THERAPIST") {
                                    // Un compte kine voit ses patients, pas l'accueil de rééducation
                                    TherapistHomeScreen(
                                        accountLabel = accountLabel,
                                        onAccountClick = { currentScreen = AppScreen.ACCOUNT },
                                        onPatientClick = {
                                            selectedPatientId = it.patientId
                                            selectedPatientName = it.displayName
                                            currentScreen = AppScreen.PATIENT_DETAIL
                                        }
                                    )
                                } else {
                                    HomeScreen(
                                        onStartSession = { currentScreen = AppScreen.EXERCISES },
                                        onExercisesClick = { currentScreen = AppScreen.EXERCISES },
                                        onHistoryClick = { currentScreen = AppScreen.HISTORY },
                                        onProfileClick = { currentScreen = AppScreen.PROFILE },
                                        accountName = user?.displayName,
                                        accountLabel = accountLabel,
                                        onAccountClick = { currentScreen = AppScreen.ACCOUNT }
                                    )
                                }
                            }
                            AppScreen.EXERCISES -> ExerciseScreen(
                                onExerciseSelected = { id, side ->
                                    selectedExerciseId = id
                                    selectedSide = side
                                    currentScreen = AppScreen.GUIDE
                                },
                                onBack = { currentScreen = AppScreen.HOME }
                            )
                            AppScreen.GUIDE -> GuideScreen(
                                exerciseId = selectedExerciseId,
                                side = selectedSide,
                                onStart = { currentScreen = AppScreen.CAMERA },
                                onBack = { currentScreen = AppScreen.EXERCISES }
                            )
                            AppScreen.CAMERA -> CameraScreen(
                                exerciseId = selectedExerciseId,
                                side = selectedSide,
                                onStop = { duration, total, correct, incorrect, averageAngle, quality ->
                                    lastDuration = duration
                                    lastTotalReps = total
                                    lastCorrectReps = correct
                                    lastIncorrectReps = incorrect
                                    lastAverageAngle = averageAngle
                                    lastQuality = quality
                                    currentScreen = AppScreen.SESSION_SUMMARY
                                }
                            )
                            AppScreen.SESSION_SUMMARY -> SessionSummaryScreen(
                                exerciseName = exerciseFullName(selectedExerciseId, selectedSide),
                                durationSeconds = lastDuration,
                                totalReps = lastTotalReps,
                                correctReps = lastCorrectReps,
                                incorrectReps = lastIncorrectReps,
                                averageAngle = lastAverageAngle,
                                quality = lastQuality,
                                onDone = { currentScreen = AppScreen.HOME }
                            )
                            AppScreen.HISTORY -> HistoryScreen(
                                onBack = { currentScreen = AppScreen.HOME }
                            )
                            AppScreen.PROFILE -> ProfileScreen(
                                onBack = { currentScreen = AppScreen.HOME }
                            )
                            AppScreen.PATIENT_DETAIL -> PatientDetailScreen(
                                patientId = selectedPatientId,
                                patientName = selectedPatientName,
                                onBack = { currentScreen = AppScreen.HOME }
                            )
                        }
                    }
                }
            }
        }
    }
}
