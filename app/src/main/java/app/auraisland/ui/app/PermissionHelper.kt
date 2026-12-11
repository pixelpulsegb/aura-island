package app.auraisland.ui.app

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.content.ContextCompat
import app.auraisland.service.IslandAccessibilityService
import app.auraisland.service.IslandNotificationListenerService

data class PermissionStatus(
    val accessibilityEnabled: Boolean,
    val notificationAccessEnabled: Boolean,
    val bluetoothConnectGranted: Boolean,
    val postNotificationsGranted: Boolean,
    val writeSettingsGranted: Boolean,
    val dndPolicyGranted: Boolean,
    val activityRecognitionGranted: Boolean = false,
    val healthConnectStepsGranted: Boolean = false
) {
    val coreReady: Boolean get() = accessibilityEnabled && notificationAccessEnabled
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String
)

object PermissionHelper {

    fun checkAll(context: Context): PermissionStatus {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return PermissionStatus(
            accessibilityEnabled = isAccessibilityEnabled(context),
            notificationAccessEnabled = isNotificationListenerEnabled(context),
            bluetoothConnectGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED,
            postNotificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            },
            writeSettingsGranted = Settings.System.canWrite(context),
            dndPolicyGranted = nm.isNotificationPolicyAccessGranted,
            activityRecognitionGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED,
            healthConnectStepsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ContextCompat.checkSelfPermission(
                    context,
                    "android.permission.health.READ_STEPS"
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                false
            }
        )
    }

    fun isAccessibilityEnabled(context: Context): Boolean {
        val expected = ComponentName(context, IslandAccessibilityService::class.java)
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        val activeByManager = am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            ?.any { info ->
                val svc = info.resolveInfo?.serviceInfo ?: return@any false
                svc.packageName == expected.packageName && svc.name == expected.className
            } == true
        if (activeByManager) return true

        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        return matchesComponentList(enabled, expected)
    }

    fun isNotificationListenerEnabled(context: Context): Boolean {
        val expected = ComponentName(context, IslandNotificationListenerService::class.java)
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        return matchesComponentList(enabled, expected)
    }

    private fun matchesComponentList(rawColonList: String, expected: ComponentName): Boolean {
        if (rawColonList.isBlank()) return false
        val fullName = expected.flattenToString()
        val shortName = expected.flattenToShortString()
        return rawColonList.split(':').any { entry ->
            val trimmed = entry.trim()
            if (trimmed.isEmpty()) return@any false
            val parsed = ComponentName.unflattenFromString(trimmed)
            parsed == expected ||
                trimmed.equals(fullName, ignoreCase = true) ||
                trimmed.equals(shortName, ignoreCase = true)
        }
    }

    fun openAccessibilitySettings(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openNotificationListenerSettings(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openWriteSettings(context: Context) {
        context.startActivity(
            Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openDndPolicySettings(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openAppInfoSettings(context: Context) {
        context.startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun loadLaunchableApps(context: Context): List<InstalledAppInfo> = runCatching {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(intent, 0)
            .map { resolveInfo ->
                val pkg = resolveInfo.activityInfo.packageName
                val label = resolveInfo.loadLabel(pm).toString()
                InstalledAppInfo(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .filterNot { it.packageName == context.packageName }
            .sortedBy { it.label.lowercase() }
    }.getOrDefault(emptyList())
}
