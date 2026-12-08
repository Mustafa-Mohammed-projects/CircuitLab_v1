package com.circuitlab

import android.graphics.Paint
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    val ctx = LocalContext.current
    val circuit = remember { Circuit().also { presets[0].build(it) } }
    val sim = remember { Sim() }
    var code by remember { mutableStateOf(presets[0].code) }
    var pname by remember { mutableStateOf(presets[0].en) }
    var tab by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    var dlg by remember { mutableIntStateOf(0) }
    remember(circuit.ver) { sim.rebuild(circuit); 0 }
    LaunchedEffect(sim.running) { while (sim.running) { sim.tick++; delay(33) } }
    DisposableEffect(Unit) { onDispose { sim.stop() } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("Circuit Lab", "مختبر الدوائر"), maxLines = 1) },
                actions = {
                    FilledTonalButton(onClick = { if (sim.running) sim.stop() else { sim.rebuild(circuit); sim.start(code) } }) {
                        Icon(if (sim.running) Icons.Default.Stop else Icons.Default.PlayArrow, null)
                        Spacer(Modifier.width(4.dp)); Text(if (sim.running) t("Stop", "إيقاف") else t("Run", "تشغيل"))
                    }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, null) }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text(t("Projects", "المشاريع")) }, leadingIcon = { Icon(Icons.Default.FolderOpen, null) }, onClick = { menu = false; dlg = 1 })
                            DropdownMenuItem(text = { Text(t("Export PDF", "تصدير PDF")) }, leadingIcon = { Icon(Icons.Default.PictureAsPdf, null) }, onClick = { menu = false; dlg = 2 })
                            DropdownMenuItem(text = { Text(if (AppState.lang == "ar") "English" else "العربية") }, leadingIcon = { Icon(Icons.Default.Language, null) }, onClick = { menu = false; AppState.lang = if (AppState.lang == "ar") "en" else "ar" })
                            DropdownMenuItem(text = { Text(if (AppState.dark) t("Blueprint (light) theme", "الثيم النهاري") else t("PCB (dark) theme", "الثيم الداكن")) }, leadingIcon = { Icon(Icons.Default.Brightness6, null) }, onClick = { menu = false; AppState.dark = !AppState.dark })
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Default.Memory, null) }, label = { Text(t("Circuit", "الدائرة")) })
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Default.Code, null) }, label = { Text(t("Code", "الكود")) })
                NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Default.Terminal, null) }, label = { Text(t("Serial", "المراقب")) })
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            val m = sim.msg
            if (m != null) Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth().clickable { sim.msg = null }) {
                Text(m, Modifier.padding(8.dp), color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 12.sp)
            }
            Box(Modifier.weight(1f)) {
                when (tab) {
                    0 -> CircuitScreen(circuit, sim)
                    1 -> CodeScreen(code, { code = it }, sim)
                    else -> SerialScreen(sim)
                }
            }
        }
    }
    if (dlg == 1) ProjectsDialog(circuit, pname, code, onLoad = { n, c -> sim.stop(); pname = n; code = c }, onClose = { dlg = 0 })
    if (dlg == 2) AlertDialog(
        onDismissRequest = { dlg = 0 },
        title = { Text(t("Export PDF schematic", "تصدير المخطط PDF")) },
        text = { Text(t("Page 1: schematic, connections and BOM. Page 2: numbered code.", "الصفحة 1: المخطط وجدول التوصيلات وقائمة المكونات. الصفحة 2: الكود مرقماً.")) },
        confirmButton = {
            Row {
                TextButton(onClick = { dlg = 0; try { val f = Pdf.build(ctx, circuit, code, pname); val r = Pdf.saveToDevice(ctx, f); Toast.makeText(ctx, r ?: t("Save failed", "فشل الحفظ"), Toast.LENGTH_LONG).show() } catch (e: Exception) { Toast.makeText(ctx, e.message, Toast.LENGTH_LONG).show() } }) { Text(t("Save", "حفظ")) }
                TextButton(onClick = { dlg = 0; try { Pdf.share(ctx, Pdf.build(ctx, circuit, code, pname)) } catch (e: Exception) { Toast.makeText(ctx, e.message, Toast.LENGTH_LONG).show() } }) { Text(t("Share", "مشاركة")) }
            }
        },
        dismissButton = { TextButton(onClick = { dlg = 0 }) { Text(t("Cancel", "إلغاء")) } }
    )
}

