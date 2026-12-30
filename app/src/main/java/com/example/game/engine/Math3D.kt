package com.example.game.engine

import android.opengl.Matrix
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sqrt

object Math3D {
    const val RAD_TO_DEG = (180.0 / PI).toFloat()
    const val DEG_TO_RAD = (PI / 180.0).toFloat()

    fun clamp(v: Float, minV: Float, maxV: Float): Float =
        when {
            v < minV -> minV
            v > maxV -> maxV
            else -> v
        }

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun normalizeAngleDeg(deg: Float): Float {
        var a = deg % 360f
        if (a > 180f) a -= 360f
        if (a < -180f) a += 360f
        return a
    }

    fun dampAngleDeg(current: Float, target: Float, factor: Float): Float {
        val diff = normalizeAngleDeg(target - current)
        return current + diff * clamp(factor, 0f, 1f)
    }

    fun distXZ(ax: Float, az: Float, bx: Float, bz: Float): Float {
        val dx = bx - ax
        val dz = bz - az
        return sqrt(dx * dx + dz * dz)
    }

    fun bearingDegXZ(fromX: Float, fromZ: Float, toX: Float, toZ: Float): Float =
        atan2(toX - fromX, toZ - fromZ) * RAD_TO_DEG

    fun setTransform(
        out: FloatArray,
        tx: Float,
        ty: Float,
        tz: Float,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        rotZDeg: Float = 0f,
        sx: Float = 1f,
        sy: Float = 1f,
        sz: Float = 1f
    ) {
        Matrix.setIdentityM(out, 0)
        Matrix.translateM(out, 0, tx, ty, tz)
        if (rotYDeg != 0f) Matrix.rotateM(out, 0, rotYDeg, 0f, 1f, 0f)
        if (rotXDeg != 0f) Matrix.rotateM(out, 0, rotXDeg, 1f, 0f, 0f)
        if (rotZDeg != 0f) Matrix.rotateM(out, 0, rotZDeg, 0f, 0f, 1f)
        if (sx != 1f || sy != 1f || sz != 1f) Matrix.scaleM(out, 0, sx, sy, sz)
    }
}
