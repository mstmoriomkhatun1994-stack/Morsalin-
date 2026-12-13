package com.example.data

import com.example.R
import com.example.model.AccessoryStyle
import com.example.model.BackpackStyle
import com.example.model.BattleMapConfig
import com.example.model.BattleMapId
import com.example.model.CharacterAppearance
import com.example.model.CharacterRarity
import com.example.model.CustomizationPalettes
import com.example.model.EventDef
import com.example.model.FriendEntry
import com.example.model.HairStyle
import com.example.model.HeadgearStyle
import com.example.model.MailMessage
import com.example.model.MapPoi
import com.example.model.MissionDef
import com.example.model.MissionMetric
import com.example.model.OperatorDef
import com.example.model.OperatorSkin
import com.example.model.OutfitStyle
import com.example.model.PetDef
import com.example.model.PetSpecies
import com.example.model.PlayerProfile
import com.example.model.ResolvedLighting
import com.example.model.TimeOfDay
import com.example.model.VictoryDanceStyle
import com.example.model.WeaponCategory
import com.example.model.WeaponDef

object GameCatalog {

    val operators = listOf(
        // 1. Shadow Ninja
        OperatorDef(
            id = "op_shadow_ninja",
            name = "Shadow Ninja",
            role = "Stealth Assassin",
            rarity = CharacterRarity.COMMON,
            description = "Silent rooftop infiltrator clad in midnight shinobi wraps and twin blades.",
            traitName = "Shadow Step",
            traitDesc = "Moves 6% faster on foot during tactical rotations.",
            armorBonus = 5,
            speedMult = 1.06f,
            bodyScaleX = 0.94f,
            bodyScaleY = 0.98f,
            skinToneRgb = floatArrayOf(0.84f, 0.66f, 0.54f),
            hairRgb = floatArrayOf(0.08f, 0.08f, 0.11f),
            eyeColorRgb = floatArrayOf(0.88f, 0.18f, 0.22f),
            primaryColorRgb = floatArrayOf(0.12f, 0.13f, 0.17f),
            pantsRgb = floatArrayOf(0.10f, 0.11f, 0.14f),
            gloveRgb = floatArrayOf(0.14f, 0.14f, 0.18f),
            defaultHeadgear = HeadgearStyle.PHANTOM_MASK,
            defaultHairStyle = HairStyle.NINJA_SPIKE,
            defaultOutfitStyle = OutfitStyle.SHINOBI_CLOAK,
            defaultBackpackStyle = BackpackStyle.KATANA_SCABBARD,
            defaultAccessory = AccessoryStyle.CAPE_SCARF,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.NINJA_STANCE
        ),
        // 2. Cyber Soldier
        OperatorDef(
            id = "op_cyber_soldier",
            name = "Cyber Soldier",
            role = "Exo Infantry",
            rarity = CharacterRarity.COMMON,
            description = "Augmented frontline trooper outfitted with reactive armor plating and NVG optics.",
            traitName = "Exo Plating",
            traitDesc = "Drops with +15 integrated tactical armor.",
            armorBonus = 15,
            speedMult = 1.01f,
            bodyScaleX = 1.04f,
            bodyScaleY = 1.01f,
            skinToneRgb = floatArrayOf(0.80f, 0.60f, 0.48f),
            hairRgb = floatArrayOf(0.12f, 0.72f, 0.92f),
            eyeColorRgb = floatArrayOf(0.12f, 0.88f, 0.98f),
            primaryColorRgb = floatArrayOf(0.16f, 0.24f, 0.34f),
            pantsRgb = floatArrayOf(0.14f, 0.18f, 0.24f),
            gloveRgb = floatArrayOf(0.10f, 0.28f, 0.36f),
            defaultHeadgear = HeadgearStyle.NVG_VISOR,
            defaultHairStyle = HairStyle.CYBER_UNDERCUT,
            defaultOutfitStyle = OutfitStyle.CYBER_EXOSUIT,
            defaultBackpackStyle = BackpackStyle.JET_THRUSTER,
            defaultAccessory = AccessoryStyle.SHOULDER_RADIO,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.CYBER_FLEX
        ),
        // 3. Desert Warrior
        OperatorDef(
            id = "op_desert_warrior",
            name = "Desert Warrior",
            role = "Dune Raider",
            rarity = CharacterRarity.COMMON,
            description = "Sandstorm veteran built for long canyon marches and close-quarters ambushes.",
            traitName = "Sand Endurance",
            traitDesc = "Drops with +12 rugged desert armor.",
            armorBonus = 12,
            speedMult = 1.02f,
            bodyScaleX = 1.03f,
            bodyScaleY = 1.0f,
            skinToneRgb = floatArrayOf(0.72f, 0.50f, 0.36f),
            hairRgb = floatArrayOf(0.18f, 0.12f, 0.08f),
            eyeColorRgb = floatArrayOf(0.28f, 0.18f, 0.10f),
            primaryColorRgb = floatArrayOf(0.64f, 0.50f, 0.34f),
            pantsRgb = floatArrayOf(0.46f, 0.38f, 0.26f),
            gloveRgb = floatArrayOf(0.32f, 0.24f, 0.16f),
            defaultHeadgear = HeadgearStyle.NONE,
            defaultHairStyle = HairStyle.TACTICAL_CROP,
            defaultOutfitStyle = OutfitStyle.DESERT_PONCHO,
            defaultBackpackStyle = BackpackStyle.COMBAT_PACK,
            defaultAccessory = AccessoryStyle.KNEE_BLADE,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.FIST_PUMP
        ),
        // 4. Arctic Fighter
        OperatorDef(
            id = "op_arctic_fighter",
            name = "Arctic Fighter",
            role = "Glacier Shock",
            rarity = CharacterRarity.COMMON,
            description = "Sub-zero alpine specialist wearing frost-camo thermal gear and ballistic shell.",
            traitName = "Cryo Shell",
            traitDesc = "Starts every match with +15 thermal armor.",
            armorBonus = 15,
            speedMult = 1.0f,
            bodyScaleX = 1.02f,
            bodyScaleY = 1.01f,
            skinToneRgb = floatArrayOf(0.90f, 0.74f, 0.66f),
            hairRgb = floatArrayOf(0.78f, 0.84f, 0.90f),
            eyeColorRgb = floatArrayOf(0.20f, 0.62f, 0.94f),
            primaryColorRgb = floatArrayOf(0.76f, 0.82f, 0.88f),
            pantsRgb = floatArrayOf(0.30f, 0.38f, 0.46f),
            gloveRgb = floatArrayOf(0.24f, 0.32f, 0.42f),
            defaultHeadgear = HeadgearStyle.TACTICAL_HELMET,
            defaultHairStyle = HairStyle.LONG_FLOW,
            defaultOutfitStyle = OutfitStyle.TACTICAL_JACKET,
            defaultBackpackStyle = BackpackStyle.SNIPER_GHILLIE_PACK,
            defaultAccessory = AccessoryStyle.SHOULDER_RADIO,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.FIST_PUMP
        ),
        // 5. Urban Commando
        OperatorDef(
            id = "op_urban_commando",
            name = "Urban Commando",
            role = "Vanguard Breacher",
            rarity = CharacterRarity.COMMON,
            description = "Versatile city strike specialist sporting crimson beret and heavy plate carrier.",
            traitName = "Iron Discipline",
            traitDesc = "Balanced +15 armor and agile breach speed.",
            armorBonus = 15,
            speedMult = 1.02f,
            bodyScaleX = 1.02f,
            bodyScaleY = 1.0f,
            skinToneRgb = floatArrayOf(0.58f, 0.38f, 0.27f),
            hairRgb = floatArrayOf(0.09f, 0.08f, 0.08f),
            eyeColorRgb = floatArrayOf(0.14f, 0.12f, 0.10f),
            primaryColorRgb = floatArrayOf(0.24f, 0.27f, 0.31f),
            pantsRgb = floatArrayOf(0.18f, 0.20f, 0.22f),
            gloveRgb = floatArrayOf(0.16f, 0.16f, 0.18f),
            defaultHeadgear = HeadgearStyle.SPEC_OPS_BERET,
            defaultHairStyle = HairStyle.TACTICAL_CROP,
            defaultOutfitStyle = OutfitStyle.TACTICAL_JACKET,
            defaultBackpackStyle = BackpackStyle.COMBAT_PACK,
            defaultAccessory = AccessoryStyle.KNEE_BLADE,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.FIST_PUMP
        ),
        // 6. Golden Samurai
        OperatorDef(
            id = "op_golden_samurai",
            name = "Golden Samurai",
            role = "Imperial Duelist",
            rarity = CharacterRarity.EPIC,
            description = "Gilded armored warrior carrying ceremonial twin katanas and crescent kabuto crest.",
            traitName = "Shogun Valor",
            traitDesc = "Heavy lamellar plating grants +22 starting armor.",
            armorBonus = 22,
            speedMult = 1.01f,
            bodyScaleX = 1.07f,
            bodyScaleY = 1.04f,
            skinToneRgb = floatArrayOf(0.84f, 0.66f, 0.50f),
            hairRgb = floatArrayOf(0.10f, 0.08f, 0.08f),
            eyeColorRgb = floatArrayOf(0.86f, 0.66f, 0.12f),
            primaryColorRgb = floatArrayOf(0.82f, 0.62f, 0.16f),
            pantsRgb = floatArrayOf(0.18f, 0.14f, 0.12f),
            gloveRgb = floatArrayOf(0.70f, 0.52f, 0.14f),
            defaultHeadgear = HeadgearStyle.SAMURAI_CREST,
            defaultHairStyle = HairStyle.SAMURAI_TOP_KNOT,
            defaultOutfitStyle = OutfitStyle.ROYAL_SAMURAI_ARMOR,
            defaultBackpackStyle = BackpackStyle.KATANA_SCABBARD,
            defaultAccessory = AccessoryStyle.HALO_EMBLEM,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.ROYAL_BOW
        ),
        // 7. Street Hunter
        OperatorDef(
            id = "op_street_hunter",
            name = "Street Hunter",
            role = "Rogue Tracker",
            rarity = CharacterRarity.RARE,
            description = "Rebellious mohawk brawler in crimson bomber rig built for high-speed gunfights.",
            traitName = "Adrenaline Rush",
            traitDesc = "Runs 7% faster while flanking enemies.",
            armorBonus = 5,
            speedMult = 1.07f,
            bodyScaleX = 0.97f,
            bodyScaleY = 0.99f,
            skinToneRgb = floatArrayOf(0.85f, 0.64f, 0.52f),
            hairRgb = floatArrayOf(0.88f, 0.18f, 0.16f),
            eyeColorRgb = floatArrayOf(0.22f, 0.16f, 0.12f),
            primaryColorRgb = floatArrayOf(0.58f, 0.15f, 0.16f),
            pantsRgb = floatArrayOf(0.16f, 0.17f, 0.22f),
            gloveRgb = floatArrayOf(0.62f, 0.16f, 0.14f),
            defaultHeadgear = HeadgearStyle.NONE,
            defaultHairStyle = HairStyle.MOHAWK_CREST,
            defaultOutfitStyle = OutfitStyle.TACTICAL_JACKET,
            defaultBackpackStyle = BackpackStyle.COMBAT_PACK,
            defaultAccessory = AccessoryStyle.CAPE_SCARF,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.CYBER_FLEX
        ),
        // 8. Tactical Sniper
        OperatorDef(
            id = "op_tactical_sniper",
            name = "Tactical Sniper",
            role = "Long-Range Overwatch",
            rarity = CharacterRarity.RARE,
            description = "Camouflaged marksman in stealth hood and recon pack for ridge domination.",
            traitName = "Overwatch",
            traitDesc = "Lightweight sniper cloak grants +4% movement agility.",
            armorBonus = 8,
            speedMult = 1.04f,
            bodyScaleX = 0.96f,
            bodyScaleY = 1.02f,
            skinToneRgb = floatArrayOf(0.82f, 0.62f, 0.48f),
            hairRgb = floatArrayOf(0.26f, 0.20f, 0.14f),
            eyeColorRgb = floatArrayOf(0.18f, 0.58f, 0.34f),
            primaryColorRgb = floatArrayOf(0.24f, 0.32f, 0.22f),
            pantsRgb = floatArrayOf(0.19f, 0.23f, 0.17f),
            gloveRgb = floatArrayOf(0.22f, 0.26f, 0.20f),
            defaultHeadgear = HeadgearStyle.SHADOW_HOOD,
            defaultHairStyle = HairStyle.TACTICAL_CROP,
            defaultOutfitStyle = OutfitStyle.DESERT_PONCHO,
            defaultBackpackStyle = BackpackStyle.SNIPER_GHILLIE_PACK,
            defaultAccessory = AccessoryStyle.SHOULDER_RADIO,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.FIST_PUMP
        ),
        // 9. Jungle Ranger
        OperatorDef(
            id = "op_jungle_ranger",
            name = "Jungle Ranger",
            role = "Emerald Pathfinder",
            rarity = CharacterRarity.RARE,
            description = "Deep-canopy scout blending emerald fatigues with rapid river-crossing endurance.",
            traitName = "Pathfinder",
            traitDesc = "Moves 5% faster across island terrain.",
            armorBonus = 10,
            speedMult = 1.05f,
            bodyScaleX = 1.0f,
            bodyScaleY = 1.0f,
            skinToneRgb = floatArrayOf(0.66f, 0.44f, 0.32f),
            hairRgb = floatArrayOf(0.14f, 0.10f, 0.08f),
            eyeColorRgb = floatArrayOf(0.16f, 0.48f, 0.26f),
            primaryColorRgb = floatArrayOf(0.16f, 0.38f, 0.22f),
            pantsRgb = floatArrayOf(0.14f, 0.26f, 0.16f),
            gloveRgb = floatArrayOf(0.22f, 0.28f, 0.18f),
            defaultHeadgear = HeadgearStyle.SPEC_OPS_BERET,
            defaultHairStyle = HairStyle.LONG_FLOW,
            defaultOutfitStyle = OutfitStyle.TACTICAL_JACKET,
            defaultBackpackStyle = BackpackStyle.SNIPER_GHILLIE_PACK,
            defaultAccessory = AccessoryStyle.KNEE_BLADE,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.FIST_PUMP
        ),
        // 10. Fire Warrior
        OperatorDef(
            id = "op_fire_warrior",
            name = "Fire Warrior",
            role = "Inferno Juggernaut",
            rarity = CharacterRarity.EPIC,
            description = "Molten-armored powerhouse radiating volcanic heat with blaze crest and heavy chest guard.",
            traitName = "Molten Core",
            traitDesc = "Forged chest armor adds +25 starting durability.",
            armorBonus = 25,
            speedMult = 0.99f,
            bodyScaleX = 1.11f,
            bodyScaleY = 1.05f,
            skinToneRgb = floatArrayOf(0.76f, 0.54f, 0.42f),
            hairRgb = floatArrayOf(0.96f, 0.44f, 0.08f),
            eyeColorRgb = floatArrayOf(1.0f, 0.52f, 0.08f),
            primaryColorRgb = floatArrayOf(0.72f, 0.20f, 0.08f),
            pantsRgb = floatArrayOf(0.24f, 0.12f, 0.10f),
            gloveRgb = floatArrayOf(0.84f, 0.34f, 0.10f),
            defaultHeadgear = HeadgearStyle.NONE,
            defaultHairStyle = HairStyle.MOHAWK_CREST,
            defaultOutfitStyle = OutfitStyle.ROYAL_SAMURAI_ARMOR,
            defaultBackpackStyle = BackpackStyle.COMBAT_PACK,
            defaultAccessory = AccessoryStyle.CAPE_SCARF,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.FIST_PUMP
        ),
        // 11. Ice Assassin
        OperatorDef(
            id = "op_ice_assassin",
            name = "Ice Assassin",
            role = "Frost Blade",
            rarity = CharacterRarity.EPIC,
            description = "Glacial striker with silver flowing hair, cryo-visor mask, and lightning reflexes.",
            traitName = "Subzero Reflex",
            traitDesc = "Agile build grants +7% sprint velocity.",
            armorBonus = 8,
            speedMult = 1.07f,
            bodyScaleX = 0.92f,
            bodyScaleY = 0.98f,
            skinToneRgb = floatArrayOf(0.92f, 0.78f, 0.74f),
            hairRgb = floatArrayOf(0.84f, 0.90f, 0.98f),
            eyeColorRgb = floatArrayOf(0.18f, 0.82f, 0.98f),
            primaryColorRgb = floatArrayOf(0.24f, 0.56f, 0.78f),
            pantsRgb = floatArrayOf(0.16f, 0.24f, 0.36f),
            gloveRgb = floatArrayOf(0.72f, 0.86f, 0.96f),
            defaultHeadgear = HeadgearStyle.PHANTOM_MASK,
            defaultHairStyle = HairStyle.LONG_FLOW,
            defaultOutfitStyle = OutfitStyle.SHINOBI_CLOAK,
            defaultBackpackStyle = BackpackStyle.KATANA_SCABBARD,
            defaultAccessory = AccessoryStyle.CAPE_SCARF,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.NINJA_STANCE
        ),
        // 12. Neon Phantom
        OperatorDef(
            id = "op_neon_phantom",
            name = "Neon Phantom",
            role = "Synth Infiltrator",
            rarity = CharacterRarity.RARE,
            description = "Electric magenta-and-cyan cyber runner with high-tech visor and thruster rig.",
            traitName = "Synth Overdrive",
            traitDesc = "Boosts combat speed by +5% with sleek exo suit.",
            armorBonus = 10,
            speedMult = 1.05f,
            bodyScaleX = 0.96f,
            bodyScaleY = 1.0f,
            skinToneRgb = floatArrayOf(0.82f, 0.62f, 0.52f),
            hairRgb = floatArrayOf(0.78f, 0.24f, 0.94f),
            eyeColorRgb = floatArrayOf(0.92f, 0.28f, 0.98f),
            primaryColorRgb = floatArrayOf(0.22f, 0.14f, 0.36f),
            pantsRgb = floatArrayOf(0.14f, 0.14f, 0.24f),
            gloveRgb = floatArrayOf(0.12f, 0.84f, 0.94f),
            defaultHeadgear = HeadgearStyle.PHANTOM_MASK,
            defaultHairStyle = HairStyle.CYBER_UNDERCUT,
            defaultOutfitStyle = OutfitStyle.CYBER_EXOSUIT,
            defaultBackpackStyle = BackpackStyle.JET_THRUSTER,
            defaultAccessory = AccessoryStyle.HALO_EMBLEM,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.CYBER_FLEX
        ),
        // 13. Royal Guard
        OperatorDef(
            id = "op_royal_guard",
            name = "Royal Guard",
            role = "Citadel Sentinel",
            rarity = CharacterRarity.EPIC,
            description = "Heavy crimson-and-gold armored protector forged to anchor squad defenses.",
            traitName = "Aegis Bastion",
            traitDesc = "Reinforced royal armor starts at +26 durability.",
            armorBonus = 26,
            speedMult = 0.98f,
            bodyScaleX = 1.12f,
            bodyScaleY = 1.06f,
            skinToneRgb = floatArrayOf(0.78f, 0.58f, 0.44f),
            hairRgb = floatArrayOf(0.22f, 0.16f, 0.12f),
            eyeColorRgb = floatArrayOf(0.88f, 0.72f, 0.16f),
            primaryColorRgb = floatArrayOf(0.54f, 0.12f, 0.18f),
            pantsRgb = floatArrayOf(0.20f, 0.14f, 0.16f),
            gloveRgb = floatArrayOf(0.84f, 0.68f, 0.22f),
            defaultHeadgear = HeadgearStyle.SAMURAI_CREST,
            defaultHairStyle = HairStyle.TACTICAL_CROP,
            defaultOutfitStyle = OutfitStyle.ROYAL_SAMURAI_ARMOR,
            defaultBackpackStyle = BackpackStyle.COMBAT_PACK,
            defaultAccessory = AccessoryStyle.CAPE_SCARF,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.ROYAL_BOW
        ),
        // 14. Ghost Operator
        OperatorDef(
            id = "op_ghost_operator",
            name = "Ghost Operator",
            role = "Phantom Recon",
            rarity = CharacterRarity.RARE,
            description = "Pale-slate hooded specialist vanishing into mist with silenced precision.",
            traitName = "Wraith Protocol",
            traitDesc = "+12 armor and silent +4% traversal pace.",
            armorBonus = 12,
            speedMult = 1.04f,
            bodyScaleX = 0.98f,
            bodyScaleY = 1.01f,
            skinToneRgb = floatArrayOf(0.86f, 0.72f, 0.64f),
            hairRgb = floatArrayOf(0.76f, 0.80f, 0.84f),
            eyeColorRgb = floatArrayOf(0.65f, 0.92f, 0.96f),
            primaryColorRgb = floatArrayOf(0.32f, 0.36f, 0.40f),
            pantsRgb = floatArrayOf(0.20f, 0.23f, 0.26f),
            gloveRgb = floatArrayOf(0.26f, 0.28f, 0.32f),
            defaultHeadgear = HeadgearStyle.SHADOW_HOOD,
            defaultHairStyle = HairStyle.NINJA_SPIKE,
            defaultOutfitStyle = OutfitStyle.TACTICAL_JACKET,
            defaultBackpackStyle = BackpackStyle.SNIPER_GHILLIE_PACK,
            defaultAccessory = AccessoryStyle.KNEE_BLADE,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.NINJA_STANCE
        ),
        // 15. Storm Breaker
        OperatorDef(
            id = "op_storm_breaker",
            name = "Storm Breaker",
            role = "Thunder Heavy",
            rarity = CharacterRarity.EPIC,
            description = "Electrified titan with storm-blue exo armor, twin thrusters, and shock plating.",
            traitName = "Thunder Shield",
            traitDesc = "Starts with +24 storm-plated armor.",
            armorBonus = 24,
            speedMult = 1.0f,
            bodyScaleX = 1.10f,
            bodyScaleY = 1.05f,
            skinToneRgb = floatArrayOf(0.52f, 0.36f, 0.26f),
            hairRgb = floatArrayOf(0.18f, 0.78f, 0.96f),
            eyeColorRgb = floatArrayOf(0.20f, 0.90f, 1.0f),
            primaryColorRgb = floatArrayOf(0.12f, 0.32f, 0.62f),
            pantsRgb = floatArrayOf(0.12f, 0.18f, 0.30f),
            gloveRgb = floatArrayOf(0.20f, 0.72f, 0.95f),
            defaultHeadgear = HeadgearStyle.TACTICAL_HELMET,
            defaultHairStyle = HairStyle.MOHAWK_CREST,
            defaultOutfitStyle = OutfitStyle.CYBER_EXOSUIT,
            defaultBackpackStyle = BackpackStyle.JET_THRUSTER,
            defaultAccessory = AccessoryStyle.HALO_EMBLEM,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.LEGEND_SPIN
        ),
        // 16. Cyber Ninja
        OperatorDef(
            id = "op_cyber_ninja",
            name = "Cyber Ninja",
            role = "Blade Hacker",
            rarity = CharacterRarity.EPIC,
            description = "High-tech shinobi pairing neon emerald NVG optics with carbon-forged katanas.",
            traitName = "Hyper Slash",
            traitDesc = "Moves 7% faster while hunting across close quarters.",
            armorBonus = 10,
            speedMult = 1.07f,
            bodyScaleX = 0.95f,
            bodyScaleY = 1.0f,
            skinToneRgb = floatArrayOf(0.84f, 0.66f, 0.56f),
            hairRgb = floatArrayOf(0.10f, 0.90f, 0.56f),
            eyeColorRgb = floatArrayOf(0.12f, 0.96f, 0.58f),
            primaryColorRgb = floatArrayOf(0.10f, 0.22f, 0.20f),
            pantsRgb = floatArrayOf(0.10f, 0.14f, 0.16f),
            gloveRgb = floatArrayOf(0.12f, 0.82f, 0.52f),
            defaultHeadgear = HeadgearStyle.NVG_VISOR,
            defaultHairStyle = HairStyle.NINJA_SPIKE,
            defaultOutfitStyle = OutfitStyle.SHINOBI_CLOAK,
            defaultBackpackStyle = BackpackStyle.KATANA_SCABBARD,
            defaultAccessory = AccessoryStyle.CAPE_SCARF,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.NINJA_STANCE
        ),
        // 17. Dragon Warrior
        OperatorDef(
            id = "op_dragon_warrior",
            name = "Dragon Warrior",
            role = "Mythic Champion",
            rarity = CharacterRarity.LEGENDARY,
            description = "Fearless crimson-gold warlord wearing sculpted dragon scales and warrior top-knot.",
            traitName = "Dragon Scale",
            traitDesc = "Mythic armor grants +28 starting protection and +3% speed.",
            armorBonus = 28,
            speedMult = 1.03f,
            bodyScaleX = 1.09f,
            bodyScaleY = 1.05f,
            skinToneRgb = floatArrayOf(0.82f, 0.60f, 0.44f),
            hairRgb = floatArrayOf(0.10f, 0.08f, 0.08f),
            eyeColorRgb = floatArrayOf(1.0f, 0.62f, 0.10f),
            primaryColorRgb = floatArrayOf(0.66f, 0.14f, 0.12f),
            pantsRgb = floatArrayOf(0.22f, 0.12f, 0.10f),
            gloveRgb = floatArrayOf(0.86f, 0.66f, 0.16f),
            defaultHeadgear = HeadgearStyle.NONE,
            defaultHairStyle = HairStyle.SAMURAI_TOP_KNOT,
            defaultOutfitStyle = OutfitStyle.ROYAL_SAMURAI_ARMOR,
            defaultBackpackStyle = BackpackStyle.KATANA_SCABBARD,
            defaultAccessory = AccessoryStyle.HALO_EMBLEM,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.ROYAL_BOW
        ),
        // 18. Elite Commander
        OperatorDef(
            id = "op_elite_commander",
            name = "Elite Commander",
            role = "Strike Leader",
            rarity = CharacterRarity.RARE,
            description = "Decorated field general in navy tactical uniform, gold shoulder tabs, and comms pack.",
            traitName = "Command Aura",
            traitDesc = "Starts every match with +18 tactical armor.",
            armorBonus = 18,
            speedMult = 1.01f,
            bodyScaleX = 1.04f,
            bodyScaleY = 1.02f,
            skinToneRgb = floatArrayOf(0.74f, 0.52f, 0.38f),
            hairRgb = floatArrayOf(0.28f, 0.24f, 0.22f),
            eyeColorRgb = floatArrayOf(0.22f, 0.38f, 0.56f),
            primaryColorRgb = floatArrayOf(0.14f, 0.22f, 0.38f),
            pantsRgb = floatArrayOf(0.12f, 0.16f, 0.26f),
            gloveRgb = floatArrayOf(0.18f, 0.20f, 0.24f),
            defaultHeadgear = HeadgearStyle.SPEC_OPS_BERET,
            defaultHairStyle = HairStyle.TACTICAL_CROP,
            defaultOutfitStyle = OutfitStyle.TACTICAL_JACKET,
            defaultBackpackStyle = BackpackStyle.COMBAT_PACK,
            defaultAccessory = AccessoryStyle.SHOULDER_RADIO,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.FIST_PUMP
        ),
        // 19. Night Stalker
        OperatorDef(
            id = "op_night_stalker",
            name = "Night Stalker",
            role = "Abyssal Hunter",
            rarity = CharacterRarity.LEGENDARY,
            description = "Shadow-violet apex hunter armed with quad-optic NVGs, dark cloak, and stealth thrusters.",
            traitName = "Midnight Veil",
            traitDesc = "+20 armor and +6% movement velocity.",
            armorBonus = 20,
            speedMult = 1.06f,
            bodyScaleX = 1.0f,
            bodyScaleY = 1.02f,
            skinToneRgb = floatArrayOf(0.76f, 0.58f, 0.50f),
            hairRgb = floatArrayOf(0.42f, 0.16f, 0.68f),
            eyeColorRgb = floatArrayOf(0.78f, 0.32f, 0.98f),
            primaryColorRgb = floatArrayOf(0.15f, 0.10f, 0.24f),
            pantsRgb = floatArrayOf(0.10f, 0.09f, 0.16f),
            gloveRgb = floatArrayOf(0.56f, 0.22f, 0.84f),
            defaultHeadgear = HeadgearStyle.NVG_VISOR,
            defaultHairStyle = HairStyle.CYBER_UNDERCUT,
            defaultOutfitStyle = OutfitStyle.SHINOBI_CLOAK,
            defaultBackpackStyle = BackpackStyle.JET_THRUSTER,
            defaultAccessory = AccessoryStyle.CAPE_SCARF,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.NINJA_STANCE
        ),
        // 20. MORSALIN Legend
        OperatorDef(
            id = "op_morsalin_legend",
            name = "MORSALIN Legend",
            role = "Supreme Champion",
            rarity = CharacterRarity.LEGENDARY,
            description = "The flagship undefeated icon of Morsalin Island in solar-gold exo armor and legend crest.",
            traitName = "Legend Supremacy",
            traitDesc = "Ultimate +30 armor & +6% sprint speed.",
            armorBonus = 30,
            speedMult = 1.06f,
            bodyScaleX = 1.06f,
            bodyScaleY = 1.04f,
            skinToneRgb = floatArrayOf(0.82f, 0.60f, 0.44f),
            hairRgb = floatArrayOf(0.96f, 0.76f, 0.22f),
            eyeColorRgb = floatArrayOf(1.0f, 0.80f, 0.18f),
            primaryColorRgb = floatArrayOf(0.88f, 0.60f, 0.10f),
            pantsRgb = floatArrayOf(0.14f, 0.15f, 0.19f),
            gloveRgb = floatArrayOf(0.95f, 0.72f, 0.16f),
            defaultHeadgear = HeadgearStyle.NONE,
            defaultHairStyle = HairStyle.NINJA_SPIKE,
            defaultOutfitStyle = OutfitStyle.CYBER_EXOSUIT,
            defaultBackpackStyle = BackpackStyle.JET_THRUSTER,
            defaultAccessory = AccessoryStyle.HALO_EMBLEM,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.LEGEND_SPIN
        ),
        // 21. Crimson Valkyrie
        OperatorDef(
            id = "op_crimson_valkyrie",
            name = "Crimson Valkyrie",
            role = "Wing Commander",
            rarity = CharacterRarity.EPIC,
            description = "Aerial assault specialist in crimson flight jacket, flowing hair, and billowing scarlet scarf.",
            traitName = "Skyline Surge",
            traitDesc = "Starts with +20 armor and +5% sprint agility.",
            armorBonus = 20,
            speedMult = 1.05f,
            bodyScaleX = 0.94f,
            bodyScaleY = 0.99f,
            skinToneRgb = floatArrayOf(0.88f, 0.70f, 0.58f),
            hairRgb = floatArrayOf(0.62f, 0.14f, 0.16f),
            eyeColorRgb = floatArrayOf(0.18f, 0.68f, 0.44f),
            primaryColorRgb = floatArrayOf(0.58f, 0.12f, 0.16f),
            pantsRgb = floatArrayOf(0.14f, 0.14f, 0.18f),
            gloveRgb = floatArrayOf(0.24f, 0.12f, 0.14f),
            defaultHeadgear = HeadgearStyle.NONE,
            defaultHairStyle = HairStyle.LONG_FLOW,
            defaultOutfitStyle = OutfitStyle.TACTICAL_JACKET,
            defaultBackpackStyle = BackpackStyle.COMBAT_PACK,
            defaultAccessory = AccessoryStyle.CAPE_SCARF,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.LEGEND_SPIN
        ),
        // 22. Apex Falcon
        OperatorDef(
            id = "op_apex_falcon",
            name = "Apex Falcon",
            role = "Field Spotter",
            rarity = CharacterRarity.COMMON,
            description = "Veteran island forward observer with amber fade cut, olive rig, and squad comms mic.",
            traitName = "Eagle Eye",
            traitDesc = "+12 armor and steady ballistic handling.",
            armorBonus = 12,
            speedMult = 1.02f,
            bodyScaleX = 1.01f,
            bodyScaleY = 1.01f,
            skinToneRgb = floatArrayOf(0.76f, 0.56f, 0.42f),
            hairRgb = floatArrayOf(0.72f, 0.52f, 0.18f),
            eyeColorRgb = floatArrayOf(0.26f, 0.46f, 0.64f),
            primaryColorRgb = floatArrayOf(0.24f, 0.30f, 0.22f),
            pantsRgb = floatArrayOf(0.18f, 0.20f, 0.16f),
            gloveRgb = floatArrayOf(0.22f, 0.20f, 0.16f),
            defaultHeadgear = HeadgearStyle.SPEC_OPS_BERET,
            defaultHairStyle = HairStyle.TACTICAL_CROP,
            defaultOutfitStyle = OutfitStyle.TACTICAL_JACKET,
            defaultBackpackStyle = BackpackStyle.COMBAT_PACK,
            defaultAccessory = AccessoryStyle.SHOULDER_RADIO,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.FIST_PUMP
        ),
        // 23. Void Ronin
        OperatorDef(
            id = "op_void_ronin",
            name = "Void Ronin",
            role = "Phantom Duelist",
            rarity = CharacterRarity.LEGENDARY,
            description = "Silent dual-blade ronin shrouded in obsidian cloak, violet mask, and silver top-knot.",
            traitName = "Void Step",
            traitDesc = "+22 armor and +6% flank movement speed.",
            armorBonus = 22,
            speedMult = 1.06f,
            bodyScaleX = 0.98f,
            bodyScaleY = 1.03f,
            skinToneRgb = floatArrayOf(0.84f, 0.72f, 0.66f),
            hairRgb = floatArrayOf(0.84f, 0.88f, 0.94f),
            eyeColorRgb = floatArrayOf(0.76f, 0.32f, 0.98f),
            primaryColorRgb = floatArrayOf(0.14f, 0.11f, 0.22f),
            pantsRgb = floatArrayOf(0.09f, 0.09f, 0.14f),
            gloveRgb = floatArrayOf(0.32f, 0.18f, 0.48f),
            defaultHeadgear = HeadgearStyle.PHANTOM_MASK,
            defaultHairStyle = HairStyle.SAMURAI_TOP_KNOT,
            defaultOutfitStyle = OutfitStyle.SHINOBI_CLOAK,
            defaultBackpackStyle = BackpackStyle.KATANA_SCABBARD,
            defaultAccessory = AccessoryStyle.CAPE_SCARF,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.NINJA_STANCE
        ),
        // 24. Solar Warden
        OperatorDef(
            id = "op_solar_warden",
            name = "Solar Warden",
            role = "Shield Paladin",
            rarity = CharacterRarity.EPIC,
            description = "Heavy bastion guardian clad in bronze-gold chestplate with glowing crest and mohawk.",
            traitName = "Solar Aegis",
            traitDesc = "Reinforced plate grants +28 starting armor.",
            armorBonus = 28,
            speedMult = 0.99f,
            bodyScaleX = 1.08f,
            bodyScaleY = 1.04f,
            skinToneRgb = floatArrayOf(0.56f, 0.36f, 0.24f),
            hairRgb = floatArrayOf(0.94f, 0.72f, 0.18f),
            eyeColorRgb = floatArrayOf(0.98f, 0.66f, 0.12f),
            primaryColorRgb = floatArrayOf(0.78f, 0.54f, 0.14f),
            pantsRgb = floatArrayOf(0.20f, 0.16f, 0.12f),
            gloveRgb = floatArrayOf(0.84f, 0.62f, 0.18f),
            defaultHeadgear = HeadgearStyle.NONE,
            defaultHairStyle = HairStyle.MOHAWK_CREST,
            defaultOutfitStyle = OutfitStyle.ROYAL_SAMURAI_ARMOR,
            defaultBackpackStyle = BackpackStyle.JET_THRUSTER,
            defaultAccessory = AccessoryStyle.HALO_EMBLEM,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.CYBER_FLEX
        ),
        // 25. Venom Medic
        OperatorDef(
            id = "op_venom_medic",
            name = "Venom Medic",
            role = "Combat Surgeon",
            rarity = CharacterRarity.RARE,
            description = "Frontline bio-tactical responder equipped with emerald armor, NVG optics, and field trauma kit.",
            traitName = "Triage Boost",
            traitDesc = "+16 armor and +3% sprint speed for rapid rescues.",
            armorBonus = 16,
            speedMult = 1.03f,
            bodyScaleX = 0.96f,
            bodyScaleY = 1.0f,
            skinToneRgb = floatArrayOf(0.80f, 0.62f, 0.48f),
            hairRgb = floatArrayOf(0.12f, 0.78f, 0.62f),
            eyeColorRgb = floatArrayOf(0.18f, 0.88f, 0.56f),
            primaryColorRgb = floatArrayOf(0.12f, 0.36f, 0.28f),
            pantsRgb = floatArrayOf(0.12f, 0.18f, 0.16f),
            gloveRgb = floatArrayOf(0.14f, 0.54f, 0.40f),
            defaultHeadgear = HeadgearStyle.NVG_VISOR,
            defaultHairStyle = HairStyle.CYBER_UNDERCUT,
            defaultOutfitStyle = OutfitStyle.TACTICAL_JACKET,
            defaultBackpackStyle = BackpackStyle.COMBAT_PACK,
            defaultAccessory = AccessoryStyle.SHOULDER_RADIO,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.FIST_PUMP
        ),
        // 26. Iron Marauder
        OperatorDef(
            id = "op_iron_marauder",
            name = "Iron Marauder",
            role = "Heavy Breacher",
            rarity = CharacterRarity.RARE,
            description = "Broad-shouldered shock trooper wearing steel-grey exosuit plates and tactical helmet.",
            traitName = "Juggernaut Plate",
            traitDesc = "Heavy armor weave provides +26 starting protection.",
            armorBonus = 26,
            speedMult = 0.98f,
            bodyScaleX = 1.12f,
            bodyScaleY = 1.04f,
            skinToneRgb = floatArrayOf(0.72f, 0.52f, 0.38f),
            hairRgb = floatArrayOf(0.12f, 0.11f, 0.10f),
            eyeColorRgb = floatArrayOf(0.32f, 0.40f, 0.48f),
            primaryColorRgb = floatArrayOf(0.28f, 0.31f, 0.36f),
            pantsRgb = floatArrayOf(0.16f, 0.18f, 0.22f),
            gloveRgb = floatArrayOf(0.24f, 0.26f, 0.30f),
            defaultHeadgear = HeadgearStyle.TACTICAL_HELMET,
            defaultHairStyle = HairStyle.TACTICAL_CROP,
            defaultOutfitStyle = OutfitStyle.CYBER_EXOSUIT,
            defaultBackpackStyle = BackpackStyle.COMBAT_PACK,
            defaultAccessory = AccessoryStyle.KNEE_BLADE,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.FIST_PUMP
        ),
        // 27. Sand Mirage
        OperatorDef(
            id = "op_sand_mirage",
            name = "Sand Mirage",
            role = "Dune Pathfinder",
            rarity = CharacterRarity.COMMON,
            description = "Agile desert scout wrapped in flowing sand-tan mantle, stealth hood, and recon pack.",
            traitName = "Dune Stride",
            traitDesc = "+12 armor and +4% desert traversal speed.",
            armorBonus = 12,
            speedMult = 1.04f,
            bodyScaleX = 0.96f,
            bodyScaleY = 1.0f,
            skinToneRgb = floatArrayOf(0.76f, 0.54f, 0.38f),
            hairRgb = floatArrayOf(0.10f, 0.09f, 0.08f),
            eyeColorRgb = floatArrayOf(0.84f, 0.58f, 0.22f),
            primaryColorRgb = floatArrayOf(0.62f, 0.50f, 0.34f),
            pantsRgb = floatArrayOf(0.30f, 0.24f, 0.18f),
            gloveRgb = floatArrayOf(0.34f, 0.26f, 0.18f),
            defaultHeadgear = HeadgearStyle.SHADOW_HOOD,
            defaultHairStyle = HairStyle.LONG_FLOW,
            defaultOutfitStyle = OutfitStyle.DESERT_PONCHO,
            defaultBackpackStyle = BackpackStyle.SNIPER_GHILLIE_PACK,
            defaultAccessory = AccessoryStyle.CAPE_SCARF,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.NINJA_STANCE
        ),
        // 28. Frost Sentinel
        OperatorDef(
            id = "op_frost_sentinel",
            name = "Frost Sentinel",
            role = "Cryo Defender",
            rarity = CharacterRarity.RARE,
            description = "Glacier-white exosuit specialist with frost-silver spikes and high-altitude cryo thrusters.",
            traitName = "Glacier Core",
            traitDesc = "Starts with +20 cryo-insulated armor.",
            armorBonus = 20,
            speedMult = 1.02f,
            bodyScaleX = 1.02f,
            bodyScaleY = 1.02f,
            skinToneRgb = floatArrayOf(0.90f, 0.76f, 0.68f),
            hairRgb = floatArrayOf(0.86f, 0.92f, 0.98f),
            eyeColorRgb = floatArrayOf(0.28f, 0.82f, 1.0f),
            primaryColorRgb = floatArrayOf(0.72f, 0.84f, 0.94f),
            pantsRgb = floatArrayOf(0.20f, 0.28f, 0.38f),
            gloveRgb = floatArrayOf(0.24f, 0.68f, 0.92f),
            defaultHeadgear = HeadgearStyle.NONE,
            defaultHairStyle = HairStyle.NINJA_SPIKE,
            defaultOutfitStyle = OutfitStyle.CYBER_EXOSUIT,
            defaultBackpackStyle = BackpackStyle.JET_THRUSTER,
            defaultAccessory = AccessoryStyle.SHOULDER_RADIO,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.CYBER_FLEX
        ),
        // 29. Plasma Striker
        OperatorDef(
            id = "op_plasma_striker",
            name = "Plasma Striker",
            role = "Volt Vanguard",
            rarity = CharacterRarity.EPIC,
            description = "High-voltage shock operative in cobalt-neon exosuit, glowing visor, and cyber crest.",
            traitName = "Arc Surge",
            traitDesc = "+22 armor and +5% sprint velocity.",
            armorBonus = 22,
            speedMult = 1.05f,
            bodyScaleX = 1.03f,
            bodyScaleY = 1.02f,
            skinToneRgb = floatArrayOf(0.46f, 0.30f, 0.22f),
            hairRgb = floatArrayOf(0.08f, 0.86f, 0.98f),
            eyeColorRgb = floatArrayOf(0.10f, 0.92f, 1.0f),
            primaryColorRgb = floatArrayOf(0.10f, 0.28f, 0.64f),
            pantsRgb = floatArrayOf(0.08f, 0.12f, 0.24f),
            gloveRgb = floatArrayOf(0.08f, 0.78f, 0.96f),
            defaultHeadgear = HeadgearStyle.PHANTOM_MASK,
            defaultHairStyle = HairStyle.CYBER_UNDERCUT,
            defaultOutfitStyle = OutfitStyle.CYBER_EXOSUIT,
            defaultBackpackStyle = BackpackStyle.JET_THRUSTER,
            defaultAccessory = AccessoryStyle.HALO_EMBLEM,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.CYBER_FLEX
        ),
        // 30. Jade Monarch
        OperatorDef(
            id = "op_jade_monarch",
            name = "Jade Monarch",
            role = "Imperial Strategist",
            rarity = CharacterRarity.LEGENDARY,
            description = "Regal emerald-and-gold armored sovereign crowned with kabuto crest, twin katanas, and royal scarf.",
            traitName = "Imperial Mandate",
            traitDesc = "Supreme +30 armor & +5% battlefield agility.",
            armorBonus = 30,
            speedMult = 1.05f,
            bodyScaleX = 1.04f,
            bodyScaleY = 1.03f,
            skinToneRgb = floatArrayOf(0.86f, 0.68f, 0.54f),
            hairRgb = floatArrayOf(0.08f, 0.09f, 0.11f),
            eyeColorRgb = floatArrayOf(0.18f, 0.86f, 0.52f),
            primaryColorRgb = floatArrayOf(0.10f, 0.46f, 0.32f),
            pantsRgb = floatArrayOf(0.10f, 0.18f, 0.15f),
            gloveRgb = floatArrayOf(0.88f, 0.68f, 0.18f),
            defaultHeadgear = HeadgearStyle.SAMURAI_CREST,
            defaultHairStyle = HairStyle.SAMURAI_TOP_KNOT,
            defaultOutfitStyle = OutfitStyle.ROYAL_SAMURAI_ARMOR,
            defaultBackpackStyle = BackpackStyle.KATANA_SCABBARD,
            defaultAccessory = AccessoryStyle.CAPE_SCARF,
            defaultSkin = OperatorSkin.DEFAULT_SIGNATURE,
            victoryDance = VictoryDanceStyle.ROYAL_BOW
        )
    )

