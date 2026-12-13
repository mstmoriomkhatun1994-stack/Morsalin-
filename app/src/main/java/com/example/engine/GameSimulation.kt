package com.example.engine

import com.example.audio.GameSoundEngine
import com.example.data.GameCatalog
import com.example.model.AttachmentType
import com.example.model.CharacterAppearance
import com.example.model.FireMode
import com.example.model.GameMode
import com.example.model.GameSettings
import com.example.model.GraphicsQuality
import com.example.model.HeadgearStyle
import com.example.model.OperatorSkin
import com.example.model.ParachuteSkin
import com.example.model.PlayerProfile
import com.example.model.WeaponCategory
import com.example.model.WeaponDef
import com.example.model.WeaponSkin
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class MatchPhase {
    IN_PLANE,
    PARACHUTING,
    COMBAT,
    VICTORY,
    ELIMINATED
}

enum class BotAiState {
    PARACHUTING,
    LOOTING,
    PATROL,
    ENGAGE,
    SEEK_ZONE
}

enum class LootType {
    WEAPON,
    AMMO,
    ARMOR,
    MEDKIT,
    GRENADE,
    ATTACHMENT
}

data class WeaponSlotState(
    val weapon: WeaponDef,
    var magAmmo: Int,
    var reserveAmmo: Int,
    val skin: WeaponSkin = WeaponSkin.OBSIDIAN_CARBON,
    val attachments: MutableSet<AttachmentType> = mutableSetOf(),
    var fireMode: FireMode = weapon.defaultFireMode
) {
    fun effectiveMagSize(): Int =
        if (attachments.contains(AttachmentType.EXTENDED_MAG)) (weapon.magSize * 1.35f).toInt() else weapon.magSize
}

class Combatant(
    val id: Int,
    val name: String,
    val teamId: Int,
    val isPlayer: Boolean,
    val operatorId: String,
    val skin: OperatorSkin,
    val headgear: HeadgearStyle,
    val parachuteSkin: ParachuteSkin,
    val appearance: CharacterAppearance,
    var x: Float,
    var y: Float,
    var z: Float
) {
    var vx: Float = 0f
    var vy: Float = 0f
    var vz: Float = 0f
    var yaw: Float = 0f
    var pitch: Float = -0.05f

    var hp: Float = 100f
    var maxHp: Float = 100f
    var armor: Float = 0f
    var maxArmor: Float = 100f
    var armorLevel: Int = 0
    var medkits: Int = 1

    var isAlive: Boolean = true
    var inPlane: Boolean = false
    var parachuting: Boolean = false
    var grounded: Boolean = false
    var crouching: Boolean = false
    var prone: Boolean = false
    var stanceBlend: Float = 1.0f // 1.0 = standing, 0.62 = crouch, 0.22 = prone
    var sprinting: Boolean = false
    var isAds: Boolean = false
    var scopeZoomIndex: Int = 0 // 0 = base ADS, 1 = 2x/4x, 2 = 4x/8x

    var drivingVehicleId: Int? = null
    var activeSlotIndex: Int = 0
    val slots: Array<WeaponSlotState?> = arrayOfNulls(4) // 0: Primary1, 1: Primary2, 2: Pistol, 3: Grenade

    var fireCooldown: Float = 0f
    var reloadTimer: Float = 0f
    var reloadDuration: Float = 0f
    var muzzleFlashTimer: Float = 0f
    var recoilAnimTimer: Float = 0f
    var weaponSwitchTimer: Float = 0f
    var hitFlashTimer: Float = 0f
    var healTimer: Float = 0f
    var stridePhase: Float = 0f
    var idlePhase: Float = id * 0.75f
    var footstepAccum: Float = 0f
    var deathTimer: Float = 0f
    var burstRemaining: Int = 0
    var triggerHeldPrev: Boolean = false

    var kills: Int = 0
    var damageDealt: Int = 0
    var placement: Int = 0

    // AI state
    var aiState: BotAiState = BotAiState.PARACHUTING
    var aiThinkTimer: Float = 0f
    var aiTargetX: Float = 0f
    var aiTargetZ: Float = 0f
    var aiTargetEnemyId: Int = -1
    var aiStrafeDir: Float = 1f
    var aiEjectDelay: Float = 1f
    var respawnTimer: Float = 0f

    fun activeWeaponSlot(): WeaponSlotState? = slots.getOrNull(activeSlotIndex)
}

class LootItem(
    val id: Int,
    var x: Float,
    var y: Float,
    var z: Float,
    val type: LootType,
    val weaponDef: WeaponDef? = null,
    val armorLevel: Int = 0,
    val attachment: AttachmentType? = null,
    val amount: Int = 1,
    val fromKillBox: Boolean = false,
    var pickedUp: Boolean = false
)

class Vehicle(
    val id: Int,
    var x: Float,
    var y: Float,
    var z: Float,
    var yaw: Float,
    var speed: Float = 0f,
    var wheelAngle: Float = 0f,
    var hp: Float = 260f,
    var driverId: Int? = null,
    val colorR: Float = 0.85f,
    val colorG: Float = 0.52f,
    val colorB: Float = 0.12f
)

class BulletTracer(
    var active: Boolean = false,
    var startX: Float = 0f, var startY: Float = 0f, var startZ: Float = 0f,
    var endX: Float = 0f, var endY: Float = 0f, var endZ: Float = 0f,
    var life: Float = 0f,
    var maxLife: Float = 0.08f,
    var isSniper: Boolean = false
)

class ImpactParticle(
    var active: Boolean = false,
    var x: Float = 0f, var y: Float = 0f, var z: Float = 0f,
    var vx: Float = 0f, var vy: Float = 0f, var vz: Float = 0f,
    var life: Float = 0f,
    var maxLife: Float = 0.3f,
    var scale: Float = 0.25f,
    var r: Float = 1f, var g: Float = 0.7f, var b: Float = 0.2f
)

class ThrownGrenade(
    var x: Float, var y: Float, var z: Float,
    var vx: Float, var vy: Float, var vz: Float,
    var fuseTimer: Float,
    val ownerId: Int
)

class ExplosionEffect(
    var active: Boolean = false,
    var x: Float = 0f, var y: Float = 0f, var z: Float = 0f,
    var life: Float = 0f,
    var maxLife: Float = 0.45f,
    var radius: Float = 9f
)

data class KillFeedItem(
    val id: Int,
    val killerName: String,
    val victimName: String,
    val weaponName: String,
    val killerIsPlayer: Boolean,
    val victimIsPlayer: Boolean
)

data class MiniMapDot(
    val x: Float,
    val z: Float,
    val isAlly: Boolean = false,
    val isEnemyFire: Boolean = false,
    val isVehicle: Boolean = false
)

data class HudSnapshot(
    val phase: MatchPhase = MatchPhase.IN_PLANE,
    val aliveCount: Int = 50,
    val totalCount: Int = 50,
    val kills: Int = 0,
    val damageDealt: Int = 0,
    val placement: Int = 0,
    val survivalSec: Int = 0,
    val hp: Float = 100f,
    val maxHp: Float = 100f,
    val armor: Float = 0f,
    val armorLevel: Int = 0,
    val medkits: Int = 1,
    val isHealing: Boolean = false,
    val healProgress: Float = 0f,
    val isReloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val isCrouching: Boolean = false,
    val isProne: Boolean = false,
    val isSprinting: Boolean = false,
    val isAds: Boolean = false,
    val isSniperAds: Boolean = false,
    val scopeZoomLabel: String = "1X",
    val fireModeLabel: String = "AUTO",
    val isDriving: Boolean = false,
    val activeSlot: Int = 0,
    val slotWeapons: List<WeaponSlotUi> = emptyList(),
    val zonePhase: Int = 1,
    val zoneTimerSec: Int = 30,
    val isZoneShrinking: Boolean = false,
    val outsideSafeZone: Boolean = false,
    val safeZoneX: Float = 0f,
    val safeZoneZ: Float = 0f,
    val safeZoneRadius: Float = 170f,
    val stormX: Float = 0f,
    val stormZ: Float = 0f,
    val stormRadius: Float = 185f,
    val playerX: Float = 0f,
    val playerZ: Float = 0f,
    val playerYaw: Float = 0f,
    val nearbyLootLabel: String? = null,
    val nearbyVehiclePrompt: Boolean = false,
    val hitMarkerActive: Boolean = false,
    val damageTakenFlash: Boolean = false,
    val killFeed: List<KillFeedItem> = emptyList(),
    val mapDots: List<MiniMapDot> = emptyList(),
    val planeSecondsLeft: Int = 12,
    val currentFps: Int = 60,
    val activeQualityLabel: String = "MED",
    val autoScaledDown: Boolean = false
)

data class WeaponSlotUi(
    val slotIndex: Int,
    val name: String,
    val categoryLabel: String,
    val magAmmo: Int,
    val reserveAmmo: Int,
    val attachmentCount: Int
)

class PlayerInputState {
    @Volatile var moveX: Float = 0f
    @Volatile var moveY: Float = 0f // +1 forward, -1 backward
    @Volatile var isFiring: Boolean = false
    @Volatile var sprintLock: Boolean = false
    @Volatile var jumpRequested: Boolean = false
    @Volatile var crouchToggleRequested: Boolean = false
    @Volatile var proneToggleRequested: Boolean = false
    @Volatile var adsToggleRequested: Boolean = false
    @Volatile var scopeCycleRequested: Boolean = false
    @Volatile var fireModeToggleRequested: Boolean = false
    @Volatile var reloadRequested: Boolean = false
    @Volatile var healRequested: Boolean = false
    @Volatile var lootRequested: Boolean = false
    @Volatile var vehicleToggleRequested: Boolean = false
    @Volatile var ejectPlaneRequested: Boolean = false
    @Volatile var switchSlotRequested: Int = -1
}

