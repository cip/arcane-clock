package at.cip.arcaneclock

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.UUID
import kotlin.math.*

private val gold = Color(0xFFE2C18A)
private val ink = Color(0xFF49311F)
private val colors = listOf(Color(0xFF245D50), Color(0xFF90394C), Color(0xFF344D80), Color(0xFF65477D),
    Color(0xFF995021), Color(0xFF3B626F), Color(0xFF725B24), Color(0xFF55545D))

class ClockViewModel(store: ClockStore) : ViewModel() {
    private val session = runCatching { ClockSession(store) }.getOrNull()
    var state by mutableStateOf(session?.state ?: ClockState())
        private set
    var error by mutableStateOf(if (session == null) "Gespeicherte Daten konnten nicht gelesen werden. Sie bleiben unverändert." else null)
        private set
    val available = session != null
    fun send(event: ClockEvent) {
        val s = session ?: return
        if (s.dispatch(event)) { state = s.state; error = null }
        else error = "Speichern fehlgeschlagen. Die Änderung wurde nicht übernommen."
    }
    fun add(name: String) = send(ClockEvent.Add(UUID.randomUUID().toString(), name))
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = PreferenceClockStore(applicationContext)
        setContent {
            val vm: ClockViewModel = viewModel(factory = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = ClockViewModel(store) as T
            })
            MaterialTheme(colorScheme = darkColorScheme(primary = gold, onPrimary = ink,
                background = Color(0xFF201713), surface = Color(0xFF30231D),
                onSurface = Color(0xFFF2DFBA), onBackground = Color(0xFFF2DFBA))) {
                ClockScreen(vm)
            }
        }
    }
}

@Composable
private fun ClockScreen(vm: ClockViewModel) {
    var adding by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    var about by rememberSaveable { mutableStateOf(false) }
    val people = vm.state.people
    Surface(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF181410), Color(0xFF39281E), Color(0xFF1D1713))))) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("ARCANE CLOCK", color = gold, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, letterSpacing = 3.sp, fontSize = 23.sp)
                        Text("Die magische Familienuhr", color = gold.copy(alpha = .8f), fontFamily = FontFamily.Serif)
                    }
                    TextButton(onClick = { about = true }) { Text("Info") }
                }
                Spacer(Modifier.height(16.dp))
                ClockDial(people, Modifier.widthIn(max = 520.dp).fillMaxWidth().aspectRatio(1f))
                Spacer(Modifier.height(8.dp))
                Text("✦  Manuell gesetzte Zustände  ✦", color = gold, fontSize = 13.sp)
                Text("Keine Live-Ortung", color = gold.copy(alpha = .7f), fontSize = 12.sp)
                vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(8.dp)) }
                Spacer(Modifier.height(16.dp))
                if (people.isEmpty()) Text("Füge eine Person hinzu, um ihren magischen Zeiger zu beschwören.", color = gold, modifier = Modifier.padding(8.dp))
                people.forEach { person ->
                    key(person.id) {
                        var expanded by remember { mutableStateOf(false) }
                        Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Canvas(Modifier.size(12.dp)) { drawCircle(colors[person.color]) }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(person.name, fontWeight = FontWeight.Bold)
                                    Box {
                                        TextButton(onClick = { expanded = true }, enabled = vm.available) {
                                            Text("${person.place.glyph}  ${person.place.label}  ▾")
                                        }
                                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                            Place.entries.forEach { place ->
                                                DropdownMenuItem(text = { Text("${place.glyph}  ${place.label}") }, onClick = {
                                                    expanded = false; vm.send(ClockEvent.Move(person.id, place))
                                                })
                                            }
                                        }
                                    }
                                }
                                TextButton(onClick = { editing = person.id }, enabled = vm.available) { Text("Name") }
                                TextButton(onClick = { removing = person.id }, enabled = vm.available) { Text("−", fontSize = 23.sp) }
                            }
                        }
                    }
                }
                Button(onClick = { adding = true }, enabled = vm.available && people.size < MAX_PEOPLE, modifier = Modifier.padding(top = 12.dp)) {
                    Text("＋ Person hinzufügen")
                }
                if (people.size >= MAX_PEOPLE) Text("Maximal acht Zeiger", color = gold, fontSize = 12.sp)
            }
        }
    }
    if (adding) NameDialog("Person hinzufügen", "", { adding = false }) { vm.add(it); adding = false }
    people.firstOrNull { it.id == editing }?.let { person ->
        NameDialog("Name ändern", person.name, { editing = null }) { vm.send(ClockEvent.Rename(person.id, it)); editing = null }
    }
    people.firstOrNull { it.id == removing }?.let { person ->
        AlertDialog(onDismissRequest = { removing = null }, title = { Text("Zeiger entfernen?") },
            text = { Text("${person.name} wird von dieser Uhr entfernt.") },
            confirmButton = { TextButton(onClick = { vm.send(ClockEvent.Remove(person.id)); removing = null }) { Text("Entfernen") } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Abbrechen") } })
    }
    if (about) AboutDialog { about = false }
}

@Composable
private fun NameDialog(title: String, initial: String, close: () -> Unit, save: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(onDismissRequest = close, title = { Text(title) },
        text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true,
            label = { Text("Name (max. 20 Zeichen)") }, isError = name.length > 20) },
        confirmButton = { TextButton(enabled = name.trim().isNotEmpty() && name.trim().length <= 20, onClick = { save(name.trim()) }) { Text("Speichern") } },
        dismissButton = { TextButton(onClick = close) { Text("Abbrechen") } })
}

