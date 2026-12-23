package com.securemindai.app.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

data class PermissionDetail(val label: String, val permissionName: String, val granted: Boolean)
data class AppPermission(
    val label: String,
    val packageName: String,
    val permissions: List<PermissionDetail>,
    val isSystemApp: Boolean = false,
    val installerPackage: String? = null
)

private val sensitivePermissions = linkedMapOf(
    "android.permission.CAMERA" to "Camera",
    "android.permission.RECORD_AUDIO" to "Microphone",
    "android.permission.ACCESS_FINE_LOCATION" to "Precise location",
    "android.permission.ACCESS_COARSE_LOCATION" to "Approximate location",
    "android.permission.READ_CONTACTS" to "Contacts",
    "android.permission.WRITE_CONTACTS" to "Modify contacts",
    "android.permission.READ_CALENDAR" to "Calendar",
    "android.permission.WRITE_CALENDAR" to "Modify calendar",
    "android.permission.READ_CALL_LOG" to "Call log",
    "android.permission.WRITE_CALL_LOG" to "Modify call log",
    "android.permission.READ_SMS" to "Read SMS",
    "android.permission.SEND_SMS" to "Send SMS",
    "android.permission.RECEIVE_SMS" to "Receive SMS",
    "android.permission.READ_PHONE_STATE" to "Phone state",
    "android.permission.CALL_PHONE" to "Make phone calls",
    "android.permission.BODY_SENSORS" to "Body sensors"
)

@Suppress("DEPRECATION")
fun loadLaunchableApps(context: Context): List<AppPermission> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val resolved = if (Build.VERSION.SDK_INT >= 33) pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0)) else pm.queryIntentActivities(intent, 0)
    return resolved.mapNotNull { info ->
        val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
        val packageInfo = try {
            if (Build.VERSION.SDK_INT >= 33) pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
            else pm.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS)
        } catch (_: Exception) { return@mapNotNull null }
        val requested = packageInfo.requestedPermissions?.toSet().orEmpty()
        val details = sensitivePermissions.mapNotNull { (permission, label) ->
            if (permission !in requested) return@mapNotNull null
            PermissionDetail(label, permission, pm.checkPermission(permission, pkg) == PackageManager.PERMISSION_GRANTED)
        }
        val installer = try {
            if (Build.VERSION.SDK_INT >= 30) pm.getInstallSourceInfo(pkg).installingPackageName else pm.getInstallerPackageName(pkg)
        } catch (_: Exception) { null }
        AppPermission(
            label = info.loadLabel(pm).toString(),
            packageName = pkg,
            permissions = details,
            isSystemApp = (packageInfo.applicationInfo?.flags?.and(android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0),
            installerPackage = installer
        )
    }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
}
