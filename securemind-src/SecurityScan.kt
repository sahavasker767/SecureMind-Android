package com.securemindai.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

private data class AppRisk(val app: AppPermission, val score: Int, val reasons: List<String>)

private fun assess(app: AppPermission): AppRisk {
    val granted = app.permissions.filter { it.granted }
    val names = granted.map { it.permissionName }.toSet()
    val reasons = mutableListOf<String>()
    var score = 0

    if (app.installerPackage == null) {
        score += 1
        reasons += "Android নির্ভরযোগ্য installer-এর নাম জানায়নি—এটি একা malware-এর প্রমাণ নয়"
    }
    if (app.isDebuggable) {
        score += 3
        reasons += "অ্যাপটি debuggable হিসেবে build করা—সাধারণ ব্যবহারকারীর release app-এ এটি অস্বাভাবিক"
    }
    if (app.signingCertificateSha256 == null) {
        score += 1
        reasons += "অ্যাপের signing certificate fingerprint পড়া যায়নি"
    }
    if (granted.size >= 4) {
        score += 2
        reasons += "একাধিক সংবেদনশীল অনুমতি চালু (${granted.size}টি)"
    } else if (granted.size >= 2) {
        score += 1
        reasons += "একাধিক সংবেদনশীল অনুমতি চালু (${granted.size}টি)"
    }

    val location = "android.permission.ACCESS_FINE_LOCATION" in names ||
        "android.permission.ACCESS_COARSE_LOCATION" in names
    val mic = "android.permission.RECORD_AUDIO" in names
    val camera = "android.permission.CAMERA" in names
    val contacts = "android.permission.READ_CONTACTS" in names
    val sms = "android.permission.READ_SMS" in names || "android.permission.SEND_SMS" in names ||
        "android.permission.RECEIVE_SMS" in names

    if (location && mic && camera) {
        score += 2
        reasons += "লোকেশন, মাইক্রোফোন ও ক্যামেরা—তিন অনুমতিই চালু; অ্যাপটির কাজে এগুলো প্রয়োজন কি না যাচাই করুন"
    }
    if (contacts && sms) {
        score += 2
        reasons += "Contacts ও SMS—দুই ধরনের অনুমতিই চালু; অপব্যবহার হলে ব্যক্তিগত তথ্য ঝুঁকিতে পড়তে পারে"
    }
    if (reasons.isEmpty()) reasons += "এই পরীক্ষায় উল্লেখযোগ্য ঝুঁকির সংকেত পাওয়া যায়নি"
    return AppRisk(app, score.coerceAtMost(10), reasons)
}

private data class ScanHistory(val timestamp: Long, val appCount: Int, val flaggedCount: Int)

private fun readScanHistory(context: Context): ScanHistory {
    val prefs = context.getSharedPreferences("securemind_scan_history", Context.MODE_PRIVATE)
    return ScanHistory(
        prefs.getLong("timestamp", 0L),
        prefs.getInt("app_count", 0),
        prefs.getInt("flagged_count", 0)
    )
}

