package com.securemindai.app

import android.os.Bundle
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.securemindai.app.ui.AppPermission
import com.securemindai.app.ui.SecurityScanScreen
import com.securemindai.app.ui.loadLaunchableApps
import com.securemindai.app.ui.PhishingCheckScreen
import com.securemindai.app.ui.NetworkSecurityScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SecureMindApp(onLoadApps = { loadLaunchableApps(this) }) }
    }
}

private enum class Page { HOME, SCAN, PERMISSIONS, TOOLS, GUIDE, PHISHING, NETWORK }

private val DeepNavy = Color(0xFF07151D)
private val Panel = Color(0xFF102630)
private val Mint = Color(0xFF55D6B2)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SecureMindApp(onLoadApps: () -> List<AppPermission>) {
    var page by remember { mutableStateOf(Page.HOME) }
    var apps by remember { mutableStateOf(emptyList<AppPermission>()) }
    var loaded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var packageAlert by remember { mutableStateOf<String?>(null) }

    DisposableEffect(context) {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                intent ?: return
                if (intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return
                val packageName = intent.data?.schemeSpecificPart ?: "অজানা অ্যাপ"
                packageAlert = when (intent.action) {
                    Intent.ACTION_PACKAGE_ADDED -> "নতুন অ্যাপ ইনস্টল হয়েছে: $packageName"
                    Intent.ACTION_PACKAGE_REMOVED -> "একটি অ্যাপ সরানো হয়েছে: $packageName"
                    else -> null
                }
            }
        }
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    LaunchedEffect(packageAlert) {
        val message = packageAlert ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        packageAlert = null
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Mint,
        onPrimary = Color(0xFF05231D),
        secondary = Color(0xFF80B9FF),
        background = DeepNavy,
        surface = Panel,
        surfaceVariant = Color(0xFF183641),
        onSurface = Color(0xFFEAF4F5),
        onBackground = Color(0xFFEAF4F5),
        error = Color(0xFFFF7777)
    )) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = DeepNavy,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("SecureMind", style = MaterialTheme.typography.titleLarge)
                            Text("MOBILE SECURITY CENTER", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary)
                        }
                    },
                    navigationIcon = {
                        Icon(Icons.Default.Shield, contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 16.dp).size(28.dp))
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepNavy)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Panel) {
                    NavigationBarItem(selected = page == Page.HOME, onClick = { page = Page.HOME },
                        icon = { Icon(Icons.Default.Home, null) }, label = { Text("Home") })
                    NavigationBarItem(selected = page == Page.SCAN, onClick = { page = Page.SCAN },
                        icon = { Icon(Icons.Default.Security, null) }, label = { Text("Scan") })
                    NavigationBarItem(selected = page == Page.PERMISSIONS, onClick = { page = Page.PERMISSIONS },
                        icon = { Icon(Icons.Default.Apps, null) }, label = { Text("Apps") })
                    NavigationBarItem(selected = page == Page.TOOLS || page == Page.GUIDE ||
                        page == Page.PHISHING || page == Page.NETWORK, onClick = { page = Page.TOOLS },
                        icon = { Icon(Icons.Default.Tune, null) }, label = { Text("Tools") })
                }
            }
        ) { padding ->
            when (page) {
                Page.HOME -> HomeScreen(
                    Modifier.padding(padding),
                    appCount = apps.size,
                    loaded = loaded,
                    onAudit = { apps = onLoadApps(); loaded = true; page = Page.PERMISSIONS },
                    onScan = { page = Page.SCAN },
                    onTools = { page = Page.TOOLS }
                )
                Page.SCAN -> SecurityScanScreen(Modifier.padding(padding), apps, loaded,
                    onScan = { apps = onLoadApps(); loaded = true })
                Page.PERMISSIONS -> PermissionScreen(Modifier.padding(padding), apps, loaded,
                    onRefresh = { apps = onLoadApps(); loaded = true })
                Page.TOOLS -> ToolsScreen(
                    Modifier.padding(padding),
                    onGuide = { page = Page.GUIDE },
                    onPhishing = { page = Page.PHISHING },
                    onNetwork = { page = Page.NETWORK }
                )
                Page.GUIDE -> GuideScreen(Modifier.padding(padding))
                Page.PHISHING -> PhishingCheckScreen(Modifier.padding(padding))
                Page.NETWORK -> NetworkSecurityScreen(Modifier.padding(padding))
            }
        }
    }
}

