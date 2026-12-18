package com.example.jetpackrunner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Tests JVM des règles du jeu (aucun émulateur nécessaire).
 * Unités : u = largeurEcran / 360 ; l'écran de référence est 720 × 1600 px, donc u = 2 et h = 800 u.
 */
class GameRulesTest {

    private val u = 2f
    private val h = 800f * u // 1600 px

    // ---- Courbes de difficulté ----

    @Test
    fun speedStartsAt140IncreasesAndCapsAt250() {
        assertEquals(140f * u, GameRules.speed(0f, u), 0.001f)
        assertEquals(250f * u, GameRules.speed(20_000f, u), 0.001f)
        var previous = GameRules.speed(0f, u)
        var run = 0f
        while (run <= 20_000f) {
            val current = GameRules.speed(run, u)
            assertTrue("speed must not decrease at run=$run", current >= previous - 0.001f)
            previous = current
            run += 100f
        }
    }

    @Test
    fun gapHeightStartsAt250FallsAndFloorsAt192() {
        assertEquals(250f * u, GameRules.gapHeight(0f, u), 0.001f)
        assertEquals(192f * u, GameRules.gapHeight(20_000f, u), 0.001f)
        var previous = GameRules.gapHeight(0f, u)
        var run = 0f
        while (run <= 20_000f) {
            val current = GameRules.gapHeight(run, u)
            assertTrue("gapHeight must not increase at run=$run", current <= previous + 0.001f)
            previous = current
            run += 100f
        }
    }

    @Test
    fun spacingStartsAt255FallsAndFloorsAt230() {
        assertEquals(255f * u, GameRules.spacing(0f, u), 0.001f)
        assertEquals(230f * u, GameRules.spacing(20_000f, u), 0.001f)
        var previous = GameRules.spacing(0f, u)
        var run = 0f
        while (run <= 20_000f) {
            val current = GameRules.spacing(run, u)
            assertTrue("spacing must not increase at run=$run", current <= previous + 0.001f)
            previous = current
            run += 100f
        }
    }

    // ---- Ouvertures toujours dans l'écran (précondition : h ≥ gapH) ----

    @Test
    fun gapTopAlwaysKeepsTheOpeningOnScreen() {
        val random = Random(42)
        var run = 0f
        repeat(2_000) { index ->
            if (index % 50 == 0) run += 250f
            val gapH = GameRules.gapHeight(run, u)
            val gapTop = GameRules.gapTop(random, h, gapH)
            assertTrue("gapTop >= 0 (got $gapTop)", gapTop >= 0f)
            assertTrue("gapTop + gapH <= h (got ${gapTop + gapH})", gapTop + gapH <= h + 0.001f)
            assertTrue("gapH > 0", gapH > 0f)
        }
    }

    // ---- Joignabilité : on ne compare pas une borne supérieure à un besoin ----
    // On simule le déplacement réel du héros (gravité / poussée / plafonds de vitesse)
    // en partant de l'ARRÊT au centre de l'ouverture précédente : c'est l'hypothèse
    // écrite dans la conception (« état de repos au centre de l'ouverture »).

    private fun simulatedUpTravelFromRest(seconds: Float, speedScale: Float): Float {
        var y = 0f
        var v = 0f
        val dt = 1f / 240f
        var t = 0f
        while (t < seconds) {
            if (v > -GameRules.MAX_RISE) {
                v = maxOf(-GameRules.MAX_RISE, v - GameRules.THRUST * dt)
            }
            y += v * dt
            t += dt
        }
        return -y * speedScale
    }

    private fun simulatedDownTravelFromRest(seconds: Float, speedScale: Float): Float {
        var y = 0f
        var v = 0f
        val dt = 1f / 240f
        var t = 0f
        while (t < seconds) {
            v = minOf(GameRules.MAX_FALL, v + GameRules.GRAVITY * dt)
            y += v * dt
            t += dt
        }
        return y * speedScale
    }

    private fun freeTimeBeforeNextPortal(run: Float, scale: Float): Float {
        // De la sortie de la boîte du portail précédent à l'entrée dans celle du suivant :
        // distance horizontale = spacing + 1 u (bord de fuite du portail 1 -> bord d'attaque du 2).
        val speedPx = GameRules.speed(run, scale)
        val spacingPx = GameRules.spacing(run, scale)
        return (spacingPx + 1f * scale) / speedPx
    }

