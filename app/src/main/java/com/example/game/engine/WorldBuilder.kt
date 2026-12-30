package com.example.game.engine

import com.example.game.model.ChapterPalette
import com.example.game.model.ChapterWorld
import com.example.game.model.ColorRgba
import com.example.game.model.CrystalTarget
import com.example.game.model.FloatingObelisk
import com.example.game.model.LanternEntity
import com.example.game.model.MovingPlatform
import com.example.game.model.NpcEntity
import com.example.game.model.PortalEntity
import com.example.game.model.SentinelEntity
import com.example.game.model.ShardEntity
import com.example.game.model.Speaker
import com.example.game.model.StylizedTree
import com.example.game.model.Vec3
import com.example.game.model.WorldBox
import com.example.game.model.WorldPillar
import kotlin.math.cos
import kotlin.math.sin

object WorldBuilder {

    fun build(chapter: Int): ChapterWorld = when (chapter) {
        1 -> buildChapter1ShatteredGate()
        2 -> buildChapter2WhisperingSpire()
        3 -> buildChapter3SunkenObservatory()
        else -> buildChapter4SolsticeCore()
    }

    private fun buildChapter1ShatteredGate(): ChapterWorld {
        val sand = ColorRgba(0.68f, 0.50f, 0.36f)
        val stoneDark = ColorRgba(0.28f, 0.25f, 0.33f)
        val gold = ColorRgba(0.96f, 0.72f, 0.26f)
        val cyan = ColorRgba(0.22f, 0.89f, 0.68f)
        val palette = ChapterPalette(
            skyTop = ColorRgba(0.08f, 0.11f, 0.26f),
            skyHorizon = ColorRgba(0.76f, 0.45f, 0.32f),
            fogColor = ColorRgba(0.32f, 0.24f, 0.34f),
            fogDensity = 0.014f,
            groundA = ColorRgba(0.58f, 0.42f, 0.31f),
            groundB = ColorRgba(0.49f, 0.36f, 0.28f),
            sunDir = Vec3(0.45f, 0.65f, -0.60f),
            sunColor = ColorRgba(1.0f, 0.78f, 0.48f),
            ambientColor = ColorRgba(0.38f, 0.34f, 0.48f),
            accentGlow = gold,
            borderColor = ColorRgba(0.35f, 0.27f, 0.26f)
        )
        val boxes = mutableListOf(
            // Sun-dial central altar steps
            WorldBox(0f, 0.25f, 0f, 5.4f, 0.5f, 5.4f, stoneDark, solid = false, walkableTop = true),
            WorldBox(0f, 0.6f, 0f, 3.0f, 0.3f, 3.0f, gold, solid = false, walkableTop = true),
            // Broken courtyard walls framing sightlines
            WorldBox(-10f, 1.3f, -5f, 1.6f, 2.6f, 9f, sand, solid = true),
            WorldBox(10f, 1.2f, -5f, 1.6f, 2.4f, 9f, sand, solid = true),
            WorldBox(-12f, 0.9f, 11f, 6.5f, 1.8f, 1.6f, stoneDark, solid = true),
            WorldBox(12f, 0.9f, 11f, 6.5f, 1.8f, 1.6f, stoneDark, solid = true),
            // Stepped ruin arch at north side
            WorldBox(-5.2f, 3.6f, -13f, 1.5f, 7.2f, 1.5f, stoneDark, solid = true),
            WorldBox(5.2f, 3.6f, -13f, 1.5f, 7.2f, 1.5f, stoneDark, solid = true),
            WorldBox(0f, 7.4f, -13f, 12.2f, 1.1f, 1.8f, sand, solid = false),
            // Low decorative benches
            WorldBox(-6f, 0.45f, 4f, 2.8f, 0.9f, 0.9f, stoneDark, solid = true, walkableTop = true),
            WorldBox(6f, 0.45f, 4f, 2.8f, 0.9f, 0.9f, stoneDark, solid = true, walkableTop = true)
        )
        val pillars = mutableListOf(
            WorldPillar(-7f, 0f, -2f, 0.72f, 5.2f, sand, gold),
            WorldPillar(7f, 0f, -2f, 0.72f, 4.4f, sand, gold),
            WorldPillar(-7f, 0f, -9f, 0.72f, 6.1f, stoneDark, gold),
            WorldPillar(7f, 0f, -9f, 0.72f, 5.6f, stoneDark, gold),
            WorldPillar(-15f, 0f, 4f, 0.85f, 4.8f, stoneDark, sand),
            WorldPillar(15f, 0f, 4f, 0.85f, 5.5f, stoneDark, sand)
        )
        val obelisks = mutableListOf(
            FloatingObelisk(-18f, 6.5f, -16f, 1.4f, 0.4f, stoneDark, gold),
            FloatingObelisk(19f, 8.0f, -14f, 1.7f, 1.8f, stoneDark, cyan),
            FloatingObelisk(0f, 12.5f, -23f, 2.1f, 3.1f, stoneDark, gold),
            FloatingObelisk(-22f, 9.0f, 6f, 1.3f, 2.4f, stoneDark, gold),
            FloatingObelisk(22f, 7.5f, 8f, 1.2f, 0.9f, stoneDark, cyan)
        )
        val foliage = ColorRgba(0.18f, 0.36f, 0.31f)
        val trees = mutableListOf(
            StylizedTree(-14f, 0f, -4f, 1.2f, foliage),
            StylizedTree(14.5f, 0f, -6f, 1.15f, foliage),
            StylizedTree(-16f, 0f, 14f, 1.35f, foliage),
            StylizedTree(15f, 0f, 15f, 1.1f, foliage),
            StylizedTree(-10f, 0f, -17f, 1.3f, foliage),
            StylizedTree(10f, 0f, -17f, 1.25f, foliage)
        )
        val shards = mutableListOf(
            ShardEntity("ch1_s1", -13.5f, 1.6f, -1.5f, relicId = "sundial_fragment"),
            ShardEntity("ch1_s2", 13.5f, 1.6f, 0.5f),
            ShardEntity("ch1_s3", 0f, 2.0f, -7.8f)
        )
        val npcs = mutableListOf(
            NpcEntity(
                id = "lyra_ch1",
                name = "Lyra",
                speaker = Speaker.LYRA,
                x = 2.6f, y = 0f, z = 8.2f,
                cloakColor = ColorRgba(0.76f, 0.55f, 0.24f),
                accentColor = ColorRgba(0.14f, 0.48f, 0.52f),
                facingYaw = -15f
            )
        )
        return ChapterWorld(
            chapter = 1,
            title = "The Shattered Gate",
            subtitle = "Twilight Courtyard",
            boundsHalf = 21f,
            palette = palette,
            spawn = Vec3(0f, 0f, 13.5f),
            spawnYaw = 180f,
            boxes = boxes,
            pillars = pillars,
            obelisks = obelisks,
            trees = trees,
            shards = shards,
            lanterns = mutableListOf(),
            crystals = mutableListOf(),
            sentinels = mutableListOf(),
            platforms = mutableListOf(),
            npcs = npcs,
            portal = PortalEntity(0f, 0f, -17.5f, active = false)
        )
    }

