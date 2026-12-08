package com.circuitlab

import java.util.Locale
import kotlin.math.*

class Tok(val t: String, val k: Char, val line: Int)
class ScriptEx(m: String, val line: Int) : Exception(m)
class StopEx : RuntimeException()
class BrkEx : RuntimeException(null, null, false, false)
class CntEx : RuntimeException(null, null, false, false)
class RetEx(val v: Any?) : RuntimeException(null, null, false, false)
class Run { @Volatile var stop = false }
class Var(@JvmField var v: Any?, val ty: String)
class Arr(val ty: String, val a: MutableList<Any?>)
class Obj(val type: String, val args: List<Any?>) { val st = HashMap<String, Any?>() }
class Scope(val up: Scope?) {
    val m = HashMap<String, Var>()
    fun find(n: String): Var? { var s: Scope? = this; while (s != null) { val v = s.m[n]; if (v != null) return v; s = s.up }; return null }
}
class N(val ev: (Scope) -> Any?, val set: ((Scope, Any?) -> Unit)? = null)
class Fn(val ps: List<Pair<String, String>>, val body: (Scope) -> Unit, val ret: String)
typealias S = (Scope) -> Unit

fun toL(v: Any?): Long = when (v) { is Long -> v; is Double -> if (v.isNaN()) 0L else v.toLong(); is String -> v.trim().toLongOrNull() ?: v.trim().toDoubleOrNull()?.toLong() ?: 0L; else -> 0L }
fun toD(v: Any?): Double = when (v) { is Double -> v; is Long -> v.toDouble(); is String -> v.trim().toDoubleOrNull() ?: 0.0; else -> 0.0 }
fun truthy(v: Any?): Boolean = when (v) { is Long -> v != 0L; is Double -> v != 0.0; is String -> v.isNotEmpty(); null -> false; else -> true }
fun bl(b: Boolean): Long = if (b) 1L else 0L
fun str(v: Any?): String = when (v) { is Double -> if (v.isNaN()) "nan" else String.format(Locale.US, "%.2f", v); is String -> v; null -> ""; else -> v.toString() }

fun arith(op: String, a: Any?, b: Any?): Any? {
    if (a is String && b is String && (op == "==" || op == "!=")) return bl((a == b) == (op == "=="))
    if (op == "+" && (a is String || b is String)) return str(a) + str(b)
    if (a is Double || b is Double) {
        val x = toD(a); val y = toD(b)
        return when (op) {
            "+" -> x + y; "-" -> x - y; "*" -> x * y; "/" -> x / y; "%" -> x % y
            "<" -> bl(x < y); ">" -> bl(x > y); "<=" -> bl(x <= y); ">=" -> bl(x >= y); "==" -> bl(x == y); "!=" -> bl(x != y)
            else -> arith(op, toL(x), toL(y))
        }
    }
    val x = toL(a); val y = toL(b)
    return when (op) {
        "+" -> x + y; "-" -> x - y; "*" -> x * y; "/" -> if (y == 0L) 0L else x / y; "%" -> if (y == 0L) 0L else x % y
        "<" -> bl(x < y); ">" -> bl(x > y); "<=" -> bl(x <= y); ">=" -> bl(x >= y); "==" -> bl(x == y); "!=" -> bl(x != y)
        "&" -> x and y; "|" -> x or y; "^" -> x xor y; "<<" -> x shl y.toInt(); ">>" -> x shr y.toInt()
        else -> 0L
    }
}