@Composable
fun ProjectsDialog(circuit: Circuit, curName: String, code: String, onLoad: (String, String) -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var saved by remember { mutableStateOf(Store.list(ctx)) }
    var name by remember { mutableStateOf(curName) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(t("Projects", "المشاريع")) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                item { Text(t("Ready examples", "مشاريع جاهزة"), color = MaterialTheme.colorScheme.primary) }
                items(presets) { p -> TextButton(onClick = { circuit.clear(); p.build(circuit); onLoad(p.en, p.code); onClose() }) { Text(t(p.en, p.ar)) } }
                item { Spacer(Modifier.height(8.dp)); Text(t("My projects", "مشاريعي"), color = MaterialTheme.colorScheme.primary) }
                items(saved) { o ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { circuit.load(o); onLoad(o.getString("name"), o.getString("code")); onClose() }, modifier = Modifier.weight(1f)) { Text(o.getString("name")) }
                        IconButton(onClick = { Store.delete(ctx, o.getString("name")); saved = Store.list(ctx) }) { Icon(Icons.Default.Delete, null) }
                    }
                }
                item { Column {
                    OutlinedTextField(name, { name = it }, label = { Text(t("Project name", "اسم المشروع")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(onClick = { if (name.isNotBlank()) { Store.save(ctx, circuit.toJson(name.trim(), code)); saved = Store.list(ctx); Toast.makeText(ctx, t("Saved", "تم الحفظ"), Toast.LENGTH_SHORT).show() } }, Modifier.fillMaxWidth()) { Icon(Icons.Default.Save, null); Spacer(Modifier.width(6.dp)); Text(t("Save current project", "حفظ المشروع الحالي")) }
                } }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(t("Close", "إغلاق")) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CircuitScreen(circuit: Circuit, sim: Sim) {
    val dens = LocalDensity.current.density
    var scale by remember { mutableFloatStateOf(dens * 0.85f) }
    var off by remember { mutableStateOf(Offset(12f * dens, 40f * dens)) }
    var mode by remember { mutableIntStateOf(0) }
    var grid by remember { mutableStateOf(true) }
    var wc by remember { mutableIntStateOf(0) }
    var pending by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var sel by remember { mutableIntStateOf(-1) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var lib by remember { mutableStateOf(false) }
    val pal = if (AppState.dark) DarkPal else LightPal
    val ar = AppState.lang == "ar"
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val inf = rememberInfiniteTransition(label = "p")
    val phase by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(800, easing = LinearEasing)), label = "ph")

    fun pinAt(w: Offset, r: Float): Pair<Comp, Int>? {
        for (c in circuit.comps.asReversed()) for ((i, pn) in c.def.pins.withIndex()) if (hypot(w.x - (c.x + pn.x), w.y - (c.y + pn.y)) < r) return c to i
        return null
    }
    fun compAt(w: Offset): Comp? = circuit.comps.lastOrNull { w.x in it.x..(it.x + it.def.w) && w.y in it.y..(it.y + it.def.h) }
    fun segDist(p: Offset, a: Offset, b: Offset): Float {
        val dx = b.x - a.x; val dy = b.y - a.y; val l2 = dx * dx + dy * dy
        val t = if (l2 == 0f) 0f else (((p.x - a.x) * dx + (p.y - a.y) * dy) / l2).coerceIn(0f, 1f)
        return hypot(p.x - (a.x + t * dx), p.y - (a.y + t * dy))
    }
    fun wireAt(p: Offset): Wire? {
        for (w in circuit.wires) {
            val a = circuit.pinPos(w.a, w.ap) ?: continue; val b = circuit.pinPos(w.b, w.bp) ?: continue; val my = (a.y + b.y) / 2
            val pts = listOf(a, Offset(a.x, my), Offset(b.x, my), b)
            for (i in 0 until 3) if (segDist(p, pts[i], pts[i + 1]) < 10f / (scale / dens) ) return w
        }
        return null
    }
    fun tap(w: Offset) {
        when (mode) {
            1 -> {
                val h = pinAt(w, 24f * dens / scale)
                if (h != null) {
                    val pd = pending
                    if (pd == null) pending = h.first.id to h.second
                    else { if (pd.first != h.first.id || pd.second != h.second) circuit.addWire(pd.first, pd.second, h.first.id, h.second, WireColors[wc]); pending = null }
                } else pending = null
            }
            2 -> { val wr = wireAt(w); if (wr != null) circuit.removeWire(wr) else compAt(w)?.let { circuit.remove(it); if (sel == it.id) sel = -1 } }
            else -> sel = compAt(w)?.id ?: -1
        }
    }
    fun fit() {
        val cs = circuit.comps.toList(); if (cs.isEmpty() || size.width == 0) return
        val minX = cs.minOf { it.x } - 20f; val minY = cs.minOf { it.y } - 30f; val maxX = cs.maxOf { it.x + it.def.w } + 20f; val maxY = cs.maxOf { it.y + it.def.h } + 20f
        val s = min(size.width / (maxX - minX), size.height / (maxY - minY)).coerceIn(0.3f * dens, 3f * dens)
        scale = s; off = Offset(-minX * s + (size.width - (maxX - minX) * s) / 2, -minY * s + (size.height - (maxY - minY) * s) / 2)
    }

    Box(Modifier.fillMaxSize().onSizeChanged { size = it }) {
        Canvas(Modifier.fillMaxSize().pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val sw = Offset((down.position.x - off.x) / scale, (down.position.y - off.y) / scale)
                var drag: Comp? = if (mode == 0) compAt(sw) else null
                var rx = drag?.x ?: 0f; var ry = drag?.y ?: 0f; var moved = 0f
                do {
                    val ev = awaitPointerEvent(); val ch = ev.changes
                    if (ch.size > 1) {
                        val z = ev.calculateZoom(); val pan = ev.calculatePan(); val cen = ev.calculateCentroid()
                        val ns = (scale * z).coerceIn(0.25f * dens, 4f * dens)
                        off = cen - (cen - off) * (ns / scale) + pan; scale = ns; moved += 100f; drag = null; ch.forEach { it.consume() }
                    } else {
                        val c0 = ch[0]; val d = c0.positionChange(); moved += d.getDistance()
                        if (moved > 12f && d != Offset.Zero) {
                            val dc = drag
                            if (dc != null) { rx += d.x / scale; ry += d.y / scale; dc.x = if (grid) (rx / 10f).roundToInt() * 10f else rx; dc.y = if (grid) (ry / 10f).roundToInt() * 10f else ry }
                            else off += d
                        }
                        if (moved > 12f) c0.consume()
                    }
                } while (ev.changes.any { it.pressed })
                if (moved <= 12f) tap(sw)
            }
        }) {
            val tick = sim.tick; val ver = circuit.ver
            drawRect(pal.bg)
            withTransform({ translate(off.x, off.y); scale(scale, scale, Offset.Zero) }) {
                if (grid && scale > 0.5f * dens) {
                    val x0 = (-off.x / scale / 20f).toInt() * 20f - 20f; val y0 = (-off.y / scale / 20f).toInt() * 20f - 20f
                    val x1 = x0 + size.width / scale + 40f; val y1 = y0 + size.height / scale + 40f
                    var x = x0; while (x < x1) { drawLine(pal.grid, Offset(x, y0), Offset(x, y1), 1f / scale * dens * 0.6f); x += 20f }
                    var y = y0; while (y < y1) { drawLine(pal.grid, Offset(x0, y), Offset(x1, y), 1f / scale * dens * 0.6f); y += 20f }
                }
                for (w in circuit.wires) drawWire(w, circuit, sim, phase)
                for (c in circuit.comps) drawComp(c, sim, pal, paint, phase, c.id == sel, if (pending?.first == c.id) pending!!.second else -1, ar)
            }
        }
        // toolbar
        LazyRow(Modifier.align(Alignment.TopStart).fillMaxWidth().padding(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            item { FilterChip(mode == 0, { mode = 0; pending = null }, { Text(t("Move", "تحريك")) }, leadingIcon = { Icon(Icons.Default.OpenWith, null, Modifier.size(16.dp)) }) }
            item { FilterChip(mode == 1, { mode = 1; pending = null }, { Text(t("Wire", "توصيل")) }, leadingIcon = { Icon(Icons.Default.Cable, null, Modifier.size(16.dp)) }) }
            item { FilterChip(mode == 2, { mode = 2; pending = null }, { Text(t("Delete", "حذف")) }, leadingIcon = { Icon(Icons.Default.Delete, null, Modifier.size(16.dp)) }) }
            item { FilterChip(grid, { grid = !grid }, { Text(t("Grid", "شبكة")) }, leadingIcon = { Icon(Icons.Default.GridOn, null, Modifier.size(16.dp)) }) }
            item { AssistChip(onClick = { fit() }, label = { Text(t("Fit", "ملاءمة")) }, leadingIcon = { Icon(Icons.Default.CenterFocusStrong, null, Modifier.size(16.dp)) }) }
            if (mode == 1) items(WireColors.size) { i ->
                Box(Modifier.size(if (wc == i) 30.dp else 22.dp).clip(CircleShape).background(Color(WireColors[i])).border(2.dp, if (wc == i) MaterialTheme.colorScheme.primary else Color.Gray, CircleShape).clickable { wc = i })
            }
        }
        if (mode == 1) Text(if (pending == null) t("Tap a pin to start a wire", "اضغط على دبوس لبدء السلك") else t("Tap the destination pin", "اضغط على دبوس الوجهة"),
            Modifier.align(Alignment.TopCenter).padding(top = 56.dp).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f), RoundedCornerShape(8.dp)).padding(6.dp), fontSize = 11.sp)
        FloatingActionButton(onClick = { lib = true }, Modifier.align(if (sel < 0) Alignment.BottomEnd else Alignment.TopEnd).padding(16.dp).then(if (sel >= 0) Modifier.padding(top = 48.dp) else Modifier)) { Icon(Icons.Default.Add, null) }
        val sc = circuit.comp(sel)
        if (sc != null) ControlPanel(sc, sim, Modifier.align(Alignment.BottomCenter).padding(8.dp), onDelete = { circuit.remove(sc); sel = -1 }, onClose = { sel = -1 })
    }
    if (lib) ModalBottomSheet(onDismissRequest = { lib = false }) {
        var q by remember { mutableStateOf("") }; var cat by remember { mutableStateOf("all") }
        Column(Modifier.padding(horizontal = 12.dp)) {
            OutlinedTextField(q, { q = it }, singleLine = true, label = { Text(t("Search components (${Defs.all.size})", "ابحث في المكونات (${Defs.all.size})")) }, leadingIcon = { Icon(Icons.Default.Search, null) }, modifier = Modifier.fillMaxWidth())
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                val cats = listOf("all" to t("All", "الكل"), "board" to t("Boards", "اللوحات"), "out" to t("Outputs & displays", "المخرجات والشاشات"), "sensor" to t("Sensors", "الحساسات"), "pas" to t("Passive & power", "سلبية وطاقة"), "in" to t("Input, motors, extras", "إدخال ومحركات وإضافات"))
                items(cats) { (k, l) -> FilterChip(cat == k, { cat = k }, { Text(l) }) }
            }
            LazyColumn(Modifier.heightIn(max = 460.dp)) {
                items(Defs.all.filter { (cat == "all" || it.cat == cat) && (q.isBlank() || it.en.contains(q, true) || it.ar.contains(q)) }) { d ->
                    ListItem(headlineContent = { Text(d.name()) }, supportingContent = { Text("${d.pins.size} " + t("pins", "دبوس")) },
                        modifier = Modifier.clickable {
                            var x = (size.width / 2f - off.x) / scale - d.w / 2; var y = (size.height / 2f - off.y) / scale - d.h / 2
                            if (grid) { x = (x / 10).roundToInt() * 10f; y = (y / 10).roundToInt() * 10f }
                            val c = circuit.add(d, x, y); sel = c.id; lib = false
                        })
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun ControlPanel(c: Comp, sim: Sim, mod: Modifier, onDelete: () -> Unit, onClose: () -> Unit) {
    Card(mod.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))) {
        Column(Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(c.def.name(), Modifier.weight(1f), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, null) }
                IconButton(onClick = onClose) { Icon(Icons.Default.Close, null) }
            }
            val cl = ctls(c.def.id)
            if (cl.isEmpty()) Text(t("No interactive controls", "لا توجد عناصر تحكم تفاعلية"), fontSize = 12.sp)
            for (k in cl) {
                val label = t(k.en, k.ar)
                when (k.type) {
                    0 -> { Text("$label: ${c.v(k.key).roundToInt()}", fontSize = 12.sp); Slider(c.v(k.key), { c.p[k.key] = it }, valueRange = k.min..k.max) }
                    1 -> Row(verticalAlignment = Alignment.CenterVertically) { Text(label, Modifier.weight(1f)); Switch(c.v(k.key) > 0.5f, { c.p[k.key] = if (it) 1f else 0f }) }
                    else -> Box(Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(8.dp)).background(if (c.v(k.key) > 0.5f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        .pointerInput(Unit) { detectTapGestures(onPress = { c.p[k.key] = 1f; tryAwaitRelease(); c.p[k.key] = 0f }) }, contentAlignment = Alignment.Center) { Text(label) }
                }
            }
        }
    }
}

