package com.example.jetpackrunner

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private fun hash01(a: Int, b: Int): Float {
    val v = sin(a * 127.1f + b * 311.7f) * 43758.5453f
    return v - floor(v)
}

/** Ciel nocturne : dégradé, étoiles scintillantes et pleine lune. */
internal fun DrawScope.drawSky(w: Float, h: Float, t: Int, scroll: Float, u: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF05020F), Color(0xFF0B0424), Color(0xFF1A0A3C),
                Color(0xFF351053), Color(0xFF5A1466)
            ),
            startY = 0f,
            endY = h * 0.9f
        ),
        topLeft = Offset.Zero,
        size = Size(w, h)
    )

    val shift = scroll * 0.02f
    for (i in 0 until 60) {
        val sx = ((i * 113f + 17f - shift) % w + w) % w
        val sy = (i * 67f + 21f) % (h * 0.56f) + u * 4f
        val tw = 0.35f + 0.55f * ((sin(i * 1.7f + t * 0.055f) + 1f) / 2f)
        val rr = if (i % 6 == 0) u * 2.0f else u * 1.1f
        drawCircle(Color(0xFFE9E1FF).copy(alpha = tw), rr, Offset(sx, sy))
    }

    // Lune
    val mx = w * 0.79f
    val my = h * 0.155f
    val mr = u * 24f
    drawCircle(Color(0xFFFFE9A8).copy(alpha = 0.07f), mr * 2.1f, Offset(mx, my))
    drawCircle(Color(0xFFFFE9A8).copy(alpha = 0.14f), mr * 1.5f, Offset(mx, my))
    drawCircle(Color(0xFFFFF1C4), mr, Offset(mx, my))
    drawCircle(Color(0xFFE6CF8F).copy(alpha = 0.55f), mr * 0.22f, Offset(mx - mr * 0.35f, my - mr * 0.15f))
    drawCircle(Color(0xFFE6CF8F).copy(alpha = 0.45f), mr * 0.16f, Offset(mx + mr * 0.28f, my + mr * 0.25f))
    drawCircle(Color(0xFFE6CF8F).copy(alpha = 0.40f), mr * 0.12f, Offset(mx + mr * 0.10f, my - mr * 0.42f))

    drawShootingStar(w, h, t, u)
}

/** Étoile filante : une traînée brève qui traverse le ciel toutes les ~4,3 s (aucun état ajouté). */
private fun DrawScope.drawShootingStar(w: Float, h: Float, t: Int, u: Float) {
    val period = 260
    val phase = t % period
    if (phase > 34) return
    val progress = phase / 34f
    val startX = w * 0.88f
    val startY = h * 0.08f
    val endX = w * 0.36f
    val endY = h * 0.34f
    val x = startX + (endX - startX) * progress
    val y = startY + (endY - startY) * progress
    val tailT = (progress - 0.28f).coerceAtLeast(0f)
    val tailX = startX + (endX - startX) * tailT
    val tailY = startY + (endY - startY) * tailT
    val alpha = (sin(progress * Math.PI) * 0.85f).toFloat().coerceIn(0f, 1f)
    if (alpha <= 0f) return
    drawLine(
        color = Color(0xFFB3E5FC).copy(alpha = alpha * 0.75f),
        start = Offset(tailX, tailY),
        end = Offset(x, y),
        strokeWidth = u * 2.2f,
        cap = StrokeCap.Round
    )
    drawCircle(Color.White.copy(alpha = alpha), u * 2.6f, Offset(x, y))
}

