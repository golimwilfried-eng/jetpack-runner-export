package com.example.jetpackrunner

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/** Actions qui déclenchent un changement d'état : boutons, bouton Retour, cycle de vie. */
internal enum class GameAction { START, PAUSE, RESUME, RESTART, GAME_OVER, MENU, BACK, BACKGROUND }

/**
 * Règles numériques du jeu, sans dépendance Android, pour pouvoir être testées sur la JVM.
 *
 * Toutes les distances sont en « unités de conception » u = largeurEcran / 360.
 * Les fonctions qui rendent des pixels multiplient par u.
 */
internal object GameRules {
    const val DESIGN_WIDTH = 360f

    // Physique (unités de conception par seconde)
    const val GRAVITY = 2100f
    const val THRUST = 4000f
    const val MAX_FALL = 1250f
    const val MAX_RISE = 900f

    // Héros
    const val PLAYER_RADIUS = 16f
    const val PLAYER_X_FRACTION = 0.22f
    const val HITBOX_FACTOR = 0.72f
    const val BOUND_FACTOR = 0.9f

    // Portails laser
    const val OBSTACLE_WIDTH = 16f
    const val OBSTACLE_SPAWN_OFFSET = 40f
    const val FIRST_OBSTACLE_RUN = 260f
    const val OBSTACLE_CULL = 40f

    // Pièces, combo et bouclier
    const val COIN_REACH = 18f
    const val SHIELD_REACH = 20f
    const val COMBO_MAX = 9
    const val COMBO_WINDOW = 2.2f
    const val SHIELD_DURATION = 7f
    const val FIRST_SHIELD_RUN = 700f
    const val SHIELD_STEP_MIN = 650f
    const val SHIELD_STEP_MAX = 1050f

    // Défilement du décor
    const val COIN_SPAWN_INTERVAL = 175f
    const val OBSTACLE_CULL_LEFT = 30f
    const val COIN_SCORE_PER_UNIT = 0.1f

    /** Vitesse d'avance en px/s : croît puis plafonne à 250 u/s (atteint vers run = 6875). */
    fun speed(run: Float, u: Float): Float = u * (140f + min(110f, run * 0.016f))

    /** Hauteur du passage en px : décroît puis plancher à 192 u. */
    fun gapHeight(run: Float, u: Float): Float = u * (250f - min(58f, run * 0.012f))

    /**
     * Écart entre deux naissances de portail en px : décroît puis plancher à 230 u.
     * Le plancher de 230 u (au lieu de 200 u) donne le temps de rejoindre l'ouverture suivante
     * depuis l'arrêt au centre de la précédente, même sur un écran 21:9 (voir ReachabilityTest).
     */
    fun spacing(run: Float, u: Float): Float = u * (255f - min(25f, run * 0.004f))

    /** Position du haut de l'ouverture : tirage uniforme sur [0, hauteur − gapH]. */
    fun gapTop(random: Random, screenH: Float, gapH: Float): Float =
        random.nextFloat() * max(0f, screenH - gapH)

    /** Score de distance + score des pièces. */
    fun score(run: Float, coinScore: Int): Int =
        (run * COIN_SCORE_PER_UNIT).toInt() + coinScore

    /** Points rapportés par une pièce pour un combo donné (10 × combo, combo plafonné à 9). */
    fun coinGain(combo: Int): Int = 10 * combo.coerceIn(0, COMBO_MAX)

    /** Étapes de combo : +1 par pièce, plafonné à [COMBO_MAX]. */
    fun nextCombo(current: Int): Int = min(COMBO_MAX, current + 1)

    /**
     * Pression utilisable du doigt (0..1). Si le capteur ne fournit rien (0 ou NaN), on renvoie 1 :
     * l'appareil se comporte comme avant (pleine poussée).
     */
    fun usablePressure(pressure: Float): Float =
        if (pressure.isNaN() || pressure <= 0.05f) 1f else pressure.coerceIn(0.05f, 1f)

    /**
     * Facteur de poussée selon la pression : 0,5 pour un appui léger, 1 pour un appui fort.
     * Il multiplie la poussée (THRUST) et la vitesse maximale de montée (MAX_RISE).
     */
    fun thrustFactor(pressure: Float): Float = 0.5f + 0.5f * usablePressure(pressure)

    /** Borne la position verticale du héros entre le plafond et le sol (0,9 × rayon). */
    fun clampPlayerY(py: Float, r: Float, h: Float): Float =
        py.coerceIn(r * BOUND_FACTOR, h - r * BOUND_FACTOR)

    /**
     * Table de transition d'état, seule source de vérité : renvoie l'état suivant pour une action,
     * ou null si l'action n'a pas de sens dans cet état (elle est alors ignorée).
     */
    fun nextState(state: GameState, action: GameAction): GameState? = when (state) {
        GameState.MENU -> when (action) {
            GameAction.START, GameAction.RESTART -> GameState.PLAYING
            else -> null
        }
        GameState.PLAYING -> when (action) {
            GameAction.PAUSE, GameAction.BACK, GameAction.BACKGROUND -> GameState.PAUSED
            GameAction.GAME_OVER -> GameState.GAME_OVER
            else -> null
        }
        GameState.PAUSED -> when (action) {
            GameAction.RESUME, GameAction.RESTART -> GameState.PLAYING
            GameAction.BACK, GameAction.MENU -> GameState.MENU
            else -> null
        }
        GameState.GAME_OVER -> when (action) {
            GameAction.RESTART -> GameState.PLAYING
            GameAction.MENU, GameAction.BACK -> GameState.MENU
            else -> null
        }
    }

    /** Prochaine distance (en unités de conception) d'apparition d'un orbe de bouclier. */
    fun nextShieldRun(previous: Float, random: Random): Float =
        previous + SHIELD_STEP_MIN + random.nextFloat() * (SHIELD_STEP_MAX - SHIELD_STEP_MIN)

    /** Distance de ramassage d'une pièce en px. */
    fun coinReach(r: Float, u: Float): Float = r + u * COIN_REACH

    /** Distance de ramassage d'un orbe en px. */
    fun shieldReach(r: Float, u: Float): Float = r + u * SHIELD_REACH

    /**
     * Vrai si le héros touche un portail : sa boîte croise la largeur du portail et il n'est pas
     * entièrement dans l'ouverture.
     */
    fun hitsObstacle(
        px: Float,
        py: Float,
        r: Float,
        x: Float,
        gapTop: Float,
        gapH: Float,
        width: Float
    ): Boolean {
        val left = px - r * HITBOX_FACTOR
        val right = px + r * HITBOX_FACTOR
        if (right <= x || left >= x + width) return false
        val top = py - r * HITBOX_FACTOR
        val bottom = py + r * HITBOX_FACTOR
        val inGap = top > gapTop && bottom < gapTop + gapH
        return !inGap
    }

    /** Variante qui utilise directement l'[Obstacle] du modèle. */
    fun hitsObstacle(px: Float, py: Float, r: Float, obstacle: Obstacle): Boolean =
        hitsObstacle(px, py, r, obstacle.x, obstacle.gapTop, obstacle.gapHeight, obstacle.width)
}