    val weapons = listOf(
        WeaponDef(
            id = "ar_m4x",
            name = "Morsalin M4X",
            category = WeaponCategory.ASSAULT_RIFLE,
            damage = 28,
            fireIntervalSec = 0.115f,
            magSize = 30,
            reloadTimeSec = 1.7f,
            range = 115f,
            hipSpreadDeg = 3.2f,
            adsSpreadDeg = 0.9f,
            adsFov = 42f,
            recoilKick = 0.9f,
            moveSpeedMult = 0.97f,
            isAutomatic = true,
            reserveDefault = 120
        ),
        WeaponDef(
            id = "ar_valkyrie",
            name = "Valkyrie AK-7",
            category = WeaponCategory.ASSAULT_RIFLE,
            damage = 35,
            fireIntervalSec = 0.135f,
            magSize = 28,
            reloadTimeSec = 1.9f,
            range = 110f,
            hipSpreadDeg = 3.8f,
            adsSpreadDeg = 1.2f,
            adsFov = 42f,
            recoilKick = 1.2f,
            moveSpeedMult = 0.95f,
            isAutomatic = true,
            reserveDefault = 112
        ),
        WeaponDef(
            id = "smg_viper",
            name = "Viper-9 SMG",
            category = WeaponCategory.SMG,
            damage = 20,
            fireIntervalSec = 0.078f,
            magSize = 36,
            reloadTimeSec = 1.4f,
            range = 65f,
            hipSpreadDeg = 2.6f,
            adsSpreadDeg = 1.3f,
            adsFov = 48f,
            recoilKick = 0.65f,
            moveSpeedMult = 1.04f,
            isAutomatic = true,
            reserveDefault = 144
        ),
        WeaponDef(
            id = "smg_vectorx",
            name = "Vector-X",
            category = WeaponCategory.SMG,
            damage = 18,
            fireIntervalSec = 0.065f,
            magSize = 32,
            reloadTimeSec = 1.3f,
            range = 58f,
            hipSpreadDeg = 2.9f,
            adsSpreadDeg = 1.4f,
            adsFov = 48f,
            recoilKick = 0.7f,
            moveSpeedMult = 1.05f,
            isAutomatic = true,
            reserveDefault = 128
        ),
        WeaponDef(
            id = "sg_striker",
            name = "Striker-12",
            category = WeaponCategory.SHOTGUN,
            damage = 16,
            fireIntervalSec = 0.65f,
            magSize = 6,
            reloadTimeSec = 2.1f,
            range = 28f,
            hipSpreadDeg = 6.5f,
            adsSpreadDeg = 4.2f,
            pellets = 7,
            adsFov = 50f,
            recoilKick = 1.8f,
            moveSpeedMult = 0.98f,
            isAutomatic = false,
            reserveDefault = 30
        ),
        WeaponDef(
            id = "sr_falcon",
            name = "Falcon .50",
            category = WeaponCategory.SNIPER,
            damage = 88,
            fireIntervalSec = 1.05f,
            magSize = 5,
            reloadTimeSec = 2.4f,
            range = 210f,
            hipSpreadDeg = 5.5f,
            adsSpreadDeg = 0.12f,
            adsFov = 20f,
            recoilKick = 2.2f,
            moveSpeedMult = 0.92f,
            isAutomatic = false,
            reserveDefault = 25
        ),
        WeaponDef(
            id = "pistol_sidewinder",
            name = "Sidewinder 9",
            category = WeaponCategory.PISTOL,
            damage = 22,
            fireIntervalSec = 0.22f,
            magSize = 15,
            reloadTimeSec = 1.15f,
            range = 52f,
            hipSpreadDeg = 2.4f,
            adsSpreadDeg = 1.0f,
            adsFov = 50f,
            recoilKick = 0.55f,
            moveSpeedMult = 1.06f,
            isAutomatic = false,
            reserveDefault = 60
        ),
        WeaponDef(
            id = "grenade_mfrag",
            name = "M-Frag Grenade",
            category = WeaponCategory.GRENADE,
            damage = 115,
            fireIntervalSec = 1.0f,
            magSize = 3,
            reloadTimeSec = 0.5f,
            range = 35f,
            hipSpreadDeg = 0f,
            adsSpreadDeg = 0f,
            adsFov = 55f,
            recoilKick = 0f,
            moveSpeedMult = 1.04f,
            isAutomatic = false,
            reserveDefault = 3
        )
    )

