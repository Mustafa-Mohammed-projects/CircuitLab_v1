package com.circuitlab

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.geometry.Offset
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

object AppState {
    var lang by mutableStateOf(if (Locale.getDefault().language == "ar") "ar" else "en")
    var dark by mutableStateOf(true)
}
fun t(en: String, ar: String) = if (AppState.lang == "ar") ar else en

class Pin(val name: String, val x: Float, val y: Float)
class Def(val id: String, val cat: String, val en: String, val ar: String, val w: Float, val h: Float, val pins: List<Pin>, val base: Int = 0) {
    val board = cat == "board"
    fun name() = t(en, ar)
}

object Defs {
    private fun row(n: List<String>, w: Float, y: Float) = n.mapIndexed { i, s -> Pin(s, 24f + i * (w - 48f) / maxOf(1, n.size - 1), y) }
    private fun board(id: String, en: String, w: Float, h: Float, top: List<String>, bot: List<String>, base: Int) =
        Def(id, "board", en, en, w, h, row(top, w, 0f) + row(bot, w, h), base)
    private fun std(id: String, cat: String, en: String, ar: String, w: Float, h: Float, vararg n: String) =
        Def(id, cat, en, ar, w, h, n.mapIndexed { i, s -> Pin(s, w * (i + 1) / (n.size + 1), h) })
    private fun tp(id: String, cat: String, en: String, ar: String, w: Float, h: Float, vararg n: String) =
        Def(id, cat, en, ar, w, h, n.mapIndexed { i, s -> Pin(s, w * (i + 1) / (n.size + 1), 0f) })
    private fun lr(id: String, cat: String, en: String, ar: String, w: Float, h: Float, a: String, b: String) =
        Def(id, cat, en, ar, w, h, listOf(Pin(a, 0f, h / 2), Pin(b, w, h / 2)))
    private val d14 = (0..13).map { "D$it" } + listOf("GND_T", "5V_T")
    private val pw = listOf("5V", "3V3", "GND", "GND2", "VIN")

