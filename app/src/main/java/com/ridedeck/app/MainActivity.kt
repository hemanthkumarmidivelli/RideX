package com.ridedeck.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.KeyEvent
import android.view.Surface
import android.view.WindowManager
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private val Ink = Color.White
private val Dim = Color.White.copy(alpha = 0.62f)
private val Danger = Color(0xFFFF3050)
const val SERVICE_KM = 5000.0

data class Bike(
    val name: String, val brand: String, val tagline: String,
    val accent: Color, val accent2: Color, val tank: Color, val seat: Color,
    val max: Int, val red: Int, val retro: Boolean, val font: FontFamily
)

val Bikes = listOf(
    Bike("H'ness CB350", "Honda", "Classic. Smooth. Timeless.", Color(0xFFE0243C), Color(0xFFFFB86B),
        Color(0xFF0D0D12), Color(0xFF5A3A2A), 140, 100, true, FontFamily.Serif),
    Bike("Pulsar N250", "Bajaj", "Naked. Sharp. Fast.", Color(0xFF2FA8FF), Color(0xFF7CF7FF),
        Color(0xFF14161C), Color(0xFF1A1A1F), 180, 120, false, FontFamily.Monospace),
)

class RideState(private val prefs: SharedPreferences) {
    var speed by mutableFloatStateOf(0f)
    var trip by mutableDoubleStateOf(0.0)
    var top by mutableFloatStateOf(0f)
    var movingMs by mutableLongStateOf(0L)
    var startMs by mutableLongStateOf(System.currentTimeMillis())
    var lean by mutableFloatStateOf(0f)
    var maxLean by mutableFloatStateOf(0f)
    var leanZero by mutableFloatStateOf(0f)
    var gps by mutableStateOf(false)
    var sos by mutableStateOf(false)
    var odo by mutableDoubleStateOf(prefs.getString("odo", "0")?.toDoubleOrNull() ?: 0.0)
    var svcAt by mutableDoubleStateOf(prefs.getString("svc", "0")?.toDoubleOrNull() ?: 0.0)
    var sosEnabled by mutableStateOf(prefs.getBoolean("sos", true))

    fun saveOdo() { prefs.edit().putString("odo", odo.toString()).apply() }
    fun markService() { svcAt = odo; prefs.edit().putString("svc", svcAt.toString()).apply() }
    fun toggleSos() { sosEnabled = !sosEnabled; prefs.edit().putBoolean("sos", sosEnabled).apply() }
    fun resetRide() { trip = 0.0; top = 0f; movingMs = 0L; maxLean = 0f; startMs = System.currentTimeMillis() }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        setContent { RideDeck() }
    }
}

// ---------- helpers ----------
fun Modifier.glass(r: Dp = 28.dp): Modifier {
    val shape = RoundedCornerShape(r)
    return this
        .clip(shape)
        .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.07f))))
        .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.08f))), shape)
}

@Composable
fun Modifier.pressable(onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val s by animateFloatAsState(if (pressed) 0.94f else 1f, spring(dampingRatio = 0.55f, stiffness = 500f), label = "press")
    return this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = src, indication = null) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