@Composable
private fun AboutDialog(close: () -> Unit) {
    val context = LocalContext.current
    val info = listOf("Arcane Clock", "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
        "App-ID: ${BuildConfig.APPLICATION_ID}", "Variante: ${BuildConfig.BUILD_TYPE}",
        "Commit: ${BuildConfig.SOURCE_SHA.ifBlank { "unbekannt" }}", "Ref: ${BuildConfig.SOURCE_REF.ifBlank { "unbekannt" }}",
        "CI: ${BuildConfig.CI_RUN.ifBlank { "unbekannt" }} / ${BuildConfig.CI_ATTEMPT.ifBlank { "unbekannt" }}",
        if (BuildConfig.STABLE_TRACK) "Stabiler Entwicklungs-Kanal" else "Vorschau – keine garantierte Update-Kompatibilität", "Nur lokale, manuell gesetzte Daten.")
        .joinToString("\n")
    AlertDialog(onDismissRequest = close, title = { Text("Über Arcane Clock") },
        text = { Text(info) }, confirmButton = { TextButton(onClick = close) { Text("Schließen") } },
        dismissButton = { TextButton(onClick = {
            (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Build info", info))
        }) { Text("Build-Info kopieren") } })
}

@Composable
private fun ClockDial(people: List<Person>, modifier: Modifier) {
    val angles = people.map { person ->
        key(person.id) {
            val group = people.filter { it.place == person.place }
            val raw = handAngle(person.place, group.indexOf(person), group.size)
            var target by remember { mutableFloatStateOf(raw) }
            LaunchedEffect(raw) { target = nearestAngle(target, raw) }
            animateFloatAsState(target, tween(900), label = "hand").value
        }
    }
    val description = if (people.isEmpty()) "Magische Uhr ohne Zeiger" else people.joinToString { "${it.name}: ${it.place.label}" }
    Canvas(modifier.testTag("clock-dial").semantics { contentDescription = description }) {
        val r = size.minDimension / 2f
        val c = center
        fun point(angle: Float, radius: Float): Offset {
            val a = angle * PI / 180
            return c + Offset((sin(a) * radius).toFloat(), (-cos(a) * radius).toFloat())
        }
        drawCircle(Brush.radialGradient(listOf(Color(0xFF76513A), Color(0xFF26170F)), c, r), r * .99f)
        drawCircle(Brush.linearGradient(listOf(Color(0xFF735022), Color(0xFFF1D8A1), Color(0xFF8A612D), Color(0xFFD8B574))), r * .93f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFF6E5B8), Color(0xFFC1A168)), c, r * .88f), r * .885f)
        drawCircle(ink.copy(alpha = .55f), r * .855f, style = Stroke(r * .008f))
        drawCircle(ink.copy(alpha = .35f), r * .56f, style = Stroke(r * .005f))
        repeat(64) { i ->
            val angle = i * 360f / 64
            drawLine(ink.copy(alpha = .45f), point(angle, r * .83f), point(angle, r * (if (i % 8 == 0) .79f else .815f)), r * .004f)
        }
        repeat(8) { i ->
            val a = i * 45f + 22.5f
            drawLine(ink.copy(alpha = .35f), point(a, r * .58f), point(a, r * .84f), r * .006f)
            val p = point(a, r * .95f)
            drawCircle(gold, r * .012f, p)
        }
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = ink.toArgb(); textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.BOLD)
        }
        drawIntoCanvas { canvas ->
            Place.entries.forEach { place ->
                val a = place.ordinal * 45f
                val p = point(a, r * .72f)
                paint.textSize = r * .068f
                canvas.nativeCanvas.drawText(place.label, p.x, p.y - r * .023f, paint)
                paint.textSize = r * .085f
                canvas.nativeCanvas.drawText(place.glyph, p.x, p.y + r * .075f, paint)
            }
        }
        people.forEachIndexed { index, person ->
            val angle = angles[index]
            rotate(angle, c) {
                val length = r * .58f
                val w = r * .025f
                val tip = c.y - length
                val path = Path().apply {
                    moveTo(c.x, tip); lineTo(c.x + w * 2, tip + r * .10f)
                    lineTo(c.x + w, tip + r * .10f); lineTo(c.x + w, c.y + r * .09f)
                    lineTo(c.x - w, c.y + r * .09f); lineTo(c.x - w, tip + r * .10f)
                    lineTo(c.x - w * 2, tip + r * .10f); close()
                }
                drawPath(path, colors[person.color])
                drawPath(path, gold, style = Stroke(r * .006f))
                drawIntoCanvas { canvas ->
                    val native = canvas.nativeCanvas
                    paint.color = Color(0xFFFFE9C0).toArgb()
                    paint.textSize = r * .047f
                    val y = c.y - length * .53f
                    val maxWidth = length * .69f
                    val measured = paint.measureText(person.name)
                    if (measured > maxWidth) paint.textSize *= maxWidth / measured
                    native.save()
                    native.rotate(if (((angle % 360 + 360) % 360) in 90f..270f) 90f else -90f, c.x, y)
                    native.drawText(person.name, c.x, y - (paint.ascent() + paint.descent()) / 2, paint)
                    native.restore()
                }
            }
        }
        drawCircle(ink, r * .075f)
        drawCircle(Brush.radialGradient(listOf(gold, Color(0xFF89602D)), c, r * .067f), r * .067f)
        drawCircle(ink, r * .018f)
    }
}
