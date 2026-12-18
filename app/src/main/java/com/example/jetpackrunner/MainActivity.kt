package com.example.jetpackrunner

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.jetpackrunner.ui.theme.JetpackRunnerTheme
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            JetpackRunnerTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF05020F)) {
                    GameScreen()
                }
            }
        }
    }
}

@Composable
fun GameScreen() {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember { context.getSharedPreferences("jetpack_runner", Context.MODE_PRIVATE) }

    // ---- État du jeu ----
    var gameState by remember { mutableStateOf(GameState.MENU) }
    var score by remember { mutableIntStateOf(0) }
    var best by remember {
        mutableIntStateOf(
            runCatching { prefs.getInt("best", 0) }.getOrDefault(0).coerceAtLeast(0)
        )
    }
    var newRecord by remember { mutableStateOf(false) }
    var playerY by remember { mutableFloatStateOf(0f) }
    var velocity by remember { mutableFloatStateOf(0f) }
    var pressed by remember { mutableStateOf(false) }
    var distance by remember { mutableFloatStateOf(0f) }
    var coinScore by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var comboTimer by remember { mutableFloatStateOf(0f) }
    var shieldTime by remember { mutableFloatStateOf(0f) }
    var nextShieldAt by remember { mutableFloatStateOf(700f) }
    var screenW by remember { mutableFloatStateOf(0f) }
    var screenH by remember { mutableFloatStateOf(0f) }
    var tick by remember { mutableIntStateOf(0) }
    var shake by remember { mutableFloatStateOf(0f) }
    var flash by remember { mutableFloatStateOf(0f) }
    var hintVisible by remember { mutableStateOf(false) }
    var soundOn by remember {
        mutableStateOf(runCatching { prefs.getBoolean("sound_on", true) }.getOrDefault(true))
    }
    var hapticsOn by remember {
        mutableStateOf(runCatching { prefs.getBoolean("haptics_on", true) }.getOrDefault(true))
    }
    var pressPressure by remember { mutableFloatStateOf(1f) }
    var showWorkshop by remember { mutableStateOf(false) }
    var avatar by remember { mutableStateOf<ImageBitmap?>(AvatarStore.load(context)) }
    var equipHelmet by remember {
        mutableStateOf(runCatching { prefs.getBoolean("equip_helmet", true) }.getOrDefault(true))
    }
    var equipGoggles by remember {
        mutableStateOf(runCatching { prefs.getBoolean("equip_goggles", true) }.getOrDefault(true))
    }
    var equipScarf by remember {
        mutableStateOf(runCatching { prefs.getBoolean("equip_scarf", true) }.getOrDefault(true))
    }
    var equipJetpack by remember {
        mutableStateOf(runCatching { prefs.getBoolean("equip_jetpack", true) }.getOrDefault(true))
    }
    var equipAntenna by remember {
        mutableStateOf(runCatching { prefs.getBoolean("equip_antenna", true) }.getOrDefault(true))
    }

    // Sélecteur d'image Android : recopie le PNG choisi dans le dossier privé de l'appli.
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && AvatarStore.save(context, uri)) {
            avatar = AvatarStore.load(context)
        }
    }

    val obstacles = remember { mutableStateListOf<Obstacle>() }
    val coins = remember { mutableStateListOf<Coin>() }
    val orbs = remember { mutableStateListOf<ShieldOrb>() }
    val particles = remember { mutableStateListOf<Particle>() }
    val floatTexts = remember { mutableStateListOf<FloatText>() }

    // ---- Son et vibrations (silencieux si indisponibles) ----
    val tone = remember { runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 70) }.getOrNull() }
    DisposableEffect(Unit) {
        onDispose { runCatching { tone?.release() } }
    }

    fun playTone(type: Int) {
        if (soundOn) runCatching { tone?.startTone(type, 80) }
    }

    fun haptic(type: Int) {
        if (hapticsOn) runCatching { view.performHapticFeedback(type) }
    }

    fun toggleSound() {
        soundOn = !soundOn
        prefs.edit().putBoolean("sound_on", soundOn).apply()
    }

    fun toggleHaptics() {
        hapticsOn = !hapticsOn
        prefs.edit().putBoolean("haptics_on", hapticsOn).apply()
    }

    fun saveEquip(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    fun spawnBurst(x: Float, y: Float, color: Color, count: Int) {
        val u = if (screenW > 0f) screenW / 360f else 2f
        for (k in 0 until count) {
            val a = Random.nextFloat() * 6.2832f
            val s = u * (50f + Random.nextFloat() * 230f)
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(a) * s,
                    vy = sin(a) * s,
                    life = 0.35f + Random.nextFloat() * 0.35f,
                    color = if (Random.nextFloat() < 0.7f) color else Color.White,
                    radius = u * (1.8f + Random.nextFloat() * 2.6f),
                    gravity = u * 120f
                )
            )
        }
        while (particles.size > 260) particles.removeAt(0)
    }

    fun resetGame() {
        showWorkshop = false
        pressPressure = 1f
        val fresh = !runCatching { prefs.getBoolean("tutorial_seen", false) }.getOrDefault(false)
        hintVisible = fresh
        if (fresh) prefs.edit().putBoolean("tutorial_seen", true).apply()
        playerY = screenH / 2f
        velocity = 0f
        pressed = false
        distance = 0f
        coinScore = 0
        combo = 0
        comboTimer = 0f
        shieldTime = 0f
        nextShieldAt = GameRules.FIRST_SHIELD_RUN
        obstacles.clear()
        coins.clear()
        orbs.clear()
        particles.clear()
        floatTexts.clear()
        score = 0
        newRecord = false
        shake = 0f
        flash = 0f
        gameState = GameState.PLAYING
    }

    fun endGame() {
        if (gameState != GameState.PLAYING) return
        gameState = GameState.GAME_OVER
        pressed = false
        hintVisible = false
        val u = if (screenW > 0f) screenW / 360f else 2f
        shake = u * 26f
        flash = 0.55f
        spawnBurst(screenW * 0.22f, playerY, Color(0xFFFF6D00), 22)
        spawnBurst(screenW * 0.22f, playerY, Color(0xFFFFD600), 12)
        if (score > best) {
            best = score
            newRecord = true
            // commit() : écriture disque immédiate et synchrone (un seul enregistrement par record).
            prefs.edit().putInt("best", best).commit()
        }
        playTone(ToneGenerator.TONE_PROP_NACK)
        haptic(HapticFeedbackConstants.LONG_PRESS)
    }

    fun pauseGame() {
        if (gameState != GameState.PLAYING) return
        pressed = false
        gameState = GameState.PAUSED
    }

    // Mise en pause automatique quand l'application passe en arrière-plan.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP &&
                GameRules.nextState(gameState, GameAction.BACKGROUND) == GameState.PAUSED
            ) {
                pressed = false
                gameState = GameState.PAUSED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Bouton Retour : PLAYING -> PAUSE ; PAUSE ou GAME_OVER -> MENU (règle : GameRules.nextState).
    BackHandler(enabled = gameState != GameState.MENU) {
        when (GameRules.nextState(gameState, GameAction.BACK)) {
            GameState.PAUSED -> pauseGame()
            GameState.MENU -> gameState = GameState.MENU
            else -> Unit
        }
    }

    // Garder l'écran allumé pendant une partie (pause comprise).
    val keepAwake = gameState == GameState.PLAYING || gameState == GameState.PAUSED
    DisposableEffect(keepAwake) {
        view.keepScreenOn = keepAwake
        onDispose { view.keepScreenOn = false }
    }

    // Horloge d'animation : rafraîchit l'écran, atténue le tremblement et le flash.
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
            last = now
            tick += 1
            val u = if (screenW > 0f) screenW / 360f else 2f
            if (shake > 0f) shake = max(0f, shake - u * 70f * dt)
            if (flash > 0f) flash = max(0f, flash - dt * 2.4f)
        }
    }

    // ---- Boucle de jeu ----
    LaunchedEffect(gameState) {
        if (gameState != GameState.PLAYING) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (gameState == GameState.PLAYING) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
            last = now
            val w = screenW
            val h = screenH
            if (w <= 0f || h <= 0f) continue
            val u = w / GameRules.DESIGN_WIDTH
            val r = u * GameRules.PLAYER_RADIUS
            val px = w * GameRules.PLAYER_X_FRACTION

            // Difficulté progressive (règles dans GameRules, testées sur JVM)
            val runUnits = distance / u
            val speed = GameRules.speed(runUnits, u)
            val gravity = u * GameRules.GRAVITY
            // Pression du doigt : poussée et vitesse max de montée multipliées par le facteur
            // (0,5 pour un appui léger, 1 pour un appui fort ; 1 si le capteur ne renseigne rien).
            val power = if (pressed) GameRules.thrustFactor(pressPressure) else 1f
            val thrust = -u * GameRules.THRUST * power
            val maxFall = u * GameRules.MAX_FALL
            val maxRise = -u * GameRules.MAX_RISE * power

            // Physique du héros
            velocity = if (pressed) max(maxRise, velocity + thrust * dt)
            else min(maxFall, velocity + gravity * dt)
            playerY += velocity * dt
            distance += speed * dt
            score = GameRules.score(runUnits, coinScore)

            // Le héros est borné par le plafond et le sol (seuls les lasers sont mortels).
            val clampedY = GameRules.clampPlayerY(playerY, r, h)
            if (clampedY != playerY) {
                playerY = clampedY
                velocity = 0f
            }

            // Minuteries
            if (comboTimer > 0f) {
                comboTimer -= dt
                if (comboTimer <= 0f) combo = 0
            }
            if (shieldTime > 0f) shieldTime = max(0f, shieldTime - dt)

            // Déplacement des obstacles
            var i = obstacles.size - 1
            while (i >= 0) {
                val o = obstacles[i]
                o.x -= speed * dt
                if (o.x + o.width < -u * 40f) obstacles.removeAt(i)
                i -= 1
            }
            // Déplacement des pièces
            i = coins.size - 1
            while (i >= 0) {
                val c = coins[i]
                c.x -= speed * dt
                if (c.x < -u * 30f) coins.removeAt(i)
                i -= 1
            }
            // Déplacement des orbes
            i = orbs.size - 1
            while (i >= 0) {
                val o = orbs[i]
                o.x -= speed * dt
                if (o.x < -u * 30f) orbs.removeAt(i)
                i -= 1
            }
            // Particules
            i = particles.size - 1
            while (i >= 0) {
                val p = particles[i]
                p.life -= dt
                if (p.life <= 0f) {
                    particles.removeAt(i)
                } else {
                    p.x += p.vx * dt
                    p.y += p.vy * dt
                    p.vy += p.gravity * dt
                    p.vx *= (1f - 1.5f * dt)
                }
                i -= 1
            }
            // Textes flottants
            i = floatTexts.size - 1
            while (i >= 0) {
                val ft = floatTexts[i]
                ft.life -= dt
                if (ft.life <= 0f) floatTexts.removeAt(i)
                else {
                    ft.y -= u * 55f * dt
                    ft.x -= speed * 0.35f * dt
                }
                i -= 1
            }

            // Traînée de flamme quand on maintient
            if (pressed) {
                val nozzleX = px - r * 1.15f
                val nozzleY = playerY + r * 0.55f
                repeat(if (power > 0.8f) 2 else 1) {
                    particles.add(
                        Particle(
                            x = nozzleX + Random.nextFloat() * u * 4f - u * 2f,
                            y = nozzleY + Random.nextFloat() * u * 4f - u * 2f,
                            vx = -u * (70f + Random.nextFloat() * 110f) - speed * 0.35f,
                            vy = (Random.nextFloat() - 0.5f) * u * 140f + u * 60f,
                            life = 0.22f + Random.nextFloat() * 0.25f,
                            color = if (Random.nextFloat() < 0.5f) Color(0xFFFFD600) else Color(0xFFFF6D00),
                            radius = u * (2.2f + Random.nextFloat() * 2.8f)
                        )
                    )
                }
                while (particles.size > 260) particles.removeAt(0)
            }

            // Apparition des portails laser (le premier arrive après un court temps d'adaptation).
            val spacing = GameRules.spacing(runUnits, u)
            if (runUnits > GameRules.FIRST_OBSTACLE_RUN &&
                (obstacles.isEmpty() || obstacles.last().x < w - spacing)
            ) {
                val gapH = GameRules.gapHeight(runUnits, u)
                val gapTop = GameRules.gapTop(Random, h, gapH)
                obstacles.add(
                    Obstacle(
                        w + u * GameRules.OBSTACLE_SPAWN_OFFSET,
                        gapTop,
                        gapH,
                        u * GameRules.OBSTACLE_WIDTH
                    )
                )
            }

            // Apparition des pièces (rangées ondulées)
            if (coins.isEmpty() || coins.last().x < w - u * GameRules.COIN_SPAWN_INTERVAL) {
                if (Random.nextFloat() < 0.82f) {
                    val n = 3 + Random.nextInt(3)
                    val baseY = h * (0.2f + Random.nextFloat() * 0.52f)
                    for (k in 0 until n) {
                        coins.add(Coin(w + u * 40f + k * u * 32f, baseY + sin(k * 0.9f) * u * 20f))
                    }
                }
            }

            // Apparition des orbes de bouclier
            if (runUnits > nextShieldAt) {
                orbs.add(ShieldOrb(w + u * 40f, h * (0.25f + Random.nextFloat() * 0.5f)))
                nextShieldAt = GameRules.nextShieldRun(nextShieldAt, Random)
            }

            // ---- Collisions ----
            var hitIndex = -1
            for (j in obstacles.indices) {
                val o = obstacles[j]
                if (GameRules.hitsObstacle(px, playerY, r, o)) {
                    hitIndex = j
                    break
                }
            }
            if (hitIndex >= 0) {
                if (shieldTime > 0f) {
                    val o = obstacles[hitIndex]
                    spawnBurst(o.x + o.width / 2f, o.gapTop, Color(0xFFFF2D6F), 16)
                    obstacles.removeAt(hitIndex)
                    shieldTime = 0f
                    shake = max(shake, u * 12f)
                    floatTexts.add(FloatText(o.x + o.width / 2f, o.gapTop, "BOUCLIER !", 0.8f, Color(0xFF4DD0E1)))
                    playTone(ToneGenerator.TONE_PROP_ACK)
                    haptic(HapticFeedbackConstants.KEYBOARD_TAP)
                } else {
                    endGame()
                    break
                }
            }

            // Pièces ramassées
            i = coins.size - 1
            while (i >= 0) {
                val c = coins[i]
                val dx = c.x - px
                val dy = c.y - playerY
                val reach = GameRules.coinReach(r, u)
                if (dx * dx + dy * dy < reach * reach) {
                    coins.removeAt(i)
                    combo = GameRules.nextCombo(combo)
                    comboTimer = GameRules.COMBO_WINDOW
                    val gain = GameRules.coinGain(combo)
                    coinScore += gain
                    score += gain
                    spawnBurst(c.x, c.y, Color(0xFFFFD54F), 8)
                    floatTexts.add(FloatText(c.x, c.y, "+$gain", 0.7f, Color(0xFFFFF176)))
                    playTone(ToneGenerator.TONE_PROP_BEEP2)
                    haptic(HapticFeedbackConstants.KEYBOARD_TAP)
                }
                i -= 1
            }

            // Orbes ramassés
            i = orbs.size - 1
            while (i >= 0) {
                val o = orbs[i]
                val dx = o.x - px
                val dy = o.y - playerY
                val reach = GameRules.shieldReach(r, u)
                if (dx * dx + dy * dy < reach * reach) {
                    orbs.removeAt(i)
                    shieldTime = GameRules.SHIELD_DURATION
                    spawnBurst(o.x, o.y, Color(0xFF4DD0E1), 12)
                    floatTexts.add(FloatText(o.x, o.y, "BOUCLIER", 0.8f, Color(0xFF4DD0E1)))
                    playTone(ToneGenerator.TONE_PROP_ACK)
                    haptic(HapticFeedbackConstants.KEYBOARD_TAP)
                }
                i -= 1
            }
        }
    }

    // ---- Rendu + interface ----
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { sz ->
                screenW = sz.width.toFloat()
                screenH = sz.height.toFloat()
                if (playerY == 0f) playerY = sz.height / 2f
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(gameState) {
                    if (gameState == GameState.PLAYING) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            pressed = true
                            hintVisible = false
                            // La pression du doigt (0..1) module la poussée pendant tout le maintien.
                            pressPressure = GameRules.usablePressure(down.pressure)
                            var pointer = down
                            while (pointer.pressed) {
                                val event = awaitPointerEvent()
                                pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!pointer.pressed) break
                                pressPressure = GameRules.usablePressure(pointer.pressure)
                            }
                            pressed = false
                            pressPressure = 1f
                        }
                    }
                }
        ) {
            val t = tick
            val u = size.width / GameRules.DESIGN_WIDTH
            val w = size.width
            val h = size.height
            val scroll = if (gameState == GameState.PLAYING || gameState == GameState.PAUSED) distance else t * 0.9f
            val sx = if (shake > 0f) sin(t * 1.9f) * shake else 0f
            val sy = if (shake > 0f) cos(t * 2.7f) * shake else 0f
            val power = if (pressed) GameRules.thrustFactor(pressPressure) else 1f

            translate(sx, sy) {
                drawSky(w, h, t, scroll, u)
                drawCity(w, h, scroll, u)
                drawGround(w, h, scroll, u)
                for (o in obstacles) drawObstacle(o, w, h, u, t)
                for (c in coins) drawCoin(c, u, t)
                for (o in orbs) drawShieldOrb(o, u, t)
                drawParticles(particles)
                val av = avatar
                if (av != null) {
                    drawPngHero(
                        avatar = av,
                        px = w * GameRules.PLAYER_X_FRACTION,
                        py = playerY,
                        r = u * GameRules.PLAYER_RADIUS,
                        pressed = pressed,
                        power = power,
                        shieldTime = shieldTime,
                        t = t,
                        u = u,
                        helmet = equipHelmet,
                        goggles = equipGoggles,
                        scarf = equipScarf,
                        jetpack = equipJetpack,
                        antenna = equipAntenna
                    )
                } else {
                    drawPlayer(
                        w * GameRules.PLAYER_X_FRACTION, playerY, u * GameRules.PLAYER_RADIUS,
                        pressed, shieldTime, t, u, power
                    )
                }
                drawFloatTexts(floatTexts, u)
            }

            // Jauge de poussée : la barre suit la pression du doigt (0,5 à 1).
            if (pressed && gameState == GameState.PLAYING) {
                val gaugeW = w * 0.36f
                val gaugeH = u * 8f
                val gx = w * 0.5f - gaugeW / 2f
                val gy = h - u * 62f
                drawRoundRect(
                    color = Color(0x99000000),
                    topLeft = Offset(gx, gy),
                    size = Size(gaugeW, gaugeH),
                    cornerRadius = CornerRadius(gaugeH / 2f, gaugeH / 2f)
                )
                drawRoundRect(
                    color = Color(0xFF4DD0E1),
                    topLeft = Offset(gx, gy),
                    size = Size(gaugeW * power.coerceIn(0f, 1f), gaugeH),
                    cornerRadius = CornerRadius(gaugeH / 2f, gaugeH / 2f)
                )
            }

            if (flash > 0f) {
                drawRect(Color.White.copy(alpha = flash * 0.45f), Offset.Zero, size)
            }
            if (gameState == GameState.PAUSED) {
                drawRect(Color(0x9905020F), Offset.Zero, size)
            }
        }

        // HUD
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (gameState != GameState.MENU) {
                    Column(
                        modifier = Modifier
                            .background(Color(0xB305020F), RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "SCORE  $score",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "BEST  $best",
                            color = Color(0xFFB9A7FF),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (gameState == GameState.PLAYING || gameState == GameState.PAUSED) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .background(Color(0xB305020F), RoundedCornerShape(14.dp))
                            .semantics {
                                contentDescription =
                                    if (gameState == GameState.PLAYING) "Pause" else "Reprendre"
                            }
                            .clickable {
                                if (gameState == GameState.PLAYING) pauseGame()
                                else if (gameState == GameState.PAUSED) gameState = GameState.PLAYING
                            }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (gameState == GameState.PLAYING) "II" else "▶",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (combo >= 2 && gameState == GameState.PLAYING) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "COMBO x$combo",
                    color = Color(0xFFFFD54F),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .background(Color(0xB305020F), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            if (shieldTime > 0f && gameState == GameState.PLAYING) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "BOUCLIER ${shieldTime.toInt() + 1}s",
                    color = Color(0xFF4DD0E1),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(Color(0xB305020F), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Aide au premier lancement
        if (hintVisible && gameState == GameState.PLAYING) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                Text(
                    text = "Maintiens l'écran pour voler\nRelâche pour tomber",
                    color = Color(0xFFE2D9FF),
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .padding(bottom = 24.dp)
                        .background(Color(0xCC0B0524), RoundedCornerShape(16.dp))
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }

        when (gameState) {
            GameState.MENU -> if (showWorkshop) {
                WorkshopOverlay(
                    avatar = avatar,
                    equipHelmet = equipHelmet,
                    equipGoggles = equipGoggles,
                    equipScarf = equipScarf,
                    equipJetpack = equipJetpack,
                    equipAntenna = equipAntenna,
                    onToggleHelmet = { equipHelmet = !equipHelmet; saveEquip("equip_helmet", equipHelmet) },
                    onToggleGoggles = { equipGoggles = !equipGoggles; saveEquip("equip_goggles", equipGoggles) },
                    onToggleScarf = { equipScarf = !equipScarf; saveEquip("equip_scarf", equipScarf) },
                    onToggleJetpack = { equipJetpack = !equipJetpack; saveEquip("equip_jetpack", equipJetpack) },
                    onToggleAntenna = { equipAntenna = !equipAntenna; saveEquip("equip_antenna", equipAntenna) },
                    onPickImage = { pickImage.launch("image/*") },
                    onRemoveImage = { AvatarStore.clear(context); avatar = null },
                    onBack = { showWorkshop = false }
                )
            } else {
                MenuOverlay(
                    best = best,
                    soundOn = soundOn,
                    hapticsOn = hapticsOn,
                    onToggleSound = { toggleSound() },
                    onToggleHaptics = { toggleHaptics() },
                    onWorkshop = { showWorkshop = true },
                    onStart = { resetGame() }
                )
            }
            GameState.PAUSED -> PauseOverlay(
                soundOn = soundOn,
                hapticsOn = hapticsOn,
                onToggleSound = { toggleSound() },
                onToggleHaptics = { toggleHaptics() },
                onResume = { gameState = GameState.PLAYING },
                onRestart = { resetGame() },
                onMenu = { gameState = GameState.MENU }
            )
            GameState.GAME_OVER -> GameOverOverlay(
                score = score,
                best = best,
                newRecord = newRecord,
                onRetry = { resetGame() },
                onMenu = { gameState = GameState.MENU }
            )
            GameState.PLAYING -> Unit
        }
    }
}

@Composable
private fun OverlayScrim(content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB305020F)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(22.dp)
                .background(Color(0xE60B0524), RoundedCornerShape(26.dp))
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content
        )
    }
}

