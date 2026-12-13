package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.AccessoryStyle
import com.example.model.BackpackStyle
import com.example.model.BattleMapId
import com.example.model.CareerStats
import com.example.model.DEFAULT_UNLOCKED_OPERATOR_IDS
import com.example.model.DEFAULT_UNLOCKED_PET_IDS
import com.example.model.GameMode
import com.example.model.GameSettings
import com.example.model.GraphicsQuality
import com.example.model.HairStyle
import com.example.model.HeadgearStyle
import com.example.model.HudButtonLayout
import com.example.model.HudControlId
import com.example.model.HudPreset
import com.example.model.MatchQueueType
import com.example.model.OperatorSkin
import com.example.model.OutfitStyle
import com.example.model.ParachuteSkin
import com.example.model.PlayerProfile
import com.example.model.TimeOfDay
import com.example.model.VictoryDanceStyle
import com.example.model.WeaponSkin
import com.example.model.defaultHudLayouts

class PlayerPrefsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("morsalin_br_prefs", Context.MODE_PRIVATE)

    fun loadProfile(): PlayerProfile {
        val queueType = runCatching {
            MatchQueueType.valueOf(prefs.getString(KEY_QUEUE_TYPE, MatchQueueType.CLASSIC.name) ?: MatchQueueType.CLASSIC.name)
        }.getOrDefault(MatchQueueType.CLASSIC)

        val mode = runCatching {
            GameMode.valueOf(prefs.getString(KEY_MODE, GameMode.SOLO.name) ?: GameMode.SOLO.name)
        }.getOrDefault(GameMode.SOLO)

        val map = runCatching {
            BattleMapId.valueOf(prefs.getString(KEY_MAP, BattleMapId.EMERALD_ATOLL.name) ?: BattleMapId.EMERALD_ATOLL.name)
        }.getOrDefault(BattleMapId.EMERALD_ATOLL)

        val rawOpId = prefs.getString(KEY_OP_ID, "op_shadow_ninja") ?: "op_shadow_ninja"
        val resolvedOp = GameCatalog.getOperator(rawOpId)

        val savedUnlocked = prefs.getStringSet(KEY_UNLOCKED_OPS, null)
        val unlockedOps = (savedUnlocked ?: emptySet()) + DEFAULT_UNLOCKED_OPERATOR_IDS

        val unlockedPets = (prefs.getStringSet(KEY_UNLOCKED_PETS, null) ?: emptySet()) + DEFAULT_UNLOCKED_PET_IDS
        val rawPetId = prefs.getString(KEY_PET_ID, "pet_robo_shiba")
        val selectedPetId = if (rawPetId == "__none__") null else (GameCatalog.getPet(rawPetId)?.id ?: "pet_robo_shiba")

        val opSkin = runCatching {
            OperatorSkin.valueOf(prefs.getString(KEY_OP_SKIN, resolvedOp.defaultSkin.name) ?: resolvedOp.defaultSkin.name)
        }.getOrDefault(resolvedOp.defaultSkin)

        val headgear = runCatching {
            HeadgearStyle.valueOf(prefs.getString(KEY_HEADGEAR, resolvedOp.defaultHeadgear.name) ?: resolvedOp.defaultHeadgear.name)
        }.getOrDefault(resolvedOp.defaultHeadgear)

        val hairStyle = runCatching {
            HairStyle.valueOf(prefs.getString(KEY_HAIR_STYLE, resolvedOp.defaultHairStyle.name) ?: resolvedOp.defaultHairStyle.name)
        }.getOrDefault(resolvedOp.defaultHairStyle)

        val outfitStyle = runCatching {
            OutfitStyle.valueOf(prefs.getString(KEY_OUTFIT_STYLE, resolvedOp.defaultOutfitStyle.name) ?: resolvedOp.defaultOutfitStyle.name)
        }.getOrDefault(resolvedOp.defaultOutfitStyle)

        val backpackStyle = runCatching {
            BackpackStyle.valueOf(prefs.getString(KEY_BACKPACK_STYLE, resolvedOp.defaultBackpackStyle.name) ?: resolvedOp.defaultBackpackStyle.name)
        }.getOrDefault(resolvedOp.defaultBackpackStyle)

        val accessory = runCatching {
            AccessoryStyle.valueOf(prefs.getString(KEY_ACCESSORY, resolvedOp.defaultAccessory.name) ?: resolvedOp.defaultAccessory.name)
        }.getOrDefault(resolvedOp.defaultAccessory)

        val chuteSkin = runCatching {
            ParachuteSkin.valueOf(prefs.getString(KEY_PARACHUTE_SKIN, ParachuteSkin.FALCON_GOLD.name) ?: ParachuteSkin.FALCON_GOLD.name)
        }.getOrDefault(ParachuteSkin.FALCON_GOLD)

        val selectedEmote = runCatching {
            VictoryDanceStyle.valueOf(prefs.getString(KEY_EMOTE, resolvedOp.victoryDance.name) ?: resolvedOp.victoryDance.name)
        }.getOrDefault(resolvedOp.victoryDance)

        val lobbyWeaponId = prefs.getString(KEY_LOBBY_WEAPON, "ar_m4x")
            ?.takeIf { GameCatalog.weaponsById.containsKey(it) } ?: "ar_m4x"

        val quality = runCatching {
            GraphicsQuality.valueOf(prefs.getString(KEY_QUALITY, GraphicsQuality.MEDIUM.name) ?: GraphicsQuality.MEDIUM.name)
        }.getOrDefault(GraphicsQuality.MEDIUM)

        val timeOfDay = runCatching {
            TimeOfDay.valueOf(prefs.getString(KEY_TIME_OF_DAY, TimeOfDay.DAY.name) ?: TimeOfDay.DAY.name)
        }.getOrDefault(TimeOfDay.DAY)

        val hudPreset = runCatching {
            HudPreset.valueOf(prefs.getString(KEY_HUD_PRESET, HudPreset.CLASSIC.name) ?: HudPreset.CLASSIC.name)
        }.getOrDefault(HudPreset.CLASSIC)

        val baseLayouts = defaultHudLayouts(hudPreset).toMutableMap()
        for (ctrl in HudControlId.entries) {
            val raw = prefs.getString("hud_${ctrl.name}", null)
            if (raw != null) {
                val parts = raw.split(",")
                if (parts.size == 3) {
                    val x = parts[0].toFloatOrNull()
                    val y = parts[1].toFloatOrNull()
                    val s = parts[2].toFloatOrNull()
                    if (x != null && y != null && s != null) {
                        baseLayouts[ctrl] = HudButtonLayout(
                            xFraction = x.coerceIn(0.05f, 0.95f),
                            yFraction = y.coerceIn(0.14f, 0.93f),
                            scale = s.coerceIn(0.7f, 1.45f)
                        )
                    }
                }
            }
        }

        val weaponSkins = mutableMapOf<String, WeaponSkin>()
        for (weapon in GameCatalog.weapons) {
            val saved = prefs.getString("wskin_${weapon.id}", null)
            if (saved != null) {
                runCatching { WeaponSkin.valueOf(saved) }.getOrNull()?.let {
                    weaponSkins[weapon.id] = it
                }
            }
        }

        return PlayerProfile(
            callsign = prefs.getString(KEY_CALLSIGN, "Morsalin_01") ?: "Morsalin_01",
            selectedQueueType = queueType,
            selectedMode = mode,
            selectedMap = map,
            selectedOperatorId = resolvedOp.id,
            unlockedOperatorIds = unlockedOps,
            selectedOperatorSkin = opSkin,
            selectedHeadgear = headgear,
            selectedHairStyle = hairStyle,
            selectedHairColorIndex = prefs.getInt(KEY_HAIR_COLOR, -1),
            selectedOutfitStyle = outfitStyle,
            selectedJacketColorIndex = prefs.getInt(KEY_JACKET_COLOR, -1),
            selectedPantsColorIndex = prefs.getInt(KEY_PANTS_COLOR, -1),
            selectedGloveColorIndex = prefs.getInt(KEY_GLOVE_COLOR, -1),
            selectedBackpackStyle = backpackStyle,
            selectedAccessory = accessory,
            selectedParachuteSkin = chuteSkin,
            selectedPetId = selectedPetId,
            unlockedPetIds = unlockedPets,
            selectedLobbyWeaponId = lobbyWeaponId,
            selectedEmote = selectedEmote,
            claimedMissionIds = prefs.getStringSet(KEY_CLAIMED_MISSIONS, emptySet())?.toSet() ?: emptySet(),
            claimedEventIds = prefs.getStringSet(KEY_CLAIMED_EVENTS, emptySet())?.toSet() ?: emptySet(),
            claimedMailIds = prefs.getStringSet(KEY_CLAIMED_MAIL, emptySet())?.toSet() ?: emptySet(),
            customFriendCallsigns = prefs.getStringSet(KEY_CUSTOM_FRIENDS, emptySet())?.toSet() ?: emptySet(),
            equippedWeaponSkins = weaponSkins,
            settings = GameSettings(
                graphicsQuality = quality,
                timeOfDay = timeOfDay,
                targetFps = prefs.getInt(KEY_TARGET_FPS, 60),
                sensitivity = prefs.getFloat(KEY_SENSITIVITY, 1.0f),
                adsSensitivity = prefs.getFloat(KEY_ADS_SENSITIVITY, 0.68f),
                cameraDistance = prefs.getFloat(KEY_CAM_DISTANCE, 4.1f),
                soundEnabled = prefs.getBoolean(KEY_SOUND, true),
                autoLoot = prefs.getBoolean(KEY_AUTOLOOT, true),
                invertY = prefs.getBoolean(KEY_INVERT_Y, false),
                autoAdjustQuality = prefs.getBoolean(KEY_AUTO_QUALITY, true),
                showFps = prefs.getBoolean(KEY_SHOW_FPS, true),
                aimAssistEnabled = prefs.getBoolean(KEY_AIM_ASSIST, true),
                gyroEnabled = prefs.getBoolean(KEY_GYRO_ENABLED, false),
                gyroSensitivity = prefs.getFloat(KEY_GYRO_SENS, 1.0f),
                hudPreset = hudPreset,
                hudLayouts = baseLayouts
            ),
            stats = CareerStats(
                matchesPlayed = prefs.getInt(KEY_MATCHES, 0),
                wins = prefs.getInt(KEY_WINS, 0),
                totalKills = prefs.getInt(KEY_KILLS, 0),
                totalDamage = prefs.getInt(KEY_DAMAGE, 0),
                battleCoins = prefs.getInt(KEY_COINS, 1500),
                rankPoints = prefs.getInt(KEY_RANK_POINTS, 1200)
            )
        )
    }

    fun saveProfile(profile: PlayerProfile) {
        prefs.edit().apply {
            putString(KEY_CALLSIGN, profile.callsign)
            putString(KEY_QUEUE_TYPE, profile.selectedQueueType.name)
            putString(KEY_MODE, profile.selectedMode.name)
            putString(KEY_MAP, profile.selectedMap.name)
            putString(KEY_OP_ID, profile.selectedOperatorId)
            putStringSet(KEY_UNLOCKED_OPS, profile.unlockedOperatorIds)
            putString(KEY_OP_SKIN, profile.selectedOperatorSkin.name)
            putString(KEY_HEADGEAR, profile.selectedHeadgear.name)
            putString(KEY_HAIR_STYLE, profile.selectedHairStyle.name)
            putInt(KEY_HAIR_COLOR, profile.selectedHairColorIndex)
            putString(KEY_OUTFIT_STYLE, profile.selectedOutfitStyle.name)
            putInt(KEY_JACKET_COLOR, profile.selectedJacketColorIndex)
            putInt(KEY_PANTS_COLOR, profile.selectedPantsColorIndex)
            putInt(KEY_GLOVE_COLOR, profile.selectedGloveColorIndex)
            putString(KEY_BACKPACK_STYLE, profile.selectedBackpackStyle.name)
            putString(KEY_ACCESSORY, profile.selectedAccessory.name)
            putString(KEY_PARACHUTE_SKIN, profile.selectedParachuteSkin.name)
            putString(KEY_PET_ID, profile.selectedPetId ?: "__none__")
            putStringSet(KEY_UNLOCKED_PETS, profile.unlockedPetIds)
            putString(KEY_LOBBY_WEAPON, profile.selectedLobbyWeaponId)
            putString(KEY_EMOTE, profile.selectedEmote.name)
            putStringSet(KEY_CLAIMED_MISSIONS, profile.claimedMissionIds)
            putStringSet(KEY_CLAIMED_EVENTS, profile.claimedEventIds)
            putStringSet(KEY_CLAIMED_MAIL, profile.claimedMailIds)
            putStringSet(KEY_CUSTOM_FRIENDS, profile.customFriendCallsigns)
            putString(KEY_QUALITY, profile.settings.graphicsQuality.name)
            putString(KEY_TIME_OF_DAY, profile.settings.timeOfDay.name)
            putInt(KEY_TARGET_FPS, profile.settings.targetFps)
            putFloat(KEY_SENSITIVITY, profile.settings.sensitivity)
            putFloat(KEY_ADS_SENSITIVITY, profile.settings.adsSensitivity)
            putFloat(KEY_CAM_DISTANCE, profile.settings.cameraDistance)
            putBoolean(KEY_SOUND, profile.settings.soundEnabled)
            putBoolean(KEY_AUTOLOOT, profile.settings.autoLoot)
            putBoolean(KEY_INVERT_Y, profile.settings.invertY)
            putBoolean(KEY_AUTO_QUALITY, profile.settings.autoAdjustQuality)
            putBoolean(KEY_SHOW_FPS, profile.settings.showFps)
            putBoolean(KEY_AIM_ASSIST, profile.settings.aimAssistEnabled)
            putBoolean(KEY_GYRO_ENABLED, profile.settings.gyroEnabled)
            putFloat(KEY_GYRO_SENS, profile.settings.gyroSensitivity)
            putString(KEY_HUD_PRESET, profile.settings.hudPreset.name)
            profile.settings.hudLayouts.forEach { (id, layout) ->
                putString("hud_${id.name}", "${layout.xFraction},${layout.yFraction},${layout.scale}")
            }
            putInt(KEY_MATCHES, profile.stats.matchesPlayed)
            putInt(KEY_WINS, profile.stats.wins)
            putInt(KEY_KILLS, profile.stats.totalKills)
            putInt(KEY_DAMAGE, profile.stats.totalDamage)
            putInt(KEY_COINS, profile.stats.battleCoins)
            putInt(KEY_RANK_POINTS, profile.stats.rankPoints)
            profile.equippedWeaponSkins.forEach { (wId, skin) ->
                putString("wskin_$wId", skin.name)
            }
            apply()
        }
    }

    private companion object {
        const val KEY_CALLSIGN = "callsign"
        const val KEY_QUEUE_TYPE = "queue_type"
        const val KEY_MODE = "mode"
        const val KEY_MAP = "map"
        const val KEY_OP_ID = "op_id"
        const val KEY_UNLOCKED_OPS = "unlocked_ops"
        const val KEY_OP_SKIN = "op_skin"
        const val KEY_HEADGEAR = "headgear"
        const val KEY_HAIR_STYLE = "hair_style"
        const val KEY_HAIR_COLOR = "hair_color_idx"
        const val KEY_OUTFIT_STYLE = "outfit_style"
        const val KEY_JACKET_COLOR = "jacket_color_idx"
        const val KEY_PANTS_COLOR = "pants_color_idx"
        const val KEY_GLOVE_COLOR = "glove_color_idx"
        const val KEY_BACKPACK_STYLE = "backpack_style"
        const val KEY_ACCESSORY = "accessory_style"
        const val KEY_PARACHUTE_SKIN = "parachute_skin"
        const val KEY_PET_ID = "pet_id"
        const val KEY_UNLOCKED_PETS = "unlocked_pets"
        const val KEY_LOBBY_WEAPON = "lobby_weapon"
        const val KEY_EMOTE = "lobby_emote"
        const val KEY_CLAIMED_MISSIONS = "claimed_missions"
        const val KEY_CLAIMED_EVENTS = "claimed_events"
        const val KEY_CLAIMED_MAIL = "claimed_mail"
        const val KEY_CUSTOM_FRIENDS = "custom_friends"
        const val KEY_QUALITY = "quality"
        const val KEY_TIME_OF_DAY = "time_of_day"
        const val KEY_TARGET_FPS = "target_fps"
        const val KEY_SENSITIVITY = "sensitivity"
        const val KEY_ADS_SENSITIVITY = "ads_sensitivity"
        const val KEY_CAM_DISTANCE = "cam_distance"
        const val KEY_SOUND = "sound"
        const val KEY_AUTOLOOT = "autoloot"
        const val KEY_INVERT_Y = "invert_y"
        const val KEY_AUTO_QUALITY = "auto_quality"
        const val KEY_SHOW_FPS = "show_fps"
        const val KEY_AIM_ASSIST = "aim_assist"
        const val KEY_GYRO_ENABLED = "gyro_enabled"
        const val KEY_GYRO_SENS = "gyro_sens"
        const val KEY_HUD_PRESET = "hud_preset"
        const val KEY_MATCHES = "matches"
        const val KEY_WINS = "wins"
        const val KEY_KILLS = "kills"
        const val KEY_DAMAGE = "damage"
        const val KEY_COINS = "battle_coins"
        const val KEY_RANK_POINTS = "rank_points"
    }
}

