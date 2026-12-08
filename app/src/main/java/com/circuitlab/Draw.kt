package com.circuitlab

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*

class Pal(val bg: Color, val grid: Color, val body: Color, val board: Color, val line: Color, val text: Color, val pin: Color, val accent: Color)
val DarkPal = Pal(Color(0xFF07120C), Color(0xFF123222), Color(0xFF16261D), Color(0xFF0B5D3B), Color(0xFFC9A24A), Color(0xFFE8F5EC), Color(0xFFE6B34A), Color(0xFF4CE0A0))
val LightPal = Pal(Color(0xFFEAF3FD), Color(0xFFBBD4F0), Color(0xFFFFFFFF), Color(0xFFF5FAFF), Color(0xFF1565C0), Color(0xFF0D2B52), Color(0xFF1565C0), Color(0xFFE65100))

fun DrawScope.txt(p: Paint, s: String, x: Float, y: Float, sz: Float, col: Color, center: Boolean = true, mono: Boolean = false) {
    p.textSize = sz; p.color = col.toArgb(); p.textAlign = if (center) Paint.Align.CENTER else Paint.Align.LEFT
    p.typeface = if (mono) Typeface.MONOSPACE else Typeface.DEFAULT
    drawContext.canvas.nativeCanvas.drawText(s, x, y, p)
}

fun wirePath(a: Offset, b: Offset): Path = Path().apply { val my = (a.y + b.y) / 2; moveTo(a.x, a.y); lineTo(a.x, my); lineTo(b.x, my); lineTo(b.x, b.y) }

fun DrawScope.drawWire(w: Wire, cir: Circuit, sim: Sim, ph: Float) {
    val a = cir.pinPos(w.a, w.ap) ?: return; val b = cir.pinPos(w.b, w.bp) ?: return
    val path = wirePath(a, b); val col = Color(w.color)
    val lv = sim.level(sim.pnIdx(w.a, w.ap)) ?: sim.level(sim.pnIdx(w.b, w.bp))
    drawPath(path, col.copy(alpha = 0.9f), style = Stroke(3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    if (lv != null && lv > 0.1) {
        drawPath(path, col.copy(alpha = 0.25f), style = Stroke(9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, Color.White.copy(alpha = 0.9f), style = Stroke(1.8f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 14f), -ph * 18f)))
    }
}

private fun DrawScope.bulb(col: Color, a: Float, x: Float, y: Float, r: Float = 13f) {
    if (a > 0.02f) drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.65f * a.coerceAtMost(1f)), Color.Transparent), Offset(x, y), r * 2.8f), r * 2.8f, Offset(x, y))
    drawCircle(col.copy(alpha = 0.22f + 0.78f * a.coerceIn(0f, 1f)), r, Offset(x, y))
    drawCircle(Color.White.copy(alpha = 0.5f * a.coerceIn(0f, 1f)), r * 0.4f, Offset(x - r * 0.3f, y - r * 0.3f))
}
private fun ledCol(id: String) = when (id) { "led_green" -> Color(0xFF30D158); "led_yellow" -> Color(0xFFFFD60A); "led_blue" -> Color(0xFF0A84FF); else -> Color(0xFFFF3B30) }

