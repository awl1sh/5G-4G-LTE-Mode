package com.ltenetwork.mode.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max
import kotlin.math.min

private val Purple = Color(0xFF5B5CE2)
private val Page = Color(0xFFF2F3F7)
private val Coral = Color(0xFFEF6A5B)
private const val API = "https://hajirobot.ir/v1/ltenetwork/api/v1/"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LTEHome(::openSystemPage) }
    }
    private fun openSystemPage(key: String) {
        val intent = when (key) {
            "network" -> Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS)
            "wifi" -> Intent(Settings.ACTION_WIFI_SETTINGS)
            "wireless" -> Intent(Settings.ACTION_WIRELESS_SETTINGS)
            "usage" -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            "battery" -> Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            "phone" -> Intent("android.intent.action.MAIN").setClassName("com.android.settings", "com.android.settings.RadioInfo")
            "notifications" -> Intent("android.settings.NOTIFICATION_HISTORY")
            "appinfo" -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(android.net.Uri.parse("package:$packageName"))
            "volte" -> Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS)
            else -> Intent(Settings.ACTION_SETTINGS)
        }
        try { startActivity(intent) } catch (_: Exception) {
            try { startActivity(Intent(Settings.ACTION_SETTINGS)) } catch (_: Exception) { }
        }
    }
}

private data class RemoteContent(val notice: String, val adTitle: String, val adBody: String, val adUrl: String, val latest: String, val minimum: String, val force: Boolean, val updateUrl: String, val updateMessage: String)

