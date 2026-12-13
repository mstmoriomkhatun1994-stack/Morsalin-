package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.GameCatalog
import com.example.gl.LobbyHangarGLSurfaceView
import com.example.input.GyroscopeController
import com.example.model.GraphicsQuality
import com.example.model.HudPreset
import com.example.model.PlayerProfile
import com.example.model.RankTier
import com.example.model.TimeOfDay
import com.example.model.WeaponSkin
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

enum class LobbyPanel {
    NONE,
    STORE,
    CHARACTER,
    VAULT,
    WEAPON,
    PET,
    MISSIONS,
    EVENTS,
    SETTINGS,
    FRIENDS,
    MAIL,
    PROFILE,
    MODE_MAP,
    HUD_CUSTOMIZER
}

@Composable
fun LobbyScreen(
    profile: PlayerProfile,
    viewModel: GameViewModel
) {
    var activePanel by remember { mutableStateOf(LobbyPanel.NONE) }
    val matchmakingState by viewModel.matchmakingState.collectAsState()
    val emoteTrigger by viewModel.lobbyEmoteTrigger.collectAsState()
    var hangarViewRef by remember { mutableStateOf<LobbyHangarGLSurfaceView?>(null) }

    val resolvedAppearance = remember(profile) { GameCatalog.resolvePlayerAppearance(profile) }
    val equippedPet = remember(profile.selectedPetId) { GameCatalog.getPet(profile.selectedPetId) }
    val lobbyWeapon = remember(profile.selectedLobbyWeaponId) {
        GameCatalog.weaponsById[profile.selectedLobbyWeaponId] ?: GameCatalog.weapons.first()
    }
    val lobbyWeaponSkin = profile.equippedWeaponSkins[lobbyWeapon.id] ?: WeaponSkin.SOLAR_EMBER

    val unclaimedMailCount = GameCatalog.defaultMail.count { !profile.claimedMailIds.contains(it.id) }
    val claimableMissionsCount = GameCatalog.missions.count {
        !profile.claimedMissionIds.contains(it.id) &&
            viewModel.getMissionProgress(it, profile.stats) >= it.targetValue
    }
    val claimableEventsCount = GameCatalog.events.count {
        !profile.claimedEventIds.contains(it.id) &&
            profile.stats.matchesPlayed >= it.requiredMatches
    }

    BackHandler(enabled = matchmakingState != MatchmakingUiState.Idle || activePanel != LobbyPanel.NONE) {
        when {
            matchmakingState != MatchmakingUiState.Idle -> viewModel.cancelMatchmaking()
            activePanel == LobbyPanel.HUD_CUSTOMIZER -> activePanel = LobbyPanel.SETTINGS
            activePanel != LobbyPanel.NONE -> activePanel = LobbyPanel.NONE
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        // Real-time Interactive 3D Hangar Lobby Scene (NO static background)
        AndroidView(
            factory = { ctx ->
                LobbyHangarGLSurfaceView(ctx) {
                    viewModel.soundEngine.playUiClick()
                }.also { hangarViewRef = it }
            },
            update = { view ->
                hangarViewRef = view
                view.updateLobbyState(
                    appearance = resolvedAppearance,
                    pet = equippedPet,
                    weaponCategory = lobbyWeapon.category,
                    weaponSkin = lobbyWeaponSkin,
                    parachuteSkin = profile.selectedParachuteSkin,
                    mapId = profile.selectedMap,
                    timeOfDay = profile.settings.timeOfDay,
                    quality = profile.settings.graphicsQuality,
                    targetFps = profile.settings.targetFps,
                    selectedEmote = profile.selectedEmote,
                    emoteTriggerKey = emoteTrigger
                )
            },
            modifier = Modifier.fillMaxSize().testTag("lobby_3d_hangar")
        )

        // Subtle edge vignettes so HUD controls read cleanly while keeping central 3D character crystal-clear
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianBg.copy(alpha = 0.56f),
                            Color.Transparent,
                            Color.Transparent,
                            ObsidianBg.copy(alpha = 0.68f)
                        )
                    )
                )
        )

        // Primary Battle Royale Lobby HUD (shown when no full-screen modal is covering)
        if (activePanel == LobbyPanel.NONE && matchmakingState == MatchmakingUiState.Idle) {
            LobbyMainHud(
                profile = profile,
                unclaimedMailCount = unclaimedMailCount,
                claimableMissionsCount = claimableMissionsCount,
                claimableEventsCount = claimableEventsCount,
                onOpenPanel = { panel ->
                    viewModel.soundEngine.playUiClick()
                    activePanel = panel
                },
                onTriggerEmote = { viewModel.triggerLobbyEmote() },
                onResetCamera = {
                    viewModel.soundEngine.playUiClick()
                    hangarViewRef?.resetCamera()
                },
                onStartMatchmaking = { viewModel.startMatchmaking() }
            )
        }

        // Modal Sub-Screens for every single Lobby Button
        when (activePanel) {
            LobbyPanel.NONE -> Unit
            LobbyPanel.STORE -> LobbyModalShell(
                title = "MORSALIN STORE",
                subtitle = "Unlock Characters, Pets, Weapons & Parachutes",
                icon = Icons.Filled.ShoppingCart,
                coins = profile.stats.battleCoins,
                onClose = { activePanel = LobbyPanel.NONE }
            ) { StoreModalContent(profile, viewModel) }

            LobbyPanel.CHARACTER -> LobbyModalShell(
                title = "CHARACTER SHOWROOM & CUSTOMIZATION",
                subtitle = "30 Unique Characters • Skins, Hair, Outfits & Gear",
                icon = Icons.Filled.Person,
                coins = profile.stats.battleCoins,
                onClose = { activePanel = LobbyPanel.NONE }
            ) { CharacterShowroomPanel(profile, viewModel) }

            LobbyPanel.VAULT -> LobbyModalShell(
                title = "TACTICAL VAULT",
                subtitle = "Outfits, Headgear, Backpacks, Emotes & Chutes",
                icon = Icons.Filled.Backpack,
                coins = profile.stats.battleCoins,
                onClose = { activePanel = LobbyPanel.NONE }
            ) { VaultModalContent(profile, viewModel) }

            LobbyPanel.WEAPON -> LobbyModalShell(
                title = "WEAPON ARMORY",
                subtitle = "Equip Hangar Rifle & Customize Weapon Skins",
                icon = Icons.Filled.MilitaryTech,
                coins = profile.stats.battleCoins,
                onClose = { activePanel = LobbyPanel.NONE }
            ) { WeaponArmoryContent(profile, viewModel) }

            LobbyPanel.PET -> LobbyModalShell(
                title = "COMPANION PET BAY",
                subtitle = "3D Animated Pets Standing on Hangar Podium",
                icon = Icons.Filled.Pets,
                coins = profile.stats.battleCoins,
                onClose = { activePanel = LobbyPanel.NONE }
            ) { PetGridSection(profile, viewModel) }

            LobbyPanel.MISSIONS -> LobbyModalShell(
                title = "MISSIONS & REWARDS",
                subtitle = "Complete Combat Objectives for Battle Coins",
                icon = Icons.Filled.TaskAlt,
                coins = profile.stats.battleCoins,
                onClose = { activePanel = LobbyPanel.NONE }
            ) { MissionsEventsModalContent(profile, viewModel, initialEventsTab = false) }

            LobbyPanel.EVENTS -> LobbyModalShell(
                title = "LIVE EVENTS",
                subtitle = "Hangar Season Milestones & Ranked Boosts",
                icon = Icons.Filled.EventAvailable,
                coins = profile.stats.battleCoins,
                onClose = { activePanel = LobbyPanel.NONE }
            ) { MissionsEventsModalContent(profile, viewModel, initialEventsTab = true) }

            LobbyPanel.FRIENDS -> LobbyModalShell(
                title = "SQUAD & FRIENDS",
                subtitle = "Invite Friends for Duo & Squad Battle Royale",
                icon = Icons.Filled.Groups,
                coins = profile.stats.battleCoins,
                onClose = { activePanel = LobbyPanel.NONE }
            ) { FriendsModalContent(profile, viewModel) }

            LobbyPanel.MAIL -> LobbyModalShell(
                title = "COMMAND MAILBOX",
                subtitle = "System Drops, Season News & Coin Rewards",
                icon = Icons.Filled.Mail,
                coins = profile.stats.battleCoins,
                onClose = { activePanel = LobbyPanel.NONE }
            ) { MailModalContent(profile, viewModel) }

            LobbyPanel.PROFILE -> LobbyModalShell(
                title = "OPERATOR PROFILE",
                subtitle = "BR Ranked Tier, Callsign & Career Combat Record",
                icon = Icons.Filled.EmojiEvents,
                coins = profile.stats.battleCoins,
                onClose = { activePanel = LobbyPanel.NONE }
            ) { ProfileModalContent(profile, viewModel) }

            LobbyPanel.MODE_MAP -> LobbyModalShell(
                title = "MODE & MAP SELECTION",
                subtitle = "Choose BR Ranked / Classic, Squad Format & Island",
                icon = Icons.Filled.SportsEsports,
                coins = profile.stats.battleCoins,
                onClose = { activePanel = LobbyPanel.NONE }
            ) { ModeMapPickerContent(profile, viewModel) { activePanel = LobbyPanel.NONE } }

            LobbyPanel.SETTINGS -> LobbyModalShell(
                title = "SETTINGS & OPTIMIZATION",
                subtitle = "Graphics Quality (Low/Med/High), 30/60 FPS, Gyro & HUD",
                icon = Icons.Filled.Settings,
                coins = profile.stats.battleCoins,
                onClose = { activePanel = LobbyPanel.NONE }
            ) {
                SettingsContent(
                    profile = profile,
                    viewModel = viewModel,
                    onOpenHudCustomizer = { activePanel = LobbyPanel.HUD_CUSTOMIZER }
                )
            }

            LobbyPanel.HUD_CUSTOMIZER -> HudCustomizerOverlay(
                settings = profile.settings,
                onUpdateButton = { id, layout -> viewModel.updateHudButton(id, layout) },
                onApplyPreset = { preset -> viewModel.applyHudPreset(preset) },
                onReset = { viewModel.resetHudLayout() },
                onClose = { activePanel = LobbyPanel.SETTINGS }
            )
        }

        // Matchmaking & Island Loading Screen Overlay
        MatchmakingOverlay(state = matchmakingState, viewModel = viewModel)
    }
}