fun startApp(ctx: Context, intent: Intent) {
    try { ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
}

fun mediaKey(ctx: Context, code: Int) {
    val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
    am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
}

fun openMaps(ctx: Context) {
    val i = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q="))
    i.setPackage("com.google.android.apps.maps")
    try { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    catch (_: Exception) { startApp(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q="))) }
}

fun openMusicApp(ctx: Context) =
    startApp(ctx, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC))

@Suppress("DEPRECATION")
fun screenRotation(ctx: Context): Int = (ctx as? Activity)?.windowManager?.defaultDisplay?.rotation ?: Surface.ROTATION_0

// ---------- telemetry: GPS, lean, crash ----------
@SuppressLint("MissingPermission")
@Composable
fun Telemetry(rs: RideState) {
    val ctx = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(Manifest.permission.ACCESS_FINE_LOCATION) }

    DisposableEffect(granted) {
        rs.gps = granted
        if (!granted) return@DisposableEffect onDispose { }
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        var last: Location? = null
        val listener = object : LocationListener {
            override fun onLocationChanged(loc: Location) {
                val v = if (loc.hasSpeed()) loc.speed * 3.6f else 0f
                rs.speed = if (v < 2f) 0f else v
                if (rs.speed > rs.top) rs.top = rs.speed
                val l = last
                if (l != null && loc.accuracy < 30f && rs.speed > 0f) {
                    val d = l.distanceTo(loc) / 1000.0
                    rs.trip += d
                    rs.odo += d
                    rs.movingMs += (loc.time - l.time).coerceIn(0L, 5000L)
                    rs.saveOdo()
                }
                last = loc
            }
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        }
        try { lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 1f, listener) } catch (_: Exception) {}
        onDispose { lm.removeUpdates(listener) }
    }

    DisposableEffect(Unit) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val grav = sm.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: acc

        val leanListener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val x = e.values[0]
                val y = e.values[1]
                val sx: Float
                val sy: Float
                when (screenRotation(ctx)) {
                    Surface.ROTATION_90 -> { sx = -y; sy = x }
                    Surface.ROTATION_180 -> { sx = -x; sy = -y }
                    Surface.ROTATION_270 -> { sx = y; sy = -x }
                    else -> { sx = x; sy = y }
                }
                val a = Math.toDegrees(atan2(sx.toDouble(), sy.toDouble())).toFloat()
                rs.lean = rs.lean * 0.85f + (a - rs.leanZero) * 0.15f
                val m = abs(rs.lean)
                if (m > rs.maxLean && rs.speed > 5f && m < 70f) rs.maxLean = m
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        val crashListener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val v = e.values
                val mag = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
                if (mag > 45f && rs.speed > 15f && rs.sosEnabled && !rs.sos) rs.sos = true
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (grav != null) sm.registerListener(leanListener, grav, SensorManager.SENSOR_DELAY_GAME)
        if (acc != null) sm.registerListener(crashListener, acc, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sm.unregisterListener(leanListener); sm.unregisterListener(crashListener) }
    }
}

