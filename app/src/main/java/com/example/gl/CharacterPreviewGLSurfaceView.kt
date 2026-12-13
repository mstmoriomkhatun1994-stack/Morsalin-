package com.example.gl

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import com.example.data.GameCatalog
import com.example.model.CharacterAppearance
import com.example.model.WeaponCategory
import com.example.model.WeaponSkin
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class CharacterPreviewPose(val label: String) {
    IDLE("IDLE"),
    WALK("WALK"),
    RUN("RUN"),
    JUMP("JUMP"),
    CROUCH("CROUCH"),
    SHOOT("FIRE"),
    RELOAD("RELOAD"),
    VICTORY("VICTORY")
}

class CharacterPreviewGLSurfaceView(context: Context) : GLSurfaceView(context) {

    private val previewRenderer = PreviewRenderer()
    private var prevTouchX = 0f

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                previewRenderer.zoomFactor = (previewRenderer.zoomFactor * detector.scaleFactor).coerceIn(0.65f, 1.75f)
                return true
            }
        }
    )

    init {
        setEGLContextClientVersion(3)
        setRenderer(previewRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    fun updateSelection(
        appearance: CharacterAppearance,
        weaponCategory: WeaponCategory,
        weaponSkin: WeaponSkin,
        pose: CharacterPreviewPose
    ) {
        previewRenderer.appearance = appearance
        previewRenderer.weaponCategory = weaponCategory
        previewRenderer.weaponSkin = weaponSkin
        previewRenderer.pose = pose
    }

    fun adjustZoom(delta: Float) {
        previewRenderer.zoomFactor = (previewRenderer.zoomFactor + delta).coerceIn(0.65f, 1.75f)
    }

    fun resetCamera() {
        previewRenderer.zoomFactor = 1.0f
        previewRenderer.manualYawDeg = 18f
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                prevTouchX = event.x
                previewRenderer.autoSpinPaused = true
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!scaleDetector.isInProgress && event.pointerCount == 1) {
                    val dx = event.x - prevTouchX
                    prevTouchX = event.x
                    previewRenderer.manualYawDeg += dx * 0.52f
                } else {
                    prevTouchX = event.x
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                previewRenderer.autoSpinPaused = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDetachedFromWindow() {
        queueEvent { previewRenderer.release() }
        super.onDetachedFromWindow()
    }

    private class PreviewRenderer : Renderer {
        @Volatile var appearance: CharacterAppearance = GameCatalog.defaultAppearanceFor(GameCatalog.getOperator("op_shadow_ninja"))
        @Volatile var weaponCategory: WeaponCategory = WeaponCategory.ASSAULT_RIFLE
        @Volatile var weaponSkin: WeaponSkin = WeaponSkin.SOLAR_EMBER
        @Volatile var pose: CharacterPreviewPose = CharacterPreviewPose.IDLE
        @Volatile var manualYawDeg: Float = 18f
        @Volatile var autoSpinPaused: Boolean = false
        @Volatile var zoomFactor: Float = 1.0f

        private lateinit var litShader: ShaderProgram
        private lateinit var rig: CharacterRigAssets
        private lateinit var pedestalMesh: GlMesh
        private var detailTexId = 0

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

        private val projMatrix = FloatArray(16)
        private val viewMatrix = FloatArray(16)
        private val vpMatrix = FloatArray(16)
        private val modelMatrix = FloatArray(16)
        private val mvpMatrix = FloatArray(16)

        private var lastNanos = System.nanoTime()
        private var elapsed = 0f
        private var shootPulseTimer = 0f
        private var reloadCycleTimer = 0f
        private var aspect = 1f

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            GLES30.glEnable(GLES30.GL_DEPTH_TEST)
            GLES30.glEnable(GLES30.GL_CULL_FACE)
            GLES30.glCullFace(GLES30.GL_BACK)
            GLES30.glClearColor(0.055f, 0.075f, 0.115f, 1f)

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

            rig = CharacterRigAssets()
            pedestalMesh = buildPedestalMesh()
            detailTexId = TextureGenerator.createStructureMaterialTexture(64)
        }

        override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
            GLES30.glViewport(0, 0, width, height)
            aspect = width.toFloat() / height.coerceAtLeast(1)
            Matrix.perspectiveM(projMatrix, 0, 38f, aspect, 0.3f, 35f)
        }

        override fun onDrawFrame(gl: GL10?) {
            val now = System.nanoTime()
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            lastNanos = now
            elapsed += dt

            val curAppearance = appearance
            val curPose = pose

            if (!autoSpinPaused && curPose != CharacterPreviewPose.VICTORY) {
                manualYawDeg = (manualYawDeg + dt * 15f) % 360f
            }

            if (curPose == CharacterPreviewPose.SHOOT) {
                shootPulseTimer -= dt
                if (shootPulseTimer <= -0.16f) shootPulseTimer = 0.085f
            } else {
                shootPulseTimer = 0f
            }

            if (curPose == CharacterPreviewPose.RELOAD) {
                reloadCycleTimer = (reloadCycleTimer + dt) % 1.4f
            } else {
                reloadCycleTimer = 0f
            }

            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

            val zoom = zoomFactor.coerceIn(0.65f, 1.75f)
            val baseCamDist = 3.65f / zoom
            val zoomT = ((zoom - 1.0f) / 0.75f).coerceIn(0f, 1f)
            val lookY = 0.96f + zoomT * 0.38f
            val camY = lookY + 0.22f * (1f - zoomT * 0.6f)
            val camX = sin(Math.toRadians(6.0)).toFloat() * baseCamDist
            val camZ = -cos(Math.toRadians(6.0)).toFloat() * baseCamDist

            Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0f, lookY, 0f, 0f, 1f, 0f)
            Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

            litShader.use()
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, detailTexId)
            GLES30.glUniform1i(litDetailTexLoc, 0)
            GLES30.glUniform1f(litUseTexLoc, 0f)
            GLES30.glUniform1f(litTexScaleLoc, 1.0f)
            GLES30.glUniform3f(litSunDirLoc, 0.55f, 0.78f, -0.45f)
            GLES30.glUniform3f(litSunColorLoc, 1.12f, 1.05f, 0.96f)
            GLES30.glUniform3f(litCamPosLoc, camX, camY, camZ)
            GLES30.glUniform3f(litFogColorLoc, 0.055f, 0.075f, 0.115f)
            GLES30.glUniform1f(litFogDensityLoc, 0.01f)
            GLES30.glUniform1f(litEnableSpecLoc, 1f)
            GLES30.glUniform1f(litHitFlashLoc, 0f)

            // Draw rotating metallic tactical pedestal
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.rotateM(modelMatrix, 0, manualYawDeg * 0.5f, 0f, 1f, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(litMvpLoc, 1, false, mvpMatrix, 0)
            GLES30.glUniformMatrix4fv(litModelLoc, 1, false, modelMatrix, 0)
            val acc = curAppearance.skin.accentRgb
            GLES30.glUniform3f(litTintColorLoc, acc[0], acc[1], acc[2])
            GLES30.glUniform1f(litTintMixLoc, 0.28f)
            if (litRoughnessLoc >= 0) GLES30.glUniform1f(litRoughnessLoc, 0.30f)
            if (litMetallicLoc >= 0) GLES30.glUniform1f(litMetallicLoc, 0.68f)
            pedestalMesh.draw()
            GLES30.glUniform1f(litTintMixLoc, 0f)

            // Pose animation states
            val isWalking = curPose == CharacterPreviewPose.WALK
            val isRunning = curPose == CharacterPreviewPose.RUN
            val isJumping = curPose == CharacterPreviewPose.JUMP
            val isShooting = curPose == CharacterPreviewPose.SHOOT && shootPulseTimer > 0f
            val isReloading = curPose == CharacterPreviewPose.RELOAD && reloadCycleTimer < 1.05f
            val isVictory = curPose == CharacterPreviewPose.VICTORY

            val jumpPhase = if (isJumping) abs(sin(elapsed * 4.2f)) else 0f
            val jumpY = jumpPhase * 0.42f
            val stridePhase = when {
                isRunning -> elapsed * 9.5f
                isWalking -> elapsed * 5.8f
                else -> 0f
            }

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
                y = 0.08f + jumpY,
                z = 0f,
                yawDeg = manualYawDeg,
                appearance = curAppearance,
                weaponCategory = weaponCategory,
                weaponSkin = weaponSkin,
                isEnemy = false,
                isAlive = true,
                deathProgress = 0f,
                stanceBlend = if (curPose == CharacterPreviewPose.CROUCH) 0.62f else 1.0f,
                grounded = !isJumping || jumpPhase < 0.08f,
                vy = 0f,
                moving = isWalking || isRunning,
                sprinting = isRunning,
                stridePhase = stridePhase,
                idlePhase = elapsed,
                recoilTimer = if (isShooting) 0.09f else 0f,
                reloadTimer = if (isReloading) 0.6f else 0f,
                weaponSwitchTimer = 0f,
                muzzleFlashTimer = if (isShooting) 0.055f else 0f,
                hitFlash = 0f,
                lowDetailLod = false,
                victoryDance = if (isVictory) curAppearance.operator.victoryDance else null,
                victoryTime = elapsed
            )
        }

        private fun buildPedestalMesh(): GlMesh {
            val acc = MeshAccumulator(2048)
            acc.addCylinder(0f, -0.06f, 0f, 0.88f, 0.80f, 0.14f, 24, 0.14f, 0.17f, 0.22f)
            acc.addCylinder(0f, 0.06f, 0f, 0.82f, 0.82f, 0.03f, 24, 0.92f, 0.62f, 0.14f)
            return acc.buildGlMesh()
        }

        fun release() {
            if (::litShader.isInitialized) litShader.delete()
            if (::rig.isInitialized) rig.release()
            if (::pedestalMesh.isInitialized) pedestalMesh.release()
            if (detailTexId != 0) GLES30.glDeleteTextures(1, intArrayOf(detailTexId), 0)
        }
    }
}