private fun versionAtLeast(current: String, required: String): Boolean {
    fun parts(s: String) = s.split(".").map { it.toIntOrNull() ?: 0 }
    val a = parts(current); val b = parts(required)
    for (i in 0 until max(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
        if (x != y) return x > y
    }
    return true
}

private fun fetchRemoteContent(): RemoteContent {
    fun get(path: String) = (URL(API + path).openConnection() as HttpURLConnection).run {
        connectTimeout = 7000; readTimeout = 7000; requestMethod = "GET"
        try { inputStream.bufferedReader().use { it.readText() } } finally { disconnect() }
    }
    var notice = ""; var adTitle = ""; var adBody = ""; var adUrl = ""
    var latest = "1.0.0"; var minimum = "1.0.0"; var force = false
    var updateUrl = "https://github.com/awl1sh/5G-4G-LTE-Mode/releases"
    var updateMessage = "نسخه جدید برنامه در دسترس است."
    try {
        val a = JSONObject(get("notices.php")).optJSONArray("items")
        if (a != null && a.length() > 0) {
            val x = a.getJSONObject(0); notice = x.optString("title") + "\n" + x.optString("body")
        }
    } catch (_: Exception) { }
    try {
        val a = JSONObject(get("ads.php")).optJSONArray("items")
        if (a != null && a.length() > 0) {
            val x = a.getJSONObject(0); adTitle = x.optString("title"); adBody = x.optString("body"); adUrl = x.optString("target_url")
        }
    } catch (_: Exception) { }
    try {
        val a = JSONObject(get("app-config.php")).optJSONObject("app")
        if (a != null) {
            latest = a.optString("latest_version", latest); minimum = a.optString("minimum_version", minimum)
            force = a.optBoolean("force_update", false); updateUrl = a.optString("update_url", updateUrl)
            updateMessage = a.optString("message", updateMessage)
        }
    } catch (_: Exception) { }
    return RemoteContent(notice, adTitle, adBody, adUrl, latest, minimum, force, updateUrl, updateMessage)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LTEHome(openPage: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selected by remember { mutableIntStateOf(1) }
    var menu by remember { mutableStateOf(false) }
    var remote by remember { mutableStateOf<RemoteContent?>(null) }
    var remoteError by remember { mutableStateOf(false) }
    var updateDialog by remember { mutableStateOf(false) }
    var network by remember { mutableStateOf(LiveNetworkInfo()) }
    var signalHistory by remember { mutableStateOf(listOf<Int>()) }
    var speedRunning by remember { mutableStateOf(false) }
    var speedError by remember { mutableStateOf("") }
    var speedResult by remember { mutableStateOf<SpeedTestResult?>(null) }
    var speedStatus by remember { mutableStateOf("برای بررسی سرعت اینترنت، تست را شروع کنید.") }
    var permissionsGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permissionsGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED &&
            (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
             ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED)
        network = readLiveNetwork(context)
    }
    LaunchedEffect(Unit) {
        remote = withContext(Dispatchers.IO) { fetchRemoteContent() }
        remoteError = remote == null
        remote?.let {
            updateDialog = it.force || !versionAtLeast(BuildConfig.VERSION_NAME, it.minimum) || !versionAtLeast(BuildConfig.VERSION_NAME, it.latest)
        }
    }
    LaunchedEffect(selected, permissionsGranted) {
        if (selected == 0 || selected == 1) {
            while (true) {
                if (permissionsGranted) {
                    val latest = withContext(Dispatchers.IO) { readLiveNetwork(context) }
                    network = latest
                    latest.signalDbm?.let { dbm -> signalHistory = (signalHistory + dbm).takeLast(40) }
                }
                delay(3000)
            }
        }
    }
    val titles = listOf("اطلاعات سیم‌کارت", "قدرت سیگنال", "تست سرعت", "سوئیچر 4G")
    MaterialTheme(colorScheme = lightColorScheme(primary = Purple, background = Page)) {
        Scaffold(
            containerColor = Page,
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(titles[selected], color = Color.White, fontWeight = FontWeight.Bold) },
                    navigationIcon = { IconButton(onClick = { menu = true }) { Icon(Icons.Default.Menu, null, tint = Color.White) } },
                    actions = { IconButton(onClick = { scope.launch { remote = withContext(Dispatchers.IO) { fetchRemoteContent() } } }) { Icon(Icons.Default.Refresh, null, tint = Color.White) } },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Purple)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    val icons = listOf(Icons.Default.SimCard, Icons.Default.SignalCellularAlt, Icons.Default.Speed, Icons.Default.SwapHoriz)
                    listOf("سیم‌کارت", "قدرت", "تست سرعت", "سوئیچر 4G").forEachIndexed { i, label ->
                        NavigationBarItem(selected = selected == i, onClick = { selected = i }, icon = { Icon(icons[i], null) }, label = { Text(label, fontSize = 10.sp) })
                    }
                }
            }
        ) { padding ->
            Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
                remote?.notice?.takeIf { it.isNotBlank() }?.let {
                    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFEDEEFF))) {
                        Text("اعلان\n$it", Modifier.padding(14.dp), color = Purple)
                    }
                }
                remote?.takeIf { it.adTitle.isNotBlank() || it.adBody.isNotBlank() }?.let { ad ->
                    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF5DF))) {
                        Column(Modifier.padding(14.dp)) {
                            Text(ad.adTitle, fontWeight = FontWeight.Bold, color = Color(0xFF704B00))
                            Text(ad.adBody, color = Color(0xFF704B00))
                            if (ad.adUrl.startsWith("https://")) TextButton(onClick = { try { context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(ad.adUrl))) } catch (_: Exception) { } }) { Text("مشاهده") }
                        }
                    }
                }
                when (selected) {
                    0 -> InfoPage(network, permissionsGranted, { permissionLauncher.launch(arrayOf(Manifest.permission.READ_PHONE_STATE, Manifest.permission.ACCESS_FINE_LOCATION)) }, openPage)
                    1 -> SignalPage(network, signalHistory, permissionsGranted) { permissionLauncher.launch(arrayOf(Manifest.permission.READ_PHONE_STATE, Manifest.permission.ACCESS_FINE_LOCATION)) }
                    2 -> SpeedPage(speedRunning, speedResult, speedError, speedStatus) {
                        speedRunning = true; speedError = ""; speedResult = null; speedStatus = "در حال اندازه‌گیری پینگ، دانلود و آپلود..."
                        scope.launch {
                            try {
                                speedResult = withContext(Dispatchers.IO) { RealSpeedTest.run() }
                                speedStatus = "تست با موفقیت انجام شد."
                            } catch (e: Exception) {
                                speedError = e.message ?: "خطا در تست سرعت"; speedStatus = "تست کامل نشد."
                            } finally { speedRunning = false }
                        }
                    }
                    else -> SwitchPage(openPage)
                }
                Text("5G/4G LTE Mode • v${BuildConfig.VERSION_NAME}", Modifier.fillMaxWidth().padding(20.dp), color = Color.Gray, fontSize = 12.sp)
            }
        }
        if (updateDialog) AlertDialog(
            onDismissRequest = { if (remote?.force != true) updateDialog = false },
            title = { Text(if (remote?.force == true || (remote != null && !versionAtLeast(BuildConfig.VERSION_NAME, remote!!.minimum))) "به‌روزرسانی ضروری" else "نسخه جدید در دسترس است") },
            text = { Text(remote?.updateMessage ?: "برای ادامه، نسخه جدید را نصب کنید.") },
            confirmButton = { TextButton(onClick = { try { context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(remote?.updateUrl ?: "https://github.com/awl1sh/5G-4G-LTE-Mode/releases"))) } catch (_: Exception) { } }) { Text("دریافت نسخه جدید") } },
            dismissButton = { if (remote?.force != true) TextButton(onClick = { updateDialog = false }) { Text("بعداً") } }
        )
        if (menu) AlertDialog(
            onDismissRequest = { menu = false },
            title = { Text("منوی برنامه") },
            text = { Column { titles.forEachIndexed { i, t -> TextButton(onClick = { selected = i; menu = false }) { Text(t) } }; TextButton(onClick = { menu = false; openPage("battery") }) { Text("اطلاعات باتری") }; TextButton(onClick = { menu = false; openPage("wifi") }) { Text("اطلاعات Wi‑Fi") }; TextButton(onClick = { menu = false; openPage("usage") }) { Text("آمار مصرف") } } },
            confirmButton = { TextButton(onClick = { menu = false }) { Text("بستن") } }
        )
    }
}

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.padding(18.dp), content = content)
    }
}