// ---------- root ----------
@Composable
fun RideDeck() {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("ridedeck", Context.MODE_PRIVATE) }
    var screen by rememberSaveable { mutableIntStateOf(0) }
    var bikeIdx by remember { mutableIntStateOf(prefs.getInt("bike", 0).coerceIn(0, Bikes.lastIndex)) }
    var picker by remember { mutableStateOf(false) }
    val bike = Bikes[bikeIdx]
    val rs = remember { RideState(prefs) }
    Telemetry(rs)

    val c1 by animateColorAsState(bike.accent, tween(700), label = "c1")
    val c2 by animateColorAsState(bike.accent2, tween(700), label = "c2")
    val t = rememberInfiniteTransition(label = "bg")
    val shift by t.animateFloat(0f, 1f, infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse), label = "shift")

    var started by remember { mutableStateOf(false) }
    var booted by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true; delay(1900); booted = true }
    val splashAlpha by animateFloatAsState(if (booted) 0f else 1f, tween(700), label = "splash")
    val lineW by animateDpAsState(if (started) 170.dp else 0.dp, tween(1300), label = "line")
    val splashScale by animateFloatAsState(if (started) 1f else 0.85f, tween(1100), label = "sscale")

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0818))
            .drawBehind {
                drawRect(Brush.radialGradient(listOf(c1.copy(alpha = 0.55f), Color.Transparent), Offset(size.width * (0.15f + 0.1f * shift), size.height * 0.2f), size.width * 0.55f))
                drawRect(Brush.radialGradient(listOf(c2.copy(alpha = 0.40f), Color.Transparent), Offset(size.width * (0.85f - 0.1f * shift), size.height * 0.25f), size.width * 0.55f))
                drawRect(Brush.radialGradient(listOf(Color(0xFF2B1A6B), Color.Transparent), Offset(size.width * 0.5f, size.height), size.width * 0.7f))
            }
            .systemBarsPadding()
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.glass(50.dp).pressable { picker = true }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.TwoWheeler, null, tint = bike.accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(bike.brand + " " + bike.name, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
                Clock()
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
Crossfade<Int>(targetState = screen, animationSpec = tween<Float>(350), label = "screen") { s: Int ->                    when (s) {
                        0 -> Home(ctx, bike) { screen = 1 }
                        1 -> RideScreen(bike, rs)
                        2 -> MusicScreen(ctx)
                        else -> StatsScreen(bike, rs)
                    }
                }
            }
            Dock(screen, { screen = 0 }, { openMaps(ctx) }, { screen = 2 }, { screen = 1 }, { screen = 3 })
        }

        if (picker) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { picker = false },
                contentAlignment = Alignment.Center
            ) {
                Column(Modifier.width(330.dp).glass().background(Color(0xCC1E183C)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("My garage", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(6.dp))
                    Bikes.forEachIndexed { i, b ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                                .background(if (i == bikeIdx) Color.White.copy(alpha = 0.18f) else Color.Transparent)
                                .pressable { bikeIdx = i; prefs.edit().putInt("bike", i).apply(); picker = false }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BikeCanvas(Modifier.size(width = 84.dp, height = 46.dp), b)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(b.name, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                                Text(b.brand + "  ·  " + b.tagline, color = Dim, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        if (rs.sos) SosOverlay(rs)

        if (splashAlpha > 0.01f) {
            Box(
                Modifier.fillMaxSize().graphicsLayer { alpha = splashAlpha }.background(Color(0xFF05040C))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.graphicsLayer { scaleX = splashScale; scaleY = splashScale }) {
                    Text(bike.brand, color = Dim, fontSize = 16.sp)
                    Text(bike.name, color = Ink, fontSize = 44.sp, fontFamily = bike.font, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.width(lineW).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Brush.horizontalGradient(listOf(bike.accent, bike.accent2))))
                    Spacer(Modifier.height(10.dp))
                    Text(bike.tagline, color = Dim, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
fun Clock() {
    fun now() = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
    var text by remember { mutableStateOf(now()) }
    LaunchedEffect(Unit) { while (true) { text = now(); delay(10_000) } }
    Text(text, color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
}

// ---------- SOS ----------
@Composable
fun SosOverlay(rs: RideState) {
    val ctx = LocalContext.current
    var count by remember { mutableIntStateOf(15) }
    LaunchedEffect(Unit) {
        while (count > 0) { delay(1000); count-- }
        startApp(ctx, Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")))
        rs.sos = false
    }
    DisposableEffect(Unit) {
        val vib = ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        try { vib.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 400), 0)) } catch (_: Exception) {}
        onDispose { vib.cancel() }
    }
    Box(
        Modifier.fillMaxSize().background(Color(0xEE7A0A1E))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Crash detected", color = Ink, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Text("Opening emergency dialer (112) in $count s", color = Ink, fontSize = 16.sp)
            Box(Modifier.width(220.dp)) { Pill("I'm OK") { rs.sos = false } }
        }
    }
}

// ---------- home ----------
data class TileData(val title: String, val sub: String, val icon: ImageVector, val c1: Color, val c2: Color, val go: () -> Unit)

@Composable
fun Home(ctx: Context, bike: Bike, openRide: () -> Unit) {
    val tiles = listOf(
        TileData("Maps", "Google Maps", Icons.Filled.Navigation, Color(0xFF34D399), Color(0xFF0EA5E9)) { openMaps(ctx) },
        TileData("Music", "Your music app", Icons.Filled.MusicNote, Color(0xFFFF6A88), Color(0xFFFF9A44)) { openMusicApp(ctx) },
        TileData("Ride", "Gauge and lean", Icons.Filled.Speed, Color(0xFF6A5CFF), Color(0xFF17C3B2)) { openRide() },
        TileData("Voice", "Assistant", Icons.Filled.Mic, Color(0xFFF472B6), Color(0xFFA855F7)) { startApp(ctx, Intent(Intent.ACTION_VOICE_COMMAND)) },
        TileData("Calls", "Dialer", Icons.Filled.Call, Color(0xFF22C55E), Color(0xFF15803D)) { startApp(ctx, Intent(Intent.ACTION_DIAL)) },
    )
    LazyRow(
        Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 12.dp)
    ) {
        item {
            Box(Modifier.fillMaxHeight(0.9f).width(310.dp).pressable(openRide).glass()) {
                BikeCanvas(Modifier.fillMaxSize().padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 64.dp), bike)
                Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Text(bike.name, color = Ink, fontSize = 22.sp, fontFamily = bike.font, fontWeight = FontWeight.Bold)
                    Text(bike.tagline, color = Dim, fontSize = 12.sp)
                }
            }
        }
        items(tiles) { Tile(it) }
    }
}

@Composable
fun Tile(d: TileData) {
    Box(Modifier.fillMaxHeight(0.9f).aspectRatio(0.78f).pressable(d.go).glass()) {
        Box(
            Modifier.padding(16.dp).size(54.dp).clip(RoundedCornerShape(17.dp))
                .background(Brush.linearGradient(listOf(d.c1, d.c2))),
            contentAlignment = Alignment.Center
        ) { Icon(d.icon, null, tint = Color.White, modifier = Modifier.size(28.dp)) }
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Text(d.title, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text(d.sub, color = Dim, fontSize = 12.sp)
        }
    }
}

@Composable
fun Dock(sel: Int, onHome: () -> Unit, onMaps: () -> Unit, onMusic: () -> Unit, onRide: () -> Unit, onStats: () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(Modifier.widthIn(max = 460.dp).fillMaxWidth().glass(26.dp).padding(6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            DockBtn(Icons.Filled.Home, sel == 0, onHome)
            DockBtn(Icons.Filled.Navigation, false, onMaps)
            DockBtn(Icons.Filled.MusicNote, sel == 2, onMusic)
            DockBtn(Icons.Filled.Speed, sel == 1, onRide)
            DockBtn(Icons.Filled.Build, sel == 3, onStats)
        }
    }
}

@Composable
fun DockBtn(icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) Color.White.copy(alpha = 0.22f) else Color.Transparent, label = "dock")
    Box(
        Modifier.size(width = 52.dp, height = 44.dp).clip(RoundedCornerShape(16.dp)).background(bg).pressable(onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = if (selected) Color.White else Dim, modifier = Modifier.size(24.dp)) }
}

// ---------- ride ----------
private class Streak(var x: Float, var y: Float, val z: Float)

@Composable
fun Streaks(rs: RideState, bike: Bike) {
    val streaks = remember { List(40) { Streak(Random.nextFloat(), Random.nextFloat(), 0.3f + Random.nextFloat() * 0.7f) } }
    var frame by remember { mutableLongStateOf(0L) }
    val sp = rememberUpdatedState(rs.speed)
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { n ->
                if (last != 0L) {
                    val dt = (n - last) / 1_000_000_000f
                    val k = 0.04f + sp.value / 160f
                    for (s in streaks) {
                        s.y += dt * k * s.z
                        if (s.y > 1.15f) { s.y = -0.15f; s.x = Random.nextFloat() }
                    }
                }
                last = n
                frame = n
            }
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        if (frame < 0L) return@Canvas
        val len = 0.02f + sp.value / 500f
        for (s in streaks) {
            drawLine(
                bike.accent2.copy(alpha = 0.35f * s.z),
                Offset(s.x * size.width, s.y * size.height),
                Offset(s.x * size.width, (s.y - len * s.z) * size.height),
                2.5f * s.z, StrokeCap.Round
            )
        }
    }
}

