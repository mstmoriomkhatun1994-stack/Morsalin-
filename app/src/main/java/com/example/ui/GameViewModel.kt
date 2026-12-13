package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.GameSoundEngine
import com.example.data.GameCatalog
import com.example.data.PlayerPrefsRepository
import com.example.engine.GameSimulation
import com.example.engine.WorldMap
import com.example.model.AccessoryStyle
import com.example.model.BackpackStyle
import com.example.model.BattleMapId
import com.example.model.CareerStats
import com.example.model.GameMode
import com.example.model.GameSettings
import com.example.model.HairStyle
import com.example.model.HeadgearStyle
import com.example.model.HudButtonLayout
import com.example.model.HudControlId
import com.example.model.HudPreset
import com.example.model.MatchQueueType
import com.example.model.MissionDef
import com.example.model.MissionMetric
import com.example.model.OperatorSkin
import com.example.model.OutfitStyle
import com.example.model.ParachuteSkin
import com.example.model.PlayerProfile
import com.example.model.VictoryDanceStyle
import com.example.model.WeaponSkin
import com.example.model.defaultHudLayouts
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed class MatchmakingUiState {
    data object Idle : MatchmakingUiState()

    data class Searching(
        val elapsedSec: Int,
        val playersFound: Int,
        val maxPlayers: Int,
        val queueType: MatchQueueType,
        val mode: GameMode,
        val mapId: BattleMapId
    ) : MatchmakingUiState()

    data class Loading(
        val progress: Float,
        val statusText: String,
        val tipText: String,
        val readyToEnter: Boolean,
        val queueType: MatchQueueType,
        val mode: GameMode,
        val mapId: BattleMapId
    ) : MatchmakingUiState()
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PlayerPrefsRepository(application)
    val soundEngine = GameSoundEngine()

    private val _profile = MutableStateFlow(prefsRepo.loadProfile())
    val profile: StateFlow<PlayerProfile> = _profile.asStateFlow()

    private val _inspectedOperatorId = MutableStateFlow(_profile.value.selectedOperatorId)
    val inspectedOperatorId: StateFlow<String> = _inspectedOperatorId.asStateFlow()

    private val _activeSimulation = MutableStateFlow<GameSimulation?>(null)
    val activeSimulation: StateFlow<GameSimulation?> = _activeSimulation.asStateFlow()

    private val _matchmakingState = MutableStateFlow<MatchmakingUiState>(MatchmakingUiState.Idle)
    val matchmakingState: StateFlow<MatchmakingUiState> = _matchmakingState.asStateFlow()

    private val _lobbyEmoteTrigger = MutableStateFlow(0)
    val lobbyEmoteTrigger: StateFlow<Int> = _lobbyEmoteTrigger.asStateFlow()

    private val _invitedFriendIds = MutableStateFlow<Set<String>>(emptySet())
    val invitedFriendIds: StateFlow<Set<String>> = _invitedFriendIds.asStateFlow()

    private var recordedCurrentMatch = false
    private var matchmakingJob: Job? = null

    private val battleTips = listOf(
        "Tip: Swipe on your character in the Hangar Lobby to inspect gear or tap to play an Emote!",
        "Tip: Switch between Low, Medium, and High graphics or cap at 30 FPS for peak battery & frame pacing.",
        "Tip: Equip pets like Aero Falcon and K9-Volt in the Pet Bay to bring companions onto the podium.",
        "Tip: Head to Missions & Mail to claim Battle Coins and unlock Epic or Legendary characters."
    )

    init {
        soundEngine.setSoundEnabled(_profile.value.settings.soundEnabled)
    }

    fun selectQueueType(queueType: MatchQueueType) {
        soundEngine.playUiClick()
        updateProfile { it.copy(selectedQueueType = queueType) }
    }

    fun selectMode(mode: GameMode) {
        soundEngine.playUiClick()
        updateProfile { it.copy(selectedMode = mode) }
    }

    fun selectMap(mapId: BattleMapId) {
        soundEngine.playUiClick()
        updateProfile { it.copy(selectedMap = mapId) }
    }

    fun inspectOperator(operatorId: String) {
        soundEngine.playUiClick()
        val op = GameCatalog.getOperator(operatorId)
        _inspectedOperatorId.value = op.id
        if (GameCatalog.isOperatorUnlocked(op, _profile.value)) {
            selectOperator(op.id)
        }
    }

    fun selectOperator(operatorId: String) {
        soundEngine.playUiClick()
        val op = GameCatalog.getOperator(operatorId)
        if (!GameCatalog.isOperatorUnlocked(op, _profile.value)) return
        _inspectedOperatorId.value = op.id
        updateProfile {
            it.copy(
                selectedOperatorId = op.id,
                selectedOperatorSkin = OperatorSkin.DEFAULT_SIGNATURE,
                selectedHeadgear = op.defaultHeadgear,
                selectedHairStyle = op.defaultHairStyle,
                selectedHairColorIndex = -1,
                selectedOutfitStyle = op.defaultOutfitStyle,
                selectedJacketColorIndex = -1,
                selectedPantsColorIndex = -1,
                selectedGloveColorIndex = -1,
                selectedBackpackStyle = op.defaultBackpackStyle,
                selectedAccessory = op.defaultAccessory,
                selectedEmote = op.victoryDance
            )
        }
    }

    fun unlockOperator(operatorId: String): Boolean {
        val op = GameCatalog.getOperator(operatorId)
        val current = _profile.value
        if (GameCatalog.isOperatorUnlocked(op, current)) {
            selectOperator(op.id)
            return true
        }
        val cost = op.rarity.unlockCost
        if (current.stats.battleCoins < cost) return false

        soundEngine.playLoot()
        _inspectedOperatorId.value = op.id
        updateProfile {
            it.copy(
                unlockedOperatorIds = it.unlockedOperatorIds + op.id,
                selectedOperatorId = op.id,
                selectedOperatorSkin = OperatorSkin.DEFAULT_SIGNATURE,
                selectedHeadgear = op.defaultHeadgear,
                selectedHairStyle = op.defaultHairStyle,
                selectedHairColorIndex = -1,
                selectedOutfitStyle = op.defaultOutfitStyle,
                selectedJacketColorIndex = -1,
                selectedPantsColorIndex = -1,
                selectedGloveColorIndex = -1,
                selectedBackpackStyle = op.defaultBackpackStyle,
                selectedAccessory = op.defaultAccessory,
                selectedEmote = op.victoryDance,
                stats = it.stats.copy(battleCoins = it.stats.battleCoins - cost)
            )
        }
        return true
    }

    fun selectOperatorSkin(skin: OperatorSkin) {
        soundEngine.playUiClick()
        updateProfile { it.copy(selectedOperatorSkin = skin) }
    }

    fun selectHeadgear(style: HeadgearStyle) {
        soundEngine.playUiClick()
        updateProfile { it.copy(selectedHeadgear = style) }
    }

    fun selectHairStyle(style: HairStyle) {
        soundEngine.playUiClick()
        updateProfile { it.copy(selectedHairStyle = style) }
    }

    fun selectHairColor(index: Int) {
        soundEngine.playUiClick()
        updateProfile { it.copy(selectedHairColorIndex = index) }
    }

    fun selectOutfitStyle(style: OutfitStyle) {
        soundEngine.playUiClick()
        updateProfile { it.copy(selectedOutfitStyle = style) }
    }

    fun selectJacketColor(index: Int) {
        soundEngine.playUiClick()
        updateProfile {
            it.copy(
                selectedOperatorSkin = OperatorSkin.DEFAULT_SIGNATURE,
                selectedJacketColorIndex = index
            )
        }
    }

    fun selectPantsColor(index: Int) {
        soundEngine.playUiClick()
        updateProfile { it.copy(selectedPantsColorIndex = index) }
    }

    fun selectGloveColor(index: Int) {
        soundEngine.playUiClick()
        updateProfile { it.copy(selectedGloveColorIndex = index) }
    }

    fun selectBackpackStyle(style: BackpackStyle) {
        soundEngine.playUiClick()
        updateProfile { it.copy(selectedBackpackStyle = style) }
    }

    fun selectAccessory(style: AccessoryStyle) {
        soundEngine.playUiClick()
        updateProfile { it.copy(selectedAccessory = style) }
    }

    fun resetCharacterDefaults() {
        val op = GameCatalog.getOperator(_profile.value.selectedOperatorId)
        selectOperator(op.id)
    }

    fun selectParachuteSkin(skin: ParachuteSkin) {
        soundEngine.playUiClick()
        updateProfile { it.copy(selectedParachuteSkin = skin) }
    }

    fun selectLobbyWeapon(weaponId: String) {
        soundEngine.playUiClick()
        if (GameCatalog.weaponsById.containsKey(weaponId)) {
            updateProfile { it.copy(selectedLobbyWeaponId = weaponId) }
        }
    }

    fun equipWeaponSkin(weaponId: String, skin: WeaponSkin) {
        soundEngine.playUiClick()
        updateProfile {
            val next = it.equippedWeaponSkins.toMutableMap()
            next[weaponId] = skin
            it.copy(equippedWeaponSkins = next, selectedLobbyWeaponId = weaponId)
        }
    }

    fun selectLobbyEmote(style: VictoryDanceStyle) {
        soundEngine.playUiClick()
        updateProfile { it.copy(selectedEmote = style) }
        _lobbyEmoteTrigger.value += 1
    }

    fun triggerLobbyEmote() {
        soundEngine.playUiClick()
        _lobbyEmoteTrigger.value += 1
    }

    fun selectPet(petId: String?) {
        soundEngine.playUiClick()
        if (petId == null) {
            updateProfile { it.copy(selectedPetId = null) }
            return
        }
        val pet = GameCatalog.getPet(petId) ?: return
        if (GameCatalog.isPetUnlocked(pet, _profile.value)) {
            updateProfile { it.copy(selectedPetId = pet.id) }
        }
    }

    fun unlockPet(petId: String): Boolean {
        val pet = GameCatalog.getPet(petId) ?: return false
        val current = _profile.value
        if (GameCatalog.isPetUnlocked(pet, current)) {
            selectPet(pet.id)
            return true
        }
        if (current.stats.battleCoins < pet.unlockCost) return false
        soundEngine.playLoot()
        updateProfile {
            it.copy(
                unlockedPetIds = it.unlockedPetIds + pet.id,
                selectedPetId = pet.id,
                stats = it.stats.copy(battleCoins = it.stats.battleCoins - pet.unlockCost)
            )
        }
        return true
    }

    fun getMissionProgress(mission: MissionDef, stats: CareerStats): Int = when (mission.metric) {
        MissionMetric.MATCHES_PLAYED -> stats.matchesPlayed
        MissionMetric.TOTAL_KILLS -> stats.totalKills
        MissionMetric.TOTAL_WINS -> stats.wins
        MissionMetric.TOTAL_DAMAGE -> stats.totalDamage
    }

    fun claimMission(missionId: String): Boolean {
        val mission = GameCatalog.missions.firstOrNull { it.id == missionId } ?: return false
        val current = _profile.value
        if (current.claimedMissionIds.contains(mission.id)) return false
        if (getMissionProgress(mission, current.stats) < mission.targetValue) return false
        soundEngine.playLoot()
        updateProfile {
            it.copy(
                claimedMissionIds = it.claimedMissionIds + mission.id,
                stats = it.stats.copy(battleCoins = it.stats.battleCoins + mission.rewardCoins)
            )
        }
        return true
    }

    fun claimEvent(eventId: String): Boolean {
        val event = GameCatalog.events.firstOrNull { it.id == eventId } ?: return false
        val current = _profile.value
        if (current.claimedEventIds.contains(event.id)) return false
        if (current.stats.matchesPlayed < event.requiredMatches) return false
        soundEngine.playLoot()
        updateProfile {
            it.copy(
                claimedEventIds = it.claimedEventIds + event.id,
                stats = it.stats.copy(battleCoins = it.stats.battleCoins + event.rewardCoins)
            )
        }
        return true
    }

    fun claimMail(mailId: String): Boolean {
        val mail = GameCatalog.defaultMail.firstOrNull { it.id == mailId } ?: return false
        val current = _profile.value
        if (current.claimedMailIds.contains(mail.id)) return false
        soundEngine.playLoot()
        updateProfile {
            it.copy(
                claimedMailIds = it.claimedMailIds + mail.id,
                stats = it.stats.copy(battleCoins = it.stats.battleCoins + mail.rewardCoins)
            )
        }
        return true
    }

    fun claimAllMail(): Int {
        val current = _profile.value
        val unclaimed = GameCatalog.defaultMail.filter { !current.claimedMailIds.contains(it.id) }
        if (unclaimed.isEmpty()) return 0
        val total = unclaimed.sumOf { it.rewardCoins }
        soundEngine.playLoot()
        updateProfile {
            it.copy(
                claimedMailIds = it.claimedMailIds + unclaimed.map { m -> m.id },
                stats = it.stats.copy(battleCoins = it.stats.battleCoins + total)
            )
        }
        return total
    }

    fun addFriendByCallsign(name: String): Boolean {
        val clean = name.trim().take(16)
        if (clean.isEmpty()) return false
        soundEngine.playUiClick()
        updateProfile {
            it.copy(customFriendCallsigns = it.customFriendCallsigns + clean)
        }
        return true
    }

    fun toggleInviteFriend(friendId: String) {
        soundEngine.playUiClick()
        _invitedFriendIds.update { set ->
            if (set.contains(friendId)) set - friendId else set + friendId
        }
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        updateProfile {
            val nextSettings = transform(it.settings)
            soundEngine.setSoundEnabled(nextSettings.soundEnabled)
            _activeSimulation.value?.syncRuntimeSettings(nextSettings)
            it.copy(settings = nextSettings)
        }
    }

    fun applyHudPreset(preset: HudPreset) {
        soundEngine.playUiClick()
        updateSettings { it.copy(hudPreset = preset, hudLayouts = defaultHudLayouts(preset)) }
    }

    fun updateHudButton(id: HudControlId, layout: HudButtonLayout) {
        updateSettings {
            val next = it.hudLayouts.toMutableMap()
            next[id] = layout
            it.copy(hudLayouts = next)
        }
    }

    fun resetHudLayout() {
        soundEngine.playUiClick()
        updateSettings { it.copy(hudLayouts = defaultHudLayouts(it.hudPreset)) }
    }

    fun updateCallsign(name: String) {
        val clean = name.trim().take(16).ifEmpty { "Morsalin_01" }
        updateProfile { it.copy(callsign = clean) }
    }

    fun startMatchmaking() {
        soundEngine.playUiClick()
        matchmakingJob?.cancel()
        val p = _profile.value
        val maxPlayers = p.selectedMode.totalCombatants
        val tip = battleTips[(System.currentTimeMillis() / 1000L).toInt().mod(battleTips.size)]

        matchmakingJob = viewModelScope.launch {
            if (p.selectedMode.isTraining) {
                runLoadingSequence(p.selectedQueueType, p.selectedMode, p.selectedMap, tip)
                return@launch
            }

            var players = 1
            var ticks = 0
            while (players < maxPlayers) {
                _matchmakingState.value = MatchmakingUiState.Searching(
                    elapsedSec = ticks / 5,
                    playersFound = players,
                    maxPlayers = maxPlayers,
                    queueType = p.selectedQueueType,
                    mode = p.selectedMode,
                    mapId = p.selectedMap
                )
                delay(180L)
                ticks++
                players = (players + (4..9).random()).coerceAtMost(maxPlayers)
            }
            _matchmakingState.value = MatchmakingUiState.Searching(
                elapsedSec = (ticks / 5).coerceAtLeast(1),
                playersFound = maxPlayers,
                maxPlayers = maxPlayers,
                queueType = p.selectedQueueType,
                mode = p.selectedMode,
                mapId = p.selectedMap
            )
            delay(360L)
            runLoadingSequence(p.selectedQueueType, p.selectedMode, p.selectedMap, tip)
        }
    }

    fun skipToLoadingScreen() {
        soundEngine.playUiClick()
        matchmakingJob?.cancel()
        val p = _profile.value
        val tip = battleTips[(System.currentTimeMillis() / 1000L).toInt().mod(battleTips.size)]
        matchmakingJob = viewModelScope.launch {
            runLoadingSequence(p.selectedQueueType, p.selectedMode, p.selectedMap, tip)
        }
    }

    private suspend fun runLoadingSequence(
        queueType: MatchQueueType,
        mode: GameMode,
        mapId: BattleMapId,
        tip: String
    ) {
        val stages = listOf(
            0.22f to "Generating 3D Terrain & Buildings...",
            0.50f to "Spawning Squads & Tactical Supply Drops...",
            0.78f to "Initializing Drop Aircraft & Parachutes...",
            1.0f to "Island Ready! Tap ENTER MATCH to Drop"
        )
        for ((idx, stage) in stages.withIndex()) {
            _matchmakingState.value = MatchmakingUiState.Loading(
                progress = stage.first,
                statusText = stage.second,
                tipText = tip,
                readyToEnter = idx == stages.lastIndex,
                queueType = queueType,
                mode = mode,
                mapId = mapId
            )
            if (idx < stages.lastIndex) {
                delay(360L)
            }
        }
    }

    fun cancelMatchmaking() {
        soundEngine.playUiClick()
        matchmakingJob?.cancel()
        matchmakingJob = null
        _matchmakingState.value = MatchmakingUiState.Idle
    }

    fun enterMatchFromMatchmaking() {
        matchmakingJob?.cancel()
        matchmakingJob = null
        _matchmakingState.value = MatchmakingUiState.Idle
        startMatch()
    }

    fun startMatch() {
        soundEngine.playUiClick()
        recordedCurrentMatch = false
        val current = _profile.value
        val world = WorldMap(current.selectedMap)
        _activeSimulation.value = GameSimulation(
            profile = current,
            world = world,
            soundEngine = soundEngine
        )
    }

    fun recordMatchResultIfNeeded(won: Boolean, kills: Int, damage: Int) {
        if (recordedCurrentMatch) return
        recordedCurrentMatch = true
        val earnedCoins = 150 + kills * 50 + (if (won) 500 else 0)
        updateProfile {
            val s = it.stats
            val rpDelta = computeRankedDelta(it.selectedQueueType, won, kills)
            it.copy(
                stats = s.copy(
                    matchesPlayed = s.matchesPlayed + 1,
                    wins = s.wins + if (won) 1 else 0,
                    totalKills = s.totalKills + kills,
                    totalDamage = s.totalDamage + damage,
                    battleCoins = s.battleCoins + earnedCoins,
                    rankPoints = (s.rankPoints + rpDelta).coerceAtLeast(0)
                )
            )
        }
    }

    fun exitMatch() {
        soundEngine.playUiClick()
        _activeSimulation.value = null
    }

    private fun updateProfile(transform: (PlayerProfile) -> PlayerProfile) {
        _profile.update { old ->
            val updated = transform(old)
            prefsRepo.saveProfile(updated)
            updated
        }
    }

    override fun onCleared() {
        super.onCleared()
        matchmakingJob?.cancel()
        soundEngine.release()
    }

    companion object {
        fun computeRankedDelta(queueType: MatchQueueType, won: Boolean, kills: Int): Int {
            if (queueType != MatchQueueType.RANKED) return 0
            return if (won) 35 + kills * 5 else (kills * 4 - 8).coerceAtLeast(-10)
        }
    }
}
