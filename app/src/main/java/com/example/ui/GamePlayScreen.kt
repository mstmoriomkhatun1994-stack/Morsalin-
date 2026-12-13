package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirlineSeatFlat
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FlightLand
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.GameSimulation
import com.example.engine.HudSnapshot
import com.example.engine.MatchPhase
import com.example.gl.BattleRoyaleGLSurfaceView
import com.example.input.GyroscopeController
import com.example.model.GraphicsQuality
import com.example.model.HudButtonLayout
import com.example.model.HudControlId
import com.example.model.TimeOfDay
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.MoltenAmber
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TacticalGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun GamePlayScreen(
    simulation: GameSimulation,
    viewModel: GameViewModel
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    var hud by remember(simulation) { mutableStateOf(simulation.getHudSnapshot()) }
    var isPaused by remember { mutableStateOf(false) }
    var customizingHud by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val gyroController = remember(context, simulation) {
        GyroscopeController(context) { yawDelta, pitchDelta ->
            simulation.applyCameraDelta(yawDelta, pitchDelta, isGyroInput = true)
        }
    }
    DisposableEffect(gyroController, profile.settings.gyroEnabled, isPaused, customizingHud, hud.phase) {
        val active = profile.settings.gyroEnabled &&
            !isPaused &&
            !customizingHud &&
            (hud.phase == MatchPhase.COMBAT || hud.phase == MatchPhase.PARACHUTING)
        gyroController.setEnabled(active)
        onDispose { gyroController.release() }
    }

    DisposableEffect(viewModel, isPaused, customizingHud, hud.phase) {
        val ambientActive = !isPaused &&
            !customizingHud &&
            (hud.phase == MatchPhase.IN_PLANE || hud.phase == MatchPhase.PARACHUTING || hud.phase == MatchPhase.COMBAT)
        if (ambientActive) {
            viewModel.soundEngine.startAmbientLoop()
        } else {
            viewModel.soundEngine.stopAmbientLoop()
        }
        onDispose { viewModel.soundEngine.stopAmbientLoop() }
    }

    BackHandler {
        when {
            customizingHud -> customizingHud = false
            hud.phase == MatchPhase.VICTORY || hud.phase == MatchPhase.ELIMINATED -> viewModel.exitMatch()
            else -> isPaused = !isPaused
        }
    }

    // Poll HUD state cleanly at ~25 FPS for crisp bars, timer, and mini-map
    LaunchedEffect(simulation) {
        while (true) {
            val snap = simulation.getHudSnapshot()
            hud = snap
            if (snap.phase == MatchPhase.VICTORY || snap.phase == MatchPhase.ELIMINATED) {
                viewModel.recordMatchResultIfNeeded(
                    won = snap.phase == MatchPhase.VICTORY,
                    kills = snap.kills,
                    damage = snap.damageDealt
                )
            }
            delay(40L)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        // 3D OpenGL ES 3.0 Viewport
        var glViewRef by remember { mutableStateOf<BattleRoyaleGLSurfaceView?>(null) }
        AndroidView(
            factory = { ctx ->
                BattleRoyaleGLSurfaceView(ctx, simulation).also { glViewRef = it }
            },
            modifier = Modifier.fillMaxSize()
        )
        DisposableEffect(glViewRef, isPaused, customizingHud) {
            if (isPaused || customizingHud) glViewRef?.onPause() else glViewRef?.onResume()
            onDispose { }
        }

        // Sniper Optical Scope Overlay
        if (hud.isSniperAds && hud.phase == MatchPhase.COMBAT) {
            SniperScopeOverlay(zoomLabel = hud.scopeZoomLabel)
        }

        // Red damage taken border pulse
        if (hud.damageTakenFlash) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(8.dp, CrimsonAlert.copy(alpha = 0.65f))
            )
        }

        // Full-screen right-side camera swipe look surface (pointer-isolated + deadzone against palm/edge glitches)
        if (!isPaused && !customizingHud && hud.phase != MatchPhase.VICTORY && hud.phase != MatchPhase.ELIMINATED) {
            Row(modifier = Modifier.fillMaxSize()) {
                Spacer(modifier = Modifier.weight(0.42f).fillMaxHeight())
                Box(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight()
                        .pointerInput(simulation) {
                            awaitPointerEventScope {
                                var lookPointerId: PointerId? = null
                                val edgeMarginPx = 14f
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    val tracked = lookPointerId?.let { id ->
                                        event.changes.firstOrNull { it.id == id }
                                    }
                                    if (tracked == null || !tracked.pressed) {
                                        lookPointerId = null
                                        val candidate = event.changes.firstOrNull { change ->
                                            change.pressed &&
                                                change.position.x > edgeMarginPx &&
                                                change.position.x < size.width - edgeMarginPx &&
                                                change.position.y > edgeMarginPx &&
                                                change.position.y < size.height - edgeMarginPx
                                        }
                                        if (candidate != null) {
                                            lookPointerId = candidate.id
                                        }
                                    } else {
                                        val delta = tracked.positionChange()
                                        val dx = delta.x.coerceIn(-75f, 75f)
                                        val dy = delta.y.coerceIn(-75f, 75f)
                                        if (abs(dx) > 1.0f || abs(dy) > 1.0f) {
                                            simulation.applyCameraDelta(dx * 0.0046f, -dy * 0.0036f)
                                        }
                                        tracked.consume()
                                    }
                                }
                            }
                        }
                )
            }
        }

        // Crosshair Center + ADS Zoom Badge
        if (hud.phase == MatchPhase.COMBAT && !hud.isSniperAds) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CrosshairReticle(
                    isAds = hud.isAds,
                    hitMarker = hud.hitMarkerActive
                )
                if (hud.isAds && hud.scopeZoomLabel != "1X") {
                    Text(
                        text = hud.scopeZoomLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Safe-area HUD Layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(10.dp)
        ) {
            // Top-Left: Live Mini-Map & Zone Timer
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TacticalMiniMap(hud = hud, halfSize = simulation.world.halfSize)
                ZoneStatusBadge(hud = hud)
            }

            // Top-Center: Kill Feed & Alerts
            Column(
                modifier = Modifier.align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (hud.outsideSafeZone) {
                    Surface(
                        color = CrimsonAlert.copy(alpha = 0.90f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("OUTSIDE SAFE ZONE — MOVE TO WHITE CIRCLE", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                }
                hud.killFeed.take(3).forEach { entry ->
                    Surface(
                        color = ObsidianBg.copy(alpha = 0.68f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, if (entry.killerIsPlayer) SolarGold else SlateBorder)
                    ) {
                        Text(
                            text = "${entry.killerName} [${entry.weaponName}] ${entry.victimName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (entry.killerIsPlayer) SolarGold else TextPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Top-Right: Live FPS/Quality Badge, Alive, Kills & Pause Button
            Column(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HudCounterPill(label = "ALIVE", value = "${hud.aliveCount}", accent = TextPrimary)
                    HudCounterPill(label = "KILLS", value = "${hud.kills}", accent = MoltenAmber)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianBg.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, SlateBorder)
                    ) {
                        IconButton(
                            onClick = { isPaused = true },
                            modifier = Modifier.size(44.dp).testTag("pause_button")
                        ) {
                            Icon(Icons.Filled.Pause, contentDescription = "Pause", tint = TextPrimary)
                        }
                    }
                }
                if (profile.settings.showFps) {
                    FpsMonitorBadge(
                        fps = hud.currentFps,
                        qualityLabel = hud.activeQualityLabel,
                        autoScaled = hud.autoScaledDown
                    )
                }
            }

            // Plane Eject Prompt
            if (hud.phase == MatchPhase.IN_PLANE) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "AIRBORNE OVER ${simulation.world.config.name.uppercase()}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { simulation.input.ejectPlaneRequested = true },
                        modifier = Modifier.height(52.dp).testTag("eject_plane_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = MoltenAmber, contentColor = ObsidianBg)
                    ) {
                        Icon(Icons.Filled.FlightLand, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("JUMP / PARACHUTE (${hud.planeSecondsLeft}s)", style = MaterialTheme.typography.titleLarge)
                    }
                }
            } else if (hud.phase == MatchPhase.PARACHUTING) {
                Surface(
                    modifier = Modifier.align(Alignment.Center).padding(top = 80.dp),
                    color = ObsidianBg.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "STEER WITH LEFT STICK • SWIPE RIGHT TO LOOK",
                        style = MaterialTheme.typography.labelLarge,
                        color = CyberCyan,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Customizable Movement & Combat Action Controls
            val layouts = profile.settings.hudLayouts
            if (hud.phase != MatchPhase.IN_PLANE && hud.phase != MatchPhase.VICTORY && hud.phase != MatchPhase.ELIMINATED && !customizingHud) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val density = LocalDensity.current
                    val stageW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                    val stageH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

                    fun placeOffset(controlId: HudControlId, sizeDp: Dp): IntOffset {
                        val lay = layouts[controlId] ?: HudButtonLayout(0.5f, 0.5f, 1f)
                        val sizePx = with(density) { sizeDp.toPx() }
                        return IntOffset(
                            x = (lay.xFraction * stageW - sizePx * 0.5f).roundToInt(),
                            y = (lay.yFraction * stageH - sizePx * 0.5f).roundToInt()
                        )
                    }

                    // Virtual Joystick
                    val joyScale = layouts[HudControlId.JOYSTICK]?.scale ?: 1f
                    val joySize = (116f * joyScale).dp
                    Box(modifier = Modifier.offset { placeOffset(HudControlId.JOYSTICK, joySize) }) {
                        VirtualJoystick(
                            joystickSize = joySize,
                            onMove = { x, y ->
                                simulation.input.moveX = x
                                simulation.input.moveY = y
                            }
                        )
                    }

                    // Sprint Toggle
                    val sprintScale = layouts[HudControlId.SPRINT]?.scale ?: 1f
                    val sprintSize = (48f * sprintScale).coerceAtLeast(48f).toInt()
                    HudActionCircle(
                        icon = Icons.Filled.DirectionsRun,
                        label = "SPRINT",
                        active = hud.isSprinting,
                        sizeDp = sprintSize,
                        modifier = Modifier.offset { placeOffset(HudControlId.SPRINT, sprintSize.dp) },
                        onClick = { simulation.input.sprintLock = !simulation.input.sprintLock }
                    )

                    if (hud.phase == MatchPhase.COMBAT) {
                        // Large Fire Button (hold + drag finger to track moving targets)
                        val fireScale = layouts[HudControlId.FIRE]?.scale ?: 1f
                        val fireSize = (76f * fireScale).coerceAtLeast(52f).dp
                        Box(
                            modifier = Modifier
                                .offset { placeOffset(HudControlId.FIRE, fireSize) }
                                .size(fireSize)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(listOf(MoltenAmber, Color(0xFFB43200)))
                                )
                                .border(2.dp, SolarGold, CircleShape)
                                .testTag("fire_button")
                                .pointerInput(simulation) {
                                    awaitPointerEventScope {
                                        var firePointerId: PointerId? = null
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Main)
                                            val tracked = firePointerId?.let { id ->
                                                event.changes.firstOrNull { it.id == id }
                                            }
                                            if (tracked == null || !tracked.pressed) {
                                                val fresh = event.changes.firstOrNull { it.pressed }
                                                if (fresh != null) {
                                                    firePointerId = fresh.id
                                                    simulation.input.isFiring = true
                                                    fresh.consume()
                                                } else {
                                                    firePointerId = null
                                                    simulation.input.isFiring = false
                                                }
                                            } else {
                                                simulation.input.isFiring = true
                                                val delta = tracked.positionChange()
                                                val dx = delta.x.coerceIn(-60f, 60f)
                                                val dy = delta.y.coerceIn(-60f, 60f)
                                                if (abs(dx) > 1.2f || abs(dy) > 1.2f) {
                                                    simulation.applyCameraDelta(dx * 0.0040f, -dy * 0.0032f)
                                                }
                                                tracked.consume()
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("FIRE", style = MaterialTheme.typography.titleMedium, color = ObsidianBg, fontWeight = FontWeight.Bold)
                        }

                        // Aim (ADS)
                        val aimScale = layouts[HudControlId.AIM]?.scale ?: 1f
                        val aimSize = (50f * aimScale).coerceAtLeast(48f).toInt()
                        HudActionCircle(
                            icon = Icons.Filled.CenterFocusStrong,
                            label = "AIM",
                            active = hud.isAds,
                            sizeDp = aimSize,
                            modifier = Modifier.offset { placeOffset(HudControlId.AIM, aimSize.dp) },
                            onClick = { simulation.input.adsToggleRequested = true }
                        )

                        // Scope Zoom Cycle (1X / 2X / 4X / 8X)
                        val scopeScale = layouts[HudControlId.SCOPE]?.scale ?: 1f
                        val scopeSize = (48f * scopeScale).coerceAtLeast(48f).toInt()
                        HudActionTextCircle(
                            icon = Icons.Filled.ZoomIn,
                            text = hud.scopeZoomLabel,
                            tag = "btn_scope",
                            active = hud.scopeZoomLabel != "1X" && hud.isAds,
                            sizeDp = scopeSize,
                            modifier = Modifier.offset { placeOffset(HudControlId.SCOPE, scopeSize.dp) },
                            onClick = { simulation.input.scopeCycleRequested = true }
                        )

                        // Reload
                        val reloadScale = layouts[HudControlId.RELOAD]?.scale ?: 1f
                        val reloadSize = (48f * reloadScale).coerceAtLeast(48f).toInt()
                        HudActionCircle(
                            icon = Icons.Filled.Refresh,
                            label = "RELOAD",
                            active = hud.isReloading,
                            sizeDp = reloadSize,
                            modifier = Modifier.offset { placeOffset(HudControlId.RELOAD, reloadSize.dp) },
                            onClick = { simulation.input.reloadRequested = true }
                        )

                        // Jump
                        val jumpScale = layouts[HudControlId.JUMP]?.scale ?: 1f
                        val jumpSize = (48f * jumpScale).coerceAtLeast(48f).toInt()
                        HudActionCircle(
                            icon = Icons.Filled.ArrowUpward,
                            label = "JUMP",
                            active = false,
                            sizeDp = jumpSize,
                            modifier = Modifier.offset { placeOffset(HudControlId.JUMP, jumpSize.dp) },
                            onClick = { simulation.input.jumpRequested = true }
                        )

                        // Crouch
                        val crouchScale = layouts[HudControlId.CROUCH]?.scale ?: 1f
                        val crouchSize = (48f * crouchScale).coerceAtLeast(48f).toInt()
                        HudActionCircle(
                            icon = Icons.Filled.KeyboardArrowDown,
                            label = "CROUCH",
                            active = hud.isCrouching,
                            sizeDp = crouchSize,
                            modifier = Modifier.offset { placeOffset(HudControlId.CROUCH, crouchSize.dp) },
                            onClick = { simulation.input.crouchToggleRequested = true }
                        )

                        // Prone
                        val proneScale = layouts[HudControlId.PRONE]?.scale ?: 1f
                        val proneSize = (48f * proneScale).coerceAtLeast(48f).toInt()
                        HudActionCircle(
                            icon = Icons.Filled.AirlineSeatFlat,
                            label = "PRONE",
                            active = hud.isProne,
                            sizeDp = proneSize,
                            modifier = Modifier.offset { placeOffset(HudControlId.PRONE, proneSize.dp) },
                            onClick = { simulation.input.proneToggleRequested = true }
                        )

                        // Fire Mode Toggle (AUTO / BRST / SNGL)
                        val modeScale = layouts[HudControlId.FIRE_MODE]?.scale ?: 1f
                        val modeSize = (48f * modeScale).coerceAtLeast(48f).toInt()
                        HudActionTextCircle(
                            icon = null,
                            text = hud.fireModeLabel,
                            tag = "btn_fire_mode",
                            active = hud.fireModeLabel != "AUTO",
                            sizeDp = modeSize,
                            modifier = Modifier.offset { placeOffset(HudControlId.FIRE_MODE, modeSize.dp) },
                            onClick = { simulation.input.fireModeToggleRequested = true }
                        )
                    }
                }
            }

            // Bottom-Center: Health, Armor, Medkit & Weapon Slots
            if (hud.phase != MatchPhase.VICTORY && hud.phase != MatchPhase.ELIMINATED) {
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Contextual Loot or Vehicle Prompt
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (hud.nearbyLootLabel != null) {
                            Surface(
                                modifier = Modifier
                                    .testTag("loot_prompt_button")
                                    .clickable { simulation.input.lootRequested = true },
                                shape = RoundedCornerShape(8.dp),
                                color = MoltenAmber,
                                border = BorderStroke(1.dp, SolarGold)
                            ) {
                                Text(
                                    text = hud.nearbyLootLabel!!,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ObsidianBg,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        if (hud.nearbyVehiclePrompt || hud.isDriving) {
                            Surface(
                                modifier = Modifier
                                    .testTag("vehicle_button")
                                    .clickable { simulation.input.vehicleToggleRequested = true },
                                shape = RoundedCornerShape(8.dp),
                                color = CyberCyan
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.DirectionsCar, contentDescription = "Vehicle", tint = ObsidianBg, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (hud.isDriving) "EXIT BUGGY" else "DRIVE BUGGY",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ObsidianBg
                                    )
                                }
                            }
                        }
                    }

                    // Reload / Heal progress indicator
                    if (hud.isReloading) {
                        ProgressPill("RELOADING...", hud.reloadProgress, SolarGold)
                    } else if (hud.isHealing) {
                        ProgressPill("USING MEDKIT...", hud.healProgress, TacticalGreen)
                    }

                    // HP & Armor Bars + Medkit Button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("medkit_button")
                                .clickable { simulation.input.healRequested = true },
                            shape = RoundedCornerShape(8.dp),
                            color = ObsidianBg.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, if (hud.medkits > 0) TacticalGreen else SlateBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.LocalHospital, contentDescription = "Use Medkit", tint = if (hud.medkits > 0) TacticalGreen else TextSecondary, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "${hud.medkits}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.width(210.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            // Armor Bar
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Shield, contentDescription = "Armor", tint = CyberCyan, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                LinearProgressIndicator(
                                    progress = { (hud.armor / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp)),
                                    color = CyberCyan,
                                    trackColor = ObsidianBg.copy(alpha = 0.7f)
                                )
                            }
                            // Health Bar
                            val hpRatio = (hud.hp / hud.maxHp).coerceIn(0f, 1f)
                            val hpCol = when {
                                hpRatio > 0.55f -> TacticalGreen
                                hpRatio > 0.25f -> SolarGold
                                else -> CrimsonAlert
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                LinearProgressIndicator(
                                    progress = { hpRatio },
                                    modifier = Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(4.dp)),
                                    color = hpCol,
                                    trackColor = ObsidianBg.copy(alpha = 0.75f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${hud.hp.toInt()}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }

                    // Weapon Switch Bar
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        hud.slotWeapons.forEach { slotUi ->
                            val selected = slotUi.slotIndex == hud.activeSlot
                            Surface(
                                modifier = Modifier
                                    .testTag("weapon_slot_${slotUi.slotIndex}")
                                    .clickable { simulation.input.switchSlotRequested = slotUi.slotIndex },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) MoltenAmber.copy(alpha = 0.88f) else ObsidianBg.copy(alpha = 0.74f),
                                border = BorderStroke(1.dp, if (selected) SolarGold else SlateBorder)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                                    Text(
                                        text = slotUi.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) ObsidianBg else TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${slotUi.magAmmo}/${slotUi.reserveAmmo}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) ObsidianBg else SolarGold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pause Overlay
        if (isPaused && !customizingHud) {
            PauseOverlay(
                viewModel = viewModel,
                onOpenHudCustomizer = { customizingHud = true },
                onResume = { isPaused = false },
                onQuit = {
                    isPaused = false
                    viewModel.exitMatch()
                }
            )
        }

        if (customizingHud) {
            HudCustomizerOverlay(
                settings = profile.settings,
                onUpdateButton = { id, layout -> viewModel.updateHudButton(id, layout) },
                onApplyPreset = { preset -> viewModel.applyHudPreset(preset) },
                onReset = { viewModel.resetHudLayout() },
                onClose = { customizingHud = false }
            )
        }

        // Victory / Defeat Match Results Overlay
        if (hud.phase == MatchPhase.VICTORY || hud.phase == MatchPhase.ELIMINATED) {
            MatchResultsOverlay(
                hud = hud,
                onPlayAgain = { viewModel.startMatch() },
                onLobby = { viewModel.exitMatch() }
            )
        }
    }
}

@Composable
private fun VirtualJoystick(
    joystickSize: Dp = 120.dp,
    onMove: (Float, Float) -> Unit
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val maxRadius = 46f

    Box(
        modifier = Modifier
            .size(joystickSize)
            .clip(CircleShape)
            .background(ObsidianBg.copy(alpha = 0.45f))
            .border(2.dp, SlateBorder.copy(alpha = 0.85f), CircleShape)
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    var activePointerId: PointerId? = null
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val tracked = activePointerId?.let { id ->
                            event.changes.firstOrNull { it.id == id }
                        }
                        val active = if (tracked != null && tracked.pressed) {
                            tracked
                        } else {
                            event.changes.firstOrNull { it.pressed }?.also { activePointerId = it.id }
                        }

                        if (active == null) {
                            activePointerId = null
                            knobOffset = Offset.Zero
                            onMove(0f, 0f)
                        } else {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val delta = active.position - center
                            val dist = sqrt(delta.x * delta.x + delta.y * delta.y)
                            val radiusPx = maxRadius * 2f
                            val clamped = if (dist > radiusPx) {
                                val scale = radiusPx / dist
                                Offset(delta.x * scale, delta.y * scale)
                            } else delta
                            knobOffset = clamped
                            val rawX = (clamped.x / radiusPx).coerceIn(-1f, 1f)
                            val rawY = (-clamped.y / radiusPx).coerceIn(-1f, 1f)
                            val mag = sqrt(rawX * rawX + rawY * rawY)
                            if (mag < 0.08f) {
                                onMove(0f, 0f)
                            } else {
                                onMove(rawX, rawY)
                            }
                            active.consume()
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = MoltenAmber.copy(alpha = 0.85f),
                radius = 24.dp.toPx(),
                center = center + knobOffset
            )
            drawCircle(
                color = SolarGold,
                radius = 24.dp.toPx(),
                center = center + knobOffset,
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

@Composable
private fun HudActionCircle(
    icon: ImageVector,
    label: String,
    active: Boolean,
    sizeDp: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .size(sizeDp.dp)
            .testTag("btn_${label.lowercase()}")
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (active) CyberCyan else ObsidianBg.copy(alpha = 0.68f),
        border = BorderStroke(1.5.dp, if (active) TextPrimary else SlateBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) ObsidianBg else TextPrimary,
                modifier = Modifier.size((sizeDp * 0.48f).dp)
            )
        }
    }
}

@Composable
private fun HudActionTextCircle(
    icon: ImageVector?,
    text: String,
    tag: String,
    active: Boolean,
    sizeDp: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .size(sizeDp.dp)
            .testTag(tag)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (active) MoltenAmber else ObsidianBg.copy(alpha = 0.72f),
        border = BorderStroke(1.5.dp, if (active) SolarGold else SlateBorder)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = text,
                    tint = if (active) ObsidianBg else TextPrimary,
                    modifier = Modifier.size((sizeDp * 0.34f).dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) ObsidianBg else TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TacticalMiniMap(hud: HudSnapshot, halfSize: Float) {
    Surface(
        modifier = Modifier.size(112.dp),
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF0E1B28).copy(alpha = 0.84f),
        border = BorderStroke(1.5.dp, SlateBorder)
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val w = size.width
            val h = size.height
            fun toMapX(wx: Float) = ((wx + halfSize) / (halfSize * 2f)) * w
            fun toMapY(wz: Float) = ((wz + halfSize) / (halfSize * 2f)) * h

            // Island outline circle
            drawCircle(
                color = Color(0xFF1F472B),
                radius = w * 0.42f,
                center = Offset(w / 2f, h / 2f)
            )

            // Current shrinking storm boundary (blue)
            val stormR = (hud.stormRadius / (halfSize * 2f)) * w
            drawCircle(
                color = CyberCyan,
                radius = stormR,
                center = Offset(toMapX(hud.stormX), toMapY(hud.stormZ)),
                style = Stroke(width = 1.6.dp.toPx())
            )

            // Next target safe zone (white)
            val safeR = (hud.safeZoneRadius / (halfSize * 2f)) * w
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = safeR,
                center = Offset(toMapX(hud.safeZoneX), toMapY(hud.safeZoneZ)),
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Vehicles, allies, enemy gunfire blips
            for (dot in hud.mapDots) {
                val c = when {
                    dot.isAlly -> TacticalGreen
                    dot.isVehicle -> SolarGold
                    else -> CrimsonAlert
                }
                drawCircle(
                    color = c,
                    radius = if (dot.isVehicle) 2.3.dp.toPx() else 2.8.dp.toPx(),
                    center = Offset(toMapX(dot.x), toMapY(dot.z))
                )
            }

            // Player directional triangle
            val px = toMapX(hud.playerX)
            val py = toMapY(hud.playerZ)
            val fwdX = sin(hud.playerYaw)
            val fwdY = -cos(hud.playerYaw)
            val rightX = cos(hud.playerYaw)
            val rightY = sin(hud.playerYaw)
            val path = Path().apply {
                moveTo(px + fwdX * 7f, py + fwdY * 7f)
                lineTo(px - fwdX * 4f - rightX * 4.5f, py - fwdY * 4f - rightY * 4.5f)
                lineTo(px - fwdX * 4f + rightX * 4.5f, py - fwdY * 4f + rightY * 4.5f)
                close()
            }
            drawPath(path, color = MoltenAmber)
        }
    }
}

@Composable
private fun ZoneStatusBadge(hud: HudSnapshot) {
    Surface(
        color = ObsidianBg.copy(alpha = 0.72f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, if (hud.isZoneShrinking) CyberCyan else SlateBorder)
    ) {
        Text(
            text = if (hud.isZoneShrinking) "ZONE ${hud.zonePhase} SHRINKING" else "ZONE ${hud.zonePhase} • ${hud.zoneTimerSec}s",
            style = MaterialTheme.typography.labelSmall,
            color = if (hud.isZoneShrinking) CyberCyan else TextPrimary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun HudCounterPill(label: String, value: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ObsidianBg.copy(alpha = 0.76f),
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = accent)
            Spacer(modifier = Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

@Composable
private fun FpsMonitorBadge(fps: Int, qualityLabel: String, autoScaled: Boolean) {
    val fpsColor = when {
        fps >= 45 -> TacticalGreen
        fps >= 30 -> SolarGold
        else -> CrimsonAlert
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = ObsidianBg.copy(alpha = 0.76f),
        border = BorderStroke(1.dp, fpsColor.copy(alpha = 0.7f)),
        modifier = Modifier.testTag("fps_monitor_badge")
    ) {
        Text(
            text = if (autoScaled) "$fps FPS • $qualityLabel (AUTO)" else "$fps FPS • $qualityLabel",
            style = MaterialTheme.typography.labelSmall,
            color = fpsColor,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun ProgressPill(label: String, progress: Float, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = ObsidianBg.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, color)
    ) {
        Column(modifier = Modifier.width(160.dp).padding(horizontal = 10.dp, vertical = 5.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = color)
            Spacer(modifier = Modifier.height(3.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(5.dp),
                color = color,
                trackColor = SlateSurfaceElevated
            )
        }
    }
}

@Composable
private fun CrosshairReticle(
    isAds: Boolean,
    hitMarker: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(34.dp)) {
        val gap = if (isAds) 4.dp.toPx() else 8.dp.toPx()
        val line = 6.dp.toPx()
        val col = if (hitMarker) CrimsonAlert else Color.White.copy(alpha = 0.9f)
        val stroke = 2.dp.toPx()
        drawLine(col, Offset(center.x - gap - line, center.y), Offset(center.x - gap, center.y), strokeWidth = stroke)
        drawLine(col, Offset(center.x + gap, center.y), Offset(center.x + gap + line, center.y), strokeWidth = stroke)
        drawLine(col, Offset(center.x, center.y - gap - line), Offset(center.x, center.y - gap), strokeWidth = stroke)
        drawLine(col, Offset(center.x, center.y + gap), Offset(center.x, center.y + gap + line), strokeWidth = stroke)
        if (hitMarker) {
            val d = 5.dp.toPx()
            drawLine(CrimsonAlert, Offset(center.x - d, center.y - d), Offset(center.x + d, center.y + d), strokeWidth = 2.dp.toPx())
            drawLine(CrimsonAlert, Offset(center.x + d, center.y - d), Offset(center.x - d, center.y + d), strokeWidth = 2.dp.toPx())
        }
    }
}

@Composable
private fun SniperScopeOverlay(zoomLabel: String) {
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.42f
            val maskPath = Path().apply {
                fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
                addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        left = center.x - r,
                        top = center.y - r,
                        right = center.x + r,
                        bottom = center.y + r
                    )
                )
            }
            drawPath(path = maskPath, color = Color.Black.copy(alpha = 0.88f))
            drawCircle(
                color = Color.Black,
                radius = r,
                center = center,
                style = Stroke(width = 6.dp.toPx())
            )
            drawLine(Color.Black, Offset(center.x - r, center.y), Offset(center.x + r, center.y), strokeWidth = 1.5.dp.toPx())
            drawLine(Color.Black, Offset(center.x, center.y - r), Offset(center.x, center.y + r), strokeWidth = 1.5.dp.toPx())
            // Mil-dot range ticks
            for (i in 1..3) {
                val offset = i * (r * 0.22f)
                drawLine(Color.Black, Offset(center.x - 6f, center.y + offset), Offset(center.x + 6f, center.y + offset), strokeWidth = 1.5.dp.toPx())
                drawLine(Color.Black, Offset(center.x + offset, center.y - 6f), Offset(center.x + offset, center.y + 6f), strokeWidth = 1.5.dp.toPx())
                drawLine(Color.Black, Offset(center.x - offset, center.y - 6f), Offset(center.x - offset, center.y + 6f), strokeWidth = 1.5.dp.toPx())
            }
            drawCircle(CrimsonAlert, radius = 3.dp.toPx(), center = center)
        }
        Surface(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp),
            color = ObsidianBg.copy(alpha = 0.78f),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, CyberCyan)
        ) {
            Text(
                text = "OPTICAL SCOPE $zoomLabel",
                style = MaterialTheme.typography.labelMedium,
                color = CyberCyan,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun PauseOverlay(
    viewModel: GameViewModel,
    onOpenHudCustomizer: () -> Unit,
    onResume: () -> Unit,
    onQuit: () -> Unit
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val settings = profile.settings
    var sens by remember { mutableFloatStateOf(settings.sensitivity) }
    var adsSens by remember { mutableFloatStateOf(settings.adsSensitivity) }
    var camDist by remember { mutableFloatStateOf(settings.cameraDistance) }
    val context = LocalContext.current
    val gyroAvailable = remember { GyroscopeController(context) { _, _ -> }.isAvailable }

    Box(
        modifier = Modifier.fillMaxSize().background(ObsidianBg.copy(alpha = 0.80f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.width(420.dp),
            colors = CardDefaults.cardColors(containerColor = SlateSurface),
            border = BorderStroke(1.dp, MoltenAmber)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("MATCH PAUSED", style = MaterialTheme.typography.headlineMedium, color = SolarGold)

                Text("Graphics Quality", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GraphicsQuality.entries.forEach { q ->
                        FilterChip(
                            selected = settings.graphicsQuality == q,
                            onClick = { viewModel.updateSettings { it.copy(graphicsQuality = q) } },
                            label = { Text(q.shortLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MoltenAmber,
                                selectedLabelColor = ObsidianBg
                            )
                        )
                    }
                }

                Text("Lighting / Time of Day", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeOfDay.entries.forEach { tod ->
                        FilterChip(
                            selected = settings.timeOfDay == tod,
                            onClick = { viewModel.updateSettings { it.copy(timeOfDay = tod) } },
                            label = { Text(tod.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyberCyan,
                                selectedLabelColor = ObsidianBg
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show Live FPS", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Switch(
                        checked = settings.showFps,
                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(showFps = v) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = MoltenAmber)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Aim Assist", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Switch(
                        checked = settings.aimAssistEnabled,
                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(aimAssistEnabled = v) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = CyberCyan)
                    )
                }

                if (gyroAvailable) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Gyroscope Aiming", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(
                            checked = settings.gyroEnabled,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(gyroEnabled = v) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = TacticalGreen)
                        )
                    }
                }

                Text("Camera Sensitivity: ${"%.1f".format(sens)}x", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                Slider(
                    value = sens,
                    onValueChange = {
                        sens = it
                        viewModel.updateSettings { s -> s.copy(sensitivity = it) }
                    },
                    valueRange = 0.4f..2.2f
                )

                Text("ADS Sensitivity: ${"%.2f".format(adsSens)}x", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                Slider(
                    value = adsSens,
                    onValueChange = {
                        adsSens = it
                        viewModel.updateSettings { s -> s.copy(adsSensitivity = it) }
                    },
                    valueRange = 0.25f..1.6f
                )

                Text("Camera Distance: ${"%.1f".format(camDist)}m", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                Slider(
                    value = camDist,
                    onValueChange = {
                        camDist = it
                        viewModel.updateSettings { s -> s.copy(cameraDistance = it) }
                    },
                    valueRange = 2.8f..5.5f
                )

                OutlinedButton(
                    onClick = onOpenHudCustomizer,
                    modifier = Modifier.fillMaxWidth().height(44.dp).testTag("pause_hud_customizer_button"),
                    border = BorderStroke(1.dp, CyberCyan)
                ) {
                    Icon(Icons.Filled.DashboardCustomize, contentDescription = null, tint = CyberCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("CUSTOMIZE HUD LAYOUT", color = CyberCyan)
                }

                Button(
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MoltenAmber, contentColor = ObsidianBg)
                ) {
                    Text("RESUME BATTLE", style = MaterialTheme.typography.titleMedium)
                }
                OutlinedButton(
                    onClick = onQuit,
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("EXIT TO LOBBY", color = CrimsonAlert)
                }
            }
        }
    }
}

@Composable
private fun MatchResultsOverlay(
    hud: HudSnapshot,
    onPlayAgain: () -> Unit,
    onLobby: () -> Unit
) {
    val isVictory = hud.phase == MatchPhase.VICTORY
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ObsidianBg.copy(alpha = 0.86f),
                        if (isVictory) Color(0xFF2B1C06).copy(alpha = 0.92f) else Color(0xFF280B0B).copy(alpha = 0.92f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.width(420.dp),
            colors = CardDefaults.cardColors(containerColor = SlateSurface),
            border = BorderStroke(2.dp, if (isVictory) SolarGold else CrimsonAlert)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = if (isVictory) SolarGold else TextSecondary,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = if (isVictory) "VICTORY — MORSALIN CHAMPION!" else "ELIMINATED",
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (isVictory) SolarGold else CrimsonAlert
                )
                Text(
                    text = "RANK #${hud.placement} / ${hud.totalCount}",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ResultStatCol("ELIMINATIONS", "${hud.kills}", MoltenAmber)
                    ResultStatCol("DAMAGE", "${hud.damageDealt}", CyberCyan)
                    ResultStatCol("SURVIVED", "${hud.survivalSec}s", TacticalGreen)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onLobby,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("LOBBY", color = TextPrimary)
                    }
                    Button(
                        onClick = onPlayAgain,
                        modifier = Modifier.weight(1f).height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MoltenAmber, contentColor = ObsidianBg)
                    ) {
                        Text("PLAY AGAIN", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultStatCol(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