fun lex(src: String): List<Tok> {
    val out = ArrayList<Tok>(); var i = 0; var line = 1; val n = src.length
    val ops3 = listOf("<<=", ">>=")
    val ops2 = listOf("==", "!=", "<=", ">=", "&&", "||", "++", "--", "+=", "-=", "*=", "/=", "%=", "&=", "|=", "^=", "<<", ">>", "->", "::")
    while (i < n) {
        val c = src[i]
        when {
            c == '\n' -> { line++; i++ }
            c.isWhitespace() -> i++
            c == '/' && i + 1 < n && src[i + 1] == '/' -> { while (i < n && src[i] != '\n') i++ }
            c == '/' && i + 1 < n && src[i + 1] == '*' -> {
                i += 2
                while (i + 1 < n && !(src[i] == '*' && src[i + 1] == '/')) { if (src[i] == '\n') line++; i++ }
                i += 2
            }
            c == '#' -> {
                var j = i; while (j < n && src[j] != '\n') j++
                val ln = src.substring(i, j).trim(); i = j
                if (ln.startsWith("#define")) {
                    val p = ln.removePrefix("#define").trim().split(Regex("\\s+"), 2)
                    if (p.size == 2) {
                        out.add(Tok("auto", 'i', line)); out.add(Tok(p[0], 'i', line)); out.add(Tok("=", 'o', line))
                        for (t in lex(p[1])) if (t.k != 'e') out.add(Tok(t.t, t.k, line))
                        out.add(Tok(";", 'o', line))
                    }
                }
            }
            c.isDigit() || (c == '.' && i + 1 < n && src[i + 1].isDigit()) -> {
                var j = i
                if (c == '0' && i + 1 < n && (src[i + 1] in "xXbB")) { j += 2; while (j < n && src[j].isLetterOrDigit()) j++ }
                else {
                    while (j < n && (src[j].isDigit() || src[j] == '.')) j++
                    if (j < n && (src[j] == 'e' || src[j] == 'E')) { j++; if (j < n && (src[j] == '-' || src[j] == '+')) j++; while (j < n && src[j].isDigit()) j++ }
                    while (j < n && src[j] in "fFuUlL") j++
                }
                out.add(Tok(src.substring(i, j), 'n', line)); i = j
            }
            c.isLetter() || c == '_' -> {
                var j = i; while (j < n && (src[j].isLetterOrDigit() || src[j] == '_')) j++
                out.add(Tok(src.substring(i, j), 'i', line)); i = j
            }
            c == '"' || c == '\'' -> {
                var j = i + 1; val sb = StringBuilder()
                while (j < n && src[j] != c) {
                    if (src[j] == '\n') throw ScriptEx("Unterminated string", line)
                    if (src[j] == '\\' && j + 1 < n) { j++; sb.append(when (src[j]) { 'n' -> '\n'; 't' -> '\t'; 'r' -> '\r'; '0' -> '\u0000'; else -> src[j] }) } else sb.append(src[j])
                    j++
                }
                out.add(Tok(sb.toString(), if (c == '"') 's' else 'c', line)); i = j + 1
            }
            else -> {
                val s3 = if (i + 3 <= n) src.substring(i, i + 3) else ""
                val s2 = if (i + 2 <= n) src.substring(i, i + 2) else ""
                when {
                    s3 in ops3 -> { out.add(Tok(s3, 'o', line)); i += 3 }
                    s2 in ops2 -> { out.add(Tok(s2, 'o', line)); i += 2 }
                    else -> { out.add(Tok(c.toString(), 'o', line)); i++ }
                }
            }
        }
    }
    out.add(Tok("", 'e', line)); return out
}

class Interp(val sim: Sim, src: String, val rn: Run) {
    val toks = lex(src); var p = 0
    val fns = HashMap<String, Fn>(); val gscope = Scope(null); val ginit = ArrayList<S>()
    val t0 = System.currentTimeMillis(); var iters = 0L
    val rnd = java.util.Random()
    val numTypes = setOf("int", "long", "short", "byte", "char", "word", "unsigned", "signed", "uint8_t", "uint16_t", "uint32_t", "uint64_t", "int8_t", "int16_t", "int32_t", "int64_t", "size_t")
    val fltTypes = setOf("float", "double")
    val objTypes = setOf("Servo", "LiquidCrystal_I2C", "DHT", "Adafruit_NeoPixel", "Adafruit_SSD1306")
    val mods = setOf("const", "static", "volatile", "unsigned", "signed", "extern")
    val typeWords = numTypes + fltTypes + objTypes + mods + setOf("void", "bool", "boolean", "auto", "String")
    val consts: Map<String, Any?> = mapOf(
        "HIGH" to 1L, "LOW" to 0L, "INPUT" to 0L, "OUTPUT" to 1L, "INPUT_PULLUP" to 2L, "true" to 1L, "false" to 0L,
        "LED_BUILTIN" to 13L, "PI" to Math.PI, "DHT22" to 22L, "DHT11" to 11L, "NEO_GRB" to 0L, "NEO_KHZ800" to 0L,
        "BIN" to 2L, "HEX" to 16L, "DEC" to 10L, "OCT" to 8L, "WHITE" to 1L, "BLACK" to 0L, "SSD1306_WHITE" to 1L,
        "SSD1306_SWITCHCAPVCC" to 2L, "NULL" to 0L
    )
    val assignOps = setOf("=", "+=", "-=", "*=", "/=", "%=", "&=", "|=", "^=", "<<=", ">>=")
    val levels = listOf(listOf("||"), listOf("&&"), listOf("|"), listOf("^"), listOf("&"), listOf("==", "!="), listOf("<", ">", "<=", ">="), listOf("<<", ">>"), listOf("+", "-"), listOf("*", "/", "%"))

