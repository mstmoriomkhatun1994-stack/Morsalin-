package com.example.gl

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import com.example.data.GameCatalog
import com.example.model.BattleMapId
import com.example.model.CharacterAppearance
import com.example.model.GraphicsQuality
import com.example.model.ParachuteSkin
import com.example.model.PetDef
import com.example.model.TimeOfDay
import com.example.model.VictoryDanceStyle
import com.example.model.WeaponCategory
import com.example.model.WeaponSkin
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.tan

/**
 * Full-screen interactive 3D Military Hangar Lobby built on OpenGL ES 3.0.
 * Features a futuristic hangar opening onto coastal mountains & ocean, animated transport
 * aircraft + parachutes, planar stencil floor reflections, neon billboards, central podium,
 * rigged humanoid character (tap for emote/dance, swipe to rotate, pinch to zoom), and 3D pet.
 */
class LobbyHangarGLSurfaceView(
    context: Context,
    private val onCharacterTapped: () -> Unit
) : GLSurfaceView(context) {

    private val hangarRenderer = HangarRenderer()
    private var prevTouchX = 0f
    private var downTouchX = 0f
    private var downTouchY = 0f
    private var downTimeMs = 0L
    private var totalDragDist = 0f

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                hangarRenderer.zoomFactor = (hangarRenderer.zoomFactor * detector.scaleFactor).coerceIn(0.74f, 1.65f)
                return true
            }
        }
    )

    init {
        setEGLContextClientVersion(3)
        // 8-bit stencil buffer enables crisp real-time planar floor reflections on Medium/High
        setEGLConfigChooser(8, 8, 8, 8, 16, 8)
        setRenderer(hangarRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    fun updateLobbyState(
        appearance: CharacterAppearance,
        pet: PetDef?,
        weaponCategory: WeaponCategory,
        weaponSkin: WeaponSkin,
        parachuteSkin: ParachuteSkin,
        mapId: BattleMapId,
        timeOfDay: TimeOfDay,
        quality: GraphicsQuality,
        targetFps: Int,
        selectedEmote: VictoryDanceStyle,
        emoteTriggerKey: Int
    ) {
        hangarRenderer.appearance = appearance
        hangarRenderer.pet = pet
        hangarRenderer.weaponCategory = weaponCategory
        hangarRenderer.weaponSkin = weaponSkin
        hangarRenderer.parachuteSkin = parachuteSkin
        hangarRenderer.mapId = mapId
        hangarRenderer.timeOfDay = timeOfDay
        hangarRenderer.quality = quality
        hangarRenderer.targetFps = targetFps
        hangarRenderer.selectedEmote = selectedEmote
        if (emoteTriggerKey != hangarRenderer.lastEmoteTriggerKey) {
            hangarRenderer.lastEmoteTriggerKey = emoteTriggerKey
            if (emoteTriggerKey > 0) {
                hangarRenderer.triggerTapEmote()
            }
        }
    }

    fun triggerTapEmote() {
        hangarRenderer.triggerTapEmote()
    }

    fun resetCamera() {
        hangarRenderer.zoomFactor = 1.0f
        hangarRenderer.manualYawDeg = 10f
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                prevTouchX = event.x
                downTouchX = event.x
                downTouchY = event.y
                downTimeMs = System.currentTimeMillis()
                totalDragDist = 0f
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!scaleDetector.isInProgress && event.pointerCount == 1) {
                    val dx = event.x - prevTouchX
                    val dy = event.y - downTouchY
                    totalDragDist += hypot(dx, dy * 0.1f)
                    prevTouchX = event.x
                    hangarRenderer.manualYawDeg += dx * 0.45f
                } else {
                    prevTouchX = event.x
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                val elapsedMs = System.currentTimeMillis() - downTimeMs
                val distFromDown = hypot(event.x - downTouchX, event.y - downTouchY)
                if (elapsedMs < 320L && distFromDown < 24f && totalDragDist < 28f && width > 0) {
                    val nx = event.x / width.toFloat()
                    if (nx in 0.24f..0.76f) {
                        hangarRenderer.triggerTapEmote()
                        onCharacterTapped()
                    }
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDetachedFromWindow() {
        queueEvent { hangarRenderer.release() }
        super.onDetachedFromWindow()
    }

    private class HangarRenderer : Renderer {
        @Volatile var appearance: CharacterAppearance = GameCatalog.defaultAppearanceFor(GameCatalog.getOperator("op_shadow_ninja"))
        @Volatile var pet: PetDef? = GameCatalog.pets.first()
        @Volatile var weaponCategory: WeaponCategory = WeaponCategory.ASSAULT_RIFLE
        @Volatile var weaponSkin: WeaponSkin = WeaponSkin.SOLAR_EMBER
        @Volatile var parachuteSkin: ParachuteSkin = ParachuteSkin.FALCON_GOLD
        @Volatile var mapId: BattleMapId = BattleMapId.EMERALD_ATOLL
        @Volatile var timeOfDay: TimeOfDay = TimeOfDay.DAY
        @Volatile var quality: GraphicsQuality = GraphicsQuality.MEDIUM
        @Volatile var targetFps: Int = 60
        @Volatile var selectedEmote: VictoryDanceStyle = VictoryDanceStyle.NINJA_STANCE
        @Volatile var manualYawDeg: Float = 10f
        @Volatile var zoomFactor: Float = 1.0f
        @Volatile var tapEmoteTimer: Float = 0f
        var lastEmoteTriggerKey: Int = 0

        fun triggerTapEmote() {
            tapEmoteTimer = 3.2f
        }

        private lateinit var litShader: ShaderProgram
        private lateinit var unlitShader: ShaderProgram
        private lateinit var skyShader: ShaderProgram
        private lateinit var waterShader: ShaderProgram
        private lateinit var billboardShader: ShaderProgram
        private lateinit var hangarFloorShader: ShaderProgram

        private lateinit var rig: CharacterRigAssets
        private lateinit var petRig: PetRigAssets

        private lateinit var skyQuad: GlMesh
        private lateinit var hangarMesh: GlMesh
        private lateinit var neonMesh: GlMesh
        private lateinit var floorMesh: GlMesh
        private lateinit var podiumMesh: GlMesh
        private lateinit var billboardMesh: GlMesh
        private lateinit var islandMesh: GlMesh
        private lateinit var oceanMesh: GlMesh
        private lateinit var aircraftMesh: GlMesh
        private lateinit var parachuteMesh: GlMesh

        private var detailTexId = 0

        // Lit shader uniform locations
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

        // Unlit uniforms
        private var unlitMvpLoc = -1
        private var unlitModelLoc = -1
        private var unlitColorAlphaLoc = -1
        private var unlitUseUniformLoc = -1
        private var unlitCamPosLoc = -1
        private var unlitFogColorLoc = -1
        private var unlitFogDensityLoc = -1

        // Sky uniforms
        private var skyTopLoc = -1
        private var skyHorizonLoc = -1
        private var skySunDirLoc = -1
        private var skySunColorLoc = -1
        private var skyCamForwardLoc = -1
        private var skyCamRightLoc = -1
        private var skyCamUpLoc = -1
        private var skyTanHalfFovLoc = -1
        private var skyAspectLoc = -1
        private var skyTimeLoc = -1
        private var skyCloudDetailLoc = -1

        // Water uniforms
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

        // Billboard uniforms
        private var bbMvpLoc = -1
        private var bbTimeLoc = -1
        private var bbAccentLoc = -1
        private var bbPhaseLoc = -1

        // Hangar Floor uniforms
        private var hfMvpLoc = -1
        private var hfModelLoc = -1
        private var hfCamPosLoc = -1
        private var hfSunDirLoc = -1
        private var hfAlphaLoc = -1
        private var hfTimeLoc = -1

        private val projMatrix = FloatArray(16)
        private val viewMatrix = FloatArray(16)
        private val vpMatrix = FloatArray(16)
        private val modelMatrix = FloatArray(16)
        private val mvpMatrix = FloatArray(16)

        private var lastNanos = System.nanoTime()
        private var elapsed = 0f
        private var aspect = 1.77f
        private val fovDeg = 46f

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            GLES30.glEnable(GLES30.GL_DEPTH_TEST)
            GLES30.glEnable(GLES30.GL_CULL_FACE)
            GLES30.glCullFace(GLES30.GL_BACK)
            GLES30.glClearColor(0.05f, 0.08f, 0.14f, 1f)

            litShader = ShaderProgram(ShaderProgram.LIT_VERTEX, ShaderProgram.LIT_FRAGMENT)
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

            unlitShader = ShaderProgram(ShaderProgram.UNLIT_VERTEX, ShaderProgram.UNLIT_FRAGMENT)
            unlitMvpLoc = unlitShader.uniform("uMvp")
            unlitModelLoc = unlitShader.uniform("uModel")
            unlitColorAlphaLoc = unlitShader.uniform("uColorAlpha")
            unlitUseUniformLoc = unlitShader.uniform("uUseUniformColor")
            unlitCamPosLoc = unlitShader.uniform("uCameraPos")
            unlitFogColorLoc = unlitShader.uniform("uFogColor")
            unlitFogDensityLoc = unlitShader.uniform("uFogDensity")

            skyShader = ShaderProgram(ShaderProgram.SKY_VERTEX, ShaderProgram.SKY_FRAGMENT)
            skyTopLoc = skyShader.uniform("uSkyTop")
            skyHorizonLoc = skyShader.uniform("uSkyHorizon")
            skySunDirLoc = skyShader.uniform("uSunDir")
            skySunColorLoc = skyShader.uniform("uSunColor")
            skyCamForwardLoc = skyShader.uniform("uCamForward")
            skyCamRightLoc = skyShader.uniform("uCamRight")
            skyCamUpLoc = skyShader.uniform("uCamUp")
            skyTanHalfFovLoc = skyShader.uniform("uTanHalfFov")
            skyAspectLoc = skyShader.uniform("uAspect")
            skyTimeLoc = skyShader.uniform("uTime")
            skyCloudDetailLoc = skyShader.uniform("uCloudDetail")

            waterShader = ShaderProgram(ShaderProgram.WATER_VERTEX, ShaderProgram.WATER_FRAGMENT)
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

            billboardShader = ShaderProgram(ShaderProgram.BILLBOARD_VERTEX, ShaderProgram.BILLBOARD_FRAGMENT)
            bbMvpLoc = billboardShader.uniform("uMvp")
            bbTimeLoc = billboardShader.uniform("uTime")
            bbAccentLoc = billboardShader.uniform("uAccentColor")
            bbPhaseLoc = billboardShader.uniform("uPhaseOffset")

            hangarFloorShader = ShaderProgram(ShaderProgram.HANGAR_FLOOR_VERTEX, ShaderProgram.HANGAR_FLOOR_FRAGMENT)
            hfMvpLoc = hangarFloorShader.uniform("uMvp")
            hfModelLoc = hangarFloorShader.uniform("uModel")
            hfCamPosLoc = hangarFloorShader.uniform("uCameraPos")
            hfSunDirLoc = hangarFloorShader.uniform("uSunDir")
            hfAlphaLoc = hangarFloorShader.uniform("uAlpha")
            hfTimeLoc = hangarFloorShader.uniform("uTime")

            rig = CharacterRigAssets()
            petRig = PetRigAssets()

            skyQuad = MeshBuilder.buildSkyQuad()
            hangarMesh = LobbyMeshBuilder.buildHangarStructureMesh()
            neonMesh = LobbyMeshBuilder.buildHangarNeonMesh()
            floorMesh = LobbyMeshBuilder.buildHangarFloorMesh()
            podiumMesh = LobbyMeshBuilder.buildCentralPodiumMesh()
            billboardMesh = LobbyMeshBuilder.buildBillboardQuadMesh()
            islandMesh = LobbyMeshBuilder.buildIslandBackdropMesh()
            oceanMesh = LobbyMeshBuilder.buildOceanBackdropMesh()
            aircraftMesh = LobbyMeshBuilder.buildTransportAircraftMesh()
            parachuteMesh = LobbyMeshBuilder.buildAirborneParachuteMesh()

            detailTexId = TextureGenerator.createStructureMaterialTexture(128)
        }

        override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
            GLES30.glViewport(0, 0, width, height)
            aspect = (width.toFloat() / height.coerceAtLeast(1)).coerceIn(0.6f, 3.0f)
            Matrix.perspectiveM(projMatrix, 0, fovDeg, aspect, 0.25f, 320f)
        }

        override fun onDrawFrame(gl: GL10?) {
            val frameStart = System.nanoTime()
            val dt = ((frameStart - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            lastNanos = frameStart
            elapsed += dt
            if (tapEmoteTimer > 0f) {
                tapEmoteTimer = (tapEmoteTimer - dt).coerceAtLeast(0f)
            }

            val curQuality = quality
            val mapCfg = GameCatalog.getMap(mapId)
            val curAppearance = appearance
            val curPet = pet
            val zoom = zoomFactor.coerceIn(0.74f, 1.65f)

            // Subtle breathing handheld lobby camera framing character + pet + hangar doorway vista
            val camDist = 4.25f / zoom
            val camSwayX = sin(elapsed * 0.45f) * 0.08f
            val camX = 0.06f + camSwayX
            val camY = 1.48f - ((zoom - 1f) * 0.14f)
            val camZ = -camDist
            val lookX = 0.08f
            val lookY = 1.06f + ((zoom - 1f) * 0.18f)
            val lookZ = 4.5f

            Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
            Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

            // Compute camera basis vectors for skybox
            val fx = lookX - camX; val fy = lookY - camY; val fz = lookZ - camZ
            val fLen = hypot(hypot(fx, fy), fz).coerceAtLeast(0.001f)
            val fwdX = fx / fLen; val fwdY = fy / fLen; val fwdZ = fz / fLen
            // Right = forward x worldUp(0,1,0) = (-fwdZ, 0, fwdX)
            val rRawX = -fwdZ; val rRawZ = fwdX
            val rLen = hypot(rRawX, rRawZ).coerceAtLeast(0.001f)
            val rightX = rRawX / rLen; val rightZ = rRawZ / rLen
            // Up = right x forward
            val upX = 0f * fwdZ - rightZ * fwdY
            val upY = rightZ * fwdX - rightX * fwdZ
            val upZ = rightX * fwdY - 0f * fwdX

            val curTimeOfDay = timeOfDay
            val lighting = GameCatalog.resolveLighting(mapCfg, curTimeOfDay)
            val sunDirX = if (curTimeOfDay == TimeOfDay.SUNSET) 0.34f else lighting.sunDir[0] * 0.7f + 0.22f
            val sunDirY = if (curTimeOfDay == TimeOfDay.SUNSET) 0.22f else 0.56f
            val sunDirZ = if (curTimeOfDay == TimeOfDay.SUNSET) 0.91f else 0.68f

            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT or GLES30.GL_STENCIL_BUFFER_BIT)

            // 1. Dynamic Skybox + Animated Clouds
            GLES30.glDisable(GLES30.GL_DEPTH_TEST)
            skyShader.use()
            GLES30.glUniform3fv(skyTopLoc, 1, lighting.skyTop, 0)
            GLES30.glUniform3fv(skyHorizonLoc, 1, lighting.skyHorizon, 0)
            GLES30.glUniform3f(skySunDirLoc, sunDirX, sunDirY, sunDirZ)
            GLES30.glUniform3fv(skySunColorLoc, 1, lighting.sunColor, 0)
            GLES30.glUniform3f(skyCamForwardLoc, fwdX, fwdY, fwdZ)
            GLES30.glUniform3f(skyCamRightLoc, rightX, 0f, rightZ)
            GLES30.glUniform3f(skyCamUpLoc, upX, upY, upZ)
            GLES30.glUniform1f(skyTanHalfFovLoc, tan(Math.toRadians(fovDeg * 0.5)).toFloat())
            GLES30.glUniform1f(skyAspectLoc, aspect)
            GLES30.glUniform1f(skyTimeLoc, elapsed)
            GLES30.glUniform1f(skyCloudDetailLoc, if (curQuality == GraphicsQuality.LOW) 0f else 1f)
            skyQuad.draw()
            GLES30.glEnable(GLES30.GL_DEPTH_TEST)

            // 2. Distant Ocean outside Hangar Bay
            waterShader.use()
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(waterMvpLoc, 1, false, mvpMatrix, 0)
            GLES30.glUniformMatrix4fv(waterModelLoc, 1, false, modelMatrix, 0)
            GLES30.glUniform1f(waterTimeLoc, elapsed)
            GLES30.glUniform1f(waterQualityLoc, if (curQuality == GraphicsQuality.LOW) 0f else 1f)
            GLES30.glUniform3f(waterSunDirLoc, sunDirX, sunDirY, sunDirZ)
            GLES30.glUniform3fv(waterSunColorLoc, 1, lighting.sunColor, 0)
            GLES30.glUniform3f(waterCamPosLoc, camX, camY, camZ)
            GLES30.glUniform3fv(waterSkyTopLoc, 1, lighting.skyTop, 0)
            GLES30.glUniform3fv(waterSkyHorizonLoc, 1, lighting.skyHorizon, 0)
            GLES30.glUniform3fv(waterFogColorLoc, 1, lighting.fogColor, 0)
            GLES30.glUniform1f(waterFogDensityLoc, 0.0028f)
            oceanMesh.draw()

            // 3. Configure Lit PBR Shader for Island, Aircraft, Parachutes, Hangar, Character & Pet
            litShader.use()
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, detailTexId)
            GLES30.glUniform1i(litDetailTexLoc, 0)
            GLES30.glUniform1f(litUseTexLoc, if (curQuality == GraphicsQuality.LOW) 0f else 1f)
            GLES30.glUniform1f(litTexScaleLoc, 0.35f)
            GLES30.glUniform3f(litSunDirLoc, sunDirX, sunDirY, sunDirZ)
            GLES30.glUniform3fv(litSunColorLoc, 1, lighting.sunColor, 0)
            GLES30.glUniform3f(litCamPosLoc, camX, camY, camZ)
            GLES30.glUniform3fv(litFogColorLoc, 1, lighting.fogColor, 0)
            GLES30.glUniform1f(litFogDensityLoc, 0.0026f)
            GLES30.glUniform1f(litEnableSpecLoc, if (curQuality == GraphicsQuality.LOW) 0f else 1f)
            GLES30.glUniform1f(litHitFlashLoc, 0f)

            // Island landmass & peaks tinted lightly to match selected map theme
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(litMvpLoc, 1, false, mvpMatrix, 0)
            GLES30.glUniformMatrix4fv(litModelLoc, 1, false, modelMatrix, 0)
            GLES30.glUniform3fv(litTintColorLoc, 1, mapCfg.grassHigh, 0)
            GLES30.glUniform1f(litTintMixLoc, if (mapId == BattleMapId.EMERALD_ATOLL) 0.08f else 0.48f)
            GLES30.glUniform1f(litRoughnessLoc, 0.85f)
            GLES30.glUniform1f(litMetallicLoc, 0.0f)
            islandMesh.draw()
            GLES30.glUniform1f(litTintMixLoc, 0f)

            // Animated Transport Aircraft sweeping across the bay
            val planeOrbitAngle = elapsed * 0.28f
            val planeX = sin(planeOrbitAngle) * 26f
            val planeZ = 56f + cos(planeOrbitAngle) * 14f
            val planeY = 17.5f + sin(elapsed * 0.7f) * 1.1f
            val planeHeadingDeg = Math.toDegrees(planeOrbitAngle.toDouble()).toFloat() + 90f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, planeX, planeY, planeZ)
            Matrix.rotateM(modelMatrix, 0, planeHeadingDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, -10f, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, 0.72f, 0.72f, 0.72f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(litMvpLoc, 1, false, mvpMatrix, 0)
            GLES30.glUniformMatrix4fv(litModelLoc, 1, false, modelMatrix, 0)
            GLES30.glUniform1f(litRoughnessLoc, 0.35f)
            GLES30.glUniform1f(litMetallicLoc, 0.65f)
            aircraftMesh.draw()

            // 3 Animated Parachutes drifting down over the coastal bay
            val chuteCol = parachuteSkin.canopyPrimary
            for (pIdx in 0 until 3) {
                val cycle = ((elapsed * 0.085f + pIdx * 0.33f) % 1f)
                val px = -14f + pIdx * 13.5f + sin(elapsed * 0.9f + pIdx * 2.1f) * 2.2f
                val py = 18.5f - cycle * 15.0f
                val pz = 42f + pIdx * 7.5f
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, px, py, pz)
                Matrix.rotateM(modelMatrix, 0, sin(elapsed * 1.4f + pIdx) * 8f, 0f, 0f, 1f)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES30.glUniformMatrix4fv(litMvpLoc, 1, false, mvpMatrix, 0)
                GLES30.glUniformMatrix4fv(litModelLoc, 1, false, modelMatrix, 0)
                GLES30.glUniform3f(litTintColorLoc, chuteCol[0], chuteCol[1], chuteCol[2])
                GLES30.glUniform1f(litTintMixLoc, 0.58f)
                GLES30.glUniform1f(litRoughnessLoc, 0.68f)
                GLES30.glUniform1f(litMetallicLoc, 0.05f)
                parachuteMesh.draw()
            }
            GLES30.glUniform1f(litTintMixLoc, 0f)

            // Hangar Structural Ribs, Roof Trusses & Supply Crates
            GLES30.glUniform1f(litTexScaleLoc, 0.72f)
            GLES30.glUniform1f(litFogDensityLoc, 0.0012f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(litMvpLoc, 1, false, mvpMatrix, 0)
            GLES30.glUniformMatrix4fv(litModelLoc, 1, false, modelMatrix, 0)
            GLES30.glUniform1f(litRoughnessLoc, 0.42f)
            GLES30.glUniform1f(litMetallicLoc, 0.52f)
            hangarMesh.draw()

            // Central Character Platform & Side Pet Pad
            val podiumAcc = curAppearance.skin.accentRgb
            GLES30.glUniform3f(litTintColorLoc, podiumAcc[0], podiumAcc[1], podiumAcc[2])
            GLES30.glUniform1f(litTintMixLoc, 0.14f)
            GLES30.glUniform1f(litRoughnessLoc, 0.28f)
            GLES30.glUniform1f(litMetallicLoc, 0.72f)
            podiumMesh.draw()
            GLES30.glUniform1f(litTintMixLoc, 0f)

            // Glowing Neon Lighting Strips
            val neonPulse = 0.82f + sin(elapsed * 2.8f) * 0.18f
            unlitShader.use()
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(unlitMvpLoc, 1, false, mvpMatrix, 0)
            GLES30.glUniformMatrix4fv(unlitModelLoc, 1, false, modelMatrix, 0)
            GLES30.glUniform4f(unlitColorAlphaLoc, neonPulse, neonPulse, 1f, 1f)
            GLES30.glUniform1f(unlitUseUniformLoc, 0f)
            GLES30.glUniform3f(unlitCamPosLoc, camX, camY, camZ)
            GLES30.glUniform3fv(unlitFogColorLoc, 1, lighting.fogColor, 0)
            GLES30.glUniform1f(unlitFogDensityLoc, 0.001f)
            neonMesh.draw()

            // 4. Planar Floor Reflections (Stencil Masked) on Medium / High
            val activeDance = if (tapEmoteTimer > 0f) selectedEmote else null
            val useReflections = curQuality != GraphicsQuality.LOW
            if (useReflections) {
                GLES30.glEnable(GLES30.GL_STENCIL_TEST)
                GLES30.glStencilOp(GLES30.GL_KEEP, GLES30.GL_KEEP, GLES30.GL_REPLACE)
                GLES30.glStencilFunc(GLES30.GL_ALWAYS, 1, 0xFF)
                GLES30.glStencilMask(0xFF)
                GLES30.glColorMask(false, false, false, false)
                GLES30.glDepthMask(false)

                hangarFloorShader.use()
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES30.glUniformMatrix4fv(hfMvpLoc, 1, false, mvpMatrix, 0)
                GLES30.glUniformMatrix4fv(hfModelLoc, 1, false, modelMatrix, 0)
                floorMesh.draw()

                GLES30.glColorMask(true, true, true, true)
                GLES30.glDepthMask(true)
                GLES30.glStencilMask(0x00)
                GLES30.glStencilFunc(GLES30.GL_EQUAL, 1, 0xFF)

                // Draw mirrored character + pet below y = 0
                litShader.use()
                GLES30.glUniform1f(litUseTexLoc, 0f)
                GLES30.glUniform1f(litEnableSpecLoc, 0f)
                GLES30.glFrontFace(GLES30.GL_CW)

                rig.drawCharacter(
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
                    x = 0f,
                    y = 0.155f,
                    z = 0f,
                    yawDeg = manualYawDeg,
                    appearance = curAppearance,
                    weaponCategory = weaponCategory,
                    weaponSkin = weaponSkin,
                    isEnemy = false,
                    isAlive = true,
                    deathProgress = 0f,
                    stanceBlend = 1.0f,
                    grounded = true,
                    vy = 0f,
                    moving = false,
                    sprinting = false,
                    stridePhase = 0f,
                    idlePhase = elapsed,
                    recoilTimer = 0f,
                    reloadTimer = 0f,
                    weaponSwitchTimer = 0f,
                    muzzleFlashTimer = 0f,
                    hitFlash = 0f,
                    lowDetailLod = false,
                    victoryDance = activeDance,
                    victoryTime = elapsed,
                    mirrorY = true
                )

                if (curPet != null) {
                    petRig.drawPet(
                        vpMatrix = vpMatrix,
                        modelMatrix = modelMatrix,
                        mvpMatrix = mvpMatrix,
                        litMvpLoc = litMvpLoc,
                        litModelLoc = litModelLoc,
                        litTintColorLoc = litTintColorLoc,
                        litTintMixLoc = litTintMixLoc,
                        litRoughnessLoc = litRoughnessLoc,
                        litMetallicLoc = litMetallicLoc,
                        pet = curPet,
                        x = 0.82f,
                        y = 0.115f,
                        z = -0.18f,
                        yawDeg = -18f + manualYawDeg * 0.25f,
                        time = elapsed,
                        mirrored = true
                    )
                }

                GLES30.glFrontFace(GLES30.GL_CCW)
                GLES30.glDisable(GLES30.GL_STENCIL_TEST)
                // Clear depth buffer before drawing upright floor & entities so reflection never z-occludes
                GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)

                // Re-stamp depth of hangar structure/podium or draw floor translucent over reflection
                litShader.use()
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES30.glUniformMatrix4fv(litMvpLoc, 1, false, mvpMatrix, 0)
                GLES30.glUniformMatrix4fv(litModelLoc, 1, false, modelMatrix, 0)
                podiumMesh.draw()
            }

            // 5. Metallic Hangar Floor (semi-transparent over reflection when Medium/High)
            if (useReflections) {
                GLES30.glEnable(GLES30.GL_BLEND)
                GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
            }
            hangarFloorShader.use()
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(hfMvpLoc, 1, false, mvpMatrix, 0)
            GLES30.glUniformMatrix4fv(hfModelLoc, 1, false, modelMatrix, 0)
            GLES30.glUniform3f(hfCamPosLoc, camX, camY, camZ)
            GLES30.glUniform3f(hfSunDirLoc, sunDirX, sunDirY, sunDirZ)
            GLES30.glUniform1f(hfAlphaLoc, if (useReflections) 0.72f else 1.0f)
            GLES30.glUniform1f(hfTimeLoc, elapsed)
            floorMesh.draw()
            if (useReflections) {
                GLES30.glDisable(GLES30.GL_BLEND)
            }

            // 6. Upright Selected Character on Central Platform + Companion Pet
            litShader.use()
            GLES30.glUniform1f(litUseTexLoc, if (curQuality == GraphicsQuality.LOW) 0f else 1f)
            GLES30.glUniform1f(litTexScaleLoc, 1.4f)
            GLES30.glUniform1f(litEnableSpecLoc, if (curQuality == GraphicsQuality.LOW) 0f else 1f)

            rig.drawCharacter(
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
                x = 0f,
                y = 0.155f,
                z = 0f,
                yawDeg = manualYawDeg,
                appearance = curAppearance,
                weaponCategory = weaponCategory,
                weaponSkin = weaponSkin,
                isEnemy = false,
                isAlive = true,
                deathProgress = 0f,
                stanceBlend = 1.0f,
                grounded = true,
                vy = 0f,
                moving = false,
                sprinting = false,
                stridePhase = 0f,
                idlePhase = elapsed,
                recoilTimer = 0f,
                reloadTimer = 0f,
                weaponSwitchTimer = 0f,
                muzzleFlashTimer = 0f,
                hitFlash = 0f,
                lowDetailLod = false,
                victoryDance = activeDance,
                victoryTime = elapsed,
                mirrorY = false
            )

            if (curPet != null) {
                petRig.drawPet(
                    vpMatrix = vpMatrix,
                    modelMatrix = modelMatrix,
                    mvpMatrix = mvpMatrix,
                    litMvpLoc = litMvpLoc,
                    litModelLoc = litModelLoc,
                    litTintColorLoc = litTintColorLoc,
                    litTintMixLoc = litTintMixLoc,
                    litRoughnessLoc = litRoughnessLoc,
                    litMetallicLoc = litMetallicLoc,
                    pet = curPet,
                    x = 0.82f,
                    y = 0.115f,
                    z = -0.18f,
                    yawDeg = -18f + manualYawDeg * 0.25f,
                    time = elapsed,
                    mirrored = false
                )
            }

            // 7. Animated Holographic Billboards inside Hangar Bays
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
            billboardShader.use()
            GLES30.glUniform1f(bbTimeLoc, elapsed)

            // Left Hangar Hologram Screen (Cyan tactical readout)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, -5.85f, 3.1f, 5.2f)
            Matrix.rotateM(modelMatrix, 0, 32f, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 1.85f, 1.05f, 1f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(bbMvpLoc, 1, false, mvpMatrix, 0)
            GLES30.glUniform3f(bbAccentLoc, 0.08f, 0.86f, 1.0f)
            GLES30.glUniform1f(bbPhaseLoc, 0.0f)
            billboardMesh.draw()

            // Right Hangar Hologram Screen (Amber Morsalin Battle Royale event banner)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 5.85f, 3.1f, 5.2f)
            Matrix.rotateM(modelMatrix, 0, -32f, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 1.85f, 1.05f, 1f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(bbMvpLoc, 1, false, mvpMatrix, 0)
            GLES30.glUniform3f(bbAccentLoc, 1.0f, 0.66f, 0.12f)
            GLES30.glUniform1f(bbPhaseLoc, 2.2f)
            billboardMesh.draw()

            GLES30.glDisable(GLES30.GL_BLEND)

            // Realme C53 30 FPS Frame Pacing Support
            val fpsCap = targetFps.coerceIn(24, 60)
            if (fpsCap <= 35) {
                val targetMs = 1000L / fpsCap
                val spentMs = (System.nanoTime() - frameStart) / 1_000_000L
                val sleepMs = targetMs - spentMs
                if (sleepMs > 1L) {
                    try {
                        Thread.sleep(sleepMs)
                    } catch (_: InterruptedException) {
                    }
                }
            }
        }

        fun release() {
            if (::litShader.isInitialized) litShader.delete()
            if (::unlitShader.isInitialized) unlitShader.delete()
            if (::skyShader.isInitialized) skyShader.delete()
            if (::waterShader.isInitialized) waterShader.delete()
            if (::billboardShader.isInitialized) billboardShader.delete()
            if (::hangarFloorShader.isInitialized) hangarFloorShader.delete()
            if (::rig.isInitialized) rig.release()
            if (::petRig.isInitialized) petRig.release()
            if (::skyQuad.isInitialized) skyQuad.release()
            if (::hangarMesh.isInitialized) hangarMesh.release()
            if (::neonMesh.isInitialized) neonMesh.release()
            if (::floorMesh.isInitialized) floorMesh.release()
            if (::podiumMesh.isInitialized) podiumMesh.release()
            if (::billboardMesh.isInitialized) billboardMesh.release()
            if (::islandMesh.isInitialized) islandMesh.release()
            if (::oceanMesh.isInitialized) oceanMesh.release()
            if (::aircraftMesh.isInitialized) aircraftMesh.release()
            if (::parachuteMesh.isInitialized) parachuteMesh.release()
            if (detailTexId != 0) GLES30.glDeleteTextures(1, intArrayOf(detailTexId), 0)
        }
    }
}
