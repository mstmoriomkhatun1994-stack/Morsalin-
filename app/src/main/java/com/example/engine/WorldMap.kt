package com.example.engine

import com.example.data.GameCatalog
import com.example.model.BattleMapConfig
import com.example.model.BattleMapId
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class WorldBox(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    val isRoof: Boolean = false
)

data class TreeProp(
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float,
    val height: Float
)

data class RockProp(
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float,
    val height: Float
)

data class VehicleSpawn(
    val x: Float,
    val z: Float,
    val yaw: Float
)

class WorldMap(val mapId: BattleMapId) {
    val config: BattleMapConfig = GameCatalog.getMap(mapId)
    val halfSize: Float = 200f

    val boxes = ArrayList<WorldBox>(620)
    val trees = ArrayList<TreeProp>(240)
    val rocks = ArrayList<RockProp>(110)
    val vehicleSpawns = ArrayList<VehicleSpawn>(12)
    val lootAnchors = ArrayList<Pair<Float, Float>>(160)
    val grassAnchors = ArrayList<FloatArray>(950)

    // Precomputed POI landmarks for tests & world builders
    val lakeCenterX: Float = -58f
    val lakeCenterZ: Float = -32f
    val tunnelCenterX: Float = 0f
    val tunnelMinZ: Float = -92f
    val tunnelMaxZ: Float = -62f

    init {
        generateWorldGeometry()
    }

    fun quadrantFor(x: Float, z: Float): Int {
        val right = if (x >= 0f) 1 else 0
        val south = if (z >= 0f) 2 else 0
        return right + south
    }

    private fun riverCenterZ(x: Float): Float {
        return 38f * sin(x * 0.022f) + 12f * cos(x * 0.048f)
    }

    private fun isBridgeAt(x: Float, z: Float): Boolean {
        val rz = riverCenterZ(x)
        val onBridgeX = abs(x) < 7.5f || abs(x - 86f) < 7.5f || abs(x + 86f) < 7.5f
        return onBridgeX && abs(z - rz) < 14f
    }

    private fun isInTunnelCorridor(x: Float, z: Float): Boolean {
        return abs(x - tunnelCenterX) < 5.6f && z >= tunnelMinZ - 4f && z <= tunnelMaxZ + 4f
    }

    fun isRoadAt(x: Float, z: Float): Boolean {
        val distSq = x * x + z * z
        if (distSq > 162f * 162f) return false
        val onMainNsRoad = abs(x) < 3.6f && abs(z) < 154f
        val onSideBridgeRoad = (abs(x - 86f) < 3.4f || abs(x + 86f) < 3.4f) && abs(z) < 118f
        val ewCenterZ = 18f * sin(x * 0.024f) - 24f
        val onEwRoad = abs(z - ewCenterZ) < 3.4f && abs(x) < 138f
        return onMainNsRoad || onSideBridgeRoad || onEwRoad
    }

    private fun isRoadCenterStripe(x: Float, z: Float): Boolean {
        if (abs(x) < 0.48f && ((z.toInt() and 7) < 4) && abs(z) < 152f) return true
        val ewCenterZ = 18f * sin(x * 0.024f) - 24f
        if (abs(z - ewCenterZ) < 0.48f && ((x.toInt() and 7) < 4) && abs(x) < 136f) return true
        return false
    }