    init {
        gscope.m["Serial"] = Var(Obj("Serial", emptyList()), "obj")
        gscope.m["Wire"] = Var(Obj("Wire", emptyList()), "obj")
        parseProgram()
    }

    fun pk() = toks[p]
    fun nx() = toks[p++]
    fun err(m: String): Nothing = throw ScriptEx(m, pk().line)
    fun isOp(s: String) = pk().k == 'o' && pk().t == s
    fun acc(s: String): Boolean { if ((pk().k == 'o' || pk().k == 'i') && pk().t == s) { p++; return true }; return false }
    fun exp(s: String) { if (!acc(s)) err("expected '$s' before '${pk().t}'") }
    fun chk() { if (rn.stop) throw StopEx() }
    fun lp() { if ((++iters and 1023L) == 0L) { chk(); Thread.sleep(1) } }

    fun parseProgram() {
        while (pk().k != 'e') {
            if (acc(";")) continue
            val save = p
            if (pk().k == 'i' && pk().t in typeWords) {
                val ty = parseType()
                while (acc("*")) {}
                val nm = nx(); if (nm.k != 'i') err("name expected")
                if (isOp("(")) {
                    p++; val ps = params(); exp(")")
                    if (acc(";")) continue
                    fns[nm.t] = Fn(ps, block(), ty)
                } else { p = save; ginit.add(decl()) }
            } else err("unexpected '${pk().t}'")
        }
    }

    fun parseType(): String {
        var ty = ""
        while (pk().k == 'i' && pk().t in typeWords) { val w = nx().t; if (w !in mods && (ty == "" )) ty = w }
        return if (ty == "") "int" else ty
    }

    fun params(): List<Pair<String, String>> {
        val l = ArrayList<Pair<String, String>>()
        while (!isOp(")")) {
            if (pk().t == "void" && toks[p + 1].t == ")") { p++; break }
            val ty = parseType(); while (acc("*") || acc("&")) {}
            val nm = nx().t
            if (acc("[")) exp("]")
            l.add(ty to nm); if (!acc(",")) break
        }
        return l
    }

    fun isTypeStart(): Boolean = pk().k == 'i' && pk().t in typeWords && !(toks[p + 1].k == 'o' && toks[p + 1].t == "(")

    fun dflt(ty: String): Any? = if (ty == "String") "" else if (ty in fltTypes) 0.0 else 0L

    fun coerce(ty: String, v: Any?): Any? {
        if (v is Arr || v is Obj) return v
        return when {
            ty == "byte" || ty == "uint8_t" -> toL(v) and 0xFFL
            ty in numTypes -> toL(v)
            ty in fltTypes -> toD(v)
            ty == "bool" || ty == "boolean" -> if (truthy(v)) 1L else 0L
            ty == "String" -> str(v)
            else -> v
        }
    }

    fun args(): List<N> {
        val l = ArrayList<N>()
        while (!isOp(")")) { l.add(expr()); if (!acc(",")) break }
        exp(")"); return l
    }