    private fun buildChapter2WhisperingSpire(): ChapterWorld {
        val slate = ColorRgba(0.22f, 0.27f, 0.36f)
        val moss = ColorRgba(0.16f, 0.42f, 0.39f)
        val cyan = ColorRgba(0.22f, 0.90f, 0.72f)
        val gold = ColorRgba(0.96f, 0.74f, 0.28f)
        val palette = ChapterPalette(
            skyTop = ColorRgba(0.05f, 0.14f, 0.24f),
            skyHorizon = ColorRgba(0.24f, 0.52f, 0.54f),
            fogColor = ColorRgba(0.16f, 0.32f, 0.38f),
            fogDensity = 0.017f,
            groundA = ColorRgba(0.24f, 0.30f, 0.38f),
            groundB = ColorRgba(0.19f, 0.25f, 0.33f),
            sunDir = Vec3(-0.55f, 0.55f, -0.60f),
            sunColor = ColorRgba(0.66f, 0.96f, 0.90f),
            ambientColor = ColorRgba(0.28f, 0.38f, 0.46f),
            accentGlow = cyan,
            borderColor = ColorRgba(0.15f, 0.23f, 0.30f)
        )
        val boxes = mutableListOf(
            // Raised ridge causeways
            WorldBox(-11f, 0.5f, -10f, 7f, 1.0f, 7f, slate, solid = false, walkableTop = true),
            WorldBox(11f, 0.5f, -10f, 7f, 1.0f, 7f, slate, solid = false, walkableTop = true),
            WorldBox(0f, 0.35f, -12f, 6f, 0.7f, 6f, moss, solid = false, walkableTop = true),
            // Ruined windbreaks
            WorldBox(-5f, 1.5f, 4f, 1.4f, 3.0f, 6.5f, slate, solid = true),
            WorldBox(5f, 1.5f, 4f, 1.4f, 3.0f, 6.5f, slate, solid = true),
            WorldBox(-14f, 1.2f, 2f, 4.0f, 2.4f, 1.4f, slate, solid = true),
            WorldBox(14f, 1.2f, 2f, 4.0f, 2.4f, 1.4f, slate, solid = true)
        )
        val pillars = mutableListOf(
            WorldPillar(-8f, 0f, 10f, 0.75f, 6.0f, slate, cyan),
            WorldPillar(8f, 0f, 10f, 0.75f, 5.2f, slate, cyan),
            WorldPillar(-16f, 0f, -6f, 0.85f, 7.2f, slate, gold),
            WorldPillar(16f, 0f, -6f, 0.85f, 6.8f, slate, gold),
            WorldPillar(-6f, 0f, -16f, 0.8f, 8.0f, slate, cyan),
            WorldPillar(6f, 0f, -16f, 0.8f, 7.5f, slate, cyan)
        )
        val obelisks = mutableListOf(
            FloatingObelisk(-20f, 7.5f, -12f, 1.8f, 0.7f, slate, cyan),
            FloatingObelisk(20f, 9.0f, -12f, 1.6f, 2.3f, slate, cyan),
            FloatingObelisk(0f, 13.0f, -24f, 2.4f, 1.2f, slate, gold),
            FloatingObelisk(-18f, 6.0f, 12f, 1.3f, 3.4f, slate, cyan),
            FloatingObelisk(19f, 7.2f, 10f, 1.4f, 0.2f, slate, gold)
        )
        val trees = mutableListOf(
            StylizedTree(-16f, 0f, 13f, 1.3f, moss),
            StylizedTree(16f, 0f, 12f, 1.2f, moss),
            StylizedTree(-17f, 0f, -15f, 1.4f, moss),
            StylizedTree(17f, 0f, -15f, 1.35f, moss)
        )
        val lanterns = mutableListOf(
            LanternEntity("ch2_l1", -11f, 1.0f, -10f),
            LanternEntity("ch2_l2", 11f, 1.0f, -10f),
            LanternEntity("ch2_l3", 0f, 0.7f, -12f)
        )
        val shards = mutableListOf(
            ShardEntity("ch2_s1", -13f, 1.6f, 7f, relicId = "compass_of_echoes"),
            ShardEntity("ch2_s2", 13f, 1.6f, 7f)
        )
        val sentinels = mutableListOf(
            SentinelEntity("s1", startX = -10f, startZ = -1.5f, endX = 10f, endZ = -1.5f, y = 0.2f, speed = 4.3f),
            SentinelEntity("s2", startX = 12f, startZ = -6.0f, endX = -12f, endZ = -6.0f, y = 0.2f, speed = 4.8f, direction = -1f)
        )
        val platforms = mutableListOf(
            MovingPlatform(
                id = "bridge_1",
                startX = -4.5f, startY = 0.6f, startZ = -10.5f,
                endX = 4.5f, endY = 0.6f, endZ = -10.5f,
                sx = 3.8f, sy = 0.5f, sz = 2.8f,
                speed = 0.45f,
                color = gold
            )
        )
        val npcs = mutableListOf(
            NpcEntity(
                id = "lyra_ch2",
                name = "Lyra",
                speaker = Speaker.LYRA,
                x = -2.4f, y = 0f, z = 11.5f,
                cloakColor = ColorRgba(0.76f, 0.55f, 0.24f),
                accentColor = ColorRgba(0.14f, 0.48f, 0.52f),
                facingYaw = 18f
            )
        )
        return ChapterWorld(
            chapter = 2,
            title = "Whispering Spire",
            subtitle = "Misty Canyon Ridge",
            boundsHalf = 22f,
            palette = palette,
            spawn = Vec3(0f, 0f, 15.5f),
            spawnYaw = 180f,
            boxes = boxes,
            pillars = pillars,
            obelisks = obelisks,
            trees = trees,
            shards = shards,
            lanterns = lanterns,
            crystals = mutableListOf(),
            sentinels = sentinels,
            platforms = platforms,
            npcs = npcs,
            portal = PortalEntity(0f, 0f, -18.5f, active = false)
        )
    }