@Composable
private fun MenuOverlay(
    best: Int,
    soundOn: Boolean,
    hapticsOn: Boolean,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onWorkshop: () -> Unit,
    onStart: () -> Unit
) {
    OverlayScrim {
        Text(
            text = "JETPACK",
            color = Color(0xFF4DD0E1),
            fontSize = 44.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 4.sp
        )
        Text(
            text = "RUNNER",
            color = Color(0xFFFF4FD8),
            fontSize = 44.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 8.sp
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "NEON CITY",
            color = Color(0xFFB9A7FF),
            fontSize = 13.sp,
            letterSpacing = 6.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Maintiens l'écran pour voler\nRelâche pour tomber\nÉvite les lasers, ramasse les pièces",
            color = Color(0xFFE2D9FF),
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            lineHeight = 23.sp
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "MEILLEUR SCORE : $best",
            color = Color(0xFFFFD54F),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onStart,
            modifier = Modifier
                .height(54.dp)
                .width(230.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4))
        ) {
            Text(text = "JOUER", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Spacer(Modifier.height(10.dp))
        SettingsRow(soundOn, hapticsOn, onToggleSound, onToggleHaptics)
        Spacer(Modifier.height(2.dp))
        TextButton(onClick = onWorkshop) {
            Text(
                text = "ÉQUIPEMENT & MON PNG",
                color = Color(0xFF4DD0E1),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Attrape les orbes cyan pour un bouclier.\nLes pièces enchaînées montent ton combo.",
            color = Color(0xFF9E8DE0),
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WorkshopOverlay(
    avatar: ImageBitmap?,
    equipHelmet: Boolean,
    equipGoggles: Boolean,
    equipScarf: Boolean,
    equipJetpack: Boolean,
    equipAntenna: Boolean,
    onToggleHelmet: () -> Unit,
    onToggleGoggles: () -> Unit,
    onToggleScarf: () -> Unit,
    onToggleJetpack: () -> Unit,
    onToggleAntenna: () -> Unit,
    onPickImage: () -> Unit,
    onRemoveImage: () -> Unit,
    onBack: () -> Unit
) {
    OverlayScrim {
        Text(
            text = "ATELIER",
            color = Color(0xFF4DD0E1),
            fontSize = 34.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 4.sp
        )
        Text(
            text = "Ton PNG + tes équipements",
            color = Color(0xFFB9A7FF),
            fontSize = 13.sp
        )
        Spacer(Modifier.height(10.dp))

        // Aperçu : le PNG choisi (ou le héros dessiné) avec les équipements cochés
        Canvas(modifier = Modifier.width(132.dp).height(132.dp)) {
            val cw = size.width
            val ch = size.height
            val cx = cw / 2f
            val cy = ch / 2f
            val rr = cw * 0.17f
            val pu = cw / 240f
            drawCircle(Color(0x33000000), cw * 0.5f, Offset(cx, cy))
            if (avatar != null) {
                drawPngHero(
                    avatar = avatar, px = cx, py = cy, r = rr,
                    pressed = false, power = 1f, shieldTime = 0f, t = 0, u = pu,
                    helmet = equipHelmet, goggles = equipGoggles, scarf = equipScarf,
                    jetpack = equipJetpack, antenna = equipAntenna
                )
            } else {
                drawPlayer(cx, cy, rr, false, 0f, 0, pu, 1f)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = onPickImage,
                modifier = Modifier.height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4))
            ) {
                Text(
                    text = if (avatar == null) "CHOISIR UN PNG" else "CHANGER DE PNG",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            if (avatar != null) {
                TextButton(onClick = onRemoveImage) {
                    Text(text = "RETIRER", color = Color(0xFFFF8A80), fontSize = 13.sp)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingChip(label = "CASQUE", enabled = equipHelmet, onClick = onToggleHelmet)
            SettingChip(label = "LUNETTES", enabled = equipGoggles, onClick = onToggleGoggles)
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingChip(label = "ÉCHARPE", enabled = equipScarf, onClick = onToggleScarf)
            SettingChip(label = "RÉACTEUR", enabled = equipJetpack, onClick = onToggleJetpack)
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingChip(label = "ANTENNE", enabled = equipAntenna, onClick = onToggleAntenna)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Le PNG choisi est copié dans l'application.\nLes équipements s'ajoutent autour de ton image.",
            color = Color(0xFF9E8DE0),
            fontSize = 10.sp,
            textAlign = TextAlign.Center
        )
        TextButton(onClick = onBack) {
            Text(text = "RETOUR", color = Color(0xFFB9A7FF), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PauseOverlay(
    soundOn: Boolean,
    hapticsOn: Boolean,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onMenu: () -> Unit
) {
    OverlayScrim {
        Text(text = "PAUSE", color = Color(0xFF4DD0E1), fontSize = 42.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(4.dp))
        Text(text = "Le héros t'attend…", color = Color(0xFFB9A7FF), fontSize = 14.sp)
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onResume,
            modifier = Modifier
                .height(52.dp)
                .width(230.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4))
        ) {
            Text(text = "REPRENDRE", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = onRestart) {
            Text(text = "RECOMMENCER", color = Color(0xFFB9A7FF), fontSize = 15.sp)
        }
        TextButton(onClick = onMenu) {
            Text(text = "MENU", color = Color(0xFFB9A7FF), fontSize = 15.sp)
        }
        Spacer(Modifier.height(6.dp))
        SettingsRow(soundOn, hapticsOn, onToggleSound, onToggleHaptics)
    }
}

@Composable
private fun SettingsRow(
    soundOn: Boolean,
    hapticsOn: Boolean,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingChip(label = "SON", enabled = soundOn, onClick = onToggleSound)
        SettingChip(label = "VIBRATIONS", enabled = hapticsOn, onClick = onToggleHaptics)
    }
}

@Composable
private fun SettingChip(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .background(Color(0xFF1B1235), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$label : ${if (enabled) "OUI" else "NON"}",
            color = if (enabled) Color(0xFF4DD0E1) else Color(0xFF8A80A8),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun GameOverOverlay(
    score: Int,
    best: Int,
    newRecord: Boolean,
    onRetry: () -> Unit,
    onMenu: () -> Unit
) {
    OverlayScrim {
        Text(
            text = "GAME OVER",
            color = Color(0xFFFF6B6B),
            fontSize = 40.sp,
            fontWeight = FontWeight.Black
        )
        if (newRecord) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "★ NOUVEAU RECORD ★",
                color = Color(0xFFFFD54F),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(text = "Score : $score", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text(text = "Meilleur : $best", color = Color(0xFFB9A7FF), fontSize = 16.sp)
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onRetry,
            modifier = Modifier
                .height(54.dp)
                .width(230.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4))
        ) {
            Text(text = "REJOUER", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = onMenu) {
            Text(text = "MENU", color = Color(0xFFB9A7FF), fontSize = 15.sp)
        }
    }
}