    val weaponsById: Map<String, WeaponDef> = weapons.associateBy { it.id }

    val primaryLootPool: List<WeaponDef> = weapons.filter {
        it.category != WeaponCategory.PISTOL && it.category != WeaponCategory.GRENADE
    }

    val maps = listOf(
        BattleMapConfig(
            id = BattleMapId.EMERALD_ATOLL,
            name = "Emerald Atoll",
            subtitle = "Tropical beaches, central river & jungle compounds",
            previewRes = R.drawable.img_map_atoll_1797079394171,
            waterLevel = 1.2f,
            skyTop = floatArrayOf(0.16f, 0.44f, 0.80f),
            skyHorizon = floatArrayOf(0.68f, 0.84f, 0.94f),
            fogColor = floatArrayOf(0.62f, 0.80f, 0.90f),
            sunDir = floatArrayOf(0.55f, 0.72f, 0.42f),
            grassLow = floatArrayOf(0.19f, 0.48f, 0.22f),
            grassHigh = floatArrayOf(0.28f, 0.58f, 0.25f),
            sandColor = floatArrayOf(0.82f, 0.76f, 0.56f),
            rockColor = floatArrayOf(0.42f, 0.44f, 0.46f),
            waterColor = floatArrayOf(0.08f, 0.52f, 0.68f),
            treeFoliageColor = floatArrayOf(0.12f, 0.42f, 0.18f),
            pois = listOf(
                MapPoi("Port Aurora", -96f, -64f),
                MapPoi("Citadel Core", 4f, -6f),
                MapPoi("Military Airbase", 92f, 82f),
                MapPoi("Emerald Ridge", 82f, -84f),
                MapPoi("Delta Crossing", -78f, 78f)
            )
        ),
        BattleMapConfig(
            id = BattleMapId.CRIMSON_CANYON,
            name = "Crimson Canyon",
            subtitle = "Red sandstone cliffs, oasis river & military fort",
            previewRes = R.drawable.img_map_canyon_1797079392257,
            waterLevel = 0.6f,
            skyTop = floatArrayOf(0.32f, 0.42f, 0.68f),
            skyHorizon = floatArrayOf(0.94f, 0.68f, 0.44f),
            fogColor = floatArrayOf(0.88f, 0.66f, 0.46f),
            sunDir = floatArrayOf(0.68f, 0.56f, -0.46f),
            grassLow = floatArrayOf(0.76f, 0.46f, 0.26f),
            grassHigh = floatArrayOf(0.66f, 0.34f, 0.22f),
            sandColor = floatArrayOf(0.86f, 0.66f, 0.42f),
            rockColor = floatArrayOf(0.56f, 0.25f, 0.18f),
            waterColor = floatArrayOf(0.14f, 0.46f, 0.52f),
            treeFoliageColor = floatArrayOf(0.35f, 0.46f, 0.20f),
            pois = listOf(
                MapPoi("Sunstone Fort", 0f, 0f),
                MapPoi("Red Mesa", -96f, -78f),
                MapPoi("Canyon Airbase", 90f, 76f),
                MapPoi("Dry Depot", -72f, 90f),
                MapPoi("Scorpion Outpost", 88f, -86f)
            )
        ),
        BattleMapConfig(
            id = BattleMapId.FROSTBITE_PEAKS,
            name = "Frostbite Peaks",
            subtitle = "Snowy alpine spires, frozen lake & arctic airbase",
            previewRes = R.drawable.img_map_frost_1797079393236,
            waterLevel = 1.0f,
            skyTop = floatArrayOf(0.10f, 0.22f, 0.44f),
            skyHorizon = floatArrayOf(0.64f, 0.78f, 0.90f),
            fogColor = floatArrayOf(0.68f, 0.80f, 0.90f),
            sunDir = floatArrayOf(-0.48f, 0.62f, 0.62f),
            grassLow = floatArrayOf(0.78f, 0.85f, 0.92f),
            grassHigh = floatArrayOf(0.90f, 0.94f, 0.98f),
            sandColor = floatArrayOf(0.56f, 0.64f, 0.72f),
            rockColor = floatArrayOf(0.32f, 0.37f, 0.45f),
            waterColor = floatArrayOf(0.28f, 0.64f, 0.82f),
            treeFoliageColor = floatArrayOf(0.14f, 0.32f, 0.28f),
            pois = listOf(
                MapPoi("Polar Lab", 0f, 6f),
                MapPoi("Glacier Bay", -88f, 74f),
                MapPoi("Frost Airbase", 90f, 74f),
                MapPoi("Nordic Spire", -82f, -88f),
                MapPoi("Icefall Relay", 84f, -82f)
            )
        )
    )

