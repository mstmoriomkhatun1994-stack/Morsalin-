package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GameCatalog
import com.example.model.AccessoryStyle
import com.example.model.BackpackStyle
import com.example.model.GameMode
import com.example.model.HeadgearStyle
import com.example.model.MatchQueueType
import com.example.model.OutfitStyle
import com.example.model.ParachuteSkin
import com.example.model.PlayerProfile
import com.example.model.RankTier
import com.example.model.StoreCategory
import com.example.model.TimeOfDay
import com.example.model.VictoryDanceStyle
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

@Composable
fun LobbyModalShell(
    title: String,
    subtitle: String,
    icon: ImageVector,
    coins: Int,
    onClose: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.80f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxSize(),
            colors = CardDefaults.cardColors(containerColor = SlateSurface.copy(alpha = 0.96f)),
            border = BorderStroke(1.5.dp, SlateBorder),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MoltenAmber.copy(alpha = 0.2f))
                                .border(1.dp, MoltenAmber, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = title, tint = SolarGold, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SlateSurfaceElevated,
                            border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.MonetizationOn, contentDescription = "Coins", tint = SolarGold, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("$coins", style = MaterialTheme.typography.titleSmall, color = SolarGold, fontWeight = FontWeight.Bold)
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("modal_close_button"),
                            shape = CircleShape,
                            color = SlateSurfaceElevated,
                            border = BorderStroke(1.dp, SlateBorder)
                        ) {
                            IconButton(onClick = onClose) {
                                Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextPrimary)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    content()
                }
            }
        }
    }
}