    fun getHeight(x: Float, z: Float): Float {
        val distFromCenter = sqrt(x * x + z * z)
        val edgeFactor = ((distFromCenter - 158f) / 42f).coerceIn(0f, 1f)

        var h = when (mapId) {
            BattleMapId.EMERALD_ATOLL -> {
                5.6f +
                    4.4f * sin(x * 0.030f) * cos(z * 0.028f) +
                    3.2f * sin((x + z) * 0.052f) +
                    8.5f * expPeak(x, z, 78f, -84f, 36f) +
                    7.0f * expPeak(x, z, -86f, 76f, 34f) +
                    6.5f * expPeak(x, z, 0f, -77f, 26f) // Ridge over northern road tunnel
            }
            BattleMapId.CRIMSON_CANYON -> {
                7.2f +
                    7.2f * abs(sin(x * 0.026f + 0.5f) * cos(z * 0.024f)) +
                    4.2f * sin(x * 0.055f - z * 0.038f) +
                    9.5f * expPeak(x, z, -92f, -74f, 35f) +
                    6.8f * expPeak(x, z, 0f, -77f, 26f)
            }
            BattleMapId.FROSTBITE_PEAKS -> {
                6.8f +
                    9.2f * (0.5f + 0.5f * sin(x * 0.024f) * cos(z * 0.024f)) +
                    12.0f * expPeak(x, z, -76f, -88f, 38f) +
                    10.0f * expPeak(x, z, 84f, -76f, 34f) +
                    7.0f * expPeak(x, z, 0f, -77f, 26f)
            }
        }

        // Flatten pads gently near POIs for clean compound & airbase placement
        for (poi in config.pois) {
            val pd = sqrt((x - poi.x) * (x - poi.x) + (z - poi.z) * (z - poi.z))
            if (pd < 28f) {
                val blend = (1f - pd / 28f).coerceIn(0f, 1f)
                val targetPoiH = when (mapId) {
                    BattleMapId.EMERALD_ATOLL -> 5.8f
                    BattleMapId.CRIMSON_CANYON -> 7.4f
                    BattleMapId.FROSTBITE_PEAKS -> 7.8f
                }
                h = h * (1f - blend * 0.82f) + targetPoiH * (blend * 0.82f)
            }
        }

        // Carve scenic inland Lake basin
        val ldx = (x - lakeCenterX) / 24f
        val ldz = (z - lakeCenterZ) / 18f
        val lakeR = sqrt(ldx * ldx + ldz * ldz)
        if (lakeR < 1.25f) {
            val lakeCarve = ((1.25f - lakeR) / 1.25f).coerceIn(0f, 1f)
            val smoothLake = lakeCarve * lakeCarve * (3f - 2f * lakeCarve)
            h -= smoothLake * 9.5f
        }

        // Carve Road Tunnel pass smoothly through northern mountain ridge
        if (abs(x - tunnelCenterX) < 7.2f && z in (tunnelMinZ - 8f)..(tunnelMaxZ + 8f)) {
            val xBlend = (1f - (abs(x - tunnelCenterX) / 7.2f)).coerceIn(0f, 1f)
            val zEdge = min(
                ((z - (tunnelMinZ - 8f)) / 8f).coerceIn(0f, 1f),
                (((tunnelMaxZ + 8f) - z) / 8f).coerceIn(0f, 1f)
            )
            val passBlend = xBlend * zEdge
            val targetRoadY = when (mapId) {
                BattleMapId.EMERALD_ATOLL -> 5.6f
                BattleMapId.CRIMSON_CANYON -> 7.1f
                BattleMapId.FROSTBITE_PEAKS -> 7.4f
            }
            h = h * (1f - passBlend) + targetRoadY * passBlend
        }

        // Carve winding river channel
        val rz = riverCenterZ(x)
        val riverDist = abs(z - rz)
        if (riverDist < 13.5f && distFromCenter < 176f) {
            val carve = (1f - riverDist / 13.5f)
            val smoothCarve = carve * carve * (3f - 2f * carve)
            h -= smoothCarve * 6.8f
        }

        // Coastal cliffs & beaches dropoff to surrounding ocean
        h -= edgeFactor * edgeFactor * 13.8f
        return h
    }

    private fun expPeak(x: Float, z: Float, px: Float, pz: Float, radius: Float): Float {
        val dx = x - px
        val dz = z - pz
        val d2 = (dx * dx + dz * dz) / (radius * radius)
        return kotlin.math.exp(-d2)
    }

    fun getFloorHeight(x: Float, z: Float): Float {
        var h = getHeight(x, z)
        if (isBridgeAt(x, z)) {
            h = max(h, config.waterLevel + 1.45f)
        }
        return h
    }

    fun getTerrainNormal(x: Float, z: Float, out: FloatArray) {
        val e = 0.85f
        val hL = getHeight(x - e, z)
        val hR = getHeight(x + e, z)
        val hD = getHeight(x, z - e)
        val hU = getHeight(x, z + e)
        val nx = hL - hR
        val ny = 2f * e
        val nz = hD - hU
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
        out[0] = nx / len
        out[1] = ny / len
        out[2] = nz / len
    }

    fun getTerrainColor(x: Float, z: Float, height: Float, normalY: Float, out: FloatArray) {
        if (isBridgeAt(x, z)) {
            out[0] = 0.42f; out[1] = 0.42f; out[2] = 0.44f
            return
        }
        val wl = config.waterLevel
        if (height > wl + 0.65f && isRoadAt(x, z)) {
            if (isRoadCenterStripe(x, z)) {
                out[0] = 0.88f; out[1] = 0.72f; out[2] = 0.22f
            } else {
                out[0] = 0.23f; out[1] = 0.24f; out[2] = 0.27f
            }
            return
        }
        when {
            height < wl + 1.25f -> {
                out[0] = config.sandColor[0]
                out[1] = config.sandColor[1]
                out[2] = config.sandColor[2]
            }
            normalY < 0.79f || height > 15.2f -> {
                out[0] = config.rockColor[0]
                out[1] = config.rockColor[1]
                out[2] = config.rockColor[2]
            }
            else -> {
                val t = ((height - (wl + 1.25f)) / 10.5f).coerceIn(0f, 1f)
                out[0] = config.grassLow[0] + (config.grassHigh[0] - config.grassLow[0]) * t
                out[1] = config.grassLow[1] + (config.grassHigh[1] - config.grassLow[1]) * t
                out[2] = config.grassLow[2] + (config.grassHigh[2] - config.grassLow[2]) * t
            }
        }
    }

