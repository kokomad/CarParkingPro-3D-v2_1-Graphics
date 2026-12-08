package com.khader.parking

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var gameView: GameView
    private var currentLevelNumber = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableImmersiveMode()
        gameView = GameView(this)
        setContentView(gameView)
        loadLevel(currentLevelNumber)
    }

    fun loadLevel(levelNum: Int) {
        val total = Level.levels.size
        currentLevelNumber = if (levelNum > total) 1 else levelNum.coerceAtLeast(1)
        val spec = Level.applyLevel(gameView, currentLevelNumber)

        gameView.onResetRequested = {
            Level.applyLevel(gameView, currentLevelNumber)
        }
        gameView.onNextLevelRequested = {
            loadLevel(currentLevelNumber + 1)
        }
        gameView.onLevelCompleted = {
            gameView.postDelayed({
                loadLevel(currentLevelNumber + 1)
            }, 1500L)
        }
        title = "Car Parking Pro 3D - Level ${spec.levelNumber}: ${spec.name}"
    }

    override fun onResume() {
        super.onResume()
        enableImmersiveMode()
        if (::gameView.isInitialized) {
            gameView.onResume()
            if (gameView.soundEnabled) {
                gameView.sfx.startEngine()
            }
        }
    }

    override fun onPause() {
        if (::gameView.isInitialized) {
            gameView.sfx.stopEngine()
            gameView.sfx.skid(0f)
            gameView.onPause()
        }
        super.onPause()
    }

    override fun onDestroy() {
        if (::gameView.isInitialized) {
            gameView.sfx.release()
        }
        super.onDestroy()
    }

    private fun enableImmersiveMode() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        )
    }
}
