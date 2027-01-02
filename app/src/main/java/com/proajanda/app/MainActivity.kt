package com.proajanda.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.os.Build
import android.provider.OpenableColumns
import android.widget.Toast
import java.io.BufferedReader
import java.io.InputStreamReader
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.time.LocalDateTime
import java.time.ZoneId

private val Navy = Color(0xFF10243A)
private val NavyLight = Color(0xFF1B3B55)
private val Teal = Color(0xFF20B6AE)
private val Bg = Color(0xFFF2F6F8)
private val Muted = Color(0xFF718096)

data class ModuleInfo(val name: String, val subtitle: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val fields: List<String>)
data class Record(
    val module: String, val title: String, val detail: String, val date: String,
    val amount: Double = 0.0, val done: Boolean = false,
    val person: String = "", val hours: Double = 0.0, val dueDate: String = "",
    val progress: Int = 0, val completedDate: String = "", val plannedAmount: Double = 0.0
)

private val modules = listOf(
    ModuleInfo("Proje yönetimi", "Projeler, aşamalar ve teslim tarihleri", Icons.Default.AccountTree, listOf("Proje adı", "Sorumlu kişi", "Aşama / durum", "Bitiş tarihi")),
    ModuleInfo("Saha ve iş takibi", "Saha ziyaretleri ve yapılan işler", Icons.Default.Construction, listOf("İş / ziyaret başlığı", "Adres / saha", "Yapılan işlem", "Tarih")),
    ModuleInfo("Evrak ve PDF arşivi", "Evrak kayıtları ve belge numaraları", Icons.Default.FolderOpen, listOf("Evrak adı", "Evrak numarası", "Açıklama", "Tarih")),
    ModuleInfo("Gelişmiş raporlama", "Kayıt, durum ve bütçe özeti", Icons.Default.Analytics, listOf("Rapor başlığı", "Rapor dönemi", "Açıklama", "Tarih")),
    ModuleInfo("Finans ve bütçe", "Gelir, gider ve bütçe takibi", Icons.Default.AccountBalanceWallet, listOf("İşlem açıklaması", "Tür (Gelir/Gider)", "Kategori", "Tutar (TL)")),
    ModuleInfo("Personel ve toplantı yönetimi", "Toplantılar, katılımcılar ve görevler", Icons.Default.Groups, listOf("Toplantı / görev", "Katılımcılar", "Yer / bağlantı", "Tarih-saat")),
    ModuleInfo("Araç ve bakım takibi", "Araç bilgisi ve bakım geçmişi", Icons.Default.DirectionsCar, listOf("Araç / plaka", "Bakım türü", "Kilometre / açıklama", "Sonraki bakım tarihi")),
    ModuleInfo("Stok ve malzeme takibi", "Malzeme giriş-çıkış ve miktar", Icons.Default.Inventory2, listOf("Malzeme adı", "İşlem (Giriş/Çıkış)", "Miktar / birim", "Depo / açıklama")),
    ModuleInfo("Harita ve konum kayıtları", "Adres ve koordinat notları", Icons.Default.Map, listOf("Konum adı", "Adres", "Enlem-boylam / not", "Tarih")),
    ModuleInfo("Kişisel hedef ve alışkanlık takibi", "Hedefler ve günlük alışkanlıklar", Icons.Default.TrackChanges, listOf("Hedef / alışkanlık", "Sıklık", "İlerleme / not", "Tarih")),
    ModuleInfo("Takvim ve ajanda", "Toplantılar, randevular ve günlük plan", Icons.Default.CalendarMonth, listOf("Etkinlik başlığı", "Açıklama", "Yer", "Saat / tarih"))
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 700)
        }
        setContent { ProAjandaApp() }
    }
}

private fun loadRecords(context: Context): List<Record> {
    return try {
        val raw = context.getSharedPreferences("pro_ajanda", Context.MODE_PRIVATE).getString("records", "[]") ?: "[]"
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Record(o.optString("module"), o.optString("title"), o.optString("detail"), o.optString("date"), o.optDouble("amount"), o.optBoolean("done"), o.optString("person"), o.optDouble("hours"), o.optString("dueDate"), o.optInt("progress"), o.optString("completedDate"), o.optDouble("plannedAmount"))
        }
    } catch (_: Exception) { emptyList() }
}

