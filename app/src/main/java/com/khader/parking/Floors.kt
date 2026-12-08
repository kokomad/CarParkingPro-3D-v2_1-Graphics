package com.khader.parking

/**
 * backdrop: 0 = dark grain panorama, 1 = winter mountains.
 * groundTint multiplies the stone texture; bdTint multiplies the backdrop; bg* is the fog / clear colour.
 */
data class FloorSpec3D(
    val floorIndex: Int,
    val title: String,
    val arenaHalfSize: Float = 22f,
    val bgR: Float = 0.08f,
    val bgG: Float = 0.10f,
    val bgB: Float = 0.14f,
    val spotColorR: Float = 0.18f,
    val spotColorG: Float = 0.88f,
    val spotColorB: Float = 0.45f,
    val groundTintR: Float = 0.62f,
    val groundTintG: Float = 0.68f,
    val groundTintB: Float = 0.78f,
    val backdrop: Int = 0,
    val bdTintR: Float = 1f,
    val bdTintG: Float = 1f,
    val bdTintB: Float = 1f,
    val tile: Float = 9f
)

object Floors {

    val allFloors: List<FloorSpec3D> = listOf(
        FloorSpec3D(
            floorIndex = 1,
            title = "الطابق 1 — الموقف المفتوح",
            arenaHalfSize = 22f,
            bgR = 0.08f, bgG = 0.10f, bgB = 0.14f,
            spotColorR = 0.18f, spotColorG = 0.88f, spotColorB = 0.45f,
            groundTintR = 0.62f, groundTintG = 0.68f, groundTintB = 0.78f,
            backdrop = 0
        ),
        FloorSpec3D(
            floorIndex = 2,
            title = "الطابق 2 — الساحة الضيقة",
            arenaHalfSize = 20f,
            bgR = 0.05f, bgG = 0.11f, bgB = 0.14f,
            spotColorR = 0.20f, spotColorG = 0.84f, spotColorB = 0.96f,
            groundTintR = 0.42f, groundTintG = 0.72f, groundTintB = 0.80f,
            backdrop = 0,
            bdTintR = 0.70f, bdTintG = 1.00f, bdTintB = 1.10f
        ),
        FloorSpec3D(
            floorIndex = 3,
            title = "الطابق 3 — تحدي الرجوع للخلف",
            arenaHalfSize = 22f,
            bgR = 0.13f, bgG = 0.09f, bgB = 0.07f,
            spotColorR = 0.98f, spotColorG = 0.78f, spotColorB = 0.18f,
            groundTintR = 0.86f, groundTintG = 0.66f, groundTintB = 0.46f,
            backdrop = 0,
            bdTintR = 1.15f, bdTintG = 0.85f, bdTintB = 0.65f
        ),
        FloorSpec3D(
            floorIndex = 4,
            title = "الطابق 4 — الاصطفاف الموازي الاحترافي",
            arenaHalfSize = 22f,
            bgR = 0.72f, bgG = 0.84f, bgB = 0.95f,
            spotColorR = 0.12f, spotColorG = 0.78f, spotColorB = 0.52f,
            groundTintR = 1.45f, groundTintG = 1.58f, groundTintB = 1.70f,
            backdrop = 1
        )
    )

    fun byIndex(index: Int): FloorSpec3D {
        return allFloors.firstOrNull { it.floorIndex == index } ?: allFloors.first()
    }
}
