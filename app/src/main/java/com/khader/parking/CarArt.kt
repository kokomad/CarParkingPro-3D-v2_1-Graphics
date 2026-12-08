package com.khader.parking

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Lit mesh: per vertex  x y z | r g b a | nx ny nz  (10 floats). */
data class Mesh3D(
    val vertexBuffer: FloatBuffer,
    val vertexCount: Int,
    val mode: Int
)

/** Textured mesh: per vertex  x y z | u v  (5 floats). */
class TexMesh(val buffer: FloatBuffer, val count: Int)

class MeshBuilder {
    private val d = ArrayList<Float>(8192)

    fun vert(x: Float, y: Float, z: Float, c: FloatArray, nx: Float, ny: Float, nz: Float) {
        d.add(x); d.add(y); d.add(z)
        d.add(c[0]); d.add(c[1]); d.add(c[2]); d.add(if (c.size > 3) c[3] else 1f)
        d.add(nx); d.add(ny); d.add(nz)
    }

    /** Flat triangle. The normal is flipped so it points away from [ref], so winding never matters. */
    fun tri(a: FloatArray, b: FloatArray, c: FloatArray, col: FloatArray, ref: FloatArray) {
        val ux = b[0] - a[0]; val uy = b[1] - a[1]; val uz = b[2] - a[2]
        val vx = c[0] - a[0]; val vy = c[1] - a[1]; val vz = c[2] - a[2]
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz)
        if (len < 1e-7f) return
        nx /= len; ny /= len; nz /= len
        val mx = (a[0] + b[0] + c[0]) / 3f - ref[0]
        val my = (a[1] + b[1] + c[1]) / 3f - ref[1]
        val mz = (a[2] + b[2] + c[2]) / 3f - ref[2]
        if (nx * mx + ny * my + nz * mz < 0f) { nx = -nx; ny = -ny; nz = -nz }
        vert(a[0], a[1], a[2], col, nx, ny, nz)
        vert(b[0], b[1], b[2], col, nx, ny, nz)
        vert(c[0], c[1], c[2], col, nx, ny, nz)
    }

    fun quad(a: FloatArray, b: FloatArray, c: FloatArray, e: FloatArray, col: FloatArray, ref: FloatArray) {
        tri(a, b, c, col, ref)
        tri(a, c, e, col, ref)
    }

    /** Box centred on (x, z), standing on y0. */
    fun box(x: Float, y0: Float, z: Float, w: Float, h: Float, dp: Float, col: FloatArray) {
        val x0 = x - w / 2f; val x1 = x + w / 2f
        val y1 = y0 + h
        val z0 = z - dp / 2f; val z1 = z + dp / 2f
        val ref = floatArrayOf(x, y0 + h / 2f, z)
        fun p(px: Float, py: Float, pz: Float) = floatArrayOf(px, py, pz)
        quad(p(x0, y1, z0), p(x1, y1, z0), p(x1, y1, z1), p(x0, y1, z1), col, ref)
        quad(p(x0, y0, z0), p(x1, y0, z0), p(x1, y0, z1), p(x0, y0, z1), col, ref)
        quad(p(x0, y0, z1), p(x1, y0, z1), p(x1, y1, z1), p(x0, y1, z1), col, ref)
        quad(p(x0, y0, z0), p(x1, y0, z0), p(x1, y1, z0), p(x0, y1, z0), col, ref)
        quad(p(x1, y0, z0), p(x1, y0, z1), p(x1, y1, z1), p(x1, y1, z0), col, ref)
        quad(p(x0, y0, z0), p(x0, y0, z1), p(x0, y1, z1), p(x0, y1, z0), col, ref)
    }

    /**
     * Lofted body: stations are [z, bottomHalfWidth, topHalfWidth, yBottom, yTop],
     * ordered by increasing z. topCol(i) colours the top face of segment i.
     */
    fun loft(
        st: List<FloatArray>,
        side: FloatArray,
        bottom: FloatArray,
        xOff: Float = 0f,
        topCol: (Int) -> FloatArray
    ) {
        fun pt(s: FloatArray, sx: Float, top: Boolean): FloatArray =
            floatArrayOf(xOff + sx * (if (top) s[2] else s[1]), if (top) s[4] else s[3], s[0])

        for (i in 0 until st.size - 1) {
            val a = st[i]
            val b = st[i + 1]
            val ref = floatArrayOf(xOff, (a[3] + a[4] + b[3] + b[4]) / 4f, (a[0] + b[0]) / 2f)
            quad(pt(a, -1f, true), pt(a, 1f, true), pt(b, 1f, true), pt(b, -1f, true), topCol(i), ref)
            quad(pt(a, -1f, false), pt(a, 1f, false), pt(b, 1f, false), pt(b, -1f, false), bottom, ref)
            quad(pt(a, 1f, false), pt(a, 1f, true), pt(b, 1f, true), pt(b, 1f, false), side, ref)
            quad(pt(a, -1f, false), pt(a, -1f, true), pt(b, -1f, true), pt(b, -1f, false), side, ref)
        }
        val f0 = st[0]
        val f1 = st[1]
        quad(
            pt(f0, -1f, false), pt(f0, 1f, false), pt(f0, 1f, true), pt(f0, -1f, true), side,
            floatArrayOf(xOff, (f1[3] + f1[4]) / 2f, f1[0])
        )
        val l0 = st[st.size - 1]
        val l1 = st[st.size - 2]
        quad(
            pt(l0, -1f, false), pt(l0, 1f, false), pt(l0, 1f, true), pt(l0, -1f, true), side,
            floatArrayOf(xOff, (l1[3] + l1[4]) / 2f, l1[0])
        )
    }

    /** Thin decal / raised strip that follows the top surface of [st] between zA and zB. */
    fun stripe(st: List<FloatArray>, zA: Float, zB: Float, x: Float, hw: Float, col: FloatArray, lift: Float) {
        val n = 8
        val pts = ArrayList<FloatArray>()
        for (i in 0..n) {
            val z = zA + (zB - zA) * i / n
            val top = CarArt.topAt(st, z)
            pts.add(floatArrayOf(z, hw, hw, top - 0.01f, top + lift))
        }
        loft(pts, col, col, x) { col }
    }

    /** Cylinder wheel (axis = X) with tyre, sidewalls and a 5-spoke rim. */
    fun wheel(cx: Float, cy: Float, cz: Float, r: Float, w: Float, rim: FloatArray) {
        val seg = 20
        val hw = w / 2f
        val rr = r * 0.62f
        val tire = floatArrayOf(0.05f, 0.05f, 0.06f, 1f)
        val tireSide = floatArrayOf(0.10f, 0.10f, 0.11f, 1f)
        val rimDark = floatArrayOf(rim[0] * 0.40f, rim[1] * 0.40f, rim[2] * 0.40f, 1f)
        val rimLight = floatArrayOf(rim[0], rim[1], rim[2], 1f)
        val tc = floatArrayOf(cx, cy, cz)
        for (i in 0 until seg) {
            val a0 = i.toDouble() / seg * 2.0 * Math.PI
            val a1 = (i + 1).toDouble() / seg * 2.0 * Math.PI
            val c0 = cos(a0).toFloat(); val s0 = sin(a0).toFloat()
            val c1 = cos(a1).toFloat(); val s1 = sin(a1).toFloat()

            // tread
            val yA = cy + c0 * r; val zA = cz + s0 * r
            val yB = cy + c1 * r; val zB = cz + s1 * r
            vert(cx - hw, yA, zA, tire, 0f, c0, s0)
            vert(cx + hw, yA, zA, tire, 0f, c0, s0)
            vert(cx + hw, yB, zB, tire, 0f, c1, s1)
            vert(cx - hw, yA, zA, tire, 0f, c0, s0)
            vert(cx + hw, yB, zB, tire, 0f, c1, s1)
            vert(cx - hw, yB, zB, tire, 0f, c1, s1)

            for (sgn in intArrayOf(-1, 1)) {
                val sx = sgn.toFloat()
                val xs = cx + sx * hw
                val oA = floatArrayOf(xs, yA, zA)
                val oB = floatArrayOf(xs, yB, zB)
                val iA = floatArrayOf(xs, cy + c0 * rr, cz + s0 * rr)
                val iB = floatArrayOf(xs, cy + c1 * rr, cz + s1 * rr)
                // sidewall ring
                vert(iA[0], iA[1], iA[2], tireSide, sx, 0f, 0f)
                vert(oA[0], oA[1], oA[2], tireSide, sx, 0f, 0f)
                vert(oB[0], oB[1], oB[2], tireSide, sx, 0f, 0f)
                vert(iA[0], iA[1], iA[2], tireSide, sx, 0f, 0f)
                vert(oB[0], oB[1], oB[2], tireSide, sx, 0f, 0f)
                vert(iB[0], iB[1], iB[2], tireSide, sx, 0f, 0f)
                // rim disc (slightly proud of the sidewall)
                val xr = xs + sx * 0.006f
                val rc = if (i % 4 < 2) rimLight else rimDark
                vert(xr, tc[1], tc[2], rc, sx, 0f, 0f)
                vert(xr, iA[1], iA[2], rc, sx, 0f, 0f)
                vert(xr, iB[1], iB[2], rc, sx, 0f, 0f)
            }
        }
    }

    fun build(mode: Int): Mesh3D {
        val arr = d.toFloatArray()
        return Mesh3D(CarArt.createFloatBuffer(arr), arr.size / CarArt.STRIDE_FLOATS, mode)
    }
}

