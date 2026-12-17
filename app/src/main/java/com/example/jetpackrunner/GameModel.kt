package com.example.jetpackrunner

import androidx.compose.ui.graphics.Color

/** État général de l'écran de jeu. */
internal enum class GameState { MENU, PLAYING, PAUSED, GAME_OVER }

/** Portail laser : deux barres verticales qui laissent un passage de [gapHeight] à partir de [gapTop]. */
internal class Obstacle(
    var x: Float,
    val gapTop: Float,
    val gapHeight: Float,
    val width: Float
)

internal class Coin(var x: Float, var y: Float)

internal class ShieldOrb(var x: Float, var y: Float)

internal class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val color: Color,
    var radius: Float,
    val gravity: Float = 0f,
    val maxLife: Float = life
)

internal class FloatText(
    var x: Float,
    var y: Float,
    val text: String,
    var life: Float,
    val color: Color
)