    fun getMap(id: BattleMapId): BattleMapConfig = maps.first { it.id == id }

    fun resolveLighting(map: BattleMapConfig, timeOfDay: TimeOfDay): ResolvedLighting {
        return when (timeOfDay) {
            TimeOfDay.DAY -> ResolvedLighting(
                skyTop = map.skyTop,
                skyHorizon = map.skyHorizon,
                fogColor = map.fogColor,
                sunDir = map.sunDir,
                sunColor = floatArrayOf(1.12f, 1.02f, 0.90f),
                waterTint = map.waterColor
            )
            TimeOfDay.SUNSET -> ResolvedLighting(
                skyTop = floatArrayOf(0.18f, 0.16f, 0.38f),
                skyHorizon = floatArrayOf(0.98f, 0.48f, 0.24f),
                fogColor = floatArrayOf(0.84f, 0.46f, 0.30f),
                sunDir = floatArrayOf(0.76f, 0.24f, 0.60f),
                sunColor = floatArrayOf(1.24f, 0.72f, 0.40f),
                waterTint = floatArrayOf(
                    (map.waterColor[0] * 0.7f + 0.16f).coerceIn(0f, 1f),
                    (map.waterColor[1] * 0.72f + 0.06f).coerceIn(0f, 1f),
                    (map.waterColor[2] * 0.65f + 0.04f).coerceIn(0f, 1f)
                )
            )
        }
    }