/** Deux rangées d'immeubles néon en parallaxe (lointaine puis proche). */
internal fun DrawScope.drawCity(w: Float, h: Float, scroll: Float, u: Float) {
    // Ville lointaine
    run {
        val base = h * 0.80f
        val step = u * 42f
        val count = (w / step).toInt() + 3
        val shift = (scroll * 0.10f) % step
        for (i in -1..count) {
            val seed = i + 1000
            val hp = 0.35f + 0.65f * hash01(seed, 3)
            val bh = h * 0.14f + hp * h * 0.24f
            val bw = step * (0.62f + 0.30f * hash01(seed, 5))
            val x = i * step - shift
            drawRect(Color(0xFF1A0E3C), Offset(x, base - bh), Size(bw, bh))
            if (hash01(seed, 7) > 0.6f) {
                drawRect(Color(0xFF231450), Offset(x + bw * 0.42f, base - bh - u * 7f), Size(u * 2.2f, u * 7f))
            }
            for (r in 0 until 4) {
                for (c in 0 until 2) {
                    if (hash01(seed + r * 11, c * 17 + 5) > 0.62f) {
                        val wx = x + bw * (0.18f + c * 0.42f)
                        val wy = base - bh + u * 8f + r * u * 11f
                        drawRect(
                            Color(0xFFFFE082).copy(alpha = 0.28f + 0.3f * hash01(seed, r + c)),
                            Offset(wx, wy),
                            Size(u * 4f, u * 5f)
                        )
                    }
                }
            }
        }
    }

    // Ville proche, arêtes néon
    run {
        val base = h * 0.885f
        val step = u * 62f
        val count = (w / step).toInt() + 3
        val shift = (scroll * 0.22f) % step
        for (i in -1..count) {
            val seed = i + 2000
            val hp = 0.3f + 0.7f * hash01(seed, 11)
            val bh = h * 0.11f + hp * h * 0.21f
            val bw = step * (0.60f + 0.32f * hash01(seed, 13))
            val x = i * step - shift
            drawRect(Color(0xFF0D0725), Offset(x, base - bh), Size(bw, bh))
            val neon = if (i % 2 == 0) Color(0xFF00E5FF) else Color(0xFFFF4FD8)
            drawRect(neon.copy(alpha = 0.8f), Offset(x, base - bh), Size(bw, u * 2.2f))
            for (r in 0 until 3) {
                for (c in 0 until 3) {
                    if (hash01(seed + r * 13, c * 19 + 3) > 0.7f) {
                        val wx = x + bw * (0.12f + c * 0.28f)
                        val wy = base - bh + u * 10f + r * u * 13f
                        val wc = if (i % 2 == 0) Color(0xFF00E5FF) else Color(0xFFFFD54F)
                        drawRect(wc.copy(alpha = 0.5f), Offset(wx, wy), Size(u * 5f, u * 6f))
                    }
                }
            }
        }
    }
}

/** Sol néon : lignes de perspective, marquages qui défilent et bande lumineuse. */
internal fun DrawScope.drawGround(w: Float, h: Float, scroll: Float, u: Float) {
    val top = h * 0.90f
    drawRect(Color(0xFF070312), Offset(0f, top), Size(w, h - top))
    drawRect(Color(0xFFFF4FD8).copy(alpha = 0.5f), Offset(0f, top - u * 1.5f), Size(w, u * 3f))

    val cx = w * 0.5f
    var lane = -6
    while (lane <= 6) {
        val bx = cx + lane * w * 0.16f
        drawLine(
            Color(0xFF00E5FF).copy(alpha = 0.16f),
            Offset(cx + (bx - cx) * 0.35f, top),
            Offset(cx + (bx - cx) * 1.5f, h),
            strokeWidth = u * 1.2f
        )
        lane += 2
    }

    for (r in 1..4) {
        val y = top + (h - top) * (r / 5f)
        val len = u * (26f + r * 10f)
        val gap = len * 2.2f
        val off = (scroll * (0.35f + r * 0.15f)) % gap
        var x = -off
        while (x < w) {
            drawRoundRect(
                color = Color(0xFF00E5FF).copy(alpha = 0.28f + 0.08f * r),
                topLeft = Offset(x, y),
                size = Size(len, u * (1.6f + r * 0.4f)),
                cornerRadius = CornerRadius(u * 2f, u * 2f)
            )
            x += gap
        }
    }

    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, Color(0xFF020108)),
            startY = h * 0.94f,
            endY = h
        ),
        topLeft = Offset(0f, h * 0.94f),
        size = Size(w, h * 0.06f)
    )
}