object CarArt {

    const val STRIDE_FLOATS = 10
    const val MODEL_COUNT = 8

    val MODEL_NAMES = arrayOf("RUBICON", "KART", "GHOST", "SPYDER", "HELLCAT", "CAMARO", "CHARGER", "FIREBIRD")

    private val DEFAULT_COLORS = arrayOf(
        floatArrayOf(0.98f, 0.78f, 0.05f, 1f),
        floatArrayOf(0.09f, 0.30f, 0.24f, 1f),
        floatArrayOf(0.95f, 0.95f, 0.93f, 1f),
        floatArrayOf(1.00f, 0.80f, 0.02f, 1f),
        floatArrayOf(0.88f, 0.06f, 0.06f, 1f),
        floatArrayOf(0.85f, 0.05f, 0.08f, 1f),
        floatArrayOf(0.04f, 0.04f, 0.05f, 1f),
        floatArrayOf(0.98f, 0.50f, 0.06f, 1f)
    )

    /** per model: radius, width, track (|x| of wheel centre), zFront, zRear */
    private val WHEELS = arrayOf(
        floatArrayOf(0.46f, 0.34f, 0.84f, 1.25f, -1.25f),
        floatArrayOf(0.48f, 0.30f, 0.80f, 1.10f, -1.10f),
        floatArrayOf(0.42f, 0.26f, 0.86f, 1.40f, -1.40f),
        floatArrayOf(0.40f, 0.32f, 0.86f, 1.30f, -1.30f),
        floatArrayOf(0.43f, 0.32f, 0.86f, 1.35f, -1.35f),
        floatArrayOf(0.42f, 0.30f, 0.86f, 1.35f, -1.35f),
        floatArrayOf(0.42f, 0.28f, 0.86f, 1.40f, -1.40f),
        floatArrayOf(0.40f, 0.28f, 0.86f, 1.35f, -1.35f)
    )