    private fun worstTravelNeeded(screenH: Float, gapH: Float, scale: Float): Float {
        // Pire écart : ouverture 1 collée au bas (centre = h − gapH/2), ouverture 2 collée en haut
        // (centre valide le plus bas = gapH − 0,72 r). Ou le symétrique vers le bas.
        val margin = GameRules.HITBOX_FACTOR * GameRules.PLAYER_RADIUS * scale
        return screenH - 1.5f * gapH + margin
    }

    @Test
    fun reachableFromRestAtCentreForPhoneHeights() {
        // Hauteurs de jeu courantes : 16:9 (640 u), 18:9 (720 u), 20:9 (800 u), 21:9 (840 u), 22.5:9 (900 u).
        val heightsInUnits = listOf(640f, 720f, 800f, 840f, 900f)
        for (hh in heightsInUnits) {
            val screenH = hh * u
            var run = 0f
            while (run <= 20_000f) {
                val gapH = GameRules.gapHeight(run, u)
                val t = freeTimeBeforeNextPortal(run, u)
                val needed = worstTravelNeeded(screenH, gapH, u)
                val up = simulatedUpTravelFromRest(t, u)
                val down = simulatedDownTravelFromRest(t, u)
                assertTrue(
                    "h=$hh run=$run: montée possible $up < nécessaire $needed",
                    up >= needed
                )
                assertTrue(
                    "h=$hh run=$run: descente possible $down < nécessaire $needed",
                    down >= needed
                )
                run += 250f
            }
        }
    }

    @Test
    fun reachableFromRestKeepsAtLeastFivePercentMarginAtWorstCase() {
        val screenH = 900f * u
        val run = 20_000f
        val gapH = GameRules.gapHeight(run, u)
        val t = freeTimeBeforeNextPortal(run, u)
        val needed = worstTravelNeeded(screenH, gapH, u)
        assertTrue(simulatedUpTravelFromRest(t, u) >= needed * 1.05f)
        assertTrue(simulatedDownTravelFromRest(t, u) >= needed * 1.05f)
    }

    // ---- Collisions ----

    @Test
    fun groundGapIsPassable() {
        val r = GameRules.PLAYER_RADIUS * u
        val gapH = GameRules.gapHeight(0f, u)
        val py = h - GameRules.BOUND_FACTOR * r // héros posé au sol
        val hit = GameRules.hitsObstacle(
            px = 158f, py = py, r = r, x = 400f,
            gapTop = h - gapH, gapH = gapH, width = GameRules.OBSTACLE_WIDTH * u
        )
        assertFalse("un héros au sol doit passer une ouverture qui touche le sol", hit)
    }

    @Test
    fun ceilingGapIsPassable() {
        val r = GameRules.PLAYER_RADIUS * u
        val gapH = GameRules.gapHeight(0f, u)
        val py = GameRules.BOUND_FACTOR * r // héros collé au plafond
        val hit = GameRules.hitsObstacle(
            px = 158f, py = py, r = r, x = 400f,
            gapTop = 0f, gapH = gapH, width = GameRules.OBSTACLE_WIDTH * u
        )
        assertFalse("un héros au plafond doit passer une ouverture qui touche le plafond", hit)
    }

    @Test
    fun aLaserBarInTheMiddleIsAHit() {
        val r = GameRules.PLAYER_RADIUS * u
        val gapH = GameRules.gapHeight(0f, u)
        val hit = GameRules.hitsObstacle(
            px = 158f, py = h / 2f, r = r, x = 140f,
            gapTop = 0f, gapH = gapH, width = GameRules.OBSTACLE_WIDTH * u
        )
        assertTrue("le héros au centre quand l'ouverture est en haut touche la barre", hit)
    }

    @Test
    fun aHeroInsideTheMiddleGapIsNotHit() {
        val r = GameRules.PLAYER_RADIUS * u
        val gapH = GameRules.gapHeight(0f, u)
        val gapTop = (h - gapH) / 2f
        val hit = GameRules.hitsObstacle(
            px = 158f, py = gapTop + gapH / 2f, r = r, x = 140f,
            gapTop = gapTop, gapH = gapH, width = GameRules.OBSTACLE_WIDTH * u
        )
        assertFalse("un héros au centre de l'ouverture ne touche pas le portail", hit)
    }

    @Test
    fun noHitWhenTheObstacleIsFarAway() {
        val r = GameRules.PLAYER_RADIUS * u
        val hit = GameRules.hitsObstacle(
            px = 158f, py = h / 2f, r = r, x = 2000f,
            gapTop = 0f, gapH = 192f * u, width = GameRules.OBSTACLE_WIDTH * u
        )
        assertFalse(hit)
    }