@Composable
fun StoreModalContent(profile: PlayerProfile, viewModel: GameViewModel) {
    var category by remember { mutableStateOf(StoreCategory.CHARACTERS) }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StoreCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = {
                        viewModel.soundEngine.playUiClick()
                        category = cat
                    },
                    label = { Text(cat.label) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MoltenAmber, selectedLabelColor = ObsidianBg)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        when (category) {
            StoreCategory.CHARACTERS -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(GameCatalog.operators, key = { it.id }) { op ->
                        val unlocked = GameCatalog.isOperatorUnlocked(op, profile)
                        val equipped = profile.selectedOperatorId == op.id
                        val rCol = Color(op.rarity.badgeHex)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SlateSurfaceElevated),
                            border = BorderStroke(1.dp, if (equipped) TacticalGreen else rCol.copy(alpha = 0.65f))
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(op.rarity.displayName.uppercase(), style = MaterialTheme.typography.labelSmall, color = rCol, fontWeight = FontWeight.Bold)
                                Text(op.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("+${op.armorBonus} Armor • ${op.role}", style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
                                Spacer(modifier = Modifier.height(4.dp))
                                if (equipped) {
                                    OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().height(40.dp)) {
                                        Text("EQUIPPED", style = MaterialTheme.typography.labelSmall, color = TacticalGreen)
                                    }
                                } else if (unlocked) {
                                    Button(
                                        onClick = { viewModel.selectOperator(op.id) },
                                        modifier = Modifier.fillMaxWidth().height(40.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = ObsidianBg)
                                    ) {
                                        Text("EQUIP", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    val canBuy = profile.stats.battleCoins >= op.rarity.unlockCost
                                    Button(
                                        onClick = { viewModel.unlockOperator(op.id) },
                                        enabled = canBuy,
                                        modifier = Modifier.fillMaxWidth().height(40.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = ObsidianBg)
                                    ) {
                                        Text("BUY ${op.rarity.unlockCost}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            StoreCategory.PETS -> {
                PetGridSection(profile, viewModel)
            }
            StoreCategory.WEAPONS -> {
                WeaponArmoryContent(profile, viewModel)
            }
            StoreCategory.PARACHUTES -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(ParachuteSkin.entries) { chute ->
                        val equipped = profile.selectedParachuteSkin == chute
                        val c = Color(chute.previewHex)
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable { viewModel.selectParachuteSkin(chute) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (equipped) c.copy(alpha = 0.22f) else SlateSurfaceElevated,
                            border = BorderStroke(if (equipped) 2.dp else 1.dp, if (equipped) c else SlateBorder)
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(c), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.FlightTakeoff, contentDescription = null, tint = ObsidianBg)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(chute.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text("Dropship Canopy Skin", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                }
                                Text(if (equipped) "ACTIVE" else "EQUIP", style = MaterialTheme.typography.labelLarge, color = if (equipped) TacticalGreen else SolarGold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VaultModalContent(profile: PlayerProfile, viewModel: GameViewModel) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("EQUIPPED OUTFIT STYLE", style = MaterialTheme.typography.labelLarge, color = SolarGold)
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutfitStyle.entries.forEach { os ->
                FilterChip(
                    selected = profile.selectedOutfitStyle == os,
                    onClick = { viewModel.selectOutfitStyle(os) },
                    label = { Text(os.displayName) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MoltenAmber, selectedLabelColor = ObsidianBg)
                )
            }
        }

        Text("HEADGEAR & MASKS", style = MaterialTheme.typography.labelLarge, color = CyberCyan)
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeadgearStyle.entries.forEach { hg ->
                FilterChip(
                    selected = profile.selectedHeadgear == hg,
                    onClick = { viewModel.selectHeadgear(hg) },
                    label = { Text(hg.displayName) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyberCyan, selectedLabelColor = ObsidianBg)
                )
            }
        }

        Text("BACKPACKS & ACCESSORIES", style = MaterialTheme.typography.labelLarge, color = SolarGold)
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BackpackStyle.entries.forEach { bp ->
                FilterChip(
                    selected = profile.selectedBackpackStyle == bp,
                    onClick = { viewModel.selectBackpackStyle(bp) },
                    label = { Text(bp.displayName) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MoltenAmber, selectedLabelColor = ObsidianBg)
                )
            }
            AccessoryStyle.entries.forEach { acc ->
                FilterChip(
                    selected = profile.selectedAccessory == acc,
                    onClick = { viewModel.selectAccessory(acc) },
                    label = { Text(acc.displayName) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TacticalGreen, selectedLabelColor = ObsidianBg)
                )
            }
        }

        Text("EMOTES & VICTORY DANCES (TAP TO PREVIEW IN HANGAR)", style = MaterialTheme.typography.labelLarge, color = CyberCyan)
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VictoryDanceStyle.entries.forEach { dance ->
                FilterChip(
                    selected = profile.selectedEmote == dance,
                    onClick = { viewModel.selectLobbyEmote(dance) },
                    label = { Text(dance.displayName) },
                    leadingIcon = { Icon(Icons.Filled.EmojiEmotions, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SolarGold, selectedLabelColor = ObsidianBg)
                )
            }
        }

        Text("OWNED PARACHUTE SKINS", style = MaterialTheme.typography.labelLarge, color = SolarGold)
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ParachuteSkin.entries.forEach { chute ->
                FilterChip(
                    selected = profile.selectedParachuteSkin == chute,
                    onClick = { viewModel.selectParachuteSkin(chute) },
                    label = { Text(chute.displayName) },
                    leadingIcon = { Icon(Icons.Filled.FlightTakeoff, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(chute.previewHex), selectedLabelColor = ObsidianBg)
                )
            }
        }
    }
}

@Composable
fun WeaponArmoryContent(profile: PlayerProfile, viewModel: GameViewModel) {
    var selectedWeapon by remember(profile.selectedLobbyWeaponId) {
        mutableStateOf(GameCatalog.weaponsById[profile.selectedLobbyWeaponId] ?: GameCatalog.weapons.first())
    }
    val equippedSkin = profile.equippedWeaponSkins[selectedWeapon.id] ?: WeaponSkin.OBSIDIAN_CARBON
    val isLobbyGun = profile.selectedLobbyWeaponId == selectedWeapon.id

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(GameCatalog.weapons) { w ->
                val isSel = w.id == selectedWeapon.id
                val inHand = w.id == profile.selectedLobbyWeaponId
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable {
                        viewModel.soundEngine.playUiClick()
                        selectedWeapon = w
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSel) MoltenAmber.copy(alpha = 0.2f) else SlateSurfaceElevated,
                    border = BorderStroke(1.dp, if (isSel) MoltenAmber else SlateBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(w.name.uppercase(), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = if (inHand) "${w.category.label} • EQUIPPED IN LOBBY" else w.category.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (inHand) TacticalGreen else CyberCyan
                            )
                        }
                        Text("DMG ${w.damage}", style = MaterialTheme.typography.labelLarge, color = SolarGold)
                    }
                }
            }
        }

        Column(
            modifier = Modifier.weight(1.1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(selectedWeapon.name.uppercase(), style = MaterialTheme.typography.headlineSmall, color = SolarGold, fontWeight = FontWeight.Bold)
                    Text("${selectedWeapon.category.label} • Mag ${selectedWeapon.magSize} • Reload ${selectedWeapon.reloadTimeSec}s", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Button(
                    onClick = { viewModel.selectLobbyWeapon(selectedWeapon.id) },
                    enabled = !isLobbyGun,
                    modifier = Modifier.height(44.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (isLobbyGun) TacticalGreen else CyberCyan, contentColor = ObsidianBg)
                ) {
                    Text(if (isLobbyGun) "HELD IN LOBBY" else "HOLD IN LOBBY", fontWeight = FontWeight.Bold)
                }
            }

            SpecBar("DAMAGE", (selectedWeapon.damage * selectedWeapon.pellets) / 115f, MoltenAmber)
            SpecBar("FIRE RATE", (1f / selectedWeapon.fireIntervalSec).coerceAtMost(16f) / 16f, CyberCyan)
            SpecBar("RANGE", selectedWeapon.range / 210f, TacticalGreen)

            Text("WEAPON SKINS", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WeaponSkin.entries.forEach { skin ->
                    val selected = skin == equippedSkin
                    val c = Color(skin.previewHex)
                    Surface(
                        modifier = Modifier.width(120.dp).clickable { viewModel.equipWeaponSkin(selectedWeapon.id, skin) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) c.copy(alpha = 0.25f) else SlateSurfaceElevated,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) c else SlateBorder)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(c), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.MilitaryTech, contentDescription = skin.displayName, tint = ObsidianBg, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(skin.displayName, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecBar(label: String, fraction: Float, color: Color) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text("${(fraction * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
        }
        Spacer(modifier = Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0.05f, 1f) },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = SlateSurfaceElevated
        )
    }
}

@Composable
fun PetGridSection(profile: PlayerProfile, viewModel: GameViewModel) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("SELECT A 3D HANGAR COMPANION PET", style = MaterialTheme.typography.titleMedium, color = CyberCyan)
            OutlinedButton(onClick = { viewModel.selectPet(null) }, modifier = Modifier.height(40.dp)) {
                Text("HIDE PET", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(GameCatalog.pets, key = { it.id }) { pet ->
                val unlocked = GameCatalog.isPetUnlocked(pet, profile)
                val equipped = profile.selectedPetId == pet.id
                val col = Color(pet.previewHex)
                Card(
                    colors = CardDefaults.cardColors(containerColor = SlateSurfaceElevated),
                    border = BorderStroke(if (equipped) 2.dp else 1.dp, if (equipped) TacticalGreen else col.copy(alpha = 0.7f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(34.dp).clip(CircleShape).background(col.copy(alpha = 0.25f)).border(1.5.dp, col, CircleShape), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Pets, contentDescription = pet.name, tint = col, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(pet.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                                    Text("${pet.species.displayName} • ${pet.rarity.displayName}", style = MaterialTheme.typography.labelSmall, color = col)
                                }
                            }
                            if (equipped) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Active", tint = TacticalGreen)
                            }
                        }
                        Text("${pet.abilityName}: ${pet.abilityDesc}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2)
                        if (equipped) {
                            OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().height(42.dp)) {
                                Text("FOLLOWING ON PODIUM", style = MaterialTheme.typography.labelSmall, color = TacticalGreen)
                            }
                        } else if (unlocked) {
                            Button(
                                onClick = { viewModel.selectPet(pet.id) },
                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = ObsidianBg)
                            ) {
                                Text("EQUIP COMPANION", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            val canBuy = profile.stats.battleCoins >= pet.unlockCost
                            Button(
                                onClick = { viewModel.unlockPet(pet.id) },
                                enabled = canBuy,
                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = ObsidianBg)
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("UNLOCK • ${pet.unlockCost} COINS", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MissionsEventsModalContent(
    profile: PlayerProfile,
    viewModel: GameViewModel,
    initialEventsTab: Boolean
) {
    var showEvents by remember(initialEventsTab) { mutableStateOf(initialEventsTab) }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !showEvents,
                onClick = { showEvents = false },
                label = { Text("DAILY & CAREER MISSIONS") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MoltenAmber, selectedLabelColor = ObsidianBg)
            )
            FilterChip(
                selected = showEvents,
                onClick = { showEvents = true },
                label = { Text("LIVE SEASON EVENTS") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyberCyan, selectedLabelColor = ObsidianBg)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        if (!showEvents) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GameCatalog.missions, key = { it.id }) { m ->
                    val progress = viewModel.getMissionProgress(m, profile.stats)
                    val claimed = profile.claimedMissionIds.contains(m.id)
                    val complete = progress >= m.targetValue
                    Card(colors = CardDefaults.cardColors(containerColor = SlateSurfaceElevated), border = BorderStroke(1.dp, if (complete && !claimed) SolarGold else SlateBorder)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text(m.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Spacer(modifier = Modifier.height(5.dp))
                                LinearProgressIndicator(
                                    progress = { (progress.toFloat() / m.targetValue.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(0.85f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    color = if (complete) TacticalGreen else CyberCyan,
                                    trackColor = ObsidianBg
                                )
                                Text("${progress.coerceAtMost(m.targetValue)} / ${m.targetValue}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Button(
                                onClick = { viewModel.claimMission(m.id) },
                                enabled = complete && !claimed,
                                modifier = Modifier.height(44.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = ObsidianBg)
                            ) {
                                Text(if (claimed) "CLAIMED" else if (complete) "CLAIM +${m.rewardCoins}" else "+${m.rewardCoins}", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GameCatalog.events, key = { it.id }) { ev ->
                    val claimed = profile.claimedEventIds.contains(ev.id)
                    val ready = profile.stats.matchesPlayed >= ev.requiredMatches
                    Card(colors = CardDefaults.cardColors(containerColor = SlateSurfaceElevated), border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f))) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.badge, style = MaterialTheme.typography.labelSmall, color = MoltenAmber, fontWeight = FontWeight.Bold)
                                Text(ev.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text(ev.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text("Matches: ${profile.stats.matchesPlayed.coerceAtMost(ev.requiredMatches)} / ${ev.requiredMatches}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Button(
                                onClick = { viewModel.claimEvent(ev.id) },
                                enabled = ready && !claimed,
                                modifier = Modifier.height(44.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = ObsidianBg)
                            ) {
                                Text(if (claimed) "CLAIMED" else "CLAIM +${ev.rewardCoins}", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FriendsModalContent(profile: PlayerProfile, viewModel: GameViewModel) {
    val invited by viewModel.invitedFriendIds.collectAsState()
    var friendInput by remember { mutableStateOf("") }
    val allFriends = remember(profile.customFriendCallsigns) {
        GameCatalog.defaultFriends + profile.customFriendCallsigns.mapIndexed { idx, name ->
            com.example.model.FriendEntry("custom_$idx", name, "Silver • 1200 RP", "In Lobby • Ready", true)
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = friendInput,
                onValueChange = { friendInput = it },
                label = { Text("Add Friend Callsign") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (viewModel.addFriendByCallsign(friendInput)) {
                        friendInput = ""
                    }
                },
                modifier = Modifier.height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = ObsidianBg)
            ) {
                Icon(Icons.Filled.GroupAdd, contentDescription = "Add Friend")
                Spacer(modifier = Modifier.width(6.dp))
                Text("ADD", fontWeight = FontWeight.Bold)
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(allFriends, key = { it.id }) { fr ->
                val isInv = invited.contains(fr.id)
                Surface(shape = RoundedCornerShape(10.dp), color = SlateSurfaceElevated, border = BorderStroke(1.dp, SlateBorder)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(if (fr.isOnline) TacticalGreen else TextSecondary))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(fr.callsign, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text("${fr.rankLabel} • ${fr.status}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }
                        if (fr.isOnline) {
                            Button(
                                onClick = { viewModel.toggleInviteFriend(fr.id) },
                                modifier = Modifier.height(42.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isInv) TacticalGreen else MoltenAmber,
                                    contentColor = ObsidianBg
                                )
                            ) {
                                Text(if (isInv) "INVITED" else "INVITE SQUAD", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text("OFFLINE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MailModalContent(profile: PlayerProfile, viewModel: GameViewModel) {
    val unclaimedCount = GameCatalog.defaultMail.count { !profile.claimedMailIds.contains(it.id) }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("$unclaimedCount Unclaimed Supply Messages", style = MaterialTheme.typography.titleMedium, color = CyberCyan)
            Button(
                onClick = { viewModel.claimAllMail() },
                enabled = unclaimedCount > 0,
                modifier = Modifier.height(44.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = ObsidianBg)
            ) {
                Icon(Icons.Filled.Mail, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("CLAIM ALL", fontWeight = FontWeight.Bold)
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(GameCatalog.defaultMail, key = { it.id }) { msg ->
                val claimed = profile.claimedMailIds.contains(msg.id)
                Card(colors = CardDefaults.cardColors(containerColor = SlateSurfaceElevated), border = BorderStroke(1.dp, if (!claimed) SolarGold else SlateBorder)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${msg.sender} • ${msg.timestamp}", style = MaterialTheme.typography.labelSmall, color = MoltenAmber)
                            Text(msg.subject, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                            Text(msg.body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = { viewModel.claimMail(msg.id) },
                            enabled = !claimed,
                            modifier = Modifier.height(42.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = ObsidianBg)
                        ) {
                            Text(if (claimed) "CLAIMED" else "CLAIM +${msg.rewardCoins}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileModalContent(profile: PlayerProfile, viewModel: GameViewModel) {
    val tier = RankTier.fromPoints(profile.stats.rankPoints)
    val kd = if (profile.stats.matchesPlayed == 0) 0f else profile.stats.totalKills.toFloat() / (profile.stats.matchesPlayed - profile.stats.wins).coerceAtLeast(1)
    var callsign by remember(profile.callsign) { mutableStateOf(profile.callsign) }

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = RoundedCornerShape(12.dp), color = SlateSurfaceElevated, border = BorderStroke(1.5.dp, Color(tier.badgeHex))) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(56.dp).clip(CircleShape).background(Color(tier.badgeHex).copy(alpha = 0.25f)).border(2.dp, Color(tier.badgeHex), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = tier.displayName, tint = Color(tier.badgeHex), modifier = Modifier.size(30.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(profile.callsign, style = MaterialTheme.typography.headlineSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text("BR RANKED TIER: ${tier.displayName.uppercase()}", style = MaterialTheme.typography.labelLarge, color = Color(tier.badgeHex))
                        Text("${profile.stats.rankPoints} Rank Points", style = MaterialTheme.typography.bodySmall, color = CyberCyan)
                    }
                }
            }

            OutlinedTextField(
                value = callsign,
                onValueChange = {
                    callsign = it
                    viewModel.updateCallsign(it)
                },
                label = { Text("Update Operator Callsign") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("CAREER COMBAT RECORD", style = MaterialTheme.typography.titleMedium, color = SolarGold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CareerTile("MATCHES", "${profile.stats.matchesPlayed}", CyberCyan, Modifier.weight(1f))
                CareerTile("BOOYAH / WINS", "${profile.stats.wins}", TacticalGreen, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CareerTile("ELIMINATIONS", "${profile.stats.totalKills}", MoltenAmber, Modifier.weight(1f))
                CareerTile("K/D RATIO", "%.2f".format(kd), SolarGold, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CareerTile("TOTAL DAMAGE", "${profile.stats.totalDamage}", CrimsonAlert, Modifier.weight(1f))
                CareerTile("BATTLE COINS", "${profile.stats.battleCoins}", SolarGold, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CareerTile(label: String, value: String, color: Color, modifier: Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(10.dp), color = SlateSurfaceElevated, border = BorderStroke(1.dp, SlateBorder)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = color, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

@Composable
fun ModeMapPickerContent(
    profile: PlayerProfile,
    viewModel: GameViewModel,
    onDone: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("QUEUE TYPE", style = MaterialTheme.typography.labelLarge, color = SolarGold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MatchQueueType.entries.forEach { q ->
                val sel = profile.selectedQueueType == q
                Surface(
                    modifier = Modifier.weight(1f).clickable { viewModel.selectQueueType(q) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (sel) MoltenAmber.copy(alpha = 0.22f) else SlateSurfaceElevated,
                    border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) MoltenAmber else SlateBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(q.displayName, style = MaterialTheme.typography.titleMedium, color = if (sel) SolarGold else TextPrimary, fontWeight = FontWeight.Bold)
                        Text(q.subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
            }
        }

        Text("SQUAD FORMAT & TRAINING", style = MaterialTheme.typography.labelLarge, color = CyberCyan)
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GameMode.entries.forEach { mode ->
                val sel = profile.selectedMode == mode
                FilterChip(
                    selected = sel,
                    onClick = { viewModel.selectMode(mode) },
                    label = { Text(mode.displayName) },
                    leadingIcon = { Icon(if (mode.isTraining) Icons.Filled.Tune else Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyberCyan, selectedLabelColor = ObsidianBg)
                )
            }
        }

        Text("SELECT BATTLEGROUND MAP", style = MaterialTheme.typography.labelLarge, color = SolarGold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(GameCatalog.maps) { map ->
                val sel = map.id == profile.selectedMap
                Card(
                    modifier = Modifier.width(210.dp).height(126.dp).clickable { viewModel.selectMap(map.id) },
                    border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) MoltenAmber else SlateBorder)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(painter = painterResource(id = map.previewRes), contentDescription = map.name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.90f)))))
                        Column(modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)) {
                            Text(map.name.uppercase(), style = MaterialTheme.typography.titleMedium, color = if (sel) SolarGold else TextPrimary, fontWeight = FontWeight.Bold)
                            Text(map.subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        Text("LIGHTING & TIME OF DAY", style = MaterialTheme.typography.labelLarge, color = CyberCyan)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TimeOfDay.entries.forEach { tod ->
                val sel = profile.settings.timeOfDay == tod
                FilterChip(
                    selected = sel,
                    onClick = { viewModel.updateSettings { it.copy(timeOfDay = tod) } },
                    label = { Text(tod.displayName) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MoltenAmber, selectedLabelColor = ObsidianBg)
                )
            }
        }

        Button(
            onClick = onDone,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MoltenAmber, contentColor = ObsidianBg)
        ) {
            Text("CONFIRM DEPLOYMENT SETTINGS", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun MatchmakingOverlay(
    state: MatchmakingUiState,
    viewModel: GameViewModel
) {
    when (state) {
        MatchmakingUiState.Idle -> Unit
        is MatchmakingUiState.Searching -> {
            val map = GameCatalog.getMap(state.mapId)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg.copy(alpha = 0.86f))
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.width(440.dp).padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SlateSurface),
                    border = BorderStroke(1.5.dp, CyberCyan)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = MoltenAmber, strokeWidth = 4.dp)
                        Text("MATCHMAKING • ${state.queueType.displayName}", style = MaterialTheme.typography.titleLarge, color = SolarGold, fontWeight = FontWeight.Bold)
                        Text("${state.mode.displayName} • ${map.name.uppercase()}", style = MaterialTheme.typography.bodyMedium, color = CyberCyan)
                        LinearProgressIndicator(
                            progress = { (state.playersFound.toFloat() / state.maxPlayers.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = MoltenAmber,
                            trackColor = SlateSurfaceElevated
                        )
                        Text("COMBATANTS READY: ${state.playersFound} / ${state.maxPlayers}  •  ${state.elapsedSec}s", style = MaterialTheme.typography.labelLarge, color = TextPrimary)

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { viewModel.cancelMatchmaking() },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("cancel_matchmaking_button")
                            ) {
                                Text("CANCEL", color = TextPrimary)
                            }
                            Button(
                                onClick = { viewModel.skipToLoadingScreen() },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("deploy_now_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = MoltenAmber, contentColor = ObsidianBg)
                            ) {
                                Text("DEPLOY NOW", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        is MatchmakingUiState.Loading -> {
            val map = GameCatalog.getMap(state.mapId)
            Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
                Image(
                    painter = painterResource(id = map.previewRes),
                    contentDescription = map.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(listOf(ObsidianBg.copy(alpha = 0.55f), ObsidianBg.copy(alpha = 0.94f)))
                    )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("DROPPING INTO ${map.name.uppercase()}", style = MaterialTheme.typography.headlineMedium, color = SolarGold, fontWeight = FontWeight.Bold)
                            Text("${state.queueType.displayName} • ${state.mode.displayName} • ${state.mode.totalCombatants} Combatants", style = MaterialTheme.typography.titleMedium, color = CyberCyan)
                        }
                        OutlinedButton(onClick = { viewModel.cancelMatchmaking() }, modifier = Modifier.height(48.dp)) {
                            Text("BACK TO HANGAR", color = TextPrimary)
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(state.tipText, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                        LinearProgressIndicator(
                            progress = { state.progress },
                            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                            color = if (state.readyToEnter) TacticalGreen else MoltenAmber,
                            trackColor = SlateSurfaceElevated
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(state.statusText, style = MaterialTheme.typography.titleSmall, color = if (state.readyToEnter) TacticalGreen else CyberCyan)
                            Button(
                                onClick = { viewModel.enterMatchFromMatchmaking() },
                                enabled = state.readyToEnter,
                                modifier = Modifier.height(52.dp).testTag("enter_match_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.readyToEnter) TacticalGreen else SlateSurfaceElevated,
                                    contentColor = ObsidianBg
                                )
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ENTER MATCH", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