    private fun generateWorldGeometry() {
        val rng = Random(mapId.ordinal * 9173 + 42)

        // 1. Concrete Highway Bridges over river
        for (bx in listOf(-86f, 0f, 86f)) {
            val bz = riverCenterZ(bx)
            val deckY = config.waterLevel + 1.45f
            boxes.add(
                WorldBox(
                    minX = bx - 6.5f, minY = deckY - 0.6f, minZ = bz - 13.5f,
                    maxX = bx + 6.5f, maxY = deckY, maxZ = bz + 13.5f,
                    r = 0.36f, g = 0.37f, b = 0.40f, isRoof = true
                )
            )
            boxes.add(WorldBox(bx - 6.5f, deckY, bz - 13.5f, bx - 5.9f, deckY + 0.92f, bz + 13.5f, 0.30f, 0.32f, 0.35f))
            boxes.add(WorldBox(bx + 5.9f, deckY, bz - 13.5f, bx + 6.5f, deckY + 0.92f, bz + 13.5f, 0.30f, 0.32f, 0.35f))
        }

        // 2. Mountain Road Tunnel along Northern Highway (x=0, z in -92..-62)
        addRoadTunnel(tunnelCenterX, tunnelMinZ, tunnelMaxZ)

        // 3. POI Compounds: Military Base at idx 2, Industrial Warehouses at idx 0 & 4, Multi-Room Compounds at others
        for ((idx, poi) in config.pois.withIndex()) {
            when (idx) {
                2 -> addMilitaryBase(poi.x, poi.z, rng)
                0, 4 -> {
                    addWarehouse(poi.x - 8f, poi.z - 6f)
                    addSmallHouse(poi.x + 11f, poi.z + 6f, 8.8f, 8.4f, 4.1f, idx % 2 == 0)
                    addWatchtower(poi.x + 8f, poi.z - 11f)
                    lootAnchors.add(poi.x - 8f to poi.z - 6f)
                    lootAnchors.add(poi.x + 11f to poi.z + 6f)
                }
                else -> addCompound(poi.x, poi.z, idx, rng)
            }
            for (k in 0 until 3) {
                val cx = poi.x + (rng.nextFloat() - 0.5f) * 32f
                val cz = poi.z + (rng.nextFloat() - 0.5f) * 32f
                val cy = getHeight(cx, cz)
                if (cy > config.waterLevel + 1.2f && !isRoadAt(cx, cz)) {
                    boxes.add(
                        WorldBox(
                            cx - 1.2f, cy, cz - 0.7f,
                            cx + 1.2f, cy + 1.15f, cz + 0.7f,
                            0.55f, 0.46f, 0.30f
                        )
                    )
                    lootAnchors.add(cx + 1.8f to cz)
                }
            }
        }

        // 4. Abandoned Ancient Stone Ruins in forest clearings
        addAbandonedRuins(-54f, 44f)
        addAbandonedRuins(58f, -42f)

        // 5. Mid-field tactical bunkers & outpost houses
        val outpostCoords = listOf(
            -42f to -64f, 46f to -40f, -44f to 78f, 48f to 44f,
            -120f to 14f, 122f to -14f, 14f to -124f, -16f to 124f
        )
        for ((idx, pos) in outpostCoords.withIndex()) {
            val y = getHeight(pos.first, pos.second)
            if (y > config.waterLevel + 1.5f) {
                addSmallHouse(pos.first, pos.second, 8.2f, 7.8f, 3.9f, idx % 2 == 0)
                lootAnchors.add(pos.first to pos.second)
            }
        }

        // 6. Roadside tactical Jersey barriers
        for (rz in listOf(-116f, -54f, -16f, 48f, 102f)) {
            val sideX = if (rz.toInt() % 2 == 0) 4.4f else -4.4f
            val by = getHeight(sideX, rz)
            if (by > config.waterLevel + 1.0f && !isBridgeAt(sideX, rz)) {
                boxes.add(WorldBox(sideX - 0.35f, by, rz - 1.6f, sideX + 0.35f, by + 0.95f, rz + 1.6f, 0.56f, 0.56f, 0.54f))
            }
        }

        // 7. Vehicle spawns along roads, tunnel approaches & Military Base
        val vSpots = listOf(
            -55f to -48f, 52f to -45f, -48f to 52f, 68f to 68f,
            -3f to -34f, 3.5f to 36f, -86f to 16f, 86f to -18f,
            0f to -102f, 94f to 96f
        )
        for ((i, spot) in vSpots.withIndex()) {
            val h = getHeight(spot.first, spot.second)
            if (h > config.waterLevel + 1.0f) {
                vehicleSpawns.add(VehicleSpawn(spot.first, spot.second, i * 0.75f))
            }
        }

        // 8. Dense forest trees avoiding POIs, water, lake, tunnel, roads & buildings
        var attempts = 0
        while (trees.size < 220 && attempts < 1600) {
            attempts++
            val tx = (rng.nextFloat() * 2f - 1f) * 165f
            val tz = (rng.nextFloat() * 2f - 1f) * 165f
            val ty = getHeight(tx, tz)
            if (ty < config.waterLevel + 1.45f || ty > 17.5f) continue
            if (isNearBuilding(tx, tz, 4.8f)) continue
            if (isBridgeAt(tx, tz) || isRoadAt(tx, tz) || isInTunnelCorridor(tx, tz)) continue
            val scale = 0.78f + rng.nextFloat() * 0.85f
            trees.add(TreeProp(tx, ty, tz, 0.56f * scale, 5.6f * scale))
        }

        // 9. Coastal & mountain boulders
        attempts = 0
        while (rocks.size < 94 && attempts < 850) {
            attempts++
            val rx = (rng.nextFloat() * 2f - 1f) * 170f
            val rz = (rng.nextFloat() * 2f - 1f) * 170f
            val ry = getHeight(rx, rz)
            if (ry < config.waterLevel + 0.45f) continue
            if (isNearBuilding(rx, rz, 4.2f) || isRoadAt(rx, rz) || isInTunnelCorridor(rx, rz)) continue
            val rad = 1.2f + rng.nextFloat() * 1.85f
            rocks.add(RockProp(rx, ry, rz, rad, rad * 0.92f))
        }

        // 10. Instanced swaying grass tufts across island meadows
        attempts = 0
        while (grassAnchors.size < 920 && attempts < 3600) {
            attempts++
            val gx = (rng.nextFloat() * 2f - 1f) * 162f
            val gz = (rng.nextFloat() * 2f - 1f) * 162f
            val gy = getHeight(gx, gz)
            if (gy < config.waterLevel + 1.4f || gy > 14.8f) continue
            if (isRoadAt(gx, gz) || isNearBuilding(gx, gz, 2.2f) || isInTunnelCorridor(gx, gz)) continue
            val gScale = 0.75f + rng.nextFloat() * 0.70f
            grassAnchors.add(floatArrayOf(gx, gy - 0.05f, gz, gScale))
        }
    }

