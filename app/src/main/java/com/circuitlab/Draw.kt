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
    drawPath(path, Color.Black.copy(alpha = 0.35f), style = Stroke(5.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, lerp(col, Color.Black, 0.25f), style = Stroke(4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, col, style = Stroke(2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, Color.White.copy(alpha = 0.3f), style = Stroke(0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    if (lv != null && lv > 0.1) {
        drawPath(path, col.copy(alpha = 0.25f), style = Stroke(10f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, Color.White.copy(alpha = 0.9f), style = Stroke(1.8f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 14f), -ph * 18f)))
    }
}

// ---------- 3D helpers ----------
private fun vg(top: Color, bot: Color, y: Float, h: Float) = Brush.verticalGradient(listOf(top, bot), startY = y, endY = y + h)
private fun hg3(edge: Color, mid: Color, x: Float, w: Float) = Brush.horizontalGradient(listOf(edge, mid, edge), startX = x, endX = x + w)
private fun DrawScope.rr(b: Brush, x: Float, y: Float, w: Float, h: Float, r: Float) = drawRoundRect(b, Offset(x, y), Size(w, h), CornerRadius(r, r))
private fun DrawScope.rc(c: Color, x: Float, y: Float, w: Float, h: Float, r: Float) = drawRoundRect(c, Offset(x, y), Size(w, h), CornerRadius(r, r))
private fun DrawScope.shadow(x: Float, y: Float, w: Float, h: Float, r: Float) {
    for (k in 4 downTo 1) drawRoundRect(Color.Black.copy(alpha = 0.09f), Offset(x + k * 1.1f, y + k * 1.7f), Size(w, h), CornerRadius(r + k, r + k))
}
private fun DrawScope.gloss(x: Float, y: Float, w: Float, h: Float, r: Float) =
    drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.32f), Color.Transparent), startY = y, endY = y + h * 0.55f), Offset(x, y), Size(w, h * 0.55f), CornerRadius(r, r))
private fun DrawScope.lead(a: Offset, b: Offset) {
    drawLine(Color(0xFF6E7378), a, b, 3f, StrokeCap.Round); drawLine(Color(0xFFD5D9DD), a, b, 2f, StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.7f), Offset(a.x - 0.5f, a.y), Offset(b.x - 0.5f, b.y), 0.7f)
}
private fun DrawScope.metalDisc(cx: Float, cy: Float, r: Float) {
    drawCircle(Brush.radialGradient(listOf(Color(0xFFF4F6F8), Color(0xFFA7ADB3), Color(0xFF5B6168)), Offset(cx - r * 0.3f, cy - r * 0.3f), r * 1.5f), r, Offset(cx, cy))
    drawCircle(Color.Black.copy(alpha = 0.35f), r, Offset(cx, cy), style = Stroke(0.8f))
}
private fun DrawScope.bulb(col: Color, a: Float, x: Float, y: Float, r: Float = 13f) {
    if (a > 0.02f) drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.65f * a.coerceAtMost(1f)), Color.Transparent), Offset(x, y), r * 2.8f), r * 2.8f, Offset(x, y))
    drawCircle(col.copy(alpha = 0.22f + 0.78f * a.coerceIn(0f, 1f)), r, Offset(x, y))
    drawCircle(Color.White.copy(alpha = 0.5f * a.coerceIn(0f, 1f)), r * 0.4f, Offset(x - r * 0.3f, y - r * 0.3f))
}
private fun DrawScope.led5mm(col: Color, a: Float, cx: Float, y: Float) {
    val aa = a.coerceIn(0f, 1f)
    if (aa > 0.02f) drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.7f * aa), Color.Transparent), Offset(cx, y), 40f), 40f, Offset(cx, y))
    val dark = lerp(col, Color.Black, 0.5f); val mid = col.copy(alpha = 0.5f + 0.5f * aa); val light = lerp(col, Color.White, 0.35f + 0.55f * aa)
    rc(dark, cx - 15f, y + 14f, 30f, 6f, 2f)
    drawRect(hg3(dark, mid, cx - 13f, 26f), Offset(cx - 13f, y), Size(26f, 18f))
    drawCircle(Brush.radialGradient(listOf(light, mid, dark), Offset(cx - 4f, y - 5f), 20f), 13f, Offset(cx, y))
    drawOval(Color.White.copy(alpha = 0.55f), Offset(cx - 8f, y - 10f), Size(7f, 4.5f))
}
private fun ledCol(id: String) = when (id) { "led_green" -> Color(0xFF30D158); "led_yellow" -> Color(0xFFFFD60A); "led_blue" -> Color(0xFF0A84FF); "led_white" -> Color(0xFFF5F5F5); "led_orange" -> Color(0xFFFF9F0A); else -> Color(0xFFFF3B30) }