    fun decl(): S {
        val ty = parseType(); val items = ArrayList<S>()
        do {
            while (acc("*")) {}
            acc("&")
            val nm = nx().t
            var isArr = false; var size: N? = null
            if (acc("[")) { isArr = true; if (!isOp("]")) size = expr(); exp("]") }
            var init: N? = null; var list: List<N>? = null; var ctor: List<N>? = null
            if (acc("=")) {
                if (isOp("{")) { p++; val l = ArrayList<N>(); while (!isOp("}")) { l.add(expr()); if (!acc(",")) break }; exp("}"); list = l }
                else init = expr()
            } else if (isOp("(") && ty in objTypes) { p++; ctor = args() }
            val isArr2 = isArr; val size2 = size; val init2 = init; val list2 = list; val ctor2 = ctor
            items.add({ s: Scope ->
                if (ty in objTypes) {
                    s.m[nm] = Var(Obj(ty, ctor2?.map { it.ev(s) } ?: emptyList()), "obj")
                } else if (isArr2) {
                    val n = size2?.let { toL(it.ev(s)).toInt() }
                    val vals: MutableList<Any?> = list2?.map { coerce(ty, it.ev(s)) }?.toMutableList() ?: ArrayList()
                    while (n != null && vals.size < n) vals.add(coerce(ty, dflt(ty)))
                    s.m[nm] = Var(Arr(ty, vals), "arr")
                } else {
                    s.m[nm] = Var(if (init2 == null) dflt(ty) else coerce(ty, init2.ev(s)), ty)
                }
            })
        } while (acc(","))
        exp(";")
        return { s: Scope -> for (x in items) x(s) }
    }

    fun block(): S {
        exp("{"); val l = ArrayList<S>()
        while (!isOp("}")) { if (pk().k == 'e') err("missing '}' at end of file"); l.add(stmt()) }
        p++
        return { s: Scope -> val sc = Scope(s); for (x in l) x(sc) }
    }

    fun stmt(): S {
        val t = pk()
        if (t.k == 'o') { if (t.t == "{") return block(); if (t.t == ";") { p++; return { _: Scope -> } } }
        if (t.k == 'i') when (t.t) {
            "if" -> {
                p++; exp("("); val c = expr(); exp(")"); val a = stmt(); val b = if (acc("else")) stmt() else null
                return { s: Scope -> if (truthy(c.ev(s))) a(Scope(s)) else if (b != null) b(Scope(s)) }
            }
            "while" -> {
                p++; exp("("); val c = expr(); exp(")"); val b = stmt()
                return { s: Scope -> while (truthy(c.ev(s))) { lp(); try { b(Scope(s)) } catch (e: BrkEx) { break } catch (e: CntEx) { } } }
            }
            "do" -> {
                p++; val b = stmt(); exp("while"); exp("("); val c = expr(); exp(")"); exp(";")
                return { s: Scope -> do { lp(); try { b(Scope(s)) } catch (e: BrkEx) { break } catch (e: CntEx) { } } while (truthy(c.ev(s))) }
            }
            "for" -> {
                p++; exp("(")
                var init: S? = null
                if (isTypeStart()) init = decl() else { if (!isOp(";")) { val e = expr(); init = { s: Scope -> e.ev(s) } }; exp(";") }
                val c = if (isOp(";")) null else expr(); exp(";")
                val inc = if (isOp(")")) null else expr(); exp(")")
                val body = stmt(); val init2 = init
                return { s: Scope ->
                    val sc = Scope(s); if (init2 != null) init2(sc)
                    while (c == null || truthy(c.ev(sc))) {
                        lp()
                        try { body(Scope(sc)) } catch (e: BrkEx) { break } catch (e: CntEx) { }
                        if (inc != null) inc.ev(sc)
                    }
                }
            }
            "switch" -> {
                p++; exp("("); val e = expr(); exp(")"); exp("{")
                val labels = ArrayList<N?>(); val bodies = ArrayList<ArrayList<S>>()
                while (!isOp("}")) {
                    if (acc("case")) { labels.add(expr()); exp(":"); bodies.add(ArrayList()) }
                    else if (acc("default")) { exp(":"); labels.add(null); bodies.add(ArrayList()) }
                    else { if (bodies.isEmpty()) err("'case' expected"); bodies.last().add(stmt()) }
                }
                p++
                return { s: Scope ->
                    val v = e.ev(s)
                    var idx = labels.indexOfFirst { it != null && toL(arith("==", it.ev(s), v)) == 1L }
                    if (idx < 0) idx = labels.indexOfFirst { it == null }
                    if (idx >= 0) { val sc = Scope(s); try { for (i in idx until bodies.size) for (x in bodies[i]) x(sc) } catch (e2: BrkEx) { } }
                }
            }
            "break" -> { p++; exp(";"); return { _: Scope -> throw BrkEx() } }
            "continue" -> { p++; exp(";"); return { _: Scope -> throw CntEx() } }
            "return" -> { p++; val e = if (isOp(";")) null else expr(); exp(";"); return { s: Scope -> throw RetEx(if (e != null) e.ev(s) else null) } }
        }
        if (isTypeStart()) return decl()
        val e = expr(); exp(";")
        return { s: Scope -> e.ev(s) }
    }

