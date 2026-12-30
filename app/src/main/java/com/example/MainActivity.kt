package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.db.HafezPoetryCorpus
import com.example.data.firebase.configureAppCheck
import com.example.ui.components.GoldenParticleBackground
import com.example.ui.screens.AboutHafezScreen
import com.example.ui.screens.DailyFortuneScreen
import com.example.ui.screens.FortuneResultScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.IntentionScreen
import com.example.ui.screens.MyFortunesScreen
import com.example.ui.screens.PoetryReaderScreen
import com.example.ui.screens.PoetryTreasuryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShareCardScreen
import com.example.ui.theme.FalHafezTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.HafezViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI, ViewModel, or Firebase call
        configureAppCheck(this, intent)

        // STEP 2: Full-bleed edge-to-edge layout
        enableEdgeToEdge()

        HafezPoetryCorpus.ensureLoaded(applicationContext)

        setContent {
            FalHafezApp()
        }
    }
}

@Composable
fun FalHafezApp(viewModel: HafezViewModel = viewModel()) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val selectedIntention by viewModel.selectedIntention.collectAsStateWithLifecycle()
    val isBookOpening by viewModel.isBookOpening.collectAsStateWithLifecycle()
    val activePoem by viewModel.activePoem.collectAsStateWithLifecycle()
    val interpretationState by viewModel.interpretationState.collectAsStateWithLifecycle()
    val narratorState by viewModel.narratorState.collectAsStateWithLifecycle()
    val savedFortunes by viewModel.savedFortunes.collectAsStateWithLifecycle()
    val favoritePoemIds by viewModel.favoritePoemIds.collectAsStateWithLifecycle()
    val dailyPoem by viewModel.dailyPoem.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()

    val bookPreviewVerse = activePoem?.firstVerse ?: "نیت کن و دیوان را بگشا"
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeMessage()
    }

    FalHafezTheme(
        darkTheme = prefs.darkTheme,
        poemFontChoice = prefs.fontChoice,
        textScale = prefs.textScale
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            GoldenParticleBackground(
                darkTheme = prefs.darkTheme,
                reducedMotion = prefs.reducedMotion
            )

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Crossfade(
                        targetState = currentScreen,
                        animationSpec = tween(durationMillis = if (prefs.reducedMotion) 60 else 280),
                        label = "screen_crossfade"
                    ) { screen ->
                        when (screen) {
                            is AppScreen.Home -> {
                                HomeDashboardScreen(
                                    isBookOpening = isBookOpening,
                                    reducedMotion = prefs.reducedMotion,
                                    musicEnabled = prefs.musicEnabled,
                                    previewVerse = bookPreviewVerse,
                                    onToggleMusic = { viewModel.toggleMusic(!prefs.musicEnabled) },
                                    onOpenSettings = { viewModel.navigateTo(AppScreen.Settings) },
                                    onStartIntention = { viewModel.navigateTo(AppScreen.Intention) },
                                    onInstantRandomFortune = { viewModel.triggerFortuneReveal("random") },
                                    onOpenDailyFortune = { viewModel.navigateTo(AppScreen.DailyFortune) },
                                    onOpenTreasury = { viewModel.navigateTo(AppScreen.Treasury) },
                                    onOpenMyFortunes = { viewModel.navigateTo(AppScreen.MyFortunes) },
                                    onOpenReader = {
                                        viewModel.navigateTo(AppScreen.PoetryReader(viewModel.getRandomPoemIdForReader()))
                                    },
                                    onOpenAbout = { viewModel.navigateTo(AppScreen.About) }
                                )
                            }

                            is AppScreen.Intention -> {
                                IntentionScreen(
                                    selectedIntention = selectedIntention,
                                    isBookOpening = isBookOpening,
                                    reducedMotion = prefs.reducedMotion,
                                    previewVerse = bookPreviewVerse,
                                    onSelectIntention = viewModel::selectIntention,
                                    onDrawFortune = { viewModel.triggerFortuneReveal("random") },
                                    onBack = { viewModel.navigateBack() }
                                )
                            }

                            is AppScreen.FortuneResult -> {
                                key(screen.fortuneId ?: screen.poemId) {
                                    val poem = HafezPoetryCorpus.findById(screen.poemId)
                                        ?: HafezPoetryCorpus.poems.first()
                                    val saved = savedFortunes.firstOrNull { it.id == screen.fortuneId }
                                    FortuneResultScreen(
                                        poem = poem,
                                        intention = selectedIntention,
                                        savedFortune = saved,
                                        isPoemFavorite = poem.id in favoritePoemIds,
                                        interpretationState = interpretationState,
                                        narratorState = narratorState,
                                        onBack = { viewModel.navigateBack() },
                                        onRetryAiInterpretation = {
                                            viewModel.requestAiInterpretation(poem, selectedIntention, screen.fortuneId)
                                        },
                                        onToggleFavoritePoem = { viewModel.toggleFavoritePoem(poem.id) },
                                        onToggleFavoriteFortune = {
                                            saved?.let { viewModel.toggleFavoriteFortune(it) }
                                        },
                                        onSaveNote = { note ->
                                            saved?.let { viewModel.updateFortuneNote(it, note) }
                                        },
                                        onPlayPauseVoice = {
                                            if (narratorState.isPlaying && narratorState.activePoemId == poem.id) {
                                                viewModel.voiceNarrator.pause()
                                            } else {
                                                viewModel.voiceNarrator.playPoem(poem, 0)
                                            }
                                        },
                                        onToggleRepeatVerse = { viewModel.voiceNarrator.toggleRepeatVerse() },
                                        onOpenShareCard = { shortText ->
                                            viewModel.navigateTo(AppScreen.ShareCard(poem.id, shortText))
                                        },
                                        onInstallPersianVoice = {
                                            viewModel.voiceNarrator.openPersianVoiceSettings(context)
                                        },
                                        onRecheckVoice = {
                                            viewModel.voiceNarrator.recheckPersianVoice()
                                        },
                                        onInstantNewRandom = { viewModel.triggerFortuneReveal("random") },
                                        onDrawAnother = { viewModel.navigateTo(AppScreen.Intention) }
                                    )
                                }
                            }

                            is AppScreen.DailyFortune -> {
                                DailyFortuneScreen(
                                    dailyPoem = dailyPoem,
                                    onOpenFullReading = { viewModel.triggerFortuneReveal("daily") },
                                    onOpenShareCard = {
                                        viewModel.navigateTo(
                                            AppScreen.ShareCard(dailyPoem.id, dailyPoem.curatedMessage)
                                        )
                                    },
                                    onBack = { viewModel.navigateBack() }
                                )
                            }

                            is AppScreen.Treasury -> {
                                PoetryTreasuryScreen(
                                    favoritePoemIds = favoritePoemIds,
                                    onOpenPoem = { poem ->
                                        viewModel.navigateTo(AppScreen.PoetryReader(poem.id))
                                    },
                                    onToggleFavorite = viewModel::toggleFavoritePoem,
                                    onBack = { viewModel.navigateBack() }
                                )
                            }

                            is AppScreen.PoetryReader -> {
                                val poem = HafezPoetryCorpus.findById(screen.poemId)
                                    ?: HafezPoetryCorpus.poems.first()
                                PoetryReaderScreen(
                                    poem = poem,
                                    narratorState = narratorState,
                                    preferences = prefs,
                                    onPlayFromVerse = { idx -> viewModel.voiceNarrator.playPoem(poem, idx) },
                                    onPause = { viewModel.voiceNarrator.pause() },
                                    onStop = { viewModel.voiceNarrator.stop() },
                                    onToggleRepeat = { viewModel.voiceNarrator.toggleRepeatVerse() },
                                    onVoiceSpeedChange = viewModel::setVoiceSpeed,
                                    onVoiceVolumeChange = viewModel::setVoiceVolume,
                                    onToggleMusic = { viewModel.toggleMusic(!prefs.musicEnabled) },
                                    onMusicVolumeChange = viewModel::setMusicVolume,
                                    onOpenShareCard = {
                                        viewModel.navigateTo(AppScreen.ShareCard(poem.id, poem.curatedMessage))
                                    },
                                    onInstallPersianVoice = {
                                        viewModel.voiceNarrator.openPersianVoiceSettings(context)
                                    },
                                    onRecheckVoice = {
                                        viewModel.voiceNarrator.recheckPersianVoice()
                                    },
                                    onBack = { viewModel.navigateBack() }
                                )
                            }

                            is AppScreen.MyFortunes -> {
                                MyFortunesScreen(
                                    fortunes = savedFortunes,
                                    favoritePoemIds = favoritePoemIds,
                                    currentUser = currentUser,
                                    cloudSyncStatus = cloudSyncStatus,
                                    onOpenFortune = viewModel::openSavedFortune,
                                    onToggleFavoriteFortune = viewModel::toggleFavoriteFortune,
                                    onUpdateNote = viewModel::updateFortuneNote,
                                    onDeleteFortune = viewModel::deleteFortune,
                                    onOpenPoem = { poemId -> viewModel.navigateTo(AppScreen.PoetryReader(poemId)) },
                                    onAuthChanged = viewModel::onAuthStateChangedManual,
                                    onShowMessage = viewModel::showMessage,
                                    onBack = { viewModel.navigateBack() }
                                )
                            }

                            is AppScreen.ShareCard -> {
                                val poem = HafezPoetryCorpus.findById(screen.poemId)
                                    ?: HafezPoetryCorpus.poems.first()
                                ShareCardScreen(
                                    poem = poem,
                                    shortInterpretation = screen.shortInterpretation,
                                    onShowMessage = viewModel::showMessage,
                                    onBack = { viewModel.navigateBack() }
                                )
                            }

                            is AppScreen.About -> {
                                AboutHafezScreen(onBack = { viewModel.navigateBack() })
                            }

                            is AppScreen.Settings -> {
                                SettingsScreen(
                                    preferences = prefs,
                                    currentUser = currentUser,
                                    onSetDarkTheme = viewModel::setDarkTheme,
                                    onSetFontChoice = viewModel::setFontChoice,
                                    onSetTextScale = viewModel::setTextScale,
                                    onSetReducedMotion = viewModel::setReducedMotion,
                                    onSetAnimationIntensity = viewModel::setAnimationIntensity,
                                    onSetMusicEnabled = viewModel::toggleMusic,
                                    onSetMusicVolume = viewModel::setMusicVolume,
                                    onSetSfxEnabled = viewModel::setSfxEnabled,
                                    onSetSfxVolume = viewModel::setSfxVolume,
                                    onSetVoiceSpeed = viewModel::setVoiceSpeed,
                                    onSetVoiceVolume = viewModel::setVoiceVolume,
                                    onClearHistory = viewModel::clearHistory,
                                    onAuthChanged = viewModel::onAuthStateChangedManual,
                                    onBack = { viewModel.navigateBack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