    private val RIMS = arrayOf(
        floatArrayOf(0.90f, 0.78f, 0.50f),
        floatArrayOf(0.93f, 0.93f, 0.96f),
        floatArrayOf(0.92f, 0.74f, 0.22f),
        floatArrayOf(0.62f, 0.64f, 0.70f),
        floatArrayOf(0.30f, 0.31f, 0.34f),
        floatArrayOf(0.26f, 0.26f, 0.29f),
        floatArrayOf(0.85f, 0.86f, 0.90f),
        floatArrayOf(0.80f, 0.82f, 0.86f)
    )

    private val GLASS = floatArrayOf(0.10f, 0.14f, 0.19f, 1f)
    private val BLACK = floatArrayOf(0.05f, 0.05f, 0.06f, 1f)
    private val UNDER = floatArrayOf(0.07f, 0.07f, 0.08f, 1f)
    private val CHROME = floatArrayOf(0.80f, 0.82f, 0.86f, 1f)
    private val CHROME_D = floatArrayOf(0.42f, 0.44f, 0.48f, 1f)
    private val LIGHT = floatArrayOf(1.00f, 0.95f, 0.70f, 1f)
    private val RED = floatArrayOf(0.95f, 0.10f, 0.12f, 1f)
    private val GOLD = floatArrayOf(0.88f, 0.69f, 0.18f, 1f)
    private val BEIGE = floatArrayOf(0.93f, 0.84f, 0.60f, 1f)
    private val TAN = floatArrayOf(0.74f, 0.55f, 0.30f, 1f)
    private val SEAT_OR = floatArrayOf(0.80f, 0.45f, 0.14f, 1f)
    private val ORANGE = floatArrayOf(1.00f, 0.55f, 0.10f, 1f)
    private val INTERIOR = floatArrayOf(0.15f, 0.13f, 0.11f, 1f)