private fun saveRecords(context: Context, records: List<Record>) {
    val arr = JSONArray()
    records.forEach { r ->
        arr.put(JSONObject().apply {
            put("module", r.module); put("title", r.title); put("detail", r.detail)
            put("date", r.date); put("amount", r.amount); put("done", r.done); put("person", r.person); put("hours", r.hours); put("dueDate", r.dueDate); put("progress", r.progress); put("completedDate", r.completedDate); put("plannedAmount", r.plannedAmount)
        })
    }
    context.getSharedPreferences("pro_ajanda", Context.MODE_PRIVATE).edit().putString("records", arr.toString()).apply()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProAjandaApp() {
    val context = LocalContext.current
    val records = remember { mutableStateListOf<Record>().apply { addAll(loadRecords(context)) } }
    var page by remember { mutableStateOf("Ana Sayfa") }
    var selectedModule by remember { mutableStateOf<ModuleInfo?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var editingIndex by remember { mutableIntStateOf(-1) }
    var showSecurity by remember { mutableStateOf(true) }
    var showReminder by remember { mutableStateOf(false) }
    var showBackup by remember { mutableStateOf(false) }
    fun persist() = saveRecords(context, records.toList())

    val documentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }
            val name = try { context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val col = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (col >= 0 && c.moveToFirst()) c.getString(col) else null
            } } catch (_: Exception) { null } ?: "Ekli belge"
            records.add(Record("Evrak ve PDF arşivi", name, uri.toString(), LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))))
            persist()
            Toast.makeText(context, "Belge arşive eklendi", Toast.LENGTH_SHORT).show()
        }
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Teal, secondary = Navy, background = Bg, surface = Color.White)) {
        Scaffold(
            containerColor = Bg,
            floatingActionButton = {
                if (page != "Ana Sayfa" && page != "Raporlar") {
                    FloatingActionButton(onClick = { editingIndex = -1; showAdd = true }, containerColor = Teal, contentColor = Color.White) {
                        Icon(Icons.Default.Add, contentDescription = "Yeni kayıt")
                    }
                }
            },
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    listOf("Ana Sayfa", "Modüller", "Raporlar").forEach { item ->
                        val icon = when (item) { "Ana Sayfa" -> Icons.Default.Home; "Modüller" -> Icons.Default.Apps; else -> Icons.Default.BarChart }
                        NavigationBarItem(selected = page == item, onClick = { page = item; selectedModule = null },
                            icon = { Icon(icon, contentDescription = item) }, label = { Text(item, fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Teal, indicatorColor = Teal.copy(alpha = .12f)))
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                AppHeader(page)
                when (page) {
                    "Ana Sayfa" -> Dashboard(records, onOpenModules = { page = "Modüller" }, onOpenReports = { page = "Raporlar" }, onSecurity = { showSecurity = true }, onReminder = { showReminder = true }, onBackup = { showBackup = true })
                    "Modüller" -> {
                        if (selectedModule == null) ModuleGrid { selectedModule = it }
                        else ModuleRecords(selectedModule!!, records, onBack = { selectedModule = null },
                            onAdd = { editingIndex = -1; showAdd = true },
                            onToggle = { idx -> val next = !records[idx].done; records[idx] = records[idx].copy(done = next, completedDate = if (next) LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) else ""); persist() },
                            onDelete = { idx -> records.removeAt(idx); persist() },
                            onMap = { openMap(context, it) },
                            onAttachDocument = { documentPicker.launch(arrayOf("application/pdf", "application/vnd.ms-excel", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "text/plain", "image/*")) },
                            onOpenDocument = { openArchivedDocument(context, it) },
                            onAddToCalendar = { addCalendarEvent(context, it) })
                    }
                    else -> ReportsScreen(records, context)
                }
            }
        }
        if (showSecurity) PinDialog(context, onDone = { showSecurity = false })
        if (showReminder) ReminderDialog(onDismiss = { showReminder = false }, onSchedule = { title, minutes -> scheduleReminder(context, title, minutes); showReminder = false })
        if (showBackup) BackupDialog(context, records.toList(), onDismiss = { showBackup = false }, onRestore = { restored -> records.clear(); records.addAll(restored); persist(); showBackup = false })
        if (showAdd && selectedModule != null) {
            RecordDialog(selectedModule!!, onDismiss = { showAdd = false }) { title, detail, date, amount, person, hours, dueDate, progress, plannedAmount ->
                records.add(Record(selectedModule!!.name, title, detail, date, amount, false, person, hours, dueDate, progress, "", plannedAmount))
                persist()
                showAdd = false
            }
        }
    }
}

