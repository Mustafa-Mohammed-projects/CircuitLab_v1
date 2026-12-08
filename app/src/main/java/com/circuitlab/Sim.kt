package com.circuitlab

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue

class NetGraph(val pn: Map<String, Int>, val mem: Map<Int, List<Pair<Comp, Int>>>, val comps: List<Comp>)
class OSh(val k: Int, val a: Int, val b: Int, val c: Int, val d: Int, val s: String)

class Sim {
    @Volatile var g = NetGraph(emptyMap(), emptyMap(), emptyList())
    val mode = ConcurrentHashMap<Int, Int>()
    val dout = ConcurrentHashMap<Int, Int>()
    val tones = ConcurrentHashMap<Int, Int>()
    val toneEnd = ConcurrentHashMap<Int, Long>()
    val servos = ConcurrentHashMap<Int, Int>()
    var running by mutableStateOf(false)
    var serial by mutableStateOf("")
    var tick by mutableIntStateOf(0)
    var msg by mutableStateOf<String?>(null)
    val lcdBuf = Array(2) { CharArray(16) { ' ' } }
    var lcdR = 0; var lcdC = 0
    val oBuf = java.util.Collections.synchronizedList(ArrayList<OSh>())
    @Volatile var oShown: List<OSh> = emptyList()
    val pix = IntArray(64); @Volatile var pixShown = IntArray(64)
    private val inQ = ConcurrentLinkedQueue<Char>()
    private var cur: Run? = null
    private var th: Thread? = null
    private var audio: Thread? = null

    fun board(): Comp? = g.comps.firstOrNull { it.def.board }
    fun base(): Int = board()?.def?.base ?: 14

    fun rebuild(cir: Circuit) {
        val cs = cir.comps.toList(); val ws = cir.wires.toList()
        val par = HashMap<String, String>()
        fun find(x: String): String { var r = x; while (true) { val q = par[r]; if (q == null || q == r) return r; r = q } }
        fun uni(a: String, b: String) { val x = find(a); val y = find(b); if (x != y) par[x] = y }
        for (w in ws) uni("${w.a}:${w.ap}", "${w.b}:${w.bp}")
        for (c in cs) {
            val id = c.def.id
            if (id in setOf("res220", "res10k", "res1k", "res4k7", "diode", "breadboard")) for (i in 1 until c.def.pins.size) uni("${c.id}:0", "${c.id}:$i")
            if (c.def.board) for (pre in listOf("GND", "5V")) {
                val ix = c.def.pins.indices.filter { c.def.pins[it].name.startsWith(pre) }
                for (k in 1 until ix.size) uni("${c.id}:${ix[0]}", "${c.id}:${ix[k]}")
            }
        }
        val ids = HashMap<String, Int>(); val pn = HashMap<String, Int>(); val mem = HashMap<Int, MutableList<Pair<Comp, Int>>>()
        for (c in cs) for (i in c.def.pins.indices) {
            val r = find("${c.id}:$i"); val n = ids.getOrPut(r) { ids.size }
            pn["${c.id}:$i"] = n; mem.getOrPut(n) { ArrayList() }.add(c to i)
        }
        g = NetGraph(pn, mem, cs)
    }

    fun pn(c: Comp, name: String): Int { val i = c.def.pins.indexOfFirst { it.name == name }; return if (i < 0) -1 else g.pn["${c.id}:$i"] ?: -1 }
    fun pnIdx(cid: Int, i: Int): Int = g.pn["$cid:$i"] ?: -1
    fun pinNet(p: Int): Int {
        val b = board() ?: return -1
        val nm = if (p < b.def.base) "D$p" else "A${p - b.def.base}"
        val i = b.def.pins.indexOfFirst { it.name == nm }
        return if (i < 0) -1 else g.pn["${b.id}:$i"] ?: -1
    }
    private fun pinNum(c: Comp, nm: String): Int =
        if (nm[0] == 'D') nm.substring(1).toIntOrNull() ?: -1 else if (nm[0] == 'A') c.def.base + (nm.substring(1).toIntOrNull() ?: 0) else -1