@Composable
fun Gauge(bike: Bike, v: Float, over: Boolean, m: Modifier) {
    Canvas(m) {
        val d = minOf(size.width, size.height)
        val stroke = d * 0.07f
        val r = d / 2f - stroke * 1.2f
        val c = Offset(size.width / 2f, size.height / 2f)
        val tl = Offset(c.x - r, c.y - r)
        val sz = Size(2f * r, 2f * r)
        val frac = (v / bike.max).coerceIn(0f, 1f)
        val col = if (over) Danger else bike.accent
        val rf = bike.red / bike.max.toFloat()

        drawArc(color = Color.White.copy(alpha = 0.12f), startAngle = 135f, sweepAngle = 270f, useCenter = false, topLeft = tl, size = sz,
            style = Stroke(stroke, cap = StrokeCap.Round))
        drawArc(color = Danger.copy(alpha = 0.55f), startAngle = 135f + 270f * rf, sweepAngle = 270f * (1f - rf), useCenter = false, topLeft = tl, size = sz,
            style = Stroke(stroke * 0.45f))
        drawArc(color = col.copy(alpha = 0.25f), startAngle = 135f, sweepAngle = 270f * frac, useCenter = false, topLeft = tl, size = sz,
            style = Stroke(stroke * 1.9f, cap = StrokeCap.Round))
        drawArc(color = col, startAngle = 135f, sweepAngle = 270f * frac, useCenter = false, topLeft = tl, size = sz,
            style = Stroke(stroke, cap = StrokeCap.Round))

        val steps = bike.max / 10
        for (i in 0..steps) {
            val a = Math.toRadians(135.0 + 270.0 * i / steps)
            val ca = cos(a).toFloat()
            val sa = sin(a).toFloat()
            val r1 = r - stroke * 1.3f
            val r2 = r - stroke * (if (i % 2 == 0) 2.4f else 1.9f)
            drawLine(Color.White.copy(alpha = 0.5f), Offset(c.x + ca * r1, c.y + sa * r1), Offset(c.x + ca * r2, c.y + sa * r2), 2f)
        }
        if (bike.retro) {
            drawCircle(Color.White.copy(alpha = 0.35f), radius = r + stroke * 1.0f, center = c, style = Stroke(2f))
            val a = Math.toRadians(135.0 + 270.0 * frac)
            val ca = cos(a).toFloat()
            val sa = sin(a).toFloat()
            drawLine(bike.accent2, Offset(c.x + ca * r * 0.62f, c.y + sa * r * 0.62f), Offset(c.x + ca * r * 0.92f, c.y + sa * r * 0.92f), stroke * 0.4f, StrokeCap.Round)
        }
    }
}

