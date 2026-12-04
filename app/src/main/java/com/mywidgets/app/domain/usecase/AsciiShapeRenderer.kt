package com.mywidgets.app.domain.usecase

import com.mywidgets.app.domain.model.AsciiShape
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Renders 3D ASCII-art shapes rotating forward and slightly diagonally
 * using a compact 20x9 character buffer + Z-buffer.
 */
object AsciiShapeRenderer {

    private const val WIDTH = 20
    private const val HEIGHT = 9
    private const val RAMP = " .:-=+*#%@"

    private val charBufferTL = ThreadLocal.withInitial { CharArray(WIDTH * HEIGHT) }
    private val zBufferTL = ThreadLocal.withInitial { FloatArray(WIDTH * HEIGHT) }

    fun render(
        shape: AsciiShape,
        angleRad: Float,
        diceFace: Int = 6
    ): String {
        val chars = charBufferTL.get()!!.apply { fill(' ') }
        val zBuf = zBufferTL.get()!!.apply { fill(-999f) }

        // Forward + slight diagonal rotation
        val rx = angleRad * 0.85f + 0.35f
        val ry = angleRad * 1.15f + 0.28f
        val rz = angleRad * 0.45f

        val cosX = cos(rx); val sinX = sin(rx)
        val cosY = cos(ry); val sinY = sin(ry)
        val cosZ = cos(rz); val sinZ = sin(rz)

        fun plotPoint(px: Float, py: Float, pz: Float, nx: Float, ny: Float, nz: Float, chOverride: Char? = null) {
            // Rotate X
            val y1 = py * cosX - pz * sinX
            val z1 = py * sinX + pz * cosX
            val ny1 = ny * cosX - nz * sinX
            val nz1 = ny * sinX + nz * cosX

            // Rotate Y
            val x2 = px * cosY + z1 * sinY
            val z2 = -px * sinY + z1 * cosY
            val nx2 = nx * cosY + nz1 * sinY
            val nz2 = -nx * sinY + nz1 * cosY

            // Rotate Z
            val x3 = x2 * cosZ - y1 * sinZ
            val y3 = x2 * sinZ + y1 * cosZ
            val nx3 = nx2 * cosZ - ny1 * sinZ
            val ny3 = nx2 * sinZ + ny1 * cosZ

            val dist = 3.2f
            val ooz = 1f / (dist + z2)
            val sx = (WIDTH / 2f + x3 * ooz * 14.5f).toInt()
            val sy = (HEIGHT / 2f - y3 * ooz * 7.0f).toInt()
            if (sx !in 0 until WIDTH || sy !in 0 until HEIGHT) return

            val idx = sy * WIDTH + sx
            if (ooz > zBuf[idx]) {
                zBuf[idx] = ooz
                if (chOverride != null) {
                    chars[idx] = chOverride
                } else {
                    // Light from front-top-left
                    val lum = (nx3 * -0.4f + ny3 * 0.5f - nz2 * 0.77f).coerceIn(0.05f, 0.99f)
                    val rampIdx = (lum * (RAMP.length - 1)).toInt().coerceIn(1, RAMP.length - 1)
                    chars[idx] = RAMP[rampIdx]
                }
            }
        }

        when (shape) {
            AsciiShape.CIRCLE -> renderSphere(0.95f, ::plotPoint)
            AsciiShape.CUBE -> renderBox(0.85f, 0.85f, 0.85f, ::plotPoint, isDice = false, diceFace = 0)
            AsciiShape.DICE -> renderBox(0.85f, 0.85f, 0.85f, ::plotPoint, isDice = true, diceFace = diceFace)
            AsciiShape.CHOCOLATE -> renderChocolate(::plotPoint)
            AsciiShape.TRIANGLE -> renderPyramid(::plotPoint)
            AsciiShape.RHOMBUS -> renderOctahedron(::plotPoint)
            AsciiShape.TRAPEZOID -> renderTrapezoidPrism(::plotPoint)
        }

        return buildString(WIDTH * HEIGHT + HEIGHT) {
            for (y in 0 until HEIGHT) {
                val start = y * WIDTH
                append(chars, start, WIDTH)
                if (y < HEIGHT - 1) append('\n')
            }
        }
    }

    /**
     * Returns rotation angles aligned so that the requested dice face (1..6)
     * faces straight toward the viewer.
     */
    fun targetAngleForDiceFace(face: Int): Triple<Float, Float, Float> {
        return when (face) {
            1 -> Triple(0f, 0f, 0f)
            2 -> Triple(0f, -(PI / 2).toFloat(), 0f)
            3 -> Triple((PI / 2).toFloat(), 0f, 0f)
            4 -> Triple(-(PI / 2).toFloat(), 0f, 0f)
            5 -> Triple(0f, (PI / 2).toFloat(), 0f)
            else -> Triple(0f, PI.toFloat(), 0f)
        }
    }

