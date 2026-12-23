package com.securemindai.app.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import java.net.IDN
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private data class LinkCheck(val safe: Boolean, val host: String, val reasons: List<String>)

private fun inspectLink(raw: String): LinkCheck {
    val value = raw.trim().let { if (it.contains("://")) it else "https://$it" }
    val uri = runCatching { Uri.parse(value) }.getOrNull()
    val host = uri?.host?.lowercase().orEmpty()
    val reasons = mutableListOf<String>()
    if (host.isBlank() || !host.contains(".")) reasons += "ওয়েবসাইটের ঠিকানা সঠিকভাবে পড়া যায়নি"
    if (host.isNotBlank() && runCatching { IDN.toASCII(host) }.getOrDefault(host) != host) reasons += "Unicode/Punycode ডোমেইন পাওয়া গেছে"
    if (host.count { it == '.' } >= 4) reasons += "ডোমেইনে অস্বাভাবিক সংখ্যক সাবডোমেইন আছে"
    if (host.matches(Regex(".*\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}.*"))) reasons += "ডোমেইনে সরাসরি IP address ব্যবহার করা হয়েছে"
    if (host.contains("xn--")) reasons += "Punycode ডোমেইন—আসল পরিচয় যাচাই করুন"
    if (uri?.scheme.equals("http", true)) reasons += "সংযোগটি HTTPS নয়"
    val suspiciousWords = listOf("login", "verify", "wallet", "bank", "password", "account", "secure", "gift", "claim")
    if (suspiciousWords.any { host.contains(it) }) reasons += "ডোমেইনে লগইন/অ্যাকাউন্ট-সংক্রান্ত শব্দ আছে"
    if (uri?.userInfo != null) reasons += "URL-এ @-এর আগে অতিরিক্ত user-info আছে"
    if (reasons.isEmpty()) reasons += "সাধারণ URL-ভিত্তিক নিয়মে স্পষ্ট সন্দেহজনক সংকেত পাওয়া যায়নি"
    return LinkCheck(reasons.none { it.contains("সন্দেহজনক") } && reasons.size == 1, host, reasons)
}

@Composable
fun PhishingCheckScreen(modifier: Modifier = Modifier) {
    var url by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<LinkCheck?>(null) }
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Phishing Link Checker", style = MaterialTheme.typography.headlineSmall)
        Text("লিংকের গঠন পরীক্ষা করে সন্দেহজনক সংকেত দেখুন। এটি অনলাইন reputation বা malware database যাচাই করে না।")
        OutlinedTextField(value = url, onValueChange = { url = it; result = null }, modifier = Modifier.fillMaxWidth(), label = { Text("ওয়েবসাইট বা লিংক দিন") }, singleLine = true)
        Button(onClick = { result = inspectLink(url) }, enabled = url.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("লিংক পরীক্ষা করুন") }
        result?.let { check ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (check.safe) "স্পষ্ট সন্দেহজনক সংকেত মেলেনি" else "সতর্কতা: যাচাই প্রয়োজন", style = MaterialTheme.typography.titleLarge, color = if (check.safe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                    Text("ডোমেইন: ${check.host}")
                    check.reasons.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                    Text("শুধু এই পরীক্ষার ভিত্তিতে কোনো লিংককে নিরাপদ বা ক্ষতিকর নিশ্চিত বলা যায় না।")
                }
            }
        }
    }
}

@Composable
fun NetworkSecurityScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    val status = remember(refresh) { readNetworkStatus(context) }
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Network & Wi-Fi Security", style = MaterialTheme.typography.headlineSmall)
        Text("বর্তমান নেটওয়ার্কের Android-reported সংযোগের অবস্থা")
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(status.first, style = MaterialTheme.typography.titleLarge)
                status.second.forEach { Text("• $it") }
            }
        }
        OutlinedButton(onClick = { refresh++ }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Refresh, null); Spacer(Modifier.width(8.dp)); Text("আবার পরীক্ষা করুন") }
        Text("এই পরীক্ষা Wi-Fi encryption, router vulnerability বা packet interception পরীক্ষা করে না।", style = MaterialTheme.typography.bodySmall)
    }
}

private fun readNetworkStatus(context: Context): Pair<String, List<String>> {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = manager.activeNetwork
    val caps = network?.let { manager.getNetworkCapabilities(it) }
    if (caps == null) return "কোনো সক্রিয় নেটওয়ার্ক পাওয়া যায়নি" to listOf("ইন্টারনেট সংযোগ নেই বা Android নেটওয়ার্ক শনাক্ত করতে পারেনি।")
    val details = mutableListOf<String>()
    val wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    val mobile = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    val vpn = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
    val ethernet = caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    details += "সংযোগের ধরন: " + when { vpn -> "VPN"; wifi -> "Wi-Fi"; mobile -> "Mobile data"; ethernet -> "Ethernet"; else -> "অন্যান্য" }
    details += if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) "ইন্টারনেট ব্যবহারের capability আছে" else "ইন্টারনেট capability নেই"
    details += if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) "Android সংযোগটিকে internet-validated বলছে" else "Android ইন্টারনেট সংযোগ validate করতে পারেনি"
    details += if (manager.isActiveNetworkMetered) "নেটওয়ার্ক metered" else "নেটওয়ার্ক unmetered হিসেবে রিপোর্ট হয়েছে"
    if (vpn) details += "VPN transport সক্রিয়; VPN provider-এর বিশ্বাসযোগ্যতা আলাদাভাবে যাচাই করুন"
    return "নেটওয়ার্ক পরীক্ষা সম্পন্ন" to details
}