    val all: List<Def> = listOf(
        board("uno", "Arduino Uno R3", 300f, 170f, d14, pw + (0..5).map { "A$it" }, 14),
        board("nano", "Arduino Nano", 270f, 100f, d14, pw + (0..7).map { "A$it" }, 14),
        board("mega", "Arduino Mega 2560", 420f, 190f, (0..21).map { "D$it" } + listOf("GND_T", "5V_T"), pw + (0..15).map { "A$it" }, 54),
        std("led_red", "out", "Red LED", "LED أحمر", 44f, 70f, "A", "K"),
        std("led_green", "out", "Green LED", "LED أخضر", 44f, 70f, "A", "K"),
        std("led_yellow", "out", "Yellow LED", "LED أصفر", 44f, 70f, "A", "K"),
        std("led_blue", "out", "Blue LED", "LED أزرق", 44f, 70f, "A", "K"),
        std("led_rgb", "out", "RGB LED", "LED RGB", 56f, 70f, "R", "G", "B", "K"),
        std("traffic", "out", "Traffic Light", "إشارة مرور", 56f, 120f, "R", "Y", "G", "GND"),
        std("seg7", "out", "7-Segment Display", "شاشة 7-Segment", 70f, 100f, "a", "b", "c", "d", "e", "f", "g", "dp", "COM"),
        std("buzzer", "out", "Buzzer", "Buzzer صفارة", 54f, 54f, "+", "-"),
        std("relay", "out", "Relay Module", "مرحل Relay", 90f, 60f, "IN", "VCC", "GND", "COM", "NO"),
        std("neopixel", "out", "NeoPixel Strip", "شريط NeoPixel", 150f, 50f, "DIN", "5V", "GND"),
        tp("lcd", "out", "LCD 16x2 I2C", "شاشة LCD 16x2 I2C", 200f, 90f, "GND", "VCC", "SDA", "SCL"),
        tp("oled", "out", "OLED SSD1306", "شاشة OLED SSD1306", 130f, 90f, "GND", "VCC", "SCL", "SDA"),
        std("hcsr04", "sensor", "Ultrasonic HC-SR04", "حساس فوق صوتي HC-SR04", 110f, 60f, "VCC", "TRIG", "ECHO", "GND"),
        std("dht22", "sensor", "DHT22 Temp/Humidity", "حساس حرارة ورطوبة DHT22", 60f, 70f, "VCC", "DATA", "GND"),
        std("ldr", "sensor", "LDR Light Sensor", "حساس ضوء LDR", 60f, 60f, "VCC", "GND", "AO"),
        std("pir", "sensor", "PIR Motion Sensor", "حساس حركة PIR", 60f, 60f, "VCC", "OUT", "GND"),
        tp("pot", "sensor", "Potentiometer", "مقاومة متغيرة", 70f, 70f, "VCC", "SIG", "GND"),
        std("soil", "sensor", "Soil Moisture", "رطوبة التربة", 60f, 70f, "VCC", "GND", "AO"),
        std("mq2", "sensor", "MQ-2 Gas Sensor", "حساس غاز MQ-2", 60f, 70f, "VCC", "GND", "AO"),
        std("ir", "sensor", "IR Sensor", "حساس أشعة تحت حمراء", 60f, 50f, "VCC", "GND", "OUT"),
        std("water", "sensor", "Water Level", "حساس مستوى الماء", 50f, 70f, "VCC", "GND", "AO"),
        std("sound", "sensor", "Sound Sensor", "حساس صوت", 60f, 50f, "VCC", "GND", "AO"),
        std("flame", "sensor", "Flame Sensor", "حساس لهب", 60f, 50f, "VCC", "GND", "DO"),
        std("hall", "sensor", "Magnetic (Hall) Sensor", "حساس مجال مغناطيسي", 60f, 50f, "VCC", "GND", "OUT"),
        std("tmp36", "sensor", "TMP36 Temperature", "حساس حرارة TMP36", 50f, 60f, "VCC", "OUT", "GND"),
        lr("button", "in", "Push Button", "زر ضغط", 60f, 50f, "1", "2"),
        lr("switch", "in", "Slide Switch", "مفتاح انزلاقي", 60f, 40f, "1", "2"),
        std("keypad", "in", "Keypad 4x4", "لوحة مفاتيح 4x4", 130f, 130f, "R1", "R2", "R3", "R4", "C1", "C2", "C3", "C4"),
        std("encoder", "in", "Rotary Encoder", "Rotary Encoder", 70f, 70f, "CLK", "DT", "SW", "VCC", "GND"),
        std("joystick", "in", "Joystick", "جويستيك", 70f, 80f, "VRX", "VRY", "SW", "VCC", "GND"),
        std("servo", "in", "Servo SG90", "محرك Servo SG90", 100f, 80f, "SIG", "VCC", "GND"),
        std("dcmotor", "in", "DC Motor", "محرك DC", 70f, 70f, "+", "-"),
        std("stepper", "in", "Stepper Motor", "محرك خطوي", 90f, 90f, "IN1", "IN2", "IN3", "IN4", "VCC", "GND"),
        lr("res220", "in", "Resistor 220Ω", "مقاومة 220Ω", 70f, 24f, "1", "2"),
        lr("res10k", "in", "Resistor 10kΩ", "مقاومة 10kΩ", 70f, 24f, "1", "2"),
        std("breadboard", "in", "Breadboard (bus)", "لوحة تجارب", 220f, 40f, "P1", "P2", "P3", "P4", "P5", "P6"),
        std("rtc", "in", "RTC DS3231", "ساعة RTC", 80f, 60f, "VCC", "GND", "SDA", "SCL"),
        std("sdcard", "in", "SD Card Reader", "قارئ بطاقة SD", 90f, 70f, "VCC", "GND", "MISO", "MOSI", "SCK", "CS"),
        std("bt", "in", "Bluetooth HC-05", "بلوتوث HC-05", 80f, 60f, "VCC", "GND", "TX", "RX")
    )
    val byId = all.associateBy { it.id }
}