    fun getOperator(id: String): OperatorDef = operators.firstOrNull { it.id == id } ?: operators.first()

    fun isOperatorUnlocked(op: OperatorDef, profile: PlayerProfile): Boolean =
        op.rarity == CharacterRarity.COMMON || profile.unlockedOperatorIds.contains(op.id)

    fun resolvePlayerAppearance(profile: PlayerProfile, operatorId: String = profile.selectedOperatorId): CharacterAppearance {
        val op = getOperator(operatorId)
        val hairCol = CustomizationPalettes.hairColors.getOrNull(profile.selectedHairColorIndex)?.rgb ?: op.hairRgb
        val jacketCol = CustomizationPalettes.garmentColors.getOrNull(profile.selectedJacketColorIndex)?.rgb ?: op.primaryColorRgb
        val pantsCol = CustomizationPalettes.garmentColors.getOrNull(profile.selectedPantsColorIndex)?.rgb ?: op.pantsRgb
        val gloveCol = CustomizationPalettes.garmentColors.getOrNull(profile.selectedGloveColorIndex)?.rgb ?: op.gloveRgb
        return CharacterAppearance(
            operator = op,
            skin = profile.selectedOperatorSkin,
            headgear = profile.selectedHeadgear,
            hairStyle = profile.selectedHairStyle,
            hairColorRgb = hairCol,
            outfitStyle = profile.selectedOutfitStyle,
            jacketColorRgb = jacketCol,
            pantsColorRgb = pantsCol,
            gloveColorRgb = gloveCol,
            backpackStyle = profile.selectedBackpackStyle,
            accessory = profile.selectedAccessory
        )
    }

