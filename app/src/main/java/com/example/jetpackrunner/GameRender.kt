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
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private fun hash01(a: Int, b: Int): Float {
    val v = sin(a * 127.1f + b * 311.7f) * 43758.5453f
    return v - floor(v)
}

/** Mur du laboratoire : dégradé bleu-vert, panneaux métalliques, hublots, tuyaux et voyants. */
internal fun DrawScope.drawLabWall(w: Float, h: Float, t: Int, scroll: Float, u: Float) {
    // Fond : dégradé bleu-vert du laboratoire
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF2A6F8C), Color(0xFF1E5670), Color(0xFF164358), Color(0xFF0E2C3B)),
            startY = 0f,
            endY = h
        ),
        topLeft = Offset.Zero,
        size = Size(w, h)
    )

    // Panneaux muraux en parallaxe lente
    val panelW = u * 112f
    val shift = (scroll * 0.20f) % panelW
    val top = h * 0.055f
    val bottom = h * 0.86f
    var i = -1
    while (i * panelW - shift < w + panelW) {
        val x = i * panelW - shift
        val seed = i + 900
        drawRect(Color(0xFF184A60), Offset(x + u * 3f, top), Size(panelW - u * 6f, bottom - top))
        drawRect(Color(0xFF1F5670), Offset(x + u * 7f, top + u * 4f), Size(panelW - u * 14f, bottom - top - u * 8f))
        // rivets
        for (cx in listOf(x + u * 13f, x + panelW - u * 13f)) {
            for (cy in listOf(top + u * 12f, bottom - u * 12f)) {
                drawCircle(Color(0xFF3F87A1), u * 2.2f, Offset(cx, cy))
            }
        }
        // contenu variable selon le panneau
        when (((seed % 4) + 4) % 4) {
            0 -> { // hublot
                val hx = x + panelW * 0.5f
                val hy = top + (bottom - top) * 0.35f
                drawCircle(Color(0xFF0E2C3B), u * 22f, Offset(hx, hy))
                drawCircle(Color(0xFF2C7A9C), u * 18f, Offset(hx, hy))
                drawCircle(Color(0xFF7FC8E0).copy(alpha = 0.55f), u * 12f, Offset(hx - u * 4f, hy - u * 4f))
                drawCircle(Color(0xFF1F5670).copy(alpha = 0.5f), u * 16f, Offset(hx + u * 4f, hy + u * 4f))
                drawCircle(Color(0xFF184A60).copy(alpha = 0.6f), u * 9f, Offset(hx - u * 2f, hy - u * 2f))
            }
            1 -> { // écran avec courbe
                val sx = x + panelW * 0.22f
                val sy = top + (bottom - top) * 0.22f
                val sw = panelW * 0.56f
                val sh = u * 26f
                drawRoundRect(Color(0xFF0AA3C2), Offset(sx, sy), Size(sw, sh), CornerRadius(u * 4f, u * 4f))
                val path = Path()
                path.moveTo(sx + u * 4f, sy + sh * 0.6f)
                var px = sx + u * 4f
                var k = 0
                while (px < sx + sw - u * 4f) {
                    px += u * 7f
                    val yy = sy + sh * (0.3f + 0.4f * hash01(seed + k, 5))
                    path.lineTo(px, yy)
                    k++
                }
                drawPath(path, Color(0xFFE0F7FA).copy(alpha = 0.8f), style = Stroke(width = u * 1.6f))
            }
            2 -> { // porte / porte vitrée
                val dx = x + panelW * 0.3f
                val dw = panelW * 0.4f
                drawRect(Color(0xFF0E2C3B), Offset(dx, top + (bottom - top) * 0.2f), Size(dw, (bottom - top) * 0.7f))
                drawRect(Color(0xFF1C5E78), Offset(dx + u * 3f, top + (bottom - top) * 0.2f + u * 3f), Size(dw - u * 6f, (bottom - top) * 0.7f - u * 6f))
                drawCircle(Color(0xFFFFD54F).copy(alpha = 0.85f), u * 3f, Offset(dx + dw - u * 8f, top + (bottom - top) * 0.55f))
            }
            else -> { // conduits verticaux
                for (q in 0 until 3) {
                    val cx = x + panelW * (0.25f + 0.25f * q)
                    drawRoundRect(Color(0xFF2F7A93), Offset(cx - u * 4f, top + u * 10f), Size(u * 8f, (bottom - top) * 0.55f), CornerRadius(u * 3f, u * 3f))
                    drawRoundRect(Color(0xFF8FD4EA).copy(alpha = 0.35f), Offset(cx - u * 2.2f, top + u * 12f), Size(u * 2f, (bottom - top) * 0.5f), CornerRadius(u * 1.5f, u * 1.5f))
                }
            }
        }
        i++
    }

    // Tuyau horizontal et bandeau de voyants (parallaxe moyenne)
    val pipeTop = h * 0.60f
    drawRect(Color(0xFF2A6A84), Offset(0f, pipeTop), Size(w, u * 11f))
    drawRect(Color(0xFF4E9CB8).copy(alpha = 0.55f), Offset(0f, pipeTop + u * 1.5f), Size(w, u * 2.4f))
    val joint = u * 64f
    val jShift = (scroll * 0.30f) % joint
    var jx = -jShift
    while (jx < w) {
        drawRect(Color(0xFF184A60), Offset(jx, pipeTop - u * 2f), Size(u * 6f, u * 15f))
        jx += joint
    }

    // Voyants clignotants
    for (k in 0 until 8) {
        val lx = (((k * 113f - scroll * 0.3f) % w) + w) % w
        val blink = sin(t * 0.08f + k * 1.9f) > 0.2f
        val col = if (k % 3 == 0) Color(0xFFFFD54F) else if (k % 3 == 1) Color(0xFF7CF2C0) else Color(0xFFFF7B6B)
        if (blink) drawCircle(col.copy(alpha = 0.9f), u * 2.8f, Offset(lx, h * 0.535f))
        drawCircle(Color(0xFF0E2C3B), u * 4.2f, Offset(lx, h * 0.535f), style = Stroke(width = u * 1.4f))
    }

    // Bande de plafond métallique (le héros peut toucher le plafond : fine)
    drawRect(Color(0xFF0C2532), Offset(0f, 0f), Size(w, u * 12f))
    drawRect(Color(0xFF3E7C93), Offset(0f, u * 12f), Size(w, u * 2.2f))
}

