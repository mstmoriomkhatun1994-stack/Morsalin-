package com.example.model

import androidx.annotation.DrawableRes

enum class GameMode(
    val displayName: String,
    val subtitle: String,
    val totalCombatants: Int,
    val teamSize: Int,
    val isTraining: Boolean = false
) {
    SOLO("SOLO BR", "50 Combatants • Last Survivor Wins", 50, 1),
    DUO("DUO BR", "25 Squads of 2 • Tactical Pairs", 50, 2),
    SQUAD("SQUAD BR", "4-Operator Squads • Full War", 50, 4),
    TRAINING("TRAINING GROUND", "Infinite Ammo • Respawning Targets", 14, 1, isTraining = true),
    OFFLINE_PRACTICE("BOT PRACTICE", "Fast Safe Zone • AI Skirmish", 30, 1)
}

enum class BattleMapId(val displayName: String) {
    EMERALD_ATOLL("Emerald Atoll"),
    CRIMSON_CANYON("Crimson Canyon"),
    FROSTBITE_PEAKS("Frostbite Peaks")
}

enum class TimeOfDay(val displayName: String) {
    DAY("Daylight"),
    SUNSET("Sunset")
}

data class ResolvedLighting(
    val skyTop: FloatArray,
    val skyHorizon: FloatArray,
    val fogColor: FloatArray,
    val sunDir: FloatArray,
    val sunColor: FloatArray,
    val waterTint: FloatArray
)

data class MapPoi(
    val name: String,
    val x: Float,
    val z: Float
)

data class BattleMapConfig(
    val id: BattleMapId,
    val name: String,
    val subtitle: String,
    @DrawableRes val previewRes: Int,
    val waterLevel: Float,
    val skyTop: FloatArray,
    val skyHorizon: FloatArray,
    val fogColor: FloatArray,
    val sunDir: FloatArray,
    val grassLow: FloatArray,
    val grassHigh: FloatArray,
    val sandColor: FloatArray,
    val rockColor: FloatArray,
    val waterColor: FloatArray,
    val treeFoliageColor: FloatArray,
    val pois: List<MapPoi>
)

enum class WeaponCategory(val label: String) {
    ASSAULT_RIFLE("Assault Rifle"),
    SMG("SMG"),
    SHOTGUN("Shotgun"),
    SNIPER("Sniper Rifle"),
    PISTOL("Pistol"),
    GRENADE("Grenade")
}

enum class FireMode(val shortLabel: String) {
    AUTO("AUTO"),
    BURST("BRST"),
    SINGLE("SNGL")
}

data class WeaponDef(
    val id: String,
    val name: String,
    val category: WeaponCategory,
    val damage: Int,
    val fireIntervalSec: Float,
    val magSize: Int,
    val reloadTimeSec: Float,
    val range: Float,
    val hipSpreadDeg: Float,
    val adsSpreadDeg: Float,
    val pellets: Int = 1,
    val adsFov: Float = 44f,
    val recoilKick: Float = 1.0f,
    val moveSpeedMult: Float = 1.0f,
    val isAutomatic: Boolean = true,
    val reserveDefault: Int = 120,
    val supportedFireModes: List<FireMode> = if (isAutomatic) listOf(FireMode.AUTO, FireMode.BURST, FireMode.SINGLE) else listOf(FireMode.SINGLE),
    val defaultFireMode: FireMode = if (isAutomatic) FireMode.AUTO else FireMode.SINGLE,
    val supportsScopeZoom: Boolean = category == WeaponCategory.ASSAULT_RIFLE || category == WeaponCategory.SNIPER
)

enum class WeaponSkin(
    val displayName: String,
    val primaryRgb: FloatArray,
    val accentRgb: FloatArray,
    val previewHex: Long
) {
    OBSIDIAN_CARBON("Obsidian Carbon", floatArrayOf(0.18f, 0.20f, 0.24f), floatArrayOf(0.55f, 0.58f, 0.65f), 0xFF334155),
    SOLAR_EMBER("Solar Ember", floatArrayOf(0.16f, 0.12f, 0.10f), floatArrayOf(1.0f, 0.45f, 0.05f), 0xFFFF7300),
    CYBER_COBALT("Cyber Cobalt", floatArrayOf(0.08f, 0.16f, 0.28f), floatArrayOf(0.0f, 0.90f, 1.0f), 0xFF00E5FF),
    APEX_GOLD("Apex Gold", floatArrayOf(0.22f, 0.18f, 0.08f), floatArrayOf(1.0f, 0.82f, 0.18f), 0xFFFFC107)
}

