package com.example.gl

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.model.PetDef
import com.example.model.PetSpecies
import java.util.EnumMap
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object LobbyMeshBuilder {

    /**
     * Futuristic military hangar bay ribs, armored side walls, overhead gantry trusses,
     * and runway apron opening out toward the ocean & mountains (+Z).
     */
    fun buildHangarStructureMesh(): GlMesh {
        val acc = MeshAccumulator(8192)

        // 5 pairs of angled futuristic steel arch ribs & columns along Z = -4.5 .. +10.5
        val ribZs = floatArrayOf(-4.5f, -0.8f, 3.0f, 6.8f, 10.6f)
        for ((idx, rz) in ribZs.withIndex()) {
            val w = 7.4f
            val colH = 5.4f
            // Left vertical armored column + sloped buttress
            acc.addBox(-w - 0.65f, 0f, rz - 0.42f, -w, colH, rz + 0.42f, 0.16f, 0.19f, 0.24f)
            acc.addTaperedBox(-w + 0.35f, 0f, rz, 0.45f, 0.44f, 0.18f, 0.36f, 1.35f, 0.22f, 0.26f, 0.32f)
            // Right vertical armored column + sloped buttress
            acc.addBox(w, 0f, rz - 0.42f, w + 0.65f, colH, rz + 0.42f, 0.16f, 0.19f, 0.24f)
            acc.addTaperedBox(w - 0.35f, 0f, rz, 0.45f, 0.44f, 0.18f, 0.36f, 1.35f, 0.22f, 0.26f, 0.32f)

            // Overhead hangar roof truss beam
            acc.addBox(-w - 0.7f, colH, rz - 0.45f, w + 0.7f, colH + 0.62f, rz + 0.45f, 0.13f, 0.16f, 0.21f)
            // Upper ceiling wing gussets
            acc.addTaperedBox(-w + 1.1f, colH - 0.75f, rz, 0.22f, 0.32f, 1.35f, 0.36f, 0.78f, 0.19f, 0.23f, 0.28f)
            acc.addTaperedBox(w - 1.1f, colH - 0.75f, rz, 0.22f, 0.32f, 1.35f, 0.36f, 0.78f, 0.19f, 0.23f, 0.28f)

            // Longitudinal side wall armor panels between bays
            if (idx < ribZs.lastIndex) {
                val nextZ = ribZs[idx + 1]
                acc.addBox(-w - 0.55f, 0f, rz + 0.42f, -w - 0.25f, 3.8f, nextZ - 0.42f, 0.12f, 0.14f, 0.18f)
                acc.addBox(w + 0.25f, 0f, rz + 0.42f, w + 0.55f, 3.8f, nextZ - 0.42f, 0.12f, 0.14f, 0.18f)
                // Skylight roof slats
                acc.addBox(-w, colH + 0.50f, rz + 0.45f, -2.4f, colH + 0.68f, nextZ - 0.45f, 0.10f, 0.12f, 0.16f)
                acc.addBox(2.4f, colH + 0.50f, rz + 0.45f, w, colH + 0.68f, nextZ - 0.45f, 0.10f, 0.12f, 0.16f)
            }
        }

        // Tactical gear crates, weapon racks & hangar deck consoles along sides
        acc.addBox(-5.6f, 0f, 1.4f, -4.4f, 1.05f, 2.8f, 0.24f, 0.28f, 0.22f)
        acc.addBox(-5.3f, 1.05f, 1.6f, -4.6f, 1.55f, 2.3f, 0.32f, 0.35f, 0.28f)
        acc.addBox(4.5f, 0f, 1.8f, 5.7f, 0.92f, 3.2f, 0.20f, 0.23f, 0.29f)
        acc.addBox(4.7f, 0.92f, 2.0f, 5.4f, 1.48f, 2.7f, 0.14f, 0.18f, 0.22f)

        // Hangar bay front deck apron & cliff foundation overlooking ocean
        acc.addBox(-9.5f, -2.9f, 11.0f, 9.5f, -0.02f, 14.5f, 0.22f, 0.24f, 0.27f)
        acc.addBox(-9.5f, -0.02f, 13.8f, -3.5f, 0.42f, 14.4f, 0.30f, 0.32f, 0.35f)
        acc.addBox(3.5f, -0.02f, 13.8f, 9.5f, 0.42f, 14.4f, 0.30f, 0.32f, 0.35f)

        return acc.buildGlMesh()
    }

    /**
     * Glowing neon accents lining the hangar arches, apron edge, and overhead gantry.
     */
    fun buildHangarNeonMesh(): GlMesh {
        val acc = MeshAccumulator(2048)
        val ribZs = floatArrayOf(-0.8f, 3.0f, 6.8f, 10.6f)
        val w = 7.36f
        for ((idx, rz) in ribZs.withIndex()) {
            val isAmber = idx == ribZs.lastIndex
            val r = if (isAmber) 1.0f else 0.10f
            val g = if (isAmber) 0.62f else 0.88f
            val b = if (isAmber) 0.12f else 1.0f
            acc.addBox(-w - 0.04f, 0.3f, rz - 0.08f, -w + 0.04f, 5.3f, rz + 0.08f, r, g, b)
            acc.addBox(w - 0.04f, 0.3f, rz - 0.08f, w + 0.04f, 5.3f, rz + 0.08f, r, g, b)
            acc.addBox(-4.2f, 5.35f, rz - 0.08f, 4.2f, 5.44f, rz + 0.08f, r, g, b)
        }
        // Hangar threshold runway warning strips
        acc.addBox(-7.4f, 0.01f, 10.7f, -2.5f, 0.06f, 10.95f, 1.0f, 0.65f, 0.10f)
        acc.addBox(2.5f, 0.01f, 10.7f, 7.4f, 0.06f, 10.95f, 1.0f, 0.65f, 0.10f)
        return acc.buildGlMesh()
    }

    fun buildHangarFloorMesh(): GlMesh {
        val acc = MeshAccumulator(64)
        acc.addQuad(
            -8.2f, 0f, -8.5f,
            -8.2f, 0f, 11.2f,
            8.2f, 0f, 11.2f,
            8.2f, 0f, -8.5f,
            0f, 1f, 0f,
            0.13f, 0.16f, 0.21f
        )
        return acc.buildGlMesh()
    }

    fun buildCentralPodiumMesh(): GlMesh {
        val acc = MeshAccumulator(2048)
        acc.addCylinder(0f, 0.0f, 0f, 1.24f, 1.12f, 0.11f, 12, 0.15f, 0.18f, 0.24f)
        acc.addCylinder(0f, 0.11f, 0f, 1.06f, 1.02f, 0.04f, 12, 0.20f, 0.24f, 0.30f)
        acc.addCylinder(0f, 0.135f, 0f, 1.03f, 1.03f, 0.018f, 24, 1.0f, 0.72f, 0.16f)
        // Outer companion pet ring pad on the right-front edge
        acc.addCylinder(0.82f, 0.0f, -0.18f, 0.42f, 0.36f, 0.10f, 12, 0.16f, 0.22f, 0.28f)
        acc.addCylinder(0.82f, 0.10f, -0.18f, 0.36f, 0.36f, 0.015f, 12, 0.14f, 0.88f, 0.98f)
        return acc.buildGlMesh()
    }

    fun buildBillboardQuadMesh(): GlMesh {
        val acc = MeshAccumulator(64)
        acc.addQuad(-1f, -1f, 0f, 1f, -1f, 0f, 1f, 1f, 0f, -1f, 1f, 0f, 0f, 0f, -1f, 1f, 1f, 1f)
        acc.addQuad(1f, -1f, 0f, -1f, -1f, 0f, -1f, 1f, 0f, 1f, 1f, 0f, 0f, 0f, 1f, 1f, 1f, 1f)
        return acc.buildGlMesh()
    }

    /**
     * Scenic 3D island landmass, distant jagged mountains, palm/pine clusters, and beacon tower
     * visible through the hangar bay door.
     */
    fun buildIslandBackdropMesh(): GlMesh {
        val acc = MeshAccumulator(12000)

        // Central & flanking coastal island landforms rising out of ocean (y = -2.8)
        acc.addCylinder(0f, -2.9f, 82f, 52f, 44f, 4.4f, 16, 0.78f, 0.72f, 0.52f)
        acc.addCylinder(0f, 1.3f, 84f, 42f, 34f, 2.2f, 16, 0.22f, 0.50f, 0.24f)

        // Left & right archipelago islands
        acc.addCylinder(-58f, -2.9f, 96f, 32f, 24f, 5.2f, 12, 0.24f, 0.48f, 0.23f)
        acc.addCylinder(62f, -2.9f, 102f, 34f, 25f, 5.6f, 12, 0.22f, 0.46f, 0.22f)

        // Layered Mountain Peaks across horizon
        val peaks = arrayOf(
            floatArrayOf(-56f, 1.5f, 104f, 22f, 24f, 0.34f, 0.37f, 0.42f),
            floatArrayOf(-24f, 2.0f, 96f, 26f, 31f, 0.30f, 0.35f, 0.40f),
            floatArrayOf(12f, 2.2f, 106f, 30f, 36f, 0.33f, 0.37f, 0.43f),
            floatArrayOf(46f, 1.8f, 98f, 24f, 27f, 0.36f, 0.38f, 0.42f),
            floatArrayOf(76f, 1.2f, 114f, 22f, 22f, 0.34f, 0.36f, 0.40f)
        )
        for (p in peaks) {
            acc.addCylinder(p[0], p[1], p[2], p[3], 1.2f, p[4], 7, p[5], p[6], p[7])
            // Sunlit upper ridge cap
            acc.addCylinder(p[0], p[1] + p[4] * 0.62f, p[2], p[3] * 0.38f, 0.6f, p[4] * 0.39f, 7, 0.72f, 0.76f, 0.84f)
        }

        // Island Radar Outpost & Hangar Pier Silhouettes
        acc.addBox(-8f, 3.0f, 64f, -3f, 11.5f, 69f, 0.26f, 0.30f, 0.36f)
        acc.addBox(-9f, 11.5f, 63f, -2f, 12.6f, 70f, 0.92f, 0.56f, 0.14f)
        acc.addBox(14f, 3.0f, 70f, 22f, 8.2f, 77f, 0.24f, 0.28f, 0.32f)

        // Coastal greenery clusters along the shoreline
        for (i in -6..6) {
            val tx = i * 6.5f + (if (i % 2 == 0) 1.5f else -1.5f)
            val tz = 56f + abs(i) * 2.1f
            acc.addCylinder(tx, 1.8f, tz, 0.45f, 0.25f, 3.4f, 5, 0.36f, 0.24f, 0.14f)
            acc.addCylinder(tx, 4.2f, tz, 2.3f, 0.3f, 2.2f, 6, 0.14f, 0.45f, 0.20f, capped = false)
        }

        return acc.buildGlMesh()
    }

    fun buildOceanBackdropMesh(): GlMesh {
        val acc = MeshAccumulator(64)
        acc.addQuad(
            -210f, -2.8f, 11.5f,
            -210f, -2.8f, 230f,
            210f, -2.8f, 230f,
            210f, -2.8f, 11.5f,
            0f, 1f, 0f,
            0.08f, 0.50f, 0.68f
        )
        return acc.buildGlMesh()
    }

    /**
     * Sleek futuristic C-130/Valkyrie military drop aircraft for sky animation.
     */
    fun buildTransportAircraftMesh(): GlMesh {
        val acc = MeshAccumulator(1024)
        // Main fuselage along Z
        acc.addCylinder(0f, 0f, -4.5f, 1.15f, 1.35f, 9.0f, 10, 0.24f, 0.28f, 0.34f)
        // Nose cone
        acc.addCylinder(0f, 0.1f, -6.4f, 0.25f, 1.15f, 2.0f, 10, 0.18f, 0.22f, 0.28f)
        // Cockpit glass canopy
        acc.addBox(-0.62f, 0.72f, -5.2f, 0.62f, 1.25f, -3.5f, 0.14f, 0.78f, 0.96f)
        // Swept main wings
        acc.addBox(-8.5f, 0.55f, -1.0f, 8.5f, 0.92f, 1.6f, 0.20f, 0.24f, 0.30f)
        acc.addBox(-8.6f, 0.62f, -0.8f, -6.5f, 0.96f, 1.5f, 0.96f, 0.56f, 0.12f)
        acc.addBox(6.5f, 0.62f, -0.8f, 8.6f, 0.96f, 1.5f, 0.96f, 0.56f, 0.12f)
        // Tail stabilizer & vertical fin
        acc.addBox(-3.2f, 0.6f, 3.6f, 3.2f, 0.85f, 5.0f, 0.22f, 0.26f, 0.32f)
        acc.addBox(-0.22f, 0.8f, 3.4f, 0.22f, 3.1f, 5.2f, 0.94f, 0.56f, 0.12f)
        // Four glowing engine pods
        val engineXs = floatArrayOf(-5.2f, -2.9f, 2.9f, 5.2f)
        for (ex in engineXs) {
            acc.addBox(ex - 0.38f, 0.15f, -1.6f, ex + 0.38f, 0.75f, 0.6f, 0.15f, 0.18f, 0.22f)
            acc.addBox(ex - 0.26f, 0.25f, 0.58f, ex + 0.26f, 0.65f, 0.72f, 0.16f, 0.90f, 1.0f)
        }
        return acc.buildGlMesh()
    }

    /**
     * Animated parachute canopy + rigging + airborne drop unit for background sky.
     */
    fun buildAirborneParachuteMesh(): GlMesh {
        val acc = MeshAccumulator(1024)
        val segs = 10
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (2f * kotlin.math.PI.toFloat())
            val a1 = ((i + 1).toFloat() / segs) * (2f * kotlin.math.PI.toFloat())
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val col = if (i % 2 == 0) 1.0f else 0.72f
            acc.addTri(0f, 1.85f, 0f, c0 * 1.45f, 1.1f, s0 * 1.45f, c1 * 1.45f, 1.1f, s1 * 1.45f, 0f, 1f, 0f, col, col, col)
        }
        // Thin rigging struts + hanging operator/supply pod
        acc.addBox(-0.36f, 0.15f, -0.02f, -0.32f, 1.15f, 0.02f, 0.75f, 0.78f, 0.82f)
        acc.addBox(0.32f, 0.15f, -0.02f, 0.36f, 1.15f, 0.02f, 0.75f, 0.78f, 0.82f)
        acc.addBox(-0.22f, -0.22f, -0.18f, 0.22f, 0.22f, 0.18f, 0.22f, 0.26f, 0.32f)
        return acc.buildGlMesh()
    }
}

