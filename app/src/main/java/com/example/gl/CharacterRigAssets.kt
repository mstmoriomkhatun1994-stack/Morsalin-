package com.example.gl

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.model.AccessoryStyle
import com.example.model.BackpackStyle
import com.example.model.CharacterAppearance
import com.example.model.HairStyle
import com.example.model.HeadgearStyle
import com.example.model.OutfitStyle
import com.example.model.VictoryDanceStyle
import com.example.model.WeaponCategory
import com.example.model.WeaponSkin
import java.util.EnumMap
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class CharacterRigAssets {
    // Shared anatomical base meshes
    val headSkinMesh = MeshBuilder.buildHumanHeadSkinMesh()
    val eyesMesh = MeshBuilder.buildHumanEyesAndFeaturesMesh()
    val irisMesh = MeshBuilder.buildHumanIrisMesh()
    val eyelidsMesh = MeshBuilder.buildHumanEyelidsMesh()
    val pelvisMesh = MeshBuilder.buildPelvisBeltMesh()
    val upperArmMesh = MeshBuilder.buildUpperArmMesh()
    val forearmMesh = MeshBuilder.buildForearmSleeveMesh()
    val rightGloveMesh = MeshBuilder.buildGloveMesh(isLeftHand = false)
    val leftGloveMesh = MeshBuilder.buildGloveMesh(isLeftHand = true)
    val clothCapeMesh = MeshBuilder.buildClothCapeMesh()
    val hairTailMesh = MeshBuilder.buildLongHairTailMesh()
    val thighMesh = MeshBuilder.buildThighMesh()
    val shinBootMesh = MeshBuilder.buildShinBootMesh()
    val unitCube = MeshBuilder.buildUnitCube()

    // On-demand lazy GPU mesh caches (only requested character parts allocate VAOs/VBOs)
    private val hairMeshes = EnumMap<HairStyle, GlMesh>(HairStyle::class.java)
    private val headgearMeshes = EnumMap<HeadgearStyle, GlMesh>(HeadgearStyle::class.java)
    private val outfitMeshes = EnumMap<OutfitStyle, GlMesh>(OutfitStyle::class.java)
    private val backpackMeshes = EnumMap<BackpackStyle, GlMesh>(BackpackStyle::class.java)
    private val accessoryMeshes = EnumMap<AccessoryStyle, GlMesh>(AccessoryStyle::class.java)
    private val weaponMeshes = EnumMap<WeaponCategory, GlMesh>(WeaponCategory::class.java)

    private fun getHairMesh(style: HairStyle): GlMesh =
        hairMeshes.getOrPut(style) { MeshBuilder.buildHairStyleMesh(style) }

    private fun getHeadgearMesh(style: HeadgearStyle): GlMesh? {
        if (style == HeadgearStyle.NONE) return null
        return headgearMeshes.getOrPut(style) { MeshBuilder.buildHeadgearMesh(style)!! }
    }

    private fun getOutfitMesh(style: OutfitStyle): GlMesh =
        outfitMeshes.getOrPut(style) { MeshBuilder.buildOutfitTorsoMesh(style) }

    private fun getBackpackMesh(style: BackpackStyle): GlMesh? {
        if (style == BackpackStyle.NONE) return null
        return backpackMeshes.getOrPut(style) { MeshBuilder.buildBackpackMesh(style)!! }
    }

    private fun getAccessoryMesh(style: AccessoryStyle): GlMesh? {
        if (style == AccessoryStyle.NONE) return null
        return accessoryMeshes.getOrPut(style) { MeshBuilder.buildAccessoryMesh(style)!! }
    }

    private fun getWeaponMesh(category: WeaponCategory): GlMesh =
        weaponMeshes.getOrPut(category) { MeshBuilder.buildWeaponMesh(category) }

    fun release() {
        headSkinMesh.release()
        eyesMesh.release()
        irisMesh.release()
        eyelidsMesh.release()
        pelvisMesh.release()
        upperArmMesh.release()
        forearmMesh.release()
        rightGloveMesh.release()
        leftGloveMesh.release()
        clothCapeMesh.release()
        hairTailMesh.release()
        thighMesh.release()
        shinBootMesh.release()
        unitCube.release()
        hairMeshes.values.forEach { it.release() }
        headgearMeshes.values.forEach { it.release() }
        outfitMeshes.values.forEach { it.release() }
        backpackMeshes.values.forEach { it.release() }
        accessoryMeshes.values.forEach { it.release() }
        weaponMeshes.values.forEach { it.release() }
    }

    fun drawCharacter(
        vpMatrix: FloatArray,
        modelMatrix: FloatArray,
        mvpMatrix: FloatArray,
        litMvpLoc: Int,
        litModelLoc: Int,
        litTintColorLoc: Int,
        litTintMixLoc: Int,
        litHitFlashLoc: Int,
        litRoughnessLoc: Int,
        litMetallicLoc: Int,
        x: Float,
        y: Float,
        z: Float,
        yawDeg: Float,
        appearance: CharacterAppearance,
        weaponCategory: WeaponCategory?,
        weaponSkin: WeaponSkin?,
        isEnemy: Boolean,
        isAlive: Boolean,
        deathProgress: Float,
        stanceBlend: Float, // 1.0 standing, 0.62 crouch, 0.22 prone
        grounded: Boolean,
        vy: Float,
        moving: Boolean,
        sprinting: Boolean,
        stridePhase: Float,
        idlePhase: Float,
        recoilTimer: Float,
        reloadTimer: Float,
        weaponSwitchTimer: Float,
        muzzleFlashTimer: Float,
        hitFlash: Float,
        lowDetailLod: Boolean,
        victoryDance: VictoryDanceStyle? = null,
        victoryTime: Float = 0f,
        mirrorY: Boolean = false,
        mediumDetailLod: Boolean = false,
        isAds: Boolean = false
    ) {
        GLES30.glUniform1f(litHitFlashLoc, hitFlash)

        val op = appearance.operator
        val bsx = op.bodyScaleX
        val bsy = op.bodyScaleY

        val suit = appearance.resolveSuitRgb()
        val armorCol = appearance.skin.armorRgb
        val accent = if (isEnemy) floatArrayOf(0.96f, 0.20f, 0.16f) else appearance.skin.accentRgb
        val pants = appearance.pantsColorRgb
        val gloveCol = appearance.gloveColorRgb
        val skinTone = op.skinToneRgb
        val hairCol = appearance.hairColorRgb
        val eyeCol = op.eyeColorRgb

        val isProne = stanceBlend < 0.35f
        val proneFactor = ((0.62f - stanceBlend) / 0.40f).coerceIn(0f, 1f)
        val crouchLegScale = ((stanceBlend - 0.22f) / 0.78f).coerceIn(0.45f, 1.0f)

        val dancing = isAlive && victoryDance != null && !moving && !isProne

        // Dance root motion overrides
        var danceHopY = 0f
        var danceYawOffset = 0f
        var danceTorsoPitch = 0f
        var danceSquatScale = 1f
        if (dancing) {
            when (victoryDance!!) {
                VictoryDanceStyle.FIST_PUMP -> {
                    danceHopY = abs(sin(victoryTime * 4.6f)) * 0.20f
                    danceYawOffset = sin(victoryTime * 2.3f) * 14f
                    danceTorsoPitch = -6f + sin(victoryTime * 4.6f) * 8f
                }
                VictoryDanceStyle.NINJA_STANCE -> {
                    val pulse = (sin(victoryTime * 3.2f) * 0.5f + 0.5f)
                    danceSquatScale = 0.80f + pulse * 0.16f
                    danceYawOffset = -24f + sin(victoryTime * 1.6f) * 10f
                    danceTorsoPitch = -14f
                }
                VictoryDanceStyle.CYBER_FLEX -> {
                    danceHopY = abs(sin(victoryTime * 3.8f)) * 0.08f
                    danceYawOffset = sin(victoryTime * 2.0f) * 20f
                    danceTorsoPitch = 6f * sin(victoryTime * 3.8f)
                }
                VictoryDanceStyle.ROYAL_BOW -> {
                    val bowWave = ((sin(victoryTime * 2.2f) + 1f) * 0.5f)
                    danceTorsoPitch = -bowWave * 30f
                    danceSquatScale = 1f - bowWave * 0.06f
                }
                VictoryDanceStyle.LEGEND_SPIN -> {
                    danceYawOffset = (victoryTime * 160f) % 360f
                    danceHopY = abs(sin(victoryTime * 4.0f)) * 0.18f
                    danceTorsoPitch = -4f
                }
            }
        }

        val effYawDeg = yawDeg + danceYawOffset
        val effLegScaleY = bsy * crouchLegScale * danceSquatScale

        // Idle subtle breathing & weight shift
        val breath = if (!moving && isAlive && !dancing) sin(idlePhase * 2.1f) * 0.015f else 0f
        val idleSway = if (!moving && isAlive && !dancing) sin(idlePhase * 1.15f) * 2.5f else 0f

        // Walk / sprint / jump / dance leg kinematics + realistic hip bob & torso counter-twist
        val swingAmp = when {
            dancing && victoryDance == VictoryDanceStyle.FIST_PUMP -> 16f
            dancing && victoryDance == VictoryDanceStyle.LEGEND_SPIN -> 12f
            !grounded && isAlive -> 24f
            moving && sprinting -> 42f
            moving -> 28f
            else -> 0f
        }
        val strideSin = when {
            dancing -> sin(victoryTime * 4.6f)
            !grounded && isAlive -> 0.55f
            moving -> sin(stridePhase)
            else -> 0f
        }
        val strideCos = when {
            dancing -> cos(victoryTime * 4.6f)
            !grounded && isAlive -> -0.45f
            moving -> cos(stridePhase)
            else -> 0f
        }
        val strideBob = if (moving && grounded && !isProne && !dancing) abs(strideSin) * (if (sprinting) 0.052f else 0.028f) else 0f
        val effY = y + danceHopY + strideBob
        val torsoTwistYaw = if (moving && !isProne && !dancing) strideSin * (if (sprinting) 7.5f else 4.0f) else 0f

        val legPitchL = strideSin * swingAmp
        val legPitchR = -strideSin * swingAmp
        val kneeBendL = when {
            dancing && victoryDance == VictoryDanceStyle.NINJA_STANCE -> 32f
            !grounded -> 28f
            moving -> (-strideCos * 28f).coerceAtLeast(4f)
            else -> (1f - crouchLegScale * danceSquatScale) * 48f
        }
        val kneeBendR = when {
            dancing && victoryDance == VictoryDanceStyle.NINJA_STANCE -> 18f
            !grounded -> 18f
            moving -> (strideCos * 28f).coerceAtLeast(4f)
            else -> (1f - crouchLegScale * danceSquatScale) * 48f
        }

        val deathRot = deathProgress * 88f
        val bodyPitchDeg = deathRot + proneFactor * -78f
        val pelvisBaseY = if (isProne) 0.22f else 0.80f * effLegScaleY + breath * 0.4f
        val pelvisZ = if (isProne) 0.12f else 0f

        // 1. Pelvis + Tactical Belt
        setMat(modelMatrix, x, effY, z, effYawDeg + torsoTwistYaw * 0.35f, bodyPitchDeg, 0f, pelvisBaseY, pelvisZ, 0f, bsx, bsy, bsx, mirrorY)
        setPbr(litRoughnessLoc, litMetallicLoc, 0.64f, 0.08f)
        drawTinted(pelvisMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, pants[0], pants[1], pants[2], 0.75f)

        // 2. Articulated Legs (Thighs + Kneepads + Contoured Calves + Combat Boots)
        val legRootY = if (isProne) 0.16f else 0.76f * effLegScaleY
        val hipSpreadX = 0.115f * bsx
        val proneLegPitch = proneFactor * -82f
        val legCrawlSwing = if (isProne && moving) sin(stridePhase) * 14f else 0f

        // Left Thigh & Shin/Boot
        setMat(modelMatrix, x, effY, z, effYawDeg, 0f, -hipSpreadX, legRootY, pelvisZ + proneFactor * 0.25f, legPitchL + proneLegPitch + legCrawlSwing, bsx, effLegScaleY, bsx, mirrorY)
        setPbr(litRoughnessLoc, litMetallicLoc, 0.72f, 0.04f)
        drawTinted(thighMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, pants[0], pants[1], pants[2], 0.75f)
        if (!lowDetailLod) {
            Matrix.translateM(modelMatrix, 0, 0f, -0.38f, 0f)
            Matrix.rotateM(modelMatrix, 0, -kneeBendL * (1f - proneFactor * 0.6f), 1f, 0f, 0f)
            drawTinted(shinBootMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, pants[0], pants[1], pants[2], 0.52f)
        }

        // Right Thigh & Shin/Boot
        setMat(modelMatrix, x, effY, z, effYawDeg, 0f, hipSpreadX, legRootY, pelvisZ + proneFactor * 0.25f, legPitchR + proneLegPitch - legCrawlSwing, bsx, effLegScaleY, bsx, mirrorY)
        drawTinted(thighMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, pants[0], pants[1], pants[2], 0.75f)
        if (!lowDetailLod) {
            Matrix.translateM(modelMatrix, 0, 0f, -0.38f, 0f)
            Matrix.rotateM(modelMatrix, 0, -kneeBendR * (1f - proneFactor * 0.6f), 1f, 0f, 0f)
            drawTinted(shinBootMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, pants[0], pants[1], pants[2], 0.52f)
        }

        // 3. Customizable Outfit Torso + Backpack + Accessory + Dynamic Cloth Movement
        val torsoCenterY = if (isProne) 0.25f else pelvisBaseY + 0.31f * bsy + breath
        val torsoLean = if (isProne) -76f else if (dancing) danceTorsoPitch else if (moving && sprinting) -13f else -4f + idleSway * 0.4f
        val torsoZ = if (isProne) -0.25f else 0f
        val torsoYaw = effYawDeg + torsoTwistYaw
        setMat(modelMatrix, x, effY, z, torsoYaw, deathRot + torsoLean, 0f, torsoCenterY, torsoZ, 0f, bsx, bsy, bsx, mirrorY)
        setPbr(litRoughnessLoc, litMetallicLoc, 0.54f, 0.16f)
        val outfitMesh = getOutfitMesh(appearance.outfitStyle)
        drawTinted(outfitMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, suit[0], suit[1], suit[2], 0.72f)

        // Backpack, Accessory & Dynamic Cloth Scarf/Cape Sway (skipped on distant lowDetailLod)
        if (!lowDetailLod) {
            val bpMesh = getBackpackMesh(appearance.backpackStyle)
            if (bpMesh != null) {
                setMat(modelMatrix, x, effY, z, torsoYaw, deathRot + torsoLean, 0f, torsoCenterY, torsoZ, 0f, bsx, bsy, bsx, mirrorY)
                setPbr(litRoughnessLoc, litMetallicLoc, 0.42f, 0.32f)
                drawTinted(bpMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, armorCol[0], armorCol[1], armorCol[2], 0.35f)
            }

            val accMesh = getAccessoryMesh(appearance.accessory)
            if (accMesh != null) {
                setMat(modelMatrix, x, effY, z, torsoYaw, deathRot + torsoLean, 0f, torsoCenterY, torsoZ, 0f, bsx, bsy, bsx, mirrorY)
                setPbr(litRoughnessLoc, litMetallicLoc, 0.48f, 0.28f)
                drawTinted(accMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, accent[0], accent[1], accent[2], 0.42f)
            }

            // Dynamic Flowing Cloth Cape / Battle Scarf / Shinobi Sash (billows in wind, sprint, and jump)
            val hasFlowingCloth = appearance.accessory == AccessoryStyle.CAPE_SCARF ||
                appearance.outfitStyle == OutfitStyle.SHINOBI_CLOAK ||
                appearance.outfitStyle == OutfitStyle.DESERT_PONCHO
            if (hasFlowingCloth) {
                val windWave = sin(idlePhase * 3.4f + x * 0.4f) * (if (moving) 11f else 5.5f)
                val sprintBillow = if (moving && sprinting) 32f else if (moving) 18f else 7f
                val jumpUpdraft = if (!grounded) (-vy * 3.2f).coerceIn(-12f, 26f) else 0f
                val clothPitch = sprintBillow + windWave + jumpUpdraft
                val clothRoll = cos(idlePhase * 2.5f) * (if (moving) 7f else 3f)
                val clothCol = if (appearance.accessory == AccessoryStyle.CAPE_SCARF) accent else suit

                setMat(modelMatrix, x, effY, z, torsoYaw, deathRot + torsoLean, 0f, torsoCenterY + 0.22f * bsy, torsoZ + 0.145f, clothPitch, bsx, bsy, bsx, mirrorY)
                Matrix.rotateM(modelMatrix, 0, clothRoll, 0f, 0f, 1f)
                setPbr(litRoughnessLoc, litMetallicLoc, 0.76f, 0.02f)
                drawTinted(clothCapeMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, clothCol[0], clothCol[1], clothCol[2], 0.85f)
            }

            // Tactical Chest Insignia Trim (Enemy vs Ally visual distinction)
            setMat(modelMatrix, x, effY, z, torsoYaw, deathRot + torsoLean, 0f, torsoCenterY, torsoZ, 0f, bsx, bsy, bsx, mirrorY)
            Matrix.translateM(modelMatrix, 0, 0f, 0.11f, -0.158f)
            Matrix.scaleM(modelMatrix, 0, 0.25f, 0.044f, 0.022f)
            drawTinted(unitCube, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, accent[0], accent[1], accent[2], 1.0f)
        }

        // 4. Head (Sculpted Skin, Sclera/Pupil/Catchlight/Brow/Lips, Iris, Blinking/Expressive Eyelids, Hair + Flowing Locks, Headgear)
        val headY = if (isProne) 0.42f else torsoCenterY + 0.30f * bsy + breath
        val headZ = if (isProne) -0.62f else -0.02f
        val headYawOffset = if (dancing && victoryDance == VictoryDanceStyle.NINJA_STANCE) 16f else idleSway - torsoTwistYaw * 0.45f
        val headPitchOffset = if (dancing && victoryDance == VictoryDanceStyle.ROYAL_BOW) danceTorsoPitch * 0.65f else if (isAds) -4f else 0f
        setMat(modelMatrix, x, effY, z, torsoYaw + headYawOffset, deathRot + headPitchOffset, 0f, headY, headZ, 0f, 1f, 1f, 1f, mirrorY)
        setPbr(litRoughnessLoc, litMetallicLoc, 0.56f, 0.02f)
        drawTinted(headSkinMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, skinTone[0], skinTone[1], skinTone[2], 0.92f)

        if (!lowDetailLod) {
            if (!mediumDetailLod) {
                drawTinted(eyesMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, 1f, 1f, 1f, 0f)
                drawTinted(irisMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, eyeCol[0], eyeCol[1], eyeCol[2], 0.95f)

                // Realistic natural blinking + combat squint expression
                val blinkCycle = ((idlePhase + x * 0.13f) % 3.8f)
                val blinkAmount = when {
                    !isAlive -> 1.0f
                    hitFlash > 0.1f -> 0.85f
                    blinkCycle < 0.14f -> sin((blinkCycle / 0.14f) * Math.PI.toFloat())
                    isAds -> 0.30f
                    else -> 0.10f
                }
                if (blinkAmount > 0.03f) {
                    setMat(modelMatrix, x, effY, z, torsoYaw + headYawOffset, deathRot + headPitchOffset, 0f, headY, headZ, 0f, 1f, 1f, 1f, mirrorY)
                    Matrix.translateM(modelMatrix, 0, 0f, 0.155f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 1f, blinkAmount, 1f)
                    drawTinted(eyelidsMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, skinTone[0], skinTone[1], skinTone[2], 0.92f)
                }
            }

            setMat(modelMatrix, x, effY, z, torsoYaw + headYawOffset, deathRot + headPitchOffset, 0f, headY, headZ, 0f, 1f, 1f, 1f, mirrorY)
            setPbr(litRoughnessLoc, litMetallicLoc, 0.78f, 0.0f)
            drawTinted(getHairMesh(appearance.hairStyle), vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, hairCol[0], hairCol[1], hairCol[2], 0.94f)

            // Dynamic flowing long hair tail when hairStyle == LONG_FLOW
            if (appearance.hairStyle == HairStyle.LONG_FLOW &&
                (appearance.headgear == HeadgearStyle.NONE || appearance.headgear == HeadgearStyle.PHANTOM_MASK || appearance.headgear == HeadgearStyle.SPEC_OPS_BERET)
            ) {
                val hairWave = sin(idlePhase * 3.1f + 1.2f) * (if (moving) 9f else 4f)
                val hairPitch = (if (moving && sprinting) 24f else if (moving) 14f else 5f) + hairWave
                setMat(modelMatrix, x, effY, z, torsoYaw + headYawOffset, deathRot + headPitchOffset, 0f, headY + 0.17f, headZ + 0.115f, hairPitch, 1f, 1f, 1f, mirrorY)
                drawTinted(hairTailMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, hairCol[0], hairCol[1], hairCol[2], 0.94f)
            }
        }

        // Customizable Tactical Headgear (Helmet / Beret / Phantom Mask+Visor / NVG / Samurai Crest / Hood)
        val hgMesh = getHeadgearMesh(appearance.headgear)
        if (hgMesh != null) {
            setMat(modelMatrix, x, effY, z, torsoYaw + headYawOffset, deathRot + headPitchOffset, 0f, headY, headZ, 0f, 1f, 1f, 1f, mirrorY)
            setPbr(litRoughnessLoc, litMetallicLoc, 0.42f, 0.24f)
            val hgTint = if (isEnemy && appearance.headgear == HeadgearStyle.SPEC_OPS_BERET) floatArrayOf(0.75f, 0.12f, 0.12f) else armorCol
            drawTinted(hgMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, hgTint[0], hgTint[1], hgTint[2], 0.58f)
        }

        // 5. Two-Handed Weapon Holding Arms + Detailed 5-Finger Gloves + Weapon + Victory Dance Arms
        if (isAlive) {
            val weaponY = if (isProne) 0.26f else torsoCenterY + 0.09f * bsy
            val weaponZ = if (isProne) -0.78f else -0.34f * bsx
            val shoulderY = if (isProne) 0.34f else torsoCenterY + 0.21f * bsy
            val shoulderZ = if (isProne) -0.45f else -0.02f
            val shoulderX = 0.255f * bsx

            val recoilZ = if (recoilTimer > 0f) (recoilTimer / 0.11f) * 0.11f else 0f
            val switchDipDeg = if (weaponSwitchTimer > 0f) -(weaponSwitchTimer / 0.30f) * 48f else 0f
            // 2-stage reload animation: dip weapon & cycle left hand down to mag pouch and back up
            val reloadWave = if (reloadTimer > 0f) sin((reloadTimer * 3.6f).coerceIn(0f, Math.PI.toFloat())) else 0f
            val reloadTiltDeg = reloadWave * -38f
            val runArmSwing = if (moving && sprinting && recoilTimer <= 0f) sin(stridePhase) * 18f else 0f

            if (!lowDetailLod) {
                val twoHanded = weaponCategory != WeaponCategory.PISTOL && weaponCategory != WeaponCategory.GRENADE

                val rightUpperPitch: Float
                val rightUpperRoll: Float
                val rightForePitch: Float
                val leftUpperPitch: Float
                val leftUpperRoll: Float
                val leftForePitch: Float
                val leftForeYaw: Float

                if (dancing) {
                    when (victoryDance!!) {
                        VictoryDanceStyle.FIST_PUMP -> {
                            val pump = sin(victoryTime * 9.2f) * 26f
                            rightUpperPitch = 132f + pump
                            rightUpperRoll = -18f
                            rightForePitch = 34f
                            leftUpperPitch = 18f - pump * 0.4f
                            leftUpperRoll = 16f
                            leftForePitch = 42f
                            leftForeYaw = 0f
                        }
                        VictoryDanceStyle.NINJA_STANCE -> {
                            rightUpperPitch = 98f + sin(victoryTime * 3.2f) * 10f
                            rightUpperRoll = 26f
                            rightForePitch = 52f
                            leftUpperPitch = 98f - sin(victoryTime * 3.2f) * 10f
                            leftUpperRoll = -26f
                            leftForePitch = 52f
                            leftForeYaw = 15f
                        }
                        VictoryDanceStyle.CYBER_FLEX -> {
                            val pulse = sin(victoryTime * 4.8f) * 12f
                            rightUpperPitch = 86f + pulse
                            rightUpperRoll = -62f
                            rightForePitch = 78f
                            leftUpperPitch = 86f - pulse
                            leftUpperRoll = 62f
                            leftForePitch = 78f
                            leftForeYaw = 0f
                        }
                        VictoryDanceStyle.ROYAL_BOW -> {
                            val salute = ((sin(victoryTime * 2.2f) + 1f) * 0.5f) * 18f
                            rightUpperPitch = 104f + salute
                            rightUpperRoll = 14f
                            rightForePitch = 58f
                            leftUpperPitch = 12f
                            leftUpperRoll = 10f
                            leftForePitch = 28f
                            leftForeYaw = 0f
                        }
                        VictoryDanceStyle.LEGEND_SPIN -> {
                            rightUpperPitch = 138f
                            rightUpperRoll = -38f
                            rightForePitch = 14f
                            leftUpperPitch = 138f
                            leftUpperRoll = 38f
                            leftForePitch = 14f
                            leftForeYaw = 0f
                        }
                    }
                } else {
                    rightUpperPitch = 42f + switchDipDeg * 0.4f + recoilZ * 60f + reloadTiltDeg * 0.25f
                    rightUpperRoll = 0f
                    rightForePitch = 48f + reloadTiltDeg * 0.3f
                    leftUpperPitch = if (twoHanded) 48f + reloadWave * -48f + runArmSwing * 0.25f else 14f + strideSin * 26f
                    leftUpperRoll = if (twoHanded) 26f - reloadWave * 16f else 6f
                    leftForePitch = if (twoHanded) 42f - reloadWave * 22f else 20f
                    leftForeYaw = if (twoHanded) 22f - reloadWave * 18f else 0f
                }

                // Right Upper Arm & Forearm + Detailed 5-Finger Right Glove
                setMat(modelMatrix, x, effY, z, torsoYaw, 0f, shoulderX, shoulderY, shoulderZ, rightUpperPitch, bsx, bsy, bsx, mirrorY)
                if (rightUpperRoll != 0f) Matrix.rotateM(modelMatrix, 0, rightUpperRoll, 0f, 0f, 1f)
                setPbr(litRoughnessLoc, litMetallicLoc, 0.62f, 0.06f)
                drawTinted(upperArmMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, suit[0], suit[1], suit[2], 0.80f)
                Matrix.translateM(modelMatrix, 0, 0f, -0.26f, 0f)
                Matrix.rotateM(modelMatrix, 0, rightForePitch, 1f, 0f, 0f)
                Matrix.rotateM(modelMatrix, 0, -10f, 0f, 0f, 1f)
                drawTinted(forearmMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, suit[0], suit[1], suit[2], 0.72f)
                if (!mediumDetailLod) {
                    setPbr(litRoughnessLoc, litMetallicLoc, 0.48f, 0.14f)
                    drawTinted(rightGloveMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, gloveCol[0], gloveCol[1], gloveCol[2], 0.86f)
                }

                // Left Upper Arm & Forearm + Detailed 5-Finger Left Glove
                setMat(modelMatrix, x, effY, z, torsoYaw, 0f, -shoulderX, shoulderY, shoulderZ, leftUpperPitch, bsx, bsy, bsx, mirrorY)
                Matrix.rotateM(modelMatrix, 0, leftUpperRoll, 0f, 0f, 1f)
                setPbr(litRoughnessLoc, litMetallicLoc, 0.62f, 0.06f)
                drawTinted(upperArmMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, suit[0], suit[1], suit[2], 0.80f)
                Matrix.translateM(modelMatrix, 0, 0f, -0.26f, 0f)
                Matrix.rotateM(modelMatrix, 0, leftForePitch, 1f, 0f, 0f)
                if (leftForeYaw != 0f) Matrix.rotateM(modelMatrix, 0, leftForeYaw, 0f, 1f, 0f)
                drawTinted(forearmMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, suit[0], suit[1], suit[2], 0.72f)
                if (!mediumDetailLod) {
                    setPbr(litRoughnessLoc, litMetallicLoc, 0.48f, 0.14f)
                    drawTinted(leftGloveMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, gloveCol[0], gloveCol[1], gloveCol[2], 0.86f)
                }
            }

            if (weaponCategory != null && !dancing) {
                val wMesh = getWeaponMesh(weaponCategory)
                val wCol = weaponSkin?.primaryRgb ?: floatArrayOf(0.20f, 0.22f, 0.25f)
                setMat(modelMatrix, x, effY, z, torsoYaw, 0f, 0.16f * bsx, weaponY, weaponZ + recoilZ, reloadTiltDeg + switchDipDeg + recoilZ * 45f, 1f, 1f, 1f, mirrorY)
                setPbr(litRoughnessLoc, litMetallicLoc, 0.28f, 0.72f)
                drawTinted(wMesh, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, wCol[0], wCol[1], wCol[2], 0.65f)

                if (muzzleFlashTimer > 0f) {
                    val flashScale = 0.24f + (muzzleFlashTimer / 0.065f) * 0.18f
                    setMat(modelMatrix, x, effY, z, torsoYaw, 0f, 0.16f * bsx, weaponY + 0.02f, weaponZ - 0.68f, 45f, flashScale, flashScale, flashScale, mirrorY)
                    setPbr(litRoughnessLoc, litMetallicLoc, 0.2f, 0.0f)
                    drawTinted(unitCube, vpMatrix, modelMatrix, mvpMatrix, litMvpLoc, litModelLoc, litTintColorLoc, litTintMixLoc, 1.0f, 0.86f, 0.28f, 1f)
                }
            }
        }

        setPbr(litRoughnessLoc, litMetallicLoc, 0.65f, 0.08f)
        GLES30.glUniform1f(litHitFlashLoc, 0f)
    }

    private fun setMat(
        modelMatrix: FloatArray,
        bx: Float, by: Float, bz: Float,
        yawDeg: Float, bodyPitchDeg: Float,
        lx: Float, ly: Float, lz: Float,
        localPitchDeg: Float,
        sx: Float, sy: Float, sz: Float,
        mirrorY: Boolean = false
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        if (mirrorY) {
            Matrix.scaleM(modelMatrix, 0, 1f, -1f, 1f)
        }
        Matrix.translateM(modelMatrix, 0, bx, by, bz)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        if (bodyPitchDeg != 0f) Matrix.rotateM(modelMatrix, 0, bodyPitchDeg, 1f, 0f, 0f)
        Matrix.translateM(modelMatrix, 0, lx, ly, lz)
        if (localPitchDeg != 0f) Matrix.rotateM(modelMatrix, 0, localPitchDeg, 1f, 0f, 0f)
        if (sx != 1f || sy != 1f || sz != 1f) Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
    }

    private fun setPbr(roughLoc: Int, metalLoc: Int, rough: Float, metallic: Float) {
        if (roughLoc >= 0) GLES30.glUniform1f(roughLoc, rough)
        if (metalLoc >= 0) GLES30.glUniform1f(metalLoc, metallic)
    }

    private fun drawTinted(
        mesh: GlMesh,
        vpMatrix: FloatArray,
        modelMatrix: FloatArray,
        mvpMatrix: FloatArray,
        litMvpLoc: Int,
        litModelLoc: Int,
        litTintColorLoc: Int,
        litTintMixLoc: Int,
        r: Float, g: Float, b: Float,
        tintMix: Float
    ) {
        GLES30.glUniform3f(litTintColorLoc, r, g, b)
        GLES30.glUniform1f(litTintMixLoc, tintMix)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(litMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(litModelLoc, 1, false, modelMatrix, 0)
        mesh.draw()
        GLES30.glUniform1f(litTintMixLoc, 0f)
    }
}