/** Portail laser magenta : barres néon avec halo, émetteurs et étincelles. */
internal fun DrawScope.drawObstacle(o: Obstacle, w: Float, h: Float, u: Float, t: Int) {
    val pulse = 0.75f + 0.25f * sin(t * 0.25f + o.x * 0.01f)
    val core = Color(0xFFFF2D6F)
    val glow = Color(0xFFFF2D6F).copy(alpha = 0.22f * pulse)
    val edge = Color(0xFFFF9DBB)
    val topH = o.gapTop
    val botTop = o.gapTop + o.gapHeight

    drawRect(glow, Offset(o.x - u * 7f, 0f), Size(o.width + u * 14f, topH))
    drawRect(glow, Offset(o.x - u * 7f, botTop), Size(o.width + u * 14f, h - botTop))
    drawRect(core, Offset(o.x, 0f), Size(o.width, topH))
    drawRect(core, Offset(o.x, botTop), Size(o.width, h - botTop))
    drawRect(Color(0xFFFFE0EA).copy(alpha = 0.9f), Offset(o.x + o.width * 0.42f, 0f), Size(o.width * 0.16f, topH))
    drawRect(Color(0xFFFFE0EA).copy(alpha = 0.9f), Offset(o.x + o.width * 0.42f, botTop), Size(o.width * 0.16f, h - botTop))

    val capW = o.width + u * 20f
    val capH = u * 12f
    drawRoundRect(
        color = Color(0xFF2A0A33),
        topLeft = Offset(o.x - u * 10f, topH - capH),
        size = Size(capW, capH),
        cornerRadius = CornerRadius(u * 4f, u * 4f)
    )
    drawRoundRect(
        color = Color(0xFF2A0A33),
        topLeft = Offset(o.x - u * 10f, botTop),
        size = Size(capW, capH),
        cornerRadius = CornerRadius(u * 4f, u * 4f)
    )
    drawRoundRect(
        color = edge,
        topLeft = Offset(o.x - u * 10f, topH - capH),
        size = Size(capW, u * 2.4f),
        cornerRadius = CornerRadius(u * 2f, u * 2f)
    )
    drawRoundRect(
        color = edge,
        topLeft = Offset(o.x - u * 10f, botTop + capH - u * 2.4f),
        size = Size(capW, u * 2.4f),
        cornerRadius = CornerRadius(u * 2f, u * 2f)
    )

    drawCircle(Color.White.copy(alpha = 0.9f), u * 2.4f * pulse, Offset(o.x + o.width / 2f, topH - capH * 0.3f))
    drawCircle(Color.White.copy(alpha = 0.9f), u * 2.4f * pulse, Offset(o.x + o.width / 2f, botTop + capH * 0.3f))
}

/** Pièce d'or pulsante avec reflet. */
internal fun DrawScope.drawCoin(c: Coin, u: Float, t: Int) {
    val pulse = 0.82f + 0.18f * sin(t * 0.14f + c.x * 0.03f)
    val r = u * 9.5f * pulse
    drawCircle(Color(0xFFFFD54F).copy(alpha = 0.18f), r * 2.1f, Offset(c.x, c.y))
    drawCircle(Color(0xFFFFC107), r, Offset(c.x, c.y))
    drawCircle(Color(0xFFFFF176), r * 0.66f, Offset(c.x, c.y))
    val p = Path()
    p.moveTo(c.x, c.y - r * 0.38f)
    p.lineTo(c.x + r * 0.30f, c.y)
    p.lineTo(c.x, c.y + r * 0.38f)
    p.lineTo(c.x - r * 0.30f, c.y)
    p.close()
    drawPath(p, Color(0xFFB8860B).copy(alpha = 0.85f))
    val sp = 0.55f + 0.45f * sin(t * 0.3f + c.x * 0.08f)
    drawCircle(Color.White.copy(alpha = 0.7f * sp), r * 0.16f, Offset(c.x - r * 0.35f, c.y - r * 0.35f))
}

/** Orbe de bouclier cyan. */
internal fun DrawScope.drawShieldOrb(o: ShieldOrb, u: Float, t: Int) {
    val r = u * 15f * (0.9f + 0.1f * sin(t * 0.2f))
    drawCircle(Color(0xFF4DD0E1).copy(alpha = 0.16f), r * 2.0f, Offset(o.x, o.y))
    drawCircle(Color(0xFF4DD0E1), r, Offset(o.x, o.y))
    drawCircle(Color(0xFFB2EBF2), r * 0.63f, Offset(o.x, o.y))
    drawCircle(Color(0xFF01579B).copy(alpha = 0.7f), r * 0.42f, Offset(o.x, o.y), style = Stroke(width = u * 2.2f))
    drawCircle(Color.White.copy(alpha = 0.9f), r * 0.2f, Offset(o.x, o.y))
}