enum class AttachmentType(val shortName: String, val fullName: String) {
    RED_DOT("2x Optic", "Tactical Reflex Optic"),
    EXTENDED_MAG("Ext Mag", "Extended Quickdraw Mag"),
    COMPENSATOR("Comp", "Recoil Compensator")
}

enum class HeadgearStyle(val displayName: String) {
    NONE("Hair Only"),
    TACTICAL_HELMET("Tac Helmet"),
    SPEC_OPS_BERET("Spec Beret"),
    PHANTOM_MASK("Mask + Visor"),
    NVG_VISOR("NVG Helmet"),
    SAMURAI_CREST("Kabuto Crest"),
    SHADOW_HOOD("Stealth Hood")
}

enum class CharacterRarity(
    val displayName: String,
    val badgeHex: Long,
    val unlockCost: Int
) {
    COMMON("Common", 0xFF94A3B8, 0),
    RARE("Rare", 0xFF38BDF8, 300),
    EPIC("Epic", 0xFFA855F7, 600),
    LEGENDARY("Legendary", 0xFFFFB300, 1000)
}

enum class HairStyle(val displayName: String) {
    TACTICAL_CROP("Tac Fade"),
    NINJA_SPIKE("Shinobi Spikes"),
    LONG_FLOW("Combat Flow"),
    CYBER_UNDERCUT("Cyber Undercut"),
    MOHAWK_CREST("Mohawk Crest"),
    SAMURAI_TOP_KNOT("Top Knot")
}

enum class OutfitStyle(val displayName: String) {
    TACTICAL_JACKET("Tac Jacket"),
    SHINOBI_CLOAK("Shinobi Wrap"),
    CYBER_EXOSUIT("Cyber Exosuit"),
    DESERT_PONCHO("Nomad Mantle"),
    ROYAL_SAMURAI_ARMOR("Samurai Plate")
}

enum class BackpackStyle(val displayName: String) {
    NONE("No Pack"),
    COMBAT_PACK("Field Pack"),
    KATANA_SCABBARD("Twin Katanas"),
    JET_THRUSTER("Cyber Thrusters"),
    SNIPER_GHILLIE_PACK("Recon Roll")
}

enum class AccessoryStyle(val displayName: String) {
    NONE("None"),
    SHOULDER_RADIO("Comms Mic"),
    CAPE_SCARF("Battle Scarf"),
    KNEE_BLADE("Tac Holster"),
    HALO_EMBLEM("Legend Crest")
}

enum class VictoryDanceStyle(val displayName: String) {
    FIST_PUMP("Champion Fist Pump"),
    NINJA_STANCE("Shadow Katana Salute"),
    CYBER_FLEX("Cyber Pulse Flex"),
    ROYAL_BOW("Samurai Salute"),
    LEGEND_SPIN("Apex Legend Spin")
}

data class SwatchColor(
    val name: String,
    val rgb: FloatArray,
    val previewHex: Long
)

object CustomizationPalettes {
    val hairColors = listOf(
        SwatchColor("Jet Black", floatArrayOf(0.10f, 0.10f, 0.12f), 0xFF1E293B),
        SwatchColor("Frost Silver", floatArrayOf(0.84f, 0.88f, 0.94f), 0xFFE2E8F0),
        SwatchColor("Crimson", floatArrayOf(0.76f, 0.16f, 0.16f), 0xFFDC2626),
        SwatchColor("Cyber Cyan", floatArrayOf(0.10f, 0.78f, 0.94f), 0xFF06B6D4),
        SwatchColor("Amber Gold", floatArrayOf(0.92f, 0.68f, 0.18f), 0xFFF59E0B),
        SwatchColor("Chestnut", floatArrayOf(0.36f, 0.21f, 0.14f), 0xFF78350F)
    )
    val garmentColors = listOf(
        SwatchColor("Obsidian", floatArrayOf(0.15f, 0.17f, 0.21f), 0xFF334155),
        SwatchColor("Crimson Ops", floatArrayOf(0.56f, 0.14f, 0.14f), 0xFFB91C1C),
        SwatchColor("Cobalt Spec", floatArrayOf(0.14f, 0.30f, 0.56f), 0xFF1D4ED8),
        SwatchColor("Desert Tan", floatArrayOf(0.62f, 0.52f, 0.36f), 0xFFB48A5A),
        SwatchColor("Arctic White", floatArrayOf(0.80f, 0.84f, 0.88f), 0xFFCBD5E1),
        SwatchColor("Solar Gold", floatArrayOf(0.76f, 0.54f, 0.14f), 0xFFD97706)
    )
}

