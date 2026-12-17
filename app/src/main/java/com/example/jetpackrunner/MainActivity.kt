package com.example.jetpackrunner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jetpackrunner.ui.theme.JetpackRunnerTheme
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            JetpackRunnerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF0D1B2A)
                ) {
                    GameScreen()
                }
            }
        }
    }
}

private enum class GameState { MENU, PLAYING, GAME_OVER }

private class Obstacle(
    var x: Float,
    val gapY: Float,
    val gapHeight: Float,
    val width: Float
)

private class Coin(
    var x: Float,
    var y: Float
)

@Composable
fun GameScreen() {
    var gameState by remember { mutableStateOf(GameState.MENU) }
    var score by remember { mutableIntStateOf(0) }
    var best by remember { mutableIntStateOf(0) }
    var playerY by remember { mutableFloatStateOf(0f) }
    var velocity by remember { mutableFloatStateOf(0f) }
    var pressed by remember { mutableStateOf(false) }
    var distance by remember { mutableFloatStateOf(0f) }
    var coinScore by remember { mutableIntStateOf(0) }
    var screenW by remember { mutableFloatStateOf(0f) }
    var screenH by remember { mutableFloatStateOf(0f) }
    var tick by remember { mutableIntStateOf(0) }
    val obstacles = remember { mutableStateListOf<Obstacle>() }
    val coins = remember { mutableStateListOf<Coin>() }

    val playerX = screenW * 0.22f
    val playerR = screenW / 360f * 15f

    fun resetGame() {
        playerY = screenH / 2f
        velocity = 0f
        pressed = false
        distance = 0f
        coinScore = 0
        score = 0
        obstacles.clear()
        coins.clear()
        gameState = GameState.PLAYING
    }

    fun endGame() {
        if (gameState != GameState.PLAYING) return
        gameState = GameState.GAME_OVER
        best = max(best, score)
        pressed = false
    }

    // ---------------- Game loop ----------------
    LaunchedEffect(gameState) {
        if (gameState != GameState.PLAYING) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (gameState == GameState.PLAYING) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
            last = now
            tick += 1
            val u = if (screenW > 0f) screenW / 360f else 2f
            val w = screenW
            val h = screenH

            // Difficulty
            val run = distance / u
            val speed = u * (150f + min(150f, run * 0.02f))
            val gravity = u * 1500f
            val thrust = -u * 2900f
            val maxFall = u * 900f
            val maxRise = -u * 780f

            // Player physics
            velocity = if (pressed) max(maxRise, velocity + thrust * dt)
            else min(maxFall, velocity + gravity * dt)
            playerY += velocity * dt
            if (playerY - playerR < 0f || playerY + playerR > h) {
                endGame()
                break
            }

            // World advance
            distance += speed * dt
            val baseScore = (run * 0.1f).toInt()
            score = baseScore + coinScore

            // Move obstacles
            var i = obstacles.size - 1
            while (i >= 0) {
                val o = obstacles[i]
                o.x -= speed * dt
                if (o.x + o.width < -u * 30f) obstacles.removeAt(i)
                i -= 1
            }

            // Move coins
            i = coins.size - 1
            while (i >= 0) {
                val c = coins[i]
                c.x -= speed * dt
                if (c.x < -u * 20f) coins.removeAt(i)
                i -= 1
            }

            // Spawn obstacles (pipes with a gap)
            val spawnGap = u * (215f - min(60f, run * 0.008f))
            if (obstacles.isEmpty() || obstacles.last().x < w - spawnGap) {
                val gapHeight = u * (150f - min(42f, run * 0.01f))
                val minGapY = h * 0.18f
                val maxGapY = h * 0.80f - gapHeight
                val gapY = if (maxGapY > minGapY) minGapY + Random.nextFloat() * (maxGapY - minGapY) else minGapY
                obstacles.add(
                    Obstacle(
                        x = w + u * 30f,
                        gapY = gapY,
                        gapHeight = gapHeight,
                        width = u * 26f
                    )
                )
            }

            // Spawn coins
            if (coins.isEmpty() || coins.last().x < w - u * 190f) {
                if (Random.nextFloat() < 0.8f) {
                    coins.add(Coin(x = w + u * 30f, y = h * (0.2f + Random.nextFloat() * 0.55f)))
                }
            }

            // Player bounding box
            val pLeft = playerX - playerR
            val pRight = playerX + playerR
            val pTop = playerY - playerR
            val pBottom = playerY + playerR

            // Collision with obstacles
            var dead = false
            for (o in obstacles) {
                val hitX = pRight > o.x && pLeft < o.x + o.width
                val inGap = pTop > o.gapY + u * 6f && pBottom < o.gapY + o.gapHeight - u * 6f
                if (hitX && !inGap) {
                    dead = true
                    break
                }
            }
            if (dead) {
                endGame()
                break
            }

            // Coin collection
            val pickup = playerR + u * 14f
            i = coins.size - 1
            while (i >= 0) {
                val c = coins[i]
                val dx = c.x - playerX
                val dy = c.y - playerY
                if (dx * dx + dy * dy < pickup * pickup) {
                    coins.removeAt(i)
                    coinScore += 100
                    score += 100
                }
                i -= 1
            }
        }
    }

    // ---------------- Input ----------------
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
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        pressed = true
                        waitForUpOrCancellation()
                        pressed = false
                    }
                }
        ) {
            // Read state so the canvas redraws every frame.
            val t = tick
            val u = size.width / 360f
            val w = size.width
            val h = size.height
            val p = pressed
            drawWorld(w, h, distance, u, t)
            for (o in obstacles) drawObstacle(o, w, h, u)
            for (c in coins) drawCoin(c, w, u, t)
            drawPlayer(playerX, playerY, playerR, p, t, u)
        }

        // ---------------- HUD & overlays ----------------
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .padding(start = 14.dp, top = 18.dp)
                    .background(Color(0x99000000), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SCORE  $score",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "BEST  $best",
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 12.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            when (gameState) {
                GameState.MENU -> CenterOverlay {
                    Text(
                        text = "JETPACK\nRUNNER",
                        color = Color(0xFFBB86FC),
                        fontSize = 42.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        lineHeight = 44.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Maintiens l'écran pour voler\nRelâche pour tomber\nÉvite les tuyaux, ramasse les pièces",
                        color = Color.White,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                    Button(
                        onClick = { resetGame() },
                        modifier = Modifier
                            .height(52.dp)
                            .width(220.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4))
                    ) {
                        Text(text = "JOUER", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                GameState.GAME_OVER -> CenterOverlay {
                    Text(
                        text = "GAME OVER",
                        color = Color(0xFFFF6B6B),
                        fontSize = 40.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Score : $score",
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Meilleur : $best",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                    Button(
                        onClick = { resetGame() },
                        modifier = Modifier
                            .height(52.dp)
                            .width(220.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4))
                    ) {
                        Text(text = "REJOUER", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                GameState.PLAYING -> { /* nothing */ }
            }
        }
    }
}

@Composable
private fun CenterOverlay(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .background(Color(0xE60B1320), RoundedCornerShape(22.dp))
                .padding(horizontal = 26.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            content()
        }
    }
}

// ---------------- Drawing ----------------

private fun DrawScope.drawWorld(w: Float, h: Float, dist: Float, u: Float, t: Int) {
    // Sky bands
    drawRect(color = Color(0xFF0B1A2A), topLeft = Offset.Zero, size = Size(w, h))
    drawRect(color = Color(0xFF10263B), topLeft = Offset(0f, h * 0.32f), size = Size(w, h * 0.68f))
    drawRect(color = Color(0xFF17324A), topLeft = Offset(0f, h * 0.58f), size = Size(w, h * 0.42f))

    // Stars (slow parallax)
    val starShift = (dist * 0.05f) % w
    for (i in 0 until 46) {
        val sx = ((i * 97f + 31f - starShift) % w + w) % w
        val sy = ((i * 61f + 17f) % (h * 0.58f)) + u * 5f
        val twinkle = 0.35f + 0.45f * ((sin(i * 1.7f + t * 0.06f) + 1f) / 2f)
        val r = if (i % 5 == 0) u * 1.8f else u * 1.0f
        drawCircle(color = Color.White.copy(alpha = twinkle), radius = r, center = Offset(sx, sy))
    }

    // Moon
    drawCircle(color = Color(0xFFFFF3C4).copy(alpha = 0.9f), radius = u * 20f, center = Offset(w * 0.82f, h * 0.16f))
    drawCircle(color = Color(0xFF10263B), radius = u * 17f, center = Offset(w * 0.82f + u * 7f, h * 0.16f - u * 4f))

    // Distant hills (parallax 0.15)
    hillLayer(w, h, dist, 0.15f, base = h * 0.70f, amp = u * 26f, period = u * 90f, color = Color(0xFF16324A))
    // Mid hills (parallax 0.35)
    hillLayer(w, h, dist, 0.35f, base = h * 0.80f, amp = u * 20f, period = u * 64f, color = Color(0xFF214A63))
    // Near hills (parallax 0.6)
    hillLayer(w, h, dist, 0.60f, base = h * 0.885f, amp = u * 14f, period = u * 46f, color = Color(0xFF2D6076))

    // Ground
    val groundTop = h * 0.925f
    drawRect(color = Color(0xFF0A1420), topLeft = Offset(0f, groundTop), size = Size(w, h - groundTop))
    drawRect(color = Color(0xFF3D7A8C), topLeft = Offset(0f, groundTop), size = Size(w, u * 3f))
    val dash = u * 46f
    val off = dist % dash
    var x = -off
    while (x < w) {
        drawRect(
            color = Color(0xFF4FA3B8).copy(alpha = 0.8f),
            topLeft = Offset(x, groundTop + u * 10f),
            size = Size(u * 22f, u * 3f)
        )
        x += dash
    }

    // Ground glow line
    drawRect(
        color = Color(0xFF7FD8E8).copy(alpha = 0.55f),
        topLeft = Offset(0f, groundTop - u * 1.5f),
        size = Size(w, u * 1.5f)
    )
}

private fun DrawScope.hillLayer(
    w: Float,
    h: Float,
    dist: Float,
    factor: Float,
    base: Float,
    amp: Float,
    period: Float,
    color: Color
) {
    val offset = dist * factor
    val path = Path()
    path.moveTo(0f, h)
    val step = w / 70f
    var x = 0f
    while (x <= w + step) {
        val y = base + amp * sin((x + offset) / period * 2f * Math.PI.toFloat())
        path.lineTo(x, y)
        x += step
    }
    path.lineTo(w, h)
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawObstacle(o: Obstacle, w: Float, h: Float, u: Float) {
    val body = Color(0xFF2E9B4F)
    val edge = Color(0xFF1B5E20)
    val light = Color(0xFF66D17A)
    val capH = u * 15f
    val capExtra = u * 5f

    // Top pipe
    val topH = max(0f, o.gapY)
    drawRect(body, Offset(o.x, 0f), Size(o.width, topH))
    drawRect(light, Offset(o.x + u * 5f, 0f), Size(u * 4f, topH))
    // Bottom pipe
    val botTop = o.gapY + o.gapHeight
    val botH = max(0f, h - botTop)
    drawRect(body, Offset(o.x, botTop), Size(o.width, botH))
    drawRect(light, Offset(o.x + u * 5f, botTop), Size(u * 4f, botH))

    // Caps
    drawRoundRect(
        color = edge,
        topLeft = Offset(o.x - capExtra, topH - capH),
        size = Size(o.width + capExtra * 2f, capH),
        cornerRadius = CornerRadius(u * 3f, u * 3f)
    )
    drawRoundRect(
        color = edge,
        topLeft = Offset(o.x - capExtra, botTop),
        size = Size(o.width + capExtra * 2f, capH),
        cornerRadius = CornerRadius(u * 3f, u * 3f)
    )

    // Warning stripes on the gap edges
    drawRect(
        color = Color(0xFFFFD54F).copy(alpha = 0.9f),
        topLeft = Offset(o.x, topH - capH * 0.35f),
        size = Size(o.width, u * 2.4f)
    )
    drawRect(
        color = Color(0xFFFFD54F).copy(alpha = 0.9f),
        topLeft = Offset(o.x, botTop + capH * 0.35f),
        size = Size(o.width, u * 2.4f)
    )
}

private fun DrawScope.drawCoin(c: Coin, w: Float, u: Float, t: Int) {
    val pulse = 0.85f + 0.15f * sin(t * 0.12f + c.x * 0.03f)
    val r = u * 9f * pulse
    drawCircle(color = Color(0xFFFFD700).copy(alpha = 0.22f), radius = r * 1.9f, center = Offset(c.x, c.y))
    drawCircle(color = Color(0xFFFFC107), radius = r, center = Offset(c.x, c.y))
    drawCircle(color = Color(0xFFFFF176), radius = r * 0.62f, center = Offset(c.x, c.y))
    drawRect(
        color = Color(0xFFB8860B),
        topLeft = Offset(c.x - u * 1.6f, c.y - r * 0.5f),
        size = Size(u * 3.2f, r)
    )
}

private fun DrawScope.drawPlayer(px: Float, py: Float, r: Float, pressed: Boolean, t: Int, u: Float) {
    // Jetpack flame when holding
    if (pressed) {
        val flick = 0.65f + 0.35f * sin(t * 0.9f)
        val fp = Path()
        fp.moveTo(px - r * 0.72f, py + r * 0.15f)
        fp.lineTo(px - r * 1.55f - r * flick, py + r * 0.85f)
        fp.lineTo(px - r * 0.72f, py + r * 1.5f)
        fp.close()
        drawPath(fp, Color(0xFFFF6D00))
        val fp2 = Path()
        fp2.moveTo(px - r * 0.82f, py + r * 0.45f)
        fp2.lineTo(px - r * 1.25f - r * flick * 0.5f, py + r * 0.85f)
        fp2.lineTo(px - r * 0.82f, py + r * 1.2f)
        fp2.close()
        drawPath(fp2, Color(0xFFFFD600))
    }

    // Jetpack pack
    drawRoundRect(
        color = Color(0xFF546E7A),
        topLeft = Offset(px - r * 0.98f, py - r * 0.72f),
        size = Size(r * 0.62f, r * 1.44f),
        cornerRadius = CornerRadius(r * 0.22f, r * 0.22f)
    )
    drawRoundRect(
        color = Color(0xFF90A4AE),
        topLeft = Offset(px - r * 0.92f, py - r * 0.5f),
        size = Size(r * 0.34f, r * 0.34f),
        cornerRadius = CornerRadius(r * 0.1f, r * 0.1f)
    )

    // Body
    drawCircle(color = Color(0xFF42A5F5), radius = r, center = Offset(px, py))

    // Helmet dome
    drawArc(
        color = Color(0xFF1E88E5),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(px - r * 0.92f, py - r * 0.95f),
        size = Size(r * 1.84f, r * 1.5f)
    )

    // Goggles
    drawRoundRect(
        color = Color(0xFF0D47A1),
        topLeft = Offset(px - r * 0.62f, py - r * 0.30f),
        size = Size(r * 1.24f, r * 0.56f),
        cornerRadius = CornerRadius(r * 0.28f, r * 0.28f)
    )
    drawCircle(color = Color.White, radius = r * 0.21f, center = Offset(px - r * 0.28f, py - r * 0.03f))
    drawCircle(color = Color.White, radius = r * 0.21f, center = Offset(px + r * 0.28f, py - r * 0.03f))
    drawCircle(
        color = Color(0xFF0D47A1),
        radius = r * 0.1f,
        center = Offset(px - r * 0.28f + r * 0.07f, py - r * 0.03f)
    )
    drawCircle(
        color = Color(0xFF0D47A1),
        radius = r * 0.1f,
        center = Offset(px + r * 0.28f + r * 0.07f, py - r * 0.03f)
    )

    // Mouth: smile when flying, small "o" when falling
    if (pressed) {
        drawArc(
            color = Color(0xFF0D47A1),
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(px - r * 0.3f, py + r * 0.1f),
            size = Size(r * 0.6f, r * 0.4f),
            style = Stroke(width = r * 0.1f)
        )
    } else {
        drawCircle(
            color = Color(0xFF0D47A1),
            radius = r * 0.14f,
            center = Offset(px, py + r * 0.42f)
        )
    }

    // Scarf / exhaust accent
    drawLine(
        color = Color(0xFFFF7043),
        start = Offset(px - r * 0.9f, py + r * 0.1f),
        end = Offset(px - r * 1.5f - r * 0.25f * sin(t * 0.5f), py + r * 0.35f),
        strokeWidth = r * 0.16f
    )
}