    @Test
    fun obstacleOverloadMatchesThePrimitiveRule() {
        val r = GameRules.PLAYER_RADIUS * u
        val blocking = Obstacle(140f, 0f, 192f * u, GameRules.OBSTACLE_WIDTH * u)
        assertTrue(GameRules.hitsObstacle(158f, h / 2f, r, blocking))
        val farAway = Obstacle(2000f, 0f, 192f * u, GameRules.OBSTACLE_WIDTH * u)
        assertFalse(GameRules.hitsObstacle(158f, h / 2f, r, farAway))
    }

    // ---- Plafond et sol sans danger ----

    @Test
    fun clampKeepsTheHeroBetweenCeilingAndFloor() {
        val r = GameRules.PLAYER_RADIUS * u
        val top = r * GameRules.BOUND_FACTOR
        val bottom = h - r * GameRules.BOUND_FACTOR
        assertEquals(top, GameRules.clampPlayerY(-500f, r, h), 0.001f)
        assertEquals(bottom, GameRules.clampPlayerY(h + 500f, r, h), 0.001f)
        assertEquals(300f, GameRules.clampPlayerY(300f, r, h), 0.001f)
    }

    // ---- Score, combo, bouclier ----

    @Test
    fun coinGainFollowsTheComboAndIsCappedAtNine() {
        assertEquals(10, GameRules.coinGain(1))
        assertEquals(20, GameRules.coinGain(2))
        assertEquals(90, GameRules.coinGain(9))
        assertEquals(90, GameRules.coinGain(12)) // un combo hors bornes ne dépasse pas 90
        assertEquals(0, GameRules.coinGain(0))
    }

    @Test
    fun nextComboIncrementsAndStopsAtNine() {
        assertEquals(1, GameRules.nextCombo(0))
        assertEquals(9, GameRules.nextCombo(8))
        assertEquals(9, GameRules.nextCombo(9))
        assertEquals(9, GameRules.nextCombo(50))
    }

    @Test
    fun scoreIsDistancePlusCoins() {
        assertEquals(350, GameRules.score(1000f, 250))
        assertEquals(0, GameRules.score(0f, 0))
    }

    @Test
    fun nextShieldRunStaysInItsRange() {
        val random = Random(7)
        var previous = GameRules.FIRST_SHIELD_RUN
        repeat(500) {
            val next = GameRules.nextShieldRun(previous, random)
            val delta = next - previous
            assertTrue("delta=$delta", delta >= GameRules.SHIELD_STEP_MIN - 0.001f)
            assertTrue("delta=$delta", delta <= GameRules.SHIELD_STEP_MAX + 0.001f)
            previous = next
        }
    }

    @Test
    fun reachValuesFollowTheRadius() {
        val r = GameRules.PLAYER_RADIUS * u
        assertEquals(r + 36f, GameRules.coinReach(r, u), 0.001f)
        assertEquals(r + 40f, GameRules.shieldReach(r, u), 0.001f)
    }

    // ---- Table de transition d'état ----

    @Test
    fun stateTransitionsCoverTheSevenJourneys() {
        // MENU -> PLAYING
        assertEquals(GameState.PLAYING, GameRules.nextState(GameState.MENU, GameAction.START))
        // PLAYING -> PAUSED (bouton II, Retour, arrière-plan)
        assertEquals(GameState.PAUSED, GameRules.nextState(GameState.PLAYING, GameAction.PAUSE))
        assertEquals(GameState.PAUSED, GameRules.nextState(GameState.PLAYING, GameAction.BACK))
        assertEquals(GameState.PAUSED, GameRules.nextState(GameState.PLAYING, GameAction.BACKGROUND))
        // PAUSED -> PLAYING (reprendre / recommencer)
        assertEquals(GameState.PLAYING, GameRules.nextState(GameState.PAUSED, GameAction.RESUME))
        assertEquals(GameState.PLAYING, GameRules.nextState(GameState.PAUSED, GameAction.RESTART))
        // PAUSED -> MENU (Retour ou bouton MENU)
        assertEquals(GameState.MENU, GameRules.nextState(GameState.PAUSED, GameAction.BACK))
        assertEquals(GameState.MENU, GameRules.nextState(GameState.PAUSED, GameAction.MENU))
        // PLAYING -> GAME_OVER (collision)
        assertEquals(GameState.GAME_OVER, GameRules.nextState(GameState.PLAYING, GameAction.GAME_OVER))
        // GAME_OVER -> PLAYING (rejouer)
        assertEquals(GameState.PLAYING, GameRules.nextState(GameState.GAME_OVER, GameAction.RESTART))
        // GAME_OVER -> MENU (bouton MENU ou Retour)
        assertEquals(GameState.MENU, GameRules.nextState(GameState.GAME_OVER, GameAction.MENU))
        assertEquals(GameState.MENU, GameRules.nextState(GameState.GAME_OVER, GameAction.BACK))
    }