/**
 * Articulated 3D Pet Companion Renderer (Robo Shiba, Aero Falcon, Tactical Otter, Pyro Drake).
 */
class PetRigAssets {
    private val bodyMeshes = EnumMap<PetSpecies, GlMesh>(PetSpecies::class.java)
    private val wingMesh = buildWingMesh()
    private val tailMesh = buildTailMesh()

    private fun getBodyMesh(species: PetSpecies): GlMesh =
        bodyMeshes.getOrPut(species) { buildPetBodyMesh(species) }

    fun release() {
        bodyMeshes.values.forEach { it.release() }
        wingMesh.release()
        tailMesh.release()
    }

    fun drawPet(
        vpMatrix: FloatArray,
        modelMatrix: FloatArray,
        mvpMatrix: FloatArray,
        litMvpLoc: Int,
        litModelLoc: Int,
        litTintColorLoc: Int,
        litTintMixLoc: Int,
        litRoughnessLoc: Int,
        litMetallicLoc: Int,
        pet: PetDef,
        x: Float,
        y: Float,
        z: Float,
        yawDeg: Float,
        time: Float,
        mirrored: Boolean = false
    ) {
        val isFlying = pet.species == PetSpecies.SCOUT_FALCON || pet.species == PetSpecies.PYRO_DRAKE
        val bobY = if (isFlying) 0.56f + sin(time * 3.2f) * 0.10f else abs(sin(time * 3.8f)) * 0.04f
        val yawBob = sin(time * 1.4f) * 8f

        if (litRoughnessLoc >= 0) GLES30.glUniform1f(litRoughnessLoc, 0.42f)
        if (litMetallicLoc >= 0) GLES30.glUniform1f(litMetallicLoc, 0.26f)

        Matrix.setIdentityM(modelMatrix, 0)
        if (mirrored) {
            Matrix.scaleM(modelMatrix, 0, 1f, -1f, 1f)
        }
        Matrix.translateM(modelMatrix, 0, x, y + bobY, z)
        Matrix.rotateM(modelMatrix, 0, yawDeg + yawBob, 0f, 1f, 0f)

        val p = pet.primaryRgb
        GLES30.glUniform3f(litTintColorLoc, p[0], p[1], p[2])
        GLES30.glUniform1f(litTintMixLoc, 0.52f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(litMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(litModelLoc, 1, false, modelMatrix, 0)
        getBodyMesh(pet.species).draw()

        // Animated wings or wagging tail
        val a = pet.accentRgb
        GLES30.glUniform3f(litTintColorLoc, a[0], a[1], a[2])
        GLES30.glUniform1f(litTintMixLoc, 0.58f)

        if (isFlying) {
            val flap = sin(time * 8.5f) * 26f
            // Left Wing
            val wingMat = FloatArray(16)
            Matrix.translateM(wingMat, 0, modelMatrix, 0, -0.14f, 0.18f, 0f)
            Matrix.rotateM(wingMat, 0, flap, 0f, 0f, 1f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, wingMat, 0)
            GLES30.glUniformMatrix4fv(litMvpLoc, 1, false, mvpMatrix, 0)
            GLES30.glUniformMatrix4fv(litModelLoc, 1, false, wingMat, 0)
            wingMesh.draw()

            // Right Wing
            Matrix.translateM(wingMat, 0, modelMatrix, 0, 0.14f, 0.18f, 0f)
            Matrix.scaleM(wingMat, 0, -1f, 1f, 1f)
            Matrix.rotateM(wingMat, 0, flap, 0f, 0f, 1f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, wingMat, 0)
            GLES30.glUniformMatrix4fv(litMvpLoc, 1, false, mvpMatrix, 0)
            GLES30.glUniformMatrix4fv(litModelLoc, 1, false, wingMat, 0)
            wingMesh.draw()
        } else {
            val wag = sin(time * 7.5f) * 28f
            val tailMat = FloatArray(16)
            Matrix.translateM(tailMat, 0, modelMatrix, 0, 0f, 0.14f, 0.18f)
            Matrix.rotateM(tailMat, 0, wag, 0f, 1f, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, tailMat, 0)
            GLES30.glUniformMatrix4fv(litMvpLoc, 1, false, mvpMatrix, 0)
            GLES30.glUniformMatrix4fv(litModelLoc, 1, false, tailMat, 0)
            tailMesh.draw()
        }

        GLES30.glUniform1f(litTintMixLoc, 0f)
    }

    private fun buildPetBodyMesh(species: PetSpecies): GlMesh {
        val acc = MeshAccumulator(1024)
        when (species) {
            PetSpecies.ROBO_SHIBA -> {
                // Sitting cyber hound torso, legs, head, pointed ears, glowing visor
                acc.addTaperedBox(0f, 0.08f, 0.02f, 0.13f, 0.16f, 0.11f, 0.13f, 0.24f, 0.92f, 0.88f, 0.82f)
                acc.addBox(-0.11f, 0f, -0.14f, -0.05f, 0.16f, -0.08f, 0.26f, 0.28f, 0.34f)
                acc.addBox(0.05f, 0f, -0.14f, 0.11f, 0.16f, -0.08f, 0.26f, 0.28f, 0.34f)
                acc.addCylinder(0f, 0.30f, -0.04f, 0.11f, 0.10f, 0.15f, 8, 1.0f, 0.94f, 0.86f)
                acc.addBox(-0.055f, 0.31f, -0.17f, 0.055f, 0.37f, -0.10f, 0.96f, 0.94f, 0.90f) // Snout
                acc.addBox(-0.085f, 0.39f, -0.145f, 0.085f, 0.425f, -0.115f, 0.10f, 0.92f, 1.0f) // Cyber visor
                acc.addTaperedBox(-0.08f, 0.44f, -0.03f, 0.03f, 0.03f, 0.008f, 0.008f, 0.08f, 0.95f, 0.72f, 0.24f)
                acc.addTaperedBox(0.08f, 0.44f, -0.03f, 0.03f, 0.03f, 0.008f, 0.008f, 0.08f, 0.95f, 0.72f, 0.24f)
            }
            PetSpecies.SCOUT_FALCON -> {
                // Aerodynamic falcon-drone body, beak, tactical optics
                acc.addTaperedBox(0f, 0.06f, 0f, 0.09f, 0.14f, 0.13f, 0.16f, 0.22f, 0.84f, 0.88f, 0.94f)
                acc.addCylinder(0f, 0.26f, -0.06f, 0.09f, 0.07f, 0.13f, 8, 0.90f, 0.92f, 0.96f)
                acc.addTaperedBox(0f, 0.29f, -0.17f, 0.028f, 0.03f, 0.008f, 0.008f, 0.05f, 0.98f, 0.74f, 0.16f)
                acc.addBox(-0.075f, 0.32f, -0.13f, 0.075f, 0.355f, -0.09f, 0.14f, 0.90f, 1.0f)
            }
            PetSpecies.AQUA_OTTER -> {
                // Upright tactical otter with life-vest harness & visor
                acc.addCylinder(0f, 0.04f, 0f, 0.13f, 0.11f, 0.28f, 8, 0.85f, 0.88f, 0.92f)
                acc.addBox(-0.14f, 0.14f, -0.12f, 0.14f, 0.27f, 0.12f, 0.22f, 0.28f, 0.34f) // Tactical vest
                acc.addCylinder(0f, 0.31f, -0.02f, 0.105f, 0.095f, 0.13f, 8, 0.92f, 0.90f, 0.86f)
                acc.addBox(-0.075f, 0.36f, -0.125f, 0.075f, 0.40f, -0.095f, 0.18f, 0.92f, 0.65f)
            }
            PetSpecies.PYRO_DRAKE -> {
                // Armored mini-dragon with horned crest & molten core chest
                acc.addTaperedBox(0f, 0.05f, 0.02f, 0.11f, 0.15f, 0.14f, 0.16f, 0.24f, 0.92f, 0.82f, 0.78f)
                acc.addBox(-0.055f, 0.14f, -0.155f, 0.055f, 0.23f, -0.12f, 1.0f, 0.65f, 0.12f)
                acc.addCylinder(0f, 0.28f, -0.06f, 0.10f, 0.085f, 0.14f, 8, 0.95f, 0.86f, 0.80f)
                acc.addBox(-0.05f, 0.30f, -0.18f, 0.05f, 0.36f, -0.11f, 0.98f, 0.88f, 0.82f)
                acc.addTaperedBox(-0.07f, 0.41f, 0.01f, 0.025f, 0.025f, 0.008f, 0.008f, 0.11f, 1.0f, 0.82f, 0.16f)
                acc.addTaperedBox(0.07f, 0.41f, 0.01f, 0.025f, 0.025f, 0.008f, 0.008f, 0.11f, 1.0f, 0.82f, 0.16f)
            }
        }
        return acc.buildGlMesh()
    }

    private fun buildWingMesh(): GlMesh {
        val acc = MeshAccumulator(256)
        acc.addTaperedBox(-0.18f, -0.02f, 0.02f, 0.18f, 0.04f, 0.18f, 0.02f, 0.05f, 1f, 1f, 1f)
        acc.addBox(-0.34f, -0.01f, -0.04f, -0.02f, 0.03f, 0.10f, 0.92f, 0.94f, 0.96f)
        return acc.buildGlMesh()
    }

    private fun buildTailMesh(): GlMesh {
        val acc = MeshAccumulator(128)
        acc.addTaperedBox(0f, 0f, 0.08f, 0.035f, 0.035f, 0.018f, 0.018f, 0.20f, 1f, 1f, 1f)
        return acc.buildGlMesh()
    }
}
