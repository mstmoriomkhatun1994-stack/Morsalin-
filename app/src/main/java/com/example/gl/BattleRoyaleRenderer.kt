package com.example.gl

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.GameCatalog
import com.example.engine.Combatant
import com.example.engine.GameSimulation
import com.example.engine.LootType
import com.example.engine.MatchPhase
import com.example.model.GraphicsQuality
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

class BattleRoyaleRenderer(
    private val simulation: GameSimulation
) : GLSurfaceView.Renderer {

    private lateinit var litShader: ShaderProgram
    private lateinit var waterShader: ShaderProgram
    private lateinit var unlitShader: ShaderProgram
    private lateinit var skyShader: ShaderProgram
    private lateinit var grassShader: ShaderProgram
    private lateinit var particleShader: ShaderProgram
    private lateinit var shadowShader: ShaderProgram

    private lateinit var terrainMesh: GlMesh
    private lateinit var buildingChunks: List<WorldChunkMesh>
    private lateinit var foliageChunks: List<WorldChunkMesh>
    private lateinit var waterMesh: GlMesh
    private lateinit var skyQuad: GlMesh
    private lateinit var unitCube: GlMesh
    private lateinit var openCylinder: GlMesh
    private lateinit var parachuteMesh: GlMesh
    private lateinit var aircraftMesh: GlMesh
    private lateinit var characterRig: CharacterRigAssets

    private lateinit var grassInstancedMesh: InstancedMesh
    private lateinit var shadowInstancedMesh: InstancedMesh
    private lateinit var particleInstancedMesh: InstancedMesh

    private var groundTexId = 0
    private var buildingTexId = 0
    private var softShadowTexId = 0

    // Cached uniform locations
    private var litMvpLoc = -1
    private var litModelLoc = -1
    private var litDetailTexLoc = -1
    private var litUseTexLoc = -1
    private var litTexScaleLoc = -1
    private var litSunDirLoc = -1
    private var litSunColorLoc = -1
    private var litCamPosLoc = -1
    private var litFogColorLoc = -1
    private var litFogDensityLoc = -1
    private var litTintColorLoc = -1
    private var litTintMixLoc = -1
    private var litHitFlashLoc = -1
    private var litEnableSpecLoc = -1
    private var litRoughnessLoc = -1
    private var litMetallicLoc = -1

    private var unlitMvpLoc = -1
    private var unlitModelLoc = -1
    private var unlitColorAlphaLoc = -1
    private var unlitUseUniformLoc = -1
    private var unlitCamPosLoc = -1
    private var unlitFogColorLoc = -1
    private var unlitFogDensityLoc = -1

    private var waterMvpLoc = -1
    private var waterModelLoc = -1
    private var waterTimeLoc = -1
    private var waterQualityLoc = -1
    private var waterSunDirLoc = -1
    private var waterSunColorLoc = -1
    private var waterCamPosLoc = -1
    private var waterSkyTopLoc = -1
    private var waterSkyHorizonLoc = -1
    private var waterFogColorLoc = -1
    private var waterFogDensityLoc = -1

    private var skyTopLoc = -1
    private var skyHorizonLoc = -1
    private var skySunDirLoc = -1
    private var skySunColorLoc = -1
    private var skyFwdLoc = -1
    private var skyRightLoc = -1
    private var skyUpLoc = -1
    private var skyTanHalfFovLoc = -1
    private var skyAspectLoc = -1
    private var skyTimeLoc = -1
    private var skyCloudDetailLoc = -1

    private var grassVpLoc = -1
    private var grassTimeLoc = -1
    private var grassCamPosLoc = -1
    private var grassFogColorLoc = -1
    private var grassFogDensityLoc = -1
    private var grassTintLoc = -1

    private var shadowVpLoc = -1
    private var shadowTexLoc = -1

    private var partVpLoc = -1
    private var partRightLoc = -1
    private var partUpLoc = -1
    private var partUseSpriteLoc = -1

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val frustumPlanes = Array(6) { FloatArray(4) }

    private val maxGrassInstances = 750
    private val maxShadowInstances = 96
    private val maxParticleInstances = 96

    private val grassData = FloatArray(maxGrassInstances * 4)
    private val shadowData = FloatArray(maxShadowInstances * 4)
    private val particlePosScaleData = FloatArray(maxParticleInstances * 4)
    private val particleColorData = FloatArray(maxParticleInstances * 4)

    private val instFloatBuf: FloatBuffer =
        ByteBuffer.allocateDirect(maxGrassInstances * 4 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()

    private var aspectRatio = 16f / 9f
    private var lastFrameNanos = System.nanoTime()
    private var animTime = 0f
    private var fpsAccumTime = 0f
    private var fpsFrameCount = 0

    // Smoothed third-person camera state
    private var cameraInitialized = false
    private var camX = 0f
    private var camY = 30f
    private var camZ = 30f
    private var smoothEyeOffsetY = 1.50f
    private var smoothCamDist = 4.1f
    private var smoothShoulderX = 0.48f
    private var activeFovDeg = 60f
    private var camFwdX = 0f; private var camFwdY = 0f; private var camFwdZ = -1f
    private var camRightX = 1f; private var camRightY = 0f; private var camRightZ = 0f
    private var camUpX = 0f; private var camUpY = 1f; private var camUpZ = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)

        litShader = ShaderProgram(ShaderProgram.LIT_VERTEX, ShaderProgram.LIT_FRAGMENT)
        waterShader = ShaderProgram(ShaderProgram.WATER_VERTEX, ShaderProgram.WATER_FRAGMENT)
        unlitShader = ShaderProgram(ShaderProgram.UNLIT_VERTEX, ShaderProgram.UNLIT_FRAGMENT)
        skyShader = ShaderProgram(ShaderProgram.SKY_VERTEX, ShaderProgram.SKY_FRAGMENT)
        grassShader = ShaderProgram(ShaderProgram.INSTANCED_GRASS_VERTEX, ShaderProgram.INSTANCED_GRASS_FRAGMENT)
        particleShader = ShaderProgram(ShaderProgram.INSTANCED_PARTICLE_VERTEX, ShaderProgram.INSTANCED_PARTICLE_FRAGMENT)
        shadowShader = ShaderProgram(ShaderProgram.INSTANCED_SHADOW_VERTEX, ShaderProgram.INSTANCED_SHADOW_FRAGMENT)

        cacheUniformLocations()

        val quality = simulation.effectiveQuality
        groundTexId = TextureGenerator.createGroundDetailTexture(quality.textureSize)
        buildingTexId = TextureGenerator.createStructureMaterialTexture(quality.textureSize)
        softShadowTexId = TextureGenerator.createSoftRadialShadowTexture(64)

        terrainMesh = MeshBuilder.buildTerrainMesh(simulation.world, quality.terrainResolution)
        buildingChunks = MeshBuilder.buildWorldBuildingsQuadrants(simulation.world)
        foliageChunks = MeshBuilder.buildWorldFoliageQuadrants(simulation.world)
        waterMesh = MeshBuilder.buildWaterPlaneMesh(simulation.world)
        skyQuad = MeshBuilder.buildSkyQuad()
        unitCube = MeshBuilder.buildUnitCube()
        openCylinder = MeshBuilder.buildOpenCylinder(36)
        parachuteMesh = MeshBuilder.buildParachuteCanopy()
        aircraftMesh = LobbyMeshBuilder.buildTransportAircraftMesh()
        characterRig = CharacterRigAssets()

        grassInstancedMesh = MeshBuilder.buildInstancedGrassMesh(maxGrassInstances)
        shadowInstancedMesh = MeshBuilder.buildInstancedShadowMesh(maxShadowInstances)
        particleInstancedMesh = MeshBuilder.buildInstancedParticleMesh(maxParticleInstances)

        lastFrameNanos = System.nanoTime()
    }

    private fun cacheUniformLocations() {
        litMvpLoc = litShader.uniform("uMvp")
        litModelLoc = litShader.uniform("uModel")
        litDetailTexLoc = litShader.uniform("uDetailTex")
        litUseTexLoc = litShader.uniform("uUseTex")
        litTexScaleLoc = litShader.uniform("uTexScale")
        litSunDirLoc = litShader.uniform("uSunDir")
        litSunColorLoc = litShader.uniform("uSunColor")
        litCamPosLoc = litShader.uniform("uCameraPos")
        litFogColorLoc = litShader.uniform("uFogColor")
        litFogDensityLoc = litShader.uniform("uFogDensity")
        litTintColorLoc = litShader.uniform("uTintColor")
        litTintMixLoc = litShader.uniform("uTintMix")
        litHitFlashLoc = litShader.uniform("uHitFlash")
        litEnableSpecLoc = litShader.uniform("uEnableSpecular")
        litRoughnessLoc = litShader.uniform("uRoughness")
        litMetallicLoc = litShader.uniform("uMetallic")

        unlitMvpLoc = unlitShader.uniform("uMvp")
        unlitModelLoc = unlitShader.uniform("uModel")
        unlitColorAlphaLoc = unlitShader.uniform("uColorAlpha")
        unlitUseUniformLoc = unlitShader.uniform("uUseUniformColor")
        unlitCamPosLoc = unlitShader.uniform("uCameraPos")
        unlitFogColorLoc = unlitShader.uniform("uFogColor")
        unlitFogDensityLoc = unlitShader.uniform("uFogDensity")

        waterMvpLoc = waterShader.uniform("uMvp")
        waterModelLoc = waterShader.uniform("uModel")
        waterTimeLoc = waterShader.uniform("uTime")
        waterQualityLoc = waterShader.uniform("uQuality")
        waterSunDirLoc = waterShader.uniform("uSunDir")
        waterSunColorLoc = waterShader.uniform("uSunColor")
        waterCamPosLoc = waterShader.uniform("uCameraPos")
        waterSkyTopLoc = waterShader.uniform("uSkyTop")
        waterSkyHorizonLoc = waterShader.uniform("uSkyHorizon")
        waterFogColorLoc = waterShader.uniform("uFogColor")
        waterFogDensityLoc = waterShader.uniform("uFogDensity")

        skyTopLoc = skyShader.uniform("uSkyTop")
        skyHorizonLoc = skyShader.uniform("uSkyHorizon")
        skySunDirLoc = skyShader.uniform("uSunDir")
        skySunColorLoc = skyShader.uniform("uSunColor")
        skyFwdLoc = skyShader.uniform("uCamForward")
        skyRightLoc = skyShader.uniform("uCamRight")
        skyUpLoc = skyShader.uniform("uCamUp")
        skyTanHalfFovLoc = skyShader.uniform("uTanHalfFov")
        skyAspectLoc = skyShader.uniform("uAspect")
        skyTimeLoc = skyShader.uniform("uTime")
        skyCloudDetailLoc = skyShader.uniform("uCloudDetail")

        grassVpLoc = grassShader.uniform("uVp")
        grassTimeLoc = grassShader.uniform("uTime")
        grassCamPosLoc = grassShader.uniform("uCameraPos")
        grassFogColorLoc = grassShader.uniform("uFogColor")
        grassFogDensityLoc = grassShader.uniform("uFogDensity")
        grassTintLoc = grassShader.uniform("uGrassTint")

        shadowVpLoc = shadowShader.uniform("uVp")
        shadowTexLoc = shadowShader.uniform("uShadowTex")

        partVpLoc = particleShader.uniform("uVp")
        partRightLoc = particleShader.uniform("uCamRight")
        partUpLoc = particleShader.uniform("uCamUp")
        partUseSpriteLoc = particleShader.uniform("uUseSprite")
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        aspectRatio = width.toFloat() / height.coerceAtLeast(1).toFloat()
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNanos) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastFrameNanos = now
        animTime += dt

        fpsAccumTime += dt
        fpsFrameCount++
        if (fpsAccumTime >= 0.5f) {
            val fps = (fpsFrameCount / fpsAccumTime).toInt().coerceIn(1, 120)
            simulation.reportFrameMetrics(fps, fpsAccumTime)
            fpsAccumTime = 0f
            fpsFrameCount = 0
        }

        if (simulation.runtimeSettings.targetFps <= 30 && dt < 0.030f) {
            Thread.sleep(((0.032f - dt) * 1000f).toLong().coerceAtLeast(1L))
        }

        simulation.step(dt)

        val mapCfg = simulation.world.config
        val lighting = GameCatalog.resolveLighting(mapCfg, simulation.runtimeSettings.timeOfDay)
        val quality = simulation.effectiveQuality
        val drawDist = quality.drawDistance
        val fogDensity = when (quality) {
            GraphicsQuality.LOW -> 0.0048f
            GraphicsQuality.MEDIUM -> 0.0034f
            GraphicsQuality.HIGH -> 0.0024f
        }

        GLES30.glClearColor(lighting.skyHorizon[0], lighting.skyHorizon[1], lighting.skyHorizon[2], 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        synchronized(simulation.renderLock) {
            setupSmoothCamera(drawDist, dt)
            extractFrustumPlanes(vpMatrix)

            // 1. Procedural Skybox & Clouds
            GLES30.glDisable(GLES30.GL_DEPTH_TEST)
            GLES30.glDisable(GLES30.GL_CULL_FACE)
            skyShader.use()
            GLES30.glUniform3fv(skyTopLoc, 1, lighting.skyTop, 0)
            GLES30.glUniform3fv(skyHorizonLoc, 1, lighting.skyHorizon, 0)
            GLES30.glUniform3fv(skySunDirLoc, 1, lighting.sunDir, 0)
            GLES30.glUniform3fv(skySunColorLoc, 1, lighting.sunColor, 0)
            GLES30.glUniform3f(skyFwdLoc, camFwdX, camFwdY, camFwdZ)
            GLES30.glUniform3f(skyRightLoc, camRightX, camRightY, camRightZ)
            GLES30.glUniform3f(skyUpLoc, camUpX, camUpY, camUpZ)
            GLES30.glUniform1f(skyTanHalfFovLoc, tan(Math.toRadians((activeFovDeg * 0.5).toDouble())).toFloat())
            GLES30.glUniform1f(skyAspectLoc, aspectRatio)
            GLES30.glUniform1f(skyTimeLoc, animTime)
            GLES30.glUniform1f(skyCloudDetailLoc, if (quality == GraphicsQuality.LOW) 0f else 1f)
            skyQuad.draw()
            GLES30.glEnable(GLES30.GL_DEPTH_TEST)
            GLES30.glEnable(GLES30.GL_CULL_FACE)

            // 2. PBR-Lite World Geometry
            litShader.use()
            GLES30.glUniform3fv(litSunDirLoc, 1, lighting.sunDir, 0)
            GLES30.glUniform3fv(litSunColorLoc, 1, lighting.sunColor, 0)
            GLES30.glUniform3f(litCamPosLoc, camX, camY, camZ)
            GLES30.glUniform3fv(litFogColorLoc, 1, lighting.fogColor, 0)
            GLES30.glUniform1f(litFogDensityLoc, fogDensity)
            GLES30.glUniform1f(litTintMixLoc, 0f)
            GLES30.glUniform1f(litHitFlashLoc, 0f)
            GLES30.glUniform1f(litEnableSpecLoc, if (quality == GraphicsQuality.LOW) 0f else 1f)

            Matrix.setIdentityM(modelMatrix, 0)

            // Terrain (matte ground, high roughness)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, groundTexId)
            GLES30.glUniform1i(litDetailTexLoc, 0)
            GLES30.glUniform1f(litUseTexLoc, 1f)
            GLES30.glUniform1f(litTexScaleLoc, 0.28f)
            GLES30.glUniform1f(litRoughnessLoc, 0.88f)
            GLES30.glUniform1f(litMetallicLoc, 0.02f)
            drawMeshLit(terrainMesh)

            // Buildings & Military Base (quadrant frustum & distance culled)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, buildingTexId)
            GLES30.glUniform1f(litTexScaleLoc, 0.52f)
            GLES30.glUniform1f(litRoughnessLoc, 0.76f)
            GLES30.glUniform1f(litMetallicLoc, 0.08f)
            for (chunk in buildingChunks) {
                val maxR = drawDist + chunk.radius
                if (distSqToCam(chunk.centerX, chunk.centerZ) > maxR * maxR) continue
                if (!isSphereInFrustum(chunk.centerX, chunk.centerY, chunk.centerZ, chunk.radius)) continue
                drawMeshLit(chunk.mesh)
            }

            // Foliage & rocks (quadrant frustum & distance culled)
            GLES30.glUniform1f(litUseTexLoc, 0f)
            GLES30.glUniform1f(litRoughnessLoc, 0.84f)
            GLES30.glUniform1f(litMetallicLoc, 0.0f)
            for (chunk in foliageChunks) {
                val maxR = drawDist + chunk.radius
                if (distSqToCam(chunk.centerX, chunk.centerZ) > maxR * maxR) continue
                if (!isSphereInFrustum(chunk.centerX, chunk.centerY, chunk.centerZ, chunk.radius)) continue
                drawMeshLit(chunk.mesh)
            }

            // 3. Vehicles (metallic armor & paint)
            GLES30.glUniform1f(litRoughnessLoc, 0.30f)
            GLES30.glUniform1f(litMetallicLoc, 0.65f)
            for (v in simulation.vehicles) {
                if (distSqToCam(v.x, v.z) > drawDist * drawDist) continue
                if (!isSphereInFrustum(v.x, v.y + 0.8f, v.z, 2.8f)) continue
                drawVehicle(v.x, v.y, v.z, v.yaw, v.wheelAngle, v.colorR, v.colorG, v.colorB)
            }

            // 4. Drop Plane
            if (simulation.matchPhase == MatchPhase.IN_PLANE || simulation.matchTimeSec < 14f) {
                if (isSphereInFrustum(simulation.planeX, simulation.planeY, simulation.planeZ, 12f)) {
                    drawDropPlane(simulation.planeX, simulation.planeY, simulation.planeZ, simulation.planeYaw)
                }
            }

            // 5. Loot Pickups
            GLES30.glUniform1f(litRoughnessLoc, 0.38f)
            GLES30.glUniform1f(litMetallicLoc, 0.45f)
            for (item in simulation.lootItems) {
                if (item.pickedUp || distSqToCam(item.x, item.z) > 105f * 105f) continue
                if (!isSphereInFrustum(item.x, item.y + 0.5f, item.z, 1.2f)) continue
                val bob = sin(animTime * 3.2f + item.id) * 0.14f
                val (lr, lg, lb) = when (item.type) {
                    LootType.WEAPON -> Triple(1.0f, 0.62f, 0.08f)
                    LootType.AMMO -> Triple(0.95f, 0.85f, 0.25f)
                    LootType.ARMOR -> Triple(0.18f, 0.68f, 1.0f)
                    LootType.MEDKIT -> Triple(0.18f, 0.92f, 0.42f)
                    LootType.GRENADE -> Triple(0.95f, 0.26f, 0.24f)
                    LootType.ATTACHMENT -> Triple(0.75f, 0.45f, 1.0f)
                }
                val size = if (item.fromKillBox) 0.72f else 0.46f
                drawBoxTransformed(
                    item.x, item.y + 0.45f + bob, item.z,
                    yawDeg = (animTime * 65f + item.id * 25f) % 360f,
                    sx = size, sy = size * 0.65f, sz = size,
                    r = lr, g = lg, b = lb
                )
            }

            // 6. Grenades
            for (g in simulation.grenades) {
                if (isSphereInFrustum(g.x, g.y, g.z, 0.8f)) {
                    drawBoxTransformed(g.x, g.y, g.z, animTime * 220f, 0.26f, 0.26f, 0.26f, 0.22f, 0.55f, 0.22f)
                }
            }

            // 7. Articulated 3D Combatants with 3-Tier Distance LOD
            val playerTeam = simulation.player.teamId
            for (c in simulation.combatants) {
                if (c.inPlane) continue
                if (!c.isAlive && c.deathTimer <= 0f) continue
                if (c.drivingVehicleId != null) continue
                val dSq = distSqToCam(c.x, c.z)
                if (dSq > drawDist * drawDist) continue
                if (!isSphereInFrustum(c.x, c.y + 1.0f, c.z, 2.2f)) continue
                val lowLod = dSq >= 62f * 62f
                val medLod = !lowLod && dSq >= 26f * 26f
                drawCombatant(c, isEnemy = c.teamId != playerTeam, lowDetailLod = lowLod, mediumDetailLod = medLod)
            }

            // 8. Instanced Swaying Grass
            if (quality.grassCount > 0) {
                drawInstancedGrass(quality, mapCfg.grassHigh, fogDensity, lighting.fogColor)
            }

            // 9. Translucent Layer
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
            GLES30.glDepthMask(false)
            GLES30.glDisable(GLES30.GL_CULL_FACE)

            waterShader.use()
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(waterMvpLoc, 1, false, mvpMatrix, 0)
            GLES30.glUniformMatrix4fv(waterModelLoc, 1, false, modelMatrix, 0)
            GLES30.glUniform1f(waterTimeLoc, animTime)
            GLES30.glUniform1f(waterQualityLoc, if (quality.enableWaterReflections) 1f else 0f)
            GLES30.glUniform3fv(waterSunDirLoc, 1, lighting.sunDir, 0)
            GLES30.glUniform3fv(waterSunColorLoc, 1, lighting.sunColor, 0)
            GLES30.glUniform3f(waterCamPosLoc, camX, camY, camZ)
            GLES30.glUniform3fv(waterSkyTopLoc, 1, lighting.skyTop, 0)
            GLES30.glUniform3fv(waterSkyHorizonLoc, 1, lighting.skyHorizon, 0)
            GLES30.glUniform3fv(waterFogColorLoc, 1, lighting.fogColor, 0)
            GLES30.glUniform1f(waterFogDensityLoc, fogDensity)
            waterMesh.draw()

            if (quality.enableShadows) {
                drawInstancedSoftShadows()
            }

            unlitShader.use()
            GLES30.glUniform3f(unlitCamPosLoc, camX, camY, camZ)
            GLES30.glUniform3fv(unlitFogColorLoc, 1, lighting.fogColor, 0)
            GLES30.glUniform1f(unlitFogDensityLoc, fogDensity)

            if (!simulation.profile.selectedMode.isTraining) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, simulation.stormX, -6f, simulation.stormZ)
                Matrix.scaleM(modelMatrix, 0, simulation.stormRadius, 120f, simulation.stormRadius)
                GLES30.glUniform1f(unlitUseUniformLoc, 1f)
                val pulse = 0.24f + 0.06f * sin(animTime * 4f)
                GLES30.glUniform4f(unlitColorAlphaLoc, 0.12f, 0.65f, 1.0f, pulse)
                drawMeshUnlit(openCylinder)
            }

            for (item in simulation.lootItems) {
                if (item.pickedUp || distSqToCam(item.x, item.z) > 85f * 85f) continue
                if (item.type != LootType.WEAPON && !item.fromKillBox) continue
                if (!isSphereInFrustum(item.x, item.y + 1.4f, item.z, 1.6f)) continue
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, item.x, item.y + 1.4f, item.z)
                Matrix.scaleM(modelMatrix, 0, 0.08f, 2.8f, 0.08f)
                GLES30.glUniform1f(unlitUseUniformLoc, 1f)
                if (item.fromKillBox) {
                    GLES30.glUniform4f(unlitColorAlphaLoc, 0.2f, 1.0f, 0.45f, 0.36f)
                } else {
                    GLES30.glUniform4f(unlitColorAlphaLoc, 1.0f, 0.72f, 0.12f, 0.26f)
                }
                drawMeshUnlit(unitCube)
            }

            for (t in simulation.tracerPool) {
                if (!t.active) continue
                val mx = (t.startX + t.endX) * 0.5f
                val my = (t.startY + t.endY) * 0.5f
                val mz = (t.startZ + t.endZ) * 0.5f
                val dx = t.endX - t.startX
                val dy = t.endY - t.startY
                val dz = t.endZ - t.startZ
                val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.1f)
                val yawDeg = Math.toDegrees(atan2(dx.toDouble(), (-dz).toDouble())).toFloat()
                val horiz = sqrt(dx * dx + dz * dz).coerceAtLeast(0.001f)
                val pitchDeg = Math.toDegrees(atan2(dy.toDouble(), horiz.toDouble())).toFloat()

                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, mx, my, mz)
                Matrix.rotateM(modelMatrix, 0, -yawDeg, 0f, 1f, 0f)
                Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
                Matrix.scaleM(modelMatrix, 0, if (t.isSniper) 0.07f else 0.04f, 0.04f, len)
                GLES30.glUniform1f(unlitUseUniformLoc, 1f)
                val alpha = (t.life / t.maxLife).coerceIn(0f, 1f)
                GLES30.glUniform4f(unlitColorAlphaLoc, 1.0f, 0.88f, 0.35f, alpha)
                drawMeshUnlit(unitCube)
            }

            for (e in simulation.explosionPool) {
                if (!e.active) continue
                val progress = 1f - (e.life / e.maxLife).coerceIn(0f, 1f)
                val scale = e.radius * (0.25f + progress * 0.85f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, e.x, e.y + 0.5f, e.z)
                Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
                GLES30.glUniform1f(unlitUseUniformLoc, 1f)
                GLES30.glUniform4f(unlitColorAlphaLoc, 1.0f, 0.45f, 0.08f, (1f - progress) * 0.72f)
                drawMeshUnlit(unitCube)
            }

            drawInstancedParticles()

            GLES30.glEnable(GLES30.GL_CULL_FACE)
            GLES30.glDepthMask(true)
            GLES30.glDisable(GLES30.GL_BLEND)
        }
    }

    private fun drawCombatant(c: Combatant, isEnemy: Boolean, lowDetailLod: Boolean, mediumDetailLod: Boolean) {
        val slot = c.activeWeaponSlot()
        val yawDeg = -Math.toDegrees(c.yaw.toDouble()).toFloat()
        val deathProgress = if (!c.isAlive) (1f - (c.deathTimer / 1.4f)).coerceIn(0f, 1f) else 0f
        val moving = (c.vx * c.vx + c.vz * c.vz) > 0.25f
        val isVictoryDance = !isEnemy && c.isPlayer && simulation.matchPhase == MatchPhase.VICTORY

        characterRig.drawCharacter(
            vpMatrix = vpMatrix,
            modelMatrix = modelMatrix,
            mvpMatrix = mvpMatrix,
            litMvpLoc = litMvpLoc,
            litModelLoc = litModelLoc,
            litTintColorLoc = litTintColorLoc,
            litTintMixLoc = litTintMixLoc,
            litHitFlashLoc = litHitFlashLoc,
            litRoughnessLoc = litRoughnessLoc,
            litMetallicLoc = litMetallicLoc,
            x = c.x,
            y = c.y,
            z = c.z,
            yawDeg = yawDeg,
            appearance = c.appearance,
            weaponCategory = slot?.weapon?.category,
            weaponSkin = slot?.skin,
            isEnemy = isEnemy,
            isAlive = c.isAlive,
            deathProgress = deathProgress,
            stanceBlend = c.stanceBlend,
            grounded = c.grounded,
            vy = c.vy,
            moving = moving,
            sprinting = c.sprinting,
            stridePhase = c.stridePhase,
            idlePhase = c.idlePhase,
            recoilTimer = c.recoilAnimTimer,
            reloadTimer = c.reloadTimer,
            weaponSwitchTimer = c.weaponSwitchTimer,
            muzzleFlashTimer = c.muzzleFlashTimer,
            hitFlash = if (c.hitFlashTimer > 0f) 0.7f else 0f,
            lowDetailLod = lowDetailLod,
            victoryDance = if (isVictoryDance) c.appearance.operator.victoryDance else null,
            victoryTime = c.idlePhase,
            mediumDetailLod = mediumDetailLod,
            isAds = c.isAds
        )

        if (c.parachuting) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, c.x, c.y + 3.15f, c.z)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 1.28f, 1.28f, 1.28f)
            val cp = c.parachuteSkin.canopyPrimary
            GLES30.glUniform3f(litTintColorLoc, cp[0], cp[1], cp[2])
            GLES30.glUniform1f(litTintMixLoc, 0.82f)
            drawMeshLit(parachuteMesh)
            GLES30.glUniform1f(litTintMixLoc, 0f)
        }
    }

    private fun setupSmoothCamera(drawDist: Float, dt: Float) {
        val p = simulation.player
        val slot = p.activeWeaponSlot()
        val targetFov = simulation.getTargetFov()
        val fovAlpha = min(1f, dt * 11f)
        activeFovDeg += (targetFov - activeFovDeg) * fovAlpha
        Matrix.perspectiveM(projMatrix, 0, activeFovDeg, aspectRatio, 0.25f, drawDist + 150f)

        val dirX = sin(p.yaw) * cos(p.pitch)
        val dirY = sin(p.pitch)
        val dirZ = -cos(p.yaw) * cos(p.pitch)
        val rightX = cos(p.yaw)
        val rightZ = sin(p.yaw)

        if (!p.isAlive) {
            val focusX = p.x
            val focusY = p.y + 1.0f
            val focusZ = p.z
            camX = p.x + sin(animTime * 0.6f) * 6.5f
            camY = p.y + 4.5f
            camZ = p.z + cos(animTime * 0.6f) * 6.5f
            setLookAtAndBasis(camX, camY, camZ, focusX, focusY, focusZ)
            return
        }

        if (simulation.matchPhase == MatchPhase.VICTORY) {
            val forwardX = sin(p.yaw)
            val forwardZ = -cos(p.yaw)
            val focusX = p.x
            val focusY = p.y + 1.04f
            val focusZ = p.z
            val desiredX = p.x + forwardX * 3.1f + rightX * 0.45f
            val desiredZ = p.z + forwardZ * 3.1f + rightZ * 0.45f
            val desiredY = max(p.y + 1.38f, simulation.world.getFloorHeight(desiredX, desiredZ) + 0.65f)
            val posLerp = min(1f, dt * 6f)
            camX += (desiredX - camX) * posLerp
            camY += (desiredY - camY) * posLerp
            camZ += (desiredZ - camZ) * posLerp
            setLookAtAndBasis(camX, camY, camZ, focusX, focusY, focusZ)
            return
        }

        if (p.isAds && slot?.weapon?.category == com.example.model.WeaponCategory.SNIPER) {
            val eyeY = p.y + simulation.getEyeOffsetY(p)
            camX = p.x + dirX * 0.35f
            camY = eyeY
            camZ = p.z + dirZ * 0.35f
            setLookAtAndBasis(camX, camY, camZ, camX + dirX * 20f, camY + dirY * 20f, camZ + dirZ * 20f)
            return
        }

        // Smooth stance height, shoulder offset, and user-adjustable third-person distance
        val targetEyeY = simulation.getEyeOffsetY(p)
        val targetShoulder = if (p.isAds) 0.34f else 0.48f
        val targetDist = when {
            p.inPlane -> 24f
            p.parachuting -> 7.2f
            p.drivingVehicleId != null -> 7.4f
            p.isAds -> 1.55f
            else -> simulation.runtimeSettings.cameraDistance.coerceIn(2.6f, 5.8f)
        }

        val camLerp = min(1f, dt * 12f)
        smoothEyeOffsetY += (targetEyeY - smoothEyeOffsetY) * camLerp
        smoothShoulderX += (targetShoulder - smoothShoulderX) * camLerp

        // Subtle movement stride bob ONLY while running/walking (no fake idle shake)
        val moving = (p.vx * p.vx + p.vz * p.vz) > 0.3f && p.grounded && !p.inPlane && p.drivingVehicleId == null
        val strideBobY = if (moving) sin(p.stridePhase * 2f) * (if (p.sprinting) 0.045f else 0.025f) else 0f

        // Gameplay-only explosion impulse shake (decays smoothly)
        val exShake = if (simulation.explosionShakeTimer > 0f) {
            val s = simulation.explosionShakeTimer / 0.35f
            sin(animTime * 55f) * 0.14f * s
        } else 0f

        val focusX = if (p.inPlane) simulation.planeX else p.x + rightX * smoothShoulderX
        val focusY = if (p.inPlane) simulation.planeY else p.y + smoothEyeOffsetY + strideBobY + exShake
        val focusZ = if (p.inPlane) simulation.planeZ else p.z + rightZ * smoothShoulderX

        // Wall collision detection + smooth pull-back recovery
        val wallDist = simulation.world.raycastWorld(focusX, focusY, focusZ, -dirX, -dirY, -dirZ, targetDist)
        val safeDist = (wallDist - 0.36f).coerceIn(0.65f, targetDist)
        smoothCamDist = if (safeDist < smoothCamDist) {
            safeDist // Instant pull-in so walls never block view
        } else {
            smoothCamDist + (safeDist - smoothCamDist) * min(1f, dt * 7f)
        }

        val desiredX = focusX - dirX * smoothCamDist
        val desiredZ = focusZ - dirZ * smoothCamDist
        val terrainFloor = simulation.world.getFloorHeight(desiredX, desiredZ) + 0.65f
        val desiredY = max(focusY - dirY * smoothCamDist, terrainFloor)

        if (!cameraInitialized) {
            camX = desiredX; camY = desiredY; camZ = desiredZ
            cameraInitialized = true
        } else {
            val posLerp = min(1f, dt * 18f)
            camX += (desiredX - camX) * posLerp
            camY += (desiredY - camY) * posLerp
            camZ += (desiredZ - camZ) * posLerp
        }

        setLookAtAndBasis(camX, camY, camZ, focusX + dirX * 14f, focusY + dirY * 14f, focusZ + dirZ * 14f)
    }

    private fun drawInstancedGrass(
        quality: GraphicsQuality,
        grassTint: FloatArray,
        fogDensity: Float,
        fogColor: FloatArray
    ) {
        val anchors = simulation.world.grassAnchors
        val maxDistSq = 68f * 68f
        val limit = minOf(quality.grassCount, maxGrassInstances)
        var count = 0

        for (i in 0 until anchors.size) {
            if (count >= limit) break
            val g = anchors[i]
            if (distSqToCam(g[0], g[2]) > maxDistSq) continue
            if (!isSphereInFrustum(g[0], g[1] + 0.4f, g[2], 1.1f)) continue
            val off = count * 4
            grassData[off] = g[0]
            grassData[off + 1] = g[1]
            grassData[off + 2] = g[2]
            grassData[off + 3] = g[3]
            count++
        }
        if (count == 0) return

        grassInstancedMesh.updateInstanceBuffer(0, grassData, count * 4, instFloatBuf)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        grassShader.use()
        GLES30.glUniformMatrix4fv(grassVpLoc, 1, false, vpMatrix, 0)
        GLES30.glUniform1f(grassTimeLoc, animTime)
        GLES30.glUniform3f(grassCamPosLoc, camX, camY, camZ)
        GLES30.glUniform3fv(grassFogColorLoc, 1, fogColor, 0)
        GLES30.glUniform1f(grassFogDensityLoc, fogDensity)
        GLES30.glUniform3f(grassTintLoc, grassTint[0] * 1.1f, grassTint[1] * 1.1f, grassTint[2] * 1.1f)
        grassInstancedMesh.drawInstanced(count)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
    }

    private fun drawInstancedSoftShadows() {
        var count = 0
        val shadowDistSq = 62f * 62f

        for (c in simulation.combatants) {
            if (count >= maxShadowInstances) break
            if (!c.isAlive || c.inPlane || c.drivingVehicleId != null) continue
            if (distSqToCam(c.x, c.z) > shadowDistSq) continue
            if (!isSphereInFrustum(c.x, c.y, c.z, 1.5f)) continue
            val floorY = simulation.world.getFloorHeight(c.x, c.z)
            val heightFade = (1.5f - (c.y - floorY) * 0.08f).coerceIn(0.6f, 1.5f)
            val off = count * 4
            shadowData[off] = c.x
            shadowData[off + 1] = floorY
            shadowData[off + 2] = c.z
            shadowData[off + 3] = heightFade
            count++
        }

        for (v in simulation.vehicles) {
            if (count >= maxShadowInstances) break
            if (distSqToCam(v.x, v.z) > shadowDistSq) continue
            if (!isSphereInFrustum(v.x, v.y, v.z, 2.8f)) continue
            val off = count * 4
            shadowData[off] = v.x
            shadowData[off + 1] = v.y
            shadowData[off + 2] = v.z
            shadowData[off + 3] = 4.2f
            count++
        }

        for (t in simulation.world.trees) {
            if (count >= maxShadowInstances) break
            if (distSqToCam(t.x, t.z) > shadowDistSq) continue
            if (!isSphereInFrustum(t.x, t.y, t.z, 2.6f)) continue
            val off = count * 4
            shadowData[off] = t.x
            shadowData[off + 1] = t.y
            shadowData[off + 2] = t.z
            shadowData[off + 3] = t.radius * 5.2f
            count++
        }

        if (count == 0) return
        shadowInstancedMesh.updateInstanceBuffer(0, shadowData, count * 4, instFloatBuf)
        shadowShader.use()
        GLES30.glUniformMatrix4fv(shadowVpLoc, 1, false, vpMatrix, 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, softShadowTexId)
        GLES30.glUniform1i(shadowTexLoc, 0)
        shadowInstancedMesh.drawInstanced(count)
    }

    private fun drawInstancedParticles() {
        var count = 0
        for (p in simulation.particlePool) {
            if (!p.active || count >= maxParticleInstances) continue
            val off = count * 4
            particlePosScaleData[off] = p.x
            particlePosScaleData[off + 1] = p.y
            particlePosScaleData[off + 2] = p.z
            particlePosScaleData[off + 3] = p.scale

            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            particleColorData[off] = p.r
            particleColorData[off + 1] = p.g
            particleColorData[off + 2] = p.b
            particleColorData[off + 3] = alpha
            count++
        }
        if (count == 0) return

        particleInstancedMesh.updateInstanceBuffer(0, particlePosScaleData, count * 4, instFloatBuf)
        particleInstancedMesh.updateInstanceBuffer(1, particleColorData, count * 4, instFloatBuf)
        particleShader.use()
        GLES30.glUniformMatrix4fv(partVpLoc, 1, false, vpMatrix, 0)
        GLES30.glUniform3f(partRightLoc, camRightX, camRightY, camRightZ)
        GLES30.glUniform3f(partUpLoc, camUpX, camUpY, camUpZ)
        GLES30.glUniform1f(partUseSpriteLoc, 0f)
        particleInstancedMesh.drawInstanced(count)
    }

    private fun setLookAtAndBasis(ex: Float, ey: Float, ez: Float, tx: Float, ty: Float, tz: Float) {
        Matrix.setLookAtM(viewMatrix, 0, ex, ey, ez, tx, ty, tz, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val fx = tx - ex; val fy = ty - ey; val fz = tz - ez
        val fl = sqrt(fx * fx + fy * fy + fz * fz).coerceAtLeast(0.0001f)
        camFwdX = fx / fl; camFwdY = fy / fl; camFwdZ = fz / fl

        val rx = -camFwdZ; val rz = camFwdX
        val rl = sqrt(rx * rx + rz * rz).coerceAtLeast(0.0001f)
        camRightX = rx / rl; camRightY = 0f; camRightZ = rz / rl

        camUpX = camRightY * camFwdZ - camRightZ * camFwdY
        camUpY = camRightZ * camFwdX - camRightX * camFwdZ
        camUpZ = camRightX * camFwdY - camRightY * camFwdX
    }

    private fun extractFrustumPlanes(m: FloatArray) {
        frustumPlanes[0].apply { this[0] = m[3] + m[0]; this[1] = m[7] + m[4]; this[2] = m[11] + m[8]; this[3] = m[15] + m[12] }
        frustumPlanes[1].apply { this[0] = m[3] - m[0]; this[1] = m[7] - m[4]; this[2] = m[11] - m[8]; this[3] = m[15] - m[12] }
        frustumPlanes[2].apply { this[0] = m[3] + m[1]; this[1] = m[7] + m[5]; this[2] = m[11] + m[9]; this[3] = m[15] + m[13] }
        frustumPlanes[3].apply { this[0] = m[3] - m[1]; this[1] = m[7] - m[5]; this[2] = m[11] - m[9]; this[3] = m[15] - m[13] }
        frustumPlanes[4].apply { this[0] = m[3] + m[2]; this[1] = m[7] + m[6]; this[2] = m[11] + m[10]; this[3] = m[15] + m[14] }
        frustumPlanes[5].apply { this[0] = m[3] - m[2]; this[1] = m[7] - m[6]; this[2] = m[11] - m[10]; this[3] = m[15] - m[14] }

        for (p in frustumPlanes) {
            val invLen = 1f / sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]).coerceAtLeast(0.0001f)
            p[0] *= invLen; p[1] *= invLen; p[2] *= invLen; p[3] *= invLen
        }
    }

    private fun isSphereInFrustum(x: Float, y: Float, z: Float, radius: Float): Boolean {
        for (p in frustumPlanes) {
            if (p[0] * x + p[1] * y + p[2] * z + p[3] < -radius) return false
        }
        return true
    }

    private fun drawVehicle(x: Float, y: Float, z: Float, yaw: Float, wheelSpin: Float, r: Float, g: Float, b: Float) {
        val yawDeg = -Math.toDegrees(yaw.toDouble()).toFloat()
        drawBoxTransformed(x, y + 0.72f, z, yawDeg, 2.0f, 0.62f, 3.65f, r, g, b)
        drawBoxTransformed(x, y + 1.34f, z + 0.25f, yawDeg, 1.65f, 0.50f, 1.85f, 0.16f, 0.18f, 0.22f)
        drawBoxTransformed(x, y + 0.85f, z, yawDeg, 1.4f, 0.14f, 3.68f, 0.96f, 0.92f, 0.70f)
        val wheelOffsets = arrayOf(-1.05f to -1.15f, 1.05f to -1.15f, -1.05f to 1.15f, 1.05f to 1.15f)
        for ((wx, wz) in wheelOffsets) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, y + 0.36f, z)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, wx, 0f, wz)
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(wheelSpin.toDouble()).toFloat(), 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.38f, 0.72f, 0.72f)
            GLES30.glUniform3f(litTintColorLoc, 0.12f, 0.12f, 0.14f)
            GLES30.glUniform1f(litTintMixLoc, 1.0f)
            drawMeshLit(unitCube)
            GLES30.glUniform1f(litTintMixLoc, 0f)
        }
    }

    private fun drawDropPlane(x: Float, y: Float, z: Float, yaw: Float) {
        val yawDeg = -Math.toDegrees(yaw.toDouble()).toFloat()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, 1.45f, 1.45f, 1.45f)
        GLES30.glUniform1f(litRoughnessLoc, 0.34f)
        GLES30.glUniform1f(litMetallicLoc, 0.68f)
        drawMeshLit(aircraftMesh)
    }

    private fun drawBoxTransformed(
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        GLES30.glUniform3f(litTintColorLoc, r, g, b)
        GLES30.glUniform1f(litTintMixLoc, 1.0f)
        drawMeshLit(unitCube)
        GLES30.glUniform1f(litTintMixLoc, 0f)
    }

    private fun drawMeshLit(mesh: GlMesh) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(litMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(litModelLoc, 1, false, modelMatrix, 0)
        mesh.draw()
    }

    private fun drawMeshUnlit(mesh: GlMesh) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(unlitMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(unlitModelLoc, 1, false, modelMatrix, 0)
        mesh.draw()
    }

    private fun distSqToCam(x: Float, z: Float): Float {
        val dx = x - camX
        val dz = z - camZ
        return dx * dx + dz * dz
    }

    fun release() {
        runCatching {
            if (groundTexId != 0) GLES30.glDeleteTextures(3, intArrayOf(groundTexId, buildingTexId, softShadowTexId), 0)
            terrainMesh.release()
            buildingChunks.forEach { it.mesh.release() }
            foliageChunks.forEach { it.mesh.release() }
            waterMesh.release()
            skyQuad.release()
            unitCube.release()
            openCylinder.release()
            parachuteMesh.release()
            aircraftMesh.release()
            characterRig.release()
            grassInstancedMesh.release()
            shadowInstancedMesh.release()
            particleInstancedMesh.release()
            litShader.delete()
            waterShader.delete()
            unlitShader.delete()
            skyShader.delete()
            grassShader.delete()
            particleShader.delete()
            shadowShader.delete()
        }
    }
}