data class OperatorDef(
    val id: String,
    val name: String,
    val role: String,
    val rarity: CharacterRarity = CharacterRarity.COMMON,
    val description: String = "",
    val traitName: String,
    val traitDesc: String,
    val armorBonus: Int,
    val speedMult: Float,
    val bodyScaleX: Float = 1.0f,
    val bodyScaleY: Float = 1.0f,
    val skinToneRgb: FloatArray = floatArrayOf(0.84f, 0.64f, 0.50f),
    val hairRgb: FloatArray = floatArrayOf(0.14f, 0.10f, 0.08f),
    val eyeColorRgb: FloatArray = floatArrayOf(0.12f, 0.14f, 0.18f),
    val primaryColorRgb: FloatArray = floatArrayOf(0.20f, 0.24f, 0.28f),
    val pantsRgb: FloatArray = floatArrayOf(0.16f, 0.18f, 0.20f),
    val gloveRgb: FloatArray = floatArrayOf(0.18f, 0.20f, 0.23f),
    val defaultHeadgear: HeadgearStyle = HeadgearStyle.TACTICAL_HELMET,
    val defaultHairStyle: HairStyle = HairStyle.TACTICAL_CROP,
    val defaultOutfitStyle: OutfitStyle = OutfitStyle.TACTICAL_JACKET,
    val defaultBackpackStyle: BackpackStyle = BackpackStyle.COMBAT_PACK,
    val defaultAccessory: AccessoryStyle = AccessoryStyle.NONE,
    val defaultSkin: OperatorSkin = OperatorSkin.VANGUARD_SPEC,
    val victoryDance: VictoryDanceStyle = VictoryDanceStyle.FIST_PUMP
)

enum class OperatorSkin(
    val displayName: String,
    val suitRgb: FloatArray,
    val armorRgb: FloatArray,
    val accentRgb: FloatArray,
    val previewHex: Long
) {
    DEFAULT_SIGNATURE("Signature", floatArrayOf(0.24f, 0.27f, 0.31f), floatArrayOf(0.15f, 0.17f, 0.21f), floatArrayOf(1.0f, 0.62f, 0.12f), 0xFFF59E0B),
    VANGUARD_SPEC("Vanguard Spec", floatArrayOf(0.20f, 0.24f, 0.28f), floatArrayOf(0.13f, 0.15f, 0.19f), floatArrayOf(1.0f, 0.54f, 0.0f), 0xFFFF8A00),
    INFERNO_OPS("Inferno Ops", floatArrayOf(0.32f, 0.12f, 0.12f), floatArrayOf(0.18f, 0.09f, 0.09f), floatArrayOf(1.0f, 0.25f, 0.18f), 0xFFEF4444),
    ARCTIC_PHANTOM("Arctic Phantom", floatArrayOf(0.76f, 0.82f, 0.88f), floatArrayOf(0.24f, 0.30f, 0.38f), floatArrayOf(0.22f, 0.85f, 0.98f), 0xFF38BDF8),
    NEON_STRIKER("Neon Striker", floatArrayOf(0.12f, 0.23f, 0.20f), floatArrayOf(0.09f, 0.13f, 0.17f), floatArrayOf(0.15f, 0.94f, 0.55f), 0xFF22C55E),
    DESERT_RANGER("Desert Ranger", floatArrayOf(0.56f, 0.48f, 0.35f), floatArrayOf(0.28f, 0.24f, 0.18f), floatArrayOf(0.95f, 0.76f, 0.22f), 0xFFD97706),
    SHADOW_REAPER("Shadow Spec", floatArrayOf(0.11f, 0.12f, 0.14f), floatArrayOf(0.07f, 0.08f, 0.10f), floatArrayOf(0.72f, 0.35f, 0.98f), 0xFFA855F7)
}