    fun level(n: Int, hop: Int = 0): Double? {
        if (n < 0) return null
        val m = g.mem[n] ?: return null
        var best: Double? = null
        for ((c, i) in m) {
            val nm = c.def.pins[i].name
            if (c.def.id == "battery9v" || c.def.id == "battery_aa") { if (nm == "-") { return 0.0 } else { best = maxOf(best ?: 0.0, 1.0) }; continue }
            if (c.def.id == "l298n") {
                if (nm == "GND") return 0.0
                if (nm == "12V" || nm == "5V") best = maxOf(best ?: 0.0, 1.0)
                else if (nm.startsWith("OUT") && hop < 2) {
                    val sup = (level(pn(c, "12V"), hop + 1) ?: 0.0) > 0.5
                    val idx = nm.last()
                    val inp = level(pn(c, "IN$idx"), hop + 1) ?: 0.0
                    val en = level(pn(c, if (idx <= '2') "ENA" else "ENB"), hop + 1) ?: 1.0
                    if (sup) best = maxOf(best ?: 0.0, inp * en)
                }
                continue
            }
            if (!c.def.board) continue
            if (nm.startsWith("GND")) return 0.0
            if (nm.startsWith("5V") || nm == "VIN") best = maxOf(best ?: 0.0, 1.0)
            else if (nm.startsWith("3V3")) best = maxOf(best ?: 0.0, 0.66)
            else {
                val p = pinNum(c, nm)
                if (p >= 0 && mode[p] == 1) best = maxOf(best ?: 0.0, (dout[p] ?: 0) / 255.0)
            }
        }
        return best
    }
    fun pl(c: Comp, n: String): Double? = level(pn(c, n))
    fun lit(c: Comp, a: String, k: String): Float {
        val x = pl(c, a) ?: return 0f; val y = pl(c, k) ?: return 0f
        return if (y == 0.0 && x > 0.0) x.toFloat() else 0f
    }

    // ---- hardware API used by interpreter ----
    fun pinMode(p: Int, m: Int) { mode[p] = m; if (m != 1) dout.remove(p) }
    fun dWrite(p: Int, v: Int) { if (mode[p] != 1) mode[p] = 1; dout[p] = v }
    private fun sensorRaw(c: Comp, pin: String): Float? = when (c.def.id) {
        "pot" -> if (pin == "SIG") c.v("v") else null
        "ldr", "soil", "mq2", "water", "sound", "rain" -> if (pin == "AO") c.v("v") else null
        "tmp36" -> if (pin == "OUT") ((c.v("v") * 0.01f + 0.5f) / 5f * 1023f) else null
        "lm35" -> if (pin == "OUT") (c.v("v") * 0.01f / 5f * 1023f) else null
        "pir", "ir", "flame", "hall", "touch", "vibration" -> if (pin == "OUT" || pin == "DO") c.v("m") * 1023f else null
        "joystick" -> when (pin) { "VRX" -> c.v("x"); "VRY" -> c.v("y"); "SW" -> if (c.v("p") > 0.5f) 0f else 1023f; else -> null }
        "encoder" -> when (pin) { "SW" -> if (c.v("p") > 0.5f) 0f else 1023f; "CLK", "DT" -> 0f; else -> null }
        else -> null
    }
    fun dRead(p: Int): Int {
        val n = pinNet(p)
        if (n >= 0) {
            for ((c, i) in g.mem[n] ?: emptyList()) {
                if (c.def.id == "button" || c.def.id == "switch") {
                    if (c.v("p") > 0.5f) {
                        val o = pn(c, c.def.pins[if (i == 0) 1 else 0].name); val lv = level(o)
                        if (lv != null) return if (lv > 0.5) 1 else 0
                    }
                } else { val r = sensorRaw(c, c.def.pins[i].name); if (r != null) return if (r > 511) 1 else 0 }
            }
            if (mode[p] == 1) return if ((dout[p] ?: 0) > 127) 1 else 0
            val lv = level(n); if (lv != null && mode[p] != 2) return if (lv > 0.5) 1 else 0
        }
        return if (mode[p] == 2) 1 else 0
    }
    fun aRead(p: Int): Int {
        val n = pinNet(p); if (n < 0) return 0
        for ((c, i) in g.mem[n] ?: emptyList()) { val r = sensorRaw(c, c.def.pins[i].name); if (r != null) return r.toInt().coerceIn(0, 1023) }
        val lv = level(n); return if (lv != null) (lv * 1023).toInt() else 0
    }
    fun pulseIn(p: Int): Long {
        val n = pinNet(p)
        for ((c, i) in g.mem[n] ?: emptyList()) if (c.def.id == "hcsr04" && c.def.pins[i].name == "ECHO") {
            val us = (c.v("d") * 58f).toLong(); Thread.sleep(maxOf(1L, us / 1000)); return us
        }
        Thread.sleep(2); return 0L
    }
    fun dht(pin: Int, hum: Boolean): Double {
        val n = pinNet(pin)
        for ((c, _) in g.mem[n] ?: emptyList()) if (c.def.id == "dht22") return c.v(if (hum) "h" else "t").toDouble()
        return Double.NaN
    }
    fun tone(p: Int, f: Int, dur: Long) { tones[p] = f; if (dur > 0) toneEnd[p] = System.currentTimeMillis() + dur else toneEnd.remove(p) }
    fun noTone(p: Int) { tones.remove(p); toneEnd.remove(p) }
    private fun toneAlive(p: Int): Int {
        val f = tones[p] ?: return 0
        val e = toneEnd[p]; if (e != null && System.currentTimeMillis() > e) { tones.remove(p); toneEnd.remove(p); return 0 }
        return f
    }
    fun out(s: String) { var t = serial + s; if (t.length > 10000) t = t.takeLast(8000); serial = t }
    fun serialAvail(): Int = inQ.size
    fun serialRead(): Int = inQ.poll()?.code ?: -1
    fun serialLine(): String { val sb = StringBuilder(); while (true) { val c = inQ.poll() ?: break; if (c == '\n') break; sb.append(c) }; return sb.toString().trim() }
    fun sendSerial(s: String) { for (c in s) inQ.add(c); inQ.add('\n'); out("> $s\n") }
    fun lcdClear() { for (r in lcdBuf) java.util.Arrays.fill(r, ' '); lcdR = 0; lcdC = 0 }
    fun lcdCur(c: Int, r: Int) { lcdC = c; lcdR = r }
    fun lcdPrint(s: String) { for (ch in s) { if (lcdR in 0..1 && lcdC in 0..15) lcdBuf[lcdR][lcdC] = ch; lcdC++ } }
    fun pixShow() { pixShown = pix.copyOf() }
    fun oShow() { oShown = synchronized(oBuf) { ArrayList(oBuf) } }

