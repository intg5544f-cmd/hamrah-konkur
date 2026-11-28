package ir.konkur.coach

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.temporal.ChronoUnit

fun String.fa() = map { if (it in '0'..'9') '۰' + (it - '0') else it }.joinToString("")
fun Int.fa() = toString().fa()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme { Surface(Modifier.fillMaxSize()) { App() } }
            }
        }
    }
}

@Composable
fun App() {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("coach", Context.MODE_PRIVATE) }
    var ready by remember { mutableStateOf(prefs.getBoolean("ready", false)) }
    if (!ready) Onboarding(prefs) { ready = true } else Home(prefs) { ready = false }
}

@Composable
fun Onboarding(prefs: android.content.SharedPreferences, done: () -> Unit) {
    var hours by remember { mutableStateOf("5") }
    var days by remember { mutableStateOf("200") }
    val levels = remember { mutableStateListOf(*Array(SUBJECTS.size) { 1 }) }
    val names = listOf("ضعیف", "متوسط", "قوی")
    LazyColumn(Modifier.fillMaxSize().padding(20.dp).statusBarsPadding()) {
        item {
            Text("خوش آمدی 👋", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("چند سؤال کوتاه تا برنامه‌ات ساخته شود", Modifier.padding(bottom = 16.dp))
            OutlinedTextField(hours, { hours = it.filter(Char::isDigit).take(2) },
                label = { Text("ساعت مطالعهٔ روزانه") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(days, { days = it.filter(Char::isDigit).take(3) },
                label = { Text("چند روز تا کنکور مانده؟") }, modifier = Modifier.fillMaxWidth())
            Text("سطح خودت در هر درس (برای تغییر لمس کن)", Modifier.padding(top = 16.dp, bottom = 8.dp))
        }
        itemsIndexed(SUBJECTS) { i, s ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(s.name, Modifier.weight(1f))
                FilledTonalButton({ levels[i] = (levels[i] + 1) % 3 }) { Text(names[levels[i]]) }
            }
        }
        item {
            Button({
                prefs.edit()
                    .putInt("hours", (hours.toIntOrNull() ?: 5).coerceIn(1, 16))
                    .putString("exam", LocalDate.now().plusDays((days.toLongOrNull() ?: 200)).toString())
                    .putString("levels", levels.joinToString(","))
                    .putBoolean("ready", true).apply()
                done()
            }, Modifier.fillMaxWidth().padding(top = 16.dp)) { Text("ساخت برنامه") }
        }
    }
}

@Composable
fun Home(prefs: android.content.SharedPreferences, reset: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    Scaffold(bottomBar = {
        NavigationBar {
            NavigationBarItem(tab == 0, { tab = 0 }, { Text("📅") }, label = { Text("امروز") })
            NavigationBarItem(tab == 1, { tab = 1 }, { Text("⏱") }, label = { Text("تمرکز") })
        }
    }) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            if (tab == 0) Today(prefs, reset) else FocusTimer()
        }
    }
}

@Composable
fun Today(prefs: android.content.SharedPreferences, reset: () -> Unit) {
    val hours = prefs.getInt("hours", 5)
    val exam = LocalDate.parse(prefs.getString("exam", LocalDate.now().toString()))
    val left = ChronoUnit.DAYS.between(LocalDate.now(), exam).toInt().coerceAtLeast(0)
    val levels = (prefs.getString("levels", "") ?: "").split(",").mapNotNull { it.toIntOrNull() }
        .let { if (it.size == SUBJECTS.size) it else List(SUBJECTS.size) { 1 } }
    val blocks = remember { Planner.plan(hours * 60, levels, left) }
    val key = "done_" + LocalDate.now()
    val done = remember { mutableStateListOf(*((prefs.getString(key, "") ?: "").split(",")
        .mapNotNull { it.toIntOrNull() }.toTypedArray())) }
    val doneMin = done.sumOf { blocks.getOrNull(it)?.minutes ?: 0 }
    val total = blocks.sumOf { it.minutes }.coerceAtLeast(1)

    LazyColumn(Modifier.fillMaxSize().padding(20.dp).statusBarsPadding()) {
        item {
            Text("${left.fa()} روز تا کنکور", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("پیشرفت امروز: ${(doneMin * 100 / total).fa()}٪", Modifier.padding(top = 4.dp))
            LinearProgressIndicator(progress = { doneMin / total.toFloat() },
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
        }
        itemsIndexed(blocks) { i, b ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(i in done, {
                        if (it) done.add(i) else done.remove(i)
                        prefs.edit().putString(key, done.joinToString(",")).apply()
                    })
                    Column(Modifier.weight(1f)) { Text(b.title); Text("${b.minutes.fa()} دقیقه", fontSize = 12.sp) }
                }
            }
        }
        item { TextButton(reset, Modifier.padding(top = 12.dp)) { Text("تغییر تنظیمات و ساخت دوبارهٔ برنامه") } }
    }
}

@Composable
fun FocusTimer() {
    var minutes by remember { mutableIntStateOf(25) }
    var left by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }
    LaunchedEffect(running) {
        while (running && left > 0) { delay(1000); left-- }
        if (left == 0) running = false
    }
    Column(Modifier.fillMaxSize().padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Text("%02d:%02d".format(left / 60, left % 60).fa(), fontSize = 72.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.padding(vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(25, 50).forEach { m ->
                FilterChip(minutes == m, { minutes = m; left = m * 60; running = false },
                    { Text("${m.fa()} دقیقه") })
            }
        }
        Button({ running = !running }) { Text(if (running) "توقف" else "شروع") }
        TextButton({ running = false; left = minutes * 60 }) { Text("از اول") }
    }
}
