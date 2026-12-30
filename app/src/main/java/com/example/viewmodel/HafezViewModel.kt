package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.FavoritePoemEntity
import com.example.data.db.HafezDatabase
import com.example.data.db.HafezPoetryCorpus
import com.example.data.db.SavedFortuneEntity
import com.example.data.firebase.CloudSyncRepository
import com.example.data.firebase.FirebaseAiInterpretationRepository
import com.example.data.model.FortuneInterpretation
import com.example.data.model.HafezPoem
import com.example.data.model.IntentionCategory
import com.example.data.model.InterpretationUiState
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.media.HafezVoiceNarrator
import com.example.media.NarratorState
import com.example.media.PersianSoundEngine
import com.example.ui.theme.PersianFontChoice
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.security.SecureRandom
import java.util.Calendar
import java.util.UUID
import kotlin.random.Random

sealed interface AppScreen {
    data object Home : AppScreen
    data object Intention : AppScreen
    data class FortuneResult(val poemId: String, val fortuneId: String?, val source: String) : AppScreen
    data object DailyFortune : AppScreen
    data object Treasury : AppScreen
    data class PoetryReader(val poemId: String) : AppScreen
    data object MyFortunes : AppScreen
    data class ShareCard(val poemId: String, val shortInterpretation: String) : AppScreen
    data object About : AppScreen
    data object Settings : AppScreen
}

class HafezViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val corpusReady = HafezPoetryCorpus.ensureLoaded(application)
    private val db = HafezDatabase.getInstance(application)
    private val dao = db.hafezDao()
    private val prefsRepo = UserPreferencesRepository(application)
    private val aiRepo = FirebaseAiInterpretationRepository()
    private val cloudSyncRepo: CloudSyncRepository? = try {
        CloudSyncRepository(application)
    } catch (e: Exception) {
        Log.w("HafezVM", "CloudSyncRepository unavailable: ${e.message}")
        null
    }

    val soundEngine = PersianSoundEngine()
    val voiceNarrator = HafezVoiceNarrator(application)

    private val secureRandom = SecureRandom()
    private val shuffledDeck = ArrayDeque<String>()
    private var lastDrawnPoemId: String? = null
    private var revealJob: Job? = null
    private var aiInterpretationJob: Job? = null
    private var cloudFortunesJob: Job? = null
    private var cloudFavoritesJob: Job? = null

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserPreferences()
        )

    val narratorState: StateFlow<NarratorState> = voiceNarrator.state

    val savedFortunes: StateFlow<List<SavedFortuneEntity>> = dao.observeAllFortunes()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val favoritePoemIds: StateFlow<Set<String>> = dao.observeFavoritePoems()
        .map { list -> list.map { it.poemId }.toSet() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptySet()
        )

    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Home)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()
    private val backStack = ArrayDeque<AppScreen>()

    private val _selectedIntention = MutableStateFlow(IntentionCategory.OPEN)
    val selectedIntention: StateFlow<IntentionCategory> = _selectedIntention.asStateFlow()

    private val _isBookOpening = MutableStateFlow(false)
    val isBookOpening: StateFlow<Boolean> = _isBookOpening.asStateFlow()

    private val _activePoem = MutableStateFlow<HafezPoem?>(null)
    val activePoem: StateFlow<HafezPoem?> = _activePoem.asStateFlow()

    private val _activeFortuneId = MutableStateFlow<String?>(null)
    val activeFortuneId: StateFlow<String?> = _activeFortuneId.asStateFlow()

    private val _interpretationState = MutableStateFlow<InterpretationUiState>(InterpretationUiState.Idle)
    val interpretationState: StateFlow<InterpretationUiState> = _interpretationState.asStateFlow()

    private val _dailyPoem = MutableStateFlow(computeDailyPoem())
    val dailyPoem: StateFlow<HafezPoem> = _dailyPoem.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _currentUser = MutableStateFlow<FirebaseUser?>(
        try { Firebase.auth.currentUser } catch (_: Exception) { null }
    )
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    private val _cloudSyncStatus = MutableStateFlow<String?>(null)
    val cloudSyncStatus: StateFlow<String?> = _cloudSyncStatus.asStateFlow()

    private val authListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
        _currentUser.value = user
        if (user != null && user.uid.isNotBlank()) {
            attachCloudListeners(user.uid)
        } else {
            detachCloudListeners()
            _cloudSyncStatus.value = null
        }
    }

    init {
        try {
            Firebase.auth.addAuthStateListener(authListener)
        } catch (_: Exception) {
        }

        viewModelScope.launch {
            preferences.collect { pref ->
                soundEngine.updateVolumes(
                    musicVol = pref.musicVolume,
                    sfxVol = pref.sfxVolume,
                    sfxOn = pref.sfxEnabled
                )
                voiceNarrator.updateSettings(
                    rate = pref.voiceSpeed,
                    vol = pref.voiceVolume
                )
                // Respect never-autoplay rule: only keep running if explicitly enabled
                if (!pref.musicEnabled) {
                    soundEngine.setMusicEnabled(false)
                }
                if (lastDrawnPoemId == null && pref.lastDrawnPoemId.isNotBlank()) {
                    lastDrawnPoemId = pref.lastDrawnPoemId
                }
            }
        }
    }

    private fun attachCloudListeners(uid: String) {
        detachCloudListeners()
        val repo = cloudSyncRepo ?: return
        _cloudSyncStatus.value = "همگام‌سازی ابری فعال است"

        cloudFortunesJob = viewModelScope.launch {
            repo.observeFortunes(uid)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    _cloudSyncStatus.value = "خطا در همگام‌سازی ابری: ${(fsError ?: error).localizedMessage}"
                }
                .collect { cloudList ->
                    cloudList.forEach { cf ->
                        if (cf.id.isNotBlank() && HafezPoetryCorpus.findById(cf.poemId) != null) {
                            val millis = cf.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                            dao.upsertFortune(
                                SavedFortuneEntity(
                                    id = cf.id,
                                    poemId = cf.poemId,
                                    intentionCategoryId = cf.intentionCategory,
                                    generalInterpretation = cf.interpretationSummary,
                                    mainMessage = cf.mainMessage,
                                    intentionInterpretation = cf.intentionInterpretation,
                                    positiveSigns = cf.positiveSigns,
                                    warnings = cf.warnings,
                                    recommendation = cf.recommendation,
                                    note = cf.note,
                                    favorite = cf.favorite,
                                    source = cf.source,
                                    createdAtMillis = millis,
                                    updatedAtMillis = cf.updatedAt?.toDate()?.time ?: millis
                                )
                            )
                        }
                    }
                }
        }

        cloudFavoritesJob = viewModelScope.launch {
            repo.observeFavoritePoems(uid)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                }
                .collect { cloudFavs ->
                    cloudFavs.forEach { fav ->
                        if (HafezPoetryCorpus.findById(fav.poemId) != null) {
                            dao.addFavoritePoem(
                                FavoritePoemEntity(
                                    poemId = fav.poemId,
                                    createdAtMillis = fav.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                                )
                            )
                        }
                    }
                }
        }
    }

    private fun detachCloudListeners() {
        cloudFortunesJob?.cancel()
        cloudFortunesJob = null
        cloudFavoritesJob?.cancel()
        cloudFavoritesJob = null
    }

    fun navigateTo(screen: AppScreen, replaceCurrent: Boolean = false) {
        if (_currentScreen.value != screen) {
            if (!replaceCurrent) {
                backStack.addLast(_currentScreen.value)
            }
            _currentScreen.value = screen
        }
    }

    fun navigateBack(): Boolean {
        return if (backStack.isNotEmpty()) {
            _currentScreen.value = backStack.removeLast()
            true
        } else if (_currentScreen.value != AppScreen.Home) {
            _currentScreen.value = AppScreen.Home
            true
        } else {
            false
        }
    }

    fun selectIntention(category: IntentionCategory) {
        _selectedIntention.value = category
    }

    /**
     * Unbiased random selection strictly independent of the chosen intention category.
     * Uses a Fisher-Yates shuffle bag so every poem in the corpus is drawn once before
     * reshuffling, and never repeats the last drawn poem consecutively (even across restarts).
     */
    private fun pickUnbiasedRandomPoem(): HafezPoem {
        val all = HafezPoetryCorpus.poems
        if (all.isEmpty()) error("HafezPoetryCorpus is empty")
        if (shuffledDeck.isEmpty()) {
            val rng = Random(System.nanoTime() xor secureRandom.nextLong())
            val freshOrder = all.map { it.id }.shuffled(rng).toMutableList()
            if (freshOrder.size > 1 && lastDrawnPoemId != null && freshOrder.first() == lastDrawnPoemId) {
                val swapIdx = rng.nextInt(1, freshOrder.size)
                val tmp = freshOrder[0]
                freshOrder[0] = freshOrder[swapIdx]
                freshOrder[swapIdx] = tmp
            }
            freshOrder.forEach { shuffledDeck.addLast(it) }
        } else if (shuffledDeck.size > 1 && lastDrawnPoemId != null && shuffledDeck.first() == lastDrawnPoemId) {
            shuffledDeck.addLast(shuffledDeck.removeFirst())
        }

        val nextId = shuffledDeck.removeFirst()
        val chosen = HafezPoetryCorpus.findById(nextId) ?: all.first()
        lastDrawnPoemId = chosen.id
        viewModelScope.launch(Dispatchers.IO) {
            try {
                prefsRepo.setLastDrawnPoemId(chosen.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("HafezRandom", "Failed to persist lastDrawnPoemId: ${e.message}")
            }
        }
        Log.d("HafezRandom", "Drew ${chosen.id} (ghazal #${chosen.ghazalNumber}), remaining=${shuffledDeck.size}")
        return chosen
    }

    fun getRandomPoemIdForReader(): String = _activePoem.value?.id ?: pickUnbiasedRandomPoem().id

    /**
     * Date-based deterministic Daily Fortune independent of random fortune requests.
     */
    private fun computeDailyPoem(): HafezPoem {
        val cal = Calendar.getInstance()
        val seed = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
        val all = HafezPoetryCorpus.poems
        return all[Math.floorMod(seed, all.size)]
    }

    fun triggerFortuneReveal(source: String = "random") {
        if (_isBookOpening.value) return
        aiInterpretationJob?.cancel()
        aiInterpretationJob = null

        val poem = if (source == "daily") computeDailyPoem() else pickUnbiasedRandomPoem()
        val intention = _selectedIntention.value
        val fortuneId = "f_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val isOnResultScreen = _currentScreen.value is AppScreen.FortuneResult

        _activePoem.value = poem
        _activeFortuneId.value = fortuneId
        _interpretationState.value = InterpretationUiState.Idle
        _isBookOpening.value = true

        soundEngine.playPageTurn()
        revealJob = viewModelScope.launch {
            try {
                val animDelay = when {
                    isOnResultScreen -> 120L
                    preferences.value.reducedMotion -> 250L
                    else -> 1250L
                }
                if (animDelay >= 250L) {
                    delay(animDelay / 2)
                    soundEngine.playGoldenChime()
                    delay(animDelay / 2)
                } else {
                    delay(animDelay)
                    soundEngine.playGoldenChime()
                }
            } finally {
                _isBookOpening.value = false
            }

            // Immediately navigate without blocking on Room or Firestore I/O
            navigateTo(
                AppScreen.FortuneResult(poem.id, fortuneId, source),
                replaceCurrent = isOnResultScreen
            )

            // Persist initial authentic reading asynchronously
            val fallback = buildCuratedInterpretation(poem, intention)
            val entity = SavedFortuneEntity(
                id = fortuneId,
                poemId = poem.id,
                intentionCategoryId = intention.id,
                generalInterpretation = fallback.generalInterpretation,
                mainMessage = fallback.mainMessage,
                intentionInterpretation = fallback.intentionInterpretation,
                positiveSigns = fallback.positiveSigns,
                warnings = fallback.warnings,
                recommendation = fallback.recommendation,
                source = source
            )
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    dao.upsertFortune(entity)
                    if (_currentUser.value != null) {
                        cloudSyncRepo?.upsertFortune(entity)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("HafezVM", "Failed to persist fortune $fortuneId: ${e.message}")
                }
            }

            requestAiInterpretation(poem, intention, fortuneId)
        }
    }

    private fun isFirebaseInitialized(): Boolean = try {
        FirebaseApp.getApps(getApplication()).isNotEmpty()
    } catch (_: Exception) {
        false
    }

    fun requestAiInterpretation(
        poem: HafezPoem,
        intention: IntentionCategory,
        fortuneId: String? = null
    ) {
        aiInterpretationJob?.cancel()
        aiInterpretationJob = viewModelScope.launch {
            val fallback = buildCuratedInterpretation(poem, intention)
            if (!isFirebaseInitialized()) {
                _interpretationState.value = InterpretationUiState.Ready(fallback)
                return@launch
            }
            _interpretationState.value = InterpretationUiState.Loading
            val result = aiRepo.generateInterpretation(
                poem = poem,
                intention = intention,
                onStreamProgress = { preview ->
                    if (fortuneId == null || _activeFortuneId.value == fortuneId) {
                        _interpretationState.value = InterpretationUiState.Streaming(preview)
                    }
                }
            )
            if (fortuneId != null && _activeFortuneId.value != fortuneId) return@launch
            result.fold(
                onSuccess = { aiInterp ->
                    _interpretationState.value = InterpretationUiState.Ready(aiInterp)
                    if (fortuneId != null) {
                        val existing = savedFortunes.value.firstOrNull { it.id == fortuneId }
                        val updated = (existing ?: SavedFortuneEntity(
                            id = fortuneId,
                            poemId = poem.id,
                            intentionCategoryId = intention.id,
                            generalInterpretation = aiInterp.generalInterpretation,
                            mainMessage = aiInterp.mainMessage,
                            intentionInterpretation = aiInterp.intentionInterpretation,
                            positiveSigns = aiInterp.positiveSigns,
                            warnings = aiInterp.warnings,
                            recommendation = aiInterp.recommendation
                        )).copy(
                            generalInterpretation = aiInterp.generalInterpretation,
                            mainMessage = aiInterp.mainMessage,
                            intentionInterpretation = aiInterp.intentionInterpretation,
                            positiveSigns = aiInterp.positiveSigns,
                            warnings = aiInterp.warnings,
                            recommendation = aiInterp.recommendation,
                            generatedByAi = true,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                        viewModelScope.launch(Dispatchers.IO) {
                            try {
                                dao.upsertFortune(updated)
                                if (_currentUser.value != null) {
                                    cloudSyncRepo?.upsertFortune(updated)
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Log.w("HafezVM", "Failed to update AI fortune $fortuneId: ${e.message}")
                            }
                        }
                    }
                },
                onFailure = { error ->
                    _interpretationState.value = InterpretationUiState.Error(
                        message = error.localizedMessage ?: "امکان دریافت تفسیر هوشمند در این لحظه وجود ندارد.",
                        fallbackInterpretation = fallback
                    )
                }
            )
        }
    }

    fun buildCuratedInterpretation(poem: HafezPoem, intention: IntentionCategory): FortuneInterpretation {
        val hint = poem.curatedIntentionHint.trim()
        val intentionText = when (intention) {
            IntentionCategory.LOVE ->
                "درباره نیت عشق و دلبستگی تو، پیام این غزل چنین است: $hint"
            IntentionCategory.MARRIAGE ->
                "در پیوند با ازدواج و همسفری در زندگی، سخن حافظ برای تو این است: $hint"
            IntentionCategory.CAREER ->
                "در مسیر کار، کوشش و پیشرفت شغلی، رهنمود این فال چنین است: $hint"
            IntentionCategory.WEALTH ->
                "در باب روزی، برکت و سامان مالی، پیام حافظ برای تو این است: $hint"
            IntentionCategory.FAMILY ->
                "درباره آرامش خانه و همدلی خانواده، این غزل چنین یادآور می‌شود: $hint"
            IntentionCategory.FUTURE ->
                "برای افق پیش رو و امید به فردا، پیام این فال برای تو چنین است: $hint"
            IntentionCategory.DECISION ->
                "در هنگام تصمیم‌گیری و انتخاب راه درست، توصیه حافظ به تو این است: $hint"
            IntentionCategory.OPEN ->
                "پاسخ حافظ به رازی که در دل داری چنین است: $hint"
        }
        return FortuneInterpretation(
            generalInterpretation = poem.curatedSummary,
            mainMessage = poem.curatedMessage,
            intentionInterpretation = intentionText,
            positiveSigns = poem.curatedPositiveSigns,
            warnings = poem.curatedWarnings,
            recommendation = poem.curatedRecommendation,
            generatedByAi = false
        )
    }

    fun toggleFavoritePoem(poemId: String) {
        viewModelScope.launch {
            val currentlyFav = poemId in favoritePoemIds.value
            if (currentlyFav) {
                dao.removeFavoritePoem(poemId)
                _snackbarMessage.value = "از غزل‌های برگزیده حذف شد."
            } else {
                dao.addFavoritePoem(FavoritePoemEntity(poemId))
                _snackbarMessage.value = "به غزل‌های برگزیده افزوده شد."
            }
            if (_currentUser.value != null) {
                cloudSyncRepo?.setFavoritePoem(poemId, !currentlyFav)
            }
        }
    }

    fun toggleFavoriteFortune(fortune: SavedFortuneEntity) {
        viewModelScope.launch {
            val newFav = !fortune.favorite
            dao.updateFortuneFavorite(fortune.id, newFav, System.currentTimeMillis())
            if (_currentUser.value != null) {
                cloudSyncRepo?.updateFortuneMeta(fortune.id, fortune.note, newFav)
            }
            _snackbarMessage.value = if (newFav) "فال در برگزیده‌ها ذخیره شد." else "از برگزیده‌ها برداشته شد."
        }
    }

    fun updateFortuneNote(fortune: SavedFortuneEntity, note: String) {
        viewModelScope.launch {
            val clean = note.trim().take(2000)
            dao.updateFortuneNote(fortune.id, clean, System.currentTimeMillis())
            if (_currentUser.value != null) {
                cloudSyncRepo?.updateFortuneMeta(fortune.id, clean, fortune.favorite)
            }
            _snackbarMessage.value = "یادداشت شخصی ذخیره شد."
        }
    }

    fun deleteFortune(fortuneId: String) {
        viewModelScope.launch {
            dao.deleteFortune(fortuneId)
            if (_currentUser.value != null) {
                cloudSyncRepo?.deleteFortune(fortuneId)
            }
            _snackbarMessage.value = "فال از تاریخچه حذف شد."
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            dao.clearHistory()
            _snackbarMessage.value = "تاریخچه فال‌ها پاک شد."
        }
    }

    fun openSavedFortune(fortune: SavedFortuneEntity) {
        val poem = HafezPoetryCorpus.findById(fortune.poemId) ?: return
        val interp = FortuneInterpretation(
            generalInterpretation = fortune.generalInterpretation,
            mainMessage = fortune.mainMessage,
            intentionInterpretation = fortune.intentionInterpretation,
            positiveSigns = fortune.positiveSigns,
            warnings = fortune.warnings,
            recommendation = fortune.recommendation,
            generatedByAi = fortune.generatedByAi
        )
        _selectedIntention.value = IntentionCategory.fromId(fortune.intentionCategoryId)
        _activePoem.value = poem
        _activeFortuneId.value = fortune.id
        _interpretationState.value = InterpretationUiState.Ready(interp)
        navigateTo(AppScreen.FortuneResult(poem.id, fortune.id, fortune.source))
    }

    fun toggleMusic(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setMusicEnabled(enabled)
            soundEngine.setMusicEnabled(enabled)
        }
    }

    fun setDarkTheme(enabled: Boolean) = viewModelScope.launch { prefsRepo.setDarkTheme(enabled) }
    fun setFontChoice(choice: PersianFontChoice) = viewModelScope.launch { prefsRepo.setFontChoice(choice) }
    fun setTextScale(scale: Float) = viewModelScope.launch { prefsRepo.setTextScale(scale) }
    fun setAnimationIntensity(v: Float) = viewModelScope.launch { prefsRepo.setAnimationIntensity(v) }
    fun setReducedMotion(v: Boolean) = viewModelScope.launch { prefsRepo.setReducedMotion(v) }
    fun setMusicVolume(v: Float) = viewModelScope.launch {
        prefsRepo.setMusicVolume(v)
        soundEngine.updateVolumes(v, preferences.value.sfxVolume, preferences.value.sfxEnabled)
    }
    fun setSfxEnabled(v: Boolean) = viewModelScope.launch { prefsRepo.setSfxEnabled(v) }
    fun setSfxVolume(v: Float) = viewModelScope.launch { prefsRepo.setSfxVolume(v) }
    fun setVoiceSpeed(v: Float) = viewModelScope.launch {
        prefsRepo.setVoiceSpeed(v)
        voiceNarrator.updateSettings(v, preferences.value.voiceVolume)
    }
    fun setVoiceVolume(v: Float) = viewModelScope.launch {
        prefsRepo.setVoiceVolume(v)
        voiceNarrator.updateSettings(preferences.value.voiceSpeed, v)
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun consumeMessage() {
        _snackbarMessage.value = null
    }

    fun onAuthStateChangedManual() {
        _currentUser.value = try { Firebase.auth.currentUser } catch (_: Exception) { null }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            Firebase.auth.removeAuthStateListener(authListener)
        } catch (_: Exception) {
        }
        detachCloudListeners()
        soundEngine.release()
        voiceNarrator.release()
    }
}