enum class ParachuteSkin(
    val displayName: String,
    val canopyPrimary: FloatArray,
    val canopyStripe: FloatArray,
    val previewHex: Long
) {
    FALCON_GOLD("Falcon Gold", floatArrayOf(0.98f, 0.56f, 0.05f), floatArrayOf(0.12f, 0.14f, 0.18f), 0xFFFF8A00),
    CRIMSON_WING("Crimson Wing", floatArrayOf(0.88f, 0.16f, 0.18f), floatArrayOf(0.96f, 0.96f, 0.96f), 0xFFEF4444),
    CYAN_PULSE("Cyan Pulse", floatArrayOf(0.0f, 0.82f, 0.96f), floatArrayOf(0.08f, 0.16f, 0.28f), 0xFF00E5FF),
    STEALTH_SHADOW("Stealth Shadow", floatArrayOf(0.15f, 0.18f, 0.22f), floatArrayOf(0.85f, 0.68f, 0.15f), 0xFF475569)
}

enum class GraphicsQuality(
    val displayName: String,
    val shortLabel: String,
    val terrainResolution: Int,
    val drawDistance: Float,
    val enableShadows: Boolean,
    val maxParticles: Int,
    val textureSize: Int,
    val grassCount: Int,
    val enableWaterReflections: Boolean
) {
    LOW("Low (Fast)", "LOW", 60, 145f, false, 16, 64, 0, false),
    MEDIUM("Medium", "MED", 88, 215f, true, 36, 128, 320, true),
    HIGH("High (Ultra)", "HIGH", 116, 285f, true, 64, 256, 720, true)
}

enum class HudControlId(val label: String) {
    JOYSTICK("Joystick"),
    SPRINT("Sprint"),
    FIRE("Fire"),
    AIM("Aim"),
    SCOPE("Scope"),
    JUMP("Jump"),
    CROUCH("Crouch"),
    PRONE("Prone"),
    RELOAD("Reload"),
    FIRE_MODE("Mode")
}

enum class HudPreset(val displayName: String) {
    CLASSIC("2-Thumb Classic"),
    FOUR_FINGER_CLAW("4-Finger Claw"),
    COMPACT_MOBILE("Compact Pro")
}

data class HudButtonLayout(
    val xFraction: Float,
    val yFraction: Float,
    val scale: Float = 1.0f
)

fun defaultHudLayouts(preset: HudPreset = HudPreset.CLASSIC): Map<HudControlId, HudButtonLayout> {
    return when (preset) {
        HudPreset.CLASSIC -> mapOf(
            HudControlId.JOYSTICK to HudButtonLayout(0.10f, 0.78f, 1.0f),
            HudControlId.SPRINT to HudButtonLayout(0.22f, 0.88f, 1.0f),
            HudControlId.FIRE to HudButtonLayout(0.91f, 0.75f, 1.05f),
            HudControlId.AIM to HudButtonLayout(0.92f, 0.52f, 1.0f),
            HudControlId.SCOPE to HudButtonLayout(0.83f, 0.48f, 0.95f),
            HudControlId.RELOAD to HudButtonLayout(0.75f, 0.56f, 0.95f),
            HudControlId.JUMP to HudButtonLayout(0.76f, 0.72f, 1.0f),
            HudControlId.CROUCH to HudButtonLayout(0.79f, 0.88f, 1.0f),
            HudControlId.PRONE to HudButtonLayout(0.70f, 0.88f, 0.95f),
            HudControlId.FIRE_MODE to HudButtonLayout(0.65f, 0.73f, 0.90f)
        )
        HudPreset.FOUR_FINGER_CLAW -> mapOf(
            HudControlId.JOYSTICK to HudButtonLayout(0.11f, 0.76f, 0.95f),
            HudControlId.SPRINT to HudButtonLayout(0.22f, 0.86f, 0.95f),
            HudControlId.FIRE to HudButtonLayout(0.14f, 0.44f, 1.05f), // Left index top fire!
            HudControlId.AIM to HudButtonLayout(0.89f, 0.36f, 1.05f),   // Right index top aim!
            HudControlId.SCOPE to HudButtonLayout(0.79f, 0.36f, 0.95f),
            HudControlId.RELOAD to HudButtonLayout(0.92f, 0.58f, 0.95f),
            HudControlId.JUMP to HudButtonLayout(0.82f, 0.68f, 1.0f),
            HudControlId.CROUCH to HudButtonLayout(0.90f, 0.84f, 1.0f),
            HudControlId.PRONE to HudButtonLayout(0.78f, 0.86f, 0.95f),
            HudControlId.FIRE_MODE to HudButtonLayout(0.70f, 0.86f, 0.90f)
        )
        HudPreset.COMPACT_MOBILE -> mapOf(
            HudControlId.JOYSTICK to HudButtonLayout(0.10f, 0.80f, 0.90f),
            HudControlId.SPRINT to HudButtonLayout(0.20f, 0.89f, 0.90f),
            HudControlId.FIRE to HudButtonLayout(0.91f, 0.78f, 1.12f),
            HudControlId.AIM to HudButtonLayout(0.92f, 0.56f, 0.95f),
            HudControlId.SCOPE to HudButtonLayout(0.84f, 0.56f, 0.90f),
            HudControlId.RELOAD to HudButtonLayout(0.82f, 0.72f, 0.90f),
            HudControlId.JUMP to HudButtonLayout(0.74f, 0.75f, 0.95f),
            HudControlId.CROUCH to HudButtonLayout(0.82f, 0.89f, 0.95f),
            HudControlId.PRONE to HudButtonLayout(0.73f, 0.89f, 0.90f),
            HudControlId.FIRE_MODE to HudButtonLayout(0.65f, 0.89f, 0.88f)
        )
    }
}