    /**
     * Renders dice face-on cleanly when holding the rolled result.
     */
    fun renderDiceFaceOn(face: Int): String {
        val (tx, ty, tz) = targetAngleForDiceFace(face)
        val chars = charBufferTL.get()!!.apply { fill(' ') }
        val zBuf = zBufferTL.get()!!.apply { fill(-999f) }
        val cosX = cos(tx); val sinX = sin(tx)
        val cosY = cos(ty); val sinY = sin(ty)
        val cosZ = cos(tz); val sinZ = sin(tz)

        renderBox(0.88f, 0.88f, 0.88f, { px, py, pz, nx, ny, nz, ch ->
            val y1 = py * cosX - pz * sinX
            val z1 = py * sinX + pz * cosX
            val ny1 = ny * cosX - nz * sinX
            val nz1 = ny * sinX + nz * cosX
            val x2 = px * cosY + z1 * sinY
            val z2 = -px * sinY + z1 * cosY
            val nx2 = nx * cosY + nz1 * sinY
            val nz2 = -nx * sinY + nz1 * cosY
            val x3 = x2 * cosZ - y1 * sinZ
            val y3 = x2 * sinZ + y1 * cosZ
            val nx3 = nx2 * cosZ - ny1 * sinZ
            val ny3 = nx2 * sinZ + ny1 * cosZ
            val ooz = 1f / (3.1f + z2)
            val sx = (WIDTH / 2f + x3 * ooz * 14.5f).toInt()
            val sy = (HEIGHT / 2f - y3 * ooz * 7.0f).toInt()
            if (sx in 0 until WIDTH && sy in 0 until HEIGHT) {
                val idx = sy * WIDTH + sx
                if (ooz > zBuf[idx]) {
                    zBuf[idx] = ooz
                    if (ch != null) {
                        chars[idx] = ch
                    } else {
                        val lum = (nx3 * -0.2f + ny3 * 0.3f - nz2 * 0.85f).coerceIn(0.15f, 0.99f)
                        chars[idx] = RAMP[(lum * (RAMP.length - 1)).toInt().coerceIn(1, RAMP.length - 1)]
                    }
                }
            }
        }, isDice = true, diceFace = face)

        return buildString(WIDTH * HEIGHT + HEIGHT) {
            for (y in 0 until HEIGHT) {
                append(chars, y * WIDTH, WIDTH)
                if (y < HEIGHT - 1) append('\n')
            }
        }
    }

    private inline fun renderSphere(
        r: Float,
        plot: (Float, Float, Float, Float, Float, Float, Char?) -> Unit
    ) {
        var phi = 0f
        while (phi < PI.toFloat()) {
            var theta = 0f
            val sinPhi = sin(phi)
            val cosPhi = cos(phi)
            while (theta < (2 * PI).toFloat()) {
                val nx = sinPhi * cos(theta)
                val ny = cosPhi
                val nz = sinPhi * sin(theta)
                plot(r * nx, r * ny, r * nz, nx, ny, nz, null)
                theta += 0.22f
            }
            phi += 0.18f
        }
    }

    private inline fun renderBox(
        hx: Float, hy: Float, hz: Float,
        plot: (Float, Float, Float, Float, Float, Float, Char?) -> Unit,
        isDice: Boolean,
        diceFace: Int
    ) {
        val step = 0.14f
        var u = -1f
        while (u <= 1f) {
            var v = -1f
            while (v <= 1f) {
                // Front (face 1)
                plot(u * hx, v * hy, -hz, 0f, 0f, -1f, if (isDice && isPip(1, u, v)) '●' else null)
                // Back (face 6)
                plot(u * hx, v * hy, hz, 0f, 0f, 1f, if (isDice && isPip(6, u, v)) '●' else null)
                // Left (face 5)
                plot(-hx, v * hy, u * hz, -1f, 0f, 0f, if (isDice && isPip(5, u, v)) '●' else null)
                // Right (face 2)
                plot(hx, v * hy, u * hz, 1f, 0f, 0f, if (isDice && isPip(2, u, v)) '●' else null)
                // Top (face 3)
                plot(u * hx, hy, v * hz, 0f, 1f, 0f, if (isDice && isPip(3, u, v)) '●' else null)
                // Bottom (face 4)
                plot(u * hx, -hy, v * hz, 0f, -1f, 0f, if (isDice && isPip(4, u, v)) '●' else null)
                v += step
            }
            u += step
        }
    }

