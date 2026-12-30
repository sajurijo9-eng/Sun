package com.example.game.model

data class Vec3(
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f
)

data class ColorRgba(
    val r: Float,
    val g: Float,
    val b: Float,
    val a: Float = 1f
)

data class WorldBox(
    val cx: Float,
    val cy: Float,
    val cz: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val color: ColorRgba,
    val solid: Boolean = true,
    val walkableTop: Boolean = false
)

data class WorldPillar(
    val x: Float,
    val baseY: Float,
    val z: Float,
    val radius: Float,
    val height: Float,
    val color: ColorRgba,
    val capColor: ColorRgba
)

data class FloatingObelisk(
    val x: Float,
    val baseY: Float,
    val z: Float,
    val scale: Float,
    val phase: Float,
    val color: ColorRgba,
    val glowColor: ColorRgba
)

data class StylizedTree(
    val x: Float,
    val y: Float,
    val z: Float,
    val scale: Float,
    val foliageColor: ColorRgba
)

data class ShardEntity(
    val id: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val relicId: String? = null,
    var collected: Boolean = false
)

data class LanternEntity(
    val id: String,
    val x: Float,
    val y: Float,
    val z: Float,
    var lit: Boolean = false
)

data class CrystalTarget(
    val id: String,
    val x: Float,
    val y: Float,
    val z: Float,
    var shattered: Boolean = false
)

data class SentinelEntity(
    val id: String,
    val startX: Float,
    val startZ: Float,
    val endX: Float,
    val endZ: Float,
    val y: Float,
    val speed: Float,
    var currentX: Float = startX,
    var currentZ: Float = startZ,
    var direction: Float = 1f,
    var stunTimer: Float = 0f,
    var phase: Float = 0f
)

data class MovingPlatform(
    val id: String,
    val startX: Float,
    val startY: Float,
    val startZ: Float,
    val endX: Float,
    val endY: Float,
    val endZ: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val speed: Float,
    val color: ColorRgba,
    var x: Float = startX,
    var y: Float = startY,
    var z: Float = startZ,
    var prevX: Float = startX,
    var prevY: Float = startY,
    var prevZ: Float = startZ,
    var t: Float = 0f,
    var dir: Float = 1f
)

data class NpcEntity(
    val id: String,
    val name: String,
    val speaker: Speaker,
    val x: Float,
    val y: Float,
    val z: Float,
    val cloakColor: ColorRgba,
    val accentColor: ColorRgba,
    val facingYaw: Float = 0f
)

data class PortalEntity(
    val x: Float,
    val y: Float,
    val z: Float,
    var active: Boolean = false
)

data class Particle(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var life: Float,
    var maxLife: Float,
    var size: Float,
    var color: ColorRgba
)

data class ChapterPalette(
    val skyTop: ColorRgba,
    val skyHorizon: ColorRgba,
    val fogColor: ColorRgba,
    val fogDensity: Float,
    val groundA: ColorRgba,
    val groundB: ColorRgba,
    val sunDir: Vec3,
    val sunColor: ColorRgba,
    val ambientColor: ColorRgba,
    val accentGlow: ColorRgba,
    val borderColor: ColorRgba
)

data class ChapterWorld(
    val chapter: Int,
    val title: String,
    val subtitle: String,
    val boundsHalf: Float,
    val palette: ChapterPalette,
    val spawn: Vec3,
    val spawnYaw: Float,
    val boxes: MutableList<WorldBox>,
    val pillars: MutableList<WorldPillar>,
    val obelisks: MutableList<FloatingObelisk>,
    val trees: MutableList<StylizedTree>,
    val shards: MutableList<ShardEntity>,
    val lanterns: MutableList<LanternEntity>,
    val crystals: MutableList<CrystalTarget>,
    val sentinels: MutableList<SentinelEntity>,
    val platforms: MutableList<MovingPlatform>,
    val npcs: MutableList<NpcEntity>,
    val portal: PortalEntity,
    val hasAstrolabe: Boolean = false,
    val hasRiftCore: Boolean = false
)

enum class Speaker(val displayName: String, val role: String) {
    LYRA("Lyra", "Sky Cartographer"),
    OREN("Keeper Oren", "Observatory Warden"),
    NARRATOR("The Rift", "Ancient Echo"),
    TRAVELER("You", "Lantern Bearer")
}

data class DialogueChoice(
    val id: String,
    val label: String,
    val harmonyDelta: Int,
    val ambitionDelta: Int,
    val alignmentTag: String,
    val nextLines: List<DialogueLine>,
    val completesChapter: Boolean = false,
    val unlocksEnding: String? = null
)

data class DialogueLine(
    val speaker: Speaker,
    val text: String,
    val choices: List<DialogueChoice> = emptyList(),
    val rewardRelicId: String? = null
)

data class RelicLore(
    val id: String,
    val title: String,
    val chapter: Int,
    val description: String
)

enum class PromptKind {
    NONE,
    TALK,
    PORTAL,
    PULSE_LANTERN,
    PULSE_CRYSTAL
}

data class GameHudSnapshot(
    val chapter: Int = 1,
    val objectiveTitle: String = "",
    val objectiveCurrent: Int = 0,
    val objectiveTarget: Int = 3,
    val shardsInChapter: Int = 0,
    val health: Int = 3,
    val maxHealth: Int = 3,
    val pulseCooldownFraction: Float = 0f,
    val promptKind: PromptKind = PromptKind.NONE,
    val promptLabel: String = "",
    val promptTargetId: String = "",
    val compassBearingDeg: Float = 0f,
    val compassDistance: Float = 0f,
    val playerX: Float = 0f,
    val playerZ: Float = 0f,
    val portalActive: Boolean = false,
    val hitFlash: Float = 0f,
    val toastMessage: String? = null
)

enum class GameEvent {
    SHARD_COLLECTED,
    LANTERN_LIT,
    CRYSTAL_SHATTERED,
    RELIC_FOUND,
    NPC_INTERACT,
    PORTAL_ENTER,
    PULSE_USED,
    PLAYER_HIT,
    PLAYER_DEFEATED
}
