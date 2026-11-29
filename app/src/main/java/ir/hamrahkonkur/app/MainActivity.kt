package ir.hamrahkonkur.app

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

private val Ink = Color(0xFF17152B)
private val Purple = Color(0xFF7656D8)
private val Lavender = Color(0xFFEDE8FF)
private val Surface = Color(0xFFF7F6FB)

class MainActivity : ComponentActivity() {
    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createStudyChannel()
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent { HamrahApp(this) }
    }
    private fun createStudyChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(
            "study_reminders", "یادآوری‌های مطالعه", NotificationManager.IMPORTANCE_HIGH
        ).apply { description = "یادآوری شروع مطالعه و استراحت" })
    }
}

data class StudyTask(val title: String, val time: String, val duration: String, val done: Boolean = false)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HamrahApp(context: Context) {
    var selected by remember { mutableStateOf(0) }
    var tasks by remember {
        mutableStateOf(listOf(
            StudyTask("بیدار شدن و صبحانه", "07:00", "۳۰ دقیقه"),
            StudyTask("ریاضی", "08:00", "۹۰ دقیقه"),
            StudyTask("استراحت", "09:30", "۳۰ دقیقه"),
            StudyTask("دانش فنی", "10:00", "۹۰ دقیقه"),
            StudyTask("برنامه‌نویسی", "14:00", "۱۲۰ دقیقه"),
            StudyTask("مرور مطالب امروز", "16:30", "۴۵ دقیقه")
        ))
    }
    Scaffold(
        containerColor = Surface,
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                listOf("خانه", "برنامه", "تمرکز", "گزارش").forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = selected == index,
                        onClick = { selected = index },
                        icon = {
                            Icon(when(index) {
                                0 -> Icons.Default.Home
                                1 -> Icons.Default.CalendarMonth
                                2 -> Icons.Default.Timer
                                else -> Icons.Default.Insights
                            }, contentDescription = label)
                        },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { padding ->
        when (selected) {
            0 -> HomeScreen(tasks, padding) { selected = 1 }
            1 -> PlanScreen(tasks, padding,
                onToggle = { item -> tasks = tasks.map { if (it == item) it.copy(done = !it.done) else it } },
                onAlarm = { item -> scheduleAlarm(context, item.time, item.title) })
            2 -> FocusScreen(padding)
            else -> ReportScreen(tasks, padding)
        }
    }
}

@Composable
fun HomeScreen(tasks: List<StudyTask>, padding: PaddingValues, openPlan: () -> Unit) {
    val completed = tasks.count { it.done }
    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Text("همراه کنکور", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text("امروز برای پیشرفتت یک قدم بردار 🌱", color = Color.Gray)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Ink), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("برنامه امروز", color = Color.White.copy(alpha = .8f))
                    Text("$completed از ${tasks.size} کار انجام شده", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(
                        progress = { if (tasks.isEmpty()) 0f else completed.toFloat()/tasks.size },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = Color(0xFFBBA8FF),
                        trackColor = Color.White.copy(alpha = .2f)
                    )
                    Button(onClick = openPlan, colors = ButtonDefaults.buttonColors(containerColor = Purple)) {
                        Text("مشاهده برنامه روزانه")
                    }
                }
            }
        }
        item { Text("دسترسی سریع", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickTile("برنامه‌ریزی هوشمند", Icons.Default.AutoAwesome, Modifier.weight(1f))
                QuickTile("تایمر تمرکز", Icons.Default.Timer, Modifier.weight(1f))
            }
        }
        item { Text("کارهای پیش رو", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink) }
        items(tasks.filter { !it.done }.take(3)) { task ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(task.time, color = Purple, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(14.dp))
                    Text(task.title, color = Ink, modifier = Modifier.weight(1f))
                    Text(task.duration, color = Color.Gray, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun QuickTile(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Lavender), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = Purple)
            Text(title, color = Ink, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun PlanScreen(tasks: List<StudyTask>, padding: PaddingValues, onToggle: (StudyTask) -> Unit, onAlarm: (StudyTask) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("برنامه روزانه", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text("برنامه پیشنهادی قابل ویرایش", color = Color.Gray)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Lavender)) {
                Column(Modifier.padding(16.dp)) {
                    Text("✨ پیشنهاد هوشمند", color = Purple, fontWeight = FontWeight.Bold)
                    Text("برای برنامه دقیق‌تر، ساعت بیداری، زمان آزاد، درس‌ها و هدف هفتگی‌ات را در نسخه تکمیلی وارد کن.")
                }
            }
        }
        items(tasks) { task ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = task.done, onCheckedChange = { onToggle(task) })
                    Column(Modifier.weight(1f)) {
                        Text(task.title, color = Ink, fontWeight = FontWeight.SemiBold)
                        Text("${task.time}  •  ${task.duration}", color = Color.Gray, fontSize = 12.sp)
                    }
                    IconButton(onClick = { onAlarm(task) }) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = "یادآوری", tint = Purple)
                    }
                }
            }
        }
    }
}