    private fun addRoadTunnel(cx: Float, minZ: Float, maxZ: Float) {
        val baseY = getHeight(cx, (minZ + maxZ) * 0.5f)
        if (baseY < config.waterLevel + 0.8f) return
        val innerHalfW = 4.2f
        val wallThick = 1.1f
        val clearH = 4.1f

        // Left & right reinforced concrete tunnel walls
        boxes.add(WorldBox(cx - innerHalfW - wallThick, baseY - 0.5f, minZ, cx - innerHalfW, baseY + clearH, maxZ, 0.38f, 0.40f, 0.43f))
        boxes.add(WorldBox(cx + innerHalfW, baseY - 0.5f, minZ, cx + innerHalfW + wallThick, baseY + clearH, maxZ, 0.38f, 0.40f, 0.43f))

        // Tunnel ceiling deck & hillside earth/rock cap (isRoof = true so vehicles/players walk under cleanly!)
        boxes.add(WorldBox(cx - innerHalfW - wallThick - 0.6f, baseY + clearH, minZ, cx + innerHalfW + wallThick + 0.6f, baseY + clearH + 1.2f, maxZ, 0.34f, 0.36f, 0.39f, isRoof = true))
        val rockC = config.rockColor
        boxes.add(WorldBox(cx - innerHalfW - wallThick - 1.2f, baseY + clearH + 1.2f, minZ + 1.5f, cx + innerHalfW + wallThick + 1.2f, baseY + clearH + 3.2f, maxZ - 1.5f, rockC[0], rockC[1], rockC[2], isRoof = true))

        // Portal warning stripes at North & South entrances
        boxes.add(WorldBox(cx - innerHalfW, baseY + clearH - 0.45f, minZ - 0.3f, cx + innerHalfW, baseY + clearH, minZ + 0.3f, 0.86f, 0.62f, 0.14f, isRoof = true))
        boxes.add(WorldBox(cx - innerHalfW, baseY + clearH - 0.45f, maxZ - 0.3f, cx + innerHalfW, baseY + clearH, maxZ + 0.3f, 0.86f, 0.62f, 0.14f, isRoof = true))

        // Supply loot inside tunnel
        lootAnchors.add(cx - 2.4f to (minZ + maxZ) * 0.5f)
        lootAnchors.add(cx + 2.4f to (minZ + maxZ) * 0.5f - 6f)
    }