    private fun isPip(face: Int, u: Float, v: Float): Boolean {
        val r = 0.20f
        fun near(cx: Float, cy: Float) = abs(u - cx) < r && abs(v - cy) < r
        return when (face) {
            1 -> near(0f, 0f)
            2 -> near(-0.45f, -0.45f) || near(0.45f, 0.45f)
            3 -> near(-0.48f, -0.48f) || near(0f, 0f) || near(0.48f, 0.48f)
            4 -> near(-0.45f, -0.45f) || near(0.45f, -0.45f) || near(-0.45f, 0.45f) || near(0.45f, 0.45f)
            5 -> near(-0.48f, -0.48f) || near(0.48f, -0.48f) || near(0f, 0f) || near(-0.48f, 0.48f) || near(0.48f, 0.48f)
            6 -> near(-0.45f, -0.52f) || near(0.45f, -0.52f) || near(-0.45f, 0f) || near(0.45f, 0f) || near(-0.45f, 0.52f) || near(0.45f, 0.52f)
            else -> false
        }
    }

    private inline fun renderChocolate(plot: (Float, Float, Float, Float, Float, Float, Char?) -> Unit) {
        val step = 0.12f
        var u = -1f
        while (u <= 1f) {
            var v = -1f
            while (v <= 1f) {
                val isGroove = abs(u) < 0.11f || abs(v) < 0.11f
                val ch = if (isGroove) '·' else null
                val hz = if (isGroove) 0.18f else 0.28f
                plot(u * 0.95f, v * 0.72f, -hz, 0f, 0f, -1f, ch)
                plot(u * 0.95f, v * 0.72f, hz, 0f, 0f, 1f, ch)
                v += step
            }
            u += step
        }
        // Thin sides
        var s = -1f
        while (s <= 1f) {
            var z = -0.28f
            while (z <= 0.28f) {
                plot(s * 0.95f, 0.72f, z, 0f, 1f, 0f, null)
                plot(s * 0.95f, -0.72f, z, 0f, -1f, 0f, null)
                plot(0.95f, s * 0.72f, z, 1f, 0f, 0f, null)
                plot(-0.95f, s * 0.72f, z, -1f, 0f, 0f, null)
                z += 0.14f
            }
            s += 0.14f
        }
    }

    private inline fun renderPyramid(plot: (Float, Float, Float, Float, Float, Float, Char?) -> Unit) {
        val step = 0.12f
        var y = -0.9f
        while (y <= 0.9f) {
            val scale = (0.9f - y) / 1.8f * 1.05f
            var t = -scale
            while (t <= scale) {
                plot(t, y, -scale, 0f, 0.45f, -0.89f, null)
                plot(t, y, scale, 0f, 0.45f, 0.89f, null)
                plot(-scale, y, t, -0.89f, 0.45f, 0f, null)
                plot(scale, y, t, 0.89f, 0.45f, 0f, null)
                t += step
            }
            y += step
        }
    }

    private inline fun renderOctahedron(plot: (Float, Float, Float, Float, Float, Float, Char?) -> Unit) {
        val step = 0.13f
        var u = 0f
        while (u <= 1f) {
            var v = 0f
            while (v <= 1f - u) {
                val w = 1f - u - v
                val inv = 1f / sqrt(3f)
                val sxList = listOf(-1f, 1f)
                for (sx in sxList) {
                    for (sy in sxList) {
                        for (sz in sxList) {
                            plot(sx * u * 1.05f, sy * v * 1.15f, sz * w * 1.05f, sx * inv, sy * inv, sz * inv, null)
                        }
                    }
                }
                v += step
            }
            u += step
        }
    }

    private inline fun renderTrapezoidPrism(plot: (Float, Float, Float, Float, Float, Float, Char?) -> Unit) {
        val step = 0.13f
        var y = -0.75f
        while (y <= 0.75f) {
            val tNorm = (y + 0.75f) / 1.5f
            val halfW = 1.05f - tNorm * 0.48f
            var x = -halfW
            while (x <= halfW) {
                plot(x, y, -0.45f, 0f, 0f, -1f, null)
                plot(x, y, 0.45f, 0f, 0f, 1f, null)
                x += step
            }
            var z = -0.45f
            while (z <= 0.45f) {
                plot(-halfW, y, z, -0.92f, 0.38f, 0f, null)
                plot(halfW, y, z, 0.92f, 0.38f, 0f, null)
                z += step
            }
            y += step
        }
    }
}