class Ctl(val key: String, val en: String, val ar: String, val min: Float, val max: Float, val def: Float, val type: Int = 0)
fun ctls(id: String): List<Ctl> = when (id) {
    "hcsr04" -> listOf(Ctl("d", "Distance (cm)", "المسافة (سم)", 2f, 400f, 100f))
    "dht22" -> listOf(Ctl("t", "Temperature (°C)", "الحرارة (°C)", -40f, 80f, 25f), Ctl("h", "Humidity (%)", "الرطوبة (%)", 0f, 100f, 50f))
    "pot" -> listOf(Ctl("v", "Position", "الموضع", 0f, 1023f, 512f))
    "ldr" -> listOf(Ctl("v", "Light level", "شدة الإضاءة", 0f, 1023f, 500f))
    "soil" -> listOf(Ctl("v", "Moisture", "الرطوبة", 0f, 1023f, 400f))
    "mq2" -> listOf(Ctl("v", "Gas level", "تركيز الغاز", 0f, 1023f, 100f))
    "water" -> listOf(Ctl("v", "Water level", "مستوى الماء", 0f, 1023f, 300f))
    "sound" -> listOf(Ctl("v", "Sound level", "مستوى الصوت", 0f, 1023f, 100f))
    "tmp36" -> listOf(Ctl("v", "Temperature (°C)", "الحرارة (°C)", -40f, 125f, 25f))
    "pir" -> listOf(Ctl("m", "Motion detected", "حركة مكتشفة", 0f, 1f, 0f, 1))
    "ir" -> listOf(Ctl("m", "Signal", "إشارة", 0f, 1f, 0f, 1))
    "flame" -> listOf(Ctl("m", "Flame detected", "لهب مكتشف", 0f, 1f, 0f, 1))
    "hall" -> listOf(Ctl("m", "Magnet near", "مغناطيس قريب", 0f, 1f, 0f, 1))
    "button" -> listOf(Ctl("p", "Press and hold", "اضغط باستمرار", 0f, 1f, 0f, 2))
    "switch" -> listOf(Ctl("p", "Switch ON", "تشغيل المفتاح", 0f, 1f, 0f, 1))
    "joystick" -> listOf(Ctl("x", "X axis", "المحور X", 0f, 1023f, 512f), Ctl("y", "Y axis", "المحور Y", 0f, 1023f, 512f), Ctl("p", "Press", "ضغط", 0f, 1f, 0f, 2))
    "encoder" -> listOf(Ctl("p", "Press", "ضغط", 0f, 1f, 0f, 2))
    else -> emptyList()
}

class Comp(val id: Int, val def: Def, x0: Float, y0: Float) {
    var x by mutableFloatStateOf(x0)
    var y by mutableFloatStateOf(y0)
    var ang = 0f
    val p: SnapshotStateMap<String, Float> = mutableStateMapOf()
    init { ctls(def.id).forEach { p[it.key] = it.def } }
    fun v(k: String): Float = p[k] ?: 0f
}
class Wire(val a: Int, val ap: Int, val b: Int, val bp: Int, val color: Int)

val WireColors = listOf(0xFF30D158.toInt(), 0xFFFF453A.toInt(), 0xFFFFD60A.toInt(), 0xFF0A84FF.toInt(), 0xFFFF9F0A.toInt(), 0xFFFFFFFF.toInt(), 0xFFBF5AF2.toInt())

class Circuit {
    val comps = mutableStateListOf<Comp>()
    val wires = mutableStateListOf<Wire>()
    var nextId = 1
    var ver by mutableIntStateOf(0)
    fun add(d: Def, x: Float, y: Float): Comp { val c = Comp(nextId++, d, x, y); comps.add(c); ver++; return c }
    fun addWire(a: Int, ap: Int, b: Int, bp: Int, col: Int) { wires.add(Wire(a, ap, b, bp, col)); ver++ }
    fun removeWire(w: Wire) { wires.remove(w); ver++ }
    fun remove(c: Comp) { wires.removeAll { it.a == c.id || it.b == c.id }; comps.remove(c); ver++ }
    fun clear() { comps.clear(); wires.clear(); nextId = 1; ver++ }
    fun comp(id: Int): Comp? = comps.firstOrNull { it.id == id }
    fun pinPos(id: Int, i: Int): Offset? { val c = comp(id) ?: return null; val p = c.def.pins.getOrNull(i) ?: return null; return Offset(c.x + p.x, c.y + p.y) }
    fun put(def: String, x: Float, y: Float): Int = add(Defs.byId[def]!!, x, y).id
    fun link(a: Int, ap: String, b: Int, bp: String, col: Int = WireColors[0]) {
        val ca = comp(a) ?: return; val cb = comp(b) ?: return
        val i = ca.def.pins.indexOfFirst { it.name == ap }; val j = cb.def.pins.indexOfFirst { it.name == bp }
        if (i >= 0 && j >= 0) addWire(a, i, b, j, col)
    }
    fun label(id: Int): String {
        val c = comp(id) ?: return "?"
        val n = comps.filter { it.def.id == c.def.id }.indexOf(c) + 1
        return c.def.name() + " #" + n
    }
    fun toJson(name: String, code: String): JSONObject {
        val o = JSONObject(); o.put("name", name); o.put("code", code)
        val cs = JSONArray(); for (c in comps) { val j = JSONObject(); j.put("id", c.id); j.put("def", c.def.id); j.put("x", c.x.toDouble()); j.put("y", c.y.toDouble()); val pj = JSONObject(); c.p.forEach { (k, v) -> pj.put(k, v.toDouble()) }; j.put("p", pj); cs.put(j) }
        val ws = JSONArray(); for (w in wires) ws.put(JSONArray().put(w.a).put(w.ap).put(w.b).put(w.bp).put(w.color))
        o.put("comps", cs); o.put("wires", ws); return o
    }
    fun load(o: JSONObject) {
        clear(); val cs = o.getJSONArray("comps")
        for (i in 0 until cs.length()) {
            val j = cs.getJSONObject(i); val d = Defs.byId[j.getString("def")] ?: continue
            val c = Comp(j.getInt("id"), d, j.getDouble("x").toFloat(), j.getDouble("y").toFloat())
            val pj = j.optJSONObject("p"); if (pj != null) for (k in pj.keys()) c.p[k] = pj.getDouble(k).toFloat()
            comps.add(c); nextId = maxOf(nextId, c.id + 1)
        }
        val ws = o.getJSONArray("wires")
        for (i in 0 until ws.length()) { val a = ws.getJSONArray(i); wires.add(Wire(a.getInt(0), a.getInt(1), a.getInt(2), a.getInt(3), a.getInt(4))) }
        ver++
    }
}