    private fun addMilitaryBase(cx: Float, cz: Float, rng: Random) {
        val baseY = getHeight(cx, cz)
        if (baseY < config.waterLevel + 0.8f) return

        // Runway tarmac apron + yellow centerline dashes (roof/ground pads)
        boxes.add(WorldBox(cx - 18f, baseY - 0.4f, cz + 10f, cx + 18f, baseY + 0.06f, cz + 22f, 0.18f, 0.19f, 0.22f, isRoof = true))
        for (sx in listOf(-13f, -4f, 5f, 13f)) {
            boxes.add(WorldBox(cx + sx - 2.2f, baseY + 0.06f, cz + 15.7f, cx + sx + 2.2f, baseY + 0.09f, cz + 16.3f, 0.92f, 0.72f, 0.16f, isRoof = true))
        }

        // Open-Bay Military Aircraft Hangar
        val hx = cx - 6f
        val hz = cz - 5f
        val hy = getHeight(hx, hz)
        boxes.add(WorldBox(hx - 9.2f, hy - 0.4f, hz - 7.5f, hx + 9.2f, hy + 0.06f, hz + 7.5f, 0.30f, 0.32f, 0.35f, isRoof = true))
        boxes.add(WorldBox(hx - 9.2f, hy, hz - 7.5f, hx - 8.5f, hy + 5.6f, hz + 7.5f, 0.24f, 0.28f, 0.30f))
        boxes.add(WorldBox(hx + 8.5f, hy, hz - 7.5f, hx + 9.2f, hy + 5.6f, hz + 7.5f, 0.24f, 0.28f, 0.30f))
        boxes.add(WorldBox(hx - 9.5f, hy + 5.6f, hz - 7.8f, hx + 9.5f, hy + 6.2f, hz + 7.8f, 0.20f, 0.26f, 0.22f, isRoof = true))
        boxes.add(WorldBox(hx - 7.2f, hy + 6.2f, hz - 6.8f, hx + 7.2f, hy + 6.8f, hz + 6.8f, 0.16f, 0.22f, 0.19f, isRoof = true))
        // Supply crates inside hangar
        boxes.add(WorldBox(hx - 7.2f, hy, hz - 2.0f, hx - 5.4f, hy + 1.35f, hz + 0.6f, 0.32f, 0.40f, 0.24f))
        boxes.add(WorldBox(hx + 5.4f, hy, hz + 1.0f, hx + 7.2f, hy + 1.35f, hz + 3.4f, 0.46f, 0.38f, 0.24f))

        // Radar Control Tower
        val rx = cx + 13f
        val rz = cz - 7f
        val ry = getHeight(rx, rz)
        boxes.add(WorldBox(rx - 2.4f, ry, rz - 2.4f, rx - 1.7f, ry + 7.2f, rz - 1.7f, 0.28f, 0.31f, 0.35f))
        boxes.add(WorldBox(rx + 1.7f, ry, rz - 2.4f, rx + 2.4f, ry + 7.2f, rz - 1.7f, 0.28f, 0.31f, 0.35f))
        boxes.add(WorldBox(rx - 2.4f, ry, rz + 1.7f, rx - 1.7f, ry + 7.2f, rz + 2.4f, 0.28f, 0.31f, 0.35f))
        boxes.add(WorldBox(rx + 1.7f, ry, rz + 1.7f, rx + 2.4f, ry + 7.2f, rz + 2.4f, 0.28f, 0.31f, 0.35f))
        boxes.add(WorldBox(rx - 3.0f, ry + 7.0f, rz - 3.0f, rx + 3.0f, ry + 7.5f, rz + 3.0f, 0.34f, 0.38f, 0.42f, isRoof = true))
        boxes.add(WorldBox(rx - 0.5f, ry + 7.5f, rz - 0.5f, rx + 0.5f, ry + 9.2f, rz + 0.5f, 0.22f, 0.24f, 0.28f, isRoof = true))
        boxes.add(WorldBox(rx - 1.8f, ry + 8.6f, rz - 0.4f, rx + 1.8f, ry + 10.2f, rz + 0.4f, 0.72f, 0.76f, 0.80f, isRoof = true))

        // Barracks & Guard Watchtower
        addSmallHouse(cx - 14f, cz + 4f, 8.5f, 7.5f, 3.8f, false)
        addWatchtower(cx + 15f, cz + 6f)

        lootAnchors.add(hx to hz)
        lootAnchors.add(hx - 4f to hz + 3f)
        lootAnchors.add(cx - 14f to cz + 4f)
        lootAnchors.add(cx + (rng.nextFloat() - 0.5f) * 12f to cz + 14f)
    }