data class GameSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val timeOfDay: TimeOfDay = TimeOfDay.DAY,
    val targetFps: Int = 60,
    val sensitivity: Float = 1.0f,
    val adsSensitivity: Float = 0.68f,
    val cameraDistance: Float = 4.1f,
    val soundEnabled: Boolean = true,
    val autoLoot: Boolean = true,
    val invertY: Boolean = false,
    val autoAdjustQuality: Boolean = true,
    val showFps: Boolean = true,
    val aimAssistEnabled: Boolean = true,
    val gyroEnabled: Boolean = false,
    val gyroSensitivity: Float = 1.0f,
    val hudPreset: HudPreset = HudPreset.CLASSIC,
    val hudLayouts: Map<HudControlId, HudButtonLayout> = defaultHudLayouts(HudPreset.CLASSIC)
)

enum class MatchQueueType(val displayName: String, val subtitle: String) {
    CLASSIC("CLASSIC BR", "Unranked Battle Royale"),
    RANKED("BR RANKED", "Competitive Rank Points & Tiers")
}

enum class RankTier(val displayName: String, val minPoints: Int, val badgeHex: Long) {
    BRONZE("Bronze", 0, 0xFFCD7F32),
    SILVER("Silver", 1100, 0xFFCBD5E1),
    GOLD("Gold", 1400, 0xFFFFB300),
    PLATINUM("Platinum", 1800, 0xFF38BDF8),
    DIAMOND("Diamond", 2300, 0xFFA855F7),
    HEROIC("Heroic", 2900, 0xFFEF4444),
    GRANDMASTER("Grandmaster", 3600, 0xFFFFD700);

    companion object {
        fun fromPoints(points: Int): RankTier =
            entries.lastOrNull { points >= it.minPoints } ?: BRONZE
    }
}

enum class PetSpecies(val displayName: String) {
    ROBO_SHIBA("Cyber Hound"),
    SCOUT_FALCON("Aero Falcon"),
    AQUA_OTTER("Tactical Otter"),
    PYRO_DRAKE("Blaze Drake")
}

data class PetDef(
    val id: String,
    val name: String,
    val species: PetSpecies,
    val rarity: CharacterRarity,
    val abilityName: String,
    val abilityDesc: String,
    val primaryRgb: FloatArray,
    val accentRgb: FloatArray,
    val unlockCost: Int,
    val previewHex: Long
)

enum class StoreCategory(val label: String) {
    CHARACTERS("CHARACTERS"),
    PETS("PETS"),
    WEAPONS("WEAPONS"),
    PARACHUTES("PARACHUTES")
}

data class MissionDef(
    val id: String,
    val title: String,
    val description: String,
    val targetValue: Int,
    val rewardCoins: Int,
    val metric: MissionMetric
)