val KW = setOf("if", "else", "for", "while", "do", "switch", "case", "default", "break", "continue", "return", "const", "static", "volatile", "unsigned", "true", "false", "HIGH", "LOW", "INPUT", "OUTPUT", "INPUT_PULLUP", "LED_BUILTIN")
val TY = setOf("void", "int", "long", "float", "double", "bool", "boolean", "byte", "char", "short", "word", "String", "Servo", "LiquidCrystal_I2C", "DHT", "Adafruit_NeoPixel", "Adafruit_SSD1306", "uint8_t", "uint16_t", "uint32_t")
val FN = setOf("setup", "loop", "pinMode", "digitalWrite", "digitalRead", "analogWrite", "analogRead", "delay", "delayMicroseconds", "millis", "micros", "map", "constrain", "tone", "noTone", "pulseIn", "random", "abs", "min", "max", "pow", "sqrt", "Serial", "attach", "write", "begin", "print", "println")
val RX = Regex("""(//[^\n]*|/\*[\s\S]*?\*/)|("(?:\\.|[^"\\\n])*")|(\b0[xX][0-9a-fA-F]+\b|\b\d+\.?\d*\b)|(\b[A-Za-z_]\w*\b)|(#\w+)""")

fun highlight(s: String, dark: Boolean): AnnotatedString {
    val cmt = if (dark) Color(0xFF6A8F77) else Color(0xFF6B7F99); val str = if (dark) Color(0xFFF2C46D) else Color(0xFFB45309)
    val num = if (dark) Color(0xFF8AE6C1) else Color(0xFF0B7A4B); val kw = if (dark) Color(0xFFFF8A65) else Color(0xFFC62828)
    val ty = if (dark) Color(0xFF7FC8FF) else Color(0xFF1565C0); val fn = if (dark) Color(0xFFE6B34A) else Color(0xFF6A1B9A)
    return buildAnnotatedString {
        append(s)
        for (m in RX.findAll(s)) {
            val col = when {
                m.groups[1] != null -> cmt; m.groups[2] != null -> str; m.groups[3] != null -> num; m.groups[5] != null -> kw
                else -> when (m.value) { in KW -> kw; in TY -> ty; in FN -> fn; else -> null }
            }
            if (col != null) addStyle(SpanStyle(color = col), m.range.first, m.range.last + 1)
        }
    }
}