private fun openArchivedDocument(context: Context, rawUri: String) {
    try {
        val uri = Uri.parse(rawUri)
        val mime = context.contentResolver.getType(uri) ?: "*/*"
        context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    } catch (_: Exception) { Toast.makeText(context, "Belge açacak bir uygulama bulunamadı", Toast.LENGTH_LONG).show() }
}

private fun addCalendarEvent(context: Context, record: Record) {
    val start = LocalDate.now().atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val end = start + 60L * 60L * 1000L
    val intent = Intent(Intent.ACTION_INSERT).setData(android.provider.CalendarContract.Events.CONTENT_URI).apply {
        putExtra(android.provider.CalendarContract.Events.TITLE, record.title)
        putExtra(android.provider.CalendarContract.Events.DESCRIPTION, record.detail)
        putExtra(android.provider.CalendarContract.Events.DTSTART, start)
        putExtra(android.provider.CalendarContract.Events.DTEND, end)
        putExtra(android.provider.CalendarContract.Events.EVENT_LOCATION, "")
    }
    try { context.startActivity(intent) } catch (_: Exception) { Toast.makeText(context, "Takvim uygulaması bulunamadı", Toast.LENGTH_LONG).show() }
}

private fun openMap(context: Context, query: String) {
    try {
        val uri = Uri.parse("geo:0,0?q=" + Uri.encode(query))
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: Exception) { }
}