    fun defaultAppearanceFor(op: OperatorDef): CharacterAppearance = CharacterAppearance(operator = op)

    val botNames = listOf(
        "ApexVortex", "ShadowKite", "NovaPulse", "BlazeStrike", "EchoHawk",
        "RogueTitan", "CipherWolf", "IronSpectre", "ViperFang", "FrostByte",
        "ZeroGravity", "PulseRider", "StormWeaver", "SableArrow", "Kestrel7",
        "CobaltRex", "Emberlyn", "DriftKing", "GhostMantis", "OrionBlade",
        "RazorCrest", "SolarisX", "Nightwatch", "ValiantFox", "Valkyrie99",
        "DeltaEcho", "CragWalker", "DuneRunner", "TundraLynx", "MirageOne",
        "SteelTalon", "ObsidianJ", "RiftSeeker", "BlitzFang", "ThunderClap",
        "CanyonCrow", "AtlasPrime", "Horizon77", "VortexNine", "SierraWolf",
        "AegisGuard", "SniperWraith", "PhoenixAsh", "TempestX", "Kodiak21",
        "LynxStrike", "MercenaryZ", "CrimsonJay", "HeliosUnit", "NomadSix"
    )

    val pets = listOf(
        PetDef(
            id = "pet_robo_shiba",
            name = "K9-Volt",
            species = PetSpecies.ROBO_SHIBA,
            rarity = CharacterRarity.COMMON,
            abilityName = "Supply Nose",
            abilityDesc = "Highlights nearby medkits and armor boxes in the tactical zone.",
            primaryRgb = floatArrayOf(0.86f, 0.56f, 0.16f),
            accentRgb = floatArrayOf(0.10f, 0.88f, 0.98f),
            unlockCost = 0,
            previewHex = 0xFFF59E0B
        ),
        PetDef(
            id = "pet_scout_falcon",
            name = "Aero Falcon",
            species = PetSpecies.SCOUT_FALCON,
            rarity = CharacterRarity.RARE,
            abilityName = "Sky Recon",
            abilityDesc = "Hovers beside your shoulder and spots enemy movement on drop.",
            primaryRgb = floatArrayOf(0.22f, 0.28f, 0.36f),
            accentRgb = floatArrayOf(0.20f, 0.84f, 1.0f),
            unlockCost = 250,
            previewHex = 0xFF38BDF8
        ),
        PetDef(
            id = "pet_aqua_otter",
            name = "Otter Ops",
            species = PetSpecies.AQUA_OTTER,
            rarity = CharacterRarity.EPIC,
            abilityName = "Field Medic",
            abilityDesc = "Tactical river companion outfitted with emergency armor packs.",
            primaryRgb = floatArrayOf(0.28f, 0.46f, 0.58f),
            accentRgb = floatArrayOf(0.18f, 0.92f, 0.58f),
            unlockCost = 450,
            previewHex = 0xFFA855F7
        ),
        PetDef(
            id = "pet_pyro_drake",
            name = "Ignis Drake",
            species = PetSpecies.PYRO_DRAKE,
            rarity = CharacterRarity.LEGENDARY,
            abilityName = "Apex Flame",
            abilityDesc = "Mythic winged drake radiating molten gold energy beside champions.",
            primaryRgb = floatArrayOf(0.76f, 0.18f, 0.12f),
            accentRgb = floatArrayOf(1.0f, 0.78f, 0.14f),
            unlockCost = 750,
            previewHex = 0xFFFFB300
        )
    )