    @Test
    fun impossibleActionsAreIgnored() {
        assertNull(GameRules.nextState(GameState.MENU, GameAction.PAUSE))
        assertNull(GameRules.nextState(GameState.MENU, GameAction.GAME_OVER))
        assertNull(GameRules.nextState(GameState.PLAYING, GameAction.RESUME))
        assertNull(GameRules.nextState(GameState.PLAYING, GameAction.START))
        assertNull(GameRules.nextState(GameState.PAUSED, GameAction.GAME_OVER))
        assertNull(GameRules.nextState(GameState.GAME_OVER, GameAction.PAUSE))
        assertNull(GameRules.nextState(GameState.GAME_OVER, GameAction.BACKGROUND))
    }

    @Test
    fun everyStateHasAnExitPathBackToMenu() {
        // Aucun état (hors MENU) ne doit être un cul-de-sac : Retour mène à PAUSED ou MENU.
        for (state in GameState.values()) {
            var current: GameState? = state
            var guard = 0
            while (current != null && current != GameState.MENU && guard < 5) {
                current = GameRules.nextState(current, GameAction.BACK)
                guard++
            }
            assertEquals("BACK depuis $state doit finir au MENU", GameState.MENU, current)
        }
    }

    // ---- Pression du doigt : poussée adaptée à l'intensité ----

    @Test
    fun usablePressureFallsBackToFullWhenTheSensorGivesNothing() {
        assertEquals(1f, GameRules.usablePressure(0f), 0.001f)
        assertEquals(1f, GameRules.usablePressure(Float.NaN), 0.001f)
        assertEquals(1f, GameRules.usablePressure(0.03f), 0.001f)
        assertEquals(0.5f, GameRules.usablePressure(0.5f), 0.001f)
        assertEquals(1f, GameRules.usablePressure(1.7f), 0.001f)
    }

    @Test
    fun thrustFactorIsHalfForALightPressAndFullForAStrongPress() {
        // Un capteur absent (0) ou une valeur minuscule vaut poussée pleine : comportement inchangé.
        assertEquals(1f, GameRules.thrustFactor(0f), 0.001f)
        assertEquals(1f, GameRules.thrustFactor(0.03f), 0.001f)
        // Appui réel : facteur de 0,5 à 1.
        assertEquals(0.525f, GameRules.thrustFactor(0.05f + 0.001f), 0.01f)
        assertEquals(0.6f, GameRules.thrustFactor(0.2f), 0.001f)
        assertEquals(0.8f, GameRules.thrustFactor(0.6f), 0.001f)
        assertEquals(1f, GameRules.thrustFactor(1f), 0.001f)
        // Monotone : plus on appuie fort, plus la poussée augmente.
        var previous = GameRules.thrustFactor(0.1f)
        var p = 0.1f
        while (p <= 1f) {
            val current = GameRules.thrustFactor(p)
            assertTrue("thrustFactor must not decrease at pressure=$p", current >= previous - 0.001f)
            previous = current
            p += 0.05f
        }
    }

    @Test
    fun lightPressRisesSlowerThanAStrongPress() {
        // Simulation : partir de l'arrêt, maintenir 0,5 s avec une pression faible puis forte.
        fun climb(pressure: Float): Float {
            var y = 0f
            var v = 0f
            val dt = 1f / 240f
            val factor = GameRules.thrustFactor(pressure)
            var t = 0f
            while (t < 0.5f) {
                v = maxOf(-GameRules.MAX_RISE * factor, v - GameRules.THRUST * factor * dt)
                y += v * dt
                t += dt
            }
            return -y
        }
        val light = climb(0.15f)
        val strong = climb(1f)
        assertTrue("appui léger ($light) doit monter moins qu'un appui fort ($strong)", light < strong)
        assertTrue("appui léger > 0", light > 0f)
        assertTrue("appui fort > appui léger", strong > light * 1.2f)
    }
}