@Composable
fun SecurityScanScreen(
    modifier: Modifier = Modifier,
    apps: List<AppPermission>,
    scanned: Boolean,
    onScan: () -> Unit
) {
    val context = LocalContext.current
    val results = remember(apps) {
        apps.map(::assess).sortedWith(
            compareByDescending<AppRisk> { it.score }.thenBy { it.app.label.lowercase() }
        )
    }
    val flagged = results.count { it.score >= 3 }
    var history by remember { mutableStateOf(readScanHistory(context)) }

    LaunchedEffect(scanned, apps) {
        if (scanned) {
            val now = System.currentTimeMillis()
            context.getSharedPreferences("securemind_scan_history", Context.MODE_PRIVATE)
                .edit()
                .putLong("timestamp", now)
                .putInt("app_count", apps.size)
                .putInt("flagged_count", flagged)
                .apply()
            history = ScanHistory(now, apps.size, flagged)
        }
    }

    Column(modifier.fillMaxSize().padding(16.dp)) {
        Text("Security Center", style = MaterialTheme.typography.headlineSmall)
        Text("অ্যাপের অনুমতি, installer তথ্য ও signing certificate-এর স্থানীয় বিশ্লেষণ।")
        Spacer(Modifier.height(12.dp))

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Device App Security Scan", style = MaterialTheme.typography.titleLarge)
                Text("ফোনে দৃশ্যমান installed apps পরীক্ষা করে ঝুঁকির কারণ আলাদা করে দেখানো হবে।")
                Button(onClick = onScan, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Security, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (scanned) "আবার সম্পূর্ণ স্ক্যান করুন" else "সম্পূর্ণ স্ক্যান শুরু করুন")
                }
                if (history.timestamp > 0L) {
                    HorizontalDivider()
                    Text(
                        "শেষ স্ক্যান: ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(history.timestamp))}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text("তখন ${history.appCount}টি অ্যাপ পরীক্ষা; ${history.flaggedCount}টিতে পর্যালোচনার সংকেত ছিল。",
                        style = MaterialTheme.typography.bodySmall)
                } else {
                    Text("এখনও কোনো স্ক্যানের ইতিহাস নেই।", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (scanned) {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryTile("পরীক্ষিত", apps.size.toString(), Modifier.weight(1f))
                SummaryTile("পর্যালোচনা", flagged.toString(), Modifier.weight(1f))
                SummaryTile("উচ্চ সংকেত", results.count { it.score >= 6 }.toString(), Modifier.weight(1f))
            }
            OutlinedButton(
                onClick = {
                    val report = buildString {
                        appendLine("SecureMind AI - App Risk Audit")
                        appendLine("Scan time: ${DateFormat.getDateTimeInstance().format(Date())}")
                        appendLine("Apps checked: ${apps.size}")
                        appendLine("Apps needing review: ${flagged}")
                        appendLine("Note: risk indicators only; this is not a malware verdict.")
                        results.forEach { item ->
                            appendLine()
                            appendLine("${item.app.label} (${item.app.packageName})")
                            appendLine("Risk indicator score: ${item.score}/10")
                            item.reasons.forEach { appendLine("- $it") }
                            appendLine("Installer: ${item.app.installerPackage ?: "Unknown"}")
                            appendLine("Signing SHA-256: ${item.app.signingCertificateSha256 ?: "Unavailable"}")
                        }
                    }
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "SecureMind Security Scan Report")
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share scan report"))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Security, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("স্ক্যান রিপোর্ট শেয়ার করুন")
            }
            Text("স্ক্যানের ফলাফল", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
            if (results.isEmpty()) {
                Text("কোনো installed app-এর তথ্য পাওয়া যায়নি।")
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(results, key = { it.app.packageName }) { result ->
                        AppRiskCard(result, onOpenSettings = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.parse("package:${result.app.packageName}")
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(intent) }
                        })
                    }
                }
            }
        } else {
            Spacer(Modifier.height(12.dp))
            Text(
                "স্ক্যান চালালে প্রতিটি ইনস্টল করা অ্যাপের সংবেদনশীল অনুমতি, installer, debug build flag এবং signing certificate fingerprint দেখা হবে।",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Text(
            "সীমাবদ্ধতা: এটি স্থানীয় risk-indicator audit; malware signature database বা Play Protect scan নয়। কোনো স্কোরই অ্যাপটি ভাইরাস—এমন প্রমাণ নয়। পূর্ণ app inventory-এর জন্য QUERY_ALL_PACKAGES permission ব্যবহৃত হয়; Google Play-এ প্রকাশের আগে এই restricted permission-এর policy approval প্রয়োজন।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
private fun SummaryTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun AppRiskCard(result: AppRisk, onOpenSettings: () -> Unit) {
    val level = when {
        result.score >= 6 -> "উচ্চ পর্যালোচনা"
        result.score >= 3 -> "পর্যালোচনা"
        result.score > 0 -> "কম সংকেত"
        else -> "কম সংকেত"
    }
    val color = when {
        result.score >= 6 -> MaterialTheme.colorScheme.error
        result.score >= 3 -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(result.app.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(level, color = color, style = MaterialTheme.typography.labelMedium)
            }
            Text(result.app.packageName, style = MaterialTheme.typography.labelSmall)
            result.reasons.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            Text("ঝুঁকির সংকেত: ${result.score}/10", style = MaterialTheme.typography.labelMedium)
            Text("Version: ${result.app.versionName ?: "অজানা"}  •  Target SDK: ${if (result.app.targetSdk > 0) result.app.targetSdk else "অজানা"}",
                style = MaterialTheme.typography.labelSmall)
            Text("Installer: ${result.app.installerPackage ?: "অজানা"}", style = MaterialTheme.typography.labelSmall)
            Text("System app: ${if (result.app.isSystemApp) "হ্যাঁ" else "না"}  •  Debuggable: ${if (result.app.isDebuggable) "হ্যাঁ" else "না"}",
                style = MaterialTheme.typography.labelSmall)
            result.app.signingCertificateSha256?.let {
                Text("Signing SHA-256: ${it.take(32)}…", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Settings, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Android App Settings খুলুন")
            }
        }
    }
}
