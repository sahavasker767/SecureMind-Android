package com.securemindai.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.securemindai.app.ui.AppPermission
import com.securemindai.app.ui.SecurityScanScreen
import com.securemindai.app.ui.loadLaunchableApps\nimport com.securemindai.app.ui.PhishingCheckScreen\nimport com.securemindai.app.ui.NetworkSecurityScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SecureMindApp(onLoadApps = { loadLaunchableApps(this) }) }
    }
}

private enum class Page { HOME, SCAN, PERMISSIONS, GUIDE, PHISHING, NETWORK }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SecureMindApp(onLoadApps: () -> List<AppPermission>) {
    var page by remember { mutableStateOf(Page.HOME) }
    var apps by remember { mutableStateOf(emptyList<AppPermission>()) }
    var loaded by remember { mutableStateOf(false) }
    MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF145C50))) {
        Scaffold(
            topBar = { TopAppBar(title = { Text("SecureMind AI") }, actions = {
                Icon(Icons.Default.Shield, contentDescription = "Security")
                Spacer(Modifier.width(12.dp))
            }) },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(selected = page == Page.HOME, onClick = { page = Page.HOME }, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Home") })
                    NavigationBarItem(selected = page == Page.SCAN, onClick = { page = Page.SCAN }, icon = { Icon(Icons.Default.Security, null) }, label = { Text("Security Scan") })
                    NavigationBarItem(selected = page == Page.PERMISSIONS, onClick = { page = Page.PERMISSIONS }, icon = { Icon(Icons.Default.Apps, null) }, label = { Text("App Audit") })
                    NavigationBarItem(selected = page == Page.GUIDE, onClick = { page = Page.GUIDE }, icon = { Icon(Icons.Default.MenuBook, null) }, label = { Text("Guide") })\n                    NavigationBarItem(selected = page == Page.PHISHING, onClick = { page = Page.PHISHING }, icon = { Icon(Icons.Default.Link, null) }, label = { Text("Link Check") })\n                    NavigationBarItem(selected = page == Page.NETWORK, onClick = { page = Page.NETWORK }, icon = { Icon(Icons.Default.Wifi, null) }, label = { Text("Network") })
                }
            }
        ) { padding ->
            when (page) {
                Page.HOME -> HomeScreen(Modifier.padding(padding), onAudit = {
                    apps = onLoadApps(); loaded = true; page = Page.PERMISSIONS
                }, onScan = { page = Page.SCAN })
                Page.SCAN -> SecurityScanScreen(Modifier.padding(padding), apps, loaded, onScan = { apps = onLoadApps(); loaded = true })
                Page.PERMISSIONS -> PermissionScreen(Modifier.padding(padding), apps, loaded, onRefresh = {
                    apps = onLoadApps(); loaded = true
                })
                Page.GUIDE -> GuideScreen(Modifier.padding(padding))\n                Page.PHISHING -> PhishingCheckScreen(Modifier.padding(padding))\n                Page.NETWORK -> NetworkSecurityScreen(Modifier.padding(padding))
            }
        }
    }
}

@Composable
private fun HomeScreen(modifier: Modifier = Modifier, onAudit: () -> Unit, onScan: () -> Unit) {
    Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("আপনার ফোনের নিরাপত্তা বুঝুন", style = MaterialTheme.typography.headlineSmall)
        Text("অ্যাপের অনুমতি ও সম্ভাব্য নিরাপত্তা-ঝুঁকির সংকেত পরীক্ষা করুন।")
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Security Scan", style = MaterialTheme.typography.titleLarge)
                Text("সন্দেহজনক অনুমতি ও ইনস্টল-উৎসের সংকেত পর্যালোচনা করুন।")
                Button(onClick = onScan, modifier = Modifier.fillMaxWidth()) { Text("নিরাপত্তা স্ক্যান শুরু করুন") }
                HorizontalDivider()
                Text("Permission Audit", style = MaterialTheme.typography.titleLarge)
                Text("কোন অ্যাপ কোন সংবেদনশীল অনুমতি চেয়েছে এবং বর্তমানে কোনটি চালু আছে দেখুন।")
                OutlinedButton(onClick = onAudit, modifier = Modifier.fillMaxWidth()) { Text("অনুমতি পরীক্ষা করুন") }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("গুরুত্বপূর্ণ সীমাবদ্ধতা", style = MaterialTheme.typography.titleMedium)
                Text("এটি প্রাথমিক ঝুঁকি বিশ্লেষণ; পূর্ণ অ্যান্টিভাইরাস নয় এবং সব ম্যালওয়্যার শনাক্ত করার নিশ্চয়তা দেয় না।")
            }
        }
    }
}

@Composable
private fun PermissionScreen(modifier: Modifier, apps: List<AppPermission>, loaded: Boolean, onRefresh: () -> Unit) {
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("App Permission Audit", style = MaterialTheme.typography.titleLarge)
                Text("Launcher-এ দেখা যায় এমন অ্যাপ", style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "Refresh") }
        }
        if (!loaded) {
            Text("তালিকা দেখতে Refresh চাপুন।", modifier = Modifier.padding(12.dp))
        } else if (apps.isEmpty()) {
            Text("কোনো অ্যাপের তথ্য পাওয়া যায়নি।", modifier = Modifier.padding(12.dp))
        } else {
            Text("${apps.size}টি অ্যাপ পাওয়া গেছে। এখানে ঘোষিত সংবেদনশীল অনুমতি এবং Android-এ বর্তমানে অনুমতি দেওয়া আছে কি না দেখানো হচ্ছে। সব সিস্টেম বা নন-লঞ্চার অ্যাপ এতে নাও থাকতে পারে।", style = MaterialTheme.typography.bodySmall)
            LazyColumn(contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(apps, key = { it.packageName }) { app ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(app.label, style = MaterialTheme.typography.titleMedium)
                            Text(app.packageName, style = MaterialTheme.typography.labelSmall)
                            if (app.permissions.isEmpty()) Text("তালিকাভুক্ত সংবেদনশীল অনুমতি চাওয়া হয়নি।", style = MaterialTheme.typography.bodySmall)
                            app.permissions.forEach { permission ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(if (permission.granted) Icons.Default.CheckCircle else Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (permission.granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(permission.label, style = MaterialTheme.typography.bodySmall)
                                        Text(if (permission.granted) "অনুমতি বর্তমানে দেওয়া আছে" else "অনুমতি বর্তমানে দেওয়া নেই", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideScreen(modifier: Modifier) {
    val tips = listOf(
        "Play Store → Profile → Play Protect → Scan চালান।",
        "Settings → Privacy → Permission manager থেকে ক্যামেরা, মাইক্রোফোন ও লোকেশন অনুমতি পর্যালোচনা করুন।",
        "অপরিচিত উৎস থেকে APK ইনস্টল করবেন না।",
        "অচেনা অ্যাপকে Accessibility বা Device admin অনুমতি দেবেন না।",
        "ফোন ও অ্যাপ নিয়মিত আপডেট রাখুন এবং শক্তিশালী স্ক্রিন লক ব্যবহার করুন।"
    )
    LazyColumn(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("সহজ নিরাপত্তা নির্দেশিকা", style = MaterialTheme.typography.headlineSmall) }
        items(tips) { tip -> Card(Modifier.fillMaxWidth()) { Text(tip, Modifier.padding(16.dp)) } }
        item { Text("মনে রাখুন: কোনো একক অ্যাপ সম্পূর্ণ নিরাপত্তার নিশ্চয়তা দিতে পারে না।", style = MaterialTheme.typography.bodySmall) }
    }
}