enum class MissionMetric {
    MATCHES_PLAYED,
    TOTAL_KILLS,
    TOTAL_WINS,
    TOTAL_DAMAGE
}

data class EventDef(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val rewardCoins: Int,
    val requiredMatches: Int
)

data class FriendEntry(
    val id: String,
    val callsign: String,
    val rankLabel: String,
    val status: String,
    val isOnline: Boolean
)

data class MailMessage(
    val id: String,
    val sender: String,
    val subject: String,
    val body: String,
    val timestamp: String,
    val rewardCoins: Int
)

data class CareerStats(
    val matchesPlayed: Int = 0,
    val wins: Int = 0,
    val totalKills: Int = 0,
    val totalDamage: Int = 0,
    val battleCoins: Int = 1500,
    val rankPoints: Int = 1200
)

data class CharacterAppearance(
    val operator: OperatorDef,
    val skin: OperatorSkin = operator.defaultSkin,
    val headgear: HeadgearStyle = operator.defaultHeadgear,
    val hairStyle: HairStyle = operator.defaultHairStyle,
    val hairColorRgb: FloatArray = operator.hairRgb,
    val outfitStyle: OutfitStyle = operator.defaultOutfitStyle,
    val jacketColorRgb: FloatArray = operator.primaryColorRgb,
    val pantsColorRgb: FloatArray = operator.pantsRgb,
    val gloveColorRgb: FloatArray = operator.gloveRgb,
    val backpackStyle: BackpackStyle = operator.defaultBackpackStyle,
    val accessory: AccessoryStyle = operator.defaultAccessory
) {
    fun resolveSuitRgb(): FloatArray = if (skin == OperatorSkin.DEFAULT_SIGNATURE) jacketColorRgb else skin.suitRgb
}

val DEFAULT_UNLOCKED_OPERATOR_IDS = setOf(
    "op_shadow_ninja",
    "op_cyber_soldier",
    "op_desert_warrior",
    "op_arctic_fighter",
    "op_urban_commando"
)

val DEFAULT_UNLOCKED_PET_IDS = setOf("pet_robo_shiba")

data class PlayerProfile(
    val callsign: String = "Morsalin_01",
    val selectedQueueType: MatchQueueType = MatchQueueType.CLASSIC,
    val selectedMode: GameMode = GameMode.SOLO,
    val selectedMap: BattleMapId = BattleMapId.EMERALD_ATOLL,
    val selectedOperatorId: String = "op_shadow_ninja",
    val unlockedOperatorIds: Set<String> = DEFAULT_UNLOCKED_OPERATOR_IDS,
    val selectedOperatorSkin: OperatorSkin = OperatorSkin.DEFAULT_SIGNATURE,
    val selectedHeadgear: HeadgearStyle = HeadgearStyle.PHANTOM_MASK,
    val selectedHairStyle: HairStyle = HairStyle.NINJA_SPIKE,
    val selectedHairColorIndex: Int = -1,
    val selectedOutfitStyle: OutfitStyle = OutfitStyle.SHINOBI_CLOAK,
    val selectedJacketColorIndex: Int = -1,
    val selectedPantsColorIndex: Int = -1,
    val selectedGloveColorIndex: Int = -1,
    val selectedBackpackStyle: BackpackStyle = BackpackStyle.KATANA_SCABBARD,
    val selectedAccessory: AccessoryStyle = AccessoryStyle.CAPE_SCARF,
    val selectedParachuteSkin: ParachuteSkin = ParachuteSkin.FALCON_GOLD,
    val selectedPetId: String? = "pet_robo_shiba",
    val unlockedPetIds: Set<String> = DEFAULT_UNLOCKED_PET_IDS,
    val selectedLobbyWeaponId: String = "ar_m4x",
    val selectedEmote: VictoryDanceStyle = VictoryDanceStyle.NINJA_STANCE,
    val claimedMissionIds: Set<String> = emptySet(),
    val claimedEventIds: Set<String> = emptySet(),
    val claimedMailIds: Set<String> = emptySet(),
    val customFriendCallsigns: Set<String> = emptySet(),
    val equippedWeaponSkins: Map<String, WeaponSkin> = emptyMap(),
    val settings: GameSettings = GameSettings(),
    val stats: CareerStats = CareerStats()
)