    private fun addWarehouse(cx: Float, cz: Float) {
        val baseY = getHeight(cx, cz)
        if (baseY < config.waterLevel + 0.8f) return
        val hw = 6.8f
        val hd = 5.6f
        val h = 4.9f
        val wallT = 0.45f

        // Foundation slab
        boxes.add(WorldBox(cx - hw - 0.2f, baseY - 0.6f, cz - hd - 0.2f, cx + hw + 0.2f, baseY + 0.05f, cz + hd + 0.2f, 0.34f, 0.36f, 0.38f, isRoof = true))
        // Side corrugated metal walls
        boxes.add(WorldBox(cx - hw, baseY, cz - hd, cx - hw + wallT, baseY + h, cz + hd, 0.30f, 0.38f, 0.46f))
        boxes.add(WorldBox(cx + hw - wallT, baseY, cz - hd, cx + hw, baseY + h, cz + hd, 0.30f, 0.38f, 0.46f))
        // Front & Back walls with wide 4.8m cargo bay openings
        for (zPos in listOf(cz - hd, cz + hd - wallT)) {
            boxes.add(WorldBox(cx - hw, baseY, zPos, cx - 2.4f, baseY + h, zPos + wallT, 0.28f, 0.35f, 0.42f))
            boxes.add(WorldBox(cx + 2.4f, baseY, zPos, cx + hw, baseY + h, zPos + wallT, 0.28f, 0.35f, 0.42f))
            boxes.add(WorldBox(cx - 2.4f, baseY + 3.4f, zPos, cx + 2.4f, baseY + h, zPos + wallT, 0.82f, 0.46f, 0.16f))
        }
        // Stepped industrial roof + skylight ridge
        boxes.add(WorldBox(cx - hw - 0.4f, baseY + h, cz - hd - 0.4f, cx + hw + 0.4f, baseY + h + 0.45f, cz + hd + 0.4f, 0.24f, 0.28f, 0.32f, isRoof = true))
        boxes.add(WorldBox(cx - hw * 0.6f, baseY + h + 0.45f, cz - hd * 0.6f, cx + hw * 0.6f, baseY + h + 0.85f, cz + hd * 0.6f, 0.42f, 0.46f, 0.50f, isRoof = true))
        // Interior cargo crates
        boxes.add(WorldBox(cx - 4.6f, baseY, cz - 1.5f, cx - 2.8f, baseY + 1.4f, cz + 0.5f, 0.60f, 0.44f, 0.22f))
        boxes.add(WorldBox(cx + 3.0f, baseY, cz - 0.8f, cx + 4.8f, baseY + 1.8f, cz + 1.2f, 0.26f, 0.44f, 0.30f))
    }

    private fun addAbandonedRuins(cx: Float, cz: Float) {
        val baseY = getHeight(cx, cz)
        if (baseY < config.waterLevel + 1.2f) return
        val sr = 0.48f; val sg = 0.47f; val sb = 0.42f
        // Crumbling mossy stone pillars & broken archway
        boxes.add(WorldBox(cx - 4.2f, baseY - 0.2f, cz - 3.6f, cx - 3.1f, baseY + 3.6f, cz - 2.5f, sr, sg, sb))
        boxes.add(WorldBox(cx + 3.1f, baseY - 0.2f, cz - 3.6f, cx + 4.2f, baseY + 3.6f, cz - 2.5f, sr, sg, sb))
        boxes.add(WorldBox(cx - 4.4f, baseY + 3.6f, cz - 3.7f, cx + 4.4f, baseY + 4.4f, cz - 2.4f, sr * 0.86f, sg * 0.92f, sb * 0.84f, isRoof = true))
        // Broken side perimeter walls
        boxes.add(WorldBox(cx - 5.2f, baseY - 0.2f, cz - 1.0f, cx - 4.4f, baseY + 1.7f, cz + 4.0f, sr * 0.9f, sg * 0.92f, sb * 0.88f))
        boxes.add(WorldBox(cx + 1.5f, baseY - 0.2f, cz + 2.8f, cx + 5.2f, baseY + 2.2f, cz + 3.6f, sr * 0.9f, sg * 0.92f, sb * 0.88f))
        boxes.add(WorldBox(cx - 1.2f, baseY - 0.1f, cz - 0.4f, cx + 1.2f, baseY + 0.9f, cz + 0.8f, 0.40f, 0.42f, 0.36f))
        lootAnchors.add(cx to cz + 1.2f)
    }

    private fun addWatchtower(wx: Float, wz: Float) {
        val ty = getHeight(wx, wz)
        if (ty <= config.waterLevel + 0.8f) return
        boxes.add(WorldBox(wx - 1.8f, ty, wz - 1.8f, wx - 1.2f, ty + 4.6f, wz - 1.2f, 0.34f, 0.36f, 0.40f))
        boxes.add(WorldBox(wx + 1.2f, ty, wz - 1.8f, wx + 1.8f, ty + 4.6f, wz - 1.2f, 0.34f, 0.36f, 0.40f))
        boxes.add(WorldBox(wx - 1.8f, ty, wz + 1.2f, wx - 1.2f, ty + 4.6f, wz + 1.8f, 0.34f, 0.36f, 0.40f))
        boxes.add(WorldBox(wx + 1.2f, ty, wz + 1.2f, wx + 1.8f, ty + 4.6f, wz + 1.8f, 0.34f, 0.36f, 0.40f))
        boxes.add(WorldBox(wx - 2.2f, ty + 4.4f, wz - 2.2f, wx + 2.2f, ty + 4.8f, wz + 2.2f, 0.48f, 0.38f, 0.26f, isRoof = true))
    }

    private fun addCompound(cx: Float, cz: Float, seedIdx: Int, rng: Random) {
        addSmallHouse(cx - 8f, cz - 6f, 9.2f, 8.2f, 4.1f, true)
        addSmallHouse(cx + 8.5f, cz + 5f, 8.2f, 9.2f, 3.9f, false)
        addWatchtower(cx + 6f, cz - 8f)
        lootAnchors.add(cx - 8f to cz - 6f)
        lootAnchors.add(cx + 8.5f to cz + 5f)
        lootAnchors.add(cx to cz)
        lootAnchors.add(cx + (rng.nextFloat() - 0.5f) * 10f to cz + (rng.nextFloat() - 0.5f) * 10f)
    }