@Composable
private fun LobbyMainHud(
    profile: PlayerProfile,
    unclaimedMailCount: Int,
    claimableMissionsCount: Int,
    claimableEventsCount: Int,
    onOpenPanel: (LobbyPanel) -> Unit,
    onTriggerEmote: () -> Unit,
    onResetCamera: () -> Unit,
    onStartMatchmaking: () -> Unit
) {
    val activeOp = GameCatalog.getOperator(profile.selectedOperatorId)
    val activeMap = GameCatalog.getMap(profile.selectedMap)
    val tier = RankTier.fromPoints(profile.stats.rankPoints)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        // TOP BAR: PROFILE + COINS + TITLE + FRIENDS + MAIL + SETTINGS
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // PROFILE Button
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("lobby_btn_profile")
                        .clickable { onOpenPanel(LobbyPanel.PROFILE) },
                    shape = RoundedCornerShape(10.dp),
                    color = SlateSurface.copy(alpha = 0.88f),
                    border = BorderStroke(1.5.dp, Color(tier.badgeHex).copy(alpha = 0.8f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(tier.badgeHex).copy(alpha = 0.25f))
                                .border(1.dp, Color(tier.badgeHex), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = "Profile", tint = Color(tier.badgeHex), modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(profile.callsign, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text("${tier.displayName} • ${profile.stats.rankPoints} RP", style = MaterialTheme.typography.labelSmall, color = Color(tier.badgeHex))
                        }
                    }
                }

                // Battle Coins Badge
                Surface(
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = SlateSurface.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.MonetizationOn, contentDescription = "Battle Coins", tint = SolarGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("${profile.stats.battleCoins}", style = MaterialTheme.typography.titleSmall, color = SolarGold, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Brand Title + Top Right Utilities (FRIENDS, MAIL, SETTINGS)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(end = 6.dp)) {
                    Text("MORSALIN", style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.ExtraBold)
                    Text("BATTLE ROYALE", style = MaterialTheme.typography.labelSmall, color = SolarGold, fontWeight = FontWeight.Bold)
                }

                TopIconButton(
                    icon = Icons.Filled.Groups,
                    label = "FRIENDS",
                    badgeCount = 0,
                    tag = "lobby_btn_friends"
                ) { onOpenPanel(LobbyPanel.FRIENDS) }

                TopIconButton(
                    icon = Icons.Filled.Mail,
                    label = "MAIL",
                    badgeCount = unclaimedMailCount,
                    tag = "lobby_btn_mail"
                ) { onOpenPanel(LobbyPanel.MAIL) }

                TopIconButton(
                    icon = Icons.Filled.Settings,
                    label = "SETTINGS",
                    badgeCount = 0,
                    tag = "lobby_btn_settings"
                ) { onOpenPanel(LobbyPanel.SETTINGS) }
            }
        }

        // LEFT NAVIGATION STACK: STORE, MISSIONS, EVENTS (clear of center 3D character)
        Column(
            modifier = Modifier.align(Alignment.CenterStart),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LeftRailButton(
                icon = Icons.Filled.ShoppingCart,
                label = "STORE",
                accent = SolarGold,
                badgeCount = 0,
                tag = "lobby_btn_store"
            ) { onOpenPanel(LobbyPanel.STORE) }

            LeftRailButton(
                icon = Icons.Filled.TaskAlt,
                label = "MISSIONS",
                accent = CyberCyan,
                badgeCount = claimableMissionsCount,
                tag = "lobby_btn_missions"
            ) { onOpenPanel(LobbyPanel.MISSIONS) }

            LeftRailButton(
                icon = Icons.Filled.EventAvailable,
                label = "EVENTS",
                accent = MoltenAmber,
                badgeCount = claimableEventsCount,
                tag = "lobby_btn_events"
            ) { onOpenPanel(LobbyPanel.EVENTS) }
        }

        // RIGHT-SIDE HANGAR INTERACTION QUICK PILL (EMOTE + RESET CAM + OPERATOR LABEL)
        Column(
            modifier = Modifier.align(Alignment.CenterEnd),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SlateSurface.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.End) {
                    Text(activeOp.name.uppercase(), style = MaterialTheme.typography.titleSmall, color = SolarGold, fontWeight = FontWeight.Bold)
                    Text("Swipe 3D • Tap Character", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("lobby_btn_emote")
                        .clickable { onTriggerEmote() },
                    shape = RoundedCornerShape(10.dp),
                    color = SlateSurface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.7f))
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.EmojiEmotions, contentDescription = "Emote", tint = CyberCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("EMOTE", style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                }

                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = SlateSurface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    IconButton(onClick = onResetCamera) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reset Hangar Camera", tint = TextPrimary)
                    }
                }
            }
        }

        // BOTTOM BAR: [VAULT | WEAPON | CHARACTER | PET] + [MODE/MAP & START]
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            // Bottom-Left Dock: VAULT, WEAPON, CHARACTER, PET
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SlateSurface.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottomDockButton(Icons.Filled.Backpack, "VAULT", "lobby_btn_vault") { onOpenPanel(LobbyPanel.VAULT) }
                    BottomDockButton(Icons.Filled.MilitaryTech, "WEAPON", "lobby_btn_weapon") { onOpenPanel(LobbyPanel.WEAPON) }
                    BottomDockButton(Icons.Filled.Person, "CHARACTER", "lobby_btn_character") { onOpenPanel(LobbyPanel.CHARACTER) }
                    BottomDockButton(Icons.Filled.Pets, "PET", "lobby_btn_pet") { onOpenPanel(LobbyPanel.PET) }
                }
            }

            // Bottom-Right: Mode/Map Selector + START CTA
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Surface(
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("lobby_btn_mode_map")
                        .clickable { onOpenPanel(LobbyPanel.MODE_MAP) },
                    shape = RoundedCornerShape(12.dp),
                    color = SlateSurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.5.dp, CyberCyan.copy(alpha = 0.75f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.SportsEsports, contentDescription = "Select Mode", tint = CyberCyan, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "${profile.selectedQueueType.displayName} • ${profile.selectedMode.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = SolarGold,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = "${activeMap.name}  ▾",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Button(
                    onClick = onStartMatchmaking,
                    modifier = Modifier
                        .height(54.dp)
                        .width(146.dp)
                        .testTag("start_match_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MoltenAmber,
                        contentColor = ObsidianBg
                    )
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("START", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun TopIconButton(
    icon: ImageVector,
    label: String,
    badgeCount: Int,
    tag: String,
    onClick: () -> Unit
) {
    Box {
        Surface(
            modifier = Modifier
                .size(48.dp)
                .testTag(tag)
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(10.dp),
            color = SlateSurface.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, SlateBorder)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = TextPrimary, modifier = Modifier.size(22.dp))
            }
        }
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(CrimsonAlert),
                contentAlignment = Alignment.Center
            ) {
                Text("$badgeCount", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LeftRailButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    badgeCount: Int,
    tag: String,
    onClick: () -> Unit
) {
    Box {
        Surface(
            modifier = Modifier
                .width(126.dp)
                .height(48.dp)
                .testTag(tag)
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(10.dp),
            color = SlateSurface.copy(alpha = 0.86f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
            }
        }
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(CrimsonAlert),
                contentAlignment = Alignment.Center
            ) {
                Text("$badgeCount", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun BottomDockButton(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(48.dp)
            .testTag(tag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(9.dp),
        color = SlateSurfaceElevated.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = SolarGold, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SettingsContent(
    profile: PlayerProfile,
    viewModel: GameViewModel,
    onOpenHudCustomizer: () -> Unit
) {
    val s = profile.settings
    var callsignText by remember(profile.callsign) { mutableStateOf(profile.callsign) }
    val context = LocalContext.current
    val gyroAvailable = remember { GyroscopeController(context) { _, _ -> }.isAvailable }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("GRAPHICS & PERFORMANCE", style = MaterialTheme.typography.titleMedium, color = SolarGold)

            Text("Quality Preset (Realme C53 Optimized)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GraphicsQuality.entries.forEach { q ->
                    FilterChip(
                        selected = s.graphicsQuality == q,
                        onClick = { viewModel.updateSettings { it.copy(graphicsQuality = q) } },
                        label = { Text(q.displayName) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MoltenAmber, selectedLabelColor = ObsidianBg)
                    )
                }
            }

            Text("Target Frame Rate", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30, 60).forEach { fps ->
                    FilterChip(
                        selected = s.targetFps == fps,
                        onClick = { viewModel.updateSettings { it.copy(targetFps = fps) } },
                        label = { Text("$fps FPS") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyberCyan, selectedLabelColor = ObsidianBg)
                    )
                }
            }

            Text("Island Time of Day", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimeOfDay.entries.forEach { tod ->
                    FilterChip(
                        selected = s.timeOfDay == tod,
                        onClick = { viewModel.updateSettings { it.copy(timeOfDay = tod) } },
                        label = { Text(tod.displayName) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MoltenAmber, selectedLabelColor = ObsidianBg)
                    )
                }
            }

            Text("3rd-Person Camera Distance: ${"%.1f".format(s.cameraDistance)}m", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Slider(
                value = s.cameraDistance,
                onValueChange = { v -> viewModel.updateSettings { it.copy(cameraDistance = v) } },
                valueRange = 2.8f..5.5f,
                colors = SliderDefaults.colors(thumbColor = CyberCyan, activeTrackColor = CyberCyan)
            )

            SettingSwitchRow("Auto-Adjust Quality (FPS Protection)", s.autoAdjustQuality, Icons.Filled.Tune) { v ->
                viewModel.updateSettings { it.copy(autoAdjustQuality = v) }
            }
            SettingSwitchRow("Show Live FPS & Quality HUD", s.showFps, Icons.Filled.SportsEsports) { v ->
                viewModel.updateSettings { it.copy(showFps = v) }
            }

            OutlinedTextField(
                value = callsignText,
                onValueChange = {
                    callsignText = it
                    viewModel.updateCallsign(it)
                },
                label = { Text("Operator Callsign") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("CONTROLS, GYRO & CUSTOM HUD", style = MaterialTheme.typography.titleMedium, color = CyberCyan)

            Text("Free-Look Sensitivity: ${"%.1f".format(s.sensitivity)}x", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Slider(
                value = s.sensitivity,
                onValueChange = { v -> viewModel.updateSettings { it.copy(sensitivity = v) } },
                valueRange = 0.4f..2.2f,
                colors = SliderDefaults.colors(thumbColor = MoltenAmber, activeTrackColor = MoltenAmber)
            )

            Text("Scope (ADS) Sensitivity: ${"%.2f".format(s.adsSensitivity)}x", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Slider(
                value = s.adsSensitivity,
                onValueChange = { v -> viewModel.updateSettings { it.copy(adsSensitivity = v) } },
                valueRange = 0.25f..1.6f,
                colors = SliderDefaults.colors(thumbColor = CyberCyan, activeTrackColor = CyberCyan)
            )

            SettingSwitchRow("Magnetic Aim Assist (Bots)", s.aimAssistEnabled, Icons.Filled.CenterFocusStrong) { v ->
                viewModel.updateSettings { it.copy(aimAssistEnabled = v) }
            }
            SettingSwitchRow(
                if (gyroAvailable) "Gyroscope Aiming" else "Gyroscope (Sensor Unavailable)",
                s.gyroEnabled && gyroAvailable,
                Icons.Filled.ScreenRotation
            ) { v ->
                if (gyroAvailable) viewModel.updateSettings { it.copy(gyroEnabled = v) }
            }

            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HudPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = s.hudPreset == preset,
                        onClick = { viewModel.applyHudPreset(preset) },
                        label = { Text(preset.displayName) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MoltenAmber, selectedLabelColor = ObsidianBg)
                    )
                }
            }

            Button(
                onClick = onOpenHudCustomizer,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_hud_customizer_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = ObsidianBg)
            ) {
                Icon(Icons.Filled.DashboardCustomize, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("CUSTOMIZE HUD BUTTONS", fontWeight = FontWeight.Bold)
            }

            SettingSwitchRow("Sound Effects", s.soundEnabled, if (s.soundEnabled) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff) { v ->
                viewModel.updateSettings { it.copy(soundEnabled = v) }
            }
            SettingSwitchRow("Auto-Loot Supplies", s.autoLoot, Icons.Filled.Explore) { v ->
                viewModel.updateSettings { it.copy(autoLoot = v) }
            }
            SettingSwitchRow("Invert Camera Y-Axis", s.invertY, Icons.Filled.Tune) { v ->
                viewModel.updateSettings { it.copy(invertY = v) }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    icon: ImageVector,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = MoltenAmber)
        )
    }
}