    fun expr(): N = assign()

    fun assign(): N {
        val l = ternary(); val t = pk()
        if (t.k == 'o' && t.t in assignOps) {
            p++; val r = assign(); val st = l.set ?: err("left side is not assignable"); val op = t.t.dropLast(1)
            return N({ s -> val v = if (op == "") r.ev(s) else arith(op, l.ev(s), r.ev(s)); st(s, v); v })
        }
        return l
    }

    fun ternary(): N {
        val c = bin(0)
        if (acc("?")) { val a = assign(); exp(":"); val b = assign(); return N({ s -> if (truthy(c.ev(s))) a.ev(s) else b.ev(s) }) }
        return c
    }

    fun bin(level: Int): N {
        if (level == levels.size) return unary()
        var l = bin(level + 1)
        while (pk().k == 'o' && pk().t in levels[level]) {
            val op = nx().t; val r = bin(level + 1); val a = l
            l = when (op) {
                "&&" -> N({ s -> bl(truthy(a.ev(s)) && truthy(r.ev(s))) })
                "||" -> N({ s -> bl(truthy(a.ev(s)) || truthy(r.ev(s))) })
                else -> N({ s -> arith(op, a.ev(s), r.ev(s)) })
            }
        }
        return l
    }

    fun unary(): N {
        val t = pk()
        if (t.k == 'o') {
            when (t.t) {
                "!" -> { p++; val x = unary(); return N({ s -> bl(!truthy(x.ev(s))) }) }
                "-" -> { p++; val x = unary(); return N({ s -> val v = x.ev(s); if (v is Double) -v else -toL(v) }) }
                "+" -> { p++; return unary() }
                "~" -> { p++; val x = unary(); return N({ s -> toL(x.ev(s)).inv() }) }
                "&", "*" -> { p++; return unary() }
                "++", "--" -> {
                    p++; val x = unary(); val st = x.set ?: err("lvalue required"); val d = if (t.t == "++") 1L else -1L
                    return N({ s -> val v = arith("+", x.ev(s), d); st(s, v); v })
                }
                "(" -> {
                    val a = toks[p + 1]
                    if (a.k == 'i' && a.t in typeWords && toks[p + 2].t == ")") {
                        p += 3; val x = unary(); val ty = a.t
                        return N({ s -> coerce(ty, x.ev(s)) })
                    }
                }
            }
        }
        return postfix()
    }

    fun postfix(): N {
        var n = primary()
        while (true) {
            val t = pk(); if (t.k != 'o') break
            if (t.t == "[") {
                p++; val i = expr(); exp("]"); val b = n
                n = N({ s ->
                    val a = b.ev(s); val ix = toL(i.ev(s)).toInt()
                    when (a) { is Arr -> a.a.getOrNull(ix) ?: 0L; is String -> (a.getOrNull(ix)?.code?.toLong()) ?: 0L; else -> 0L }
                }, { s, v ->
                    val a = b.ev(s)
                    if (a is Arr) { val ix = toL(i.ev(s)).toInt(); if (ix in a.a.indices) a.a[ix] = coerce(a.ty, v) }
                })
            } else if (t.t == ".") {
                p++; val m = nx().t; exp("("); val a = args(); val b = n; val ln = t.line
                n = N({ s -> callMethod(b.ev(s), m, a.map { it.ev(s) }, ln) })
            } else if (t.t == "++" || t.t == "--") {
                p++; val x = n; val st = x.set ?: err("lvalue required"); val d = if (t.t == "++") 1L else -1L
                n = N({ s -> val old = x.ev(s); st(s, arith("+", old, d)); old })
            } else break
        }
        return n
    }

