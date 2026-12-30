package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.EndingType
import com.example.data.StoryRepository
import com.example.data.StorySave
import com.example.game.audio.SoundEngine
import com.example.game.engine.GameEngineBridge
import com.example.game.engine.WorldBuilder
import com.example.game.model.DialogueChoice
import com.example.game.model.DialogueLine
import com.example.game.model.GameEvent
import com.example.game.model.GameHudSnapshot
import com.example.game.story.StoryContent
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppScreen {
    TITLE,
    PLAYING,
    ENDING
}

data class SolsticeUiState(
    val isLoadingSave: Boolean = true,
    val syncError: String? = null,
    val screen: AppScreen = AppScreen.TITLE,
    val save: StorySave = StorySave(),
    val hud: GameHudSnapshot = GameHudSnapshot(),
    val activeDialogueQueue: List<DialogueLine> = emptyList(),
    val chapterObjectiveDone: Boolean = false,
    val showPauseMenu: Boolean = false,
    val showChapterSelect: Boolean = false,
    val showCodex: Boolean = false,
    val toastMessage: String? = null,
    val activeEnding: EndingType = EndingType.NONE
) {
    val currentDialogue: DialogueLine? get() = activeDialogueQueue.firstOrNull()
}

class SolsticeGameViewModel(
    private val repository: StoryRepository,
    private val soundEngine: SoundEngine = SoundEngine()
) : ViewModel() {

    val bridge = GameEngineBridge()

    private val _uiState = MutableStateFlow(SolsticeUiState())
    val uiState: StateFlow<SolsticeUiState> = _uiState.asStateFlow()

    private var collectedInChapter = mutableSetOf<String>()
    private var litInChapter = mutableSetOf<String>()
    private var shatteredInChapter = mutableSetOf<String>()
    private var saveJob: Job? = null
    private var toastJob: Job? = null
    private var playtimeJob: Job? = null
    private var pendingEndingId: String? = null

    init {
        bridge.onHudSnapshot = { snapshot ->
            _uiState.update { it.copy(hud = snapshot) }
        }
        bridge.onGameEvent = { event, payload ->
            handleGameEvent(event, payload)
        }
        observeCloudSave()
        startPlaytimeTicker()
    }

    private fun observeCloudSave() {
        viewModelScope.launch {
            repository.ensureInitialSave()
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingSave = false,
                            syncError = err.localizedMessage ?: "Cloud save unavailable."
                        )
                    }
                }

            repository.observeMainSave()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    _uiState.update {
                        it.copy(
                            isLoadingSave = false,
                            syncError = root.localizedMessage ?: "Failed to sync story progress."
                        )
                    }
                }
                .collect { remoteSave ->
                    val effective = remoteSave ?: StorySave()
                    soundEngine.muted = effective.audioMuted
                    _uiState.update { state ->
                        if (state.screen == AppScreen.TITLE) {
                            bridge.requestLoadChapter(effective.safeChapter)
                        }
                        state.copy(
                            isLoadingSave = false,
                            save = effective,
                            syncError = null
                        )
                    }
                }
        }
    }

    private fun startPlaytimeTicker() {
        playtimeJob?.cancel()
        playtimeJob = viewModelScope.launch {
            while (true) {
                delay(15_000L)
                val state = _uiState.value
                if (state.screen == AppScreen.PLAYING && !state.showPauseMenu) {
                    val updated = state.save.copy(
                        playTimeSeconds = state.save.playTimeSeconds + 15L
                    )
                    _uiState.update { it.copy(save = updated) }
                    scheduleSave(updated)
                }
            }
        }
    }

    fun continueJourney() {
        val chapter = _uiState.value.save.safeChapter
        startChapter(chapter)
    }

    fun startNewJourney() {
        val current = _uiState.value.save
        viewModelScope.launch {
            repository.resetJourneyKeepEndings(
                endingsUnlocked = current.endingsUnlocked,
                audioMuted = current.audioMuted
            )
        }
        val reset = StorySave(
            userId = current.userId,
            currentChapter = 1L,
            highestChapterUnlocked = 1L,
            shardsCollected = 0L,
            harmonyScore = 50L,
            ambitionScore = 50L,
            relicsFound = emptyList(),
            choicesMade = emptyList(),
            endingsUnlocked = current.endingsUnlocked,
            playTimeSeconds = 0L,
            audioMuted = current.audioMuted,
            chapterComplete = false,
            lastEnding = ""
        )
        _uiState.update {
            it.copy(
                save = reset,
                showChapterSelect = false,
                showPauseMenu = false
            )
        }
        startChapter(1)
    }

    fun startChapter(chapter: Int) {
        val clamped = chapter.coerceIn(1, 4)
        collectedInChapter.clear()
        litInChapter.clear()
        shatteredInChapter.clear()
        pendingEndingId = null

        bridge.attractMode = false
        bridge.paused = false
        bridge.dialogueFrozen = true
        bridge.cutsceneTargetX = null
        bridge.requestLoadChapter(clamped)

        val save = _uiState.value.save
        val updatedSave = save.copy(
            currentChapter = clamped.toLong(),
            highestChapterUnlocked = maxOf(save.safeHighestChapter, clamped).toLong(),
            chapterComplete = false
        )
        val intro = StoryContent.introDialogue(clamped, updatedSave.choicesMade)

        _uiState.update {
            it.copy(
                screen = AppScreen.PLAYING,
                save = updatedSave,
                chapterObjectiveDone = false,
                activeDialogueQueue = intro,
                showPauseMenu = false,
                showChapterSelect = false,
                showCodex = false,
                activeEnding = EndingType.NONE
            )
        }
        scheduleSave(updatedSave)
        showToast("Chapter $clamped · ${StoryContent.chapterTitles[clamped]?.first.orEmpty()}")
    }

    fun restartCurrentChapter() {
        startChapter(_uiState.value.save.safeChapter)
    }

    fun returnToTitle() {
        bridge.attractMode = true
        bridge.paused = false
        bridge.dialogueFrozen = false
        bridge.cutsceneTargetX = null
        _uiState.update {
            it.copy(
                screen = AppScreen.TITLE,
                showPauseMenu = false,
                showChapterSelect = false,
                showCodex = false,
                activeDialogueQueue = emptyList()
            )
        }
    }

    fun togglePause() {
        val next = !_uiState.value.showPauseMenu
        bridge.paused = next
        _uiState.update { it.copy(showPauseMenu = next) }
    }

    fun toggleChapterSelect(show: Boolean) {
        _uiState.update { it.copy(showChapterSelect = show) }
    }

    fun toggleCodex(show: Boolean) {
        _uiState.update { it.copy(showCodex = show) }
    }

    fun toggleMute() {
        val nextMuted = !soundEngine.muted
        soundEngine.muted = nextMuted
        val updated = _uiState.value.save.copy(audioMuted = nextMuted)
        _uiState.update { it.copy(save = updated) }
        scheduleSave(updated)
    }

    fun advanceDialogue() {
        val currentQueue = _uiState.value.activeDialogueQueue
        if (currentQueue.isEmpty()) return
        val head = currentQueue.first()
        if (head.choices.isNotEmpty()) return // Must pick a choice

        head.rewardRelicId?.let { grantRelic(it) }

        val remaining = currentQueue.drop(1)
        if (remaining.isEmpty()) {
            bridge.dialogueFrozen = false
            bridge.cutsceneTargetX = null
            _uiState.update { it.copy(activeDialogueQueue = emptyList()) }
            val endingId = pendingEndingId
            if (endingId != null) {
                pendingEndingId = null
                finishWithEnding(endingId)
            }
        } else {
            soundEngine.playDialogueBlip()
            _uiState.update { it.copy(activeDialogueQueue = remaining) }
        }
    }

    fun selectDialogueChoice(choice: DialogueChoice) {
        soundEngine.playLanternIgnite()
        val state = _uiState.value
        val head = state.currentDialogue
        head?.rewardRelicId?.let { grantRelic(it) }

        val save = state.save
        val newChoices = (save.choicesMade + choice.id).distinct().take(16)
        val newHarmony = (save.safeHarmony + choice.harmonyDelta).coerceIn(0, 100)
        val newAmbition = (save.safeAmbition + choice.ambitionDelta).coerceIn(0, 100)
        val nextUnlocked = if (choice.completesChapter && save.safeChapter < 4) {
            maxOf(save.safeHighestChapter, save.safeChapter + 1)
        } else {
            save.safeHighestChapter
        }
        val newEndings = if (choice.unlocksEnding != null) {
            (save.endingsUnlocked + choice.unlocksEnding).distinct().take(6)
        } else {
            save.endingsUnlocked
        }

        val updatedSave = save.copy(
            harmonyScore = newHarmony.toLong(),
            ambitionScore = newAmbition.toLong(),
            choicesMade = newChoices,
            highestChapterUnlocked = nextUnlocked.toLong(),
            endingsUnlocked = newEndings,
            chapterComplete = choice.completesChapter || save.chapterComplete,
            lastEnding = choice.unlocksEnding ?: save.lastEnding
        )

        if (choice.completesChapter) {
            bridge.requestActivatePortal()
            soundEngine.playChapterFanfare()
        }
        if (choice.unlocksEnding != null) {
            pendingEndingId = choice.unlocksEnding
        }

        _uiState.update {
            it.copy(
                save = updatedSave,
                activeDialogueQueue = choice.nextLines
            )
        }
        scheduleSave(updatedSave)
        if (choice.alignmentTag.isNotBlank()) {
            showToast(choice.alignmentTag)
        }
    }

    private fun finishWithEnding(endingId: String) {
        val ending = EndingType.fromId(endingId)
        bridge.attractMode = true
        bridge.dialogueFrozen = false
        bridge.cutsceneTargetX = null
        soundEngine.playChapterFanfare()
        _uiState.update {
            it.copy(
                screen = AppScreen.ENDING,
                activeEnding = ending,
                activeDialogueQueue = emptyList()
            )
        }
    }

    private fun handleGameEvent(event: GameEvent, payload: String) {
        viewModelScope.launch {
            when (event) {
                GameEvent.SHARD_COLLECTED -> {
                    if (!collectedInChapter.add(payload)) return@launch
                    soundEngine.playShardChime()
                    val save = _uiState.value.save
                    val updated = save.copy(shardsCollected = (save.safeShards + 1).coerceAtMost(12).toLong())
                    _uiState.update { it.copy(save = updated) }
                    scheduleSave(updated)
                    checkObjectiveComplete()
                    showToast("Shard gathered!")
                }
                GameEvent.LANTERN_LIT -> {
                    if (!litInChapter.add(payload)) return@launch
                    soundEngine.playLanternIgnite()
                    checkObjectiveComplete()
                    showToast("Lantern ignited (${litInChapter.size}/3)")
                }
                GameEvent.CRYSTAL_SHATTERED -> {
                    if (!shatteredInChapter.add(payload)) return@launch
                    soundEngine.playCrystalShatter()
                    checkObjectiveComplete()
                    showToast("Tether shattered (${shatteredInChapter.size}/3)")
                }
                GameEvent.RELIC_FOUND -> {
                    grantRelic(payload)
                }
                GameEvent.NPC_INTERACT -> {
                    val state = _uiState.value
                    if (state.activeDialogueQueue.isNotEmpty()) return@launch
                    val chapterWorld = WorldBuilder.build(state.save.safeChapter)
                    val npc = chapterWorld.npcs.firstOrNull { it.id == payload }
                        ?: chapterWorld.npcs.firstOrNull()
                    if (npc != null) {
                        bridge.cutsceneTargetX = npc.x
                        bridge.cutsceneTargetY = npc.y
                        bridge.cutsceneTargetZ = npc.z
                    }
                    bridge.dialogueFrozen = true
                    soundEngine.playDialogueBlip()
                    val lines = StoryContent.npcDialogue(
                        chapter = state.save.safeChapter,
                        objectiveDone = state.chapterObjectiveDone,
                        choicesMade = state.save.choicesMade,
                        harmony = state.save.safeHarmony,
                        ambition = state.save.safeAmbition
                    )
                    _uiState.update { it.copy(activeDialogueQueue = lines) }
                }
                GameEvent.PORTAL_ENTER -> {
                    val cur = _uiState.value.save.safeChapter
                    soundEngine.playChapterFanfare()
                    if (cur < 4) {
                        startChapter(cur + 1)
                    } else {
                        val endingId = _uiState.value.save.lastEnding.ifBlank { EndingType.DAWN_RESTORED.id }
                        finishWithEnding(endingId)
                    }
                }
                GameEvent.PULSE_USED -> {
                    if (payload == "jump") soundEngine.playJump() else soundEngine.playPulse()
                }
                GameEvent.PLAYER_HIT -> {
                    soundEngine.playHit()
                    showToast("Struck! Watch the pulsing arcs.")
                }
                GameEvent.PLAYER_DEFEATED -> {
                    soundEngine.playHit()
                    showToast("Returned to the chapter beacon.")
                }
            }
        }
    }

    private fun checkObjectiveComplete() {
        val chapter = _uiState.value.save.safeChapter
        val done = when (chapter) {
            1, 3 -> collectedInChapter.size >= 3
            2 -> litInChapter.size >= 3
            else -> shatteredInChapter.size >= 3
        }
        if (done && !_uiState.value.chapterObjectiveDone) {
            _uiState.update { it.copy(chapterObjectiveDone = true) }
            soundEngine.playChapterFanfare()
            val who = if (chapter == 3 || chapter == 4) "Keeper Oren" else "Lyra"
            showToast("Objective complete! Speak with $who.")
        }
    }

    private fun grantRelic(relicId: String) {
        val save = _uiState.value.save
        if (relicId in save.relicsFound) return
        val updated = save.copy(relicsFound = (save.relicsFound + relicId).distinct().take(12))
        _uiState.update { it.copy(save = updated) }
        scheduleSave(updated)
        val title = StoryContent.relicById(relicId)?.title ?: "Ancient Relic"
        showToast("Relic discovered · $title")
    }

    private fun showToast(message: String) {
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            _uiState.update { it.copy(toastMessage = message) }
            delay(2800L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    private fun scheduleSave(save: StorySave) {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(350L)
            repository.updateProgress(save)
                .onFailure { err ->
                    _uiState.update { it.copy(syncError = err.localizedMessage) }
                }
        }
    }
}
