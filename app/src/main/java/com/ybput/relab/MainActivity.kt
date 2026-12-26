package com.ybput.relab

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile

private val Bg = Color(0xFF0C0B12)
private val Panel = Color(0xFF191624)
private val Purple = Color(0xFFB66CFF)
private val Muted = Color(0xFFAAA5B8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RelabApp() }
    }
}

data class ApkReport(
    val fileName: String,
    val size: Long,
    val sha256: String,
    val packageName: String?,
    val versionName: String?,
    val versionCode: Long?,
    val entries: List<String>,
    val dexFiles: List<String>,
    val nativeLibraries: List<String>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RelabApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var report by remember { mutableStateOf<ApkReport?>(null) }
    var status by remember { mutableStateOf("Pilih APK untuk memulai inspeksi.") }
    var busy by remember { mutableStateOf(false) }
    var showEngineInfo by remember { mutableStateOf(false) }

    val apkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                busy = true
                status = "Menganalisis arsip APK…"
                try {
                    report = withContext(Dispatchers.IO) { inspectApk(context, uri) }
                    status = "Inspeksi arsip selesai. Ini belum menjalankan dekompilasi JADX/Apktool."
                } catch (e: Exception) {
                    status = "Gagal membaca APK: ${e.message ?: e.javaClass.simpleName}"
                    report = null
                } finally { busy = false }
            }
        }
    }

    val reportSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null && report != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(report!!.toText()) }
                    }
                    status = "Laporan berhasil diekspor."
                } catch (e: Exception) { status = "Ekspor gagal: ${e.message}" }
            }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Purple, secondary = Color(0xFFF47FFF), background = Bg,
        surface = Panel, onBackground = Color(0xFFF5F1FA), onSurface = Color(0xFFF5F1FA)
    )) {
        Scaffold(containerColor = Bg) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).background(Brush.linearGradient(listOf(Purple, Color(0xFF6338A5))), RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Code, contentDescription = null, tint = Color.White)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("YBPUT RE-LAB", fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                            Text("ANDROID REVERSE ENGINEERING", fontSize = 10.sp, color = Muted, letterSpacing = 1.5.sp)
                        }
                        Surface(color = Color(0xFF233B31), shape = RoundedCornerShape(50)) {
                            Text("2.0.0", Modifier.padding(horizontal = 11.dp, vertical = 6.dp), color = Color(0xFF8DE0B1), fontSize = 11.sp)
                        }
                    }
                }
                item {
                    Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF35214E), Color(0xFF171421))), RoundedCornerShape(22.dp)).padding(18.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("REVERSE ENGINEERING WORKSPACE", color = Color(0xFFD9B8FF), fontSize = 10.sp, letterSpacing = 1.3.sp)
                            Text("Inspect. Understand. Modify.", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                            Text("Native Android · Android 13 compatible · No root required", color = Muted, fontSize = 12.sp)
                            Button(onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream", "*/*")) }, modifier = Modifier.fillMaxWidth(), enabled = !busy) {
                                Icon(Icons.Default.FolderOpen, null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (busy) "Memproses…" else "Pilih APK untuk dianalisis")
                            }
                        }
                    }
                }
                item { SectionTitle("PROJECT MODULES") }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ModuleCard("APK Inspector", "Archive & SHA-256", Icons.Default.Archive, Modifier.weight(1f), "ACTIVE")
                        ModuleCard("JADX Engine", "DEX → Java", Icons.Default.Code, Modifier.weight(1f), "PENDING")
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ModuleCard("Apktool Engine", "Decode / Build", Icons.Default.Analytics, Modifier.weight(1f), "PENDING")
                        ModuleCard("Diagnostics", "Error & reports", Icons.Default.BugReport, Modifier.weight(1f), "BASIC")
                    }
                }
                item {
                    Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("ACTIVITY", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(status, color = Muted, fontSize = 12.sp)
                            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                        }
                    }
                }
                report?.let { r ->
                    item { SectionTitle("APK INSPECTION RESULT") }
                    item {
                        Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(r.fileName, fontWeight = FontWeight.Bold)
                                InfoLine("Package", r.packageName ?: "Tidak terdeteksi")
                                InfoLine("Version", r.versionName ?: "Tidak tersedia")
                                InfoLine("Version code", r.versionCode?.toString() ?: "Tidak tersedia")
                                InfoLine("Ukuran", "${r.size / 1024} KB")
                                Text("SHA-256", color = Muted, fontSize = 11.sp)
                                Text(r.sha256, fontSize = 10.sp, color = Color(0xFFD9B8FF))
                                InfoLine("DEX files", r.dexFiles.size.toString())
                                InfoLine("Archive entries", r.entries.size.toString())
                                Button(onClick = { reportSaver.launch("${r.fileName}.report.txt") }, modifier = Modifier.fillMaxWidth()) { Text("Ekspor laporan") }
                            }
                        }
                    }
                    item { SectionTitle("DEX FILES") }
                    items(r.dexFiles) { FileRow(it) }
                    item { SectionTitle("NATIVE LIBRARIES") }
                    if (r.nativeLibraries.isEmpty()) item { Text("Tidak ada native library yang ditemukan.", color = Muted, fontSize = 12.sp) }
                    items(r.nativeLibraries) { FileRow(it) }
                    item { SectionTitle("ARCHIVE CONTENT (FIRST 100)") }
                    items(r.entries.take(100)) { FileRow(it) }
                }
                item {
                    OutlinedButton(onClick = { showEngineInfo = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Info, null); Spacer(Modifier.width(8.dp)); Text("Status integrasi engine & batasan")
                    }
                }
                item {
                    Text("YBPUT RE-LAB · Built for authorized analysis of apps you own or are permitted to inspect.", color = Muted, fontSize = 10.sp)
                }
            }
        }
        if (showEngineInfo) AlertDialog(
            onDismissRequest = { showEngineInfo = false },
            title = { Text("Engine compatibility") },
            text = { Text("APK Inspector aktif untuk membaca struktur ZIP/APK dan metadata dasar. JADX 1.5.7 dan Apktool 3.0.3 belum diaktifkan sebagai engine native. File JADX ZIP dan Apktool JAR yang kamu berikan adalah distribusi desktop/JVM, bukan Android APK. JADX membutuhkan Java 11+; Apktool menyatakan eksekusi langsung pada Android tidak didukung secara resmi karena kompatibilitas aapt dan java.nio. Mengemas JAR ke dalam APK tidak otomatis membuatnya berjalan. Engine memerlukan port/worker Android yang diuji atau backend eksternal.") },
            confirmButton = { TextButton(onClick = { showEngineInfo = false }) { Text("Mengerti") } }
        )
    }
}

@Composable private fun SectionTitle(text: String) {
    Text(text, color = Color(0xFFD5B2FF), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
}

@Composable private fun ModuleCard(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, state: String) {
    Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = modifier) {
        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(icon, null, tint = Purple)
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(subtitle, color = Muted, fontSize = 10.sp)
            Text(state, color = if (state == "ACTIVE") Color(0xFF8DE0B1) else Color(0xFFFFCE85), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Muted, fontSize = 11.sp)
        Text(value, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable private fun FileRow(name: String) {
    Surface(color = Panel, shape = RoundedCornerShape(9.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 11.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Security, null, tint = Purple, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(9.dp))
            Text(name, fontSize = 10.sp, color = Color(0xFFE3DEEB))
        }
    }
}

private fun inspectApk(context: android.content.Context, uri: Uri): ApkReport {
    val name = queryDisplayName(context, uri)
    val tmp = File(context.cacheDir, "inspect_${System.currentTimeMillis()}.apk")
    context.contentResolver.openInputStream(uri).use { input ->
        requireNotNull(input) { "Tidak dapat membuka file yang dipilih" }
        tmp.outputStream().use { output -> input.copyTo(output) }
    }
    try {
        val digest = MessageDigest.getInstance("SHA-256")
        tmp.inputStream().use { stream ->
            val buffer = ByteArray(64 * 1024)
            while (true) { val n = stream.read(buffer); if (n < 0) break; digest.update(buffer, 0, n) }
        }
        val hash = digest.digest().joinToString("") { "%02x".format(it) }
        val entries = mutableListOf<String>()
        val dex = mutableListOf<String>()
        val libs = mutableListOf<String>()
        ZipFile(tmp).use { zip ->
            val iterator = zip.entries()
            while (iterator.hasMoreElements()) {
                val entry = iterator.nextElement().name
                entries += entry
                if (entry.matches(Regex("classes(\\d*)?\\.dex"))) dex += entry
                if (entry.startsWith("lib/") && !entry.endsWith("/")) libs += entry
            }
        }
        val archiveInfo = context.packageManager.getPackageArchiveInfo(tmp.absolutePath, PackageManager.GET_META_DATA)
        return ApkReport(name, tmp.length(), hash, archiveInfo?.packageName,
            archiveInfo?.versionName, archiveInfo?.let { if (Build.VERSION.SDK_INT >= 28) it.longVersionCode else it.versionCode.toLong() }, entries.sorted(), dex.sorted(), libs.sorted())
    } finally { tmp.delete() }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) return c.getString(0) ?: "selected.apk"
    }
    return uri.lastPathSegment ?: "selected.apk"
}

private fun ApkReport.toText(): String = buildString {
    appendLine("YBPUT RE-LAB 2.0 — APK INSPECTION REPORT")
    appendLine("File: $fileName")
    appendLine("Size: $size bytes")
    appendLine("SHA-256: $sha256")
    appendLine("Package: ${packageName ?: "unknown"}")
    appendLine("Version: ${versionName ?: "unknown"}")
    appendLine("Version code: ${versionCode ?: "unknown"}")
    appendLine("\nDEX FILES:")
    dexFiles.forEach { appendLine(it) }
    appendLine("\nNATIVE LIBRARIES:")
    nativeLibraries.forEach { appendLine(it) }
    appendLine("\nARCHIVE ENTRIES:")
    entries.forEach { appendLine(it) }
    appendLine("\nNote: This report is archive inspection, not JADX decompilation or Apktool decoding.")
}