    private fun addSmallHouse(cx: Float, cz: Float, w: Float, d: Float, h: Float, altColor: Boolean) {
        val baseY = getHeight(cx, cz)
        if (baseY < config.waterLevel + 0.8f) return
        val hw = w * 0.5f
        val hd = d * 0.5f
        val wallT = 0.45f
        val doorHalf = 1.35f

        val (wr, wg, wb) = when (mapId) {
            BattleMapId.EMERALD_ATOLL -> if (altColor) Triple(0.84f, 0.79f, 0.68f) else Triple(0.66f, 0.69f, 0.72f)
            BattleMapId.CRIMSON_CANYON -> if (altColor) Triple(0.80f, 0.57f, 0.40f) else Triple(0.68f, 0.48f, 0.36f)
            BattleMapId.FROSTBITE_PEAKS -> if (altColor) Triple(0.58f, 0.65f, 0.73f) else Triple(0.46f, 0.52f, 0.60f)
        }
        val (rr, rg, rb) = when (mapId) {
            BattleMapId.EMERALD_ATOLL -> Triple(0.68f, 0.30f, 0.22f)
            BattleMapId.CRIMSON_CANYON -> Triple(0.44f, 0.34f, 0.28f)
            BattleMapId.FROSTBITE_PEAKS -> Triple(0.26f, 0.34f, 0.45f)
        }

        // Concrete foundation pad + front porch step
        boxes.add(WorldBox(cx - hw - 0.2f, baseY - 0.8f, cz - hd - 0.2f, cx + hw + 0.2f, baseY + 0.05f, cz + hd + 0.2f, 0.38f, 0.40f, 0.42f, isRoof = true))
        boxes.add(WorldBox(cx - 1.5f, baseY - 0.4f, cz + hd + 0.2f, cx + 1.5f, baseY + 0.02f, cz + hd + 1.0f, 0.44f, 0.46f, 0.48f, isRoof = true))

        // Back wall with tactical window frame
        boxes.add(WorldBox(cx - hw, baseY, cz - hd, cx - 1.2f, baseY + h, cz - hd + wallT, wr, wg, wb))
        boxes.add(WorldBox(cx + 1.2f, baseY, cz - hd, cx + hw, baseY + h, cz - hd + wallT, wr, wg, wb))
        boxes.add(WorldBox(cx - 1.2f, baseY, cz - hd, cx + 1.2f, baseY + 1.15f, cz - hd + wallT, wr * 0.9f, wg * 0.9f, wb * 0.9f))
        boxes.add(WorldBox(cx - 1.2f, baseY + 2.55f, cz - hd, cx + 1.2f, baseY + h, cz - hd + wallT, wr, wg, wb))

        // Front wall (doorway + lintel)
        boxes.add(WorldBox(cx - hw, baseY, cz + hd - wallT, cx - doorHalf, baseY + h, cz + hd, wr, wg, wb))
        boxes.add(WorldBox(cx + doorHalf, baseY, cz + hd - wallT, cx + hw, baseY + h, cz + hd, wr, wg, wb))
        boxes.add(WorldBox(cx - doorHalf, baseY + 2.65f, cz + hd - wallT, cx + doorHalf, baseY + h, cz + hd, wr, wg, wb))

        // Left wall (side doorway + lintel)
        boxes.add(WorldBox(cx - hw, baseY, cz - hd, cx - hw + wallT, baseY + h, cz - doorHalf, wr, wg, wb))
        boxes.add(WorldBox(cx - hw, baseY, cz + doorHalf, cx - hw + wallT, baseY + h, cz + hd, wr, wg, wb))
        boxes.add(WorldBox(cx - hw, baseY + 2.65f, cz - doorHalf, cx - hw + wallT, baseY + h, cz + doorHalf, wr, wg, wb))

        // Right wall + interior tactical room partition wall
        boxes.add(WorldBox(cx + hw - wallT, baseY, cz - hd, cx + hw, baseY + h, cz + hd, wr, wg, wb))
        boxes.add(WorldBox(cx - 0.15f, baseY, cz - hd + wallT, cx + 0.15f, baseY + h, cz - 0.6f, wr * 0.85f, wg * 0.85f, wb * 0.85f))

        // Stepped pitched roof overhang + rooftop utility unit
        boxes.add(WorldBox(cx - hw - 0.45f, baseY + h, cz - hd - 0.45f, cx + hw + 0.45f, baseY + h + 0.40f, cz + hd + 0.45f, rr, rg, rb, isRoof = true))
        boxes.add(WorldBox(cx - hw * 0.72f, baseY + h + 0.40f, cz - hd * 0.72f, cx + hw * 0.72f, baseY + h + 0.76f, cz + hd * 0.72f, rr * 0.84f, rg * 0.84f, rb * 0.84f, isRoof = true))
        boxes.add(WorldBox(cx - 1.0f, baseY + h + 0.76f, cz - 0.8f, cx + 0.4f, baseY + h + 1.35f, cz + 0.5f, 0.42f, 0.45f, 0.48f, isRoof = true))
    }