private fun DrawScope.module(w: Float, h: Float, col: Color, label: String, pt: Paint) {
    shadow(0f, 0f, w, h, 5f); rr(vg(lerp(col, Color.White, 0.25f), lerp(col, Color.Black, 0.35f), 0f, h), 0f, 0f, w, h, 5f); gloss(0f, 0f, w, h, 5f)
    for (p in listOf(Offset(6f, 6f), Offset(w - 6f, 6f))) { drawCircle(Color(0xFFD9DCE0), 2.6f, p); drawCircle(Color(0xFF222222), 1.2f, p) }
    txt(pt, label, w / 2, h * 0.5f, 7.5f, Color.White)
}
private fun DrawScope.to92(cx: Float, label: String, pt: Paint) {
    drawCircle(Brush.radialGradient(listOf(Color(0xFF5A5A5A), Color(0xFF151515)), Offset(cx - 5f, 18f), 28f), 16f, Offset(cx, 24f))
    drawRect(vg(Color(0xFF2E2E2E), Color(0xFF0C0C0C), 24f, 22f), Offset(cx - 16f, 24f), Size(32f, 22f))
    drawRect(Color.White.copy(alpha = 0.07f), Offset(cx - 11f, 12f), Size(22f, 32f))
    txt(pt, label, cx, 34f, 6.5f, Color(0xFFCCCCCC))
}
private fun DrawScope.fan(c: Comp, cx: Float, cy: Float, r: Float, sp: Float) {
    c.ang += sp * 14f
    metalDisc(cx, cy, r)
    for (k in 0 until 3) { val a = Math.toRadians(c.ang + k * 120.0); drawLine(Color(0xFF3A3F45), Offset(cx, cy), Offset(cx + cos(a).toFloat() * (r - 3f), cy + sin(a).toFloat() * (r - 3f)), 4f, StrokeCap.Round) }
    drawCircle(Color(0xFF222222), 3f, Offset(cx, cy))
}
private fun resBands(id: String) = when (id) {
    "res220" -> listOf(0xFFE53935, 0xFFE53935, 0xFF6D4C41); "res10k" -> listOf(0xFF6D4C41, 0xFF111111, 0xFFFB8C00)
    "res1k" -> listOf(0xFF6D4C41, 0xFF111111, 0xFFE53935); else -> listOf(0xFFFDD835, 0xFF8E24AA, 0xFFE53935)
}