@Composable
fun CodeScreen(code: String, onChange: (String) -> Unit, sim: Sim) {
    var tf by remember { mutableStateOf(TextFieldValue(code)) }
    LaunchedEffect(code) { if (tf.text != code) tf = TextFieldValue(code) }
    var res by remember { mutableStateOf<String?>(null) }; var ok by remember { mutableStateOf(false) }
    val dark = AppState.dark
    val style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onBackground)
    val snippets = listOf("pinMode(13, OUTPUT);", "digitalWrite(13, HIGH);", "digitalRead(2)", "analogRead(A0)", "analogWrite(9, 128);", "delay(1000);", "Serial.println();", "if () {\n  \n}", "for (int i = 0; i < 10; i++) {\n  \n}", "tone(8, 1000);", "noTone(8);", "map(x, 0, 1023, 0, 180)", "{", "}", "(", ")", ";")
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { val r = sim.check(tf.text); ok = r == null; res = r ?: t("No errors found", "لا توجد أخطاء") }) { Icon(Icons.Default.Check, null); Spacer(Modifier.width(4.dp)); Text(t("Verify", "تحقق")) }
            Spacer(Modifier.width(8.dp)); val r = res
            if (r != null) Text(r, color = if (ok) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(horizontal = 6.dp)) {
            items(snippets) { s ->
                AssistChip(onClick = {
                    val a = tf.selection.min; val b = tf.selection.max
                    val nt = tf.text.substring(0, a) + s + tf.text.substring(b)
                    tf = TextFieldValue(nt, androidx.compose.ui.text.TextRange(a + s.length)); onChange(nt)
                }, label = { Text(s.replace("\n", " ").take(22), fontFamily = FontFamily.Monospace, fontSize = 11.sp) })
            }
        }
        val vs = rememberScrollState(); val hs = rememberScrollState()
        Row(Modifier.weight(1f).verticalScroll(vs).padding(top = 6.dp)) {
            Text((1..max(1, tf.text.lines().size)).joinToString("\n"), style = style.copy(color = Color.Gray), modifier = Modifier.width(36.dp).padding(end = 6.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
            BasicTextField(tf, { tf = it; onChange(it.text) }, textStyle = style, cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                visualTransformation = remember(dark) { VisualTransformation { TransformedText(highlight(it.text, dark), OffsetMapping.Identity) } },
                modifier = Modifier.weight(1f).horizontalScroll(hs).defaultMinSize(minWidth = 400.dp, minHeight = 300.dp))
        }
    }
}