    fun getPet(id: String?): PetDef? = pets.firstOrNull { it.id == id }

    fun isPetUnlocked(pet: PetDef, profile: PlayerProfile): Boolean =
        pet.unlockCost == 0 || profile.unlockedPetIds.contains(pet.id)

    val missions = listOf(
        MissionDef(
            id = "mission_first_drop",
            title = "Island Deployment",
            description = "Complete 1 Battle Royale or Practice match.",
            targetValue = 1,
            rewardCoins = 250,
            metric = MissionMetric.MATCHES_PLAYED
        ),
        MissionDef(
            id = "mission_sharpshooter",
            title = "Frontline Elimination",
            description = "Score 5 total enemy eliminations.",
            targetValue = 5,
            rewardCoins = 400,
            metric = MissionMetric.TOTAL_KILLS
        ),
        MissionDef(
            id = "mission_heavy_fire",
            title = "Heavy Firepower",
            description = "Deal 1,000 total damage across matches.",
            targetValue = 1000,
            rewardCoins = 450,
            metric = MissionMetric.TOTAL_DAMAGE
        ),
        MissionDef(
            id = "mission_booyah",
            title = "Island Champion",
            description = "Win 1 Battle Royale match as the last survivor.",
            targetValue = 1,
            rewardCoins = 800,
            metric = MissionMetric.TOTAL_WINS
        )
    )