@Composable
fun RideScreen(bike: Bike, rs: RideState) {
    val v by animateFloatAsState(rs.speed, spring(dampingRatio = 0.75f, stiffness = 110f), label = "needle")
    val over = rs.speed > bike.red
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(0.25f, 0.7f, infiniteRepeatable(tween(450), RepeatMode.Reverse), label = "pa")
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
    val secs = ((now - rs.startMs) / 1000L).coerceAtLeast(0L)
    val avg = if (rs.movingMs > 0L) rs.trip / (rs.movingMs / 3_600_000.0) else 0.0

    Box(Modifier.fillMaxSize()) {
        Streaks(rs, bike)
        if (over) {
            Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color.Transparent, Danger.copy(alpha = pulse)))))
        }
        Row(Modifier.fillMaxSize().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.weight(1.25f).fillMaxHeight().glass(), contentAlignment = Alignment.Center) {
                Gauge(bike, v, over, Modifier.fillMaxSize().padding(8.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(String.format("%.0f", rs.speed), color = if (over) Danger else Ink, fontSize = 72.sp, fontFamily = bike.font, fontWeight = FontWeight.Bold)
                    Text(if (rs.gps) "km/h" else "Allow location", color = Dim, fontSize = 14.sp)
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("%.1f km".format(rs.trip), "Trip", Modifier.weight(1f).fillMaxHeight())
                    StatCard("%.0f km/h".format(avg), "Average", Modifier.weight(1f).fillMaxHeight())
                }
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(String.format("%d:%02d:%02d", secs / 3600, secs / 60 % 60, secs % 60), "Ride time", Modifier.weight(1f).fillMaxHeight())
                    StatCard("%.0f km/h".format(rs.top), "Top speed", Modifier.weight(1f).fillMaxHeight())
                }
                LeanCard(bike, rs, Modifier.weight(1.1f).fillMaxWidth())
            }
        }
    }
}

@Composable
fun StatCard(value: String, label: String, m: Modifier) {
    Column(m.glass().padding(12.dp), verticalArrangement = Arrangement.Center) {
        Text(value, color = Ink, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        Text(label, color = Dim, fontSize = 12.sp)
    }
}

@Composable
fun LeanCard(bike: Bike, rs: RideState, m: Modifier) {
    val lean by animateFloatAsState(rs.lean, spring(stiffness = 300f), label = "lean")
    Column(m.glass().pressable { rs.leanZero += rs.lean; rs.lean = 0f; rs.maxLean = 0f }.padding(12.dp), verticalArrangement = Arrangement.Center) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("%.0f°".format(abs(lean)), color = Ink, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(10.dp))
            Text("Max %.0f°  ·  tap to zero".format(rs.maxLean), color = Dim, fontSize = 11.sp, modifier = Modifier.padding(bottom = 3.dp))
        }
        Spacer(Modifier.height(6.dp))
        Canvas(Modifier.fillMaxWidth().height(16.dp)) {
            drawRoundRect(Color.White.copy(alpha = 0.14f), Offset(0f, size.height * 0.3f), Size(size.width, size.height * 0.4f), CornerRadius(size.height))
            drawLine(Color.White.copy(alpha = 0.5f), Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 2f)
            val x = size.width / 2f + (lean.coerceIn(-45f, 45f) / 45f) * (size.width / 2f - size.height / 2f)
            drawCircle(bike.accent, radius = size.height / 2f, center = Offset(x, size.height / 2f))
        }
    }
}