    private fun isNearBuilding(x: Float, z: Float, margin: Float): Boolean {
        for (b in boxes) {
            if (x >= b.minX - margin && x <= b.maxX + margin && z >= b.minZ - margin && z <= b.maxZ + margin) {
                return true
            }
        }
        return false
    }

    fun resolveHorizontalCollision(x: Float, y: Float, z: Float, radius: Float, height: Float): Pair<Float, Float> {
        var nx = x.coerceIn(-halfSize + 2f, halfSize - 2f)
        var nz = z.coerceIn(-halfSize + 2f, halfSize - 2f)

        // Building wall AABBs
        for (b in boxes) {
            if (y + height <= b.minY + 0.1f || y >= b.maxY - 0.1f) continue
            val closestX = nx.coerceIn(b.minX, b.maxX)
            val closestZ = nz.coerceIn(b.minZ, b.maxZ)
            val dx = nx - closestX
            val dz = nz - closestZ
            val distSq = dx * dx + dz * dz
            if (distSq < radius * radius) {
                if (distSq > 0.0001f) {
                    val dist = sqrt(distSq)
                    val push = radius - dist
                    nx += (dx / dist) * push
                    nz += (dz / dist) * push
                } else {
                    val leftPen = abs(nx - b.minX)
                    val rightPen = abs(b.maxX - nx)
                    val topPen = abs(nz - b.minZ)
                    val botPen = abs(b.maxZ - nz)
                    val m = min(min(leftPen, rightPen), min(topPen, botPen))
                    when (m) {
                        leftPen -> nx = b.minX - radius
                        rightPen -> nx = b.maxX + radius
                        topPen -> nz = b.minZ - radius
                        else -> nz = b.maxZ + radius
                    }
                }
            }
        }

        // Tree trunks
        for (t in trees) {
            val dx = nx - t.x
            val dz = nz - t.z
            val minDist = radius + t.radius * 0.7f
            val d2 = dx * dx + dz * dz
            if (d2 < minDist * minDist && d2 > 0.0001f) {
                val d = sqrt(d2)
                val push = minDist - d
                nx += (dx / d) * push
                nz += (dz / d) * push
            }
        }

        // Boulders
        for (r in rocks) {
            if (y >= r.y + r.height) continue
            val dx = nx - r.x
            val dz = nz - r.z
            val minDist = radius + r.radius * 0.85f
            val d2 = dx * dx + dz * dz
            if (d2 < minDist * minDist && d2 > 0.0001f) {
                val d = sqrt(d2)
                val push = minDist - d
                nx += (dx / d) * push
                nz += (dz / d) * push
            }
        }

        return nx to nz
    }

    /**
     * Returns distance to nearest solid world hit (terrain, wall, rock, trunk) or maxDist if clear.
     */
    fun raycastWorld(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        maxDist: Float
    ): Float {
        var best = maxDist

        for (b in boxes) {
            val t = intersectRayBox(ox, oy, oz, dx, dy, dz, b)
            if (t in 0.05f..best) {
                best = t
            }
        }

        val step = 1.6f
        var dist = 0.8f
        while (dist < best) {
            val px = ox + dx * dist
            val py = oy + dy * dist
            val pz = oz + dz * dist
            if (py <= getFloorHeight(px, pz)) {
                best = dist
                break
            }
            dist += step
        }

        return best
    }

    private fun intersectRayBox(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        b: WorldBox
    ): Float {
        var tmin = 0f
        var tmax = Float.MAX_VALUE

        if (abs(dx) < 1e-6f) {
            if (ox < b.minX || ox > b.maxX) return -1f
        } else {
            val inv = 1f / dx
            var t1 = (b.minX - ox) * inv
            var t2 = (b.maxX - ox) * inv
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            tmin = max(tmin, t1)
            tmax = min(tmax, t2)
            if (tmin > tmax) return -1f
        }

        if (abs(dy) < 1e-6f) {
            if (oy < b.minY || oy > b.maxY) return -1f
        } else {
            val inv = 1f / dy
            var t1 = (b.minY - oy) * inv
            var t2 = (b.maxY - oy) * inv
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            tmin = max(tmin, t1)
            tmax = min(tmax, t2)
            if (tmin > tmax) return -1f
        }

        if (abs(dz) < 1e-6f) {
            if (oz < b.minZ || oz > b.maxZ) return -1f
        } else {
            val inv = 1f / dz
            var t1 = (b.minZ - oz) * inv
            var t2 = (b.maxZ - oz) * inv
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            tmin = max(tmin, t1)
            tmax = min(tmax, t2)
            if (tmin > tmax) return -1f
        }

        return tmin
    }
}
