package com.securemindai.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private data class AppRisk(val app: AppPermission, val score: Int, val reasons: List<String>)

private fun assess(app: AppPermission): AppRisk {
    if (app.isSystemApp) return AppRisk(app, 0, listOf("সিস্টেম অ্যাপ—আলাদা যাচাই প্রয়োজন"))
    val granted = app.permissions.filter { it.granted }
    val names = granted.map { it.permissionName }.toSet()
    val reasons = mutableListOf<String>()
    var score = 0
    if (app.installerPackage == null) { score += 2; reasons += "ইনস্টলারের উৎস Android থেকে নিশ্চিত করা যায়নি" }
    if (granted.size >= 4) { score += 2; reasons += "একাধিক সংবেদনশীল অনুমতি চালু (${granted.size}টি)" }
    else if (granted.size >= 2) { score += 1; reasons += "একাধিক সংবেদনশীল অনুমতি চালু (${granted.size}টি)" }
    val location = "android.permission.ACCESS_FINE_LOCATION" in names || "android.permission.ACCESS_COARSE_LOCATION" in names
    val mic = "android.permission.RECORD_AUDIO" in names
    val camera = "android.permission.CAMERA" in names
    val contacts = "android.permission.READ_CONTACTS" in names
    val sms = "android.permission.READ_SMS" in names || "android.permission.SEND_SMS" in names
    if (location && mic && camera) { score += 2; reasons += "লোকেশন, মাইক্রোফোন ও ক্যামেরা—তিন অনুমতিই চালু" }
    if (contacts && sms) { score += 2; reasons += "Contacts ও SMS—দুই ধরনের অনুমতিই চালু" }
    if (reasons.isEmpty()) reasons += "এই পরীক্ষায় উল্লেখযোগ্য ঝুঁকির সংকেত পাওয়া যায়নি"
    return AppRisk(app, score.coerceAtMost(5), reasons)
}

@Composable
fun SecurityScanScreen(modifier: Modifier = Modifier, apps: List<AppPermission>, scanned: Boolean, onScan: () -> Unit) {
    val results = apps.map(::assess).sortedWith(compareByDescending<AppRisk> { it.score }.thenBy { it.app.label.lowercase() })
    val flagged = results.count { it.score >= 3 }
    Column(modifier.fillMaxSize().padding(16.dp)) {
        Text("Security Scan", style = MaterialTheme.typography.headlineSmall)
        Text("ইনস্টল করা দৃশ্যমান অ্যাপের অনুমতি ও ইনস্টল-উৎসের ঝুঁকির সংকেত পরীক্ষা করুন।")
        Spacer(Modifier.height(12.dp))
        Button(onClick = onScan, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Security, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (scanned) "আবার স্ক্যান করুন" else "নিরাপত্তা স্ক্যান শুরু করুন")
        }
        if (scanned) {
            Spacer(Modifier.height(12.dp))
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("স্ক্যান সম্পন্ন", style = MaterialTheme.typography.titleLarge)
                    Text("${apps.size}টি দৃশ্যমান অ্যাপ পরীক্ষা করা হয়েছে; ${flagged}টিতে বেশি সতর্কতার সংকেত পাওয়া গেছে।")
                    Text("এটি ঝুঁকির প্রাথমিক বিশ্লেষণ—ভাইরাস শনাক্তকরণ বা ম্যালওয়্যারমুক্ত থাকার নিশ্চয়তা নয়।")
                }
            }
            LazyColumn(contentPadding = PaddingValues(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(results, key = { it.app.packageName }) { result ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(result.app.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Text(when { result.app.isSystemApp -> "সিস্টেম"; result.score >= 3 -> "সতর্কতা"; result.score > 0 -> "পর্যালোচনা"; else -> "কম সংকেত" }, color = if (result.score >= 3) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                            }
                            Text(result.app.packageName, style = MaterialTheme.typography.labelSmall)
                            result.reasons.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            if (result.app.installerPackage != null) Text("ইনস্টলার: ${result.app.installerPackage}", style = MaterialTheme.typography.labelSmall)
                            Text("ঝুঁকির সংকেত স্কোর: ${result.score}/5", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        } else {
            Spacer(Modifier.height(12.dp))
            Text("স্ক্যান চালালে অ্যাপের সংবেদনশীল অনুমতি, অনুমতির সমন্বয় এবং Android-এ পাওয়া ইনস্টলারের তথ্য বিশ্লেষণ করা হবে।")
        }
    }
}
