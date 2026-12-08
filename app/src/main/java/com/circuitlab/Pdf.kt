package com.circuitlab

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Pdf {
    private const val W = 595; private const val H = 842

    fun build(ctx: Context, cir: Circuit, code: String, name: String): File {
        val ar = AppState.lang == "ar"
        val doc = PdfDocument()
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        fun txt(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int = 0xFF0D2B52.toInt(), bold: Boolean = false, mono: Boolean = false, right: Boolean = false) {
            p.textSize = size; p.color = color; p.style = Paint.Style.FILL
            p.typeface = if (mono) Typeface.MONOSPACE else if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            p.textAlign = if (right) Paint.Align.RIGHT else Paint.Align.LEFT
            c.drawText(s, x, y, p)
        }
        // ---- page 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, 1).create())
        var c = page.canvas
        c.drawColor(0xFFFFFFFF.toInt())
        txt(c, name, 30f, 40f, 18f, bold = true)
        txt(c, (if (ar) "مخطط الدائرة • " else "Circuit schematic • ") + SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()), 30f, 56f, 9f, 0xFF555555.toInt())
        p.style = Paint.Style.STROKE; p.strokeWidth = 1f; p.color = 0xFF1565C0.toInt(); c.drawRect(30f, 66f, W - 30f, 400f, p)
        val cs = cir.comps.toList()
        if (cs.isNotEmpty()) {
            val minX = cs.minOf { it.x } - 10f; val minY = cs.minOf { it.y } - 14f
            val maxX = cs.maxOf { it.x + it.def.w } + 10f; val maxY = cs.maxOf { it.y + it.def.h } + 10f
            val sc = minOf((W - 80f) / (maxX - minX), 320f / (maxY - minY), 1.4f)
            c.save(); c.translate(40f, 74f); c.scale(sc, sc); c.translate(-minX, -minY)
            for (w in cir.wires) {
                val a = cir.pinPos(w.a, w.ap) ?: continue; val b = cir.pinPos(w.b, w.bp) ?: continue
                val my = (a.y + b.y) / 2; val path = android.graphics.Path(); path.moveTo(a.x, a.y); path.lineTo(a.x, my); path.lineTo(b.x, my); path.lineTo(b.x, b.y)
                p.style = Paint.Style.STROKE; p.strokeWidth = 1.6f; p.color = if (w.color == 0xFFFFFFFF.toInt()) 0xFF666666.toInt() else w.color; c.drawPath(path, p)
            }
            for (k in cs) {
                p.style = Paint.Style.FILL; p.color = 0xFFEAF3FD.toInt(); c.drawRect(k.x, k.y, k.x + k.def.w, k.y + k.def.h, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 1f; p.color = 0xFF1565C0.toInt(); c.drawRect(k.x, k.y, k.x + k.def.w, k.y + k.def.h, p)
                p.style = Paint.Style.FILL; p.textAlign = Paint.Align.CENTER; p.textSize = 7f; p.color = 0xFF0D2B52.toInt(); p.typeface = Typeface.DEFAULT
                c.drawText(cir.label(k.id), k.x + k.def.w / 2, k.y - 3f, p)
                for (pn in k.def.pins) { p.color = 0xFFE65100.toInt(); c.drawCircle(k.x + pn.x, k.y + pn.y, 2.5f, p); p.color = 0xFF0D2B52.toInt(); p.textSize = 4.5f; c.drawText(pn.name, k.x + pn.x, if (pn.y < k.def.h / 2) k.y + pn.y + 8f else k.y + pn.y - 4f, p) }
            }
            c.restore()
        }
        txt(c, if (ar) "جدول التوصيلات" else "Connections", 30f, 422f, 11f, bold = true)
        txt(c, if (ar) "قائمة المكونات (BOM)" else "Bill of Materials (BOM)", 320f, 422f, 11f, bold = true)
        var y = 438f
        for ((i, w) in cir.wires.withIndex()) {
            if (y > 815f) { txt(c, "…", 30f, y, 8f); break }
            txt(c, "${i + 1}. ${cir.label(w.a)}.${cir.comp(w.a)?.def?.pins?.getOrNull(w.ap)?.name} → ${cir.label(w.b)}.${cir.comp(w.b)?.def?.pins?.getOrNull(w.bp)?.name}".take(62), 30f, y, 7.5f)
            y += 11f
        }
        y = 438f
        for ((i, g) in cs.groupBy { it.def.id }.entries.withIndex()) {
            if (y > 815f) break
            val d = g.value[0].def
            txt(c, "${i + 1}. ${if (ar) d.ar else d.en}", 320f, y, 8f); txt(c, "× ${g.value.size}", W - 30f, y, 8f, right = true); y += 12f
        }
        doc.finishPage(page)
        // ---- code pages
        val lines = code.replace("\t", "  ").lines(); var pn = 2; var idx = 0
        while (idx < lines.size || pn == 2) {
            page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pn).create()); c = page.canvas; c.drawColor(0xFFFFFFFF.toInt())
            txt(c, (if (ar) "كود Arduino" else "Arduino code") + " — " + name, 30f, 40f, 13f, bold = true)
            var yy = 62f
            while (idx < lines.size && yy < 810f) {
                txt(c, (idx + 1).toString().padStart(3), 30f, yy, 8f, 0xFF888888.toInt(), mono = true)
                txt(c, lines[idx].take(100), 56f, yy, 8f, 0xFF111111.toInt(), mono = true); yy += 10.5f; idx++
            }
            doc.finishPage(page); pn++
            if (idx >= lines.size) break
        }
        val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
        val f = File(dir, name.replace(Regex("[^A-Za-z0-9_\\-]+"), "_").trim('_').ifEmpty { "circuit" } + ".pdf")
        f.outputStream().use { doc.writeTo(it) }; doc.close(); return f
    }

    fun saveToDevice(ctx: Context, f: File): String? {
        return try {
            if (Build.VERSION.SDK_INT >= 29) {
                val v = ContentValues().apply { put(MediaStore.Downloads.DISPLAY_NAME, f.name); put(MediaStore.Downloads.MIME_TYPE, "application/pdf"); put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS) }
                val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v) ?: return null
                ctx.contentResolver.openOutputStream(uri)?.use { o -> f.inputStream().use { it.copyTo(o) } }
                "Downloads/" + f.name
            } else {
                val d = ctx.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: return null
                val o = File(d, f.name); f.copyTo(o, true); o.absolutePath
            }
        } catch (e: Exception) { null }
    }

    fun share(ctx: Context, f: File) {
        val uri: Uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
        val i = Intent(Intent.ACTION_SEND).apply { type = "application/pdf"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        ctx.startActivity(Intent.createChooser(i, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
