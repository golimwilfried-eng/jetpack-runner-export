package com.example.jetpackrunner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateFloatAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawRect
import androidx.compose.ui.draw.drawText
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.drawCircle
import androidx.compose.ui.graphics.drawscope.drawPath
import androidx.compose.ui.graphics.drawscope.drawRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.jetpackrunner.ui.theme.JetpackRunnerTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            JetpackRunnerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    GameScreen()
                }
            }
        }
    }
}

enum class GameState {
    MENU, PLAYING, GAME_OVER
}

data class Player(
    val x: Float = 60f,
    var y: Float = 0f,
    var velocity: Float = 0f,
    val radius: Float = 24f
)

data class Obstacle(
    var x: Float,
    var y: Float,
    val width: Float = 60f,
    val height: Float,
    val gap: Float = 200f,
    val isTop: Boolean
)

data class Coin(
    var x: Float,
    var y: Float,
    val radius: Float = 16f,
    var collected: Boolean = false
)

@Composable
fun GameScreen() {
    var gameState by remember { mutableStateOf(GameState.MENU) }
    var score by remember { mutableStateOf(0) }
    var highScore by remember { mutableStateOf(0) }
    var distance by remember { mutableStateOf(0f) }
    var gameSpeed by remember { mutableStateOf(4f) }
    var player by remember { mutableStateOf(Player(y = 0f)) }
    var obstacles by remember { mutableStateOf<List<Obstacle>>(emptyList()) }
    var coins by remember { mutableStateOf<List<Coin>>(emptyList()) }
    var isPressed by remember { mutableStateOf(false) }
    var backgroundOffset by remember { mutableStateOf(0f) }
    var screenSize by remember { mutableStateOf(Size(0f, 0f)) }
    var gravity by remember { mutableStateOf(0.45f) }
    var jetpackForce by remember { mutableStateOf(-0.75f) }

    val infiniteTransition = rememberInfiniteTransition(label = "")
    val animBackground by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animationSpec = tween(durationMillis = 20000, delayMillis = 0, easing = { it }),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "backgroundScroll"
    )

    // Game loop
    LaunchedEffect(gameState) {
        if (gameState == GameState.PLAYING) {
            while (gameState == GameState.PLAYING) {
                delay(16) // ~60fps
                
                // Apply gravity or jetpack
                if (isPressed) {
                    player.velocity = (player.velocity + jetpackForce).coerceAtLeast(-12f)
                } else {
                    player.velocity += gravity
                }
                player.y += player.velocity
                
                // Update distance and score
                distance += gameSpeed * 0.5f
                score = (distance * 0.1f).toInt()
                
                // Increase game speed over time
                gameSpeed = (4f + distance * 0.0008f).coerceAtMost(18f)
                gravity = 0.45f + distance * 0.00002f
                jetpackForce = -0.75f - distance * 0.00005f
                
                // Scroll background
                backgroundOffset = (backgroundOffset + gameSpeed) % screenSize.width
                
                // Move obstacles
                val newObstacles = obstacles.map { obs ->
                    obs.copy(x = obs.x - gameSpeed)
                }.filter { it.x + it.width > -50 }.toMutableList()
                
                // Move coins
                val newCoins = coins.map { coin ->
                    coin.copy(x = coin.x - gameSpeed)
                }.filter { !it.collected && it.x + it.radius > -50 }.toMutableList()
                
                // Spawn new obstacles
                if (obstacles.isEmpty() || obstacles.last().x < screenSize.width - 300) {
                    val gapY = (screenSize.height * 0.3f + (Math.random() * (screenSize.height * 0.4f))).toFloat()
                    val gapHeight = 200f + (Math.random() * 80f).toFloat()
                    newObstacles.add(Obstacle(
                        x = screenSize.width + 50,
                        y = 0f,
                        height = gapY,
                        isTop = true
                    ))
                    newObstacles.add(Obstacle(
                        x = screenSize.width + 50,
                        y = gapY + gapHeight,
                        height = screenSize.height - gapY - gapHeight,
                        isTop = false
                    ))
                }
                
                // Spawn coins
                if (coins.isEmpty() || coins.last().x < screenSize.width - 400) {
                    if (Math.random() < 0.7) {
                        val coinY = (screenSize.height * 0.2f + (Math.random() * (screenSize.height * 0.6f))).toFloat()
                        newCoins.add(Coin(
                            x = screenSize.width + 50,
                            y = coinY
                        ))
                    }
                }
                
                obstacles = newObstacles
                coins = newCoins
                
                // Check collisions
                val playerRect = Rect(
                    left = player.x - player.radius,
                    top = player.y - player.radius,
                    right = player.x + player.radius,
                    bottom = player.y + player.radius
                )
                
                // Screen bounds collision
                if (player.y - player.radius < 0 || player.y + player.radius > screenSize.height) {
                    gameState = GameState.GAME_OVER
                    highScore = maxOf(highScore, score)
                }
                
                // Obstacle collision
                for (obs in obstacles) {
                    val obsRect = Rect(
                        left = obs.x,
                        top = obs.y,
                        right = obs.x + obs.width,
                        bottom = obs.y + obs.height
                    )
                    if (playerRect.intersects(obsRect)) {
                        gameState = GameState.GAME_OVER
                        highScore = maxOf(highScore, score)
                        break
                    }
                }
                
                // Coin collection
                for (coin in coins) {
                    if (!coin.collected) {
                        val dx = player.x - coin.x
                        val dy = player.y - coin.y
                        val dist = Math.sqrt(dx * dx + dy * dy).toFloat()
                        if (dist < player.radius + coin.radius) {
                            coin.collected = true
                            score += 100
                        }
                    }
                }
            }
        }
    }

    // Handle touch input
    val touchModifier = Modifier
        .fillMaxSize()
        .pointerInput(Unit) {
            detectTapGestures(
                onTap = { },
                onLongPress = { },
                onDoubleTap = { },
                onPress = { isPressed = true },
                onRelease = { isPressed = false }
            )
        }

    Box(modifier = Modifier.fillMaxSize().onGloballyPositioned { layout ->
        screenSize = Size(layout.size.width.toFloat(), layout.size.height.toFloat())
        if (player.y == 0f) {
            player = player.copy(y = layout.size.height / 2f)
        }
    }) {
        Canvas(modifier = touchModifier) {
            val width = size.width
            val height = size.height
            
            // Draw background layers (parallax)
            drawBackground(width, height, animBackground)
            
            // Draw obstacles
            for (obs in obstacles) {
                drawObstacle(obs, width, height)
            }
            
            // Draw coins
            for (coin in coins) {
                if (!coin.collected) {
                    drawCoin(coin, width, height)
                }
            }
            
            // Draw player with jetpack effect
            drawPlayer(player, width, height, isPressed, infiniteTransition)
        }
        
        // UI Overlay
        Column(modifier = Modifier.fillMaxSize()) {
            // Top score bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .background(Color(0x80000000), RoundedCornerShape(12.dp))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Score: $score",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Best: $highScore",
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }
            
            // Game state overlays
            when (gameState) {
                GameState.MENU -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(24.dp)
                                    .background(Color(0xCC000000), RoundedCornerShape(16.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "JETPACK RUNNER",
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFBB86FC)
                                    )
                                    Text(
                                        text = "Hold screen to fly\nRelease to fall\nAvoid obstacles\nCollect coins",
                                        fontSize = 18.sp,
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                    androidx.compose.material3.Button(
                                        onClick = { 
                                            resetGame()
                                            gameState = GameState.PLAYING 
                                        },
                                        modifier = Modifier.padding(top = 24.dp).fillMaxWidth()
                                    ) {
                                        Text(text = "START", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
                GameState.GAME_OVER -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(24.dp)
                                    .background(Color(0xCC000000), RoundedCornerShape(16.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "GAME OVER",
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFCF6679)
                                    )
                                    Text(
                                        text = "Score: $score\nBest: $highScore",
                                        fontSize = 22.sp,
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                    androidx.compose.material3.Button(
                                        onClick = { 
                                            resetGame()
                                            gameState = GameState.PLAYING 
                                        },
                                        modifier = Modifier.padding(top = 24.dp).fillMaxWidth()
                                    ) {
                                        Text(text = "RETRY", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
                GameState.PLAYING -> {}
            }
        }
    }
    
    fun resetGame() {
        player = Player(y = screenSize.height / 2f)
        obstacles = emptyList()
        coins = emptyList()
        score = 0
        distance = 0f
        gameSpeed = 4f
        gravity = 0.45f
        jetpackForce = -0.75f
        backgroundOffset = 0f
        isPressed = false
    }
}

fun Canvas.drawBackground(width: Float, height: Float, animOffset: Float) {
    // Sky gradient
    val skyPath = Path()
    skyPath.moveTo(0f, 0f)
    skyPath.lineTo(width, 0f)
    skyPath.lineTo(width, height)
    skyPath.lineTo(0f, height)
    skyPath.close()
    drawPath(skyPath, Color(0xFF0D1B2A), style = androidx.compose.ui.graphics.Paint.Style.Fill)
    
    // Stars (parallax)
    for (i in 0..30) {
        val starX = (i * 120f + animOffset * 0.1f) % width
        val starY = (i * 73f + i * 17f) % (height * 0.8f)
        val alpha = 0.3f + 0.7f * (Math.sin((animOffset + i * 100) * 0.01f) * 0.5f + 0.5f)
        drawCircle(Color.White.copy(alpha = alpha), Offset(starX, starY), 1.5f)
    }
    
    // Distant hills (parallax)
    val hillPath = Path()
    val hillOffset = (animOffset * 0.3f) % width
    hillPath.moveTo(-hillOffset, height * 0.75f)
    for (x in 0..(width / 80).toInt() + 2) {
        val hx = x * 80f - hillOffset
        val hy = height * 0.75f + (Math.sin(x * 0.5f + animOffset * 0.002f) * 30f).toFloat()
        hillPath.lineTo(hx, hy)
    }
    hillPath.lineTo(width + 100f, height)
    hillPath.lineTo(-100f, height)
    hillPath.close()
    drawPath(hillPath, Color(0xFF1B263B), style = androidx.compose.ui.graphics.Paint.Style.Fill)
    
    // Mid hills
    val midHillPath = Path()
    val midHillOffset = (animOffset * 0.5f) % width
    midHillPath.moveTo(-midHillOffset, height * 0.85f)
    for (x in 0..(width / 60).toInt() + 2) {
        val hx = x * 60f - midHillOffset
        val hy = height * 0.85f + (Math.sin(x * 0.7f + animOffset * 0.003f) * 20f).toFloat()
        midHillPath.lineTo(hx, hy)
    }
    midHillPath.lineTo(width + 100f, height)
    midHillPath.lineTo(-100f, height)
    midHillPath.close()
    drawPath(midHillPath, Color(0xFF415A77), style = androidx.compose.ui.graphics.Paint.Style.Fill)
    
    // Ground
    val groundPath = Path()
    val groundOffset = (animOffset) % width
    groundPath.moveTo(-groundOffset, height)
    for (x in 0..(width / 40).toInt() + 2) {
        val gx = x * 40f - groundOffset
        val gy = height - (Math.sin(x * 0.3f + animOffset * 0.005f) * 15f + 30f).toFloat()
        groundPath.lineTo(gx, gy)
    }
    groundPath.lineTo(width + 100f, height)
    groundPath.lineTo(-100f, height)
    groundPath.close()
    drawPath(groundPath, Color(0xFF778DA9), style = androidx.compose.ui.graphics.Paint.Style.Fill)
}

fun Canvas.drawObstacle(obs: Obstacle, width: Float, height: Float) {
    val rect = androidx.compose.ui.geometry.Rect(
        left = obs.x,
        top = obs.y,
        right = obs.x + obs.width,
        bottom = obs.y + obs.height
    )
    
    // Pipe body
    drawRect(
        color = Color(0xFF2E7D32),
        topLeft = Offset(obs.x, obs.y),
        size = androidx.compose.ui.geometry.Size(obs.width, obs.height)
    )
    
    // Pipe cap
    val capHeight = 20f
    val capWidth = obs.width + 10f
    val capY = if (obs.isTop) obs.y + obs.height - capHeight else obs.y
    drawRect(
        color = Color(0xFF1B5E20),
        topLeft = Offset(obs.x - 5f, capY),
        size = androidx.compose.ui.geometry.Size(capWidth, capHeight)
    )
    
    // Pipe detail lines
    val linePaint = androidx.compose.ui.graphics.Paint()
    linePaint.color = Color(0xFF1B5E20)
    linePaint.strokeWidth = 2f
    for (i in 0..2) {
        val lineX = obs.x + obs.width * i / 3f + 5f
        drawLine(
            start = Offset(lineX, obs.y),
            end = Offset(lineX, obs.y + obs.height),
            color = Color(0xFF1B5E20),
            strokeWidth = 2f
        )
    }
}

fun Canvas.drawCoin(coin: Coin, width: Float, height: Float) {
    val pulse = (System.currentTimeMillis() % 1000) / 1000f
    val scale = 1f + 0.15f * Math.sin(pulse * 2 * Math.PI)
    val r = coin.radius * scale
    
    // Coin glow
    drawCircle(
        color = Color(0xFFFFD700).copy(alpha = 0.3f),
        center = Offset(coin.x, coin.y),
        radius = r + 4f
    )
    
    // Coin body
    drawCircle(
        color = Color(0xFFFFD700),
        center = Offset(coin.x, coin.y),
        radius = r
    )
    
    // Coin inner circle
    drawCircle(
        color = Color(0xFFF9C74F),
        center = Offset(coin.x, coin.y),
        radius = r * 0.7f
    )
    
    // Dollar sign
    drawText(
        text = "\$",
        topLeft = Offset(coin.x - r * 0.35f, coin.y - r * 0.5f),
        color = Color(0xFF8B6914),
        fontSize = r * 1.2f,
        fontWeight = FontWeight.Bold
    )
}

fun Canvas.drawPlayer(
    player: Player,
    width: Float,
    height: Float,
    isPressed: Boolean,
    transition: InfiniteTransition
) {
    val pulse = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animationSpec = tween(800, easing = { it }),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "pulse"
    ).value
    
    val x = player.x
    val y = player.y
    val r = player.radius
    
    // Jetpack flame when pressed
    if (isPressed) {
        val flameHeight = 25f + 15f * pulse
        val flamePath = Path()
        flamePath.moveTo(x - r * 0.8f, y + r * 0.5f)
        flamePath.lineTo(x - r * 0.3f, y + r * 0.5f + flameHeight)
        flamePath.lineTo(x - r * 1.3f, y + r * 0.5f + flameHeight * 0.7f)
        flamePath.close()
        
        // Outer flame
        drawPath(flamePath, Color(0xFFFF6B00), style = androidx.compose.ui.graphics.Paint.Style.Fill)
        
        // Inner flame
        val innerPath = Path()
        innerPath.moveTo(x - r * 0.7f, y + r * 0.5f)
        innerPath.lineTo(x - r * 0.4f, y + r * 0.5f + flameHeight * 0.8f)
        innerPath.lineTo(x - r * 1.0f, y + r * 0.5f + flameHeight * 0.5f)
        innerPath.close()
        drawPath(innerPath, Color(0xFFFFD700), style = androidx.compose.ui.graphics.Paint.Style.Fill)
        
        // Flame particles
        for (i in 0..3) {
            val px = x - r * (0.7f + 0.3f * Math.random()) - 5f
            val py = y + r * 0.5f + (Math.random() * flameHeight).toFloat()
            val pr = (2f + 3f * Math.random()).toFloat()
            drawCircle(Color(0xFFFF6B00).copy(alpha = 0.6f), Offset(px, py), pr)
        }
    }
    
    // Jetpack body
    drawRect(
        color = Color(0xFF37474F),
        topLeft = Offset(x - r * 1.2f, y - r * 0.8f),
        size = androidx.compose.ui.geometry.Size(r * 0.6f, r * 1.6f)
    )
    drawRect(
        color = Color(0xFF546E7A),
        topLeft = Offset(x - r * 1.15f, y - r * 0.7f),
        size = androidx.compose.ui.geometry.Size(r * 0.5f, r * 0.3f)
    )
    drawRect(
        color = Color(0xFF546E7A),
        topLeft = Offset(x - r * 1.15f, y + r * 0.2f),
        size = androidx.compose.ui.geometry.Size(r * 0.5f, r * 0.3f)
    )
    
    // Player body (character)
    val bodyPath = Path()
    bodyPath.addCircle(x, y, r, androidx.compose.ui.graphics.Path.Direction.CW)
    drawPath(bodyPath, Color(0xFF42A5F5), style = androidx.compose.ui.graphics.Paint.Style.Fill)
    
    // Body highlight
    drawCircle(
        color = Color(0xFF90CAF9),
        center = Offset(x - r * 0.3f, y - r * 0.3f),
        radius = r * 0.4f
    )
    
    // Face - eyes
    val eyeY = y - r * 0.15f
    val eyeOffset = r * 0.35f
    
    // Left eye
    drawCircle(Color.White, Offset(x - eyeOffset, eyeY), r * 0.22f)
    drawCircle(Color(0xFF1565C0), Offset(x - eyeOffset + (if (isPressed) r * 0.05f else 0f), eyeY), r * 0.12f)
    
    // Right eye
    drawCircle(Color.White, Offset(x + eyeOffset, eyeY), r * 0.22f)
    drawCircle(Color(0xFF1565C0), Offset(x + eyeOffset + (if (isPressed) r * 0.05f else 0f), eyeY), r * 0.12f)
    
    // Mouth
    val mouthPath = Path()
    val mouthY = y + r * 0.25f
    if (isPressed) {
        mouthPath.moveTo(x - r * 0.2f, mouthY)
        mouthPath.cubicTo(x - r * 0.2f, mouthY + r * 0.15f, x + r * 0.2f, mouthY + r * 0.15f, x + r * 0.2f, mouthY)
    } else {
        mouthPath.moveTo(x - r * 0.2f, mouthY)
        mouthPath.cubicTo(x - r * 0.2f, mouthY - r * 0.1f, x + r * 0.2f, mouthY - r * 0.1f, x + r * 0.2f, mouthY)
    }
    drawPath(mouthPath, Color(0xFF0D47A1), style = androidx.compose.ui.graphics.Paint.Style.Stroke, strokeWidth = 3f)
    
    // Helmet/headgear accent
    val helmetPath = Path()
    helmetPath.moveTo(x - r * 0.7f, y - r * 0.7f)
    helmetPath.cubicTo(x - r * 0.7f, y - r * 0.9f, x + r * 0.7f, y - r * 0.9f, x + r * 0.7f, y - r * 0.7f)
    helmetPath.cubicTo(x + r * 0.7f, y - r * 0.5f, x - r * 0.7f, y - r * 0.5f, x - r * 0.7f, y - r * 0.7f)
    drawPath(helmetPath, Color(0xFF1E88E5).copy(alpha = 0.6f), style = androidx.compose.ui.graphics.Paint.Style.Fill)
}
