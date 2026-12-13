package com.example

import com.example.engine.GameSimulation
import com.example.engine.MatchPhase
import com.example.engine.WorldMap
import com.example.model.BattleMapId
import com.example.model.GameMode
import com.example.model.GameSettings
import com.example.model.GraphicsQuality
import com.example.model.PlayerProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BattleRoyaleSimTest {

    @Test
    fun soloMatchSpawns50CombatantsAndStartsInPlane() {
        val profile = PlayerProfile(selectedMode = GameMode.SOLO, selectedMap = BattleMapId.EMERALD_ATOLL)
        val sim = GameSimulation(profile, WorldMap(profile.selectedMap))
        assertEquals(50, sim.combatants.size)
        assertEquals(MatchPhase.IN_PLANE, sim.matchPhase)
        assertTrue(sim.lootItems.isNotEmpty())
        assertTrue(sim.vehicles.isNotEmpty())
    }

    @Test
    fun ejectAndParachuteLandsIntoCombat() {
        val profile = PlayerProfile(selectedMode = GameMode.SOLO, selectedMap = BattleMapId.CRIMSON_CANYON)
        val sim = GameSimulation(profile, WorldMap(profile.selectedMap))
        sim.input.ejectPlaneRequested = true
        sim.step(0.05f)
        assertEquals(MatchPhase.PARACHUTING, sim.matchPhase)

        // Simulate descent to ground
        repeat(400) {
            sim.step(0.05f)
        }
        assertTrue(sim.player.grounded || sim.matchPhase == MatchPhase.COMBAT)
    }

    @Test
    fun trainingGroundAllowsImmediateMovementAndShooting() {
        val profile = PlayerProfile(selectedMode = GameMode.TRAINING, selectedMap = BattleMapId.FROSTBITE_PEAKS)
        val sim = GameSimulation(profile, WorldMap(profile.selectedMap))
        assertEquals(MatchPhase.COMBAT, sim.matchPhase)
        val startX = sim.player.x
        val startZ = sim.player.z
        val startAmmo = sim.player.activeWeaponSlot()!!.magAmmo

        sim.input.moveY = 1f
        sim.input.isFiring = true
        repeat(10) {
            sim.step(0.04f)
        }

        val movedDist = kotlin.math.hypot(sim.player.x - startX, sim.player.z - startZ)
        assertTrue("Expected player to move forward, moved $movedDist", movedDist > 0.5f)
        assertTrue("Expected ammo consumed", sim.player.activeWeaponSlot()!!.magAmmo < startAmmo)
    }

    @Test
    fun safeZoneShrinksAfterWaitTimer() {
        val profile = PlayerProfile(selectedMode = GameMode.SOLO, selectedMap = BattleMapId.EMERALD_ATOLL)
        val sim = GameSimulation(profile, WorldMap(profile.selectedMap))
        val initialRadius = sim.stormRadius
        sim.input.ejectPlaneRequested = true
        // Advance past zone 1 wait time (24s) into shrink phase
        repeat(700) {
            sim.step(0.05f)
        }
        assertTrue("Expected storm radius (${sim.stormRadius}) to shrink below $initialRadius", sim.stormRadius < initialRadius)
    }

    @Test
    fun objectPoolActivatesAndRecyclesTracersAndParticles() {
        val profile = PlayerProfile(selectedMode = GameMode.TRAINING, selectedMap = BattleMapId.EMERALD_ATOLL)
        val sim = GameSimulation(profile, WorldMap(profile.selectedMap))
        sim.combatants.filter { !it.isPlayer }.forEach { it.slots.fill(null) }
        sim.input.isFiring = true
        sim.step(0.04f)
        sim.input.isFiring = false
        assertTrue("Expected pooled tracer active after firing", sim.tracerPool.any { it.active })
        assertTrue("Expected pooled particle active after firing", sim.particlePool.any { it.active })

        // Step forward past tracer & particle lifetimes
        repeat(30) {
            sim.step(0.05f)
        }
        assertFalse("Expected pooled tracers recycled", sim.tracerPool.any { it.active })
        assertFalse("Expected pooled particles recycled", sim.particlePool.any { it.active })
    }

    @Test
    fun autoAdjustQualityDowngradesWhenFpsDrops() {
        val profile = PlayerProfile(
            selectedMode = GameMode.TRAINING,
            settings = GameSettings(graphicsQuality = GraphicsQuality.HIGH, autoAdjustQuality = true)
        )
        val sim = GameSimulation(profile, WorldMap(profile.selectedMap))
        assertEquals(GraphicsQuality.HIGH, sim.effectiveQuality)

        repeat(6) {
            sim.reportFrameMetrics(22, 0.5f)
        }
        assertEquals(GraphicsQuality.MEDIUM, sim.effectiveQuality)
        assertTrue(sim.autoScaledDown)

        repeat(6) {
            sim.reportFrameMetrics(20, 0.5f)
        }
        assertEquals(GraphicsQuality.LOW, sim.effectiveQuality)
    }

    @Test
    fun worldGeneratesRoadsAndGrassAnchorsAcrossMaps() {
        for (mapId in BattleMapId.entries) {
            val world = WorldMap(mapId)
            assertTrue("Expected grass anchors on $mapId", world.grassAnchors.isNotEmpty())
            assertTrue("Expected center road on $mapId", world.isRoadAt(0f, 0f))
        }
    }

    @Test
    fun proneStanceLowersEyeHeightAndSlowsMovementUntilJump() {
        val profile = PlayerProfile(selectedMode = GameMode.TRAINING, selectedMap = BattleMapId.EMERALD_ATOLL)
        val sim = GameSimulation(profile, WorldMap(profile.selectedMap))
        val standingEye = sim.getEyeOffsetY(sim.player)

        sim.input.proneToggleRequested = true
        sim.step(0.05f)
        assertTrue("Expected player prone", sim.player.prone)
        assertTrue("Expected prone eye height below standing", sim.getEyeOffsetY(sim.player) < standingEye - 0.8f)

        // Jump cancels prone stance
        sim.input.jumpRequested = true
        sim.step(0.05f)
        assertFalse("Expected jump to cancel prone", sim.player.prone)
    }

    @Test
    fun fireModeToggleAndScopeZoomCycleWorkProperly() {
        val profile = PlayerProfile(selectedMode = GameMode.TRAINING, selectedMap = BattleMapId.EMERALD_ATOLL)
        val sim = GameSimulation(profile, WorldMap(profile.selectedMap))
        val slot = sim.player.activeWeaponSlot()!!
        assertEquals(com.example.model.FireMode.AUTO, slot.fireMode)

        // Toggle AR fire mode from AUTO -> BURST -> SINGLE
        sim.input.fireModeToggleRequested = true
        sim.step(0.04f)
        assertEquals(com.example.model.FireMode.BURST, slot.fireMode)

        sim.input.fireModeToggleRequested = true
        sim.step(0.04f)
        assertEquals(com.example.model.FireMode.SINGLE, slot.fireMode)

        // Single fire consumes 1 shot even while held across steps
        val ammoBefore = slot.magAmmo
        sim.input.isFiring = true
        repeat(6) { sim.step(0.04f) }
        assertEquals("SINGLE fire mode should fire once per trigger press", ammoBefore - 1, slot.magAmmo)
        sim.input.isFiring = false

        // Cycle scope zoom: hip -> 2X -> 4X
        sim.input.scopeCycleRequested = true
        sim.step(0.04f)
        assertTrue(sim.player.isAds)
        assertEquals("2X", sim.getScopeZoomLabel())
        val fov2x = sim.getTargetFov()

        sim.input.scopeCycleRequested = true
        sim.step(0.04f)
        assertEquals("4X", sim.getScopeZoomLabel())
        assertTrue("Expected tighter FOV at 4X zoom", sim.getTargetFov() < fov2x)
    }

    @Test
    fun separateCameraAndAdsSensitivityAndAimAssistWork() {
        val profile = PlayerProfile(
            selectedMode = GameMode.TRAINING,
            settings = GameSettings(sensitivity = 2.0f, adsSensitivity = 0.5f, aimAssistEnabled = true)
        )
        val sim = GameSimulation(profile, WorldMap(profile.selectedMap))
        val startYaw = sim.player.yaw
        sim.applyCameraDelta(0.1f, 0f)
        val hipDelta = sim.player.yaw - startYaw
        assertEquals(0.2f, hipDelta, 0.001f)

        sim.player.isAds = true
        val adsStartYaw = sim.player.yaw
        sim.applyCameraDelta(0.1f, 0f)
        val adsDelta = sim.player.yaw - adsStartYaw
        assertEquals(0.05f, adsDelta, 0.001f)

        // Place an enemy slightly right of player's aim cone along clear highway sightline
        sim.combatants.filter { !it.isPlayer }.forEach { it.isAlive = false }
        val bot = sim.combatants.first { !it.isPlayer }
        bot.isAlive = true
        sim.player.x = 0f
        sim.player.z = 52f
        sim.player.y = sim.world.getFloorHeight(0f, 52f)
        sim.player.yaw = 0f
        sim.player.pitch = 0f

        bot.x = 1.2f
        bot.z = 34f
        bot.y = sim.world.getFloorHeight(bot.x, bot.z)

        sim.step(0.05f)
        assertTrue("Expected magnetic aim assist to nudge yaw toward enemy (${sim.player.yaw})", sim.player.yaw > 0.001f)
    }

    @Test
    fun catalogHas30UniqueCharactersWithDistinctStylesAndRarities() {
        val ops = com.example.data.GameCatalog.operators
        assertEquals(30, ops.size)
        assertEquals(30, ops.map { it.id }.toSet().size)
        assertEquals(30, ops.map { it.name }.toSet().size)

        // Common operators start unlocked; Rare/Epic/Legendary start locked by default
        val defaultProfile = PlayerProfile()
        val commonOps = ops.filter { it.rarity == com.example.model.CharacterRarity.COMMON }
        val lockedOps = ops.filter { it.rarity != com.example.model.CharacterRarity.COMMON }
        assertTrue(commonOps.isNotEmpty())
        assertTrue(lockedOps.isNotEmpty())
        assertTrue(commonOps.all { com.example.data.GameCatalog.isOperatorUnlocked(it, defaultProfile) })
        assertTrue(lockedOps.none { com.example.data.GameCatalog.isOperatorUnlocked(it, defaultProfile) })

        // Verify MORSALIN Legend and new characters exist with proper traits
        val legend = com.example.data.GameCatalog.getOperator("op_morsalin_legend")
        assertEquals("MORSALIN Legend", legend.name)
        assertEquals(com.example.model.CharacterRarity.LEGENDARY, legend.rarity)

        val valkyrie = com.example.data.GameCatalog.getOperator("op_crimson_valkyrie")
        assertEquals("Crimson Valkyrie", valkyrie.name)
        assertEquals(com.example.model.HairStyle.LONG_FLOW, valkyrie.defaultHairStyle)

        val jadeMonarch = com.example.data.GameCatalog.getOperator("op_jade_monarch")
        assertEquals("Jade Monarch", jadeMonarch.name)
        assertEquals(com.example.model.CharacterRarity.LEGENDARY, jadeMonarch.rarity)
    }

    @Test
    fun customCharacterAppearancePropagatesIntoSimulationAndVictoryDanceTicks() {
        val profile = PlayerProfile(
            selectedMode = GameMode.TRAINING,
            selectedOperatorId = "op_golden_samurai",
            unlockedOperatorIds = setOf("op_golden_samurai"),
            selectedHairStyle = com.example.model.HairStyle.SAMURAI_TOP_KNOT,
            selectedOutfitStyle = com.example.model.OutfitStyle.ROYAL_SAMURAI_ARMOR,
            selectedBackpackStyle = com.example.model.BackpackStyle.KATANA_SCABBARD,
            selectedAccessory = com.example.model.AccessoryStyle.HALO_EMBLEM,
            selectedHeadgear = com.example.model.HeadgearStyle.SAMURAI_CREST
        )
        val sim = GameSimulation(profile, WorldMap(profile.selectedMap))
        assertEquals("op_golden_samurai", sim.player.operatorId)
        assertEquals(com.example.model.HairStyle.SAMURAI_TOP_KNOT, sim.player.appearance.hairStyle)
        assertEquals(com.example.model.OutfitStyle.ROYAL_SAMURAI_ARMOR, sim.player.appearance.outfitStyle)
        assertEquals(com.example.model.BackpackStyle.KATANA_SCABBARD, sim.player.appearance.backpackStyle)
        assertEquals(com.example.model.VictoryDanceStyle.ROYAL_BOW, sim.player.appearance.operator.victoryDance)

        // Ensure bots span multiple distinct characters from the 30-character roster
        val botOperators = sim.combatants.filter { !it.isPlayer }.map { it.operatorId }.toSet()
        assertTrue("Expected bots to showcase diverse operators", botOperators.size >= 10)
    }

    @Test
    fun petCatalogAndRankedTiersAndMissionsWorkCorrectly() {
        val defaultProfile = PlayerProfile()
        val pets = com.example.data.GameCatalog.pets
        assertEquals(4, pets.size)
        val shiba = com.example.data.GameCatalog.getPet("pet_robo_shiba")!!
        val drake = com.example.data.GameCatalog.getPet("pet_pyro_drake")!!
        assertTrue(com.example.data.GameCatalog.isPetUnlocked(shiba, defaultProfile))
        assertFalse(com.example.data.GameCatalog.isPetUnlocked(drake, defaultProfile))

        // Rank Tier mapping & Ranked RP calculation
        assertEquals(com.example.model.RankTier.SILVER, com.example.model.RankTier.fromPoints(1200))
        assertEquals(com.example.model.RankTier.HEROIC, com.example.model.RankTier.fromPoints(2950))
        assertEquals(com.example.model.RankTier.GRANDMASTER, com.example.model.RankTier.fromPoints(3700))

        val rankedWinDelta = com.example.ui.GameViewModel.computeRankedDelta(
            com.example.model.MatchQueueType.RANKED,
            won = true,
            kills = 6
        )
        val classicDelta = com.example.ui.GameViewModel.computeRankedDelta(
            com.example.model.MatchQueueType.CLASSIC,
            won = true,
            kills = 6
        )
        assertTrue(rankedWinDelta >= 60)
        assertEquals(0, classicDelta)

        // Missions, Events & Mail rewards
        assertTrue(com.example.data.GameCatalog.missions.size >= 4)
        assertTrue(com.example.data.GameCatalog.events.isNotEmpty())
        assertTrue(com.example.data.GameCatalog.defaultMail.all { it.rewardCoins > 0 })
    }

    @Test
    fun openWorldHasInlandLakeTunnelMilitaryBaseAndQuadrants() {
        val world = WorldMap(BattleMapId.EMERALD_ATOLL)
        assertEquals(200f, world.halfSize, 0.01f)
        assertTrue("Expected rich world structures (${world.boxes.size})", world.boxes.size >= 180)
        assertTrue("Expected dense island forest (${world.trees.size})", world.trees.size >= 150)

        // Inland lake basin sits cleanly below water level
        val lakeBedY = world.getHeight(world.lakeCenterX, world.lakeCenterZ)
        assertTrue("Expected lake bed ($lakeBedY) below water level (${world.config.waterLevel})", lakeBedY < world.config.waterLevel)

        // Road tunnel has overhead roof slabs and allows unobstructed pass-through along Z
        val tunnelMidZ = (world.tunnelMinZ + world.tunnelMaxZ) * 0.5f
        val tunnelFloorY = world.getFloorHeight(world.tunnelCenterX, tunnelMidZ)
        val hasTunnelRoof = world.boxes.any { b ->
            b.isRoof &&
                world.tunnelCenterX in b.minX..b.maxX &&
                tunnelMidZ in b.minZ..b.maxZ &&
                b.minY > tunnelFloorY + 2.5f
        }
        assertTrue("Expected overhead tunnel roof slab above road pass", hasTunnelRoof)
        val resolved = world.resolveHorizontalCollision(
            x = world.tunnelCenterX,
            y = tunnelFloorY,
            z = tunnelMidZ,
            radius = 0.42f,
            height = 1.75f
        )
        assertEquals(world.tunnelCenterX, resolved.first, 0.05f)
        assertEquals(tunnelMidZ, resolved.second, 0.05f)

        // Structures & trees span all 4 quadrants for effective frustum culling
        val boxQuads = world.boxes.map { world.quadrantFor((it.minX + it.maxX) * 0.5f, (it.minZ + it.maxZ) * 0.5f) }.toSet()
        val treeQuads = world.trees.map { world.quadrantFor(it.x, it.z) }.toSet()
        assertEquals(setOf(0, 1, 2, 3), boxQuads)
        assertEquals(setOf(0, 1, 2, 3), treeQuads)
    }

    @Test
    fun dayAndSunsetLightingProduceDistinctShadersAndSettings() {
        val map = com.example.data.GameCatalog.getMap(BattleMapId.EMERALD_ATOLL)
        val day = com.example.data.GameCatalog.resolveLighting(map, com.example.model.TimeOfDay.DAY)
        val sunset = com.example.data.GameCatalog.resolveLighting(map, com.example.model.TimeOfDay.SUNSET)

        assertTrue("Sunset sky horizon should have warmer red bias than day", sunset.skyHorizon[0] > day.skyHorizon[0])
        assertTrue("Sunset sun elevation should be lower than noon/day", sunset.sunDir[1] < day.sunDir[1])
        assertTrue("Sunset sun color should carry warm amber hue", sunset.sunColor[0] > sunset.sunColor[2])

        val profile = PlayerProfile(
            selectedMode = GameMode.TRAINING,
            settings = GameSettings(timeOfDay = com.example.model.TimeOfDay.SUNSET)
        )
        val sim = GameSimulation(profile, WorldMap(profile.selectedMap))
        assertEquals(com.example.model.TimeOfDay.SUNSET, sim.runtimeSettings.timeOfDay)
    }
}