    private fun buildChapter3SunkenObservatory(): ChapterWorld {
        val basalt = ColorRgba(0.16f, 0.19f, 0.29f)
        val brass = ColorRgba(0.86f, 0.67f, 0.30f)
        val cyan = ColorRgba(0.20f, 0.92f, 0.88f)
        val palette = ChapterPalette(
            skyTop = ColorRgba(0.03f, 0.05f, 0.14f),
            skyHorizon = ColorRgba(0.10f, 0.24f, 0.38f),
            fogColor = ColorRgba(0.07f, 0.14f, 0.26f),
            fogDensity = 0.015f,
            groundA = ColorRgba(0.16f, 0.20f, 0.31f),
            groundB = ColorRgba(0.12f, 0.16f, 0.25f),
            sunDir = Vec3(0.2f, 0.92f, -0.35f),
            sunColor = ColorRgba(0.55f, 0.88f, 1.0f),
            ambientColor = ColorRgba(0.26f, 0.32f, 0.48f),
            accentGlow = cyan,
            borderColor = ColorRgba(0.11f, 0.14f, 0.23f)
        )
        val boxes = mutableListOf(
            // Central observatory dais
            WorldBox(0f, 0.3f, -2f, 9f, 0.6f, 9f, basalt, solid = false, walkableTop = true),
            WorldBox(0f, 0.7f, -2f, 5.2f, 0.4f, 5.2f, brass, solid = false, walkableTop = true),
            // Raised crescent ledges
            WorldBox(-13f, 0.55f, -2f, 5f, 1.1f, 7f, basalt, solid = false, walkableTop = true),
            WorldBox(13f, 0.55f, -2f, 5f, 1.1f, 7f, basalt, solid = false, walkableTop = true),
            WorldBox(0f, 0.55f, -14f, 9f, 1.1f, 4f, basalt, solid = false, walkableTop = true)
        )
        val pillars = mutableListOf<WorldPillar>()
        for (i in 0 until 8) {
            val angle = i * (Math.PI * 2.0 / 8.0)
            val px = (cos(angle) * 16.5).toFloat()
            val pz = (sin(angle) * 16.5 - 2.0).toFloat()
            pillars.add(WorldPillar(px, 0f, pz, 0.9f, 8.8f, basalt, if (i % 2 == 0) cyan else brass))
        }
        val obelisks = mutableListOf(
            FloatingObelisk(-11f, 8.5f, -12f, 1.3f, 0.5f, basalt, cyan),
            FloatingObelisk(11f, 9.2f, -12f, 1.3f, 2.1f, basalt, cyan),
            FloatingObelisk(-12f, 7.8f, 9f, 1.1f, 1.4f, basalt, brass),
            FloatingObelisk(12f, 8.0f, 9f, 1.1f, 3.0f, basalt, brass)
        )
        val shards = mutableListOf(
            ShardEntity("ch3_s1", -13f, 2.1f, -2f, relicId = "astrolabe_lens"),
            ShardEntity("ch3_s2", 13f, 2.1f, -2f),
            ShardEntity("ch3_s3", 0f, 2.2f, -14f)
        )
        val npcs = mutableListOf(
            NpcEntity(
                id = "oren_ch3",
                name = "Keeper Oren",
                speaker = Speaker.OREN,
                x = 0f, y = 0.9f, z = -2f,
                cloakColor = ColorRgba(0.18f, 0.22f, 0.48f),
                accentColor = brass,
                facingYaw = 0f
            )
        )
        return ChapterWorld(
            chapter = 3,
            title = "Sunken Observatory",
            subtitle = "Vault of the Astrolabe",
            boundsHalf = 22f,
            palette = palette,
            spawn = Vec3(0f, 0f, 14f),
            spawnYaw = 180f,
            boxes = boxes,
            pillars = pillars,
            obelisks = obelisks,
            trees = mutableListOf(),
            shards = shards,
            lanterns = mutableListOf(),
            crystals = mutableListOf(),
            sentinels = mutableListOf(),
            platforms = mutableListOf(),
            npcs = npcs,
            portal = PortalEntity(0f, 0f, -18.8f, active = false),
            hasAstrolabe = true
        )
    }