// ---------- stats / service ----------
@Composable
fun Pill(text: String, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().glass(22.dp).pressable(onClick).padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
        Text(text, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun StatsScreen(bike: Bike, rs: RideState) {
    val since = (rs.odo - rs.svcAt).coerceAtLeast(0.0)
    val frac = (since / SERVICE_KM).toFloat().coerceIn(0f, 1f)
    Row(Modifier.fillMaxSize().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f).fillMaxHeight().glass().padding(18.dp), verticalArrangement = Arrangement.Center) {
            Text("%.1f km".format(rs.odo), color = Ink, fontSize = 30.sp, fontFamily = bike.font, fontWeight = FontWeight.Bold)
            Text("Distance tracked by RideDeck", color = Dim, fontSize = 12.sp)
            Spacer(Modifier.height(18.dp))
            Text("Next service in %.0f km".format((SERVICE_KM - since).coerceAtLeast(0.0)), color = Ink, fontSize = 15.sp)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.15f))) {
                Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(if (frac > 0.9f) Danger else bike.accent))
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight().glass().padding(18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill("Service done") { rs.markService() }
            Pill("Reset ride") { rs.resetRide() }
            Pill(if (rs.sosEnabled) "Crash SOS: on" else "Crash SOS: off") { rs.toggleSos() }
            Pill("Test SOS") { rs.sos = true }
        }
    }
}

// ---------- music ----------
@Composable
fun MusicScreen(ctx: Context) {
    var playing by remember { mutableStateOf(true) }
    Column(Modifier.fillMaxSize().padding(vertical = 12.dp).glass(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Music controls", color = Ink, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        Text("Works with Spotify, YouTube Music and any player", color = Dim, fontSize = 13.sp)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundBtn(Icons.Filled.SkipPrevious, false) { mediaKey(ctx, KeyEvent.KEYCODE_MEDIA_PREVIOUS) }
            RoundBtn(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, true) { playing = !playing; mediaKey(ctx, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }
            RoundBtn(Icons.Filled.SkipNext, false) { mediaKey(ctx, KeyEvent.KEYCODE_MEDIA_NEXT) }
        }
        Spacer(Modifier.height(16.dp))
        Box(Modifier.glass(30.dp).pressable { openMusicApp(ctx) }.padding(horizontal = 20.dp, vertical = 10.dp)) {
            Text("Open music app", color = Ink, fontSize = 14.sp)
        }
    }
}

@Composable
fun RoundBtn(icon: ImageVector, big: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(if (big) 72.dp else 56.dp).clip(RoundedCornerShape(50)).background(if (big) Color.White else Color.White.copy(alpha = 0.16f)).pressable(onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = if (big) Color(0xFF16102E) else Color.White, modifier = Modifier.size(32.dp)) }
}

// ---------- bike drawing ----------
@Composable
fun BikeCanvas(m: Modifier, bike: Bike) {
    Canvas(m) {
        val k = minOf(size.width / 300f, size.height / 150f)
        val ox = (size.width - 300f * k) / 2f
        val oy = (size.height - 150f * k) / 2f
        fun p(x: Float, y: Float) = Offset(ox + x * k, oy + y * k)
        fun line(a: Offset, b: Offset, w: Float, c: Color = Color.White) = drawLine(c, a, b, w * k, StrokeCap.Round)
        val ring = Stroke(7f * k)
        drawCircle(Color.White, radius = 32f * k, center = p(70f, 104f), style = ring)
        drawCircle(Color.White, radius = 32f * k, center = p(235f, 104f), style = ring)
        drawCircle(Color.White, radius = 7f * k, center = p(70f, 104f))
        drawCircle(Color.White, radius = 7f * k, center = p(235f, 104f))
        line(p(235f, 104f), p(210f, 52f), 6f)
        line(p(200f, 44f), p(226f, 38f), 5f)
        line(p(82f, 72f), p(194f, 66f), 3f, Color.White.copy(alpha = 0.7f))
        line(p(70f, 104f), p(125f, 100f), 4f)
        line(p(110f, 108f), p(60f, 116f), 6f)
        drawRoundRect(Color(0x55FFFFFF), p(112f, 70f), Size(62f * k, 32f * k), CornerRadius(6f * k))
        drawRoundRect(bike.seat, p(80f, 58f), Size(46f * k, 12f * k), CornerRadius(6f * k))
        drawOval(bike.tank, p(120f, 38f), Size(82f * k, 34f * k))
        drawOval(bike.accent, p(126f, 58f), Size(70f * k, 8f * k))
        drawCircle(Color.White, radius = 8f * k, center = p(214f, 56f))
    }
}