/** Sol du laboratoire : plaque métallique, bandes de sécurité jaune/noir et caissons défilants. */
internal fun DrawScope.drawGround(w: Float, h: Float, scroll: Float, u: Float) {
    val top = h * 0.90f
    // dalle métallique
    drawRect(Color(0xFF14394A), Offset(0f, top), Size(w, h - top))
    drawRect(Color(0xFF6FA7BC), Offset(0f, top), Size(w, u * 3f))
    drawRect(Color(0xFF9AC7D8), Offset(0f, top), Size(w, u * 1.2f))

    // bande de danger jaune/noir
    val stripeY = top + u * 4f
    val stripeH = u * 7f
    drawRect(Color(0xFF0B222D), Offset(0f, stripeY), Size(w, stripeH))
    var sx = -(scroll % (u * 26f)) - u * 26f
    while (sx < w) {
        val p = Path()
        p.moveTo(sx, stripeY + stripeH)
        p.lineTo(sx + u * 10f, stripeY)
        p.lineTo(sx + u * 22f, stripeY)
        p.lineTo(sx + u * 12f, stripeY + stripeH)
        p.close()
        drawPath(p, Color(0xFFFFD54F).copy(alpha = 0.85f))
        sx += u * 26f
    }

    // caissons / jointures du sol qui défilent
    val baseY = stripeY + stripeH + u * 5f
    drawRect(Color(0xFF1B4658), Offset(0f, baseY), Size(w, h - baseY))
    val seg = u * 70f
    val segShift = scroll % seg
    var gx = -segShift
    while (gx < w) {
        drawRect(Color(0xFF0C2532), Offset(gx, baseY), Size(u * 2f, h - baseY))
        drawCircle(Color(0xFF4E8CA3), u * 2.2f, Offset(gx + u * 8f, baseY + u * 8f))
        gx += seg
    }
    drawRect(Color(0xFF0B222D), Offset(0f, h - u * 5f), Size(w, u * 5f))
}