    fun num(s0: String): Any {
        if (s0.startsWith("0x") || s0.startsWith("0X")) return s0.substring(2).trimEnd('u', 'U', 'l', 'L').toLong(16)
        if (s0.startsWith("0b") || s0.startsWith("0B")) return s0.substring(2).toLong(2)
        val isF = s0.contains('.') || s0.contains('e') || s0.contains('E') || s0.endsWith("f") || s0.endsWith("F")
        val s = s0.trimEnd('f', 'F', 'u', 'U', 'l', 'L')
        return if (isF) s.toDouble() else s.toLong()
    }

    fun primary(): N {
        val t = nx()
        when (t.k) {
            'n' -> { val v = num(t.t); return N({ _ -> v }) }
            's' -> return N({ _ -> t.t })
            'c' -> { val v = (t.t.firstOrNull()?.code ?: 0).toLong(); return N({ _ -> v }) }
            'i' -> {
                val nm = t.t; val ln = t.line
                if (isOp("(")) { p++; val a = args(); return N({ s -> callFn(nm, a.map { it.ev(s) }, ln) }) }
                return N({ s -> lookup(nm, s, ln) }, { s, v -> val x = s.find(nm) ?: throw ScriptEx("'$nm' was not declared in this scope", ln); x.v = coerce(x.ty, v) })
            }
            'o' -> if (t.t == "(") { val e = expr(); exp(")"); return e }
        }
        p--; err("unexpected '${t.t}'")
    }

    fun lookup(nm: String, s: Scope, line: Int): Any? {
        val v = s.find(nm); if (v != null) return v.v
        val c = consts[nm]; if (c != null) return c
        if (nm.length > 1 && nm[0] == 'A' && nm.substring(1).all { it.isDigit() }) return sim.base().toLong() + nm.substring(1).toLong()
        throw ScriptEx("'$nm' was not declared in this scope", line)
    }

    fun callFn(nm: String, a: List<Any?>, line: Int): Any? {
        val f = fns[nm]
        if (f != null) {
            val sc = Scope(gscope)
            f.ps.forEachIndexed { i, pr -> sc.m[pr.second] = Var(coerce(pr.first, a.getOrNull(i) ?: 0L), pr.first) }
            try { f.body(sc) } catch (e: RetEx) { return coerce(f.ret, e.v) }
            return null
        }
        return builtin(nm, a, line)
    }

    fun delayMs(ms: Long) {
        val end = System.nanoTime() + ms * 1_000_000L
        while (true) { chk(); val left = (end - System.nanoTime()) / 1_000_000L; if (left <= 0) break; Thread.sleep(minOf(left, 10L)) }
    }