@Composable
private fun HomeScreen(
    modifier: Modifier = Modifier,
    appCount: Int,
    loaded: Boolean,
    onAudit: () -> Unit,
    onScan: () -> Unit,
    onTools: () -> Unit
) {
    LazyColumn(
        modifier.fillMaxSize().background(Brush.verticalGradient(listOf(DeepNavy, Color(0xFF0B202A))))
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("আপনার ডিজিটাল নিরাপত্তা", style = MaterialTheme.typography.headlineSmall)
                Text("এক জায়গা থেকে অ্যাপ, অনুমতি ও নেটওয়ার্কের ঝুঁকির সংকেত পর্যালোচনা করুন।",
                    style = MaterialTheme.typography.bodyMedium, color = Color(0xFFB4C9CF))
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF123B3A))
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, contentDescription = null,
                            tint = Mint, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("SECURITY OVERVIEW", style = MaterialTheme.typography.labelMedium, color = Mint)
                            Text("Device protection center", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                    Text(
                        if (loaded) "${appCount}টি দৃশ্যমান অ্যাপের তথ্য প্রস্তুত।" else "এখনও এই সেশনে অ্যাপ অডিট চালানো হয়নি।",
                        color = Color(0xFFD5E8E6)
                    )
                    Button(onClick = onScan, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = Color(0xFF06251E))) {
                        Icon(Icons.Default.Radar, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("START SECURITY SCAN")
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("APP INVENTORY", if (loaded) appCount.toString() else "—",
                    "দৃশ্যমান অ্যাপ", Modifier.weight(1f))
                MetricCard("SCAN STATUS", if (loaded) "Ready" else "Pending",
                    "এই সেশনের অবস্থা", Modifier.weight(1f))
            }
        }
        item {
            Text("SECURITY MODULES", style = MaterialTheme.typography.labelLarge, color = Mint)
        }
        item {
            FeatureCard(
                icon = Icons.Default.Apps,
                title = "App & Permission Audit",
                description = "কোন অ্যাপ কী সংবেদনশীল অনুমতি পেয়েছে এবং signing তথ্য কী—দেখুন।",
                action = "অ্যাপ অডিট খুলুন",
                onClick = onAudit
            )
        }
        item {
            FeatureCard(
                icon = Icons.Default.Tune,
                title = "Privacy & Network Tools",
                description = "Phishing link check, network status এবং নিরাপত্তা নির্দেশিকা।",
                action = "সব টুল দেখুন",
                onClick = onTools
            )
        }
        item {
            Text(
                "সততা নোট: SecureMind বর্তমানে স্থানীয় risk-indicator audit চালায়। এটি পূর্ণ malware signature antivirus নয় এবং নিরাপদ থাকার নিশ্চয়তা দেয় না।",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF9CB2BA)
            )
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = Mint)
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAC0C7))
        }
    }
}

@Composable
private fun FeatureCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    action: String,
    onClick: () -> Unit
) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = Mint)
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Text(description, color = Color(0xFFB4C9CF), style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(action) }
        }
    }
}

@Composable
private fun ToolsScreen(modifier: Modifier, onGuide: () -> Unit, onPhishing: () -> Unit, onNetwork: () -> Unit) {
    LazyColumn(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)) {
        item { Text("Security Tools", style = MaterialTheme.typography.headlineSmall) }
        item { Text("নিচের টুলগুলো আলাদাভাবে খুলে ব্যবহার করুন।", color = Color(0xFFB4C9CF)) }
        item {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = Mint)
                        Spacer(Modifier.width(10.dp))
                        Text("Live App Install Alerts", style = MaterialTheme.typography.titleMedium)
                    }
                    Text("SecureMind খোলা থাকা অবস্থায় নতুন app install বা uninstall হলে তাৎক্ষণিক in-app alert দেখাবে। অ্যাপ বন্ধ থাকলে এটি background monitoring নয়।",
                        color = Color(0xFFB4C9CF), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item { FeatureCard(Icons.Default.Link, "Phishing Link Check",
            "URL-এর গঠন ও পরিচিত সন্দেহজনক সংকেত পরীক্ষা করুন।", "লিংক পরীক্ষা খুলুন", onPhishing) }
        item { FeatureCard(Icons.Default.Wifi, "Network Status",
            "Android বর্তমানে Wi-Fi, mobile data, VPN ও internet validation সম্পর্কে কী জানে দেখুন।",
            "নেটওয়ার্ক পরীক্ষা খুলুন", onNetwork) }
        item { FeatureCard(Icons.Default.MenuBook, "Security Guide",
            "ফোন সুরক্ষিত রাখার বাস্তব Android সেটিংস ও করণীয় দেখুন।", "নির্দেশিকা খুলুন", onGuide) }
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
            Text("${apps.size}টি অ্যাপ পাওয়া গেছে। সংবেদনশীল অনুমতি, signing fingerprint এবং Android-এ পাওয়া metadata দেখানো হচ্ছে। সব installed app এতে নাও থাকতে পারে।",
                style = MaterialTheme.typography.bodySmall)
            LazyColumn(contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(apps, key = { it.packageName }) { app ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(app.label, style = MaterialTheme.typography.titleMedium)
                            Text(app.packageName, style = MaterialTheme.typography.labelSmall)
                            if (app.permissions.isEmpty()) Text("তালিকাভুক্ত সংবেদনশীল অনুমতি চাওয়া হয়নি।", style = MaterialTheme.typography.bodySmall)
                            app.permissions.forEach { permission ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(if (permission.granted) Icons.Default.CheckCircle else Icons.Default.Info,
                                        contentDescription = null, modifier = Modifier.size(16.dp),
                                        tint = if (permission.granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(permission.label, style = MaterialTheme.typography.bodySmall)
                                        Text(if (permission.granted) "অনুমতি বর্তমানে দেওয়া আছে" else "অনুমতি বর্তমানে দেওয়া নেই",
                                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            Text("Version: ${app.versionName ?: "অজানা"} • Target SDK: ${if (app.targetSdk > 0) app.targetSdk else "অজানা"}",
                                style = MaterialTheme.typography.labelSmall)
                            Text("Installer: ${app.installerPackage ?: "অজানা"} • Debuggable: ${if (app.isDebuggable) "হ্যাঁ" else "না"}",
                                style = MaterialTheme.typography.labelSmall)
                            app.signingCertificateSha256?.let {
                                Text("Signing SHA-256: ${it.take(32)}…", style = MaterialTheme.typography.labelSmall)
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