/** Zappeur électrique (style Jetpack Joyride) : rail sombre, éclair jaune animé, émetteurs. */
internal fun DrawScope.drawObstacle(o: Obstacle, w: Float, h: Float, u: Float, t: Int) {
    val pulse = 0.7f + 0.3f * sin(t * 0.3f + o.x * 0.015f)
    val core = Color(0xFFFFE14D)
    val top = o.gapTop
    val bot = o.gapTop + o.gapHeight

    fun zap(y0: Float, y1: Float) {
        if (y1 - y0 < 2f) return
        // halo
        drawRect(Color(0xFFFFC107).copy(alpha = 0.18f * pulse), Offset(o.x - u * 8f, y0), Size(o.width + u * 16f, y1 - y0))
        // rail sombre
        drawRect(Color(0xFF22303A), Offset(o.x + o.width * 0.18f, y0), Size(o.width * 0.64f, y1 - y0))
        // éclair en zigzag animé
        val path = Path()
        val cx = o.x + o.width * 0.5f
        path.moveTo(cx, y0)
        var y = y0
        var k = 0
        val step = u * 11f
        val amp = u * 5.4f
        while (y < y1) {
            val nextY = min(y + step, y1)
            val dir = if (((k + t / 3) % 2) == 0) amp else -amp
            path.lineTo(cx + dir * (0.6f + 0.4f * pulse), nextY)
            y = nextY
            k++
        }
        drawPath(path, core, style = Stroke(width = u * 3.2f, cap = StrokeCap.Round))
        drawPath(path, Color.White.copy(alpha = 0.85f), style = Stroke(width = u * 1.4f, cap = StrokeCap.Round))
        // rails lumineux fins
        drawRect(Color(0xFFFFD54F).copy(alpha = 0.5f), Offset(o.x, y0), Size(o.width * 0.16f, y1 - y0))
        drawRect(Color(0xFFFFD54F).copy(alpha = 0.5f), Offset(o.x + o.width * 0.84f, y0), Size(o.width * 0.16f, y1 - y0))
    }

    zap(0f, top)
    zap(bot, h)

    // émetteurs (bornes métalliques) au bord de l'ouverture
    val capW = o.width + u * 22f
    val capH = u * 12f
    for (cy in listOf(top - capH, bot)) {
        drawRoundRect(Color(0xFF37474F), Offset(o.x - u * 11f, cy), Size(capW, capH), CornerRadius(u * 5f, u * 5f))
        drawRoundRect(Color(0xFFFFD54F), Offset(o.x - u * 4f, cy + capH * 0.32f), Size(o.width + u * 8f, capH * 0.36f), CornerRadius(u * 2f, u * 2f))
        drawCircle(Color.White.copy(alpha = 0.9f * pulse), u * 2.6f, Offset(o.x + o.width / 2f, cy + capH * 0.5f))
    }
}