@Composable
fun AppHeader(page: String) {
    Column(Modifier.fillMaxWidth().background(Navy).padding(horizontal = 20.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("PRO AJANDA", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
                Text("Profesyonel iş ve yaşam yönetimi", color = Color(0xFFB8CAD8), fontSize = 11.sp)
            }
            Box(Modifier.size(40.dp).background(NavyLight, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Person, null, tint = Teal)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(page.uppercase(Locale("tr")), color = Teal, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Text(LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("tr"))), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Dashboard(records: List<Record>, onOpenModules: () -> Unit, onOpenReports: () -> Unit, onSecurity: () -> Unit, onReminder: () -> Unit, onBackup: () -> Unit) {
    val pending = records.count { !it.done }
    val completed = records.count { it.done }
    val income = records.filter { it.module == "Finans ve bütçe" && it.detail.contains("Gelir", true) }.sumOf { it.amount }
    val expense = records.filter { it.module == "Finans ve bütçe" && it.detail.contains("Gider", true) }.sumOf { it.amount }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Genel bakış", color = Navy, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text("Tüm işlerini tek merkezden yönet.", color = Muted, fontSize = 12.sp)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Toplam kayıt", records.size.toString(), Icons.Default.Assignment, Modifier.weight(1f))
                StatCard("Bekleyen", pending.toString(), Icons.Default.PendingActions, Modifier.weight(1f))
                StatCard("Tamamlanan", completed.toString(), Icons.Default.TaskAlt, Modifier.weight(1f))
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Navy), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(17.dp)) {
                    Text("FİNANS ÖZETİ", color = Teal, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 1.2.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column { Text("Gelir", color = Color(0xFFB8CAD8), fontSize = 11.sp); Text("₺ ${"%.2f".format(income)}", color = Color.White, fontWeight = FontWeight.Bold) }
                        Column { Text("Gider", color = Color(0xFFB8CAD8), fontSize = 11.sp); Text("₺ ${"%.2f".format(expense)}", color = Color.White, fontWeight = FontWeight.Bold) }
                        Column { Text("Bakiye", color = Color(0xFFB8CAD8), fontSize = 11.sp); Text("₺ ${"%.2f".format(income-expense)}", color = Teal, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
        item {
            Text("Hızlı işlemler", color = Navy, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onReminder, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Notifications, null); Spacer(Modifier.width(4.dp)); Text("Hatırlatıcı", fontSize = 11.sp) }
                OutlinedButton(onClick = onBackup, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Backup, null); Spacer(Modifier.width(4.dp)); Text("Yedek", fontSize = 11.sp) }
                OutlinedButton(onClick = onSecurity, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Lock, null); Spacer(Modifier.width(4.dp)); Text("PIN", fontSize = 11.sp) }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onOpenModules, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Apps, null); Spacer(Modifier.width(6.dp)); Text("Modüller") }
                Button(onClick = onOpenReports, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Teal)) { Icon(Icons.Default.BarChart, null); Spacer(Modifier.width(6.dp)); Text("Raporlar") }
            }
        }
        item { Text("Modüller", color = Navy, fontWeight = FontWeight.Bold, fontSize = 17.sp) }
        items(modules.chunked(2)) { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { ModuleTile(it, Modifier.weight(1f)) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun StatCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(15.dp)) {
        Column(Modifier.padding(12.dp)) {
            Icon(icon, null, tint = Teal, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(8.dp))
            Text(value, color = Navy, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            Text(label, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
fun ModuleTile(module: ModuleInfo, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Card(modifier.then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(15.dp)) {
        Column(Modifier.fillMaxWidth().padding(13.dp)) {
            Icon(module.icon, null, tint = Teal, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(8.dp))
            Text(module.name, color = Navy, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 15.sp)
            Text(module.subtitle, color = Muted, fontSize = 10.sp, lineHeight = 13.sp, maxLines = 2)
        }
    }
}

@Composable
fun ModuleGrid(onSelect: (ModuleInfo) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(modules.chunked(2)) { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { ModuleTile(it, Modifier.weight(1f)) { onSelect(it) } }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun ModuleRecords(module: ModuleInfo, records: List<Record>, onBack: () -> Unit, onAdd: () -> Unit,
                  onToggle: (Int) -> Unit, onDelete: (Int) -> Unit, onMap: (String) -> Unit,
                  onAttachDocument: () -> Unit, onOpenDocument: (String) -> Unit, onAddToCalendar: (Record) -> Unit) {
    val indexed = records.mapIndexedNotNull { i, r -> if (r.module == module.name) i to r else null }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = Navy) }
            Column(Modifier.weight(1f)) {
                Text(module.name, color = Navy, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("${indexed.size} kayıt", color = Muted, fontSize = 11.sp)
            }
            if (module.name == "Evrak ve PDF arşivi") {
                IconButton(onClick = onAttachDocument) { Icon(Icons.Default.AttachFile, "Dosya ekle", tint = Teal) }
            }
            TextButton(onClick = onAdd) { Icon(Icons.Default.Add, null); Text("Ekle") }
        }
        if (indexed.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(module.icon, null, tint = Teal, modifier = Modifier.size(42.dp))
                    Text("Henüz kayıt eklenmemiş", color = Navy, fontWeight = FontWeight.Bold)
                    Text("Yeni kayıt eklemek için Ekle düğmesine dokun.", color = Muted, fontSize = 12.sp)
                }
            }
        } else LazyColumn(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            items(indexed) { (index, record) ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(15.dp)) {
                    Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (module.name !in listOf("Evrak ve PDF arşivi", "Finans ve bütçe", "Harita ve konum kayıtları")) {
                            Checkbox(record.done, onCheckedChange = { onToggle(index) }, colors = CheckboxDefaults.colors(checkedColor = Teal))
                        } else {
                            Box(Modifier.size(38.dp).background(Teal.copy(alpha = .12f), CircleShape), contentAlignment = Alignment.Center) {
                                Icon(module.icon, null, tint = Teal, modifier = Modifier.size(19.dp))
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(record.title, color = Navy, fontWeight = FontWeight.SemiBold)
                            if (record.detail.isNotBlank()) Text(record.detail, color = Muted, fontSize = 12.sp)
                            Text(record.date, color = Teal, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            if (record.person.isNotBlank()) Text("Sorumlu: ${record.person}", color = Muted, fontSize = 10.sp)
                            if (record.dueDate.isNotBlank()) Text("Son tarih: ${record.dueDate}", color = if (!record.done && (parseReportDate(record.dueDate)?.isBefore(LocalDate.now()) == true)) Color(0xFFB42318) else Muted, fontSize = 10.sp)
                            if (module.name == "Finans ve bütçe") Text("₺ ${"%.2f".format(record.amount)}", color = Navy, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        if (module.name == "Harita ve konum kayıtları") IconButton(onClick = { onMap(record.title + " " + record.detail) }) { Icon(Icons.Default.Place, null, tint = Teal) }
                        if (module.name == "Evrak ve PDF arşivi" && record.detail.startsWith("content://")) IconButton(onClick = { onOpenDocument(record.detail) }) { Icon(Icons.Default.OpenInNew, "Belgeyi aç", tint = Teal) }
                        if (module.name == "Takvim ve ajanda") IconButton(onClick = { onAddToCalendar(record) }) { Icon(Icons.Default.Event, "Takvime aktar", tint = Teal) }
                        IconButton(onClick = { onDelete(index) }) { Icon(Icons.Default.DeleteOutline, null, tint = Muted) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordDialog(module: ModuleInfo, onDismiss: () -> Unit, onSave: (String, String, String, Double, String, Double, String, Int, Double) -> Unit) {
    val values = remember(module.name) { mutableStateListOf("", "", "", "", "", "", "", "", "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni kayıt", color = Navy, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.heightIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                androidx.compose.foundation.rememberScrollState().let { scroll ->
                    Column(Modifier.verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        module.fields.forEachIndexed { index, field ->
                            OutlinedTextField(value = values[index], onValueChange = { values[index] = it }, label = { Text(field) }, singleLine = index != 2,
                                modifier = Modifier.fillMaxWidth(), keyboardOptions = if (module.name == "Finans ve bütçe" && index == 3) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default)
                        }
                        Divider()
                        Text("Raporlama bilgileri", color = Teal, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        OutlinedTextField(values[4], { values[4] = it }, label = { Text("Sorumlu personel") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(values[5], { values[5] = it.filter { c -> c.isDigit() || c == ',' || c == '.' } }, label = { Text("Harcanan süre (saat)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        OutlinedTextField(values[6], { values[6] = it }, label = { Text("Son tarih (gg.AA.yyyy)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(values[7], { values[7] = it.filter(Char::isDigit).take(3) }, label = { Text("İlerleme (%) – 0 ile 100") }, singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        if (module.name == "Finans ve bütçe") OutlinedTextField(values[8], { values[8] = it.filter { c -> c.isDigit() || c == ',' || c == '.' } }, label = { Text("Planlanan maliyet (TL)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        Text("Kayıt tarihi: ${LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))}", color = Muted, fontSize = 10.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = {
            if (values[0].isNotBlank()) {
                val detail = values.drop(1).take(3).filter { it.isNotBlank() }.joinToString(" · ")
                val amount = if (module.name == "Finans ve bütçe") values.getOrNull(3)?.replace(",", ".")?.toDoubleOrNull() ?: 0.0 else 0.0
                val hours = values[5].replace(",", ".").toDoubleOrNull() ?: 0.0
                val progress = (values[7].toIntOrNull() ?: 0).coerceIn(0, 100)
                val responsible = values[4].trim().ifBlank { if (module.name == "Proje yönetimi") values[1].trim() else "" }
                val plannedAmount = if (module.name == "Finans ve bütçe") values[8].replace(",", ".").toDoubleOrNull() ?: 0.0 else 0.0
                onSave(values[0].trim(), detail, LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")), amount, responsible, hours, values[6].trim(), progress, plannedAmount)
            }
        }) { Text("Kaydet", color = Teal, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}

private fun parseReportDate(value: String): LocalDate? = try { LocalDate.parse(value, DateTimeFormatter.ofPattern("dd.MM.yyyy")) } catch (_: Exception) { null }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(records: List<Record>, context: Context) {
    var period by remember { mutableStateOf("Haftalık") }
    val today = LocalDate.now()
    val start = when (period) { "Günlük" -> today; "Haftalık" -> today.with(java.time.DayOfWeek.MONDAY); "Aylık" -> today.withDayOfMonth(1); else -> LocalDate.MIN }
    val end = when (period) { "Günlük" -> today; "Haftalık" -> today.with(java.time.DayOfWeek.SUNDAY); "Aylık" -> today.withDayOfMonth(today.lengthOfMonth()); else -> LocalDate.MAX }
    val periodRecords = records.filter { r -> val d = parseReportDate(r.date); d != null && !d.isBefore(start) && !d.isAfter(end) }
    val taskRecords = periodRecords.filter { it.module != "Finans ve bütçe" && it.module != "Evrak ve PDF arşivi" && it.module != "Harita ve konum kayıtları" }
    val done = taskRecords.count { it.done }
    val open = taskRecords.count { !it.done }
    val overdue = records.count { !it.done && parseReportDate(it.dueDate)?.isBefore(today) == true }
    val hours = periodRecords.sumOf { it.hours }
    val income = periodRecords.filter { it.module == "Finans ve bütçe" && it.detail.contains("Gelir", true) }.sumOf { it.amount }
    val expense = periodRecords.filter { it.module == "Finans ve bütçe" && it.detail.contains("Gider", true) }.sumOf { it.amount }
    val plannedCost = periodRecords.filter { it.module == "Finans ve bütçe" && it.detail.contains("Gider", true) }.sumOf { it.plannedAmount }
    val costVariance = expense - plannedCost
    val avgProgress = if (taskRecords.isEmpty()) 0 else taskRecords.map { if (it.done) 100 else it.progress }.average().toInt()
    val projectRecords = periodRecords.filter { it.module == "Proje yönetimi" }
    val projectProgress = if (projectRecords.isEmpty()) 0 else projectRecords.map { if (it.done) 100 else it.progress }.average().toInt()
    val personnel = periodRecords.filter { it.person.isNotBlank() }.groupBy { it.person }.toList().sortedByDescending { it.second.sumOf(Record::hours) }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) try {
            val rows = buildString {
                appendLine("Modül;Görev;Sorumlu;Kayıt Tarihi;Son Tarih;Durum;Saat;İlerleme;Gerçekleşen Tutar;Planlanan Maliyet")
                periodRecords.forEach { appendLine(listOf(it.module,it.title,it.person,it.date,it.dueDate,if(it.done) "Tamamlandı" else "Açık",it.hours,it.progress,it.amount,it.plannedAmount).joinToString(";") { v -> v.toString().replace(";", ",") }) }
            }
            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write("\uFEFF$rows") }
            Toast.makeText(context, "Excel uyumlu CSV raporu kaydedildi", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) { Toast.makeText(context, "Dışa aktarma başarısız: ${e.message}", Toast.LENGTH_LONG).show() }
    }
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) try {
            val pdf = android.graphics.pdf.PdfDocument()
            val paint = android.graphics.Paint().apply { textSize = 11f; color = android.graphics.Color.BLACK }
            val lines = listOf("PRO AJANDA - $period RAPORU", "Tarih: ${today.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))}", "Görev: ${taskRecords.size} | Tamamlanan: $done | Açık: $open | Geciken: $overdue", "Tamamlanma: ${if(taskRecords.isEmpty()) 0 else done * 100 / taskRecords.size}% | İş ilerlemesi: $avgProgress% | Proje ilerlemesi: $projectProgress%", "Personel zamanı: ${"%.1f".format(hours)} saat", "Gelir: ₺${"%.2f".format(income)} | Gider: ₺${"%.2f".format(expense)} | Net: ₺${"%.2f".format(income-expense)}", "Planlanan maliyet: ₺${"%.2f".format(plannedCost)} | Maliyet farkı: ₺${"%.2f".format(costVariance)}", "", "GÖREV LİSTESİ") + periodRecords.map { "${it.title} | ${it.person} | ${if(it.done) "Tamamlandı" else "Açık"} | ${it.date} | ${it.hours} saat" }
            lines.chunked(42).forEachIndexed { pageIndex, pageLines ->
                val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, pageIndex + 1).create()
                val page = pdf.startPage(pageInfo)
                var y = 48f
                pageLines.forEach { line -> page.canvas.drawText(line.take(95), 36f, y, paint); y += 18f }
                pdf.finishPage(page)
            }
            context.contentResolver.openOutputStream(uri)?.use { pdf.writeTo(it) }; pdf.close()
            Toast.makeText(context, "PDF raporu kaydedildi", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) { Toast.makeText(context, "PDF oluşturulamadı: ${e.message}", Toast.LENGTH_LONG).show() }
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Yönetici raporları", color = Navy, fontWeight = FontWeight.Bold, fontSize = 21.sp)
        Text("İş, zaman, maliyet ve proje göstergeleri", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("Günlük", "Haftalık", "Aylık", "Tümü").forEachIndexed { i, item ->
                SegmentedButton(selected = period == item, onClick = { period = item }, shape = SegmentedButtonDefaults.itemShape(i, 4)) { Text(item, fontSize = 10.sp) }
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Görev", "${taskRecords.size}", Icons.Default.Assignment, Modifier.weight(1f))
                StatCard("Tamamlanan", "$done", Icons.Default.TaskAlt, Modifier.weight(1f))
                StatCard("Açık", "$open", Icons.Default.PendingActions, Modifier.weight(1f))
            } }
            item { Card(colors = CardDefaults.cardColors(containerColor = Color.White)) { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("İş ve proje durumu", color = Navy, fontWeight = FontWeight.Bold)
                Text("Tamamlanma: ${if(taskRecords.isEmpty()) 0 else done * 100 / taskRecords.size}%   •   İş ilerlemesi: $avgProgress%", color = Navy)
                Text("Proje ortalama ilerlemesi: $projectProgress%", color = Navy, fontWeight = FontWeight.SemiBold)
                LinearProgressIndicator(progress = { if(taskRecords.isEmpty()) 0f else done.toFloat()/taskRecords.size }, modifier = Modifier.fillMaxWidth(), color = Teal)
                Text("Geciken açık görev: $overdue", color = if(overdue>0) Color(0xFFB42318) else Teal, fontWeight = FontWeight.Bold)
            } } }
            item { Card(colors = CardDefaults.cardColors(containerColor = Color.White)) { Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Text("Zaman ve maliyet", color = Navy, fontWeight = FontWeight.Bold)
                Text("Kaydedilen personel zamanı: ${"%.1f".format(hours)} saat", color = Navy)
                ReportLine("Gelir", income); ReportLine("Gerçekleşen gider", expense); ReportLine("Planlanan maliyet", plannedCost); ReportLine("Maliyet farkı", costVariance, true); ReportLine("Net bakiye", income-expense, true)
            } } }
            item { Card(colors = CardDefaults.cardColors(containerColor = Color.White)) { Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Text("Personel çalışma özeti", color = Navy, fontWeight = FontWeight.Bold)
                if (personnel.isEmpty()) Text("Personel adı ve harcanan saat bilgisi girilen kayıt bulunmuyor.", color = Muted, fontSize = 12.sp)
                personnel.forEach { (name, items) -> Text("$name  •  ${"%.1f".format(items.sumOf { it.hours })} saat  •  ${items.size} görev", color = Navy, fontSize = 12.sp) }
            } } }
            item { Text("Modül bazında kayıtlar", color = Navy, fontWeight = FontWeight.Bold) }
            items(modules) { m -> val count = periodRecords.count { it.module == m.name }; Row(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(10.dp)).padding(11.dp), verticalAlignment = Alignment.CenterVertically) { Icon(m.icon, null, tint = Teal); Spacer(Modifier.width(9.dp)); Text(m.name, Modifier.weight(1f), color = Navy, fontSize = 12.sp); Text("$count", color = Navy, fontWeight = FontWeight.Bold) } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { csvLauncher.launch("pro-ajanda-${period.lowercase()}-raporu.csv") }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.TableChart, null); Spacer(Modifier.width(5.dp)); Text("Excel / CSV", fontSize = 11.sp) }
            Button(onClick = { pdfLauncher.launch("pro-ajanda-${period.lowercase()}-raporu.pdf") }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Teal)) { Icon(Icons.Default.PictureAsPdf, null); Spacer(Modifier.width(5.dp)); Text("PDF raporu", fontSize = 11.sp) }
        }
    }
}

@Composable
fun ReportLine(label: String, value: Double, strong: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Muted, fontWeight = if (strong) FontWeight.Bold else FontWeight.Normal)
        Text("₺ ${"%.2f".format(value)}", color = if (strong) Teal else Navy, fontWeight = FontWeight.Bold)
    }
}

private fun shareBackup(context: Context, records: List<Record>) {
    val text = buildString {
        appendLine("PRO AJANDA YEDEĞİ")
        appendLine("Oluşturulma: ${LocalDate.now()}")
        records.forEach {
            appendLine("${it.module} | ${it.title} | ${it.detail} | ${it.date} | ${it.amount} | ${it.done} | ${it.person} | ${it.hours} | ${it.dueDate} | ${it.progress} | ${it.plannedAmount}")
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "PRO AJANDA yedek")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Yedeği paylaş"))
}


private fun hashPin(value: String): String = java.security.MessageDigest.getInstance("SHA-256")
    .digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

private fun hasPin(context: Context): Boolean = !context.getSharedPreferences("pro_ajanda", Context.MODE_PRIVATE).getString("pin", null).isNullOrBlank()

@Composable
private fun PinDialog(context: Context, onDone: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val prefs = remember { context.getSharedPreferences("pro_ajanda", Context.MODE_PRIVATE) }
    val existing = prefs.getString("pin", null)
    AlertDialog(onDismissRequest = { /* PIN tamamlanmadan ekran kapatılamaz. */ }, title = { Text(if (existing == null) "İlk PIN oluştur" else "PIN doğrulama") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(6) }, label = { Text(if (existing == null) "Yeni PIN (4-6 rakam)" else "Mevcut PIN") }, singleLine = true)
            if (existing == null) OutlinedTextField(confirm, { confirm = it.filter(Char::isDigit).take(6) }, label = { Text("PIN tekrar") }, singleLine = true)
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        } }, confirmButton = { TextButton(onClick = {
            if (existing == null) {
                if (pin.length < 4 || pin != confirm) error = "PIN en az 4 rakam olmalı ve eşleşmeli."
                else { prefs.edit().putString("pin", hashPin(pin)).apply(); onDone() }
            } else if (pin == existing || hashPin(pin) == existing) {
                if (pin == existing) prefs.edit().putString("pin", hashPin(pin)).apply()
                onDone()
            } else error = "PIN hatalı."
        }) { Text(if (existing == null) "Oluştur" else "Giriş") } })
}

@Composable
private fun ReminderDialog(onDismiss: () -> Unit, onSchedule: (String, Int) -> Unit) {
    var title by remember { mutableStateOf("") }
    var minutes by remember { mutableStateOf("10") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Hatırlatıcı oluştur") }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(title, { title = it }, label = { Text("Hatırlatma") }, singleLine = true)
        OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(4) }, label = { Text("Kaç dakika sonra?") }, singleLine = true)
    } }, confirmButton = { TextButton(onClick = { val m = minutes.toIntOrNull() ?: 0; if (title.isNotBlank() && m > 0) onSchedule(title.trim(), m) }) { Text("Kur") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } })
}

private fun scheduleReminder(context: Context, title: String, minutes: Int) {
    val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
    val intent = Intent(context, ReminderReceiver::class.java).putExtra("title", title)
    val pending = PendingIntent.getBroadcast(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val trigger = System.currentTimeMillis() + minutes * 60_000L
    if (Build.VERSION.SDK_INT >= 31 && !manager.canScheduleExactAlarms()) manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
    else if (Build.VERSION.SDK_INT >= 23) manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
    else manager.setExact(AlarmManager.RTC_WAKEUP, trigger, pending)
    Toast.makeText(context, "Hatırlatıcı kuruldu", Toast.LENGTH_SHORT).show()
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(android.app.NotificationChannel("proajanda_reminders", "PRO AJANDA Hatırlatıcıları", android.app.NotificationManager.IMPORTANCE_HIGH))
        val notification = if (Build.VERSION.SDK_INT >= 26) android.app.Notification.Builder(context, "proajanda_reminders") else @Suppress("DEPRECATION") android.app.Notification.Builder(context)
        val built = notification.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("PRO AJANDA").setContentText(intent.getStringExtra("title") ?: "Hatırlatıcı").setAutoCancel(true).build()
        manager.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), built)
    }
}

@Composable
private fun BackupDialog(context: Context, records: List<Record>, onDismiss: () -> Unit, onRestore: (List<Record>) -> Unit) {
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> if (uri != null) {
        val root = JSONObject().put("format", "pro-ajanda-backup-v1").put("records", recordsToJson(records))
        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(root.toString(2)) }
        Toast.makeText(context, "Yedek dışa aktarıldı", Toast.LENGTH_SHORT).show()
    } }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) {
        try {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("Dosya okunamadı")
            val root = JSONObject(raw)
            if (root.optString("format") != "pro-ajanda-backup-v1") error("Yedek biçimi tanınmadı")
            val array = root.getJSONArray("records")
            val restored = (0 until array.length()).map { i -> val o = array.getJSONObject(i); Record(o.optString("module"), o.optString("title"), o.optString("detail"), o.optString("date"), o.optDouble("amount"), o.optBoolean("done"), o.optString("person"), o.optDouble("hours"), o.optString("dueDate"), o.optInt("progress"), o.optString("completedDate"), o.optDouble("plannedAmount")) }
            onRestore(restored)
            Toast.makeText(context, "${restored.size} kayıt geri yüklendi", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) { Toast.makeText(context, "Geri yükleme başarısız: ${e.message}", Toast.LENGTH_LONG).show() }
    } }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Yedekleme ve geri yükleme") }, text = { Text("Kayıtlarını JSON dosyası olarak dışa aktarabilir veya daha önce alınmış PRO AJANDA yedeğini geri yükleyebilirsin. Geri yükleme mevcut kayıtların yerine geçer.") }, confirmButton = { Column {
        TextButton(onClick = { exportLauncher.launch("pro-ajanda-yedek-${LocalDate.now()}.json") }) { Text("Yedeği dışa aktar") }
        TextButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) }) { Text("Yedeği geri yükle") }
    } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Kapat") } })
}

private fun recordsToJson(records: List<Record>): JSONArray = JSONArray().apply { records.forEach { r -> put(JSONObject().put("module", r.module).put("title", r.title).put("detail", r.detail).put("date", r.date).put("amount", r.amount).put("done", r.done).put("person", r.person).put("hours", r.hours).put("dueDate", r.dueDate).put("progress", r.progress).put("completedDate", r.completedDate).put("plannedAmount", r.plannedAmount)) } }
