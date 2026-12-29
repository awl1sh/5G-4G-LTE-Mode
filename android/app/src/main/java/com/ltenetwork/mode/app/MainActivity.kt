package com.ltenetwork.mode.app

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Purple = Color(0xFF5B5CE2)
private val Page = Color(0xFFF2F3F7)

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
            "notifications" -> Intent(Settings.ACTION_SETTINGS)
            else -> Intent(Settings.ACTION_SETTINGS)
        }
        try { startActivity(intent) } catch (_: Exception) { startActivity(Intent(Settings.ACTION_SETTINGS)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LTEHome(openPage: (String) -> Unit) {
    var selected by remember { mutableIntStateOf(1) }
    var menu by remember { mutableStateOf(false) }
    val titles = listOf("اطلاعات سیم‌کارت", "قدرت سیگنال", "تست سرعت", "سوئیچر 4G")
    MaterialTheme(colorScheme = lightColorScheme(primary = Purple, background = Page)) {
        Scaffold(
            containerColor = Page,
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(titles[selected], color = Color.White, fontWeight = FontWeight.Bold) },
                    navigationIcon = { IconButton(onClick = { menu = true }) { Icon(Icons.Default.Menu, null, tint = Color.White) } },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Purple)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    val icons = listOf(Icons.Default.SimCard, Icons.Default.SignalCellularAlt, Icons.Default.Speed, Icons.Default.SwapHoriz)
                    val labels = listOf("سیم‌کارت", "قدرت", "تست سرعت", "سوئیچر 4G")
                    labels.forEachIndexed { i, label ->
                        NavigationBarItem(selected = selected == i, onClick = { selected = i }, icon = { Icon(icons[i], null) }, label = { Text(label, fontSize = 10.sp) })
                    }
                }
            }
        ) { padding ->
            Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
                when (selected) {
                    0 -> InfoPage(openPage)
                    1 -> SignalPage(openPage)
                    2 -> SpeedPage(openPage)
                    else -> SwitchPage(openPage)
                }
                Text("5G/4G LTE Mode • v1.0.0", Modifier.fillMaxWidth().padding(20.dp), color = Color.Gray, fontSize = 12.sp)
            }
        }
        if (menu) AlertDialog(
            onDismissRequest = { menu = false },
            title = { Text("منوی برنامه") },
            text = { Column { listOf("اطلاعات سیم‌کارت" to 0, "قدرت سیگنال" to 1, "تست سرعت" to 2, "سوئیچر 4G" to 3).forEach { (t, i) -> TextButton(onClick = { selected = i; menu = false }) { Text(t) } } } },
            confirmButton = { TextButton(onClick = { menu = false }) { Text("بستن") } }
        )
    }
}

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.padding(18.dp), content = content)
    }
}
@Composable
private fun InfoPage(open: (String) -> Unit) {
    Panel {
        Text("اطلاعات سیم‌کارت و تلفن", color = Purple, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("اطلاعات حساس مانند IMEI و IMSI ممکن است به‌دلیل محدودیت‌های Android و سازنده قابل نمایش نباشند.")
        Spacer(Modifier.height(12.dp))
        Action("باز کردن اطلاعات پیشرفته تلفن", Icons.Default.Info) { open("phone") }
        Action("تنظیمات سیم‌کارت و اپراتور", Icons.Default.SimCard) { open("network") }
    }
}
@Composable
private fun SignalPage(open: (String) -> Unit) {
    Panel {
        Text("قدرت سیگنال", color = Purple, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Text("برای مشاهده مقدار واقعی dBm و وضعیت سلول، از اطلاعات شبکه سیستم استفاده کنید. این نسخه مقدار ساختگی نمایش نمی‌دهد.")
        Spacer(Modifier.height(14.dp))
        Action("باز کردن اطلاعات زنده تلفن", Icons.Default.SignalCellularAlt) { open("phone") }
        Action("تنظیمات شبکه", Icons.Default.Settings) { open("network") }
    }
}
@Composable
private fun SpeedPage(open: (String) -> Unit) {
    Panel {
        Text("تست سرعت اینترنت", color = Purple, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Text("اندازه‌گیری دانلود، آپلود و پینگ در این نسخه هنوز به سرور تست سرعت متصل نشده است؛ برای جلوگیری از نمایش عدد غیرواقعی، نتیجه آزمایشی نشان داده نمی‌شود.")
        Spacer(Modifier.height(16.dp))
        Action("بررسی اتصال Wi‑Fi", Icons.Default.Wifi) { open("wifi") }
        Action("تنظیمات شبکه موبایل", Icons.Default.Settings) { open("network") }
    }
}
@Composable
private fun SwitchPage(open: (String) -> Unit) {
    Panel {
        Text("تنظیمات پیشرفته شبکه", color = Purple, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Text("منوی تنظیمات شبکه Android را باز کنید و در صورت پشتیبانی گوشی، حالت LTE یا 5G را انتخاب کنید. تغییر مستقیم بدون اجازه سیستم ممکن نیست.")
        Spacer(Modifier.height(12.dp))
        Action("انتخاب نوع شبکه / LTE", Icons.Default.SettingsCell) { open("network") }
        Action("تنظیمات بی‌سیم", Icons.Default.Wifi) { open("wireless") }
        Action("اطلاعات باتری", Icons.Default.BatteryFull) { open("battery") }
        Action("آمار مصرف برنامه‌ها", Icons.Default.DataUsage) { open("usage") }
        Action("گزارش اعلان‌ها و تنظیمات", Icons.Default.Notifications) { open("notifications") }
        Text("VoLTE تنها با پشتیبانی گوشی، سیم‌کارت و اپراتور فعال می‌شود.", color = Color(0xFF9A5A00), fontSize = 13.sp)
    }
}
@Composable
private fun Action(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    ElevatedButton(onClick = onClick, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), colors = ButtonDefaults.elevatedButtonColors(containerColor = Color(0xFFF8F8FC), contentColor = Color(0xFF222222))) {
        Icon(icon, null); Spacer(Modifier.width(10.dp)); Text(label, Modifier.weight(1f))
    }
}