fun DrawScope.drawComp(c: Comp, sim: Sim, pal: Pal, pt: Paint, ph: Float, sel: Boolean, pend: Int, ar: Boolean) {
    val d = c.def; val w = d.w; val h = d.h; val id = d.id
    translate(c.x, c.y) {
        val cx = w / 2; val cy = h / 2
        if (!d.board) txt(pt, if (ar) d.ar else d.en, cx, -6f, 8f, pal.text)
        when {
            d.board -> {
                val top = if (id == "nano") Color(0xFF2B63C4) else Color(0xFF00A5AE); val bot = if (id == "nano") Color(0xFF0E2E66) else Color(0xFF005F66)
                shadow(0f, 0f, w, h, 6f); rr(vg(top, bot, 0f, h), 0f, 0f, w, h, 6f); gloss(0f, 0f, w, h, 6f)
                drawRoundRect(lerp(bot, Color.Black, 0.4f), Offset.Zero, Size(w, h), CornerRadius(6f, 6f), style = Stroke(1.5f))
                for (yy in listOf(0f, h - 12f)) { drawRect(vg(Color(0xFF3A3A3A), Color(0xFF0E0E0E), yy, 12f), Offset(10f, yy), Size(w - 20f, 12f)) }
                val ux = if (id == "nano") -4f else -9f
                drawRect(Brush.horizontalGradient(listOf(Color(0xFFEDEFF1), Color(0xFF8E959B)), startX = ux, endX = ux + 38f), Offset(ux, h * 0.2f), Size(38f, h * 0.3f))
                drawRect(Color.Black.copy(alpha = 0.25f), Offset(ux + 4f, h * 0.2f + 4f), Size(26f, h * 0.3f - 8f))
                if (id != "nano") drawRect(vg(Color(0xFF3A3A3A), Color(0xFF0A0A0A), h * 0.6f, h * 0.24f), Offset(-6f, h * 0.6f), Size(36f, h * 0.24f))
                val chW = w * 0.27f; val chH = h * 0.14f; val chX = w * 0.5f; val chY = h * 0.5f
                for (i in 0 until 14) { val lx = chX + 3f + i * (chW - 6f) / 13f; drawRect(Color(0xFFC6C9CC), Offset(lx, chY - 3f), Size(2f, 3f)); drawRect(Color(0xFFC6C9CC), Offset(lx, chY + chH), Size(2f, 3f)) }
                rr(vg(Color(0xFF454545), Color(0xFF0A0A0A), chY, chH), chX, chY, chW, chH, 2f)
                txt(pt, "ATMEGA328P", chX + chW / 2, chY + chH * 0.66f, 5.5f, Color(0xFFBBBBBB))
                rr(vg(Color(0xFFF0F1F2), Color(0xFF8E9399), h * 0.62f, 9f), w * 0.36f, h * 0.62f, 20f, 9f, 4f)
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFF7A6E), Color(0xFFA8200F)), Offset(w * 0.2f, h * 0.3f), 9f), 6.5f, Offset(w * 0.2f, h * 0.3f))
                txt(pt, d.en.uppercase(), w * 0.33f, h * 0.4f, if (id == "mega") 13f else 10f, Color.White.copy(alpha = 0.92f))
                txt(pt, "∞", w * 0.33f, h * 0.55f, 14f, Color.White.copy(alpha = 0.7f))
                val on = sim.mode[13] == 1 && (sim.dout[13] ?: 0) > 0
                bulb(Color(0xFFFFB020), if (on) 1f else 0f, w - 34f, h * 0.3f, 4.5f); txt(pt, "L", w - 34f, h * 0.3f + 13f, 6f, Color.White)
                bulb(Color(0xFF30D158), if (sim.running) 1f else 0.1f, w - 54f, h * 0.3f, 4.5f); txt(pt, "ON", w - 54f, h * 0.3f + 13f, 6f, Color.White)
            }
            id.startsWith("led_") && id != "led_rgb" && id != "led_bar" -> {
                lead(Offset(w / 3, 42f), Offset(w / 3, h)); lead(Offset(2 * w / 3, 38f), Offset(2 * w / 3, h))
                led5mm(ledCol(id), sim.lit(c, "A", "K"), cx, 24f)
            }
            id == "led_rgb" -> {
                val r = sim.lit(c, "R", "K"); val g = sim.lit(c, "G", "K"); val b = sim.lit(c, "B", "K")
                for (i in 0..3) lead(Offset(w * (i + 1) / 5, 42f), Offset(w * (i + 1) / 5, h))
                led5mm(Color(r.coerceIn(0f, 1f), g.coerceIn(0f, 1f), b.coerceIn(0f, 1f)).let { if (max(r, max(g, b)) < 0.02f) Color(0xFFDDDDDD) else it }, max(r, max(g, b)), cx, 24f)
            }
            id == "led_bar" -> {
                shadow(0f, 0f, w, h, 3f); rr(vg(Color(0xFF3A3A3A), Color(0xFF0E0E0E), 0f, h), 0f, 0f, w, h, 3f)
                for (i in 0 until 10) {
                    val px = w * (i + 1) / 12f; val col = if (i < 6) Color(0xFF30D158) else if (i < 9) Color(0xFFFFD60A) else Color(0xFFFF3B30)
                    val a = sim.lit(c, "L${i + 1}", "GND"); if (a > 0.02f) drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.55f * a), Color.Transparent), Offset(px, 16f), 14f), 14f, Offset(px, 16f))
                    rr(Brush.verticalGradient(listOf(lerp(col, Color.White, 0.3f + 0.5f * a).copy(alpha = 0.35f + 0.65f * a), lerp(col, Color.Black, 0.4f).copy(alpha = 0.5f + 0.5f * a)), startY = 8f, endY = 24f), px - 4f, 8f, 8f, 16f, 1.5f)
                }
            }
            id == "traffic" -> {
                shadow(0f, 0f, w, h - 8f, 8f); rr(vg(Color(0xFF3B3B3B), Color(0xFF0B0B0B), 0f, h), 0f, 0f, w, h - 8f, 8f); gloss(0f, 0f, w, h - 8f, 8f)
                val cols = listOf(Color(0xFFFF3B30), Color(0xFFFFD60A), Color(0xFF30D158)); val pn = listOf("R", "Y", "G")
                for (i in 0..2) { val y = 24f + i * 34f; drawCircle(Color.Black, 14f, Offset(cx, y)); bulb(cols[i], sim.lit(c, pn[i], "GND"), cx, y, 11f); drawArc(Color(0xFF222222), 180f, 180f, true, Offset(cx - 15f, y - 17f), Size(30f, 12f)) }
            }
            id == "seg7" -> {
                shadow(0f, 0f, w, h, 4f); rr(vg(Color(0xFF3A3A3A), Color(0xFF0C0C0C), 0f, h), 0f, 0f, w, h, 4f)
                rc(Color(0xFF1A0505), 8f, 8f, w - 16f, h - 22f, 3f)
                val rects = mapOf("a" to floatArrayOf(20f, 14f, 30f, 6f), "b" to floatArrayOf(50f, 20f, 6f, 26f), "c" to floatArrayOf(50f, 54f, 6f, 26f), "d" to floatArrayOf(20f, 84f, 30f, 6f),
                    "e" to floatArrayOf(14f, 54f, 6f, 26f), "f" to floatArrayOf(14f, 20f, 6f, 26f), "g" to floatArrayOf(20f, 49f, 30f, 6f))
                for ((k, r) in rects) {
                    val a = sim.lit(c, k, "COM")
                    if (a > 0.1f) drawRoundRect(Color(0xFFFF3B30).copy(alpha = 0.35f), Offset(r[0] - 3f, r[1] - 3f), Size(r[2] + 6f, r[3] + 6f), CornerRadius(4f, 4f))
                    drawRoundRect(Color(0xFFFF3B30).copy(alpha = if (a > 0.1f) 1f else 0.14f), Offset(r[0], r[1]), Size(r[2], r[3]), CornerRadius(2f, 2f))
                }
                drawCircle(Color(0xFFFF3B30).copy(alpha = if (sim.lit(c, "dp", "COM") > 0.1f) 1f else 0.14f), 3f, Offset(62f, 88f))
            }
            id == "buzzer" -> {
                val on = sim.buzzFreq() > 0 && sim.pl(c, "-") == 0.0 && (sim.tones.keys.any { sim.pinNet(it) == sim.pn(c, "+") } || (sim.pl(c, "+") ?: 0.0) > 0.5)
                drawCircle(Color.Black.copy(alpha = 0.3f), 21f, Offset(cx + 2f, 28f))
                drawCircle(Brush.radialGradient(listOf(Color(0xFF555555), Color(0xFF0E0E0E)), Offset(cx - 6f, 16f), 34f), 20f, Offset(cx, 26f))
                drawCircle(Color(0xFF080808), 4f, Offset(cx, 26f)); drawCircle(Color.White.copy(alpha = 0.12f), 14f, Offset(cx, 26f), style = Stroke(1f))
                txt(pt, "+", cx - 13f, 14f, 8f, Color.White)
                if (on) for (k in 0..1) drawCircle(pal.accent.copy(alpha = 0.7f - k * 0.3f), 24f + ((ph * 14f + k * 7f) % 14f), Offset(cx, 26f), style = Stroke(2f))
            }
            id == "relay" -> {
                val on = (sim.pl(c, "IN") ?: 0.0) > 0.5
                shadow(0f, 0f, w, h, 4f); rr(vg(Color(0xFF2E8B57), Color(0xFF14522F), 0f, h), 0f, 0f, w, h, 4f)
                rr(vg(Color(0xFF4A86F0), Color(0xFF1E48A8), 4f, 38f), 20f, 4f, 50f, 38f, 3f); gloss(20f, 4f, 50f, 38f, 3f)
                txt(pt, "SRD-05VDC", 45f, 22f, 6.5f, Color.White); txt(pt, "RELAY", 45f, 33f, 7f, Color.White)
                bulb(Color(0xFF30D158), if (on) 1f else 0f, 10f, 14f, 4f); txt(pt, if (on) "ON" else "OFF", 10f, 29f, 6f, Color.White)
            }
            id == "neopixel" -> {
                shadow(0f, 0f, w, h - 10f, 3f); rr(vg(Color(0xFFF1F1F1), Color(0xFFB9B9B9), 0f, h), 0f, 0f, w, h - 10f, 3f)
                for (i in 0 until 8) {
                    val v = sim.pixShown[i]; val x = 17f + i * 16f; rc(Color(0xFFEDEDED), x - 6f, 12f, 12f, 12f, 1.5f); rc(Color(0xFFBBBBBB), x - 6f, 12f, 12f, 12f, 1.5f)
                    if (v == 0) drawCircle(Color(0xFF555555), 3.5f, Offset(x, 18f)) else bulb(Color(0xFF000000L or (v.toLong() and 0xFFFFFFL)), 1f, x, 18f, 4.5f)
                }
            }
            id == "lcd" -> {
                val on = (sim.pl(c, "VCC") ?: 0.0) > 0.5
                shadow(0f, 0f, w, h, 4f); rr(vg(Color(0xFF1B7F3A), Color(0xFF0E4A22), 0f, h), 0f, 0f, w, h, 4f)
                rc(Color(0xFF111111), 6f, 12f, w - 12f, 70f, 3f)
                rr(if (on) Brush.verticalGradient(listOf(Color(0xFF5FE06F), Color(0xFF2E9F46)), startY = 16f, endY = 78f) else SolidColor(Color(0xFF2C312E)), 12f, 16f, w - 24f, 62f, 2f)
                if (on) for (r in 0..1) { for (k in 0 until 16) rc(Color(0xFF2E9F46), 15f + k * 10.9f, 24f + r * 24f, 9.5f, 16f, 1f); txt(pt, String(sim.lcdBuf[r]), 16f, 41f + r * 24f, 15f, Color(0xFF0B2A14), false, true) }
                gloss(12f, 16f, w - 24f, 62f, 2f)
            }
            id == "oled" -> {
                val on = (sim.pl(c, "VCC") ?: 0.0) > 0.5
                shadow(0f, 0f, w, h, 4f); rr(vg(Color(0xFF1F4FA8), Color(0xFF10285A), 0f, h), 0f, 0f, w, h, 4f)
                rc(Color.Black, 8f, 14f, w - 16f, 64f, 2f)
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
                drawRect(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Transparent), Offset(8f, 14f), Offset(w * 0.6f, 60f)), Offset(8f, 14f), Size(w - 16f, 64f))
            }
            id == "servo" -> {
                rr(vg(Color(0xFF42A5F5), Color(0xFF0D47A1), 8f, 44f), 10f, 8f, w - 20f, 44f, 4f); gloss(10f, 8f, w - 20f, 44f, 4f)
                rr(vg(Color(0xFF42A5F5), Color(0xFF0D47A1), 22f, 12f), 0f, 22f, w, 12f, 3f); drawCircle(Color(0xFF0A2A66), 2.5f, Offset(5f, 28f)); drawCircle(Color(0xFF0A2A66), 2.5f, Offset(w - 5f, 28f))
                txt(pt, "SG90", cx - 14f, 46f, 7f, Color.White)
                val cols = listOf(Color(0xFFFF9800), Color(0xFFE53935), Color(0xFF6D4C41))
                for (i in 0..2) lead2(Offset(cx - 8f + i * 8f, 52f), Offset(w * (i + 1) / 4, h), cols[i])
                val a = sim.servoAngle(c); val rad = Math.toRadians(a.toDouble())
                drawLine(Color.Black.copy(alpha = 0.3f), Offset(cx + 1f, 31f), Offset(cx + 1f - cos(rad).toFloat() * 30f, 31f - sin(rad).toFloat() * 30f), 7f, StrokeCap.Round)
                drawLine(Color(0xFFF2F2F2), Offset(cx, 28f), Offset(cx - cos(rad).toFloat() * 30f, 28f - sin(rad).toFloat() * 30f), 6f, StrokeCap.Round)
                metalDisc(cx, 28f, 6f); txt(pt, "$a°", cx + 22f, 46f, 8f, Color.White)
            }
            id == "dcmotor" || id == "stepper" -> {
                val sp = if (id == "dcmotor") sim.lit(c, "+", "-") else maxOf(sim.lit(c, "IN1", "GND"), sim.lit(c, "IN2", "GND"), sim.lit(c, "IN3", "GND"), sim.lit(c, "IN4", "GND"))
                val my = h * 0.4f; shadow(cx - 26f, my - 26f, 52f, 52f, 26f)
                if (id == "stepper") { rr(vg(Color(0xFF8A9096), Color(0xFF3A3F45), my - 30f, 60f), cx - 32f, my - 32f, 64f, 64f, 5f); gloss(cx - 32f, my - 32f, 64f, 64f, 5f) }
                else drawCircle(Brush.radialGradient(listOf(Color(0xFFB8BEC4), Color(0xFF5B6168)), Offset(cx - 8f, my - 8f), 40f), 27f, Offset(cx, my))
                fan(c, cx, my, 19f, sp)
                if (id == "dcmotor") { drawRect(Color(0xFFE53935), Offset(cx - 10f, h - 12f), Size(6f, 12f)); drawRect(Color(0xFF222222), Offset(cx + 4f, h - 12f), Size(6f, 12f)) }
            }
            id == "hcsr04" -> {
                shadow(0f, 0f, w, h, 4f); rr(vg(Color(0xFF2E7BD6), Color(0xFF0E3F86), 0f, h), 0f, 0f, w, h, 4f); gloss(0f, 0f, w, h, 4f)
                for (sx in listOf(cx - 28f, cx + 28f)) {
                    drawCircle(Color.Black.copy(alpha = 0.35f), 17f, Offset(sx + 1.5f, 27f)); metalDisc(sx, 25f, 16f)
                    drawCircle(Brush.radialGradient(listOf(Color(0xFF444444), Color(0xFF0C0C0C)), Offset(sx, 25f), 12f), 12f, Offset(sx, 25f))
                    for (r in listOf(4f, 7f, 10f)) drawCircle(Color(0xFF777777), r, Offset(sx, 25f), style = Stroke(0.7f))
                }
                rc(Color(0xFFC9CDD1), cx - 5f, 20f, 10f, 5f, 1f); txt(pt, "${c.v("d").toInt()} cm", cx, 52f, 8.5f, Color.White)
            }
            id == "dht22" -> {
                shadow(6f, 0f, w - 12f, 50f, 3f); rr(vg(Color(0xFFF4F6F8), Color(0xFFB4BAC0), 0f, 50f), 6f, 0f, w - 12f, 50f, 3f)
                for (i in 0 until 6) rc(Color(0xFF3A3F45), 12f, 5f + i * 4.5f, w - 24f, 2f, 1f)
                txt(pt, "DHT22", cx, 38f, 7f, Color(0xFF222222)); txt(pt, "${c.v("t").toInt()}°C ${c.v("h").toInt()}%", cx, 47f, 5.5f, Color(0xFF222222))
                for (i in 0..2) lead(Offset(w * (i + 1) / 4, 50f), Offset(w * (i + 1) / 4, h))
            }
            id == "pot" -> {
                shadow(0f, 0f, w, h, 4f); rr(vg(Color(0xFF3A7BD5), Color(0xFF123A7A), 0f, h), 0f, 0f, w, h, 4f); gloss(0f, 0f, w, h, 4f)
                for (k in 0..10) { val a = Math.toRadians(135.0 + 27.0 * k); drawLine(Color.White.copy(alpha = 0.6f), Offset(cx + cos(a).toFloat() * 24f, 38f + sin(a).toFloat() * 24f), Offset(cx + cos(a).toFloat() * 27f, 38f + sin(a).toFloat() * 27f), 1f) }
                metalDisc(cx, 38f, 20f); val a = Math.toRadians(135.0 + 270.0 * c.v("v") / 1023.0)
                drawLine(Color(0xFF222222), Offset(cx, 38f), Offset(cx + cos(a).toFloat() * 17f, 38f + sin(a).toFloat() * 17f), 3f, StrokeCap.Round)
            }
            id == "pir" -> {
                shadow(0f, 0f, w, h, 4f); rr(vg(Color(0xFF3AA55D), Color(0xFF1B5E34), 0f, h), 0f, 0f, w, h, 4f)
                drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFD5D8DB), Color(0xFF9EA4AA)), Offset(cx - 6f, 16f), 30f), 20f, Offset(cx, 26f))
                for (k in 0 until 6) { val a = Math.toRadians(k * 60.0); drawLine(Color(0xFF9EA4AA), Offset(cx, 26f), Offset(cx + cos(a).toFloat() * 20f, 26f + sin(a).toFloat() * 20f), 0.8f) }
                if (c.v("m") > 0.5f) bulb(Color(0xFFFF3B30), 1f, cx, 26f, 8f)
            }
            id == "mq2" -> {
                module(w, h, Color(0xFF2B6C9C), "MQ-2", pt); metalDisc(cx, 26f, 18f)
                for (k in -3..3) { drawLine(Color(0xFF555B61), Offset(cx + k * 5f, 10f), Offset(cx + k * 5f, 42f), 0.7f); drawLine(Color(0xFF555B61), Offset(cx - 16f, 26f + k * 5f), Offset(cx + 16f, 26f + k * 5f), 0.7f) }
            }
            id == "ldr" -> {
                module(w, h, Color(0xFF2B6C9C), "LDR", pt); drawCircle(Brush.radialGradient(listOf(Color(0xFFE8C078), Color(0xFFA07020)), Offset(cx, 22f), 16f), 14f, Offset(cx, 22f))
                for (k in 0..3) drawLine(Color(0xFF5C3A10), Offset(cx - 10f, 14f + k * 5f), Offset(cx + 10f, 14f + k * 5f), 1.2f)
            }
            id == "soil" || id == "water" || id == "rain" -> {
                module(w, h, if (id == "soil") Color(0xFF111111) else Color(0xFF1E5E34), if (id == "soil") "SOIL" else if (id == "rain") "RAIN" else "WATER", pt)
                for (k in 0 until 6) rc(Color(0xFFD4B24C), 8f + k * (w - 20f) / 5f, 8f, 3.5f, 20f, 1f)
            }
            id == "flame" || id == "ir" -> {
                module(w, h, Color(0xFF1E5FA8), if (id == "flame") "FLAME" else "IR", pt)
                drawCircle(Color(0xFF111111), 6f, Offset(w * 0.3f, 14f)); drawCircle(Color(0xFFDDDDDD).copy(alpha = 0.8f), 6f, Offset(w * 0.7f, 14f))
            }
            id == "sound" -> { module(w, h, Color(0xFF2B6C9C), "SOUND", pt); metalDisc(cx, 18f, 9f); drawCircle(Color(0xFF111111), 3f, Offset(cx, 18f)) }
            id == "hall" || id == "lm35" || id == "tmp36" -> to92(cx, id.uppercase(), pt).also { for (i in 0..2) lead(Offset(cx - 10f + i * 10f, 46f), Offset(w * (i + 1) / 4, h)) }
            id == "touch" -> {
                module(w, h, Color(0xFF6A2C91), "TOUCH", pt); drawCircle(Color(0xFFD4B24C), 10f, Offset(cx, 22f), style = Stroke(2f))
                if (c.v("m") > 0.5f) bulb(Color(0xFF30D158), 1f, cx, 22f, 6f)
            }
            id == "vibration" -> { module(w, h, Color(0xFF1E5FA8), "SW-420", pt); drawCircle(Color(0xFF111111), 5f, Offset(cx, 16f)); if (c.v("m") > 0.5f) bulb(Color(0xFFFF9F0A), 1f, cx, 16f, 5f) }
            id == "button" -> {
                val on = c.v("p") > 0.5f
                lead(Offset(0f, cy), Offset(14f, cy)); lead(Offset(w, cy), Offset(w - 14f, cy))
                shadow(14f, 4f, w - 28f, h - 8f, 3f); rr(vg(Color(0xFF8E9399), Color(0xFF3F4449), 4f, h - 8f), 14f, 4f, w - 28f, h - 8f, 3f)
                drawCircle(Color.Black.copy(alpha = 0.4f), if (on) 11f else 13f, Offset(cx + 1f, cy + 2f))
                drawCircle(Brush.radialGradient(listOf(if (on) Color(0xFF8E1B1B) else Color(0xFFFF5A4D), if (on) Color(0xFF3B0A0A) else Color(0xFF9E1F18)), Offset(cx - 4f, cy - 4f), 20f), if (on) 10f else 12f, Offset(cx, if (on) cy + 1.5f else cy))
            }
            id == "switch" -> {
                val on = c.v("p") > 0.5f
                lead(Offset(0f, cy), Offset(10f, cy)); lead(Offset(w, cy), Offset(w - 10f, cy))
                rr(vg(Color(0xFFC4C8CC), Color(0xFF6E747A), 4f, h - 8f), 10f, 4f, w - 20f, h - 8f, 3f); rc(Color(0xFF111111), 16f, 12f, w - 32f, h - 24f, 2f)
                rr(vg(if (on) Color(0xFF6CF0B0) else Color(0xFF666666), if (on) Color(0xFF1E9E64) else Color(0xFF222222), 8f, h - 16f), if (on) cx else 14f, 8f, cx - 12f, h - 16f, 3f)
            }
            id == "keypad" -> {
                shadow(0f, 0f, w, h, 5f); rr(vg(Color(0xFF666B72), Color(0xFF2E3237), 0f, h), 0f, 0f, w, h, 5f)
                val L = "123A456B789C*0#D"
                for (i in 0 until 16) { val x = 8f + (i % 4) * 29f; val y = 10f + (i / 4) * 29f; rr(vg(Color(0xFFF0F0F0), Color(0xFFA6A9AD), y, 24f), x, y, 25f, 24f, 4f); txt(pt, L[i].toString(), x + 12.5f, y + 16f, 11f, Color(0xFF222222)) }
            }
            id == "encoder" -> {
                module(w, h, Color(0xFF1F4FA8), "ENCODER", pt); metalDisc(cx, 30f, 19f)
                for (k in 0 until 20) { val a = Math.toRadians(k * 18.0); drawLine(Color(0xFF444A50), Offset(cx + cos(a).toFloat() * 16f, 30f + sin(a).toFloat() * 16f), Offset(cx + cos(a).toFloat() * 19f, 30f + sin(a).toFloat() * 19f), 1f) }
                if (c.v("p") > 0.5f) drawCircle(Color.Black.copy(alpha = 0.3f), 14f, Offset(cx, 30f))
            }
            id == "joystick" -> {
                module(w, h, Color(0xFF1B1B1B), "JOYSTICK", pt); rr(vg(Color(0xFF555555), Color(0xFF111111), 10f, 46f), cx - 24f, 10f, 48f, 46f, 6f)
                val sx = cx + (c.v("x") - 512f) / 512f * 9f; val sy = 33f + (c.v("y") - 512f) / 512f * 9f
                drawCircle(Color.Black.copy(alpha = 0.4f), 13f, Offset(sx + 2f, sy + 3f))
                drawCircle(Brush.radialGradient(listOf(Color(0xFF666666), Color(0xFF0A0A0A)), Offset(sx - 4f, sy - 4f), 18f), 12f, Offset(sx, sy))
            }
            id == "res220" || id == "res10k" || id == "res1k" || id == "res4k7" -> {
                lead(Offset(0f, cy), Offset(w, cy))
                rr(vg(Color(0xFFF4DDAA), Color(0xFF8E6A2C), 4f, h - 8f), 14f, 4f, w - 28f, h - 8f, 8f)
                resBands(id).forEachIndexed { i, b -> drawRect(vg(lerp(Color(b), Color.White, 0.3f), lerp(Color(b), Color.Black, 0.4f), 4f, h - 8f), Offset(24f + i * 9f, 5f), Size(4f, h - 10f)) }
                drawRect(vg(Color(0xFFFFD700), Color(0xFF9E7B00), 4f, h - 8f), Offset(w - 24f, 5f), Size(3.5f, h - 10f)); gloss(14f, 4f, w - 28f, h - 8f, 8f)
            }
            id == "diode" -> {
                lead(Offset(0f, cy), Offset(w, cy)); rr(Brush.verticalGradient(listOf(Color(0xFF4A4A4A), Color(0xFF0A0A0A)), startY = 4f, endY = h - 4f), 14f, 4f, 34f, h - 8f, 4f)
                rr(vg(Color(0xFFF0F0F0), Color(0xFF8E9399), 4f, h - 8f), 40f, 4f, 6f, h - 8f, 1f); txt(pt, "1N4007", 28f, cy + 2f, 5f, Color(0xFFCCCCCC))
            }
            id == "cap_cer" -> {
                lead(Offset(0f, cy), Offset(w, cy)); drawCircle(Brush.radialGradient(listOf(Color(0xFFFFC857), Color(0xFFC77D0A)), Offset(cx - 3f, cy - 3f), 16f), 12f, Offset(cx, cy)); txt(pt, "104", cx, cy + 3f, 7f, Color(0xFF4A2A00))
            }
            id == "cap_elec" -> {
                for (i in 0..1) lead(Offset(w * (i + 1) / 3, 52f), Offset(w * (i + 1) / 3, h))
                rr(hg3(Color(0xFF0A1A3A), Color(0xFF3A66C4), cx - 14f, 28f), cx - 14f, 8f, 28f, 46f, 3f)
                rr(hg3(Color(0xFFBBBBBB), Color(0xFFF4F4F4), cx - 14f, 8f), cx - 14f, 8f, 8f, 46f, 2f); for (k in 0..3) txt(pt, "-", cx - 10f, 20f + k * 9f, 8f, Color(0xFF222222))
                drawOval(Brush.radialGradient(listOf(Color(0xFFE8EAEC), Color(0xFF8E959B)), Offset(cx - 4f, 7f), 18f), Offset(cx - 14f, 2f), Size(28f, 12f)); txt(pt, "100µF", cx + 3f, 36f, 6f, Color.White)
            }
            id == "npn" -> { to92(cx, "2N2222", pt); for (i in 0..2) lead(Offset(cx - 10f + i * 10f, 46f), Offset(w * (i + 1) / 4, h)) }
            id == "battery9v" -> {
                shadow(2f, 0f, w - 4f, h - 4f, 4f); rr(vg(Color(0xFF3B3B3B), Color(0xFF0D0D0D), 0f, h), 2f, 0f, w - 4f, h - 4f, 4f); rr(vg(Color(0xFF2E9E4E), Color(0xFF14552A), 14f, 50f), 2f, 14f, w - 4f, 50f, 2f)
                txt(pt, "9V", cx, 46f, 16f, Color.White); metalDisc(w * 0.3f, h - 10f, 6f); metalDisc(w * 0.7f, h - 10f, 6f)
            }
            id == "battery_aa" -> {
                shadow(0f, 0f, w, h - 6f, 4f); rr(vg(Color(0xFF3B3B3B), Color(0xFF0D0D0D), 0f, h), 0f, 0f, w, h - 6f, 4f)
                for (i in 0 until 4) { val x = 8f + i * 28f; rr(hg3(Color(0xFF1E7A3A), Color(0xFF5FE08A), x, 24f), x, 8f, 24f, 22f, 6f) }
                txt(pt, "4×AA  6V", cx, 40f, 7f, Color.White)
            }
            id == "l298n" -> {
                shadow(0f, 0f, w, h, 3f); rr(vg(Color(0xFFD83A3A), Color(0xFF8E1616), 0f, h), 0f, 0f, w, h, 3f)
                rr(vg(Color(0xFF666B72), Color(0xFF22262B), 6f, 40f), cx - 24f, 6f, 48f, 40f, 2f); for (k in 0..6) drawLine(Color.Black.copy(alpha = 0.5f), Offset(cx - 22f + k * 7f, 8f), Offset(cx - 22f + k * 7f, 44f), 2f)
                rr(vg(Color(0xFF2A7FFF), Color(0xFF123E8A), 12f, 20f), 4f, 12f, 22f, 20f, 2f); rr(vg(Color(0xFF2A7FFF), Color(0xFF123E8A), 12f, 20f), w - 26f, 12f, 22f, 20f, 2f)
                txt(pt, "L298N", cx, 62f, 8f, Color.White)
            }
            id == "breadboard" -> {
                shadow(0f, 0f, w, h, 3f); rr(vg(Color(0xFFF3EFE2), Color(0xFFC9C3AC), 0f, h), 0f, 0f, w, h, 3f)
                drawRect(Color(0xFFE53935), Offset(4f, 4f), Size(w - 8f, 2f)); drawRect(Color(0xFF1E88E5), Offset(4f, h - 6f), Size(w - 8f, 2f))
                for (i in 0 until 24) for (r in 0..3) drawRect(Color(0xFF3A3A3A), Offset(7f + i * 8.7f, 10f + r * 6.5f), Size(3f, 3f))
            }
            id == "rtc" -> { module(w, h, Color(0xFF2B6C9C), "DS3231", pt); metalDisc(cx + 14f, 20f, 12f); rc(Color(0xFF111111), 8f, 12f, 22f, 12f, 1f) }
            id == "sdcard" -> { module(w, h, Color(0xFFB02A2A), "SD", pt); rr(vg(Color(0xFFDDE0E3), Color(0xFF8E959B), 8f, 22f), 12f, 8f, w - 24f, 22f, 2f) }
            id == "bt" -> { module(w, h, Color(0xFF1E5FA8), "HC-05", pt); rr(vg(Color(0xFFE8EAEC), Color(0xFF8E959B), 6f, 24f), 10f, 6f, w - 20f, 24f, 2f); bulb(Color(0xFFFF3B30), if (sim.running) 1f else 0f, w - 10f, 40f, 3f) }
            else -> module(w, h, Color(0xFF1565C0), d.en.substringBefore(' '), pt)
        }
        if (sel) drawRoundRect(pal.accent, Offset(-4f, -4f), Size(w + 8f, h + 8f), CornerRadius(9f, 9f), style = Stroke(2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))))
        for ((i, pn) in d.pins.withIndex()) {
            val isPend = pend == i
            if (isPend) drawCircle(pal.accent.copy(alpha = 0.35f), 12f, Offset(pn.x, pn.y))
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF3B8), Color(0xFFD9A81E), Color(0xFF7A5A0E)), Offset(pn.x - 1.2f, pn.y - 1.2f), 7f), if (isPend) 6f else 4.4f, Offset(pn.x, pn.y))
            drawCircle(Color(0xFF1A1A1A), 1.5f, Offset(pn.x, pn.y))
            val lr = pn.x < 1f || pn.x > w - 1f
            val px = if (pn.x < 1f) pn.x + 9f else if (pn.x > w - 1f) pn.x - 9f else pn.x
            val py = if (lr) pn.y + 3f else if (pn.y < h / 2) pn.y + 12f else pn.y - 6f
            if (d.board && i % 2 != 0) continue
            if (!d.board && (id.startsWith("res") || id == "diode" || id == "cap_cer" || id == "button" || id == "switch")) continue
            txt(pt, pn.name, px, py, 6.5f, if (d.board) Color.White.copy(alpha = 0.9f) else pal.text.copy(alpha = 0.85f))
        }
    }
}

private fun DrawScope.lead2(a: Offset, b: Offset, col: Color) {
    drawLine(Color.Black.copy(alpha = 0.35f), a, b, 3.4f, StrokeCap.Round); drawLine(col, a, b, 2.4f, StrokeCap.Round)
}
