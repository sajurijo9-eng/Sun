package com.example.game.engine

import com.example.game.model.ColorRgba
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved vertex layout: [px, py, pz, nx, ny, nz, r, g, b, a] (10 floats = 40 bytes per vertex).
 */
class GlMesh(data: FloatArray) {
    val vertexCount: Int = data.size / FLOATS_PER_VERTEX
    val buffer: FloatBuffer = ByteBuffer.allocateDirect(data.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(data)
            position(0)
        }

    companion object {
        const val FLOATS_PER_VERTEX = 10
        const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4
    }
}

class MeshBuilder {
    private val out = ArrayList<Float>(1024)

    fun build(): GlMesh {
        val arr = FloatArray(out.size)
        for (i in out.indices) arr[i] = out[i]
        return GlMesh(arr)
    }

    private fun pushVert(
        px: Float, py: Float, pz: Float,
        nx: Float, ny: Float, nz: Float,
        c: ColorRgba
    ) {
        out.add(px); out.add(py); out.add(pz)
        out.add(nx); out.add(ny); out.add(nz)
        out.add(c.r); out.add(c.g); out.add(c.b); out.add(c.a)
    }

    fun addTri(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        color: ColorRgba,
        customNormal: Triple<Float, Float, Float>? = null
    ) {
        val nx: Float
        val ny: Float
        val nz: Float
        if (customNormal != null) {
            nx = customNormal.first; ny = customNormal.second; nz = customNormal.third
        } else {
            val ux = bx - ax; val uy = by - ay; val uz = bz - az
            val vx = cx - ax; val vy = cy - ay; val vz = cz - az
            var cxn = uy * vz - uz * vy
            var cyn = uz * vx - ux * vz
            var czn = ux * vy - uy * vx
            val len = sqrt(cxn * cxn + cyn * cyn + czn * czn).coerceAtLeast(1e-5f)
            cxn /= len; cyn /= len; czn /= len
            nx = cxn; ny = cyn; nz = czn
        }
        pushVert(ax, ay, az, nx, ny, nz, color)
        pushVert(bx, by, bz, nx, ny, nz, color)
        pushVert(cx, cy, cz, nx, ny, nz, color)
    }

    fun addQuad(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float,
        color: ColorRgba
    ) {
        addTri(ax, ay, az, bx, by, bz, cx, cy, cz, color)
        addTri(ax, ay, az, cx, cy, cz, dx, dy, dz, color)
    }

    fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, c: ColorRgba) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz
        val topTint = ColorRgba((c.r * 1.12f).coerceAtMost(1f), (c.g * 1.12f).coerceAtMost(1f), (c.b * 1.1f).coerceAtMost(1f), c.a)
        val botTint = ColorRgba(c.r * 0.65f, c.g * 0.65f, c.b * 0.7f, c.a)
        // +Z
        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, c)
        // -Z
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, c)
        // +X
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, c)
        // -X
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, c)
        // +Y
        addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, topTint)
        // -Y
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, botTint)
    }

    fun addCylinder(
        cx: Float, baseY: Float, cz: Float,
        radiusBottom: Float, radiusTop: Float,
        height: Float, segments: Int, c: ColorRgba
    ) {
        val topY = baseY + height
        val step = (2.0 * PI / segments)
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val cos0 = cos(a0).toFloat(); val sin0 = sin(a0).toFloat()
            val cos1 = cos(a1).toFloat(); val sin1 = sin(a1).toFloat()
            val x0b = cx + cos0 * radiusBottom; val z0b = cz + sin0 * radiusBottom
            val x1b = cx + cos1 * radiusBottom; val z1b = cz + sin1 * radiusBottom
            val x0t = cx + cos0 * radiusTop; val z0t = cz + sin0 * radiusTop
            val x1t = cx + cos1 * radiusTop; val z1t = cz + sin1 * radiusTop

            addQuad(x0b, baseY, z0b, x1b, baseY, z1b, x1t, topY, z1t, x0t, topY, z0t, c)
            if (radiusTop > 0.001f) {
                addTri(cx, topY, cz, x1t, topY, z1t, x0t, topY, z0t,
                    ColorRgba((c.r * 1.12f).coerceAtMost(1f), (c.g * 1.12f).coerceAtMost(1f), (c.b * 1.1f).coerceAtMost(1f), c.a),
                    Triple(0f, 1f, 0f))
            }
        }
    }

    fun addOctahedron(cx: Float, cy: Float, cz: Float, rx: Float, ry: Float, rz: Float, c: ColorRgba) {
        val top = Triple(cx, cy + ry, cz)
        val bot = Triple(cx, cy - ry, cz)
        val p0 = Triple(cx + rx, cy, cz)
        val p1 = Triple(cx, cy, cz + rz)
        val p2 = Triple(cx - rx, cy, cz)
        val p3 = Triple(cx, cy, cz - rz)
        val bright = ColorRgba((c.r * 1.2f).coerceAtMost(1f), (c.g * 1.2f).coerceAtMost(1f), (c.b * 1.15f).coerceAtMost(1f), c.a)
        val dark = ColorRgba(c.r * 0.78f, c.g * 0.78f, c.b * 0.85f, c.a)

        addTri(top.first, top.second, top.third, p1.first, p1.second, p1.third, p0.first, p0.second, p0.third, bright)
        addTri(top.first, top.second, top.third, p2.first, p2.second, p2.third, p1.first, p1.second, p1.third, c)
        addTri(top.first, top.second, top.third, p3.first, p3.second, p3.third, p2.first, p2.second, p2.third, bright)
        addTri(top.first, top.second, top.third, p0.first, p0.second, p0.third, p3.first, p3.second, p3.third, c)

        addTri(bot.first, bot.second, bot.third, p0.first, p0.second, p0.third, p1.first, p1.second, p1.third, dark)
        addTri(bot.first, bot.second, bot.third, p1.first, p1.second, p1.third, p2.first, p2.second, p2.third, c)
        addTri(bot.first, bot.second, bot.third, p2.first, p2.second, p2.third, p3.first, p3.second, p3.third, dark)
        addTri(bot.first, bot.second, bot.third, p3.first, p3.second, p3.third, p0.first, p0.second, p0.third, c)
    }

    fun addTorusRing(
        majorR: Float, minorR: Float,
        majorSegs: Int, minorSegs: Int,
        c: ColorRgba
    ) {
        val mStep = 2.0 * PI / majorSegs
        val nStep = 2.0 * PI / minorSegs
        for (i in 0 until majorSegs) {
            val u0 = i * mStep
            val u1 = (i + 1) * mStep
            for (j in 0 until minorSegs) {
                val v0 = j * nStep
                val v1 = (j + 1) * nStep
                val p00 = torusPt(majorR, minorR, u0, v0)
                val p10 = torusPt(majorR, minorR, u1, v0)
                val p11 = torusPt(majorR, minorR, u1, v1)
                val p01 = torusPt(majorR, minorR, u0, v1)
                addQuad(
                    p00.first, p00.second, p00.third,
                    p10.first, p10.second, p10.third,
                    p11.first, p11.second, p11.third,
                    p01.first, p01.second, p01.third,
                    c
                )
            }
        }
    }

    private fun torusPt(majorR: Float, minorR: Float, u: Double, v: Double): Triple<Float, Float, Float> {
        val cosU = cos(u).toFloat()
        val sinU = sin(u).toFloat()
        val cosV = cos(v).toFloat()
        val sinV = sin(v).toFloat()
        val r = majorR + minorR * cosV
        return Triple(r * cosU, r * sinU, minorR * sinV)
    }

    companion object {
        fun createGroundGrid(halfSize: Float, tiles: Int, colA: ColorRgba, colB: ColorRgba): GlMesh {
            val mb = MeshBuilder()
            val step = (halfSize * 2f) / tiles
            for (ix in 0 until tiles) {
                for (iz in 0 until tiles) {
                    val x0 = -halfSize + ix * step
                    val z0 = -halfSize + iz * step
                    val x1 = x0 + step
                    val z1 = z0 + step
                    val checker = (ix + iz) % 2 == 0
                    val base = if (checker) colA else colB
                    // Slight warm-to-cool center radial modulation for rich floor readability
                    val d = sqrt(((x0 + x1) * 0.5f) * ((x0 + x1) * 0.5f) + ((z0 + z1) * 0.5f) * ((z0 + z1) * 0.5f)) / halfSize
                    val shade = (1.06f - d * 0.16f).coerceIn(0.75f, 1.1f)
                    val col = ColorRgba(
                        (base.r * shade).coerceAtMost(1f),
                        (base.g * shade).coerceAtMost(1f),
                        (base.b * shade).coerceAtMost(1f),
                        1f
                    )
                    mb.addTri(x0, 0f, z1, x1, 0f, z1, x1, 0f, z0, col, Triple(0f, 1f, 0f))
                    mb.addTri(x0, 0f, z1, x1, 0f, z0, x0, 0f, z0, col, Triple(0f, 1f, 0f))
                }
            }
            return mb.build()
        }

        fun createUnitBox(color: ColorRgba = ColorRgba(1f, 1f, 1f, 1f)): GlMesh {
            val mb = MeshBuilder()
            mb.addBox(0f, 0f, 0f, 1f, 1f, 1f, color)
            return mb.build()
        }

        fun createShardMesh(color: ColorRgba): GlMesh {
            val mb = MeshBuilder()
            mb.addOctahedron(0f, 0f, 0f, 0.36f, 0.78f, 0.36f, color)
            mb.addTorusRing(0.58f, 0.045f, 16, 6, ColorRgba(1f, 0.92f, 0.65f, 0.95f))
            return mb.build()
        }

        fun createCrystalMesh(color: ColorRgba): GlMesh {
            val mb = MeshBuilder()
            mb.addOctahedron(0f, 0.9f, 0f, 0.48f, 1.05f, 0.48f, color)
            mb.addCylinder(0f, 0f, 0f, 0.62f, 0.48f, 0.35f, 6, ColorRgba(0.16f, 0.19f, 0.28f, 1f))
            return mb.build()
        }

        fun createPortalMesh(glow: ColorRgba): GlMesh {
            val mb = MeshBuilder()
            val stone = ColorRgba(0.24f, 0.25f, 0.32f, 1f)
            val gold = ColorRgba(0.95f, 0.74f, 0.28f, 1f)
            mb.addBox(-1.9f, 2.3f, 0f, 0.9f, 4.6f, 1.0f, stone)
            mb.addBox(1.9f, 2.3f, 0f, 0.9f, 4.6f, 1.0f, stone)
            mb.addBox(0f, 4.85f, 0f, 5.1f, 0.9f, 1.2f, stone)
            mb.addBox(0f, 0.15f, 0f, 5.4f, 0.3f, 2.2f, gold)
            mb.addTorusRing(1.65f, 0.16f, 24, 6, gold)
            // Inner glowing disc rendered separately via billboard/plane if active
            mb.addBox(0f, 2.4f, 0f, 0.1f, 0.1f, 0.1f, glow)
            return mb.build()
        }

        fun createPortalCoreDisc(glow: ColorRgba): GlMesh {
            val mb = MeshBuilder()
            mb.addOctahedron(0f, 0f, 0f, 1.48f, 2.15f, 0.12f, glow)
            return mb.build()
        }

        fun createPulseRing(glow: ColorRgba): GlMesh {
            val mb = MeshBuilder()
            val ring = MeshBuilder()
            val segs = 32
            val inner = 0.84f
            val outer = 1.0f
            for (i in 0 until segs) {
                val a0 = i * 2.0 * PI / segs
                val a1 = (i + 1) * 2.0 * PI / segs
                val c0 = cos(a0).toFloat(); val s0 = sin(a0).toFloat()
                val c1 = cos(a1).toFloat(); val s1 = sin(a1).toFloat()
                ring.addQuad(
                    c0 * inner, 0.08f, s0 * inner,
                    c0 * outer, 0.08f, s0 * outer,
                    c1 * outer, 0.08f, s1 * outer,
                    c1 * inner, 0.08f, s1 * inner,
                    glow
                )
            }
            return ring.build()
        }

        fun createHumanoidMesh(cloak: ColorRgba, accent: ColorRgba, skin: ColorRgba): GlMesh {
            val mb = MeshBuilder()
            // Boots / legs
            mb.addBox(-0.18f, 0.38f, 0f, 0.22f, 0.72f, 0.24f, ColorRgba(0.14f, 0.15f, 0.22f, 1f))
            mb.addBox(0.18f, 0.38f, 0f, 0.22f, 0.72f, 0.24f, ColorRgba(0.14f, 0.15f, 0.22f, 1f))
            // Torso tunic & cloak mantle
            mb.addBox(0f, 1.06f, 0f, 0.62f, 0.72f, 0.38f, cloak)
            mb.addBox(0f, 0.92f, -0.22f, 0.68f, 0.92f, 0.14f, ColorRgba(cloak.r * 0.8f, cloak.g * 0.8f, cloak.b * 0.88f, 1f))
            // Shoulder scarf / mantle accent
            mb.addBox(0f, 1.38f, 0f, 0.74f, 0.18f, 0.46f, accent)
            // Head & hood/hair
            mb.addBox(0f, 1.72f, 0.02f, 0.42f, 0.44f, 0.4f, skin)
            mb.addBox(0f, 1.88f, -0.02f, 0.50f, 0.24f, 0.48f, cloak)
            // Glowing lantern at hip/back
            mb.addOctahedron(0.32f, 1.05f, -0.26f, 0.14f, 0.20f, 0.14f, ColorRgba(1f, 0.84f, 0.35f, 1f))
            return mb.build()
        }

        fun createSentinelMesh(): GlMesh {
            val mb = MeshBuilder()
            val dark = ColorRgba(0.14f, 0.15f, 0.24f, 1f)
            val rim = ColorRgba(0.95f, 0.36f, 0.32f, 1f)
            mb.addOctahedron(0f, 1.3f, 0f, 0.7f, 1.15f, 0.7f, dark)
            mb.addTorusRing(0.95f, 0.09f, 16, 6, rim)
            mb.addBox(0f, 1.35f, 0.58f, 0.42f, 0.22f, 0.25f, rim)
            return mb.build()
        }

        fun createTreeMesh(foliage: ColorRgba): GlMesh {
            val mb = MeshBuilder()
            mb.addCylinder(0f, 0f, 0f, 0.26f, 0.16f, 1.5f, 6, ColorRgba(0.32f, 0.22f, 0.16f, 1f))
            mb.addCylinder(0f, 1.25f, 0f, 1.15f, 0.05f, 2.1f, 7, foliage)
            val hi = ColorRgba((foliage.r * 1.18f).coerceAtMost(1f), (foliage.g * 1.18f).coerceAtMost(1f), (foliage.b * 1.12f).coerceAtMost(1f), 1f)
            mb.addCylinder(0f, 2.35f, 0f, 0.85f, 0.03f, 1.8f, 7, hi)
            return mb.build()
        }

        fun createAstrolabeRing(radius: Float, color: ColorRgba): GlMesh {
            val mb = MeshBuilder()
            mb.addTorusRing(radius, 0.14f, 36, 6, color)
            return mb.build()
        }

        fun createSkyDome(top: ColorRgba, horizon: ColorRgba): GlMesh {
            val mb = MeshBuilder()
            val latSegs = 8
            val lonSegs = 16
            val radius = 120f
            for (i in 0 until latSegs) {
                val t0 = i.toFloat() / latSegs
                val t1 = (i + 1).toFloat() / latSegs
                val phi0 = (-0.15f + t0 * 0.65f) * PI.toFloat()
                val phi1 = (-0.15f + t1 * 0.65f) * PI.toFloat()
                val c0 = blend(horizon, top, t0)
                val c1 = blend(horizon, top, t1)
                for (j in 0 until lonSegs) {
                    val th0 = (j.toFloat() / lonSegs) * 2f * PI.toFloat()
                    val th1 = ((j + 1).toFloat() / lonSegs) * 2f * PI.toFloat()
                    val ax = cos(phi0) * cos(th0) * radius; val ay = sin(phi0) * radius; val az = cos(phi0) * sin(th0) * radius
                    val bx = cos(phi0) * cos(th1) * radius; val by = sin(phi0) * radius; val bz = cos(phi0) * sin(th1) * radius
                    val cx = cos(phi1) * cos(th1) * radius; val cy = sin(phi1) * radius; val cz = cos(phi1) * sin(th1) * radius
                    val dx = cos(phi1) * cos(th0) * radius; val dy = sin(phi1) * radius; val dz = cos(phi1) * sin(th0) * radius
                    // Inward-facing triangles (rendered with unlit flag)
                    mb.addTri(ax, ay, az, cx, cy, cz, bx, by, bz, c0, Triple(0f, 1f, 0f))
                    mb.addTri(ax, ay, az, dx, dy, dz, cx, cy, cz, c1, Triple(0f, 1f, 0f))
                }
            }
            return mb.build()
        }

        private fun blend(a: ColorRgba, b: ColorRgba, t: Float): ColorRgba = ColorRgba(
            a.r + (b.r - a.r) * t,
            a.g + (b.g - a.g) * t,
            a.b + (b.b - a.b) * t,
            1f
        )
    }
}