@Composable
fun SerialScreen(sim: Sim) {
    var input by remember { mutableStateOf("") }
    val sc = rememberScrollState()
    val tick = sim.tick
    LaunchedEffect(sim.serial) { sc.scrollTo(sc.maxValue) }
    Column(Modifier.fillMaxSize().padding(8.dp)) {
        Text(t("Pin states", "حالة الدبابيس"), color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
        val ps = sim.pinStates()
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 4.dp)) {
            if (ps.isEmpty()) item { Text("—") } else items(ps) { AssistChip(onClick = {}, label = { Text(it, fontSize = 11.sp, fontFamily = FontFamily.Monospace) }) }
        }
        Surface(Modifier.weight(1f).fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
            Text(sim.serial.ifEmpty { t("Serial output appears here…", "ناتج المراقب التسلسلي يظهر هنا…") }, Modifier.verticalScroll(sc).padding(8.dp), fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        }
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(input, { input = it }, Modifier.weight(1f), singleLine = true, placeholder = { Text(t("Send to Arduino", "إرسال إلى Arduino")) })
            IconButton(onClick = { if (input.isNotEmpty()) { sim.sendSerial(input); input = "" } }) { Icon(Icons.Default.Send, null) }
            IconButton(onClick = { sim.serial = "" }) { Icon(Icons.Default.Delete, null) }
        }
    }
}