    fun builtin(nm: String, a: List<Any?>, line: Int): Any? {
        fun L(i: Int): Long = toL(a.getOrNull(i))
        fun D(i: Int): Double = toD(a.getOrNull(i))
        return when (nm) {
            "pinMode" -> { sim.pinMode(L(0).toInt(), L(1).toInt()); null }
            "digitalWrite" -> { sim.dWrite(L(0).toInt(), if (L(1) != 0L) 255 else 0); null }
            "analogWrite" -> { sim.dWrite(L(0).toInt(), L(1).toInt().coerceIn(0, 255)); null }
            "digitalRead" -> sim.dRead(L(0).toInt()).toLong()
            "analogRead" -> sim.aRead(L(0).toInt()).toLong()
            "delay" -> { delayMs(L(0)); null }
            "delayMicroseconds" -> { if (L(0) >= 1000) delayMs(L(0) / 1000); null }
            "millis" -> System.currentTimeMillis() - t0
            "micros" -> (System.currentTimeMillis() - t0) * 1000
            "map" -> { val x = L(0); val a1 = L(1); val b1 = L(2); val c = L(3); val d = L(4); if (b1 == a1) c else (x - a1) * (d - c) / (b1 - a1) + c }
            "constrain" -> { val x = a[0]; val lo = a[1]; val hi = a[2]; if (x is Long && lo is Long && hi is Long) x.coerceIn(lo, hi) else D(0).coerceIn(D(1), max(D(1), D(2))) }
            "abs" -> if (a[0] is Double) abs(D(0)) else abs(L(0))
            "min" -> if (a[0] is Double || a[1] is Double) min(D(0), D(1)) else min(L(0), L(1))
            "max" -> if (a[0] is Double || a[1] is Double) max(D(0), D(1)) else max(L(0), L(1))
            "pow" -> D(0).pow(D(1)); "sqrt" -> sqrt(D(0)); "sin" -> sin(D(0)); "cos" -> cos(D(0)); "tan" -> tan(D(0))
            "sq" -> if (a[0] is Double) D(0) * D(0) else L(0) * L(0)
            "round" -> D(0).roundToLong(); "floor" -> floor(D(0)).toLong(); "ceil" -> ceil(D(0)).toLong()
            "isnan" -> bl(D(0).isNaN())
            "random" -> if (a.size == 1) { val m = L(0); if (m <= 0) 0L else (rnd.nextDouble() * m).toLong() } else { val lo = L(0); val hi = L(1); if (hi <= lo) lo else lo + (rnd.nextDouble() * (hi - lo)).toLong() }
            "tone" -> { sim.tone(L(0).toInt(), L(1).toInt(), if (a.size > 2) L(2) else 0L); null }
            "noTone" -> { sim.noTone(L(0).toInt()); null }
            "pulseIn" -> sim.pulseIn(L(0).toInt())
            "String" -> str(a.getOrNull(0)); "int" -> L(0); "float" -> D(0); "F" -> a.getOrNull(0)
            "randomSeed", "attachInterrupt", "digitalPinToInterrupt", "analogReference", "yield", "noInterrupts", "interrupts" -> null
            else -> throw ScriptEx("'$nm' was not declared in this scope", line)
        }
    }

    fun fmt(a: List<Any?>): String {
        if (a.isEmpty()) return ""
        val v = a[0]
        if (a.size > 1) {
            val f = toL(a[1])
            if (v is Long && (f == 2L || f == 8L || f == 16L)) return java.lang.Long.toString(v, f.toInt()).uppercase()
            if (v is Double) return String.format(Locale.US, "%." + f.toInt().coerceIn(0, 10) + "f", v)
        }
        return str(v)
    }

