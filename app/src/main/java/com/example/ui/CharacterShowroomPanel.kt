package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.GameCatalog
import com.example.gl.CharacterPreviewGLSurfaceView
import com.example.gl.CharacterPreviewPose
import com.example.model.AccessoryStyle
import com.example.model.BackpackStyle
import com.example.model.CharacterRarity
import com.example.model.CustomizationPalettes
import com.example.model.HairStyle
import com.example.model.HeadgearStyle
import com.example.model.OperatorDef
import com.example.model.OperatorSkin
import com.example.model.OutfitStyle
import com.example.model.ParachuteSkin
import com.example.model.PlayerProfile
import com.example.model.SwatchColor
import com.example.model.WeaponCategory
import com.example.model.WeaponSkin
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

private enum class ShowroomPaneMode(val label: String) {
    ROSTER("ROSTER (30)"),
    CUSTOMIZE("CUSTOMIZE")
}

private enum class CustomizeCategory(val label: String) {
    HEAD("HEAD & HAIR"),
    OUTFIT("OUTFIT & COLORS"),
    GEAR("GEAR & PACKS")
}

@Composable
fun CharacterShowroomPanel(
    profile: PlayerProfile,
    viewModel: GameViewModel
) {
    val inspectedId by viewModel.inspectedOperatorId.collectAsState()
    val inspectedOp = GameCatalog.getOperator(inspectedId)
    val isUnlocked = GameCatalog.isOperatorUnlocked(inspectedOp, profile)
    val isEquipped = profile.selectedOperatorId == inspectedOp.id
    val rarityColor = Color(inspectedOp.rarity.badgeHex)

    // When inspecting the equipped operator, show full live custom appearance; when inspecting a locked one, show its signature 3D build
    val previewAppearance = remember(profile, inspectedId, isEquipped) {
        if (isEquipped) {
            GameCatalog.resolvePlayerAppearance(profile, inspectedOp.id)
        } else {
            GameCatalog.defaultAppearanceFor(inspectedOp)
        }
    }

    var previewPose by remember { mutableStateOf(CharacterPreviewPose.IDLE) }
    var paneMode by remember { mutableStateOf(ShowroomPaneMode.ROSTER) }
    var customizeCat by remember { mutableStateOf(CustomizeCategory.HEAD) }
    var rarityFilter by remember { mutableStateOf<CharacterRarity?>(null) }
    var previewGlRef by remember { mutableStateOf<CharacterPreviewGLSurfaceView?>(null) }

    val previewWeaponSkin = profile.equippedWeaponSkins["ar_m4x"] ?: WeaponSkin.SOLAR_EMBER

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // LEFT PANE: Full-Body Interactive 3D Character Showroom
        Card(
            modifier = Modifier.weight(0.95f).fillMaxHeight(),
            colors = CardDefaults.cardColors(containerColor = SlateSurface.copy(alpha = 0.95f)),
            border = BorderStroke(1.5.dp, rarityColor.copy(alpha = 0.8f))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    factory = { ctx ->
                        CharacterPreviewGLSurfaceView(ctx).also { previewGlRef = it }
                    },
                    update = { view ->
                        previewGlRef = view
                        view.updateSelection(
                            appearance = previewAppearance,
                            weaponCategory = WeaponCategory.ASSAULT_RIFLE,
                            weaponSkin = previewWeaponSkin,
                            pose = previewPose
                        )
                    },
                    modifier = Modifier.fillMaxSize().testTag("operator_3d_preview")
                )

                // Top-left Character Details & Rarity Badge
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth(0.76f)
                        .background(ObsidianBg.copy(alpha = 0.55f), RoundedCornerShape(bottomEnd = 12.dp))
                        .padding(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = rarityColor.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, rarityColor)
                        ) {
                            Text(
                                text = inspectedOp.rarity.displayName.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = rarityColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = inspectedOp.role.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = inspectedOp.name.uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = inspectedOp.description,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${inspectedOp.traitName}: +${inspectedOp.armorBonus} Armor • Victory: ${inspectedOp.victoryDance.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SolarGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Top-right 3D Camera Zoom In / Out / Reset Controls
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ShowroomZoomButton(
                        icon = Icons.Filled.Add,
                        contentDesc = "Zoom In",
                        tag = "showroom_zoom_in"
                    ) { previewGlRef?.adjustZoom(0.22f) }
                    ShowroomZoomButton(
                        icon = Icons.Filled.Remove,
                        contentDesc = "Zoom Out",
                        tag = "showroom_zoom_out"
                    ) { previewGlRef?.adjustZoom(-0.22f) }
                    ShowroomZoomButton(
                        icon = Icons.Filled.Refresh,
                        contentDesc = "Reset Camera",
                        tag = "showroom_zoom_reset"
                    ) { previewGlRef?.resetCamera() }
                }

                // Bottom Animation Preview Strip & Select/Unlock Action
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(ObsidianBg.copy(alpha = 0.80f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CharacterPreviewPose.entries.forEach { pose ->
                            FilterChip(
                                selected = previewPose == pose,
                                onClick = {
                                    viewModel.soundEngine.playUiClick()
                                    previewPose = pose
                                },
                                label = { Text(pose.label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (pose == CharacterPreviewPose.VICTORY) SolarGold else MoltenAmber,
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
                        Text(
                            text = "SWIPE TO ROTATE • PINCH TO ZOOM",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )

                        when {
                            isEquipped -> {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = TacticalGreen.copy(alpha = 0.20f),
                                        border = BorderStroke(1.dp, TacticalGreen)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = TacticalGreen, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("SELECTED", style = MaterialTheme.typography.labelMedium, color = TacticalGreen, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.resetCharacterDefaults() },
                                        modifier = Modifier.height(38.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Text("RESET LOOK", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                    }
                                }
                            }
                            isUnlocked -> {
                                Button(
                                    onClick = { viewModel.selectOperator(inspectedOp.id) },
                                    modifier = Modifier.height(44.dp).testTag("select_character_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = MoltenAmber, contentColor = ObsidianBg)
                                ) {
                                    Text("SELECT CHARACTER", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                            }
                            else -> {
                                val canAfford = profile.stats.battleCoins >= inspectedOp.rarity.unlockCost
                                Button(
                                    onClick = { viewModel.unlockOperator(inspectedOp.id) },
                                    enabled = canAfford,
                                    modifier = Modifier.height(44.dp).testTag("unlock_character_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (canAfford) SolarGold else SlateSurfaceElevated,
                                        contentColor = ObsidianBg,
                                        disabledContainerColor = SlateSurfaceElevated,
                                        disabledContentColor = TextSecondary
                                    )
                                ) {
                                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (canAfford) "UNLOCK • ${inspectedOp.rarity.unlockCost} COINS" else "NEED ${inspectedOp.rarity.unlockCost} COINS",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // RIGHT PANE: 20-Character Roster Grid & Full Customization Studio
        Card(
            modifier = Modifier.weight(1.12f).fillMaxHeight(),
            colors = CardDefaults.cardColors(containerColor = SlateSurface.copy(alpha = 0.92f)),
            border = BorderStroke(1.dp, SlateBorder)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                // Pane Mode Switcher (ROSTER 20 vs CUSTOMIZE)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShowroomPaneMode.entries.forEach { mode ->
                        val active = paneMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("showroom_mode_${mode.name.lowercase()}")
                                .clickable {
                                    viewModel.soundEngine.playUiClick()
                                    paneMode = mode
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MoltenAmber else SlateSurfaceElevated,
                            border = BorderStroke(1.dp, if (active) SolarGold else SlateBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) ObsidianBg else TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (paneMode == ShowroomPaneMode.ROSTER) {
                    RosterGridSection(
                        profile = profile,
                        inspectedId = inspectedId,
                        rarityFilter = rarityFilter,
                        onFilterChange = { rarityFilter = it },
                        onInspect = { viewModel.inspectOperator(it) }
                    )
                } else {
                    CustomizeCharacterSection(
                        profile = profile,
                        isInspectingDifferentOp = !isEquipped,
                        inspectedOp = inspectedOp,
                        customizeCat = customizeCat,
                        onSelectCategory = { customizeCat = it },
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@Composable
private fun ShowroomZoomButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.size(40.dp).testTag(tag),
        shape = CircleShape,
        color = ObsidianBg.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        IconButton(onClick = onClick) {
            Icon(icon, contentDescription = contentDesc, tint = TextPrimary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun RosterGridSection(
    profile: PlayerProfile,
    inspectedId: String,
    rarityFilter: CharacterRarity?,
    onFilterChange: (CharacterRarity?) -> Unit,
    onInspect: (String) -> Unit
) {
    val filteredOps = remember(rarityFilter) {
        if (rarityFilter == null) GameCatalog.operators
        else GameCatalog.operators.filter { it.rarity == rarityFilter }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = rarityFilter == null,
                onClick = { onFilterChange(null) },
                label = { Text("ALL (${GameCatalog.operators.size})", style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyberCyan, selectedLabelColor = ObsidianBg)
            )
            CharacterRarity.entries.forEach { r ->
                val count = GameCatalog.operators.count { it.rarity == r }
                FilterChip(
                    selected = rarityFilter == r,
                    onClick = { onFilterChange(r) },
                    label = { Text("${r.displayName.uppercase()} ($count)", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(r.badgeHex),
                        selectedLabelColor = ObsidianBg
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            items(filteredOps, key = { it.id }) { op ->
                val isInspected = op.id == inspectedId
                val isEquipped = op.id == profile.selectedOperatorId
                val unlocked = GameCatalog.isOperatorUnlocked(op, profile)
                val rColor = Color(op.rarity.badgeHex)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("operator_${op.id}")
                        .clickable { onInspect(op.id) },
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        isInspected -> rColor.copy(alpha = 0.22f)
                        unlocked -> SlateSurfaceElevated
                        else -> ObsidianBg.copy(alpha = 0.65f)
                    },
                    border = BorderStroke(if (isInspected) 2.dp else 1.dp, if (isInspected) rColor else SlateBorder)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(op.primaryColorRgb[0], op.primaryColorRgb[1], op.primaryColorRgb[2]))
                                        .border(1.5.dp, rColor, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = op.rarity.displayName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = rColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            when {
                                isEquipped -> Icon(Icons.Filled.CheckCircle, contentDescription = "Equipped", tint = TacticalGreen, modifier = Modifier.size(18.dp))
                                !unlocked -> Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = SolarGold, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text("${op.rarity.unlockCost}", style = MaterialTheme.typography.labelSmall, color = SolarGold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = op.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (unlocked) TextPrimary else TextSecondary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = op.role,
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomizeCharacterSection(
    profile: PlayerProfile,
    isInspectingDifferentOp: Boolean,
    inspectedOp: OperatorDef,
    customizeCat: CustomizeCategory,
    onSelectCategory: (CustomizeCategory) -> Unit,
    viewModel: GameViewModel
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (isInspectingDifferentOp) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                shape = RoundedCornerShape(8.dp),
                color = MoltenAmber.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, MoltenAmber)
            ) {
                Text(
                    text = "Customizing active character (${GameCatalog.getOperator(profile.selectedOperatorId).name}). Select ${inspectedOp.name} to preview edits on them.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CustomizeCategory.entries.forEach { cat ->
                FilterChip(
                    selected = customizeCat == cat,
                    onClick = {
                        viewModel.soundEngine.playUiClick()
                        onSelectCategory(cat)
                    },
                    label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyberCyan, selectedLabelColor = ObsidianBg)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (customizeCat) {
                CustomizeCategory.HEAD -> {
                    Text("HEADGEAR, MASKS & HELMETS", style = MaterialTheme.typography.labelLarge, color = CyberCyan)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeadgearStyle.entries.forEach { hg ->
                            FilterChip(
                                selected = hg == profile.selectedHeadgear,
                                onClick = { viewModel.selectHeadgear(hg) },
                                label = { Text(hg.displayName) },
                                modifier = Modifier.testTag("headgear_${hg.name.lowercase()}"),
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyberCyan, selectedLabelColor = ObsidianBg)
                            )
                        }
                    }

                    Text("HAIRSTYLE", style = MaterialTheme.typography.labelLarge, color = SolarGold)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HairStyle.entries.forEach { hs ->
                            FilterChip(
                                selected = hs == profile.selectedHairStyle,
                                onClick = { viewModel.selectHairStyle(hs) },
                                label = { Text(hs.displayName) },
                                modifier = Modifier.testTag("hair_${hs.name.lowercase()}"),
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MoltenAmber, selectedLabelColor = ObsidianBg)
                            )
                        }
                    }

                    Text("HAIR COLOR", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    ColorSwatchRow(
                        swatches = CustomizationPalettes.hairColors,
                        selectedIndex = profile.selectedHairColorIndex,
                        onSelect = { viewModel.selectHairColor(it) }
                    )
                }

                CustomizeCategory.OUTFIT -> {
                    Text("SHIRT & JACKET STYLE", style = MaterialTheme.typography.labelLarge, color = SolarGold)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutfitStyle.entries.forEach { os ->
                            FilterChip(
                                selected = os == profile.selectedOutfitStyle,
                                onClick = { viewModel.selectOutfitStyle(os) },
                                label = { Text(os.displayName) },
                                modifier = Modifier.testTag("outfit_${os.name.lowercase()}"),
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MoltenAmber, selectedLabelColor = ObsidianBg)
                            )
                        }
                    }

                    Text("JACKET / SUIT COLOR", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    ColorSwatchRow(
                        swatches = CustomizationPalettes.garmentColors,
                        selectedIndex = profile.selectedJacketColorIndex,
                        onSelect = { viewModel.selectJacketColor(it) }
                    )

                    Text("TACTICAL ARMOR SKIN PRESETS", style = MaterialTheme.typography.labelLarge, color = CyberCyan)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OperatorSkin.entries.forEach { skin ->
                            SkinSwatchCard(
                                label = skin.displayName,
                                color = Color(skin.previewHex),
                                selected = skin == profile.selectedOperatorSkin,
                                onClick = { viewModel.selectOperatorSkin(skin) }
                            )
                        }
                    }

                    Text("PANTS & BOOTS COLOR", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    ColorSwatchRow(
                        swatches = CustomizationPalettes.garmentColors,
                        selectedIndex = profile.selectedPantsColorIndex,
                        onSelect = { viewModel.selectPantsColor(it) }
                    )

                    Text("GLOVES COLOR", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    ColorSwatchRow(
                        swatches = CustomizationPalettes.garmentColors,
                        selectedIndex = profile.selectedGloveColorIndex,
                        onSelect = { viewModel.selectGloveColor(it) }
                    )
                }

                CustomizeCategory.GEAR -> {
                    Text("BACKPACKS", style = MaterialTheme.typography.labelLarge, color = SolarGold)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BackpackStyle.entries.forEach { bp ->
                            FilterChip(
                                selected = bp == profile.selectedBackpackStyle,
                                onClick = { viewModel.selectBackpackStyle(bp) },
                                label = { Text(bp.displayName) },
                                modifier = Modifier.testTag("backpack_${bp.name.lowercase()}"),
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MoltenAmber, selectedLabelColor = ObsidianBg)
                            )
                        }
                    }

                    Text("ACCESSORIES", style = MaterialTheme.typography.labelLarge, color = CyberCyan)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AccessoryStyle.entries.forEach { acc ->
                            FilterChip(
                                selected = acc == profile.selectedAccessory,
                                onClick = { viewModel.selectAccessory(acc) },
                                label = { Text(acc.displayName) },
                                modifier = Modifier.testTag("accessory_${acc.name.lowercase()}"),
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyberCyan, selectedLabelColor = ObsidianBg)
                            )
                        }
                    }

                    Text("PARACHUTE SKINS", style = MaterialTheme.typography.labelLarge, color = SolarGold)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ParachuteSkin.entries.forEach { chute ->
                            SkinSwatchCard(
                                label = chute.displayName,
                                color = Color(chute.previewHex),
                                selected = chute == profile.selectedParachuteSkin,
                                icon = Icons.Filled.FlightTakeoff,
                                onClick = { viewModel.selectParachuteSkin(chute) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    swatches: List<SwatchColor>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(
            selected = selectedIndex == -1,
            onClick = { onSelect(-1) },
            label = { Text("Default", style = MaterialTheme.typography.labelSmall) },
            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SolarGold, selectedLabelColor = ObsidianBg)
        )
        swatches.forEachIndexed { index, swatch ->
            val selected = selectedIndex == index
            val c = Color(swatch.previewHex)
            Surface(
                modifier = Modifier
                    .height(40.dp)
                    .clickable { onSelect(index) },
                shape = RoundedCornerShape(20.dp),
                color = if (selected) c.copy(alpha = 0.30f) else SlateSurfaceElevated,
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) SolarGold else SlateBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(c).border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(swatch.name, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun SkinSwatchCard(
    label: String,
    color: Color,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Filled.Shield,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(120.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) color.copy(alpha = 0.22f) else SlateSurfaceElevated,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) color else SlateBorder)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(30.dp).clip(CircleShape).background(color),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = ObsidianBg, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
