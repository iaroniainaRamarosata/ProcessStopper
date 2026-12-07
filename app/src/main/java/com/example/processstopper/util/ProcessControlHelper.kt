package com.example.processstopper.util

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.text.TextUtils
import com.example.processstopper.model.AppProcessInfo
import com.example.processstopper.service.AppKillerAccessibilityService

object ProcessControlHelper {

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val expectedComponent = "${context.packageName}/${AppKillerAccessibilityService::class.java.canonicalName}"
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expectedComponent, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    fun getInstalledAndRecentApps(context: Context): List<AppProcessInfo> {
        val pm = context.packageManager
        val recentUsageMap = mutableMapOf<String, Long>()

        if (hasUsageStatsPermission(context)) {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()
            val stats = usm.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                now - 1000L * 60 * 60 * 24,
                now
            )
            stats?.forEach { stat ->
                if (stat.lastTimeUsed > 0L) {
                    val prev = recentUsageMap[stat.packageName] ?: 0L
                    if (stat.lastTimeUsed > prev) {
                        recentUsageMap[stat.packageName] = stat.lastTimeUsed
                    }
                }
            }
        }

        val installed = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        return installed
            .filter { appInfo ->
                val isSelf = appInfo.packageName == context.packageName
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val isUpdatedSystem = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                !isSelf && (!isSystem || isUpdatedSystem)
            }
            .map { appInfo ->
                val lastUsed = recentUsageMap[appInfo.packageName] ?: 0L
                val isRecent = lastUsed > (System.currentTimeMillis() - 1000L * 60 * 60 * 6)
                AppProcessInfo(
                    appName = pm.getApplicationLabel(appInfo).toString(),
                    packageName = appInfo.packageName,
                    icon = pm.getApplicationIcon(appInfo),
                    lastTimeUsed = lastUsed,
                    isRecentlyActive = isRecent
                )
            }
            .sortedWith(
                compareByDescending<AppProcessInfo> { it.lastTimeUsed }
                    .thenBy { it.appName.lowercase() }
            )
    }

    fun killBackgroundProcess(context: Context, packageName: String) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        am.killBackgroundProcesses(packageName)
    }

    fun forceStopWithRoot(packageName: String): Boolean {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", "am force-stop $packageName"))
            process.waitFor() == 0
        } catch (_: Exception) {
            false
        }
    }

    fun openAppInfoForForceStop(context: Context, packageName: String) {
        AppKillerAccessibilityService.enqueuePackage(packageName)
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
