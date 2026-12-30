package com.example

import android.opengl.GLSurfaceView
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.StoryRepository
import com.example.data.attemptAutoSignIn
import com.example.data.signOutUser
import com.example.game.engine.SolsticeGLRenderer
import com.example.ui.AppScreen
import com.example.ui.SolsticeGameViewModel
import com.example.ui.components.AuthScreen
import com.example.ui.components.ChapterSelectDialog
import com.example.ui.components.CodexDialog
import com.example.ui.components.DialogueOverlay
import com.example.ui.components.EndingScreenOverlay
import com.example.ui.components.GameHudOverlay
import com.example.ui.components.GameTouchControls
import com.example.ui.components.PauseDialog
import com.example.ui.components.TitleOverlay
import com.example.ui.theme.SolsticeRiftTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SolsticeRiftTheme {
                SolsticeRiftRoot()
            }
        }
    }
}

@Composable
fun SolsticeRiftRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // Attempt silent Credential Manager auto sign-in on startup if not signed in
    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = { },
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: user.email?.substringBefore("@").orEmpty()
        key(uid) {
            val viewModel: SolsticeGameViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        SolsticeGameViewModel(StoryRepository(context.applicationContext))
                    }
                }
            )
            SolsticeGameContainer(
                viewModel = viewModel,
                userDisplayName = displayName,
                onSignOut = {
                    signOutUser(credentialManager, scope) {
                        currentUser = null
                    }
                }
            )
        }
    }
}

@Composable
private fun SolsticeGameContainer(
    viewModel: SolsticeGameViewModel,
    userDisplayName: String,
    onSignOut: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var glViewRef by remember { mutableStateOf<GLSurfaceView?>(null) }

    // Manage GLSurfaceView lifecycle cleanly across pause/resume
    DisposableEffect(lifecycleOwner, glViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> glViewRef?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back gesture / button handling inside playing / dialogs
    BackHandler(
        enabled = uiState.showCodex ||
            uiState.showChapterSelect ||
            uiState.showPauseMenu ||
            uiState.screen != AppScreen.TITLE
    ) {
        when {
            uiState.showCodex -> viewModel.toggleCodex(false)
            uiState.showChapterSelect -> viewModel.toggleChapterSelect(false)
            uiState.showPauseMenu -> viewModel.togglePause()
            uiState.screen == AppScreen.PLAYING -> viewModel.togglePause()
            uiState.screen == AppScreen.ENDING -> viewModel.returnToTitle()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Live hardware-accelerated OpenGL ES 2.0 3D world canvas
        AndroidView(
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(2)
                    preserveEGLContextOnPause = true
                    setRenderer(SolsticeGLRenderer(viewModel.bridge, uiState.save.safeChapter))
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    glViewRef = this
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        when (uiState.screen) {
            AppScreen.TITLE -> {
                TitleOverlay(
                    userDisplayName = userDisplayName,
                    save = uiState.save,
                    isLoadingSave = uiState.isLoadingSave,
                    syncError = uiState.syncError,
                    onContinue = viewModel::continueJourney,
                    onNewJourney = viewModel::startNewJourney,
                    onOpenChapters = { viewModel.toggleChapterSelect(true) },
                    onOpenCodex = { viewModel.toggleCodex(true) },
                    onSignOut = onSignOut
                )
            }
            AppScreen.PLAYING -> {
                if (uiState.currentDialogue == null && !uiState.showPauseMenu) {
                    GameTouchControls(
                        bridge = viewModel.bridge,
                        hud = uiState.hud
                    )
                }
                GameHudOverlay(
                    hud = uiState.hud,
                    totalShards = uiState.save.safeShards,
                    audioMuted = uiState.save.audioMuted,
                    toastMessage = uiState.toastMessage,
                    onToggleMute = viewModel::toggleMute,
                    onOpenCodex = { viewModel.toggleCodex(true) },
                    onPause = viewModel::togglePause
                )
                DialogueOverlay(
                    line = uiState.currentDialogue,
                    onAdvance = viewModel::advanceDialogue,
                    onSelectChoice = viewModel::selectDialogueChoice,
                    modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
                )
            }
            AppScreen.ENDING -> {
                EndingScreenOverlay(
                    ending = uiState.activeEnding,
                    save = uiState.save,
                    onReplayChapters = {
                        viewModel.returnToTitle()
                        viewModel.toggleChapterSelect(true)
                    },
                    onTitle = viewModel::returnToTitle
                )
            }
        }

        if (uiState.showPauseMenu) {
            PauseDialog(
                chapter = uiState.save.safeChapter,
                onResume = viewModel::togglePause,
                onRestartChapter = viewModel::restartCurrentChapter,
                onOpenChapters = {
                    viewModel.togglePause()
                    viewModel.toggleChapterSelect(true)
                },
                onTitle = viewModel::returnToTitle
            )
        }

        if (uiState.showChapterSelect) {
            ChapterSelectDialog(
                highestUnlocked = uiState.save.safeHighestChapter,
                currentChapter = uiState.save.safeChapter,
                onSelectChapter = { ch -> viewModel.startChapter(ch) },
                onDismiss = { viewModel.toggleChapterSelect(false) }
            )
        }

        if (uiState.showCodex) {
            CodexDialog(
                save = uiState.save,
                onDismiss = { viewModel.toggleCodex(false) }
            )
        }
    }
}