fun DrawScope.drawComp(c: Comp, sim: Sim, pal: Pal, pt: Paint, ph: Float, sel: Boolean, pend: Int, ar: Boolean) {
    val d = c.def; val w = d.w; val h = d.h; val id = d.id
    translate(c.x, c.y) {
        val rr = CornerRadius(7f, 7f)
        drawRoundRect(if (d.board) pal.board else pal.body, Offset.Zero, Size(w, h), rr)
        drawRoundRect(if (sel) pal.accent else pal.line, Offset.Zero, Size(w, h), rr, style = Stroke(if (sel) 3f else 1.4f))
        val cx = w / 2; val cy = h / 2
        if (!d.board) txt(pt, if (ar) d.ar else d.en, cx, -5f, 8f, pal.text)
        when {
            d.board -> {
                txt(pt, d.en, cx, h * 0.42f, 12f, pal.text)
                drawRect(Color(0xFF1A1A1A), Offset(w * 0.38f, h * 0.5f), Size(w * 0.25f, h * 0.16f))
                txt(pt, "ATmega", cx, h * 0.6f, 7f, Color.White)
                val on = sim.mode[13] == 1 && (sim.dout[13] ?: 0) > 0
                bulb(Color(0xFFFFB020), if (on) 1f else 0f, w - 34f, h * 0.3f, 5f); txt(pt, "L", w - 34f, h * 0.3f + 14f, 6f, pal.text)
                bulb(Color(0xFF30D158), if (sim.running) 1f else 0.1f, w - 56f, h * 0.3f, 5f); txt(pt, "ON", w - 56f, h * 0.3f + 14f, 6f, pal.text)
            }
            id.startsWith("led_") && id != "led_rgb" -> bulb(ledCol(id), sim.lit(c, "A", "K"), cx, 26f)
            id == "led_rgb" -> {
                val r = sim.lit(c, "R", "K"); val g = sim.lit(c, "G", "K"); val b = sim.lit(c, "B", "K")
                bulb(Color(r.coerceIn(0f, 1f), g.coerceIn(0f, 1f), b.coerceIn(0f, 1f)), max(r, max(g, b)), cx, 26f)
            }
            id == "traffic" -> {
                bulb(Color(0xFFFF3B30), sim.lit(c, "R", "GND"), cx, 24f, 12f); bulb(Color(0xFFFFD60A), sim.lit(c, "Y", "GND"), cx, 58f, 12f); bulb(Color(0xFF30D158), sim.lit(c, "G", "GND"), cx, 92f, 12f)
            }
            id == "seg7" -> {
                val rects = mapOf("a" to floatArrayOf(20f, 14f, 30f, 6f), "b" to floatArrayOf(50f, 20f, 6f, 26f), "c" to floatArrayOf(50f, 54f, 6f, 26f), "d" to floatArrayOf(20f, 84f, 30f, 6f),
                    "e" to floatArrayOf(14f, 54f, 6f, 26f), "f" to floatArrayOf(14f, 20f, 6f, 26f), "g" to floatArrayOf(20f, 49f, 30f, 6f))
                for ((k, r) in rects) { val on = sim.lit(c, k, "COM") > 0.1f; drawRect(Color(0xFFFF3B30).copy(alpha = if (on) 1f else 0.15f), Offset(r[0], r[1]), Size(r[2], r[3])) }
                drawCircle(Color(0xFFFF3B30).copy(alpha = if (sim.lit(c, "dp", "COM") > 0.1f) 1f else 0.15f), 3f, Offset(62f, 88f))
            }
            id == "buzzer" -> {
                val on = sim.buzzFreq() > 0 && sim.pl(c, "-") == 0.0 && (sim.tones.keys.any { sim.pinNet(it) == sim.pn(c, "+") } || (sim.pl(c, "+") ?: 0.0) > 0.5)
                drawCircle(Color(0xFF222222), 18f, Offset(cx, 24f)); drawCircle(Color(0xFF555555), 5f, Offset(cx, 24f))
                if (on) for (k in 0..1) drawCircle(pal.accent.copy(alpha = 0.7f - k * 0.3f), 22f + ((ph * 14f + k * 7f) % 14f), Offset(cx, 24f), style = Stroke(2f))
            }
            id == "relay" -> {
                val on = (sim.pl(c, "IN") ?: 0.0) > 0.5
                txt(pt, "RELAY", cx, 22f, 10f, pal.text); bulb(Color(0xFF30D158), if (on) 1f else 0f, 18f, 38f, 5f); txt(pt, if (on) "ON" else "OFF", cx + 8f, 41f, 9f, pal.text)
            }
            id == "neopixel" -> for (i in 0 until 8) {
                val v = sim.pixShown[i]; val x = 16f + i * 17f
                if (v == 0) drawCircle(Color(0xFF444444), 6f, Offset(x, 22f)) else bulb(Color(0xFF000000L or (v.toLong() and 0xFFFFFFL)), 1f, x, 22f, 6f)
            }
            id == "lcd" -> {
                val on = (sim.pl(c, "VCC") ?: 0.0) > 0.5
                drawRect(if (on) Color(0xFF2E9F46) else Color(0xFF2A2F2C), Offset(10f, 16f), Size(w - 20f, 62f))
                if (on) for (r in 0..1) txt(pt, String(sim.lcdBuf[r]), 16f, 42f + r * 24f, 15f, Color(0xFF0B2A14), false, true)
            }
            id == "oled" -> {
                val on = (sim.pl(c, "VCC") ?: 0.0) > 0.5
                drawRect(Color.Black, Offset(10f, 16f), Size(w - 20f, 62f))
                if (on) {
                    val k = (w - 20f) / 128f; val ox = 10f; val oy = 16f; val white = Color(0xFFBFEFFF)
                    for (s in sim.oShown) when (s.k) {
                        0 -> txt(pt, s.s, ox + s.a * k, oy + (s.b + 8 * s.c) * k * 0.9f, 8f * s.c * k, white, false, true)
                        1 -> drawRect(white, Offset(ox + s.a * k, oy + s.b * k), Size(s.c * k, s.d * k), style = Stroke(1f))
                        2 -> drawRect(white, Offset(ox + s.a * k, oy + s.b * k), Size(s.c * k, s.d * k))
                        3 -> drawCircle(white, 1f, Offset(ox + s.a * k, oy + s.b * k))
                        4 -> drawLine(white, Offset(ox + s.a * k, oy + s.b * k), Offset(ox + s.c * k, oy + s.d * k), 1f)
                        5 -> drawCircle(white, s.c * k, Offset(ox + s.a * k, oy + s.b * k), style = Stroke(1f))
                        6 -> drawCircle(white, s.c * k, Offset(ox + s.a * k, oy + s.b * k))
                    }
                }
            }
            id == "servo" -> {
                drawRoundRect(Color(0xFF2B6CB0), Offset(10f, 8f), Size(w - 20f, 40f), CornerRadius(4f))
                val a = sim.servoAngle(c); val rad = Math.toRadians(a.toDouble())
                drawLine(Color.White, Offset(cx, 28f), Offset(cx - cos(rad).toFloat() * 30f, 28f - sin(rad).toFloat() * 30f), 5f, StrokeCap.Round)
                drawCircle(Color(0xFFDDDDDD), 6f, Offset(cx, 28f)); txt(pt, "$a°", cx, 62f, 9f, pal.text)
            }
            id == "dcmotor" || id == "stepper" -> {
                val sp = if (id == "dcmotor") sim.lit(c, "+", "-") else maxOf(sim.lit(c, "IN1", "GND"), sim.lit(c, "IN2", "GND"), sim.lit(c, "IN3", "GND"), sim.lit(c, "IN4", "GND"))
                c.ang += sp * 14f; val my = h * 0.38f
                drawCircle(Color(0xFF555B66), 24f, Offset(cx, my))
                for (k in 0 until 3) { val r = Math.toRadians(c.ang + k * 120.0); drawLine(Color(0xFFE6B34A), Offset(cx, my), Offset(cx + cos(r).toFloat() * 21f, my + sin(r).toFloat() * 21f), 4f) }
            }
            id == "hcsr04" -> {
                drawCircle(Color(0xFFB0B8C0), 15f, Offset(cx - 28f, 24f)); drawCircle(Color(0xFFB0B8C0), 15f, Offset(cx + 28f, 24f))
                drawCircle(Color(0xFF333333), 8f, Offset(cx - 28f, 24f)); drawCircle(Color(0xFF333333), 8f, Offset(cx + 28f, 24f))
                txt(pt, "${c.v("d").toInt()} cm", cx, 50f, 9f, pal.text)
            }
            id == "dht22" -> { drawRect(Color(0xFFE8E8E8), Offset(8f, 8f), Size(w - 16f, 38f)); txt(pt, "${c.v("t").toInt()}°C", cx, 24f, 9f, Color.Black); txt(pt, "${c.v("h").toInt()}%", cx, 38f, 9f, Color.Black) }
            id == "pot" -> {
                drawCircle(Color(0xFF3A6FB0), 24f, Offset(cx, 36f)); val a = Math.toRadians(135.0 + 270.0 * c.v("v") / 1023.0)
                drawLine(Color.White, Offset(cx, 36f), Offset(cx + cos(a).toFloat() * 20f, 36f + sin(a).toFloat() * 20f), 3f, StrokeCap.Round)
            }
            id == "pir" -> { drawCircle(Color(0xFFF0F0F0), 20f, Offset(cx, 26f)); if (c.v("m") > 0.5f) bulb(Color(0xFFFF3B30), 1f, cx, 26f, 10f) }
            id == "button" -> { val on = c.v("p") > 0.5f; drawCircle(if (on) Color(0xFF8B0000) else Color(0xFFD32F2F), if (on) 11f else 14f, Offset(cx, cy)) }
            id == "switch" -> { val on = c.v("p") > 0.5f; drawRoundRect(Color(0xFF444444), Offset(10f, 10f), Size(w - 20f, h - 20f), CornerRadius(6f)); drawRoundRect(if (on) pal.accent else Color.LightGray, Offset(if (on) cx else 12f, 12f), Size(cx - 12f, h - 24f), CornerRadius(5f)) }
            id == "keypad" -> { val L = "123A456B789C*0#D"; for (i in 0 until 16) { val x = 10f + (i % 4) * 28f; val y = 12f + (i / 4) * 26f; drawRoundRect(Color(0xFF444B55), Offset(x, y), Size(24f, 22f), CornerRadius(3f)); txt(pt, L[i].toString(), x + 12f, y + 15f, 10f, Color.White) } }
            id == "encoder" -> { drawCircle(Color(0xFF444B55), 22f, Offset(cx, 32f)); drawCircle(Color(0xFFDDDDDD), 6f, Offset(cx, 32f)) }
            id == "joystick" -> { drawCircle(Color(0xFF333333), 24f, Offset(cx, 34f)); drawCircle(Color(0xFFD32F2F), 10f, Offset(cx + (c.v("x") - 512f) / 512f * 12f, 34f + (c.v("y") - 512f) / 512f * 12f)) }
            id == "res220" || id == "res10k" -> {
                drawRoundRect(Color(0xFFD9B77E), Offset(12f, 4f), Size(w - 24f, h - 8f), CornerRadius(6f))
                val bands = if (id == "res220") listOf(0xFFE53935, 0xFFE53935, 0xFF6D4C41) else listOf(0xFF6D4C41, 0xFF111111, 0xFFFB8C00)
                bands.forEachIndexed { i, b -> drawRect(Color(b), Offset(24f + i * 9f, 4f), Size(4f, h - 8f)) }
            }
            id == "breadboard" -> { for (i in 0 until 24) { drawCircle(pal.line.copy(alpha = 0.5f), 2f, Offset(10f + i * 8.7f, 12f)); drawCircle(pal.line.copy(alpha = 0.5f), 2f, Offset(10f + i * 8.7f, 24f)) } }
            ctls(id).isNotEmpty() && d.cat == "sensor" -> {
                val ct = ctls(id)[0]; val f = ((c.v(ct.key) - ct.min) / (ct.max - ct.min)).coerceIn(0f, 1f)
                txt(pt, d.en.substringBefore(' '), cx, 20f, 9f, pal.text)
                drawRect(Color(0x55888888), Offset(8f, h - 26f), Size(w - 16f, 6f)); drawRect(pal.accent, Offset(8f, h - 26f), Size((w - 16f) * f, 6f))
            }
            else -> txt(pt, d.en.substringBefore(' '), cx, cy, 9f, pal.text)
        }
        for ((i, pn) in d.pins.withIndex()) {
            val isPend = pend == i
            drawCircle(if (isPend) pal.accent else pal.pin, if (isPend) 7f else 4.5f, Offset(pn.x, pn.y))
            drawCircle(pal.bg, 1.6f, Offset(pn.x, pn.y))
            val lr = pn.x < 1f || pn.x > w - 1f
            val px = if (pn.x < 1f) pn.x + 9f else if (pn.x > w - 1f) pn.x - 9f else pn.x
            val py = if (lr) pn.y + 3f else if (pn.y < h / 2) pn.y + 12f else pn.y - 6f
            if (d.board && !(i % 2 == 0)) continue
            txt(pt, pn.name, px, py, 6.5f, pal.text.copy(alpha = 0.8f))
        }
    }
}