    // ---- visuals ----
    fun servoAngle(c: Comp): Int { val n = pn(c, "SIG"); for ((p, a) in servos) if (pinNet(p) == n) return a; return 90 }
    fun buzzFreq(): Int {
        for (c in g.comps) if (c.def.id == "buzzer") {
            val n = pn(c, "+"); val k = pl(c, "-")
            if (k != 0.0) continue
            for (p in tones.keys) if (pinNet(p) == n) { val f = toneAlive(p); if (f > 0) return f }
            val lv = level(n); if (lv != null && lv > 0.5) return 2000
        }
        return 0
    }
    fun pinStates(): List<String> {
        val b = base()
        return mode.keys.sorted().map { p -> val nm = if (p < b) "D$p" else "A${p - b}"; nm + (if (mode[p] == 1) " OUT=${dout[p] ?: 0}" else if (mode[p] == 2) " PULLUP" else " IN") }
    }

    // ---- lifecycle ----
    fun check(code: String): String? {
        return try {
            val ip = Interp(this, code, Run())
            if (!ip.fns.containsKey("setup") || !ip.fns.containsKey("loop")) t("setup() and loop() must be defined", "يجب تعريف الدالتين setup() و loop()") else null
        } catch (e: ScriptEx) { fmtErr(e) } catch (e: Exception) { e.message }
    }
    private fun fmtErr(e: ScriptEx) = if (e.line > 0) t("Line ", "السطر ") + e.line + ": " + e.message else (e.message ?: "")

    fun start(code: String) {
        stop(); msg = null
        val rn = Run()
        val ip = try { Interp(this, code, rn) } catch (e: ScriptEx) { msg = fmtErr(e); return }
        if (!ip.fns.containsKey("setup") || !ip.fns.containsKey("loop")) { msg = t("setup() and loop() must be defined", "يجب تعريف الدالتين setup() و loop()"); return }
        mode.clear(); dout.clear(); tones.clear(); toneEnd.clear(); servos.clear(); inQ.clear(); lcdClear(); oBuf.clear(); oShown = emptyList()
        java.util.Arrays.fill(pix, 0); pixShown = IntArray(64); serial = ""
        cur = rn; running = true
        th = Thread {
            try { ip.run() } catch (e: StopEx) { } catch (e: InterruptedException) { }
            catch (e: ScriptEx) { msg = fmtErr(e) } catch (e: Throwable) { msg = "Runtime error: ${e.message}" }
            finally { if (cur === rn) { running = false; rn.stop = true } }
        }.apply { isDaemon = true; start() }
        audio = Thread { try { audioLoop(rn) } catch (e: Throwable) { } }.apply { isDaemon = true; start() }
    }

    fun stop() {
        cur?.stop = true; th?.interrupt(); audio?.interrupt()
        try { th?.join(300); audio?.join(300) } catch (e: Exception) { }
        th = null; audio = null; cur = null; running = false
        dout.clear(); mode.clear(); tones.clear(); servos.clear()
    }

    private fun audioLoop(rn: Run) {
        val sr = 22050
        val nb = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val at = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(sr).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(maxOf(nb, 4096)).setTransferMode(AudioTrack.MODE_STREAM).build()
        at.play()
        val buf = ShortArray(441); var ph = 0.0
        try {
            while (!rn.stop) {
                val f = buzzFreq()
                if (f <= 0) { Thread.sleep(15); continue }
                val d = 2 * Math.PI * f / sr
                for (i in buf.indices) { buf[i] = (Math.sin(ph) * 8000).toInt().toShort(); ph += d; if (ph > 2 * Math.PI) ph -= 2 * Math.PI }
                at.write(buf, 0, buf.size)
            }
        } finally { try { at.stop() } catch (e: Exception) { }; at.release() }
    }
}
