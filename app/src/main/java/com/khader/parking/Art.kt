package com.khader.parking

object Art {

    private fun col(r: Float, g: Float, b: Float, a: Float = 1f) = floatArrayOf(r, g, b, a)

    /** Glowing bay outline + inner pad + a "P" mark on the floor. Local +Z is the bay's long axis. */
    fun buildTargetSpotMesh(glModeTriangles: Int, w: Float, d: Float, r: Float, g: Float, b: Float): Mesh3D {
        val mb = MeshBuilder()
        val bar = 0.14f
        val h = 0.08f
        val hw = w / 2f
        val hd = d / 2f
        val c = col(r, g, b)
        mb.box(0f, 0.01f, hd - bar / 2f, w, h, bar, c)
        mb.box(0f, 0.01f, -hd + bar / 2f, w, h, bar, c)
        mb.box(-hw + bar / 2f, 0.01f, 0f, bar, h, d, c)
        mb.box(hw - bar / 2f, 0.01f, 0f, bar, h, d, c)
        mb.box(0f, 0.005f, 0f, w - bar * 2f, 0.02f, d - bar * 2f, col(r * 0.7f, g * 0.7f, b * 0.7f, 0.40f))

        // "P" (readable from behind the car, i.e. looking along +Z)
        val pc = col(r, g, b, 0.85f)
        mb.box(0.30f, 0.016f, 0f, 0.14f, 0.02f, 1.10f, pc)
        mb.box(0f, 0.016f, 0.48f, 0.74f, 0.02f, 0.14f, pc)
        mb.box(0f, 0.016f, 0.02f, 0.74f, 0.02f, 0.14f, pc)
        mb.box(-0.30f, 0.016f, 0.25f, 0.14f, 0.02f, 0.60f, pc)
        return mb.build(glModeTriangles)
    }

    /** Hazard barrier: yellow block with dark warning stripes. */
    fun buildBarrierMesh(glModeTriangles: Int, length: Float = 3.2f): Mesh3D {
        val mb = MeshBuilder()
        val yellow = col(0.96f, 0.76f, 0.10f)
        val dark = col(0.10f, 0.11f, 0.14f)
        val white = col(0.92f, 0.92f, 0.90f)
        mb.box(0f, 0f, 0f, length, 0.65f, 0.45f, yellow)
        mb.box(0f, 0.65f, 0f, length * 0.96f, 0.06f, 0.36f, white)
        val n = 4
        for (i in 0 until n) {
            val x = -length / 2f + length * (i + 0.5f) / n
            mb.box(x, 0.02f, 0f, length / (n * 2.2f), 0.60f, 0.47f, dark)
        }
        return mb.build(glModeTriangles)
    }

    fun buildCarShadowMesh(glModeTriangles: Int, w: Float = 2.15f, d: Float = 4.55f): Mesh3D {
        val mb = MeshBuilder()
        mb.box(0f, 0.004f, 0f, w, 0.012f, d, col(0.02f, 0.03f, 0.04f, 0.60f))
        return mb.build(glModeTriangles)
    }

    /** Low kerb wall around the arena, topped with a glowing accent strip. */
    fun buildWallsMesh(glModeTriangles: Int, half: Float, r: Float, g: Float, b: Float): Mesh3D {
        val mb = MeshBuilder()
        val base = col(0.20f, 0.22f, 0.27f)
        val accent = col(r, g, b)
        val e = half + 2.7f
        val len = e * 2f + 0.6f
        mb.box(0f, 0f, e, len, 0.55f, 0.6f, base)
        mb.box(0f, 0f, -e, len, 0.55f, 0.6f, base)
        mb.box(e, 0f, 0f, 0.6f, 0.55f, len, base)
        mb.box(-e, 0f, 0f, 0.6f, 0.55f, len, base)
        mb.box(0f, 0.55f, e - 0.18f, len, 0.06f, 0.14f, accent)
        mb.box(0f, 0.55f, -e + 0.18f, len, 0.06f, 0.14f, accent)
        mb.box(e - 0.18f, 0.55f, 0f, 0.14f, 0.06f, len, accent)
        mb.box(-e + 0.18f, 0.55f, 0f, 0.14f, 0.06f, len, accent)
        return mb.build(glModeTriangles)
    }

    /** Ground plane at y = 0 with UVs repeating every [tile] world units. */
    fun buildGroundMesh(half: Float, tile: Float): TexMesh {
        fun v(x: Float, z: Float) = floatArrayOf(x, 0f, z, x / tile, z / tile)
        val pts = listOf(
            v(-half, -half), v(half, -half), v(half, half),
            v(-half, -half), v(half, half), v(-half, half)
        )
        val arr = FloatArray(pts.size * 5)
        var k = 0
        for (p in pts) for (f in p) arr[k++] = f
        return TexMesh(CarArt.createFloatBuffer(arr), pts.size)
    }

    /** Screen-space quad (NDC) used for the backdrop panorama. */
    fun buildBackdropMesh(yBottom: Float, yTop: Float): TexMesh {
        fun v(x: Float, y: Float, u: Float, t: Float) = floatArrayOf(x, y, 0f, u, t)
        val pts = listOf(
            v(-1f, yBottom, 0f, 0f), v(1f, yBottom, 1f, 0f), v(1f, yTop, 1f, 1f),
            v(-1f, yBottom, 0f, 0f), v(1f, yTop, 1f, 1f), v(-1f, yTop, 0f, 1f)
        )
        val arr = FloatArray(pts.size * 5)
        var k = 0
        for (p in pts) for (f in p) arr[k++] = f
        return TexMesh(CarArt.createFloatBuffer(arr), pts.size)
    }
}