class GameSimulation(
    val profile: PlayerProfile,
    val world: WorldMap,
    private val soundEngine: GameSoundEngine? = null
) {
    val input = PlayerInputState()
    private val rng = Random(System.currentTimeMillis())

    val combatants = ArrayList<Combatant>(64)
    val lootItems = ArrayList<LootItem>(240)
    val vehicles = ArrayList<Vehicle>(12)
    val tracerPool = Array(48) { BulletTracer() }
    val particlePool = Array(96) { ImpactParticle() }
    val explosionPool = Array(12) { ExplosionEffect() }
    val grenades = ArrayList<ThrownGrenade>(16)
    val killFeed = ArrayList<KillFeedItem>(8)

    @Volatile var currentFps: Int = 60
        private set
    @Volatile var runtimeSettings: GameSettings = profile.settings
        private set
    @Volatile var effectiveQuality: GraphicsQuality = profile.settings.graphicsQuality
        private set
    @Volatile var autoScaledDown: Boolean = false
        private set
    private var lowFpsDurationSec: Float = 0f

    fun syncRuntimeSettings(next: GameSettings) {
        val prevQuality = runtimeSettings.graphicsQuality
        runtimeSettings = next
        if (next.graphicsQuality != prevQuality) {
            effectiveQuality = next.graphicsQuality
            autoScaledDown = false
            lowFpsDurationSec = 0f
        }
    }

    lateinit var player: Combatant
        private set

    var matchTimeSec: Float = 0f
        private set
    var matchPhase: MatchPhase = MatchPhase.IN_PLANE
        private set

    // Drop plane flight state
    var planeX: Float = -165f
    var planeY: Float = 118f
    var planeZ: Float = -30f
    var planeDirX: Float = 1f
    var planeDirZ: Float = 0.18f
    var planeYaw: Float = 0f
    private var planeTimer: Float = 13f

    // Safe Zone state
    var stormX: Float = 0f
    var stormZ: Float = 0f
    var stormRadius: Float = 215f
    var targetZoneX: Float = 0f
    var targetZoneZ: Float = 0f
    var targetZoneRadius: Float = 142f
    private var prevZoneX: Float = 0f
    private var prevZoneZ: Float = 0f
    private var prevZoneRadius: Float = 215f

    var zonePhase: Int = 1
    var zoneTimer: Float = 26f
    var isZoneShrinking: Boolean = false
    private val zonePhaseRadii = floatArrayOf(142f, 92f, 54f, 28f, 11f)
    private val zoneWaitTimes = floatArrayOf(24f, 20f, 18f, 15f, 12f)
    private val zoneShrinkTimes = floatArrayOf(18f, 16f, 14f, 12f, 10f)
    private var shrinkElapsed: Float = 0f

    private var nextLootId = 1
    private var nextKillFeedId = 1
    private var hitMarkerTimer = 0f
    private var playerHitTakenTimer = 0f
    private var recoilPitchOffset = 0f
    var explosionShakeTimer: Float = 0f
        private set
    private var finalPlacement = 0

    // Lock for renderer reading safely
    val renderLock = Any()

    init {
        initMatch()
    }

    private fun initMatch() {
        val mode = profile.selectedMode
        val total = mode.totalCombatants
        val teamSize = mode.teamSize
        val opDef = GameCatalog.getOperator(profile.selectedOperatorId)

        // Randomize plane entry path
        val startAngle = rng.nextFloat() * 2f * PI.toFloat()
        planeX = cos(startAngle) * 185f
        planeZ = sin(startAngle) * 185f
        val endX = -planeX * 0.9f + (rng.nextFloat() - 0.5f) * 55f
        val endZ = -planeZ * 0.9f + (rng.nextFloat() - 0.5f) * 55f
        val dx = endX - planeX
        val dz = endZ - planeZ
        val len = sqrt(dx * dx + dz * dz).coerceAtLeast(1f)
        planeDirX = dx / len
        planeDirZ = dz / len
        planeYaw = atan2(planeDirX, -planeDirZ)

        // Initial safe zone target
        targetZoneX = (rng.nextFloat() - 0.5f) * 50f
        targetZoneZ = (rng.nextFloat() - 0.5f) * 50f
        targetZoneRadius = if (mode.isTraining) 195f else zonePhaseRadii[0]

        // Create Player
        val playerStartOnGround = mode.isTraining
        val spawnX = if (playerStartOnGround) world.config.pois.first().x else planeX
        val spawnZ = if (playerStartOnGround) world.config.pois.first().z + 10f else planeZ
        val spawnY = if (playerStartOnGround) world.getFloorHeight(spawnX, spawnZ) else planeY

        val playerAppearance = GameCatalog.resolvePlayerAppearance(profile, opDef.id)
        player = Combatant(
            id = 0,
            name = profile.callsign,
            teamId = 0,
            isPlayer = true,
            operatorId = opDef.id,
            skin = profile.selectedOperatorSkin,
            headgear = profile.selectedHeadgear,
            parachuteSkin = profile.selectedParachuteSkin,
            appearance = playerAppearance,
            x = spawnX,
            y = spawnY,
            z = spawnZ
        ).apply {
            armor = opDef.armorBonus.toFloat()
            armorLevel = if (opDef.armorBonus > 0) 1 else 0
            inPlane = !playerStartOnGround
            grounded = playerStartOnGround
            // Starting sidearm + grenade (or full kit in Training)
            val pistol = GameCatalog.weaponsById["pistol_sidewinder"]!!
            val frag = GameCatalog.weaponsById["grenade_mfrag"]!!
            slots[2] = WeaponSlotState(
                weapon = pistol,
                magAmmo = pistol.magSize,
                reserveAmmo = pistol.reserveDefault,
                skin = profile.equippedWeaponSkins[pistol.id] ?: WeaponSkin.OBSIDIAN_CARBON
            )
            slots[3] = WeaponSlotState(
                weapon = frag,
                magAmmo = 2,
                reserveAmmo = 2
            )
            if (mode.isTraining) {
                val ar = GameCatalog.weaponsById["ar_m4x"]!!
                val sniper = GameCatalog.weaponsById["sr_falcon"]!!
                slots[0] = WeaponSlotState(ar, ar.magSize, 300, profile.equippedWeaponSkins[ar.id] ?: WeaponSkin.SOLAR_EMBER)
                slots[1] = WeaponSlotState(sniper, sniper.magSize, 60, profile.equippedWeaponSkins[sniper.id] ?: WeaponSkin.APEX_GOLD)
                activeSlotIndex = 0
                medkits = 5
                armor = 100f
                armorLevel = 3
            } else {
                activeSlotIndex = 2
            }
        }
        combatants.add(player)

        // Create AI Bots across all 20 unique character models
        val enemySkins = listOf(OperatorSkin.DEFAULT_SIGNATURE, OperatorSkin.INFERNO_OPS, OperatorSkin.DESERT_RANGER, OperatorSkin.SHADOW_REAPER)
        val allChutes = ParachuteSkin.entries
        val allOps = GameCatalog.operators
        for (i in 1 until total) {
            val teamId = i / teamSize
            val botName = GameCatalog.botNames[(i - 1) % GameCatalog.botNames.size] + if (i > GameCatalog.botNames.size) "_$i" else ""
            val botOp = allOps[i % allOps.size]
            val isAlly = teamId == player.teamId
            val botSkin = if (isAlly) profile.selectedOperatorSkin else enemySkins[i % enemySkins.size]
            val botAppearance = GameCatalog.defaultAppearanceFor(botOp).copy(skin = botSkin)
            val botChute = allChutes[i % allChutes.size]

            val bx = if (mode.isTraining) (rng.nextFloat() - 0.5f) * 160f else planeX
            val bz = if (mode.isTraining) (rng.nextFloat() - 0.5f) * 160f else planeZ
            val by = if (mode.isTraining) world.getFloorHeight(bx, bz) else planeY

            val bot = Combatant(
                id = i,
                name = botName,
                teamId = teamId,
                isPlayer = false,
                operatorId = botOp.id,
                skin = botSkin,
                headgear = botAppearance.headgear,
                parachuteSkin = botChute,
                appearance = botAppearance,
                x = bx,
                y = by,
                z = bz
            ).apply {
                inPlane = !mode.isTraining
                grounded = mode.isTraining
                aiState = if (mode.isTraining) BotAiState.PATROL else BotAiState.PARACHUTING
                aiEjectDelay = 1.2f + rng.nextFloat() * 10.5f
                val pistol = GameCatalog.weaponsById["pistol_sidewinder"]!!
                slots[2] = WeaponSlotState(pistol, pistol.magSize, 45)
                if (mode.isTraining) {
                    val ar = GameCatalog.primaryLootPool[i % GameCatalog.primaryLootPool.size]
                    slots[0] = WeaponSlotState(ar, ar.magSize, 180)
                    activeSlotIndex = 0
                } else {
                    activeSlotIndex = 2
                }
                val poi = world.config.pois[i % world.config.pois.size]
                aiTargetX = poi.x + (rng.nextFloat() - 0.5f) * 45f
                aiTargetZ = poi.z + (rng.nextFloat() - 0.5f) * 45f
            }
            combatants.add(bot)
        }

        // Spawn Vehicles
        for ((idx, vs) in world.vehicleSpawns.withIndex()) {
            val vy = world.getFloorHeight(vs.x, vs.z)
            vehicles.add(
                Vehicle(
                    id = idx,
                    x = vs.x,
                    y = vy,
                    z = vs.z,
                    yaw = vs.yaw,
                    colorR = if (idx % 2 == 0) 0.90f else 0.18f,
                    colorG = if (idx % 2 == 0) 0.50f else 0.58f,
                    colorB = if (idx % 2 == 0) 0.12f else 0.72f
                )
            )
        }

        // Spawn Loot across anchors + random island spots
        spawnInitialLoot()

        matchPhase = if (mode.isTraining) MatchPhase.COMBAT else MatchPhase.IN_PLANE
    }

    private fun spawnInitialLoot() {
        for (anchor in world.lootAnchors) {
            spawnLootCluster(anchor.first, anchor.second)
        }
        for (i in 0 until 65) {
            val lx = (rng.nextFloat() * 2f - 1f) * 158f
            val lz = (rng.nextFloat() * 2f - 1f) * 158f
            val ly = world.getFloorHeight(lx, lz)
            if (ly > world.config.waterLevel + 0.8f) {
                spawnSingleRandomLoot(lx, ly, lz)
            }
        }
    }

    private fun spawnLootCluster(cx: Float, cz: Float) {
        val weapon = GameCatalog.primaryLootPool[rng.nextInt(GameCatalog.primaryLootPool.size)]
        val wx = cx + (rng.nextFloat() - 0.5f) * 4f
        val wz = cz + (rng.nextFloat() - 0.5f) * 4f
        lootItems.add(
            LootItem(
                id = nextLootId++,
                x = wx, y = world.getFloorHeight(wx, wz), z = wz,
                type = LootType.WEAPON,
                weaponDef = weapon
            )
        )
        val ax = cx + (rng.nextFloat() - 0.5f) * 5f
        val az = cz + (rng.nextFloat() - 0.5f) * 5f
        spawnSingleRandomLoot(ax, world.getFloorHeight(ax, az), az)
    }

    private fun spawnSingleRandomLoot(x: Float, y: Float, z: Float) {
        val roll = rng.nextFloat()
        when {
            roll < 0.34f -> {
                val w = GameCatalog.primaryLootPool[rng.nextInt(GameCatalog.primaryLootPool.size)]
                lootItems.add(LootItem(nextLootId++, x, y, z, LootType.WEAPON, weaponDef = w))
            }
            roll < 0.56f -> lootItems.add(LootItem(nextLootId++, x, y, z, LootType.AMMO, amount = 45))
            roll < 0.74f -> {
                val lvl = when {
                    rng.nextFloat() < 0.5f -> 1
                    rng.nextFloat() < 0.82f -> 2
                    else -> 3
                }
                lootItems.add(LootItem(nextLootId++, x, y, z, LootType.ARMOR, armorLevel = lvl))
            }
            roll < 0.88f -> lootItems.add(LootItem(nextLootId++, x, y, z, LootType.MEDKIT, amount = 1))
            roll < 0.94f -> lootItems.add(LootItem(nextLootId++, x, y, z, LootType.GRENADE, amount = 1))
            else -> {
                val att = AttachmentType.entries[rng.nextInt(AttachmentType.entries.size)]
                lootItems.add(LootItem(nextLootId++, x, y, z, LootType.ATTACHMENT, attachment = att))
            }
        }
    }

    fun applyCameraDelta(deltaYawRad: Float, deltaPitchRad: Float, isGyroInput: Boolean = false) {
        val baseSens = when {
            isGyroInput -> runtimeSettings.gyroSensitivity * (if (player.isAds) 0.55f else 1.0f)
            player.isAds -> runtimeSettings.adsSensitivity
            else -> runtimeSettings.sensitivity
        }
        val ySign = if (runtimeSettings.invertY) -1f else 1f
        player.yaw += deltaYawRad * baseSens
        player.pitch = (player.pitch + deltaPitchRad * baseSens * ySign).coerceIn(-0.92f, 0.88f)
    }

    fun getTargetFov(): Float {
        val slot = player.activeWeaponSlot()
        if (player.isAds && slot != null) {
            return when (slot.weapon.category) {
                WeaponCategory.SNIPER -> if (player.scopeZoomIndex >= 1) 14f else 22f
                WeaponCategory.ASSAULT_RIFLE -> when (player.scopeZoomIndex) {
                    1 -> 30f
                    2 -> 22f
                    else -> slot.weapon.adsFov
                }
                else -> if (player.scopeZoomIndex >= 1) 34f else slot.weapon.adsFov
            }
        }
        return when {
            player.sprinting -> 65f
            player.inPlane -> 64f
            else -> 60f
        }
    }

    fun getScopeZoomLabel(): String {
        val slot = player.activeWeaponSlot() ?: return "1X"
        return when (slot.weapon.category) {
            WeaponCategory.SNIPER -> if (player.scopeZoomIndex >= 1) "8X" else "4X"
            WeaponCategory.ASSAULT_RIFLE -> when (player.scopeZoomIndex) {
                1 -> "2X"
                2 -> "4X"
                else -> "1X"
            }
            else -> if (player.scopeZoomIndex >= 1) "2X" else "1X"
        }
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        synchronized(renderLock) {
            if (matchPhase == MatchPhase.VICTORY) {
                player.vx = 0f
                player.vz = 0f
                player.prone = false
                player.crouching = false
                player.stanceBlend = 1.0f
                player.idlePhase += dt
                updateEffects(dt)
                return
            }
            if (matchPhase == MatchPhase.ELIMINATED) {
                updateEffects(dt)
                return
            }

            matchTimeSec += dt
            if (hitMarkerTimer > 0f) hitMarkerTimer = max(0f, hitMarkerTimer - dt)
            if (playerHitTakenTimer > 0f) playerHitTakenTimer = max(0f, playerHitTakenTimer - dt)
            if (explosionShakeTimer > 0f) explosionShakeTimer = max(0f, explosionShakeTimer - dt)
            if (recoilPitchOffset > 0f) {
                val recover = min(recoilPitchOffset, dt * 0.28f)
                recoilPitchOffset -= recover
                if (player.isAlive && !player.inPlane) {
                    player.pitch = (player.pitch - recover * 0.45f).coerceIn(-0.92f, 0.88f)
                }
            }

            updatePlane(dt)
            updateSafeZone(dt)
            updatePlayer(dt)
            updateBots(dt)
            updateGrenades(dt)
            updateEffects(dt)
            checkMatchEnd()
        }
    }

    private fun updatePlane(dt: Float) {
        if (planeTimer <= 0f) return
        planeTimer -= dt
        val planeSpeed = 26f
        planeX += planeDirX * planeSpeed * dt
        planeZ += planeDirZ * planeSpeed * dt

        for (c in combatants) {
            if (c.inPlane && c.isAlive) {
                c.x = planeX
                c.y = planeY
                c.z = planeZ
                if (!c.isPlayer && matchTimeSec >= c.aiEjectDelay) {
                    ejectFromPlane(c)
                }
            }
        }

        if (player.inPlane && (input.ejectPlaneRequested || planeTimer <= 0.1f || abs(planeX) > 175f || abs(planeZ) > 175f)) {
            input.ejectPlaneRequested = false
            ejectFromPlane(player)
        }
    }

    private fun ejectFromPlane(c: Combatant) {
        if (!c.inPlane) return
        c.inPlane = false
        c.parachuting = true
        c.grounded = false
        c.vy = -5f
        if (c.isPlayer) {
            matchPhase = MatchPhase.PARACHUTING
            soundEngine?.playLoot()
        }
    }

    private fun updateSafeZone(dt: Float) {
        if (profile.selectedMode.isTraining) return

        if (!isZoneShrinking) {
            zoneTimer -= dt
            if (zoneTimer <= 0f) {
                isZoneShrinking = true
                shrinkElapsed = 0f
                prevZoneX = stormX
                prevZoneZ = stormZ
                prevZoneRadius = stormRadius
            }
        } else {
            val totalShrink = zoneShrinkTimes[(zonePhase - 1).coerceIn(0, zoneShrinkTimes.lastIndex)]
            shrinkElapsed += dt
            val t = (shrinkElapsed / totalShrink).coerceIn(0f, 1f)
            stormX = prevZoneX + (targetZoneX - prevZoneX) * t
            stormZ = prevZoneZ + (targetZoneZ - prevZoneZ) * t
            stormRadius = prevZoneRadius + (targetZoneRadius - prevZoneRadius) * t

            if (t >= 1f) {
                isZoneShrinking = false
                if (zonePhase < zonePhaseRadii.size) {
                    zonePhase++
                    zoneTimer = zoneWaitTimes[(zonePhase - 1).coerceIn(0, zoneWaitTimes.lastIndex)]
                    val nextRad = zonePhaseRadii[(zonePhase - 1).coerceIn(0, zonePhaseRadii.lastIndex)]
                    val maxOffset = (stormRadius - nextRad).coerceAtLeast(0f) * 0.6f
                    val ang = rng.nextFloat() * 2f * PI.toFloat()
                    targetZoneX = stormX + cos(ang) * maxOffset
                    targetZoneZ = stormZ + sin(ang) * maxOffset
                    targetZoneRadius = nextRad
                } else {
                    zoneTimer = 0f
                }
            }
        }

        // Apply storm damage to combatants outside safe zone
        val dps = 2.0f + (zonePhase - 1) * 2.5f
        for (c in combatants) {
            if (!c.isAlive || c.inPlane) continue
            val dx = c.x - stormX
            val dz = c.z - stormZ
            if (dx * dx + dz * dz > stormRadius * stormRadius) {
                applyDamage(c, dps * dt, attacker = null, weaponName = "Storm Zone", bypassArmor = true)
            }
        }
    }

    private fun updatePlayer(dt: Float) {
        val p = player
        if (!p.isAlive) return

        // Handle toggle / action requests
        if (input.crouchToggleRequested) {
            input.crouchToggleRequested = false
            if (!p.parachuting && p.drivingVehicleId == null) {
                p.crouching = !p.crouching
                if (p.crouching) {
                    p.prone = false
                    input.sprintLock = false
                }
            }
        }
        if (input.proneToggleRequested) {
            input.proneToggleRequested = false
            if (!p.parachuting && p.drivingVehicleId == null) {
                p.prone = !p.prone
                if (p.prone) {
                    p.crouching = false
                    input.sprintLock = false
                }
            }
        }
        if (input.adsToggleRequested) {
            input.adsToggleRequested = false
            if (!p.parachuting && !p.inPlane && p.drivingVehicleId == null) {
                p.isAds = !p.isAds
            }
        }
        if (input.scopeCycleRequested) {
            input.scopeCycleRequested = false
            if (!p.parachuting && !p.inPlane && p.drivingVehicleId == null) {
                val maxZoomIdx = if (p.activeWeaponSlot()?.weapon?.category == WeaponCategory.ASSAULT_RIFLE) 2 else 1
                if (!p.isAds) {
                    p.isAds = true
                    p.scopeZoomIndex = 1
                } else {
                    p.scopeZoomIndex = (p.scopeZoomIndex + 1) % (maxZoomIdx + 1)
                }
                soundEngine?.playUiClick()
            }
        }
        if (input.fireModeToggleRequested) {
            input.fireModeToggleRequested = false
            val slot = p.activeWeaponSlot()
            if (slot != null && slot.weapon.supportedFireModes.size > 1) {
                val idx = slot.weapon.supportedFireModes.indexOf(slot.fireMode)
                slot.fireMode = slot.weapon.supportedFireModes[(idx + 1) % slot.weapon.supportedFireModes.size]
                soundEngine?.playUiClick()
            }
        }
        if (input.switchSlotRequested in 0..3) {
            val req = input.switchSlotRequested
            input.switchSlotRequested = -1
            if (p.slots[req] != null && req != p.activeSlotIndex) {
                p.activeSlotIndex = req
                p.reloadTimer = 0f
                p.burstRemaining = 0
                p.isAds = false
                p.scopeZoomIndex = 0
                p.weaponSwitchTimer = 0.30f
                soundEngine?.playUiClick()
            }
        }
        if (input.reloadRequested) {
            input.reloadRequested = false
            startReload(p)
        }
        if (input.healRequested) {
            input.healRequested = false
            if (p.medkits > 0 && p.hp < p.maxHp && p.healTimer <= 0f) {
                p.healTimer = 2.0f
                soundEngine?.playLoot()
            }
        }
        if (input.vehicleToggleRequested) {
            input.vehicleToggleRequested = false
            toggleVehicle(p)
        }

        if (p.inPlane) return

        // Tick timers & smooth posture / idle animation phase
        p.idlePhase += dt
        val targetStance = when {
            p.prone -> 0.22f
            p.crouching -> 0.62f
            else -> 1.0f
        }
        p.stanceBlend += (targetStance - p.stanceBlend) * min(1f, dt * 10f)

        if (p.fireCooldown > 0f) p.fireCooldown = max(0f, p.fireCooldown - dt)
        if (p.muzzleFlashTimer > 0f) p.muzzleFlashTimer = max(0f, p.muzzleFlashTimer - dt)
        if (p.recoilAnimTimer > 0f) p.recoilAnimTimer = max(0f, p.recoilAnimTimer - dt)
        if (p.weaponSwitchTimer > 0f) p.weaponSwitchTimer = max(0f, p.weaponSwitchTimer - dt)
        if (p.hitFlashTimer > 0f) p.hitFlashTimer = max(0f, p.hitFlashTimer - dt)
        if (p.reloadTimer > 0f) {
            p.reloadTimer -= dt
            if (p.reloadTimer <= 0f) completeReload(p)
        }
        if (p.healTimer > 0f) {
            p.healTimer -= dt
            if (p.healTimer <= 0f) {
                p.medkits = max(0, p.medkits - 1)
                p.hp = min(p.maxHp, p.hp + 55f)
            }
        }

        // Vehicle driving mode
        val vId = p.drivingVehicleId
        if (vId != null) {
            updateDriving(p, vId, dt)
            return
        }

        // Parachute descent
        if (p.parachuting) {
            val glideSpeed = 16.5f
            val fwdX = sin(p.yaw)
            val fwdZ = -cos(p.yaw)
            val rightX = cos(p.yaw)
            val rightZ = sin(p.yaw)

            val moveForward = input.moveY.coerceAtLeast(0.25f)
            p.vx = (fwdX * moveForward + rightX * input.moveX * 0.7f) * glideSpeed
            p.vz = (fwdZ * moveForward + rightZ * input.moveX * 0.7f) * glideSpeed
            p.vy = -10.5f

            p.x = (p.x + p.vx * dt).coerceIn(-world.halfSize + 4f, world.halfSize - 4f)
            p.z = (p.z + p.vz * dt).coerceIn(-world.halfSize + 4f, world.halfSize - 4f)
            p.y += p.vy * dt

            val floorY = world.getFloorHeight(p.x, p.z)
            if (p.y <= floorY + 0.2f) {
                p.y = floorY
                p.vy = 0f
                p.parachuting = false
                p.grounded = true
                matchPhase = MatchPhase.COMBAT
            }
            return
        }

        // Standard on-foot movement
        val op = GameCatalog.getOperator(p.operatorId)
        val weaponSpeedMult = p.activeWeaponSlot()?.weapon?.moveSpeedMult ?: 1.0f
        p.sprinting = (input.sprintLock || input.moveY > 0.85f) && !p.crouching && !p.prone && !p.isAds && !input.isFiring
        val baseSpeed = when {
            p.prone -> 2.3f
            p.crouching -> 4.0f
            p.isAds -> 4.6f
            p.sprinting -> 9.2f
            else -> 6.8f
        } * op.speedMult * weaponSpeedMult

        val fwdX = sin(p.yaw)
        val fwdZ = -cos(p.yaw)
        val rightX = cos(p.yaw)
        val rightZ = sin(p.yaw)

        val rawDx = fwdX * input.moveY + rightX * input.moveX
        val rawDz = fwdZ * input.moveY + rightZ * input.moveX
        val mag = sqrt(rawDx * rawDx + rawDz * rawDz)
        if (mag > 0.05f) {
            val scale = min(1f, mag) * baseSpeed / mag
            p.vx = rawDx * scale
            p.vz = rawDz * scale
            p.stridePhase += dt * (if (p.sprinting) 12.5f else if (p.prone) 5.5f else 8.5f)
            p.footstepAccum += dt * (if (p.sprinting) 2.9f else if (p.prone) 0.9f else 2.0f)
            if (p.grounded && p.footstepAccum >= 1f) {
                p.footstepAccum = 0f
                soundEngine?.playFootstep()
            }
        } else {
            p.vx = 0f
            p.vz = 0f
        }

        if (input.jumpRequested) {
            input.jumpRequested = false
            if (p.grounded) {
                p.vy = 8.4f
                p.grounded = false
                p.crouching = false
                p.prone = false
            }
        }

        p.vy -= 21.5f * dt
        val nextX = p.x + p.vx * dt
        val nextZ = p.z + p.vz * dt
        val nextY = p.y + p.vy * dt

        val colHeight = when {
            p.prone -> 0.65f
            p.crouching -> 1.15f
            else -> 1.75f
        }
        val (resolvedX, resolvedZ) = world.resolveHorizontalCollision(nextX, p.y, nextZ, 0.48f, colHeight)
        p.x = resolvedX
        p.z = resolvedZ

        val floorY = world.getFloorHeight(p.x, p.z)
        if (nextY <= floorY) {
            p.y = floorY
            p.vy = 0f
            p.grounded = true
        } else {
            p.y = nextY
            p.grounded = false
        }

        // Auto-loot or manual loot
        if (runtimeSettings.autoLoot || input.lootRequested) {
            val manual = input.lootRequested
            input.lootRequested = false
            tryPickLoot(p, manualOnly = manual)
        }

        // Gentle magnetic Aim Assist for AI targets when aiming or firing
        if (runtimeSettings.aimAssistEnabled && (p.isAds || input.isFiring)) {
            applyAimAssist(p, dt)
        }

        // Firing logic supporting AUTO, BURST, and SINGLE fire modes
        val justPressed = input.isFiring && !p.triggerHeldPrev
        p.triggerHeldPrev = input.isFiring
        val activeSlot = p.activeWeaponSlot()
        if (activeSlot != null) {
            when (activeSlot.fireMode) {
                FireMode.AUTO -> if (input.isFiring) tryFireWeapon(p)
                FireMode.BURST -> {
                    if (justPressed && p.burstRemaining <= 0) p.burstRemaining = 3
                    if (p.burstRemaining > 0 && p.fireCooldown <= 0f && p.reloadTimer <= 0f) {
                        tryFireWeapon(p)
                        p.burstRemaining--
                    }
                }
                FireMode.SINGLE -> if (justPressed) tryFireWeapon(p)
            }
        }
    }

    private fun applyAimAssist(p: Combatant, dt: Float) {
        val eyeY = p.y + getEyeOffsetY(p)
        val lookX = sin(p.yaw) * cos(p.pitch)
        val lookY = sin(p.pitch)
        val lookZ = -cos(p.yaw) * cos(p.pitch)

        var bestScore = 0.990f // ~8 degree cone minimum dot product
        var bestYaw = p.yaw
        var bestPitch = p.pitch

        for (enemy in combatants) {
            if (!enemy.isAlive || enemy.teamId == p.teamId || enemy.inPlane) continue
            val dSq = distSq(p.x, p.z, enemy.x, enemy.z)
            if (dSq > 62f * 62f || dSq < 2.2f) continue
            val targetY = enemy.y + if (enemy.prone) 0.35f else if (enemy.crouching) 0.85f else 1.28f
            val tx = enemy.x - p.x
            val ty = targetY - eyeY
            val tz = enemy.z - p.z
            val dist = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(0.1f)
            val nx = tx / dist; val ny = ty / dist; val nz = tz / dist
            val dot = nx * lookX + ny * lookY + nz * lookZ
            if (dot > bestScore) {
                val wall = world.raycastWorld(p.x, eyeY, p.z, nx, ny, nz, dist)
                if (wall >= dist - 0.6f) {
                    bestScore = dot
                    bestYaw = atan2(nx, -nz)
                    bestPitch = kotlin.math.asin(ny.coerceIn(-0.95f, 0.95f))
                }
            }
        }

        if (bestScore > 0.990f) {
            var yawDiff = bestYaw - p.yaw
            while (yawDiff > PI.toFloat()) yawDiff -= 2f * PI.toFloat()
            while (yawDiff < -PI.toFloat()) yawDiff += 2f * PI.toFloat()
            val blend = min(1f, dt * 4.2f)
            p.yaw += yawDiff * blend
            p.pitch = (p.pitch + (bestPitch - p.pitch) * blend).coerceIn(-0.92f, 0.88f)
        }
    }

    fun getEyeOffsetY(c: Combatant): Float = when {
        c.prone -> 0.42f
        c.crouching -> 1.00f
        else -> 1.50f
    }

    private fun toggleVehicle(c: Combatant) {
        val curId = c.drivingVehicleId
        if (curId != null) {
            val v = vehicles.firstOrNull { it.id == curId }
            if (v != null) {
                v.driverId = null
                c.x = v.x + cos(v.yaw) * 2.2f
                c.z = v.z + sin(v.yaw) * 2.2f
                c.y = world.getFloorHeight(c.x, c.z)
            }
            c.drivingVehicleId = null
            soundEngine?.playUiClick()
            return
        }

        val nearest = vehicles.firstOrNull {
            it.driverId == null && it.hp > 0f && distSq(c.x, c.z, it.x, it.z) < 22f
        }
        if (nearest != null) {
            nearest.driverId = c.id
            c.drivingVehicleId = nearest.id
            c.isAds = false
            c.crouching = false
            soundEngine?.playUiClick()
        }
    }

    private fun updateDriving(driver: Combatant, vehicleId: Int, dt: Float) {
        val v = vehicles.firstOrNull { it.id == vehicleId } ?: run {
            driver.drivingVehicleId = null
            return
        }
        val throttle = input.moveY
        val steer = input.moveX
        val maxSpeed = 22f

        if (abs(throttle) > 0.05f) {
            v.speed = (v.speed + throttle * 18f * dt).coerceIn(-9f, maxSpeed)
        } else {
            v.speed *= (1f - min(1f, dt * 3.5f))
        }

        if (abs(v.speed) > 0.4f) {
            val steerSign = if (v.speed >= 0f) 1f else -1f
            v.yaw += steer * 1.9f * steerSign * dt
            v.wheelAngle += v.speed * dt * 2.0f
        }

        val fwdX = sin(v.yaw)
        val fwdZ = -cos(v.yaw)
        val nx = v.x + fwdX * v.speed * dt
        val nz = v.z + fwdZ * v.speed * dt

        val (rx, rz) = world.resolveHorizontalCollision(nx, v.y, nz, 1.45f, 1.6f)
        v.x = rx
        v.z = rz
        v.y = world.getFloorHeight(v.x, v.z)

        driver.x = v.x
        driver.y = v.y + 0.65f
        driver.z = v.z

        // Ram enemies if moving fast
        if (abs(v.speed) > 7f) {
            for (other in combatants) {
                if (!other.isAlive || other.teamId == driver.teamId || other.inPlane || other.parachuting) continue
                if (distSq(v.x, v.z, other.x, other.z) < 4.5f) {
                    applyDamage(other, 65f, driver, "Tactical Buggy")
                }
            }
        }
    }

    private fun tryPickLoot(c: Combatant, manualOnly: Boolean) {
        var pickedAny = false
        for (item in lootItems) {
            if (item.pickedUp) continue
            if (distSq(c.x, c.z, item.x, item.z) > 6.5f) continue

            when (item.type) {
                LootType.AMMO -> {
                    val slot = c.slots[0] ?: c.slots[1] ?: c.slots[2]
                    if (slot != null) {
                        slot.reserveAmmo += item.amount
                        item.pickedUp = true
                        pickedAny = true
                    }
                }
                LootType.MEDKIT -> {
                    if (c.medkits < 6) {
                        c.medkits += item.amount
                        item.pickedUp = true
                        pickedAny = true
                    }
                }
                LootType.GRENADE -> {
                    val gSlot = c.slots[3]
                    if (gSlot == null) {
                        val frag = GameCatalog.weaponsById["grenade_mfrag"]!!
                        c.slots[3] = WeaponSlotState(frag, 1, 1)
                        item.pickedUp = true
                        pickedAny = true
                    } else if (gSlot.magAmmo < 4) {
                        gSlot.magAmmo += 1
                        item.pickedUp = true
                        pickedAny = true
                    }
                }
                LootType.ARMOR -> {
                    if (item.armorLevel > c.armorLevel || c.armor < item.armorLevel * 33f) {
                        c.armorLevel = max(c.armorLevel, item.armorLevel)
                        c.armor = (c.armorLevel * 33f).coerceAtMost(100f)
                        item.pickedUp = true
                        pickedAny = true
                    }
                }
                LootType.ATTACHMENT -> {
                    val att = item.attachment ?: continue
                    val targetSlot = c.slots[0] ?: c.slots[1]
                    if (targetSlot != null && !targetSlot.attachments.contains(att)) {
                        targetSlot.attachments.add(att)
                        item.pickedUp = true
                        pickedAny = true
                    }
                }
                LootType.WEAPON -> {
                    val w = item.weaponDef ?: continue
                    if (c.slots[0] == null) {
                        c.slots[0] = WeaponSlotState(
                            weapon = w,
                            magAmmo = w.magSize,
                            reserveAmmo = w.reserveDefault,
                            skin = if (c.isPlayer) (profile.equippedWeaponSkins[w.id] ?: WeaponSkin.SOLAR_EMBER) else WeaponSkin.OBSIDIAN_CARBON
                        )
                        c.activeSlotIndex = 0
                        item.pickedUp = true
                        pickedAny = true
                    } else if (c.slots[1] == null && c.slots[0]?.weapon?.id != w.id) {
                        c.slots[1] = WeaponSlotState(
                            weapon = w,
                            magAmmo = w.magSize,
                            reserveAmmo = w.reserveDefault,
                            skin = if (c.isPlayer) (profile.equippedWeaponSkins[w.id] ?: WeaponSkin.CYBER_COBALT) else WeaponSkin.OBSIDIAN_CARBON
                        )
                        item.pickedUp = true
                        pickedAny = true
                    } else if (manualOnly) {
                        // Swap currently selected primary slot
                        val idx = if (c.activeSlotIndex in 0..1) c.activeSlotIndex else 0
                        c.slots[idx] = WeaponSlotState(
                            weapon = w,
                            magAmmo = w.magSize,
                            reserveAmmo = w.reserveDefault,
                            skin = if (c.isPlayer) (profile.equippedWeaponSkins[w.id] ?: WeaponSkin.SOLAR_EMBER) else WeaponSkin.OBSIDIAN_CARBON
                        )
                        c.activeSlotIndex = idx
                        item.pickedUp = true
                        pickedAny = true
                    } else if (c.slots[0]?.weapon?.id == w.id) {
                        c.slots[0]!!.reserveAmmo += w.magSize
                        item.pickedUp = true
                        pickedAny = true
                    }
                }
            }
            if (pickedAny && c.isPlayer) {
                soundEngine?.playLoot()
                break
            }
        }
    }

    private fun startReload(c: Combatant) {
        val slot = c.activeWeaponSlot() ?: return
        if (slot.weapon.category == WeaponCategory.GRENADE) return
        if (c.reloadTimer > 0f || slot.magAmmo >= slot.effectiveMagSize() || slot.reserveAmmo <= 0) return
        c.reloadDuration = slot.weapon.reloadTimeSec
        c.reloadTimer = c.reloadDuration
        if (c.isPlayer) soundEngine?.playReload()
    }

    private fun completeReload(c: Combatant) {
        val slot = c.activeWeaponSlot() ?: return
        val needed = slot.effectiveMagSize() - slot.magAmmo
        val take = min(needed, slot.reserveAmmo)
        slot.magAmmo += take
        if (!profile.selectedMode.isTraining) {
            slot.reserveAmmo -= take
        }
    }

    private fun tryFireWeapon(c: Combatant) {
        if (c.fireCooldown > 0f || c.reloadTimer > 0f) return
        val slot = c.activeWeaponSlot() ?: return

        if (slot.weapon.category == WeaponCategory.GRENADE) {
            if (slot.magAmmo <= 0) return
            slot.magAmmo--
            c.fireCooldown = slot.weapon.fireIntervalSec
            val dirX = sin(c.yaw) * cos(c.pitch)
            val dirY = sin(c.pitch) + 0.35f
            val dirZ = -cos(c.yaw) * cos(c.pitch)
            grenades.add(
                ThrownGrenade(
                    x = c.x + sin(c.yaw) * 0.7f,
                    y = c.y + 1.45f,
                    z = c.z - cos(c.yaw) * 0.7f,
                    vx = dirX * 19f,
                    vy = dirY * 14f,
                    vz = dirZ * 19f,
                    fuseTimer = 2.1f,
                    ownerId = c.id
                )
            )
            if (slot.magAmmo <= 0) {
                c.activeSlotIndex = if (c.slots[0] != null) 0 else if (c.slots[1] != null) 1 else 2
            }
            return
        }

        if (slot.magAmmo <= 0) {
            startReload(c)
            return
        }

        slot.magAmmo--
        c.fireCooldown = slot.weapon.fireIntervalSec
        c.muzzleFlashTimer = 0.065f
        c.recoilAnimTimer = 0.11f
        c.healTimer = 0f

        // Spawn pooled muzzle spark burst
        val muzzleX = c.x + sin(c.yaw) * 0.85f
        val muzzleY = c.y + getEyeOffsetY(c) - 0.12f
        val muzzleZ = c.z - cos(c.yaw) * 0.85f
        if (distSq(c.x, c.z, player.x, player.z) < 65f * 65f) {
            spawnParticle(muzzleX, muzzleY, muzzleZ, 0f, 0.5f, 0f, 0.08f, 0.42f, 1.0f, 0.82f, 0.28f)
        }

        if (c.isPlayer) {
            soundEngine?.playWeaponFire(slot.weapon.category)
            val stanceRecoilMult = if (c.prone) 0.55f else if (c.crouching) 0.78f else 1.0f
            recoilPitchOffset = (recoilPitchOffset + slot.weapon.recoilKick * 0.015f * stanceRecoilMult).coerceAtMost(0.12f)
            c.pitch = (c.pitch + slot.weapon.recoilKick * 0.012f * stanceRecoilMult).coerceAtMost(0.88f)
        } else if (distSq(c.x, c.z, player.x, player.z) < 2800f) {
            soundEngine?.playWeaponFire(slot.weapon.category)
        }

        val eyeY = c.y + getEyeOffsetY(c)
        val rightX = cos(c.yaw)
        val rightZ = sin(c.yaw)
        val originX = if (c.isPlayer) c.x + rightX * 0.48f else c.x
        val originZ = if (c.isPlayer) c.z + rightZ * 0.48f else c.z

        val baseSpread = if (c.isAds) slot.weapon.adsSpreadDeg else slot.weapon.hipSpreadDeg
        val stanceSpreadMult = if (c.prone) 0.72f else if (c.crouching) 0.86f else 1.0f
        val compMult = if (slot.attachments.contains(AttachmentType.COMPENSATOR)) 0.72f else 1.0f
        val spreadRad = Math.toRadians((baseSpread * compMult * stanceSpreadMult).toDouble()).toFloat()

        for (p in 0 until slot.weapon.pellets) {
            val yawOff = (rng.nextFloat() * 2f - 1f) * spreadRad
            val pitchOff = (rng.nextFloat() * 2f - 1f) * spreadRad
            val shotYaw = c.yaw + yawOff
            val shotPitch = c.pitch + pitchOff

            val dx = sin(shotYaw) * cos(shotPitch)
            val dy = sin(shotPitch)
            val dz = -cos(shotYaw) * cos(shotPitch)

            fireRay(c, slot.weapon, originX, eyeY, originZ, dx, dy, dz)
        }

        if (slot.magAmmo == 0) {
            startReload(c)
        }
    }

    private fun fireRay(
        shooter: Combatant,
        weapon: WeaponDef,
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float
    ) {
        val worldDist = world.raycastWorld(ox, oy, oz, dx, dy, dz, weapon.range)
        var bestDist = worldDist
        var hitTarget: Combatant? = null
        var isHeadshot = false

        for (target in combatants) {
            if (!target.isAlive || target.teamId == shooter.teamId || target.inPlane) continue
            val tHeight = if (target.prone) 0.65f else if (target.crouching) 1.2f else 1.82f
            val tRadius = 0.58f
            // Closest approach along ray to vertical capsule center
            val toTargetX = target.x - ox
            val toTargetZ = target.z - oz
            val proj = toTargetX * dx + toTargetZ * dz
            if (proj < 0.3f || proj > bestDist) continue

            val px = ox + dx * proj
            val py = oy + dy * proj
            val pz = oz + dz * proj

            val horizDistSq = (px - target.x) * (px - target.x) + (pz - target.z) * (pz - target.z)
            if (horizDistSq <= tRadius * tRadius && py >= target.y && py <= target.y + tHeight) {
                bestDist = proj
                hitTarget = target
                isHeadshot = py >= target.y + tHeight * 0.74f
            }
        }

        val endX = ox + dx * bestDist
        val endY = oy + dy * bestDist
        val endZ = oz + dz * bestDist

        spawnTracer(
            sx = shooter.x + sin(shooter.yaw) * 0.65f,
            sy = oy - 0.12f,
            sz = shooter.z - cos(shooter.yaw) * 0.65f,
            ex = endX,
            ey = endY,
            ez = endZ,
            isSniper = weapon.category == WeaponCategory.SNIPER
        )

        if (hitTarget != null) {
            val mult = if (isHeadshot) 1.55f else 1.0f
            val distFalloff = (1f - (bestDist / weapon.range) * 0.25f).coerceIn(0.6f, 1.0f)
            val dmg = weapon.damage * mult * distFalloff
            applyDamage(hitTarget, dmg, shooter, weapon.name)
            spawnImpactBurst(endX, endY, endZ, isBlood = true)
            if (shooter.isPlayer) {
                hitMarkerTimer = 0.16f
                soundEngine?.playHitMarker()
            }
        } else if (bestDist < weapon.range - 0.5f) {
            spawnImpactBurst(endX, endY, endZ, isBlood = false)
        }
    }

    private fun applyDamage(
        victim: Combatant,
        amount: Float,
        attacker: Combatant?,
        weaponName: String,
        bypassArmor: Boolean = false
    ) {
        if (!victim.isAlive) return
        var hpDamage = amount
        if (!bypassArmor && victim.armor > 0f) {
            val absorbed = min(victim.armor, amount * 0.48f)
            victim.armor -= absorbed
            hpDamage -= absorbed * 0.8f
        }
        victim.hp -= hpDamage
        victim.hitFlashTimer = 0.12f

        if (attacker != null) {
            attacker.damageDealt += hpDamage.toInt()
        }
        if (victim.isPlayer) {
            playerHitTakenTimer = 0.2f
        }

        if (victim.hp <= 0f) {
            victim.hp = 0f
            victim.isAlive = false
            victim.deathTimer = 1.4f
            victim.drivingVehicleId?.let { vid ->
                vehicles.firstOrNull { it.id == vid }?.driverId = null
                victim.drivingVehicleId = null
            }

            if (attacker != null && attacker.id != victim.id) {
                attacker.kills++
            }
            val aliveAfter = combatants.count { it.isAlive }
            victim.placement = aliveAfter + 1
            if (victim.isPlayer) {
                finalPlacement = victim.placement
            }

            killFeed.add(
                0,
                KillFeedItem(
                    id = nextKillFeedId++,
                    killerName = attacker?.name ?: "Safe Zone",
                    victimName = victim.name,
                    weaponName = weaponName,
                    killerIsPlayer = attacker?.isPlayer == true,
                    victimIsPlayer = victim.isPlayer
                )
            )
            if (killFeed.size > 5) killFeed.removeAt(killFeed.lastIndex)

            // Drop death loot box
            if (!victim.inPlane) {
                val dropWeapon = victim.slots[0]?.weapon ?: victim.slots[1]?.weapon
                if (dropWeapon != null) {
                    lootItems.add(
                        LootItem(
                            id = nextLootId++,
                            x = victim.x,
                            y = world.getFloorHeight(victim.x, victim.z),
                            z = victim.z,
                            type = LootType.WEAPON,
                            weaponDef = dropWeapon,
                            fromKillBox = true
                        )
                    )
                }
                lootItems.add(
                    LootItem(
                        id = nextLootId++,
                        x = victim.x + 0.7f,
                        y = world.getFloorHeight(victim.x + 0.7f, victim.z),
                        z = victim.z,
                        type = LootType.MEDKIT,
                        amount = 1,
                        fromKillBox = true
                    )
                )
            }
        }
    }

    private fun updateBots(dt: Float) {
        val isTraining = profile.selectedMode.isTraining
        for (bot in combatants) {
            if (bot.isPlayer) continue
            if (!bot.isAlive) {
                if (bot.deathTimer > 0f) bot.deathTimer = max(0f, bot.deathTimer - dt)
                if (isTraining) {
                    bot.respawnTimer += dt
                    if (bot.respawnTimer >= 4.0f) {
                        respawnTrainingBot(bot)
                    }
                }
                continue
            }
            if (bot.inPlane) continue

            bot.idlePhase += dt
            if (bot.fireCooldown > 0f) bot.fireCooldown = max(0f, bot.fireCooldown - dt)
            if (bot.muzzleFlashTimer > 0f) bot.muzzleFlashTimer = max(0f, bot.muzzleFlashTimer - dt)
            if (bot.recoilAnimTimer > 0f) bot.recoilAnimTimer = max(0f, bot.recoilAnimTimer - dt)
            if (bot.weaponSwitchTimer > 0f) bot.weaponSwitchTimer = max(0f, bot.weaponSwitchTimer - dt)
            if (bot.hitFlashTimer > 0f) bot.hitFlashTimer = max(0f, bot.hitFlashTimer - dt)
            if (bot.reloadTimer > 0f) {
                bot.reloadTimer -= dt
                if (bot.reloadTimer <= 0f) completeReload(bot)
            }

            if (bot.parachuting) {
                val dx = bot.aiTargetX - bot.x
                val dz = bot.aiTargetZ - bot.z
                val dist = sqrt(dx * dx + dz * dz).coerceAtLeast(1f)
                bot.yaw = atan2(dx, -dz)
                bot.x += (dx / dist) * 14f * dt
                bot.z += (dz / dist) * 14f * dt
                bot.y -= 11f * dt
                val floorY = world.getFloorHeight(bot.x, bot.z)
                if (bot.y <= floorY + 0.2f) {
                    bot.y = floorY
                    bot.parachuting = false
                    bot.grounded = true
                    bot.aiState = BotAiState.LOOTING
                }
                continue
            }

            // Use medkit if injured
            if (bot.hp < 45f && bot.medkits > 0 && bot.healTimer <= 0f) {
                bot.medkits--
                bot.hp = min(bot.maxHp, bot.hp + 50f)
            }

            bot.aiThinkTimer -= dt
            if (bot.aiThinkTimer <= 0f) {
                bot.aiThinkTimer = 0.35f + rng.nextFloat() * 0.35f
                decideBotAction(bot)
            }

            executeBotMovementAndFire(bot, dt)
        }
    }

    private fun respawnTrainingBot(bot: Combatant) {
        bot.isAlive = true
        bot.hp = 100f
        bot.armor = 30f
        bot.respawnTimer = 0f
        val poi = world.config.pois[rng.nextInt(world.config.pois.size)]
        bot.x = poi.x + (rng.nextFloat() - 0.5f) * 50f
        bot.z = poi.z + (rng.nextFloat() - 0.5f) * 50f
        bot.y = world.getFloorHeight(bot.x, bot.z)
    }

    private fun decideBotAction(bot: Combatant) {
        // Check if outside safe zone
        val distToZone = sqrt((bot.x - stormX) * (bot.x - stormX) + (bot.z - stormZ) * (bot.z - stormZ))
        if (distToZone > stormRadius * 0.88f) {
            bot.aiState = BotAiState.SEEK_ZONE
            bot.aiTargetX = stormX + (rng.nextFloat() - 0.5f) * (stormRadius * 0.45f)
            bot.aiTargetZ = stormZ + (rng.nextFloat() - 0.5f) * (stormRadius * 0.45f)
            return
        }

        // Fast 2-pass AI target selection: distance filter first, raycast LOS only on top 2 closest enemies
        var cand1: Combatant? = null
        var cand1DistSq = 78f * 78f
        var cand2: Combatant? = null
        var cand2DistSq = 78f * 78f

        for (other in combatants) {
            if (!other.isAlive || other.teamId == bot.teamId || other.inPlane || other.parachuting) continue
            val d2 = distSq(bot.x, bot.z, other.x, other.z)
            if (d2 < cand1DistSq) {
                cand2 = cand1; cand2DistSq = cand1DistSq
                cand1 = other; cand1DistSq = d2
            } else if (d2 < cand2DistSq) {
                cand2 = other; cand2DistSq = d2
            }
        }

        var bestEnemy: Combatant? = null
        val candidates = if (cand2 != null) arrayOf(cand1!!, cand2) else if (cand1 != null) arrayOf(cand1) else emptyArray()
        for (c in candidates) {
            val d = sqrt(distSq(bot.x, bot.z, c.x, c.z)).coerceAtLeast(0.5f)
            val dx = (c.x - bot.x) / d
            val dy = ((c.y + 1.3f) - (bot.y + 1.4f)) / d
            val dz = (c.z - bot.z) / d
            val hitWorld = world.raycastWorld(bot.x, bot.y + 1.4f, bot.z, dx, dy, dz, d)
            if (hitWorld >= d - 1.2f) {
                bestEnemy = c
                break
            }
        }

        if (bestEnemy != null) {
            bot.aiState = BotAiState.ENGAGE
            bot.aiTargetEnemyId = bestEnemy.id
            if (rng.nextFloat() < 0.35f) bot.aiStrafeDir = -bot.aiStrafeDir
            return
        }

        // Look for nearby primary weapon if bot only has pistol
        if (bot.slots[0] == null) {
            val nearLoot = lootItems.firstOrNull {
                !it.pickedUp && it.type == LootType.WEAPON && distSq(bot.x, bot.z, it.x, it.z) < 42f * 42f
            }
            if (nearLoot != null) {
                bot.aiState = BotAiState.LOOTING
                bot.aiTargetX = nearLoot.x
                bot.aiTargetZ = nearLoot.z
                return
            }
        }

        bot.aiState = BotAiState.PATROL
        if (distSq(bot.x, bot.z, bot.aiTargetX, bot.aiTargetZ) < 36f || rng.nextFloat() < 0.25f) {
            val ang = rng.nextFloat() * 2f * PI.toFloat()
            val rad = rng.nextFloat() * stormRadius * 0.72f
            bot.aiTargetX = stormX + cos(ang) * rad
            bot.aiTargetZ = stormZ + sin(ang) * rad
        }
    }

    private fun executeBotMovementAndFire(bot: Combatant, dt: Float) {
        var moveX = 0f
        var moveZ = 0f
        var speed = 5.6f

        if (bot.aiState == BotAiState.ENGAGE) {
            val enemy = combatants.getOrNull(bot.aiTargetEnemyId)
            if (enemy != null && enemy.isAlive && !enemy.inPlane) {
                val dx = enemy.x - bot.x
                val dy = (enemy.y + 1.25f) - (bot.y + 1.45f)
                val dz = enemy.z - bot.z
                val horiz = sqrt(dx * dx + dz * dz).coerceAtLeast(0.5f)
                bot.yaw = atan2(dx, -dz)
                bot.pitch = atan2(dy, horiz).coerceIn(-0.6f, 0.6f)

                val idealDist = if (bot.slots[0]?.weapon?.category == WeaponCategory.SHOTGUN) 14f else 28f
                val fwdDir = if (horiz > idealDist) 0.7f else if (horiz < idealDist * 0.55f) -0.5f else 0f
                val rightX = cos(bot.yaw)
                val rightZ = sin(bot.yaw)
                moveX = (dx / horiz) * fwdDir + rightX * bot.aiStrafeDir * 0.65f
                moveZ = (dz / horiz) * fwdDir + rightZ * bot.aiStrafeDir * 0.65f
                speed = 5.2f

                // Fire in controlled bursts with slightly wider spread so player has fair gunfights
                if (bot.fireCooldown <= 0f && rng.nextFloat() < 0.68f) {
                    val savedAds = bot.isAds
                    bot.isAds = false
                    tryFireWeapon(bot)
                    bot.isAds = savedAds
                    bot.fireCooldown += 0.18f + rng.nextFloat() * 0.24f
                }
            } else {
                bot.aiState = BotAiState.PATROL
            }
        } else {
            val dx = bot.aiTargetX - bot.x
            val dz = bot.aiTargetZ - bot.z
            val d = sqrt(dx * dx + dz * dz)
            if (d > 1.2f) {
                moveX = dx / d
                moveZ = dz / d
                bot.yaw = atan2(moveX, -moveZ)
                speed = if (bot.aiState == BotAiState.SEEK_ZONE) 7.4f else 5.8f
            }
            if (bot.aiState == BotAiState.LOOTING) {
                tryPickLoot(bot, manualOnly = false)
            }
        }

        val mLen = sqrt(moveX * moveX + moveZ * moveZ)
        if (mLen > 0.05f) {
            bot.vx = (moveX / mLen) * speed
            bot.vz = (moveZ / mLen) * speed
            bot.stridePhase += dt * 8.0f
        } else {
            bot.vx = 0f
            bot.vz = 0f
        }

        val (rx, rz) = world.resolveHorizontalCollision(
            bot.x + bot.vx * dt,
            bot.y,
            bot.z + bot.vz * dt,
            0.46f,
            1.75f
        )
        bot.x = rx
        bot.z = rz
        bot.y = world.getFloorHeight(bot.x, bot.z)
    }

    private fun updateGrenades(dt: Float) {
        val iter = grenades.iterator()
        while (iter.hasNext()) {
            val g = iter.next()
            g.fuseTimer -= dt
            g.vy -= 20f * dt
            g.x += g.vx * dt
            g.y += g.vy * dt
            g.z += g.vz * dt

            val floorY = world.getFloorHeight(g.x, g.z)
            if (g.y <= floorY + 0.12f) {
                g.y = floorY + 0.12f
                g.vy = -g.vy * 0.35f
                g.vx *= 0.65f
                g.vz *= 0.65f
            }

            if (g.fuseTimer <= 0f) {
                val owner = combatants.getOrNull(g.ownerId)
                val blastRad = 9.5f
                for (c in combatants) {
                    if (!c.isAlive || c.inPlane) continue
                    val d = sqrt((c.x - g.x) * (c.x - g.x) + (c.y - g.y) * (c.y - g.y) + (c.z - g.z) * (c.z - g.z))
                    if (d <= blastRad) {
                        val dmg = 115f * (1f - d / blastRad)
                        applyDamage(c, dmg, owner, "M-Frag Grenade")
                    }
                }
                spawnExplosion(g.x, g.y, g.z, blastRad)
                for (k in 0 until 8) {
                    val ang = rng.nextFloat() * 2f * PI.toFloat()
                    val spd = 3f + rng.nextFloat() * 7f
                    spawnParticle(
                        g.x, g.y + 0.3f, g.z,
                        cos(ang) * spd, 4f + rng.nextFloat() * 6f, sin(ang) * spd,
                        0.45f, 0.55f, 1.0f, 0.50f, 0.12f
                    )
                }
                soundEngine?.playExplosion()
                iter.remove()
            }
        }
    }

    private fun updateEffects(dt: Float) {
        for (t in tracerPool) {
            if (!t.active) continue
            t.life -= dt
            if (t.life <= 0f) t.active = false
        }
        for (p in particlePool) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) {
                p.active = false
                continue
            }
            p.vy -= 14f * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
        }
        for (e in explosionPool) {
            if (!e.active) continue
            e.life -= dt
            if (e.life <= 0f) e.active = false
        }
    }

    private fun spawnTracer(sx: Float, sy: Float, sz: Float, ex: Float, ey: Float, ez: Float, isSniper: Boolean) {
        for (t in tracerPool) {
            if (!t.active) {
                t.active = true
                t.startX = sx; t.startY = sy; t.startZ = sz
                t.endX = ex; t.endY = ey; t.endZ = ez
                t.maxLife = if (isSniper) 0.12f else 0.08f
                t.life = t.maxLife
                t.isSniper = isSniper
                return
            }
        }
    }

    private fun spawnExplosion(x: Float, y: Float, z: Float, radius: Float) {
        if (distSq(x, z, player.x, player.z) < 28f * 28f) {
            explosionShakeTimer = 0.35f
        }
        for (e in explosionPool) {
            if (!e.active) {
                e.active = true
                e.x = x; e.y = y; e.z = z
                e.maxLife = 0.45f
                e.life = 0.45f
                e.radius = radius
                return
            }
        }
    }

    private fun spawnImpactBurst(x: Float, y: Float, z: Float, isBlood: Boolean) {
        if (distSq(x, z, player.x, player.z) > 85f * 85f) return
        val maxP = if (currentFps < 32) 2 else if (effectiveQuality == com.example.model.GraphicsQuality.LOW) 2 else 4
        for (i in 0 until maxP) {
            val vx = (rng.nextFloat() - 0.5f) * 5f
            val vy = 1.5f + rng.nextFloat() * 4f
            val vz = (rng.nextFloat() - 0.5f) * 5f
            if (isBlood) {
                spawnParticle(x, y, z, vx, vy, vz, 0.24f, 0.28f, 0.95f, 0.16f, 0.14f)
            } else {
                spawnParticle(x, y, z, vx, vy, vz, 0.26f, 0.22f, 0.96f, 0.78f, 0.36f)
            }
        }
    }

    private fun spawnParticle(
        x: Float, y: Float, z: Float,
        vx: Float, vy: Float, vz: Float,
        life: Float, scale: Float,
        r: Float, g: Float, b: Float
    ) {
        val cap = if (currentFps < 34) (effectiveQuality.maxParticles / 2).coerceAtLeast(8) else effectiveQuality.maxParticles
        var activeCount = 0
        var freeSlot: ImpactParticle? = null
        for (p in particlePool) {
            if (p.active) activeCount++ else if (freeSlot == null) freeSlot = p
        }
        if (activeCount >= cap || freeSlot == null) return
        freeSlot.active = true
        freeSlot.x = x; freeSlot.y = y; freeSlot.z = z
        freeSlot.vx = vx; freeSlot.vy = vy; freeSlot.vz = vz
        freeSlot.maxLife = life; freeSlot.life = life
        freeSlot.scale = scale
        freeSlot.r = r; freeSlot.g = g; freeSlot.b = b
    }

    fun reportFrameMetrics(fps: Int, elapsedSec: Float) {
        currentFps = fps
        if (!runtimeSettings.autoAdjustQuality) return
        if (fps in 1..27) {
            lowFpsDurationSec += elapsedSec
            if (lowFpsDurationSec >= 2.5f) {
                lowFpsDurationSec = 0f
                val downgraded = when (effectiveQuality) {
                    GraphicsQuality.HIGH -> GraphicsQuality.MEDIUM
                    GraphicsQuality.MEDIUM -> GraphicsQuality.LOW
                    GraphicsQuality.LOW -> GraphicsQuality.LOW
                }
                if (downgraded != effectiveQuality) {
                    effectiveQuality = downgraded
                    autoScaledDown = true
                }
            }
        } else {
            lowFpsDurationSec = max(0f, lowFpsDurationSec - elapsedSec * 0.5f)
        }
    }

    private fun checkMatchEnd() {
        if (!player.isAlive) {
            matchPhase = MatchPhase.ELIMINATED
            return
        }
        if (profile.selectedMode.isTraining) return

        val enemyAlive = combatants.count { it.isAlive && it.teamId != player.teamId }
        if (enemyAlive == 0) {
            matchPhase = MatchPhase.VICTORY
            finalPlacement = 1
            player.placement = 1
            soundEngine?.playVictory()
        }
    }

    fun getHudSnapshot(): HudSnapshot {
        synchronized(renderLock) {
            val aliveCount = combatants.count { it.isAlive }
            val activeSlot = player.activeWeaponSlot()
            val slotUis = player.slots.mapIndexedNotNull { idx, slot ->
                if (slot == null) null
                else WeaponSlotUi(
                    slotIndex = idx,
                    name = slot.weapon.name,
                    categoryLabel = slot.weapon.category.label,
                    magAmmo = slot.magAmmo,
                    reserveAmmo = slot.reserveAmmo,
                    attachmentCount = slot.attachments.size
                )
            }

            val nearbyLoot = if (!player.inPlane && !player.parachuting && player.drivingVehicleId == null) {
                lootItems.firstOrNull { !it.pickedUp && distSq(player.x, player.z, it.x, it.z) < 7.5f }
            } else null

            val lootLabel = nearbyLoot?.let { item ->
                when (item.type) {
                    LootType.WEAPON -> "Equip ${item.weaponDef?.name}"
                    LootType.AMMO -> "Ammo Pack (+${item.amount})"
                    LootType.ARMOR -> "Tactical Vest Lv.${item.armorLevel}"
                    LootType.MEDKIT -> "Medkit (+1)"
                    LootType.GRENADE -> "M-Frag Grenade"
                    LootType.ATTACHMENT -> item.attachment?.fullName
                }
            }

            val nearVehicle = !player.inPlane && !player.parachuting &&
                vehicles.any { it.driverId == null && it.hp > 0f && distSq(player.x, player.z, it.x, it.z) < 22f }

            val dxZone = player.x - stormX
            val dzZone = player.z - stormZ
            val outside = !player.inPlane && !profile.selectedMode.isTraining && (dxZone * dxZone + dzZone * dzZone > stormRadius * stormRadius)

            val dots = ArrayList<MiniMapDot>(32)
            for (c in combatants) {
                if (!c.isAlive || c.isPlayer || c.inPlane) continue
                if (c.teamId == player.teamId) {
                    dots.add(MiniMapDot(c.x, c.z, isAlly = true))
                } else if (c.muzzleFlashTimer > 0f || distSq(player.x, player.z, c.x, c.z) < 60f * 60f) {
                    dots.add(MiniMapDot(c.x, c.z, isEnemyFire = true))
                }
            }
            for (v in vehicles) {
                if (v.driverId == null) dots.add(MiniMapDot(v.x, v.z, isVehicle = true))
            }

            val isSniperAds = player.isAds && activeSlot?.weapon?.category == WeaponCategory.SNIPER

            return HudSnapshot(
                phase = matchPhase,
                aliveCount = aliveCount,
                totalCount = combatants.size,
                kills = player.kills,
                damageDealt = player.damageDealt,
                placement = if (matchPhase == MatchPhase.VICTORY) 1 else if (finalPlacement > 0) finalPlacement else aliveCount,
                survivalSec = matchTimeSec.toInt(),
                hp = player.hp,
                maxHp = player.maxHp,
                armor = player.armor,
                armorLevel = player.armorLevel,
                medkits = player.medkits,
                isHealing = player.healTimer > 0f,
                healProgress = if (player.healTimer > 0f) 1f - (player.healTimer / 2.0f) else 0f,
                isReloading = player.reloadTimer > 0f,
                reloadProgress = if (player.reloadTimer > 0f && player.reloadDuration > 0f) 1f - (player.reloadTimer / player.reloadDuration) else 0f,
                isCrouching = player.crouching,
                isProne = player.prone,
                isSprinting = player.sprinting,
                isAds = player.isAds,
                isSniperAds = isSniperAds,
                scopeZoomLabel = getScopeZoomLabel(),
                fireModeLabel = activeSlot?.fireMode?.shortLabel ?: "SNGL",
                isDriving = player.drivingVehicleId != null,
                activeSlot = player.activeSlotIndex,
                slotWeapons = slotUis,
                zonePhase = zonePhase,
                zoneTimerSec = zoneTimer.toInt().coerceAtLeast(0),
                isZoneShrinking = isZoneShrinking,
                outsideSafeZone = outside,
                safeZoneX = targetZoneX,
                safeZoneZ = targetZoneZ,
                safeZoneRadius = targetZoneRadius,
                stormX = stormX,
                stormZ = stormZ,
                stormRadius = stormRadius,
                playerX = player.x,
                playerZ = player.z,
                playerYaw = player.yaw,
                nearbyLootLabel = lootLabel,
                nearbyVehiclePrompt = nearVehicle,
                hitMarkerActive = hitMarkerTimer > 0f,
                damageTakenFlash = playerHitTakenTimer > 0f,
                killFeed = killFeed.toList(),
                mapDots = dots,
                planeSecondsLeft = planeTimer.toInt().coerceAtLeast(0),
                currentFps = currentFps,
                activeQualityLabel = effectiveQuality.shortLabel,
                autoScaledDown = autoScaledDown
            )
        }
    }

    private fun distSq(ax: Float, az: Float, bx: Float, bz: Float): Float {
        val dx = ax - bx
        val dz = az - bz
        return dx * dx + dz * dz
    }
}
