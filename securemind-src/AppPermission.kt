package com.securemindai.app.ui

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

data class PermissionDetail(val label: String, val permissionName: String, val granted: Boolean)
data class AppPermission(
    val label: String,
    val packageName: String,
    val permissions: List<PermissionDetail>,
    val isSystemApp: Boolean = false,
    val installerPackage: String? = null,
    val versionName: String? = null,
    val targetSdk: Int = 0,
    val isDebuggable: Boolean = false,
    val allowsBackup: Boolean = false,
    val signingCertificateSha256: String? = null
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

private val packageAuditFlags: Int
    get() = PackageManager.GET_PERMISSIONS or
        if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES
        else PackageManager.GET_SIGNATURES

@Suppress("DEPRECATION")
private fun installedPackagesWithDetails(pm: PackageManager) =
    if (Build.VERSION.SDK_INT >= 33) {
        pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(packageAuditFlags.toLong()))
    } else {
        pm.getInstalledPackages(packageAuditFlags)
    }

@Suppress("DEPRECATION")
private fun signingFingerprint(packageInfo: android.content.pm.PackageInfo): String? {
    val certificates = if (Build.VERSION.SDK_INT >= 28) {
        packageInfo.signingInfo?.apkContentsSigners
    } else {
        packageInfo.signatures
    }
    val certificate = certificates?.firstOrNull() ?: return null
    val digest = MessageDigest.getInstance("SHA-256").digest(certificate.toByteArray())
    return digest.joinToString("") { "%02X".format(it) }
}

@Suppress("DEPRECATION")
fun loadInstalledApps(context: Context): List<AppPermission> {
    val pm = context.packageManager
    return installedPackagesWithDetails(pm).mapNotNull { packageInfo ->
        val packageName = packageInfo.packageName
        val appInfo = packageInfo.applicationInfo ?: return@mapNotNull null
        val requested = packageInfo.requestedPermissions?.toSet().orEmpty()
        val details = sensitivePermissions.mapNotNull { (permission, label) ->
            if (permission !in requested) return@mapNotNull null
            PermissionDetail(
                label = label,
                permissionName = permission,
                granted = pm.checkPermission(permission, packageName) == PackageManager.PERMISSION_GRANTED
            )
        }
        val installer = try {
            if (Build.VERSION.SDK_INT >= 30) pm.getInstallSourceInfo(packageName).installingPackageName
            else pm.getInstallerPackageName(packageName)
        } catch (_: Exception) {
            null
        }
        val label = runCatching { appInfo.loadLabel(pm).toString() }.getOrDefault(packageName)

        AppPermission(
            label = label,
            packageName = packageName,
            permissions = details,
            isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
            installerPackage = installer,
            versionName = packageInfo.versionName,
            targetSdk = appInfo.targetSdkVersion,
            isDebuggable = (appInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0,
            allowsBackup = (appInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0,
            signingCertificateSha256 = signingFingerprint(packageInfo)
        )
    }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
}
