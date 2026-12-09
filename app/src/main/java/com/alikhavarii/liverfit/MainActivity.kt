package com.alikhavarii.liverfit

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.alikhavarii.liverfit.reminders.MealReminderScheduler
import com.alikhavarii.liverfit.data.LiverFitDatabase
import com.alikhavarii.liverfit.data.WeightEntry
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.TextUnit

private val Forest = Color(0xFF66D6B2)
private val Mint = Color(0xFF1D3A30)
private val Page = Color(0xFF0B1210)
private val Ink = Color(0xFFE7F2ED)
private val Muted = Color(0xFF9AAFA5)
private val Orange = Color(0xFFE9A45B)

class MainActivity : ComponentActivity() {
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) MealReminderScheduler.schedule(this)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            MealReminderScheduler.schedule(this)
        }
        setContent { LiverFitApp() }
    }
}

@Composable
fun LiverFitApp() {
    var tab by remember { mutableStateOf(0) }
    var water by remember { mutableIntStateOf(4) }
    var weight by remember { mutableStateOf("") }
    var heightInput by remember { mutableStateOf("180") }
    var startWeightInput by remember { mutableStateOf("115") }
    var goalWeightInput by remember { mutableStateOf("105") }
    var profileMessage by remember { mutableStateOf<String?>(null) }
    var checked by remember { mutableStateOf(setOf<Int>()) }
    var dailyLoaded by remember { mutableStateOf(false) }
    val dayKey = remember { java.time.LocalDate.now().toString() }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val dao = remember(context) { LiverFitDatabase.get(context).dao() }
    val preferences = remember(context) { context.getSharedPreferences("liverfit_profile", android.content.Context.MODE_PRIVATE) }
    LaunchedEffect(preferences) {
        heightInput = preferences.getString("height", "180") ?: "180"
        startWeightInput = preferences.getString("start_weight", "115") ?: "115"
        goalWeightInput = preferences.getString("goal_weight", "105") ?: "105"
    }
    val weights by dao.observeWeights().collectAsState(initial = emptyList())
    LaunchedEffect(dayKey) {
        val saved = dao.getDay(dayKey)
        water = saved?.waterGlasses ?: 0
        checked = saved?.completedMeals?.split(",")?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()
        dailyLoaded = true
    }
    fun saveDaily(newWater: Int = water, newChecked: Set<Int> = checked) {
        water = newWater.coerceIn(0, 20)
        checked = newChecked
        if (dailyLoaded) scope.launch {
            dao.saveDay(com.alikhavarii.liverfit.data.DailyState(dayKey, water, checked.sorted().joinToString(",")))
        }
    }
    val meals = remember { listOf(
        Triple("صبحانه", "تخم‌مرغ یا پنیر کم‌چرب، نان سبوس‌دار و سبزیجات", "۰۸:۰۰"),
        Triple("ناهار", "مرغ، ماهی یا حبوبات با سبزیجات و برنج کنترل‌شده", "۱۳:۳۰"),
        Triple("میان‌وعده", "یک میوه و چند عدد مغز بدون نمک", "۱۶:۳۰"),
        Triple("شام", "پروتئین کم‌چرب و سبزیجات", "۲۰:۰۰")
    ) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = darkColorScheme(primary = Forest, secondary = Color(0xFFFFB86B), background = Page, surface = Color(0xFF14211D), onSurface = Ink, onBackground = Ink, surfaceVariant = Color(0xFF1B2B25), onSurfaceVariant = Muted, outline = Color(0xFF385247))
        ) {
            Scaffold(
                containerColor = Page,
                bottomBar = {
                    NavigationBar(containerColor = Color(0xFF14211D), tonalElevation = 8.dp) {
                        listOf(Icons.Default.Home, Icons.Default.Restaurant, Icons.Default.MonitorWeight, Icons.Default.Insights, Icons.Default.Person).forEachIndexed { i, icon ->
                            NavigationBarItem(
                                selected = tab == i,
                                onClick = { tab = i },
                                icon = { Icon(icon, contentDescription = null) },
                                label = { Text(listOf("خانه", "تغذیه", "وزن", "گزارش", "پروفایل")[i], fontSize = 10.sp) }
                            )
                        }
                    }
                }
            ) { padding ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "header") { Header(goalWeightInput, heightInput, weights.firstOrNull()?.kilograms) }
                    when (tab) {
                        0 -> {
                            item { QuickStats(weights.firstOrNull()?.kilograms?.let { "%.1f".format(java.util.Locale.US, it) } ?: "—", water, checked.size) { saveDaily(newWater = water + 1) } }
                            item { SectionTitle("برنامه امروز", "چهارشنبه، ۱۸ آذر") }
                            item {
                                CardBlock {
                                    meals.forEachIndexed { i, meal ->
                                        MealRow(meal.first, meal.second, meal.third, i in checked) {
                                            saveDaily(newChecked = if (i in checked) checked - i else checked + i)
                                        }
                                        if (i != meals.lastIndex) HorizontalDivider(color = Page)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text("پیشرفت وعده‌ها: ${checked.size} از ۴", color = Muted, fontSize = 12.sp)
                                    LinearProgressIndicator(progress = { checked.size / 4f }, modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape), color = Forest, trackColor = Mint)
                                }
                            }
                            item { SectionTitle("روند وزن", "هدف اولیه: ۱۰۵ کیلوگرم") }
                            item { WeightChart(weights) }
                            item { SectionTitle("عادت‌های امروز", "قدم‌های کوچک، نتیجه ماندگار") }
                            item(key = "habits") { HabitCards(water) { saveDaily(newWater = water + 1) } }
                        }
                        1 -> {
                            item { SectionTitle("برنامه تغذیه", "وعده‌ها را ثبت کن") }
                            item { CardBlock { meals.forEachIndexed { i, m -> MealRow(m.first, m.second, m.third, i in checked) { saveDaily(newChecked = if (i in checked) checked - i else checked + i) } } } }
                            item { TipCard("اصل مهم تغذیه", "بشقاب را با سبزیجات پُر کن، پروتئین کم‌چرب انتخاب کن و سهم برنج یا نان را کنترل کن.") }
                        }
                        2 -> {
                            item { SectionTitle("ثبت وزن", "هفته‌ای یک‌بار، در شرایط مشابه") }
                            item { CardBlock {
                                Text("وزن امروز (کیلوگرم)", color = Muted)
                                OutlinedTextField(value = weight, onValueChange = { weight = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, leadingIcon = { Icon(Icons.Default.MonitorWeight, null) })
                                Button(onClick = { weight.replace(',', '.').toDoubleOrNull()?.takeIf { it in 30.0..300.0 }?.let { value -> scope.launch { dao.insertWeight(WeightEntry(kilograms = value)) } } }, modifier = Modifier.fillMaxWidth()) { Text("ثبت وزن") }
                            } }
                            item { WeightChart(weights) }
                        }
                        3 -> { item { SectionTitle("گزارش پیشرفت", "نگاهی به روندت") }; item { WeightChart(weights) }; item { QuickStats(weights.firstOrNull()?.kilograms?.let { "%.1f".format(java.util.Locale.US, it) } ?: "—", water, checked.size) { saveDaily(newWater = water + 1) } } }
                        else -> {
                            item { SectionTitle("پروفایل من", "اطلاعات پایه و هدف‌ها") }
                            item { CardBlock {
 Text("اطلاعات پایه", color = Ink, fontWeight = FontWeight.Bold)
 OutlinedTextField(value = heightInput, onValueChange = { heightInput = it }, label = { Text("قد (سانتی‌متر)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
 OutlinedTextField(value = startWeightInput, onValueChange = { startWeightInput = it }, label = { Text("وزن شروع (کیلوگرم)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
 OutlinedTextField(value = goalWeightInput, onValueChange = { goalWeightInput = it }, label = { Text("وزن هدف (کیلوگرم)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
 Button(onClick = {
  val h = heightInput.replace(',', '.').toDoubleOrNull()
  val start = startWeightInput.replace(',', '.').toDoubleOrNull()
  val goal = goalWeightInput.replace(',', '.').toDoubleOrNull()
  if (h == null || h !in 100.0..230.0 || start == null || start !in 30.0..300.0 || goal == null || goal !in 30.0..300.0) profileMessage = "اطلاعات واردشده معتبر نیست."
  else { preferences.edit().putString("height", heightInput).putString("start_weight", startWeightInput).putString("goal_weight", goalWeightInput).apply(); profileMessage = "پروفایل ذخیره شد." }
 }, modifier = Modifier.fillMaxWidth()) { Text("ذخیره پروفایل") }
 profileMessage?.let { Text(it, color = Forest, fontSize = 12.sp) }
 ProfileLine("تمرکز", "تغذیه متعادل و پیگیری سلامت")
} }
                            item { TipCard("یادآوری پزشکی", "این برنامه جایگزین پزشک نیست. با توجه به آنزیم‌های کبدی بالا، پیگیری متخصص کبد ضروری است.") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(goal: String, height: String, currentWeight: Double?) {
    Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFF0D4036), Forest)), RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)).padding(horizontal = 22.dp, vertical = 26.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🌿", fontSize = 28.sp)
                Spacer(Modifier.width(8.dp))
                Text("LiverFit", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Icon(Icons.Default.NotificationsNone, null, tint = Color.White)
            }
            Text("سلام، امروز برای سلامتی‌ات چه قدمی برمی‌داری؟", color = Color(0xFFD8EEE5), fontSize = 14.sp)
            Text("پیوسته، نه بی‌نقص.", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HeaderMetric("وزن فعلی", currentWeight?.let { "%.1f".format(java.util.Locale.US, it) } ?: "—", "kg", Modifier.weight(1f))
                HeaderMetric("هدف", goal, "kg", Modifier.weight(1f))
                HeaderMetric("قد", height, "cm", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HeaderMetric(label: String, value: String, unit: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = .12f)).padding(12.dp)) {
        Text(label, color = Color(0xFFC5DDD4), fontSize = 11.sp)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(4.dp))
            Text(unit, color = Color(0xFFD8EEE5), fontSize = 10.sp)
        }
    }
}

@Composable
private fun QuickStats(weight: String, water: Int, mealCount: Int, onWater: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatCard("آب امروز", "$water / ۸", "لیوان", Icons.Default.WaterDrop, Modifier.weight(1f), onWater)
        StatCard("وزن فعلی", weight, "کیلوگرم", Icons.Default.MonitorWeight, Modifier.weight(1f)) {}
        StatCard("وعده‌ها", "$mealCount / ۴", "ثبت‌شده", Icons.Default.Restaurant, Modifier.weight(1f)) {}
    }
}

@Composable
private fun StatCard(title: String, value: String, unit: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, action: () -> Unit) {
    Card(modifier.clickable { action() }, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF14211D)), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(icon, null, tint = Color(0xFF4E9B82), modifier = Modifier.size(20.dp))
            Text(title, color = Muted, fontSize = 10.sp)
            Text(value, color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(unit, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
        Text("مشاهده همه", color = Forest, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun CardBlock(content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF14211D)), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun MealRow(title: String, description: String, time: String, done: Boolean, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onToggle() }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = done, onCheckedChange = { onToggle() }, colors = CheckboxDefaults.colors(checkedColor = Forest))
        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(description, color = Muted, fontSize = 11.sp, lineHeight = 17.sp)
        }
        Text(time, color = Forest, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
private fun WeightChart(weights: List<WeightEntry>) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF14211D))) {
        Column(Modifier.padding(18.dp)) {
            Text("روند کاهش وزن", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(if (weights.isEmpty()) "با ثبت حداقل دو وزن، روند واقعی نمایش داده می‌شود" else "${weights.size} ثبت وزن", color = Muted, fontSize = 10.sp)
            Spacer(Modifier.height(18.dp))
            if (weights.size >= 2) {
                Canvas(Modifier.fillMaxWidth().height(130.dp)) {
                    val points = weights.take(8).reversed().map { it.kilograms }
                    val low = (points.minOrNull() ?: 0.0) - 1.0
                    val range = ((points.maxOrNull() ?: 1.0) - low + 1.0).coerceAtLeast(1.0)
                    val path = Path()
                    points.forEachIndexed { i, value ->
                        val x = size.width * i / (points.size - 1)
                        val y = size.height * (1f - ((value - low) / range).toFloat())
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        drawCircle(Forest, 5.dp.toPx(), Offset(x, y))
                    }
                    drawPath(path, Forest, style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
                }
            } else {
                Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                    Text(if (weights.isEmpty()) "هنوز وزنی ثبت نشده" else "برای نمودار حداقل دو ثبت لازم است", color = Muted)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("شروع", "هفته ۲", "هفته ۴", "امروز").forEach { Text(it, color = Muted, fontSize = 10.sp) }
            }
        }
    }
}

@Composable
private fun HabitCards(water: Int, onWater: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Habit("آب کافی", "$water لیوان از ۸", Icons.Default.WaterDrop, Modifier.weight(1f), onWater)
        Habit("تحرک", "۲۰ دقیقه پیاده‌روی", Icons.Default.DirectionsWalk, Modifier.weight(1f)) {}
    }
}

@Composable
private fun Habit(title: String, desc: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier.clickable { onClick() }, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Mint)) {
        Column(Modifier.padding(14.dp)) {
            Icon(icon, null, tint = Forest)
            Spacer(Modifier.height(8.dp))
            Text(title, color = Ink, fontWeight = FontWeight.Bold)
            Text(desc, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun TipCard(title: String, body: String) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF33291F))) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Default.Lightbulb, null, tint = Orange)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, color = Color(0xFFFFD6A8), fontWeight = FontWeight.Bold)
                Text(body, color = Color(0xFFE4CDB5), fontSize = 12.sp, lineHeight = 19.sp)
            }
        }
    }
}

@Composable
private fun ProfileLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Muted)
        Text(value, color = Ink, fontWeight = FontWeight.SemiBold)
    }
}