/** Héros : corps bleu, casque, lunettes, réacteur, flamme animée, écharpe et bouclier. */
internal fun DrawScope.drawPlayer(
    px: Float,
    py: Float,
    r: Float,
    pressed: Boolean,
    shieldTime: Float,
    t: Int,
    u: Float,
    power: Float = 1f
) {
    // Aura de bouclier
    if (shieldTime > 0f) {
        val pulse = 0.7f + 0.3f * sin(t * 0.3f)
        val visible = if (shieldTime < 1.5f) sin(t * 0.9f) > 0f else true
        if (visible) {
            drawCircle(Color(0xFF4DD0E1).copy(alpha = 0.16f * pulse), r * 2.0f, Offset(px, py))
            drawCircle(
                Color(0xFF4DD0E1).copy(alpha = 0.85f),
                r * 1.5f,
                Offset(px, py),
                style = Stroke(width = u * 2.2f)
            )
            for (k in 0 until 6) {
                val a = t * 0.12f + k * 1.0472f
                drawCircle(
                    Color.White.copy(alpha = 0.8f),
                    u * 2.0f,
                    Offset(px + cos(a) * r * 1.5f, py + sin(a) * r * 1.5f)
                )
            }
        }
    }

    // Flamme du réacteur (longueur selon la pression du doigt : power)
    if (pressed) {
        val flick = 0.7f + 0.3f * sin(t * 0.9f)
        val reach = 0.45f + 0.55f * power.coerceIn(0f, 1f)
        drawCircle(Color(0xFFFF6D00).copy(alpha = 0.16f), r * 1.5f, Offset(px - r * 1.2f, py + r * 0.5f))
        val fp = Path()
        fp.moveTo(px - r * 0.70f, py + r * 0.05f)
        fp.lineTo(px - r * (1.05f + (0.65f + 0.6f * flick) * reach), py + r * 0.72f)
        fp.lineTo(px - r * 0.70f, py + r * 1.5f)
        fp.close()
        drawPath(fp, Color(0xFFFF6D00))
        val fp2 = Path()
        fp2.moveTo(px - r * 0.8f, py + r * 0.38f)
        fp2.lineTo(px - r * (0.85f + (0.4f + 0.3f * flick) * reach), py + r * 0.72f)
        fp2.lineTo(px - r * 0.8f, py + r * 1.15f)
        fp2.close()
        drawPath(fp2, Color(0xFFFFD600))
        val fp3 = Path()
        fp3.moveTo(px - r * 0.82f, py + r * 0.55f)
        fp3.lineTo(px - r * (0.82f + 0.2f * reach), py + r * 0.72f)
        fp3.lineTo(px - r * 0.82f, py + r * 0.9f)
        fp3.close()
        drawPath(fp3, Color(0xFFFFFFFF))
    }

    // Réacteur
    drawRoundRect(
        color = Color(0xFF90A4AE),
        topLeft = Offset(px - r * 1.02f, py - r * 0.72f),
        size = Size(r * 0.62f, r * 1.48f),
        cornerRadius = CornerRadius(r * 0.22f, r * 0.22f)
    )
    drawRoundRect(
        color = Color(0xFF546E7A),
        topLeft = Offset(px - r * 0.95f, py - r * 0.40f),
        size = Size(r * 0.46f, r * 0.30f),
        cornerRadius = CornerRadius(r * 0.08f, r * 0.08f)
    )
    drawRoundRect(
        color = Color(0xFF37474F),
        topLeft = Offset(px - r * 1.0f, py + r * 0.55f),
        size = Size(r * 0.56f, r * 0.22f),
        cornerRadius = CornerRadius(r * 0.08f, r * 0.08f)
    )

    // Corps
    drawCircle(Color(0xFF42A5F5), r, Offset(px, py))
    drawCircle(Color(0xFF29B6F6), r * 0.84f, Offset(px, py))
    // Casque
    drawArc(
        color = Color(0xFF1E88E5),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(px - r * 0.9f, py - r * 0.92f),
        size = Size(r * 1.8f, r * 1.5f)
    )
    // Visière
    drawRoundRect(
        color = Color(0xFF0D1B3E),
        topLeft = Offset(px - r * 0.64f, py - r * 0.34f),
        size = Size(r * 1.28f, r * 0.62f),
        cornerRadius = CornerRadius(r * 0.30f, r * 0.30f)
    )
    // Yeux
    val look = if (pressed) r * 0.06f else 0f
    drawCircle(Color.White, r * 0.21f, Offset(px - r * 0.30f + look, py - r * 0.05f))
    drawCircle(Color.White, r * 0.21f, Offset(px + r * 0.30f + look, py - r * 0.05f))
    drawCircle(Color(0xFF0D47A1), r * 0.10f, Offset(px - r * 0.30f + look + r * 0.07f, py - r * 0.05f))
    drawCircle(Color(0xFF0D47A1), r * 0.10f, Offset(px + r * 0.30f + look + r * 0.07f, py - r * 0.05f))
    // Bouche
    if (pressed) {
        drawArc(
            color = Color(0xFF0D47A1),
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(px - r * 0.3f, py + r * 0.12f),
            size = Size(r * 0.6f, r * 0.4f),
            style = Stroke(width = r * 0.1f)
        )
    } else {
        drawCircle(Color(0xFF0D47A1), r * 0.12f, Offset(px, py + r * 0.42f))
    }
    // Antenne
    drawLine(
        Color(0xFFB3E5FC),
        Offset(px + r * 0.15f, py - r * 0.88f),
        Offset(px + r * 0.35f, py - r * 1.35f),
        strokeWidth = r * 0.1f,
        cap = StrokeCap.Round
    )
    drawCircle(Color(0xFFFF4FD8), r * 0.14f, Offset(px + r * 0.35f, py - r * 1.35f))
    // Écharpe
    val wave = sin(t * 0.4f) * r * 0.25f
    drawLine(
        Color(0xFFFF4081),
        Offset(px - r * 0.9f, py + r * 0.05f),
        Offset(px - r * 1.7f, py + r * 0.25f + wave),
        strokeWidth = r * 0.18f,
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawParticles(particles: List<Particle>) {
    for (p in particles) {
        val a = (p.life / p.maxLife).coerceIn(0f, 1f)
        drawCircle(p.color.copy(alpha = a * 0.9f), max(0.5f, p.radius * (0.4f + 0.6f * a)), Offset(p.x, p.y))
    }
}

internal fun DrawScope.drawFloatTexts(texts: List<FloatText>, u: Float) {
    val canvas = drawContext.canvas.nativeCanvas
    for (ft in texts) {
        val a = (ft.life / 0.8f).coerceIn(0f, 1f)
        FLOAT_TEXT_PAINT.textSize = u * 14f
        FLOAT_TEXT_PAINT.color = ft.color.copy(alpha = a).toArgb()
        canvas.drawText(ft.text, ft.x, ft.y, FLOAT_TEXT_PAINT)
    }
}

/** Pinceau unique réutilisé (évite une allocation de Paint par image). */
private val FLOAT_TEXT_PAINT: Paint = Paint().apply {
    isAntiAlias = true
    textAlign = Paint.Align.CENTER
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
}

/**
 * Héros « mon PNG » : l'image choisie par l'utilisateur, entourée des équipements cochés
 * dans l'atelier (casque, lunettes, écharpe, réacteur, antenne).
 */
internal fun DrawScope.drawPngHero(
    avatar: ImageBitmap,
    px: Float,
    py: Float,
    r: Float,
    pressed: Boolean,
    power: Float,
    shieldTime: Float,
    t: Int,
    u: Float,
    helmet: Boolean,
    goggles: Boolean,
    scarf: Boolean,
    jetpack: Boolean,
    antenna: Boolean
) {
    // Aura de bouclier
    if (shieldTime > 0f) {
        val pulse = 0.7f + 0.3f * sin(t * 0.3f)
        val visible = if (shieldTime < 1.5f) sin(t * 0.9f) > 0f else true
        if (visible) {
            drawCircle(Color(0xFF4DD0E1).copy(alpha = 0.16f * pulse), r * 2.0f, Offset(px, py))
            drawCircle(
                Color(0xFF4DD0E1).copy(alpha = 0.85f),
                r * 1.5f,
                Offset(px, py),
                style = Stroke(width = u * 2.2f)
            )
            for (k in 0 until 6) {
                val a = t * 0.12f + k * 1.0472f
                drawCircle(
                    Color.White.copy(alpha = 0.8f),
                    u * 2.0f,
                    Offset(px + cos(a) * r * 1.5f, py + sin(a) * r * 1.5f)
                )
            }
        }
    }

    // Réacteur (derrière l'image) + flamme dont la longueur suit la pression
    if (jetpack) {
        drawRoundRect(
            color = Color(0xFF90A4AE),
            topLeft = Offset(px - r * 1.32f, py - r * 0.62f),
            size = Size(r * 0.62f, r * 1.5f),
            cornerRadius = CornerRadius(r * 0.22f, r * 0.22f)
        )
        drawRoundRect(
            color = Color(0xFF546E7A),
            topLeft = Offset(px - r * 1.24f, py - r * 0.3f),
            size = Size(r * 0.46f, r * 0.3f),
            cornerRadius = CornerRadius(r * 0.08f, r * 0.08f)
        )
        drawRoundRect(
            color = Color(0xFF37474F),
            topLeft = Offset(px - r * 1.3f, py + r * 0.55f),
            size = Size(r * 0.56f, r * 0.22f),
            cornerRadius = CornerRadius(r * 0.08f, r * 0.08f)
        )
        if (pressed) {
            val flick = 0.7f + 0.3f * sin(t * 0.9f)
            val reach = 0.45f + 0.55f * power.coerceIn(0f, 1f)
            drawCircle(Color(0xFFFF6D00).copy(alpha = 0.16f), r * 1.4f, Offset(px - r * 1.5f, py + r * 0.5f))
            val fp = Path()
            fp.moveTo(px - r * 1.0f, py + r * 0.05f)
            fp.lineTo(px - r * (1.35f + (0.65f + 0.6f * flick) * reach), py + r * 0.72f)
            fp.lineTo(px - r * 1.0f, py + r * 1.5f)
            fp.close()
            drawPath(fp, Color(0xFFFF6D00))
            val fp2 = Path()
            fp2.moveTo(px - r * 1.1f, py + r * 0.38f)
            fp2.lineTo(px - r * (1.15f + (0.4f + 0.3f * flick) * reach), py + r * 0.72f)
            fp2.lineTo(px - r * 1.1f, py + r * 1.15f)
            fp2.close()
            drawPath(fp2, Color(0xFFFFD600))
        }
    }

    // L'image PNG choisie : carré de 2,7 r, coins arrondis
    val side = r * 2.7f
    val half = side / 2f
    val left = px - half
    val top = py - half
    val corner = r * 0.55f
    val clip = Path().apply {
        addRoundRect(
            RoundRect(
                left = left, top = top, right = px + half, bottom = py + half,
                topLeftCornerRadius = CornerRadius(corner, corner),
                topRightCornerRadius = CornerRadius(corner, corner),
                bottomRightCornerRadius = CornerRadius(corner, corner),
                bottomLeftCornerRadius = CornerRadius(corner, corner)
            )
        )
    }
    clipPath(clip) {
        drawImage(
            image = avatar,
            dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
            dstSize = IntSize(side.roundToInt(), side.roundToInt()),
            filterQuality = FilterQuality.Medium
        )
    }
    drawRoundRect(
        color = Color(0xFF4DD0E1).copy(alpha = 0.55f),
        topLeft = Offset(left, top),
        size = Size(side, side),
        cornerRadius = CornerRadius(corner, corner),
        style = Stroke(width = u * 1.6f)
    )

    // Équipements par-dessus
    if (scarf) {
        val wave = sin(t * 0.4f) * r * 0.25f
        drawLine(
            Color(0xFFFF4081),
            Offset(px - r * 0.75f, py + r * 0.55f),
            Offset(px - r * 1.8f, py + r * 0.75f + wave),
            strokeWidth = r * 0.22f,
            cap = StrokeCap.Round
        )
    }
    if (helmet) {
        drawArc(
            color = Color(0xFFFFD54F),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(px - r * 1.02f, py - r * 1.52f),
            size = Size(r * 2.04f, r * 1.12f)
        )
        drawRoundRect(
            color = Color(0xFFFFB300),
            topLeft = Offset(px - r * 1.08f, py - r * 0.62f),
            size = Size(r * 2.16f, r * 0.26f),
            cornerRadius = CornerRadius(r * 0.13f, r * 0.13f)
        )
        drawCircle(Color.White.copy(alpha = 0.75f), r * 0.14f, Offset(px - r * 0.3f, py - r * 1.12f))
    }
    if (goggles) {
        drawRoundRect(
            color = Color(0xE60D1B3E),
            topLeft = Offset(px - r * 0.92f, py - r * 0.22f),
            size = Size(r * 1.84f, r * 0.62f),
            cornerRadius = CornerRadius(r * 0.31f, r * 0.31f)
        )
        drawCircle(Color.White.copy(alpha = 0.9f), r * 0.14f, Offset(px - r * 0.42f, py + r * 0.08f))
        drawCircle(Color.White.copy(alpha = 0.9f), r * 0.14f, Offset(px + r * 0.42f, py + r * 0.08f))
    }
    if (antenna) {
        drawLine(
            Color(0xFFB3E5FC),
            Offset(px + r * 0.45f, py - r * 1.15f),
            Offset(px + r * 0.7f, py - r * 1.75f),
            strokeWidth = r * 0.12f,
            cap = StrokeCap.Round
        )
        drawCircle(Color(0xFFFF4FD8), r * 0.16f, Offset(px + r * 0.7f, py - r * 1.75f))
    }
}