@Composable
private fun PermissionNotice(onGrant: () -> Unit) {
    Panel {
        Text("برای نمایش اطلاعات واقعی سیم‌کارت و قدرت سیگنال، مجوزهای تلفن و موقعیت مکانی لازم است.", fontSize = 15.sp)
        Button(onClick = onGrant, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) { Text("اعطای مجوز") }
    }
}

@Composable
private fun InfoPage(n: LiveNetworkInfo, granted: Boolean, onGrant: () -> Unit, open: (String) -> Unit) {
    if (!granted) PermissionNotice(onGrant)
    Panel {
        Text("اطلاعات سیم‌کارت و تلفن", color = Purple, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        InfoRow("اپراتور", n.carrier)
        InfoRow("وضعیت سیم‌کارت", n.simState)
        InfoRow("تعداد سیم‌کارت فعال", n.simSlots.size.toString())
        n.simSlots.forEachIndexed { index, sim -> InfoRow("سیم‌کارت ${index + 1}", sim.substringAfter(": ")) }
        InfoRow("نوع شبکه داده", n.networkType)
        InfoRow("وضعیت سرویس", n.service)
        InfoRow("رومینگ", if (n.roaming) "فعال" else "غیرفعال")
        InfoRow("مدل دستگاه", "${Build.MANUFACTURER} ${Build.MODEL}")
        InfoRow("نسخه اندروید", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        InfoRow("قدرت سیگنال", n.signalDbm?.let { "$it dBm" } ?: "در دسترس نیست")
        InfoRow("LTE RSRP", n.rsrp?.let { "$it dBm" } ?: "در دسترس نیست")
        InfoRow("LTE RSRQ", n.rsrq?.let { "$it dB" } ?: "در دسترس نیست")
        Text("شماره تلفن، IMEI و IMSI به دلایل حریم خصوصی و محدودیت‌های اندروید عمداً جمع‌آوری نمی‌شوند.", color = Color.Gray, fontSize = 12.sp)
        Action("تنظیمات سیم‌کارت و اپراتور", Icons.Default.SimCard) { open("network") }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color.DarkGray, fontSize = 14.sp)
        Text(value, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
    HorizontalDivider(color = Color(0xFFECECF1))
}

@Composable
private fun SignalPage(n: LiveNetworkInfo, history: List<Int>, granted: Boolean, onGrant: () -> Unit) {
    if (!granted) PermissionNotice(onGrant)
    Panel {
        Text("قدرت سیگنال", color = Purple, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        val dbm = n.signalDbm
        val score = dbm?.let { ((it + 120).toFloat() / 70f).coerceIn(0f, 1f) } ?: 0f
        Gauge(score, dbm?.toString() ?: "—", "dBm")
        Text(n.carrier + " • " + n.networkType, Modifier.align(Alignment.CenterHorizontally), fontSize = 16.sp)
        Text(if (dbm == null) "مقدار سیگنال توسط دستگاه ارائه نشده است." else signalQuality(dbm), Modifier.align(Alignment.CenterHorizontally), fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
    Panel {
        Text("نمودار تغییرات سیگنال", color = Purple, fontWeight = FontWeight.Bold)
        if (history.size > 1) SignalChart(history) else Text("در حال جمع‌آوری نمونه‌های واقعی سیگنال...", color = Color.Gray)
        InfoRow("RSRP", n.rsrp?.let { "$it dBm" } ?: "—")
        InfoRow("RSRQ", n.rsrq?.let { "$it dB" } ?: "—")
    }
}

private fun signalQuality(dbm: Int) = when {
    dbm >= -85 -> "عالی"
    dbm >= -100 -> "خوب"
    dbm >= -110 -> "متوسط"
    else -> "ضعیف"
}

@Composable
private fun Gauge(progress: Float, value: String, unit: String) {
    Box(Modifier.fillMaxWidth().height(260.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxWidth().height(250.dp).padding(horizontal = 26.dp)) {
            val stroke = 15.dp.toPx()
            val diameter = min(size.width, size.height * 1.5f) - stroke
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f + 20.dp.toPx())
            val arcSize = androidx.compose.ui.geometry.Size(diameter, diameter)
            drawArc(Color(0xFFE5E5F4), 135f, 270f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(Purple, 135f, 270f * progress, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            val angle = Math.toRadians((135f + 270f * progress).toDouble())
            val cx = topLeft.x + diameter / 2f; val cy = topLeft.y + diameter / 2f
            val radius = diameter * .34f
            val end = Offset(cx + kotlin.math.cos(angle).toFloat() * radius, cy + kotlin.math.sin(angle).toFloat() * radius)
            drawLine(Coral, Offset(cx, cy), end, strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(Purple, radius = 8.dp.toPx(), center = Offset(cx, cy))
        }
        Column(Modifier.align(Alignment.Center).padding(top = 42.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Text(unit, color = Color.Gray)
        }
    }
}

@Composable
private fun SignalChart(values: List<Int>) {
    Canvas(Modifier.fillMaxWidth().height(115.dp).padding(6.dp)) {
        val minValue = -125f; val maxValue = -45f
        val points = values.mapIndexed { i, v ->
            Offset(size.width * i / max(1, values.size - 1), size.height - ((v - minValue) / (maxValue - minValue)).coerceIn(0f, 1f) * size.height)
        }
        for (i in 0 until points.lastIndex) drawLine(Purple, points[i], points[i + 1], 3.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
private fun SpeedPage(running: Boolean, result: SpeedTestResult?, error: String, status: String, start: () -> Unit) {
    Panel {
        Text("تست سرعت اینترنت", color = Purple, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Gauge(result?.let { (it.downloadMbps / 100.0).toFloat().coerceIn(0f, 1f) } ?: 0f, result?.let { "%.1f".format(it.downloadMbps) } ?: "—", "Mbps")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Metric("آپلود", result?.let { "%.2f".format(it.uploadMbps) } ?: "—", "Mbps")
            Metric("دانلود", result?.let { "%.2f".format(it.downloadMbps) } ?: "—", "Mbps")
            Metric("پینگ", result?.let { it.pingMs.toString() } ?: "—", "ms")
        }
        Text(status, Modifier.padding(top = 16.dp).align(Alignment.CenterHorizontally))
        if (error.isNotBlank()) Text(error, color = Color(0xFFB3261E), fontSize = 13.sp)
        Button(onClick = start, enabled = !running, modifier = Modifier.fillMaxWidth().padding(top = 18.dp)) {
            if (running) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White) else Text("شروع تست")
        }
        Text("سرعت واقعی با سرور عمومی Cloudflare اندازه‌گیری می‌شود؛ نتایج به کیفیت شبکه و سرور بستگی دارد.", color = Color.Gray, fontSize = 11.sp, modifier = Modifier.padding(top = 10.dp))
    }
}
@Composable
private fun Metric(label: String, value: String, unit: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Purple, fontWeight = FontWeight.Bold)
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Text(unit, color = Color.Gray, fontSize = 11.sp)
    }
}

@Composable
private fun SwitchPage(open: (String) -> Unit) {
    Panel {
        Text("تنظیمات پیشرفته شبکه", color = Purple, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Text("میانبرهای تنظیمات سیستم برای تغییر حالت شبکه. انتخاب LTE Only یا 5G فقط در صورت پشتیبانی گوشی، رام و اپراتور در منوی سیستم نمایش داده می‌شود.")
        Spacer(Modifier.height(12.dp))
        Action("باز کردن تنظیمات انتخاب شبکه / LTE", Icons.Default.SettingsCell) { open("network") }
        Action("باز کردن منوی اطلاعات رادیویی گوشی", Icons.Default.SignalCellularAlt) { open("phone") }
        Action("تنظیمات VoLTE اپراتور", Icons.Default.Call) { open("volte") }
        Action("تنظیمات Wi‑Fi", Icons.Default.Wifi) { open("wifi") }
        Action("اطلاعات باتری", Icons.Default.BatteryFull) { open("battery") }
        Action("آمار مصرف برنامه‌ها", Icons.Default.DataUsage) { open("usage") }
        Action("تاریخچه اعلان‌ها (در دستگاه‌های پشتیبانی‌شده)", Icons.Default.Notifications) { open("notifications") }
        Action("اطلاعات و مجوزهای برنامه", Icons.Default.Info) { open("appinfo") }
        Text("فعال‌سازی VoLTE باید توسط اپراتور و دستگاه پشتیبانی شود؛ این برنامه فقط تنظیمات مجاز سیستم را باز می‌کند.", color = Color(0xFF9A5A00), fontSize = 13.sp)
    }
}

@Composable
private fun Action(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    ElevatedButton(onClick = onClick, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), colors = ButtonDefaults.elevatedButtonColors(containerColor = Color(0xFFF8F8FC), contentColor = Color(0xFF222222))) {
        Icon(icon, null); Spacer(Modifier.width(10.dp)); Text(label, Modifier.weight(1f))
    }
}
