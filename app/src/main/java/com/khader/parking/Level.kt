package com.khader.parking

data class LevelSpec3D(
    val levelNumber: Int,
    val name: String,
    val floorIndex: Int,
    val startX: Float,
    val startZ: Float,
    val startYawDeg: Float,
    val targetSpot: GameView.ParkingSpot,
    val obstacles: List<GameView.ObstacleCar>,
    val barriers: List<GameView.BarrierItem> = emptyList(),
    val parTimeSec: Float = 45f
)

object Level {

    val levels: List<LevelSpec3D> = listOf(
        LevelSpec3D(
            levelNumber = 1,
            name = "الاصطفاف العمودي الأساسي",
            floorIndex = 1,
            startX = 0f,
            startZ = -11f,
            startYawDeg = 0f,
            targetSpot = GameView.ParkingSpot(x = 3.2f, z = -1.2f, yawDeg = 0f),
            obstacles = listOf(
                GameView.ObstacleCar(-3.2f, 4.0f, 0f, 0.85f, 0.28f, 0.28f),
                GameView.ObstacleCar(3.2f, 4.0f, 0f, 0.90f, 0.55f, 0.18f),
                GameView.ObstacleCar(-3.2f, -1.2f, 0f, 0.45f, 0.48f, 0.55f),
                GameView.ObstacleCar(-3.2f, -6.4f, 0f, 0.82f, 0.25f, 0.35f),
                GameView.ObstacleCar(3.2f, -6.4f, 0f, 0.25f, 0.72f, 0.52f)
            ),
            barriers = listOf(
                GameView.BarrierItem(0f, 8.5f, 0f),
                GameView.BarrierItem(-6.5f, 8.5f, 0f),
                GameView.BarrierItem(6.5f, 8.5f, 0f)
            ),
            parTimeSec = 40f
        ),
        LevelSpec3D(
            levelNumber = 2,
            name = "ممر الموقف الضيق",
            floorIndex = 2,
            startX = -7.5f,
            startZ = -9.5f,
            startYawDeg = 90f,
            targetSpot = GameView.ParkingSpot(x = 0f, z = 5.5f, yawDeg = 0f),
            obstacles = listOf(
                GameView.ObstacleCar(-3.1f, 5.5f, 0f, 0.88f, 0.30f, 0.28f),
                GameView.ObstacleCar(3.1f, 5.5f, 0f, 0.92f, 0.72f, 0.18f),
                GameView.ObstacleCar(-6.0f, 0.5f, 90f, 0.52f, 0.35f, 0.78f),
                GameView.ObstacleCar(5.5f, 0.5f, 90f, 0.85f, 0.25f, 0.25f)
            ),
            barriers = listOf(
                GameView.BarrierItem(-3.2f, -4.0f, 0f),
                GameView.BarrierItem(3.2f, -4.0f, 0f)
            ),
            parTimeSec = 50f
        ),
        LevelSpec3D(
            levelNumber = 3,
            name = "مناورة الرجوع للخلف",
            floorIndex = 3,
            startX = 2.5f,
            startZ = -10.5f,
            startYawDeg = 0f,
            targetSpot = GameView.ParkingSpot(x = -4.2f, z = 4.5f, yawDeg = 90f),
            obstacles = listOf(
                GameView.ObstacleCar(-4.2f, 0.2f, 90f, 0.85f, 0.28f, 0.28f),
                GameView.ObstacleCar(-4.2f, 8.8f, 90f, 0.30f, 0.65f, 0.85f),
                GameView.ObstacleCar(2.8f, 2.2f, 0f, 0.90f, 0.52f, 0.20f),
                GameView.ObstacleCar(6.5f, -3.5f, 0f, 0.55f, 0.58f, 0.62f)
            ),
            barriers = listOf(
                GameView.BarrierItem(-8.2f, 4.5f, 90f)
            ),
            parTimeSec = 60f
        ),
        LevelSpec3D(
            levelNumber = 4,
            name = "الاصطفاف الموازي الاحترافي",
            floorIndex = 4,
            startX = -2.8f,
            startZ = -11.0f,
            startYawDeg = 0f,
            targetSpot = GameView.ParkingSpot(x = 3.5f, z = 1.0f, yawDeg = 0f),
            obstacles = listOf(
                GameView.ObstacleCar(3.5f, 6.4f, 0f, 0.86f, 0.26f, 0.26f),
                GameView.ObstacleCar(3.5f, -4.4f, 0f, 0.28f, 0.68f, 0.82f),
                GameView.ObstacleCar(-5.2f, 2.0f, 0f, 0.92f, 0.62f, 0.18f),
                GameView.ObstacleCar(-5.2f, -4.0f, 0f, 0.45f, 0.48f, 0.55f)
            ),
            barriers = listOf(
                GameView.BarrierItem(6.2f, 1.0f, 90f),
                GameView.BarrierItem(6.2f, 5.5f, 90f),
                GameView.BarrierItem(6.2f, -3.5f, 90f)
            ),
            parTimeSec = 65f
        )
    )

    fun applyLevel(gameView: GameView, levelNumber: Int): LevelSpec3D {
        val spec = levels.firstOrNull { it.levelNumber == levelNumber } ?: levels.first()
        val floor = Floors.byIndex(spec.floorIndex)
        gameView.obstacles = spec.obstacles
        gameView.barriers = spec.barriers
        gameView.targetSpot = spec.targetSpot
        gameView.currentFloor = floor
        gameView.currentLevelSpec = spec
        gameView.resetLevel(
            startX = spec.startX,
            startZ = spec.startZ,
            startYaw = spec.startYawDeg
        )
        return spec
    }
}