    fun callMethod(o: Any?, m: String, a: List<Any?>, line: Int): Any? {
        fun L(i: Int) = toL(a.getOrNull(i)).toInt()
        if (o is String) return when (m) {
            "length" -> o.length.toLong(); "toInt" -> toL(o); "toFloat" -> toD(o)
            "substring" -> o.substring(L(0).coerceIn(0, o.length), if (a.size > 1) L(1).coerceIn(0, o.length) else o.length)
            "indexOf" -> o.indexOf(str(a.getOrNull(0))).toLong(); "charAt" -> (o.getOrNull(L(0))?.code ?: 0).toLong()
            "equals" -> bl(o == str(a.getOrNull(0))); "toUpperCase" -> o.uppercase(); "toLowerCase" -> o.lowercase(); "trim" -> o.trim()
            else -> null
        }
        if (o !is Obj) throw ScriptEx("invalid method call '$m'", line)
        return when (o.type) {
            "Serial" -> when (m) {
                "print" -> { sim.out(fmt(a)); null }
                "println" -> { sim.out(fmt(a) + "\n"); null }
                "write" -> { sim.out(if (a.getOrNull(0) is Long) L(0).toChar().toString() else str(a.getOrNull(0))); null }
                "available" -> sim.serialAvail().toLong(); "read" -> sim.serialRead().toLong()
                "readString", "readStringUntil" -> sim.serialLine()
                "parseInt" -> toL(sim.serialLine()); "parseFloat" -> toD(sim.serialLine())
                else -> null
            }
            "Servo" -> when (m) {
                "attach" -> { o.st["p"] = toL(a.getOrNull(0)); null }
                "write" -> { sim.servos[toL(o.st["p"]).toInt()] = L(0).coerceIn(0, 180); null }
                "writeMicroseconds" -> { sim.servos[toL(o.st["p"]).toInt()] = ((L(0) - 544) * 180 / 1856).coerceIn(0, 180); null }
                "read" -> (sim.servos[toL(o.st["p"]).toInt()] ?: 0).toLong()
                else -> null
            }
            "LiquidCrystal_I2C" -> when (m) {
                "clear" -> { sim.lcdClear(); null }
                "setCursor" -> { sim.lcdCur(L(0), L(1)); null }
                "print", "write" -> { sim.lcdPrint(fmt(a)); null }
                "println" -> { sim.lcdPrint(fmt(a)); null }
                else -> null
            }
            "DHT" -> when (m) {
                "readTemperature" -> { val t = sim.dht(toL(o.args.getOrNull(0)).toInt(), false); if (a.getOrNull(0).let { it != null && truthy(it) }) t * 1.8 + 32 else t }
                "readHumidity" -> sim.dht(toL(o.args.getOrNull(0)).toInt(), true)
                else -> null
            }
            "Adafruit_NeoPixel" -> when (m) {
                "show" -> { sim.pixShow(); null }
                "setPixelColor" -> { val i = L(0); val c = if (a.size >= 4) ((L(1) shl 16) or (L(2) shl 8) or L(3)) else L(1); if (i in sim.pix.indices) sim.pix[i] = c; null }
                "fill" -> { java.util.Arrays.fill(sim.pix, L(0)); null }
                "clear" -> { java.util.Arrays.fill(sim.pix, 0); null }
                "Color" -> (((L(0) and 255) shl 16) or ((L(1) and 255) shl 8) or (L(2) and 255)).toLong()
                "numPixels" -> toL(o.args.getOrNull(0))
                else -> null
            }
            "Adafruit_SSD1306" -> when (m) {
                "begin" -> 1L
                "clearDisplay" -> { sim.oBuf.clear(); null }
                "display" -> { sim.oShow(); null }
                "setTextSize" -> { o.st["sz"] = toL(a.getOrNull(0)); null }
                "setCursor" -> { o.st["x"] = toL(a.getOrNull(0)); o.st["y"] = toL(a.getOrNull(1)); null }
                "print", "println" -> {
                    val sz = (o.st["sz"] as? Long ?: 1L).toInt(); val x = toL(o.st["x"]).toInt(); val y = toL(o.st["y"]).toInt(); val s = fmt(a)
                    sim.oBuf.add(OSh(0, x, y, sz, 0, s))
                    if (m == "println") { o.st["x"] = 0L; o.st["y"] = (y + 8 * sz).toLong() } else o.st["x"] = (x + s.length * 6 * sz).toLong()
                    null
                }
                "drawPixel" -> { sim.oBuf.add(OSh(3, L(0), L(1), 0, 0, "")); null }
                "drawRect" -> { sim.oBuf.add(OSh(1, L(0), L(1), L(2), L(3), "")); null }
                "fillRect" -> { sim.oBuf.add(OSh(2, L(0), L(1), L(2), L(3), "")); null }
                "drawLine" -> { sim.oBuf.add(OSh(4, L(0), L(1), L(2), L(3), "")); null }
                "drawCircle" -> { sim.oBuf.add(OSh(5, L(0), L(1), L(2), 0, "")); null }
                "fillCircle" -> { sim.oBuf.add(OSh(6, L(0), L(1), L(2), 0, "")); null }
                else -> null
            }
            else -> null
        }
    }

    fun run() {
        for (g in ginit) g(gscope)
        callFn("setup", emptyList(), 0)
        while (true) { chk(); callFn("loop", emptyList(), 0); Thread.sleep(1) }
    }
}