object Store {
    private fun sp(c: Context) = c.getSharedPreferences("projects", Context.MODE_PRIVATE)
    fun list(c: Context): List<JSONObject> {
        val a = JSONArray(sp(c).getString("list", "[]")); return (0 until a.length()).map { a.getJSONObject(it) }
    }
    fun save(c: Context, o: JSONObject) {
        val l = list(c).filter { it.getString("name") != o.getString("name") } + o
        sp(c).edit().putString("list", JSONArray(l).toString()).apply()
    }
    fun delete(c: Context, name: String) {
        sp(c).edit().putString("list", JSONArray(list(c).filter { it.getString("name") != name }).toString()).apply()
    }
}

class Preset(val en: String, val ar: String, val build: (Circuit) -> Unit, val code: String)

val presets: List<Preset> = listOf(
    Preset("Blink LED", "وميض LED", { c ->
        val u = c.put("uno", 40f, 260f); val r = c.put("res220", 150f, 110f); val l = c.put("led_red", 230f, 80f)
        c.link(u, "D13", r, "1"); c.link(r, "2", l, "A", WireColors[2]); c.link(l, "K", u, "GND_T", WireColors[5])
    }, """// Blink - LED on pin 13 through a 220 ohm resistor
void setup() {
  pinMode(13, OUTPUT);
}

void loop() {
  digitalWrite(13, HIGH);
  delay(1000);
  digitalWrite(13, LOW);
  delay(1000);
}
"""),
    Preset("HC-SR04 Radar", "رادار HC-SR04", { c ->
        val u = c.put("uno", 40f, 260f); val s = c.put("hcsr04", 60f, 80f); val z = c.put("buzzer", 200f, 100f); val l = c.put("led_red", 270f, 60f)
        c.link(s, "VCC", u, "5V_T", WireColors[1]); c.link(s, "TRIG", u, "D9"); c.link(s, "ECHO", u, "D10", WireColors[2]); c.link(s, "GND", u, "GND_T", WireColors[5])
        c.link(z, "+", u, "D8", WireColors[4]); c.link(z, "-", u, "GND_T", WireColors[5]); c.link(l, "A", u, "D13", WireColors[6]); c.link(l, "K", u, "GND_T", WireColors[5])
    }, """// Ultrasonic radar: use the slider to change the distance
const int TRIG = 9, ECHO = 10, BUZZ = 8, LED = 13;

void setup() {
  Serial.begin(9600);
  pinMode(TRIG, OUTPUT);
  pinMode(ECHO, INPUT);
  pinMode(BUZZ, OUTPUT);
  pinMode(LED, OUTPUT);
}

void loop() {
  digitalWrite(TRIG, LOW);
  delayMicroseconds(2);
  digitalWrite(TRIG, HIGH);
  delayMicroseconds(10);
  digitalWrite(TRIG, LOW);
  long d = pulseIn(ECHO, HIGH);
  float cm = d / 58.0;
  Serial.print("Distance: ");
  Serial.print(cm);
  Serial.println(" cm");
  if (cm < 30) {
    tone(BUZZ, 1000);
    digitalWrite(LED, HIGH);
  } else {
    noTone(BUZZ);
    digitalWrite(LED, LOW);
  }
  delay(100);
}
"""),
    Preset("DHT22 + LCD Weather Station", "محطة طقس DHT22 + LCD", { c ->
        val u = c.put("uno", 40f, 200f); val d = c.put("dht22", 100f, 60f); val l = c.put("lcd", 60f, 440f)
        c.link(d, "VCC", u, "5V_T", WireColors[1]); c.link(d, "DATA", u, "D2", WireColors[2]); c.link(d, "GND", u, "GND_T", WireColors[5])
        c.link(l, "GND", u, "GND", WireColors[5]); c.link(l, "VCC", u, "5V", WireColors[1]); c.link(l, "SDA", u, "A4", WireColors[3]); c.link(l, "SCL", u, "A5", WireColors[2])
    }, """#include <DHT.h>
#include <LiquidCrystal_I2C.h>

DHT dht(2, DHT22);
LiquidCrystal_I2C lcd(0x27, 16, 2);

void setup() {
  lcd.init();
  lcd.backlight();
  dht.begin();
}

void loop() {
  float t = dht.readTemperature();
  float h = dht.readHumidity();
  lcd.setCursor(0, 0);
  lcd.print("Temp: ");
  lcd.print(t);
  lcd.print(" C ");
  lcd.setCursor(0, 1);
  lcd.print("Hum:  ");
  lcd.print(h);
  lcd.print(" % ");
  delay(500);
}
"""),
    Preset("Traffic Light", "إشارة مرور", { c ->
        val u = c.put("uno", 40f, 260f); val t = c.put("traffic", 150f, 60f)
        c.link(t, "R", u, "D8", WireColors[1]); c.link(t, "Y", u, "D9", WireColors[2]); c.link(t, "G", u, "D10"); c.link(t, "GND", u, "GND_T", WireColors[5])
    }, """const int RED = 8, YELLOW = 9, GREEN = 10;

void setup() {
  pinMode(RED, OUTPUT);
  pinMode(YELLOW, OUTPUT);
  pinMode(GREEN, OUTPUT);
}

void loop() {
  digitalWrite(GREEN, HIGH);
  delay(3000);
  digitalWrite(GREEN, LOW);
  digitalWrite(YELLOW, HIGH);
  delay(1000);
  digitalWrite(YELLOW, LOW);
  digitalWrite(RED, HIGH);
  delay(3000);
  digitalWrite(RED, LOW);
}
"""),
    Preset("Servo + Potentiometer", "سيرفو مع مقاومة متغيرة", { c ->
        val u = c.put("uno", 40f, 260f); val s = c.put("servo", 60f, 70f); val p = c.put("pot", 140f, 440f)
        c.link(s, "SIG", u, "D9", WireColors[2]); c.link(s, "VCC", u, "5V_T", WireColors[1]); c.link(s, "GND", u, "GND_T", WireColors[5])
        c.link(p, "VCC", u, "5V", WireColors[1]); c.link(p, "SIG", u, "A0", WireColors[3]); c.link(p, "GND", u, "GND", WireColors[5])
    }, """#include <Servo.h>

Servo myservo;

void setup() {
  myservo.attach(9);
}

void loop() {
  int v = analogRead(A0);
  int angle = map(v, 0, 1023, 0, 180);
  myservo.write(angle);
  delay(15);
}
"""),
    Preset("PIR Alarm", "إنذار PIR", { c ->
        val u = c.put("uno", 40f, 260f); val p = c.put("pir", 40f, 80f); val z = c.put("buzzer", 180f, 100f); val l = c.put("led_red", 260f, 60f)
        c.link(p, "VCC", u, "5V_T", WireColors[1]); c.link(p, "OUT", u, "D2", WireColors[2]); c.link(p, "GND", u, "GND_T", WireColors[5])
        c.link(z, "+", u, "D8", WireColors[4]); c.link(z, "-", u, "GND_T", WireColors[5]); c.link(l, "A", u, "D13", WireColors[6]); c.link(l, "K", u, "GND_T", WireColors[5])
    }, """const int PIR = 2, BUZZ = 8, LED = 13;

void setup() {
  pinMode(PIR, INPUT);
  pinMode(BUZZ, OUTPUT);
  pinMode(LED, OUTPUT);
  Serial.begin(9600);
}

void loop() {
  if (digitalRead(PIR) == HIGH) {
    digitalWrite(LED, HIGH);
    tone(BUZZ, 1500);
    Serial.println("Motion detected!");
    delay(300);
    noTone(BUZZ);
    digitalWrite(LED, LOW);
    delay(300);
  } else {
    noTone(BUZZ);
    digitalWrite(LED, LOW);
  }
}
""")
)