/** Pièce d'or pulsante avec reflet. */
internal fun DrawScope.drawCoin(c: Coin, u: Float, t: Int) {
    val pulse = 0.82f + 0.18f * sin(t * 0.14f + c.x * 0.03f)
    val r = u * 9.5f * pulse
    drawCircle(Color(0xFFFFD54F).copy(alpha = 0.18f), r * 2.1f, Offset(c.x, c.y))
    drawCircle(Color(0xFFFFC107), r, Offset(c.x, c.y))
    drawCircle(Color(0xFFFFF176), r * 0.66f, Offset(c.x, c.y))
    // petite étoile à 5 branches au centre (pièce « Jetpack Joyride »)
    val star = Path()
    for (k in 0 until 10) {
        val ang = -Math.PI / 2 + k * Math.PI / 5
        val rad = if (k % 2 == 0) r * 0.44f else r * 0.19f
        val sx = c.x + (cos(ang) * rad).toFloat()
        val sy = c.y + (sin(ang) * rad).toFloat()
        if (k == 0) star.moveTo(sx, sy) else star.lineTo(sx, sy)
    }
    star.close()
    drawPath(star, Color(0xFFB8860B).copy(alpha = 0.85f))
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

/** Héros façon Jetpack Joyride : Barry, cheveux bruns, chemise blanche, cravate rouge, réacteur. */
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

    // ---- Réacteur (derrière le personnage) ----
    drawRoundRect(
        color = Color(0xFF90A4AE),
        topLeft = Offset(px - r * 1.05f, py - r * 0.30f),
        size = Size(r * 0.55f, r * 1.02f),
        cornerRadius = CornerRadius(r * 0.16f, r * 0.16f)
    )
    drawRoundRect(
        color = Color(0xFFFFB300),
        topLeft = Offset(px - r * 1.00f, py - r * 0.12f),
        size = Size(r * 0.45f, r * 0.20f),
        cornerRadius = CornerRadius(r * 0.05f, r * 0.05f)
    )
    drawRoundRect(
        color = Color(0xFF546E7A),
        topLeft = Offset(px - r * 1.00f, py + r * 0.55f),
        size = Size(r * 0.45f, r * 0.18f),
        cornerRadius = CornerRadius(r * 0.05f, r * 0.05f)
    )

    // ---- Jambes (pantalon bleu foncé) et chaussures ----
    drawRoundRect(
        color = Color(0xFF1E2A44),
        topLeft = Offset(px - r * 0.32f, py + r * 0.38f),
        size = Size(r * 0.26f, r * 0.46f),
        cornerRadius = CornerRadius(r * 0.10f, r * 0.10f)
    )
    drawRoundRect(
        color = Color(0xFF1E2A44),
        topLeft = Offset(px + r * 0.06f, py + r * 0.38f),
        size = Size(r * 0.26f, r * 0.46f),
        cornerRadius = CornerRadius(r * 0.10f, r * 0.10f)
    )
    drawRoundRect(
        color = Color(0xFF2D1B0E),
        topLeft = Offset(px - r * 0.40f, py + r * 0.78f),
        size = Size(r * 0.36f, r * 0.16f),
        cornerRadius = CornerRadius(r * 0.07f, r * 0.07f)
    )
    drawRoundRect(
        color = Color(0xFF2D1B0E),
        topLeft = Offset(px + r * 0.04f, py + r * 0.78f),
        size = Size(r * 0.36f, r * 0.16f),
        cornerRadius = CornerRadius(r * 0.07f, r * 0.07f)
    )

    // ---- Torse : chemise blanche, veste sombre sur les côtés, cravate rouge ----
    drawRoundRect(
        color = Color(0xFFF7F7F2),
        topLeft = Offset(px - r * 0.42f, py - r * 0.22f),
        size = Size(r * 0.84f, r * 0.66f),
        cornerRadius = CornerRadius(r * 0.22f, r * 0.22f)
    )
    drawRoundRect(
        color = Color(0xFF243B53),
        topLeft = Offset(px - r * 0.48f, py - r * 0.16f),
        size = Size(r * 0.16f, r * 0.58f),
        cornerRadius = CornerRadius(r * 0.06f, r * 0.06f)
    )
    drawRoundRect(
        color = Color(0xFF243B53),
        topLeft = Offset(px + r * 0.32f, py - r * 0.16f),
        size = Size(r * 0.16f, r * 0.58f),
        cornerRadius = CornerRadius(r * 0.06f, r * 0.06f)
    )
    val tie = Path()
    tie.moveTo(px - r * 0.07f, py - r * 0.16f)
    tie.lineTo(px + r * 0.07f, py - r * 0.16f)
    tie.lineTo(px + r * 0.12f, py + r * 0.30f)
    tie.lineTo(px, py + r * 0.40f)
    tie.lineTo(px - r * 0.12f, py + r * 0.30f)
    tie.close()
    drawPath(tie, Color(0xFFE53935))

    // ---- Tête : peau, oreille, cheveux bruns, œil, sourcil, sourire ----
    val hx = px
    val hy = py - r * 0.58f
    val hr = r * 0.46f
    drawCircle(Color(0xFFF2C29B), hr, Offset(hx, hy))
    drawCircle(Color(0xFFF2C29B), hr * 0.22f, Offset(hx - hr * 0.92f, hy + hr * 0.12f))
    drawArc(
        color = Color(0xFF5D3A1A),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(hx - hr * 1.02f, hy - hr * 1.02f),
        size = Size(hr * 2.04f, hr * 1.25f)
    )
    drawCircle(Color(0xFF5D3A1A), hr * 0.30f, Offset(hx + hr * 0.45f, hy - hr * 0.55f))
    drawCircle(Color(0xFF1B1B1B), hr * 0.14f, Offset(hx + hr * 0.32f, hy + hr * 0.10f))
    drawLine(
        Color(0xFF5D3A1A),
        Offset(hx + hr * 0.10f, hy - hr * 0.20f),
        Offset(hx + hr * 0.55f, hy - hr * 0.15f),
        strokeWidth = hr * 0.12f,
        cap = StrokeCap.Round
    )
    if (pressed) {
        drawArc(
            color = Color(0xFF7A4A1E),
            startAngle = 20f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(hx + hr * 0.05f, hy + hr * 0.28f),
            size = Size(hr * 0.6f, hr * 0.45f),
            style = Stroke(width = hr * 0.11f)
        )
    } else {
        drawArc(
            color = Color(0xFF7A4A1E),
            startAngle = 30f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(hx + hr * 0.15f, hy + hr * 0.32f),
            size = Size(hr * 0.45f, hr * 0.3f),
            style = Stroke(width = hr * 0.1f)
        )
    }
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