@Composable
fun FocusScreen(padding: PaddingValues) {
    var minutes by remember { mutableIntStateOf(25) }
    var seconds by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    LaunchedEffect(running) {
        while (running) {
            kotlinx.coroutines.delay(1000)
            if (seconds == 0 && minutes == 0) running = false
            else if (seconds == 0) { minutes--; seconds = 59 } else seconds--
        }
    }
    Column(Modifier.fillMaxSize().padding(padding).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("زمان تمرکز", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(28.dp))
        Text(String.format("%02d:%02d", minutes, seconds), fontSize = 64.sp, color = Purple, fontWeight = FontWeight.Bold)
        Text("روی یک کار تمرکز کن؛ بقیه چیزها منتظر می‌مانند.", color = Color.Gray)
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { running = !running }, colors = ButtonDefaults.buttonColors(containerColor = Purple)) {
                Text(if (running) "توقف" else "شروع")
            }
            OutlinedButton(onClick = { running = false; minutes = 25; seconds = 0 }) { Text("شروع مجدد") }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = minutes == 25, onClick = { running = false; minutes = 25; seconds = 0 }, label = { Text("۲۵ دقیقه") })
            FilterChip(selected = minutes == 50, onClick = { running = false; minutes = 50; seconds = 0 }, label = { Text("۵۰ دقیقه") })
        }
    }
}

@Composable
fun ReportScreen(tasks: List<StudyTask>, padding: PaddingValues) {
    val done = tasks.count { it.done }
    Column(Modifier.fillMaxSize().padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("گزارش پیشرفت", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("کارهای تکمیل‌شده", color = Color.Gray)
                Text("$done / ${tasks.size}", color = Purple, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                LinearProgressIndicator(
                    progress = { if (tasks.isEmpty()) 0f else done.toFloat()/tasks.size },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = Purple
                )
            }
        }
        Text("در نسخه بعدی، آمار ساعات مطالعه، روند هفتگی و میزان پایبندی به برنامه اضافه می‌شود.", color = Color.Gray)
    }
}

private fun scheduleAlarm(context: Context, time: String, title: String) {
    val parts = time.split(":")
    if (parts.size != 2) return
    val calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, parts[0].toInt())
        set(Calendar.MINUTE, parts[1].toInt())
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
    }
    val intent = Intent(context, StudyAlarmReceiver::class.java).putExtra("title", "زمان مطالعه: $title")
    val pending = PendingIntent.getBroadcast(context, time.hashCode(), intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    if (Build.VERSION.SDK_INT < 31 || manager.canScheduleExactAlarms()) {
        manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pending)
    } else {
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pending)
    }
}

class StudyAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val notification = android.app.Notification.Builder(context, "study_reminders")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("همراه کنکور")
            .setContentText(intent.getStringExtra("title") ?: "زمان مطالعه فرا رسیده است")
            .setAutoCancel(true).build()
        manager.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // نسخه تکمیلی، یادآوری‌های ذخیره‌شده را پس از راه‌اندازی مجدد گوشی بازیابی می‌کند.
    }
}