    val events = listOf(
        EventDef(
            id = "event_hangar_launch",
            title = "Hangar Zero Drop Festival",
            subtitle = "Play 1 match in the new Hangar Season to claim bonus coins.",
            badge = "LIVE EVENT",
            rewardCoins = 500,
            requiredMatches = 1
        ),
        EventDef(
            id = "event_ranked_rush",
            title = "BR Ranked Ascent",
            subtitle = "Complete 3 matches to unlock veteran Battle Coin supply crates.",
            badge = "RANKED BOOST",
            rewardCoins = 750,
            requiredMatches = 3
        )
    )

    val defaultFriends = listOf(
        FriendEntry("fr_1", "ShadowKite_BR", "Heroic • 2980 RP", "In Lobby • Ready for Duo", true),
        FriendEntry("fr_2", "NovaPulse99", "Diamond • 2410 RP", "In Match • Emerald Atoll (18 Alive)", true),
        FriendEntry("fr_3", "ValkyrieX", "Platinum • 1940 RP", "In Lobby • Ready for Squad", true),
        FriendEntry("fr_4", "IronSpectre", "Gold • 1520 RP", "Offline • 2h ago", false)
    )

    val defaultMail = listOf(
        MailMessage(
            id = "mail_welcome_hangar",
            sender = "MORSALIN COMMAND",
            subject = "Hangar Bay Upgrade Bonus",
            body = "Welcome to the new 3D Military Hangar Lobby! Claim your tactical Battle Coin drop to unlock characters and pets.",
            timestamp = "Today",
            rewardCoins = 400
        ),
        MailMessage(
            id = "mail_ranked_season",
            sender = "COMPETITIVE OPS",
            subject = "Season 01 BR Ranked Open",
            body = "BR Ranked queue is now live across Solo, Duo, and Squad. Climb from Bronze to Grandmaster!",
            timestamp = "Today",
            rewardCoins = 300
        ),
        MailMessage(
            id = "mail_pet_care",
            sender = "K9-VOLT DIVISION",
            subject = "Companion Pet Rations",
            body = "Your Robo-Shiba K9-Volt is ready on the central podium. Equip or unlock Aero Falcon and Ignis Drake in the Pet Bay.",
            timestamp = "1d ago",
            rewardCoins = 200
        )
    )
}