    fun createFloatBuffer(data: FloatArray): FloatBuffer {
        return ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(data)
                position(0)
            }
    }

    fun topAt(st: List<FloatArray>, z: Float): Float {
        if (z <= st[0][0]) return st[0][4]
        for (i in 0 until st.size - 1) {
            val a = st[i]
            val b = st[i + 1]
            if (z <= b[0]) {
                val t = (z - a[0]) / (b[0] - a[0])
                return a[4] + (b[4] - a[4]) * t
            }
        }
        return st[st.size - 1][4]
    }

    private fun s(z: Float, bw: Float, tw: Float, y0: Float, y1: Float) = floatArrayOf(z, bw, tw, y0, y1)

    private fun idx(model: Int) = ((model % MODEL_COUNT) + MODEL_COUNT) % MODEL_COUNT

    fun wheelSpec(model: Int): FloatArray = WHEELS[idx(model)]

    // ------------------------------------------------------------------ public builders

    fun buildCarMesh(
        glModeTriangles: Int,
        model: Int = 4,
        r: Float = -1f,
        g: Float = -1f,
        b: Float = -1f,
        withWheels: Boolean = false
    ): Mesh3D {
        val m = idx(model)
        val def = DEFAULT_COLORS[m]
        val body = if (r < 0f) def else floatArrayOf(r, g, b, 1f)
        val mb = MeshBuilder()
        when (m) {
            0 -> jeep(mb, body)
            1 -> kart(mb, body)
            2 -> sedan(mb, body)
            3 -> spyder(mb, body)
            else -> muscle(mb, body, m)
        }
        if (withWheels) {
            val w = WHEELS[m]
            for (sx in floatArrayOf(-1f, 1f)) {
                mb.wheel(sx * w[2], w[0], w[3], w[0], w[1], RIMS[m])
                mb.wheel(sx * w[2], w[0], w[4], w[0], w[1], RIMS[m])
            }
        }
        return mb.build(glModeTriangles)
    }

    fun buildWheelMesh(glModeTriangles: Int, model: Int = 4): Mesh3D {
        val m = idx(model)
        val w = WHEELS[m]
        val mb = MeshBuilder()
        mb.wheel(0f, 0f, 0f, w[0], w[1], RIMS[m])
        return mb.build(glModeTriangles)
    }

    // ------------------------------------------------------------------ models

    private fun jeep(mb: MeshBuilder, body: FloatArray) {
        val st = listOf(
            s(-1.95f, 0.86f, 0.86f, 0.36f, 1.00f),
            s(-1.88f, 0.94f, 0.94f, 0.30f, 1.08f),
            s(-1.50f, 0.94f, 0.94f, 0.30f, 1.08f),
            s(0.10f, 0.94f, 0.94f, 0.30f, 1.08f),
            s(0.30f, 0.92f, 0.92f, 0.30f, 1.00f),
            s(1.85f, 0.88f, 0.88f, 0.30f, 1.02f),
            s(1.97f, 0.84f, 0.84f, 0.38f, 0.94f)
        )
        mb.loft(st, body, UNDER) { i -> if (i == 2) INTERIOR else body }
        // open tub rails
        mb.box(-0.88f, 1.08f, -0.70f, 0.12f, 0.30f, 1.60f, body)
        mb.box(0.88f, 1.08f, -0.70f, 0.12f, 0.30f, 1.60f, body)
        mb.box(0f, 1.08f, -1.82f, 1.88f, 0.30f, 0.14f, body)
        // seats
        mb.box(-0.40f, 1.10f, -0.50f, 0.55f, 0.28f, 0.55f, TAN)
        mb.box(0.40f, 1.10f, -0.50f, 0.55f, 0.28f, 0.55f, TAN)
        mb.box(-0.40f, 1.30f, -0.82f, 0.55f, 0.55f, 0.14f, TAN)
        mb.box(0.40f, 1.30f, -0.82f, 0.55f, 0.55f, 0.14f, TAN)
        mb.box(0f, 1.10f, -1.35f, 1.40f, 0.25f, 0.45f, TAN)
        // windshield
        mb.box(-0.80f, 1.00f, 0.42f, 0.09f, 0.85f, 0.09f, body)
        mb.box(0.80f, 1.00f, 0.42f, 0.09f, 0.85f, 0.09f, body)
        mb.box(0f, 1.80f, 0.42f, 1.70f, 0.09f, 0.09f, body)
        mb.box(0f, 1.00f, 0.44f, 1.50f, 0.80f, 0.03f, GLASS)
        // roll bar
        mb.box(-0.80f, 1.08f, -0.35f, 0.08f, 0.95f, 0.08f, BLACK)
        mb.box(0.80f, 1.08f, -0.35f, 0.08f, 0.95f, 0.08f, BLACK)
        mb.box(0f, 2.00f, -0.35f, 1.68f, 0.08f, 0.08f, BLACK)
        mb.box(-0.80f, 1.95f, -0.98f, 0.08f, 0.08f, 1.30f, BLACK)
        mb.box(0.80f, 1.95f, -0.98f, 0.08f, 0.08f, 1.30f, BLACK)
        mb.box(-0.80f, 1.08f, -1.62f, 0.08f, 0.90f, 0.08f, BLACK)
        mb.box(0.80f, 1.08f, -1.62f, 0.08f, 0.90f, 0.08f, BLACK)
        // fender flares
        for (sx in floatArrayOf(-0.96f, 0.96f)) {
            mb.box(sx, 0.92f, 1.25f, 0.22f, 0.13f, 1.10f, BLACK)
            mb.box(sx, 0.92f, -1.25f, 0.22f, 0.13f, 1.10f, BLACK)
        }
        // bumpers, grille, lights
        mb.box(0f, 0.30f, 2.02f, 2.00f, 0.28f, 0.26f, BEIGE)
        mb.box(0f, 0.30f, -1.97f, 1.90f, 0.24f, 0.18f, BEIGE)
        mb.box(0f, 0.60f, 1.99f, 0.95f, 0.46f, 0.06f, BLACK)
        mb.box(-0.62f, 0.78f, 1.97f, 0.28f, 0.28f, 0.10f, body)
        mb.box(0.62f, 0.78f, 1.97f, 0.28f, 0.28f, 0.10f, body)
        mb.box(-0.62f, 0.52f, 2.00f, 0.10f, 0.10f, 0.05f, ORANGE)
        mb.box(0.62f, 0.52f, 2.00f, 0.10f, 0.10f, 0.05f, ORANGE)
        mb.box(-0.78f, 0.70f, -1.96f, 0.14f, 0.30f, 0.05f, RED)
        mb.box(0.78f, 0.70f, -1.96f, 0.14f, 0.30f, 0.05f, RED)
    }

    private fun kart(mb: MeshBuilder, body: FloatArray) {
        val st = listOf(
            s(-1.70f, 0.36f, 0.32f, 0.38f, 0.66f),
            s(-1.45f, 0.74f, 0.70f, 0.30f, 0.86f),
            s(-0.20f, 0.84f, 0.80f, 0.30f, 0.92f),
            s(0.95f, 0.80f, 0.76f, 0.30f, 0.86f),
            s(1.55f, 0.56f, 0.50f, 0.34f, 0.64f),
            s(1.70f, 0.40f, 0.34f, 0.38f, 0.54f)
        )
        mb.loft(st, body, UNDER) { i -> if (i == 1 || i == 2) TAN else body }
        // seat
        mb.box(0f, 0.92f, -0.55f, 1.30f, 0.60f, 0.20f, SEAT_OR)
        mb.box(0f, 0.92f, -0.15f, 1.30f, 0.18f, 0.70f, SEAT_OR)
        mb.box(0f, 0.92f, 0.72f, 1.50f, 0.38f, 0.25f, body)
        // steering wheel
        mb.box(0f, 1.20f, 0.45f, 0.50f, 0.05f, 0.06f, ORANGE)
        mb.box(0f, 1.20f, 0.45f, 0.06f, 0.05f, 0.40f, ORANGE)
        // orange side trim
        mb.box(-0.84f, 0.50f, -0.25f, 0.06f, 0.07f, 2.30f, ORANGE)
        mb.box(0.84f, 0.50f, -0.25f, 0.06f, 0.07f, 2.30f, ORANGE)
        // fenders
        for (sx in floatArrayOf(-0.84f, 0.84f)) {
            mb.box(sx, 0.98f, 1.10f, 0.30f, 0.06f, 0.90f, body)
            mb.box(sx, 0.98f, -1.10f, 0.30f, 0.06f, 0.90f, body)
        }
        mb.box(-0.52f, 0.62f, 1.62f, 0.26f, 0.26f, 0.12f, CHROME)
        mb.box(0.52f, 0.62f, 1.62f, 0.26f, 0.26f, 0.12f, CHROME)
        mb.box(-0.30f, 0.50f, -1.68f, 0.16f, 0.12f, 0.05f, RED)
        mb.box(0.30f, 0.50f, -1.68f, 0.16f, 0.12f, 0.05f, RED)
    }

    private fun sedan(mb: MeshBuilder, body: FloatArray) {
        val st = listOf(
            s(-2.12f, 0.80f, 0.76f, 0.34f, 1.02f),
            s(-2.00f, 0.94f, 0.90f, 0.30f, 1.12f),
            s(-0.50f, 0.95f, 0.92f, 0.30f, 1.16f),
            s(1.00f, 0.95f, 0.90f, 0.30f, 1.16f),
            s(1.95f, 0.92f, 0.84f, 0.34f, 1.12f),
            s(2.12f, 0.84f, 0.76f, 0.42f, 0.98f)
        )
        mb.loft(st, body, UNDER) { body }
        val cab = listOf(
            s(-1.60f, 0.86f, 0.72f, 1.10f, 1.16f),
            s(-1.20f, 0.88f, 0.70f, 1.10f, 1.74f),
            s(-0.10f, 0.90f, 0.74f, 1.10f, 1.80f),
            s(0.55f, 0.90f, 0.72f, 1.10f, 1.74f),
            s(1.20f, 0.92f, 0.78f, 1.10f, 1.18f)
        )
        mb.loft(cab, GLASS, UNDER) { i -> if (i == 0 || i == 3) GLASS else body }
        // gold details
        mb.stripe(st, 1.00f, 2.00f, 0f, 0.52f, GOLD, 0.02f)
        mb.box(-0.97f, 0.30f, 0f, 0.08f, 0.14f, 3.40f, GOLD)
        mb.box(0.97f, 0.30f, 0f, 0.08f, 0.14f, 3.40f, GOLD)
        mb.box(0f, 0.34f, 2.06f, 1.80f, 0.30f, 0.14f, GOLD)
        mb.box(0f, 0.34f, -2.06f, 1.70f, 0.22f, 0.12f, GOLD)
        mb.box(0f, 0.62f, 2.08f, 0.66f, 0.52f, 0.04f, BLACK)
        mb.box(0f, 0.62f, 2.11f, 0.62f, 0.50f, 0.05f, GOLD)
        mb.box(-0.64f, 0.72f, 2.08f, 0.40f, 0.14f, 0.05f, LIGHT)
        mb.box(0.64f, 0.72f, 2.08f, 0.40f, 0.14f, 0.05f, LIGHT)
        mb.box(-0.70f, 0.72f, -2.12f, 0.40f, 0.12f, 0.05f, RED)
        mb.box(0.70f, 0.72f, -2.12f, 0.40f, 0.12f, 0.05f, RED)
        mb.box(-1.02f, 1.12f, 0.62f, 0.12f, 0.12f, 0.20f, GOLD)
        mb.box(1.02f, 1.12f, 0.62f, 0.12f, 0.12f, 0.20f, GOLD)
        mb.box(0f, 1.16f, 1.95f, 0.06f, 0.14f, 0.12f, GOLD)
    }

    private fun spyder(mb: MeshBuilder, body: FloatArray) {
        val st = listOf(
            s(-2.12f, 0.74f, 0.68f, 0.34f, 0.80f),
            s(-1.90f, 0.95f, 0.88f, 0.28f, 0.95f),
            s(-1.20f, 0.95f, 0.88f, 0.28f, 1.00f),
            s(-0.70f, 0.95f, 0.86f, 0.28f, 0.98f),
            s(0.35f, 0.92f, 0.80f, 0.28f, 0.92f),
            s(1.00f, 0.90f, 0.78f, 0.28f, 0.78f),
            s(1.90f, 0.80f, 0.64f, 0.28f, 0.52f),
            s(2.12f, 0.70f, 0.56f, 0.32f, 0.44f)
        )
        mb.loft(st, body, UNDER) { i -> if (i == 3) INTERIOR else body }
        val ws = listOf(
            s(0.30f, 0.76f, 0.70f, 0.90f, 1.24f),
            s(1.02f, 0.84f, 0.78f, 0.76f, 0.80f)
        )
        mb.loft(ws, GLASS, UNDER) { GLASS }
        mb.box(-0.38f, 0.92f, -0.15f, 0.50f, 0.30f, 0.60f, BLACK)
        mb.box(0.38f, 0.92f, -0.15f, 0.50f, 0.30f, 0.60f, BLACK)
        mb.box(-0.38f, 0.92f, -0.50f, 0.50f, 0.55f, 0.14f, BLACK)
        mb.box(0.38f, 0.92f, -0.50f, 0.50f, 0.55f, 0.14f, BLACK)
        mb.box(-0.95f, 0.45f, -0.40f, 0.07f, 0.30f, 1.10f, BLACK)
        mb.box(0.95f, 0.45f, -0.40f, 0.07f, 0.30f, 1.10f, BLACK)
        mb.box(-0.90f, 1.00f, 0.30f, 0.14f, 0.12f, 0.20f, body)
        mb.box(0.90f, 1.00f, 0.30f, 0.14f, 0.12f, 0.20f, body)
        mb.box(0f, 0.28f, -2.10f, 1.20f, 0.18f, 0.10f, BLACK)
        mb.box(-0.55f, 0.58f, -2.11f, 0.40f, 0.08f, 0.04f, RED)
        mb.box(0.55f, 0.58f, -2.11f, 0.40f, 0.08f, 0.04f, RED)
        mb.box(0f, 0.36f, 2.10f, 1.30f, 0.16f, 0.05f, BLACK)
        mb.box(0f, 0.28f, 2.06f, 1.50f, 0.06f, 0.12f, BLACK)
        mb.box(-0.55f, 0.46f, 2.09f, 0.40f, 0.07f, 0.04f, BLACK)
        mb.box(0.55f, 0.46f, 2.09f, 0.40f, 0.07f, 0.04f, BLACK)
        mb.box(-0.50f, 0.50f, 2.10f, 0.30f, 0.03f, 0.03f, LIGHT)
        mb.box(0.50f, 0.50f, 2.10f, 0.30f, 0.03f, 0.03f, LIGHT)
    }

    /** 4 = Hellcat, 5 = Camaro, 6 = Charger, 7 = Firebird */
    private fun muscle(mb: MeshBuilder, body: FloatArray, variant: Int) {
        val st = listOf(
            s(-2.12f, 0.80f, 0.76f, 0.34f, 0.98f),
            s(-2.00f, 0.94f, 0.91f, 0.28f, 1.04f),
            s(-1.20f, 0.95f, 0.92f, 0.28f, 1.06f),
            s(0.40f, 0.95f, 0.92f, 0.28f, 1.04f),
            s(1.00f, 0.95f, 0.91f, 0.28f, 0.98f),
            s(1.90f, 0.93f, 0.88f, 0.30f, 0.86f),
            s(2.12f, 0.86f, 0.80f, 0.36f, 0.74f)
        )
        mb.loft(st, body, UNDER) { body }

        val rearZ: Float
        val roofY: Float
        when (variant) {
            4 -> { rearZ = -1.55f; roofY = 1.50f }
            5 -> { rearZ = -1.45f; roofY = 1.46f }
            6 -> { rearZ = -1.95f; roofY = 1.50f }
            else -> { rearZ = -1.50f; roofY = 1.44f }
        }
        val roofCol = if (variant == 6) BLACK else body
        val cab = listOf(
            s(rearZ, 0.84f, 0.66f, 0.94f, 1.06f),
            s(rearZ + 0.50f, 0.86f, 0.68f, 0.94f, roofY),
            s(-0.20f, 0.86f, 0.70f, 0.94f, roofY + 0.06f),
            s(0.30f, 0.86f, 0.70f, 0.94f, roofY),
            s(1.10f, 0.88f, 0.76f, 0.94f, 1.00f)
        )
        mb.loft(cab, GLASS, UNDER) { i -> if (i == 0 || i == 3) GLASS else roofCol }

        when (variant) {
            4 -> {
                for (sx in floatArrayOf(-0.21f, 0.21f)) {
                    mb.stripe(st, 1.10f, 2.04f, sx, 0.11f, BLACK, 0.02f)
                    mb.stripe(cab, -1.00f, 0.20f, sx, 0.11f, BLACK, 0.02f)
                    mb.stripe(st, -2.05f, -1.55f, sx, 0.11f, BLACK, 0.02f)
                }
                mb.box(0f, 1.06f, -1.95f, 1.70f, 0.06f, 0.45f, BLACK)
                mb.box(-0.60f, 1.00f, -1.95f, 0.08f, 0.08f, 0.12f, BLACK)
                mb.box(0.60f, 1.00f, -1.95f, 0.08f, 0.08f, 0.12f, BLACK)
                mb.box(0f, 0.28f, 2.08f, 1.80f, 0.08f, 0.14f, BLACK)
                mb.box(0f, 0.46f, 2.10f, 1.20f, 0.30f, 0.05f, BLACK)
                mb.box(-0.62f, 0.70f, 2.08f, 0.40f, 0.12f, 0.05f, LIGHT)
                mb.box(0.62f, 0.70f, 2.08f, 0.40f, 0.12f, 0.05f, LIGHT)
                mb.box(0f, 0.78f, -2.12f, 1.50f, 0.14f, 0.05f, RED)
            }
            5 -> {
                mb.stripe(st, 1.10f, 2.04f, 0f, 0.52f, BLACK, 0.02f)
                mb.box(0f, 0.44f, 2.10f, 1.40f, 0.32f, 0.05f, BLACK)
                mb.box(0f, 0.28f, 2.08f, 1.80f, 0.08f, 0.14f, BLACK)
                mb.box(-0.60f, 0.68f, 2.09f, 0.38f, 0.07f, 0.04f, floatArrayOf(0.70f, 0.85f, 1.00f, 1f))
                mb.box(0.60f, 0.68f, 2.09f, 0.38f, 0.07f, 0.04f, floatArrayOf(0.70f, 0.85f, 1.00f, 1f))
                mb.box(-0.62f, 0.80f, -2.12f, 0.50f, 0.10f, 0.05f, RED)
                mb.box(0.62f, 0.80f, -2.12f, 0.50f, 0.10f, 0.05f, RED)
                mb.box(0f, 1.04f, -2.00f, 1.60f, 0.05f, 0.28f, BLACK)
            }
            6 -> {
                mb.box(0f, 0.34f, 2.10f, 1.96f, 0.18f, 0.14f, CHROME)
                mb.box(0f, 0.34f, -2.10f, 1.96f, 0.18f, 0.12f, CHROME)
                mb.box(0f, 0.54f, 2.10f, 1.20f, 0.26f, 0.05f, CHROME_D)
                for (sx in floatArrayOf(-0.52f, 0.52f)) {
                    mb.box(sx, 0.64f, 2.09f, 0.62f, 0.26f, 0.04f, CHROME)
                }
                for (sx in floatArrayOf(-0.40f, -0.64f, 0.40f, 0.64f)) {
                    mb.box(sx, 0.69f, 2.11f, 0.18f, 0.18f, 0.03f, LIGHT)
                }
                // blown engine
                mb.box(0f, 0.93f, 1.30f, 0.52f, 0.20f, 0.52f, CHROME)
                mb.box(0f, 1.13f, 1.30f, 0.42f, 0.20f, 0.42f, CHROME_D)
                for (sx in floatArrayOf(-0.14f, 0f, 0.14f)) {
                    mb.box(sx, 1.33f, 1.30f, 0.10f, 0.10f, 0.34f, CHROME)
                }
                mb.box(-0.55f, 0.78f, -2.12f, 0.50f, 0.14f, 0.05f, RED)
                mb.box(0.55f, 0.78f, -2.12f, 0.50f, 0.14f, 0.05f, RED)
            }
            else -> {
                for (sx in floatArrayOf(-0.30f, 0.30f)) {
                    mb.stripe(st, 1.00f, 1.90f, sx, 0.12f, CHROME_D, 0.06f)
                }
                for (sx in floatArrayOf(-0.62f, 0.62f)) {
                    mb.box(sx, 0.60f, 2.10f, 0.34f, 0.34f, 0.05f, CHROME)
                    mb.box(sx, 0.66f, 2.12f, 0.20f, 0.20f, 0.03f, LIGHT)
                }
                mb.box(0f, 0.52f, 2.10f, 0.72f, 0.28f, 0.05f, BLACK)
                mb.box(-0.60f, 0.80f, -2.12f, 0.50f, 0.12f, 0.05f, RED)
                mb.box(0.60f, 0.80f, -2.12f, 0.50f, 0.12f, 0.05f, RED)
            }
        }
    }
}
