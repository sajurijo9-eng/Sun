package com.example.game.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.model.ChapterWorld
import com.example.game.model.ColorRgba
import com.example.game.model.GameEvent
import com.example.game.model.GameHudSnapshot
import com.example.game.model.Particle
import com.example.game.model.PromptKind
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class SolsticeGLRenderer(
    private val bridge: GameEngineBridge,
    initialChapter: Int = 1
) : GLSurfaceView.Renderer {

    private var program = 0
    private var aPos = 0
    private var aNormal = 0
    private var aColor = 0
    private var uMvp = 0
    private var uModel = 0
    private var uColorTint = 0
    private var uSunDir = 0
    private var uSunColor = 0
    private var uAmbient = 0
    private var uFogColor = 0
    private var uFogDensity = 0
    private var uCamPos = 0
    private var uPlayerLightPos = 0
    private var uUnlit = 0

    // Shared matrices (pre-allocated to avoid GC churn per frame)
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    // Meshes
    private lateinit var skyMesh: GlMesh
    private lateinit var groundMesh: GlMesh
    private lateinit var boxMesh: GlMesh
    private lateinit var pillarMesh: GlMesh
    private lateinit var shardMesh: GlMesh
    private lateinit var crystalMesh: GlMesh
    private lateinit var portalFrameMesh: GlMesh
    private lateinit var portalDiscMesh: GlMesh
    private lateinit var pulseRingMesh: GlMesh
    private lateinit var heroMesh: GlMesh
    private lateinit var lyraMesh: GlMesh
    private lateinit var orenMesh: GlMesh
    private lateinit var sentinelMesh: GlMesh
    private lateinit var treeMesh: GlMesh
    private lateinit var astrolabeOuter: GlMesh
    private lateinit var astrolabeInner: GlMesh
    private lateinit var particleMesh: GlMesh

    private var world: ChapterWorld = WorldBuilder.build(initialChapter)
    private val particles = ArrayList<Particle>(64)

    // Player simulation state
    private var playerX = world.spawn.x
    private var playerY = world.spawn.y
    private var playerZ = world.spawn.z
    private var playerVy = 0f
    private var playerYaw = world.spawnYaw
    private var grounded = true
    private var walkCycle = 0f
    private var health = 3
    private var maxHealth = 3
    private var invulnTimer = 0f
    private var hitFlash = 0f

    // Pulse wave state
    private var pulseTimer = 0f
    private var pulseCooldown = 0f
    private var pulseOriginX = 0f
    private var pulseOriginY = 0f
    private var pulseOriginZ = 0f

    // Camera orbit state
    private var camYaw = world.spawnYaw
    private var camPitch = 19f
    private var camPosX = 0f
    private var camPosY = 4f
    private var camPosZ = 20f

    // Timing
    private var lastFrameNanos = 0L
    private var elapsed = 0f
    private var hudEmitAccum = 0f
    private var beamAngleDeg = 0f
    private var glReady = false

    private val skinColor = ColorRgba(0.92f, 0.76f, 0.64f)

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        aPos = GLES20.glGetAttribLocation(program, "aPos")
        aNormal = GLES20.glGetAttribLocation(program, "aNormal")
        aColor = GLES20.glGetAttribLocation(program, "aColor")
        uMvp = GLES20.glGetUniformLocation(program, "uMvp")
        uModel = GLES20.glGetUniformLocation(program, "uModel")
        uColorTint = GLES20.glGetUniformLocation(program, "uColorTint")
        uSunDir = GLES20.glGetUniformLocation(program, "uSunDir")
        uSunColor = GLES20.glGetUniformLocation(program, "uSunColor")
        uAmbient = GLES20.glGetUniformLocation(program, "uAmbient")
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(program, "uFogDensity")
        uCamPos = GLES20.glGetUniformLocation(program, "uCamPos")
        uPlayerLightPos = GLES20.glGetUniformLocation(program, "uPlayerLightPos")
        uUnlit = GLES20.glGetUniformLocation(program, "uUnlit")

        boxMesh = MeshBuilder.createUnitBox()
        val pMb = MeshBuilder()
        pMb.addCylinder(0f, 0f, 0f, 1f, 0.92f, 1f, 8, ColorRgba(1f, 1f, 1f))
        pillarMesh = pMb.build()
        heroMesh = MeshBuilder.createHumanoidMesh(
            cloak = ColorRgba(0.18f, 0.28f, 0.48f),
            accent = ColorRgba(0.95f, 0.72f, 0.28f),
            skin = skinColor
        )
        lyraMesh = MeshBuilder.createHumanoidMesh(
            cloak = ColorRgba(0.76f, 0.54f, 0.24f),
            accent = ColorRgba(0.14f, 0.52f, 0.56f),
            skin = skinColor
        )
        orenMesh = MeshBuilder.createHumanoidMesh(
            cloak = ColorRgba(0.18f, 0.22f, 0.50f),
            accent = ColorRgba(0.24f, 0.88f, 0.82f),
            skin = ColorRgba(0.84f, 0.74f, 0.66f)
        )
        sentinelMesh = MeshBuilder.createSentinelMesh()
        val pm = MeshBuilder()
        pm.addOctahedron(0f, 0f, 0f, 0.16f, 0.16f, 0.16f, ColorRgba(1f, 1f, 1f))
        particleMesh = pm.build()

        rebuildChapterMeshes()
        glReady = true
        lastFrameNanos = System.nanoTime()
    }

    private fun rebuildChapterMeshes() {
        val pal = world.palette
        skyMesh = MeshBuilder.createSkyDome(pal.skyTop, pal.skyHorizon)
        groundMesh = MeshBuilder.createGroundGrid(world.boundsHalf + 4f, 16, pal.groundA, pal.groundB)
        shardMesh = MeshBuilder.createShardMesh(ColorRgba(1.0f, 0.80f, 0.28f))
        crystalMesh = MeshBuilder.createCrystalMesh(ColorRgba(0.26f, 0.92f, 0.84f))
        portalFrameMesh = MeshBuilder.createPortalMesh(pal.accentGlow)
        portalDiscMesh = MeshBuilder.createPortalCoreDisc(
            ColorRgba(pal.accentGlow.r, pal.accentGlow.g, pal.accentGlow.b, 0.76f)
        )
        pulseRingMesh = MeshBuilder.createPulseRing(ColorRgba(0.24f, 0.95f, 0.74f, 0.88f))
        treeMesh = MeshBuilder.createTreeMesh(
            if (world.chapter == 2) ColorRgba(0.14f, 0.44f, 0.42f) else ColorRgba(0.18f, 0.36f, 0.30f)
        )
        astrolabeOuter = MeshBuilder.createAstrolabeRing(8.2f, ColorRgba(0.88f, 0.68f, 0.30f))
        astrolabeInner = MeshBuilder.createAstrolabeRing(5.4f, ColorRgba(0.24f, 0.92f, 0.86f))
        seedAmbientParticles()
    }

    private fun loadChapterInternal(chapter: Int) {
        world = WorldBuilder.build(chapter)
        playerX = world.spawn.x
        playerY = world.spawn.y
        playerZ = world.spawn.z
        playerVy = 0f
        playerYaw = world.spawnYaw
        camYaw = world.spawnYaw
        camPitch = 20f
        grounded = true
        health = maxHealth
        invulnTimer = 0f
        hitFlash = 0f
        pulseTimer = 0f
        pulseCooldown = 0f
        beamAngleDeg = 0f
        particles.clear()
        if (glReady) rebuildChapterMeshes()
        emitHud()
    }

    private fun seedAmbientParticles() {
        particles.clear()
        repeat(28) {
            particles.add(
                Particle(
                    x = (Random.nextFloat() - 0.5f) * world.boundsHalf * 1.6f,
                    y = 0.6f + Random.nextFloat() * 7f,
                    z = (Random.nextFloat() - 0.5f) * world.boundsHalf * 1.6f,
                    vx = (Random.nextFloat() - 0.5f) * 0.45f,
                    vy = 0.2f + Random.nextFloat() * 0.55f,
                    vz = (Random.nextFloat() - 0.5f) * 0.45f,
                    life = Random.nextFloat() * 4f,
                    maxLife = 4f + Random.nextFloat() * 3f,
                    size = 0.45f + Random.nextFloat() * 0.8f,
                    color = if (Random.nextBoolean()) world.palette.accentGlow else ColorRgba(1f, 0.85f, 0.55f)
                )
            )
        }
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, color: ColorRgba, count: Int) {
        repeat(count) {
            val angle = Random.nextFloat() * 6.28318f
            val speed = 1.6f + Random.nextFloat() * 3.8f
            particles.add(
                Particle(
                    x = x, y = y, z = z,
                    vx = cos(angle) * speed,
                    vy = 1.6f + Random.nextFloat() * 3.2f,
                    vz = sin(angle) * speed,
                    life = 0f,
                    maxLife = 0.9f + Random.nextFloat() * 0.6f,
                    size = 0.7f + Random.nextFloat() * 0.75f,
                    color = color
                )
            )
        }
        while (particles.size > 90) {
            particles.removeAt(0)
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / max(1, height).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 56f, aspect, 0.35f, 220f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNanos = now

        bridge.consumeChapterLoad()?.let { loadChapterInternal(it) }
        if (bridge.consumePortalActivate()) {
            world.portal.active = true
            spawnBurst(world.portal.x, 2.2f, world.portal.z, world.palette.accentGlow, 18)
        }

        if (!bridge.paused) {
            elapsed += dt
            stepSimulation(dt)
        }

        renderScene()

        hudEmitAccum += dt
        if (hudEmitAccum >= 0.07f) {
            hudEmitAccum = 0f
            emitHud()
        }
    }

    private fun stepSimulation(dt: Float) {
        invulnTimer = max(0f, invulnTimer - dt)
        hitFlash = max(0f, hitFlash - dt * 2.5f)
        pulseCooldown = max(0f, pulseCooldown - dt)
        if (pulseTimer > 0f) pulseTimer = max(0f, pulseTimer - dt)
        beamAngleDeg = (beamAngleDeg + dt * 36f) % 360f

        // Moving platforms update
        for (plat in world.platforms) {
            plat.prevX = plat.x; plat.prevY = plat.y; plat.prevZ = plat.z
            plat.t += plat.dir * plat.speed * dt
            if (plat.t >= 1f) { plat.t = 1f; plat.dir = -1f }
            if (plat.t <= 0f) { plat.t = 0f; plat.dir = 1f }
            val smooth = plat.t * plat.t * (3f - 2f * plat.t)
            plat.x = Math3D.lerp(plat.startX, plat.endX, smooth)
            plat.y = Math3D.lerp(plat.startY, plat.endY, smooth)
            plat.z = Math3D.lerp(plat.startZ, plat.endZ, smooth)
        }

        // Camera drag
        val (lookDx, lookDy) = bridge.consumeLookDelta()
        if (!bridge.attractMode && !bridge.dialogueFrozen) {
            camYaw -= lookDx * 0.22f
            camPitch = Math3D.clamp(camPitch + lookDy * 0.16f, 8f, 44f)
        }

        // Player movement
        val canMove = !bridge.attractMode && !bridge.dialogueFrozen
        if (canMove) {
            val joyX = bridge.moveX
            val joyY = bridge.moveY
            val mag = sqrt(joyX * joyX + joyY * joyY)
            if (mag > 0.08f) {
                val yawRad = camYaw * Math3D.DEG_TO_RAD
                val fwdX = -sin(yawRad)
                val fwdZ = -cos(yawRad)
                val rightX = cos(yawRad)
                val rightZ = -sin(yawRad)
                val clamped = min(1f, mag)
                val dirX = (rightX * joyX + fwdX * (-joyY)) / mag
                val dirZ = (rightZ * joyX + fwdZ * (-joyY)) / mag
                val speed = 8.4f * clamped
                playerX += dirX * speed * dt
                playerZ += dirZ * speed * dt
                val targetYaw = Math3D.bearingDegXZ(0f, 0f, dirX, dirZ)
                playerYaw = Math3D.dampAngleDeg(playerYaw, targetYaw, dt * 12f)
                walkCycle += dt * 11f * clamped
            }

            if (bridge.consumeJump() && grounded) {
                playerVy = 9.2f
                grounded = false
                bridge.onGameEvent?.invoke(GameEvent.PULSE_USED, "jump")
            }

            if (bridge.consumePulse() && pulseCooldown <= 0f) {
                triggerPulse()
            }

            if (bridge.consumeInteract()) {
                tryInteract()
            }
        } else {
            bridge.consumeJump()
            bridge.consumePulse()
            bridge.consumeInteract()
        }

        // Gravity & ground/platform height sampling
        var floorY = 0f
        for (b in world.boxes) {
            if (b.walkableTop) {
                val hx = b.sx * 0.5f + 0.35f
                val hz = b.sz * 0.5f + 0.35f
                val topY = b.cy + b.sy * 0.5f
                if (abs(playerX - b.cx) <= hx && abs(playerZ - b.cz) <= hz && playerY >= topY - 0.85f) {
                    floorY = max(floorY, topY)
                }
            }
        }
        var ridingPlatform: com.example.game.model.MovingPlatform? = null
        for (plat in world.platforms) {
            val hx = plat.sx * 0.5f + 0.35f
            val hz = plat.sz * 0.5f + 0.35f
            val topY = plat.y + plat.sy * 0.5f
            if (abs(playerX - plat.x) <= hx && abs(playerZ - plat.z) <= hz && playerY >= topY - 0.9f) {
                if (topY >= floorY) {
                    floorY = topY
                    ridingPlatform = plat
                }
            }
        }
        if (!grounded || playerY > floorY) {
            playerVy -= 23.0f * dt
            playerY += playerVy * dt
            if (playerY <= floorY) {
                playerY = floorY
                playerVy = 0f
                grounded = true
            }
        }
        if (grounded && ridingPlatform != null) {
            playerX += ridingPlatform.x - ridingPlatform.prevX
            playerZ += ridingPlatform.z - ridingPlatform.prevZ
        }

        // Collision resolution against solid boxes and pillars
        val pRadius = 0.55f
        for (b in world.boxes) {
            if (!b.solid) continue
            if (b.walkableTop && playerY >= b.cy + b.sy * 0.5f - 0.1f) continue
            val hx = b.sx * 0.5f
            val hz = b.sz * 0.5f
            val closestX = Math3D.clamp(playerX, b.cx - hx, b.cx + hx)
            val closestZ = Math3D.clamp(playerZ, b.cz - hz, b.cz + hz)
            val dx = playerX - closestX
            val dz = playerZ - closestZ
            val d2 = dx * dx + dz * dz
            if (d2 < pRadius * pRadius && d2 > 1e-6f) {
                val d = sqrt(d2)
                val push = pRadius - d
                playerX += (dx / d) * push
                playerZ += (dz / d) * push
            }
        }
        for (p in world.pillars) {
            val dx = playerX - p.x
            val dz = playerZ - p.z
            val minD = p.radius + pRadius
            val d2 = dx * dx + dz * dz
            if (d2 < minD * minD && d2 > 1e-6f) {
                val d = sqrt(d2)
                val push = minD - d
                playerX += (dx / d) * push
                playerZ += (dz / d) * push
            }
        }
        // Arena bounds
        val maxB = world.boundsHalf - 0.8f
        playerX = Math3D.clamp(playerX, -maxB, maxB)
        playerZ = Math3D.clamp(playerZ, -maxB, maxB)

        // Shard pickup (generous magnetic feel)
        for (s in world.shards) {
            if (s.collected) continue
            val d = Math3D.distXZ(playerX, playerZ, s.x, s.z)
            if (d < 2.1f && abs(playerY - (s.y - 1.0f)) < 2.4f) {
                s.collected = true
                spawnBurst(s.x, s.y, s.z, ColorRgba(1f, 0.84f, 0.30f), 16)
                bridge.onGameEvent?.invoke(GameEvent.SHARD_COLLECTED, s.id)
                s.relicId?.let { bridge.onGameEvent?.invoke(GameEvent.RELIC_FOUND, it) }
            }
        }

        // Sentinels patrol & hazard
        for (sen in world.sentinels) {
            sen.phase += dt * 3f
            if (sen.stunTimer > 0f) {
                sen.stunTimer = max(0f, sen.stunTimer - dt)
                continue
            }
            val dx = sen.endX - sen.startX
            val dz = sen.endZ - sen.startZ
            val segLen = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
            val ux = dx / segLen
            val uz = dz / segLen
            sen.currentX += ux * sen.speed * sen.direction * dt
            sen.currentZ += uz * sen.speed * sen.direction * dt
            val proj = (sen.currentX - sen.startX) * ux + (sen.currentZ - sen.startZ) * uz
            if (proj >= segLen) sen.direction = -1f
            if (proj <= 0f) sen.direction = 1f

            if (canMove && invulnTimer <= 0f) {
                val dist = Math3D.distXZ(playerX, playerZ, sen.currentX, sen.currentZ)
                if (dist < 1.55f && playerY < 2.2f) {
                    applyDamage(sen.currentX, sen.currentZ)
                }
            }
        }

        // Chapter 4 Rift Core sweeping beams (2 opposing arcs)
        if (world.hasRiftCore && canMove && invulnTimer <= 0f && !world.portal.active) {
            val coreX = 0f
            val coreZ = -3f
            for (offset in 0..1) {
                val ang = (beamAngleDeg + offset * 180f) * Math3D.DEG_TO_RAD
                val bx = cos(ang)
                val bz = sin(ang)
                val relX = playerX - coreX
                val relZ = playerZ - coreZ
                val along = relX * bx + relZ * bz
                val perp = abs(-relX * bz + relZ * bx)
                if (along > 2.2f && along < 17.5f && perp < 0.95f && playerY < 1.5f) {
                    applyDamage(coreX, coreZ)
                }
            }
        }

        // Ambient & burst particles
        for (i in particles.indices) {
            val p = particles[i]
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            p.life += dt
            if (p.life >= p.maxLife) {
                if (i < 28) {
                    // Recycle ambient dust motes
                    p.x = (Random.nextFloat() - 0.5f) * world.boundsHalf * 1.6f
                    p.y = 0.5f
                    p.z = (Random.nextFloat() - 0.5f) * world.boundsHalf * 1.6f
                    p.life = 0f
                } else {
                    p.size = 0f
                }
            }
        }
        if (particles.size > 28) {
            particles.removeAll { it.size <= 0.001f }
        }

        // Update camera transform
        updateCamera(dt)
    }

    private fun applyDamage(srcX: Float, srcZ: Float) {
        health = max(0, health - 1)
        invulnTimer = 1.6f
        hitFlash = 1f
        // Knockback
        val dx = playerX - srcX
        val dz = playerZ - srcZ
        val len = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
        playerX += (dx / len) * 2.2f
        playerZ += (dz / len) * 2.2f
        playerVy = 4.2f
        grounded = false
        spawnBurst(playerX, playerY + 1.0f, playerZ, ColorRgba(1f, 0.42f, 0.38f), 12)
        if (health <= 0) {
            health = maxHealth
            playerX = world.spawn.x
            playerY = world.spawn.y
            playerZ = world.spawn.z
            bridge.onGameEvent?.invoke(GameEvent.PLAYER_DEFEATED, "")
        } else {
            bridge.onGameEvent?.invoke(GameEvent.PLAYER_HIT, health.toString())
        }
    }

    private fun triggerPulse() {
        pulseCooldown = 1.15f
        pulseTimer = 0.65f
        pulseOriginX = playerX
        pulseOriginY = playerY + 0.1f
        pulseOriginZ = playerZ
        spawnBurst(playerX, playerY + 0.9f, playerZ, ColorRgba(0.24f, 0.95f, 0.74f), 14)
        bridge.onGameEvent?.invoke(GameEvent.PULSE_USED, "pulse")

        // Stun nearby sentinels
        for (sen in world.sentinels) {
            if (Math3D.distXZ(playerX, playerZ, sen.currentX, sen.currentZ) < 6.4f) {
                sen.stunTimer = 3.5f
                spawnBurst(sen.currentX, sen.y + 1.2f, sen.currentZ, ColorRgba(0.35f, 0.95f, 0.85f), 10)
            }
        }
        // Ignite lanterns
        for (l in world.lanterns) {
            if (!l.lit && Math3D.distXZ(playerX, playerZ, l.x, l.z) < 5.5f) {
                l.lit = true
                spawnBurst(l.x, l.y + 2.2f, l.z, ColorRgba(1f, 0.85f, 0.35f), 18)
                bridge.onGameEvent?.invoke(GameEvent.LANTERN_LIT, l.id)
            }
        }
        // Shatter tether crystals
        for (c in world.crystals) {
            if (!c.shattered && Math3D.distXZ(playerX, playerZ, c.x, c.z) < 5.8f) {
                c.shattered = true
                spawnBurst(c.x, c.y + 1.0f, c.z, ColorRgba(0.3f, 0.95f, 0.92f), 22)
                bridge.onGameEvent?.invoke(GameEvent.CRYSTAL_SHATTERED, c.id)
            }
        }
    }

    private fun tryInteract() {
        if (world.portal.active && Math3D.distXZ(playerX, playerZ, world.portal.x, world.portal.z) < 4.2f) {
            bridge.onGameEvent?.invoke(GameEvent.PORTAL_ENTER, world.chapter.toString())
            return
        }
        val nearNpc = world.npcs.firstOrNull { Math3D.distXZ(playerX, playerZ, it.x, it.z) < 4.6f }
        if (nearNpc != null) {
            bridge.onGameEvent?.invoke(GameEvent.NPC_INTERACT, nearNpc.id)
            return
        }
        // Fallback: if next to an unlit lantern or crystal, trigger pulse directly!
        val nearLantern = world.lanterns.any { !it.lit && Math3D.distXZ(playerX, playerZ, it.x, it.z) < 5.5f }
        val nearCrystal = world.crystals.any { !it.shattered && Math3D.distXZ(playerX, playerZ, it.x, it.z) < 5.8f }
        if ((nearLantern || nearCrystal) && pulseCooldown <= 0f) {
            triggerPulse()
        }
    }

    private fun updateCamera(dt: Float) {
        val targetX: Float
        val targetY: Float
        val targetZ: Float
        val desiredCamX: Float
        val desiredCamY: Float
        val desiredCamZ: Float

        if (bridge.attractMode) {
            val orbitAngle = elapsed * 0.16f
            desiredCamX = sin(orbitAngle) * 19f
            desiredCamY = 8.5f + sin(elapsed * 0.35f) * 1.1f
            desiredCamZ = cos(orbitAngle) * 19f - 2f
            targetX = 0f; targetY = 2.4f; targetZ = -4f
        } else if (bridge.dialogueFrozen && bridge.cutsceneTargetX != null) {
            val nx = bridge.cutsceneTargetX ?: playerX
            val ny = (bridge.cutsceneTargetY ?: playerY) + 1.5f
            val nz = bridge.cutsceneTargetZ ?: playerZ
            val dx = playerX - nx
            val dz = playerZ - nz
            val len = sqrt(dx * dx + dz * dz).coerceAtLeast(0.1f)
            desiredCamX = nx + (dx / len) * 5.2f + (dz / len) * 1.8f
            desiredCamY = ny + 1.5f
            desiredCamZ = nz + (dz / len) * 5.2f - (dx / len) * 1.8f
            targetX = nx; targetY = ny - 0.1f; targetZ = nz
        } else {
            val dist = 9.4f
            val yawRad = camYaw * Math3D.DEG_TO_RAD
            val pitchRad = camPitch * Math3D.DEG_TO_RAD
            desiredCamX = playerX + sin(yawRad) * cos(pitchRad) * dist
            desiredCamY = playerY + 2.1f + sin(pitchRad) * dist
            desiredCamZ = playerZ + cos(yawRad) * cos(pitchRad) * dist
            targetX = playerX
            targetY = playerY + 1.7f
            targetZ = playerZ
        }

        val follow = (dt * 7.5f).coerceIn(0f, 1f)
        camPosX = Math3D.lerp(camPosX, desiredCamX, follow)
        camPosY = Math3D.lerp(camPosY, desiredCamY, follow)
        camPosZ = Math3D.lerp(camPosZ, desiredCamZ, follow)

        Matrix.setLookAtM(
            viewMatrix, 0,
            camPosX, camPosY, camPosZ,
            targetX, targetY, targetZ,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
    }

    private fun renderScene() {
        val pal = world.palette
        GLES20.glClearColor(pal.skyHorizon.r, pal.skyHorizon.g, pal.skyHorizon.b, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(program)

        // Global lighting & atmospheric fog uniforms
        GLES20.glUniform3f(uSunDir, pal.sunDir.x, pal.sunDir.y, pal.sunDir.z)
        GLES20.glUniform3f(uSunColor, pal.sunColor.r, pal.sunColor.g, pal.sunColor.b)
        GLES20.glUniform3f(uAmbient, pal.ambientColor.r, pal.ambientColor.g, pal.ambientColor.b)
        GLES20.glUniform3f(uFogColor, pal.fogColor.r, pal.fogColor.g, pal.fogColor.b)
        GLES20.glUniform1f(uFogDensity, pal.fogDensity)
        GLES20.glUniform3f(uCamPos, camPosX, camPosY, camPosZ)
        GLES20.glUniform3f(uPlayerLightPos, playerX, playerY + 1.6f, playerZ)

        // Sky dome (unlit, fog disabled by setting density = 0)
        GLES20.glUniform1i(uUnlit, 1)
        GLES20.glUniform1f(uFogDensity, 0f)
        GLES20.glDepthMask(false)
        Math3D.setTransform(modelMatrix, camPosX, -8f, camPosZ)
        drawMesh(skyMesh, modelMatrix, 1f, 1f, 1f, 1f)
        GLES20.glDepthMask(true)
        GLES20.glUniform1f(uFogDensity, pal.fogDensity)
        GLES20.glUniform1i(uUnlit, 0)

        // Ground grid
        Math3D.setTransform(modelMatrix, 0f, 0f, 0f)
        drawMesh(groundMesh, modelMatrix, 1f, 1f, 1f, 1f)

        // Arena low border parapet
        val bh = world.boundsHalf
        drawBox(0f, 0.55f, -bh, bh * 2f + 1.2f, 1.1f, 1.0f, pal.borderColor)
        drawBox(0f, 0.55f, bh, bh * 2f + 1.2f, 1.1f, 1.0f, pal.borderColor)
        drawBox(-bh, 0.55f, 0f, 1.0f, 1.1f, bh * 2f + 1.2f, pal.borderColor)
        drawBox(bh, 0.55f, 0f, 1.0f, 1.1f, bh * 2f + 1.2f, pal.borderColor)

        // World boxes
        for (b in world.boxes) {
            drawBox(b.cx, b.cy, b.cz, b.sx, b.sy, b.sz, b.color)
        }

        // Moving platforms
        for (p in world.platforms) {
            drawBox(p.x, p.y, p.z, p.sx, p.sy, p.sz, p.color)
        }

        // Pillars
        for (p in world.pillars) {
            Math3D.setTransform(modelMatrix, p.x, p.baseY, p.z, sx = p.radius, sy = p.height, sz = p.radius)
            drawMesh(pillarMesh, modelMatrix, p.color.r, p.color.g, p.color.b, 1f)
            drawBox(p.x, p.baseY + p.height + 0.25f, p.z, p.radius * 2.4f, 0.45f, p.radius * 2.4f, p.capColor)
        }

        // Stylized trees
        for (t in world.trees) {
            Math3D.setTransform(modelMatrix, t.x, t.y, t.z, sx = t.scale, sy = t.scale, sz = t.scale)
            drawMesh(treeMesh, modelMatrix, 1f, 1f, 1f, 1f)
        }

        // Floating obelisks
        for (ob in world.obelisks) {
            val bobY = ob.baseY + sin(elapsed * 1.4f + ob.phase) * 0.65f
            val rotY = (elapsed * 16f + ob.phase * 40f) % 360f
            Math3D.setTransform(modelMatrix, ob.x, bobY, ob.z, rotYDeg = rotY, sx = ob.scale, sy = ob.scale * 3.8f, sz = ob.scale)
            drawMesh(boxMesh, modelMatrix, ob.color.r, ob.color.g, ob.color.b, 1f)
            GLES20.glUniform1i(uUnlit, 1)
            Math3D.setTransform(modelMatrix, ob.x, bobY + ob.scale * 2.2f, ob.z, rotYDeg = -rotY * 2f, sx = ob.scale * 1.6f, sy = ob.scale * 1.6f, sz = ob.scale * 1.6f)
            drawMesh(particleMesh, modelMatrix, ob.glowColor.r, ob.glowColor.g, ob.glowColor.b, 0.95f)
            GLES20.glUniform1i(uUnlit, 0)
        }

        // Astrolabe rings in Chapters 3 & 4
        if (world.hasAstrolabe) {
            val ay = if (world.hasRiftCore) 8.5f else 9.0f
            val az = if (world.hasRiftCore) -3f else -2f
            GLES20.glUniform1i(uUnlit, 1)
            Math3D.setTransform(modelMatrix, 0f, ay, az, rotYDeg = elapsed * 14f, rotXDeg = 28f)
            drawMesh(astrolabeOuter, modelMatrix, 1f, 1f, 1f, 1f)
            Math3D.setTransform(modelMatrix, 0f, ay, az, rotYDeg = -elapsed * 22f, rotXDeg = -34f, rotZDeg = elapsed * 9f)
            drawMesh(astrolabeInner, modelMatrix, 1f, 1f, 1f, 1f)
            GLES20.glUniform1i(uUnlit, 0)
        }

        // Chapter 4 Rift Core & sweeping beams
        if (world.hasRiftCore) {
            GLES20.glUniform1i(uUnlit, 1)
            val coreColor = if (world.portal.active) ColorRgba(0.32f, 0.95f, 0.78f) else ColorRgba(1f, 0.55f, 0.24f)
            Math3D.setTransform(modelMatrix, 0f, 3.8f + sin(elapsed * 2f) * 0.45f, -3f, rotYDeg = elapsed * 45f, sx = 1.9f, sy = 1.9f, sz = 1.9f)
            drawMesh(shardMesh, modelMatrix, coreColor.r, coreColor.g, coreColor.b, 1f)
            if (!world.portal.active) {
                for (offset in 0..1) {
                    val ang = beamAngleDeg + offset * 180f
                    val rad = ang * Math3D.DEG_TO_RAD
                    val cx = cos(rad) * 9.5f
                    val cz = -3f + sin(rad) * 9.5f
                    Math3D.setTransform(modelMatrix, cx, 0.85f, cz, rotYDeg = -ang, sx = 16.5f, sy = 0.45f, sz = 0.65f)
                    drawMesh(boxMesh, modelMatrix, 1f, 0.36f, 0.28f, 0.82f)
                }
            }
            GLES20.glUniform1i(uUnlit, 0)
        }

        // Lantern pillars (Ch.2)
        for (l in world.lanterns) {
            drawBox(l.x, l.y + 1.0f, l.z, 0.9f, 2.0f, 0.9f, ColorRgba(0.24f, 0.28f, 0.36f))
            val orbCol = if (l.lit) ColorRgba(1f, 0.85f, 0.32f) else ColorRgba(0.32f, 0.40f, 0.55f)
            GLES20.glUniform1i(uUnlit, if (l.lit) 1 else 0)
            val bob = if (l.lit) sin(elapsed * 3.5f) * 0.14f else 0f
            Math3D.setTransform(modelMatrix, l.x, l.y + 2.55f + bob, l.z, rotYDeg = elapsed * 60f, sx = 1.9f, sy = 2.4f, sz = 1.9f)
            drawMesh(particleMesh, modelMatrix, orbCol.r, orbCol.g, orbCol.b, 1f)
            GLES20.glUniform1i(uUnlit, 0)
        }

        // Tether crystals (Ch.4)
        for (c in world.crystals) {
            if (c.shattered) continue
            val bob = sin(elapsed * 2.5f + c.x) * 0.22f
            GLES20.glUniform1i(uUnlit, 1)
            Math3D.setTransform(modelMatrix, c.x, c.y + bob, c.z, rotYDeg = elapsed * 40f, sx = 1.25f, sy = 1.25f, sz = 1.25f)
            drawMesh(crystalMesh, modelMatrix, 1f, 1f, 1f, 1f)
            GLES20.glUniform1i(uUnlit, 0)
        }

        // Collectible Sun/Astral Shards
        GLES20.glUniform1i(uUnlit, 1)
        for (s in world.shards) {
            if (s.collected) continue
            val bob = sin(elapsed * 3f + s.x) * 0.25f
            Math3D.setTransform(modelMatrix, s.x, s.y + bob, s.z, rotYDeg = elapsed * 75f)
            drawMesh(shardMesh, modelMatrix, 1f, 1f, 1f, 1f)
        }
        GLES20.glUniform1i(uUnlit, 0)

        // Portal
        Math3D.setTransform(modelMatrix, world.portal.x, world.portal.y, world.portal.z)
        drawMesh(portalFrameMesh, modelMatrix, 1f, 1f, 1f, 1f)
        if (world.portal.active) {
            GLES20.glUniform1i(uUnlit, 1)
            val pulseScale = 1f + sin(elapsed * 4.5f) * 0.08f
            Math3D.setTransform(modelMatrix, world.portal.x, world.portal.y + 2.4f, world.portal.z, rotYDeg = elapsed * 25f, sx = pulseScale, sy = pulseScale, sz = 1f)
            drawMesh(portalDiscMesh, modelMatrix, 1f, 1f, 1f, 0.85f)
            GLES20.glUniform1i(uUnlit, 0)
        }

        // Sentinels
        for (sen in world.sentinels) {
            val bob = sin(sen.phase) * 0.28f
            val tintR = if (sen.stunTimer > 0f) 0.35f else 1f
            val tintG = if (sen.stunTimer > 0f) 0.95f else 1f
            val tintB = if (sen.stunTimer > 0f) 0.92f else 1f
            val rotY = elapsed * (if (sen.stunTimer > 0f) 18f else 75f)
            Math3D.setTransform(modelMatrix, sen.currentX, sen.y + bob, sen.currentZ, rotYDeg = rotY)
            drawMesh(sentinelMesh, modelMatrix, tintR, tintG, tintB, 1f)
        }

        // NPCs + floating quest marker diamond
        for (npc in world.npcs) {
            Math3D.setTransform(modelMatrix, npc.x, npc.y, npc.z, rotYDeg = npc.facingYaw)
            val mesh = if (npc.id.startsWith("oren")) orenMesh else lyraMesh
            drawMesh(mesh, modelMatrix, 1f, 1f, 1f, 1f)
            GLES20.glUniform1i(uUnlit, 1)
            val markerBob = sin(elapsed * 3.8f) * 0.16f
            Math3D.setTransform(modelMatrix, npc.x, npc.y + 2.85f + markerBob, npc.z, rotYDeg = elapsed * 90f, sx = 1.2f, sy = 1.8f, sz = 1.2f)
            drawMesh(particleMesh, modelMatrix, 1f, 0.84f, 0.28f, 1f)
            GLES20.glUniform1i(uUnlit, 0)
        }

        // Player traveler hero (subtle bounce when walking)
        val walkBob = if (grounded && (abs(bridge.moveX) > 0.1f || abs(bridge.moveY) > 0.1f)) abs(sin(walkCycle)) * 0.14f else 0f
        val blinkVisible = invulnTimer <= 0f || ((invulnTimer * 16f).toInt() % 2 == 0)
        if (blinkVisible) {
            Math3D.setTransform(modelMatrix, playerX, playerY + walkBob, playerZ, rotYDeg = playerYaw)
            drawMesh(heroMesh, modelMatrix, 1f, 1f, 1f, 1f)
        }

        // Expanding 3D Relic Pulse Ring
        if (pulseTimer > 0f) {
            val progress = 1f - (pulseTimer / 0.65f)
            val scale = 0.9f + progress * 5.8f
            val alpha = (1f - progress).coerceIn(0f, 1f)
            GLES20.glUniform1i(uUnlit, 1)
            Math3D.setTransform(modelMatrix, pulseOriginX, pulseOriginY, pulseOriginZ, sx = scale, sy = 1f, sz = scale)
            drawMesh(pulseRingMesh, modelMatrix, 1f, 1f, 1f, alpha)
            GLES20.glUniform1i(uUnlit, 0)
        }

        // Ambient & burst particles
        GLES20.glUniform1i(uUnlit, 1)
        for (p in particles) {
            val alpha = (1f - (p.life / p.maxLife)).coerceIn(0f, 1f) * 0.85f
            Math3D.setTransform(modelMatrix, p.x, p.y, p.z, rotYDeg = elapsed * 50f, sx = p.size, sy = p.size, sz = p.size)
            drawMesh(particleMesh, modelMatrix, p.color.r, p.color.g, p.color.b, alpha)
        }
        GLES20.glUniform1i(uUnlit, 0)
    }

    private fun drawBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, c: ColorRgba) {
        Math3D.setTransform(modelMatrix, cx, cy, cz, sx = sx, sy = sy, sz = sz)
        drawMesh(boxMesh, modelMatrix, c.r, c.g, c.b, c.a)
    }

    private fun drawMesh(mesh: GlMesh, model: FloatArray, tr: Float, tg: Float, tb: Float, ta: Float) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, model, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0)
        GLES20.glUniform4f(uColorTint, tr, tg, tb, ta)

        val buf = mesh.buffer
        buf.position(0)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, GlMesh.STRIDE_BYTES, buf)

        buf.position(3)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, GlMesh.STRIDE_BYTES, buf)

        buf.position(6)
        GLES20.glEnableVertexAttribArray(aColor)
        GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, GlMesh.STRIDE_BYTES, buf)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    private fun emitHud() {
        val objectiveTitle: String
        val currentCount: Int
        val targetCount: Int
        var targetX = world.portal.x
        var targetZ = world.portal.z

        when (world.chapter) {
            1, 3 -> {
                val collected = world.shards.count { it.collected }
                targetCount = world.shards.size
                currentCount = collected
                if (collected < targetCount) {
                    objectiveTitle = if (world.chapter == 1) "Sun Shards" else "Astral Shards"
                    val nearest = world.shards.filter { !it.collected }
                        .minByOrNull { Math3D.distXZ(playerX, playerZ, it.x, it.z) }
                    if (nearest != null) { targetX = nearest.x; targetZ = nearest.z }
                } else if (!world.portal.active) {
                    objectiveTitle = if (world.chapter == 1) "Speak with Lyra" else "Speak with Oren"
                    world.npcs.firstOrNull()?.let { targetX = it.x; targetZ = it.z }
                } else {
                    objectiveTitle = "Enter the Portal"
                }
            }
            2 -> {
                val lit = world.lanterns.count { it.lit }
                targetCount = world.lanterns.size
                currentCount = lit
                if (lit < targetCount) {
                    objectiveTitle = "Ignite Lanterns"
                    val nearest = world.lanterns.filter { !it.lit }
                        .minByOrNull { Math3D.distXZ(playerX, playerZ, it.x, it.z) }
                    if (nearest != null) { targetX = nearest.x; targetZ = nearest.z }
                } else if (!world.portal.active) {
                    objectiveTitle = "Speak with Lyra"
                    world.npcs.firstOrNull()?.let { targetX = it.x; targetZ = it.z }
                } else {
                    objectiveTitle = "Enter the Portal"
                }
            }
            else -> {
                val shattered = world.crystals.count { it.shattered }
                targetCount = world.crystals.size
                currentCount = shattered
                if (shattered < targetCount) {
                    objectiveTitle = "Shatter Tethers"
                    val nearest = world.crystals.filter { !it.shattered }
                        .minByOrNull { Math3D.distXZ(playerX, playerZ, it.x, it.z) }
                    if (nearest != null) { targetX = nearest.x; targetZ = nearest.z }
                } else if (!world.portal.active) {
                    objectiveTitle = "Speak with Oren"
                    world.npcs.lastOrNull()?.let { targetX = it.x; targetZ = it.z }
                } else {
                    objectiveTitle = "Complete Journey"
                }
            }
        }

        // Contextual prompt
        var promptKind = PromptKind.NONE
        var promptLabel = ""
        var promptTarget = ""
        if (world.portal.active && Math3D.distXZ(playerX, playerZ, world.portal.x, world.portal.z) < 4.4f) {
            promptKind = PromptKind.PORTAL
            promptLabel = if (world.chapter == 4) "Finish Story" else "Enter Portal"
            promptTarget = "portal"
        } else {
            val nearNpc = world.npcs.firstOrNull { Math3D.distXZ(playerX, playerZ, it.x, it.z) < 4.6f }
            if (nearNpc != null) {
                promptKind = PromptKind.TALK
                promptLabel = "Speak · ${nearNpc.name}"
                promptTarget = nearNpc.id
            } else if (world.lanterns.any { !it.lit && Math3D.distXZ(playerX, playerZ, it.x, it.z) < 5.5f }) {
                promptKind = PromptKind.PULSE_LANTERN
                promptLabel = "Pulse Lantern"
            } else if (world.crystals.any { !it.shattered && Math3D.distXZ(playerX, playerZ, it.x, it.z) < 5.8f }) {
                promptKind = PromptKind.PULSE_CRYSTAL
                promptLabel = "Shatter Crystal"
            }
        }

        val relBearing = Math3D.normalizeAngleDeg(
            Math3D.bearingDegXZ(playerX, playerZ, targetX, targetZ) - (180f - camYaw)
        )
        val dist = Math3D.distXZ(playerX, playerZ, targetX, targetZ)

        bridge.onHudSnapshot?.invoke(
            GameHudSnapshot(
                chapter = world.chapter,
                objectiveTitle = objectiveTitle,
                objectiveCurrent = currentCount,
                objectiveTarget = targetCount,
                shardsInChapter = world.shards.count { it.collected },
                health = health,
                maxHealth = maxHealth,
                pulseCooldownFraction = (pulseCooldown / 1.15f).coerceIn(0f, 1f),
                promptKind = promptKind,
                promptLabel = promptLabel,
                promptTargetId = promptTarget,
                compassBearingDeg = relBearing,
                compassDistance = dist,
                playerX = playerX,
                playerZ = playerZ,
                portalActive = world.portal.active,
                hitFlash = hitFlash
            )
        )
    }

    private fun createProgram(vertSrc: String, fragSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, src)
        GLES20.glCompileShader(s)
        return s
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec4 aColor;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec4 vColor;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vNormal = normalize(mat3(uModel[0].xyz, uModel[1].xyz, uModel[2].xyz) * aNormal);
                vColor = aColor;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 uColorTint;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uAmbient;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uCamPos;
            uniform vec3 uPlayerLightPos;
            uniform int uUnlit;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec4 vColor;
            void main() {
                vec4 base = vColor * uColorTint;
                vec3 rgb;
                if (uUnlit == 1) {
                    rgb = base.rgb;
                } else {
                    vec3 n = normalize(vNormal);
                    vec3 ld = normalize(uSunDir);
                    float diff = max(dot(n, ld), 0.0);
                    float hemi = 0.5 + 0.5 * n.y;
                    vec3 toLight = uPlayerLightPos - vWorldPos;
                    float dist = length(toLight);
                    float atten = 1.0 / (1.0 + 0.09 * dist * dist);
                    float pDiff = max(dot(n, normalize(toLight)), 0.0) * atten;
                    vec3 lantern = vec3(1.0, 0.78, 0.36) * pDiff * 0.9;
                    rgb = base.rgb * (uAmbient * (0.7 + 0.5 * hemi) + uSunColor * diff * 0.85 + lantern);
                }
                if (uFogDensity > 0.0001) {
                    float d = length(vWorldPos - uCamPos);
                    float fogFactor = clamp(1.0 - exp(-pow(d * uFogDensity, 1.65)), 0.0, 1.0);
                    rgb = mix(rgb, uFogColor, fogFactor);
                }
                gl_FragColor = vec4(rgb, base.a);
            }
        """
    }
}