    private fun buildChapter4SolsticeCore(): ChapterWorld {
        val marble = ColorRgba(0.84f, 0.78f, 0.68f)
        val obsidian = ColorRgba(0.16f, 0.16f, 0.24f)
        val gold = ColorRgba(1.0f, 0.76f, 0.28f)
        val crimson = ColorRgba(0.96f, 0.36f, 0.34f)
        val palette = ChapterPalette(
            skyTop = ColorRgba(0.16f, 0.12f, 0.32f),
            skyHorizon = ColorRgba(0.95f, 0.60f, 0.34f),
            fogColor = ColorRgba(0.55f, 0.34f, 0.36f),
            fogDensity = 0.011f,
            groundA = ColorRgba(0.68f, 0.60f, 0.52f),
            groundB = ColorRgba(0.56f, 0.48f, 0.42f),
            sunDir = Vec3(0.0f, 0.50f, -0.86f),
            sunColor = ColorRgba(1.0f, 0.85f, 0.55f),
            ambientColor = ColorRgba(0.46f, 0.38f, 0.44f),
            accentGlow = gold,
            borderColor = gold
        )
        val boxes = mutableListOf(
            WorldBox(0f, 0.4f, -3f, 5.2f, 0.8f, 5.2f, obsidian, solid = true, walkableTop = true),
            WorldBox(-10f, 0.3f, 4f, 4.5f, 0.6f, 4.5f, marble, solid = false, walkableTop = true),
            WorldBox(10f, 0.3f, 4f, 4.5f, 0.6f, 4.5f, marble, solid = false, walkableTop = true),
            WorldBox(0f, 0.3f, -13.5f, 5.0f, 0.6f, 4.0f, marble, solid = false, walkableTop = true)
        )
        val pillars = mutableListOf(
            WorldPillar(-15f, 0f, -10f, 0.9f, 9.0f, obsidian, gold),
            WorldPillar(15f, 0f, -10f, 0.9f, 9.0f, obsidian, gold),
            WorldPillar(-15f, 0f, 8f, 0.85f, 7.2f, marble, gold),
            WorldPillar(15f, 0f, 8f, 0.85f, 7.2f, marble, gold)
        )
        val obelisks = mutableListOf(
            FloatingObelisk(-20f, 7f, -14f, 2.0f, 0.2f, obsidian, gold),
            FloatingObelisk(20f, 9f, -14f, 2.1f, 1.5f, obsidian, crimson),
            FloatingObelisk(0f, 15f, -22f, 2.8f, 2.7f, obsidian, gold),
            FloatingObelisk(-22f, 11f, 6f, 1.5f, 3.2f, obsidian, gold),
            FloatingObelisk(22f, 8f, 8f, 1.6f, 0.9f, obsidian, crimson)
        )
        val crystals = mutableListOf(
            CrystalTarget("ch4_c1", -10f, 0.6f, 4f),
            CrystalTarget("ch4_c2", 10f, 0.6f, 4f),
            CrystalTarget("ch4_c3", 0f, 0.6f, -13.5f)
        )
        val shards = mutableListOf(
            ShardEntity("ch4_s1", -5.5f, 1.6f, 10f, relicId = "ember_crown_shard"),
            ShardEntity("ch4_s2", 5.5f, 1.6f, 10f)
        )
        val npcs = mutableListOf(
            NpcEntity(
                id = "lyra_ch4",
                name = "Lyra",
                speaker = Speaker.LYRA,
                x = -2.8f, y = 0f, z = 12.2f,
                cloakColor = ColorRgba(0.76f, 0.55f, 0.24f),
                accentColor = ColorRgba(0.14f, 0.48f, 0.52f),
                facingYaw = 15f
            ),
            NpcEntity(
                id = "oren_ch4",
                name = "Keeper Oren",
                speaker = Speaker.OREN,
                x = 2.8f, y = 0f, z = 12.2f,
                cloakColor = ColorRgba(0.18f, 0.22f, 0.48f),
                accentColor = gold,
                facingYaw = -15f
            )
        )
        return ChapterWorld(
            chapter = 4,
            title = "The Solstice Core",
            subtitle = "Sky Citadel Summit",
            boundsHalf = 22f,
            palette = palette,
            spawn = Vec3(0f, 0f, 15.5f),
            spawnYaw = 180f,
            boxes = boxes,
            pillars = pillars,
            obelisks = obelisks,
            trees = mutableListOf(),
            shards = shards,
            lanterns = mutableListOf(),
            crystals = crystals,
            sentinels = mutableListOf(),
            platforms = mutableListOf(),
            npcs = npcs,
            portal = PortalEntity(0f, 0f, -18.5f, active = false),
            hasAstrolabe = true,
            hasRiftCore = true
        )
    }
}
