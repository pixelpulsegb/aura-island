package app.auraisland.integration

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import app.auraisland.BuildConfig
import app.auraisland.shizuku.IShizukuShellService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

data class ShizukuStatus(
    val isInstalled: Boolean = false,
    val isBinderAlive: Boolean = false,
    val isPermissionGranted: Boolean = false,
    val isServiceBound: Boolean = false,
    val privilegeUid: Int? = null,
    val lastActionMessage: String? = null
) {
    val isReady: Boolean get() = isBinderAlive && isPermissionGranted
}

class ShizukuBridge(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val _status = MutableStateFlow(ShizukuStatus())
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    @Volatile
    private var shellService: IShizukuShellService? = null

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(context.packageName, ShizukuShellService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("shizuku_shell")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            shellService = if (service != null && service.pingBinder()) {
                IShizukuShellService.Stub.asInterface(service)
            } else {
                null
            }
            _status.update { it.copy(isServiceBound = shellService != null) }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            shellService = null
            _status.update { it.copy(isServiceBound = false) }
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
        bindIfPermitted()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        shellService = null
        refreshStatus()
    }

    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { reqCode, grantResult ->
        if (reqCode == REQUEST_CODE) {
            refreshStatus()
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                bindIfPermitted()
            }
        }
    }

    fun init() {
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
        }
        refreshStatus()
        bindIfPermitted()
    }

    fun refreshStatus() {
        val installed = SHIZUKU_PACKAGES.any { pkg ->
            runCatching {
                context.packageManager.getPackageInfo(pkg, 0)
                true
            }.getOrDefault(false)
        }

        val alive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val granted = alive && runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        val uid = if (alive) runCatching { Shizuku.getUid() }.getOrNull() else null

        _status.update {
            it.copy(
                isInstalled = installed,
                isBinderAlive = alive,
                isPermissionGranted = granted,
                isServiceBound = shellService != null && granted,
                privilegeUid = uid
            )
        }
    }

    fun requestPermission() {
        refreshStatus()
        if (!runCatching { Shizuku.pingBinder() }.getOrDefault(false)) {
            val opened = openShizukuManagerApp()
            _status.update {
                it.copy(
                    lastActionMessage = if (opened) {
                        "Opened Shizuku/Shevery — authorize Aura Island, then return."
                    } else {
                        "Start Shizuku/Shevery first, then tap Refresh."
                    }
                )
            }
            return
        }
        runCatching { Shizuku.requestPermission(REQUEST_CODE) }
            .onFailure { err ->
                openShizukuManagerApp()
                _status.update {
                    it.copy(lastActionMessage = "Authorize in Shizuku app (${err.message ?: "pending"})")
                }
            }
    }

    private fun openShizukuManagerApp(): Boolean {
        for (pkg in SHIZUKU_PACKAGES) {
            val launch = context.packageManager.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { context.startActivity(launch) }.isSuccess) return true
            }
        }
        return false
    }

    fun bindIfPermitted() {
        val alive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val granted = alive && runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        if (granted && shellService == null) {
            runCatching { Shizuku.bindUserService(userServiceArgs, serviceConnection) }
        }
    }

    /**
     * Grants optional system permissions & allows Notification Listener directly via Shizuku
     * (no fighting Android's "Restricted Settings" dialog).
     */
    fun grantElevatedPermissions(onComplete: () -> Unit = {}) {
        scope.launch(Dispatchers.IO) {
            val svc = shellService
            if (svc == null) {
                bindIfPermitted()
                _status.update { it.copy(lastActionMessage = "Binding Shizuku service — tap once more.") }
                return@launch
            }
            val pkg = context.packageName
            runCatching {
                svc.exec("appops set $pkg WRITE_SETTINGS allow")
                svc.exec("pm grant $pkg android.permission.POST_NOTIFICATIONS")
                svc.exec("pm grant $pkg android.permission.BLUETOOTH_CONNECT")
                svc.exec("cmd notification allow_listener $pkg/$pkg.service.IslandNotificationListenerService")
                svc.exec("cmd notification allow_dnd $pkg")
            }
            _status.update { it.copy(lastActionMessage = "Permissions granted via Shizuku!") }
            withContext(Dispatchers.Main) {
                onComplete()
            }
        }
    }

    /**
     * Suppresses duplicate stock Android heads-up notification popups while Aura Island is active.
     */
    fun setHeadsUpSuppressed(suppress: Boolean, silent: Boolean = false) {
        scope.launch(Dispatchers.IO) {
            val svc = shellService ?: return@launch
            val value = if (suppress) "0" else "1"
            runCatching {
                svc.exec("settings put global heads_up_notifications_enabled $value")
            }
            if (!silent) {
                _status.update {
                    it.copy(
                        lastActionMessage = if (suppress) {
                            "Stock heads-up banners suppressed via Shizuku"
                        } else {
                            "Stock heads-up banners restored"
                        }
                    )
                }
            }
        }
    }

    /**
     * Adjusts display brightness using Android's native DisplayManager percentage API,
     * which preserves Adaptive Brightness so the system automatically adapts again to ambient light.
     */
    fun setDisplayBrightnessPercent(percent: Int): Boolean {
        val svc = shellService ?: return false
        val clamped = percent.coerceIn(1, 100)
        scope.launch(Dispatchers.IO) {
            runCatching {
                svc.exec("cmd display set-brightness $clamped --unit percentage")
            }
        }
        return true
    }

    /**
     * Reads current perceptual display brightness percentage (0..100) via DisplayManager.
     */
    fun getDisplayBrightnessPercent(onResult: (Int?) -> Unit) {
        val svc = shellService
        if (svc == null) {
            onResult(null)
            return
        }
        scope.launch(Dispatchers.IO) {
            val parsed = runCatching {
                val out = svc.exec("cmd display get-brightness --unit percentage")
                Regex("""\d+(?:\.\d+)?""").find(out)?.value?.toFloatOrNull()?.toInt()?.coerceIn(0, 100)
            }.getOrNull()
            withContext(Dispatchers.Main) {
                onResult(parsed)
            }
        }
    }

    fun setAdaptiveBrightnessMode(enabled: Boolean): Boolean {
        val svc = shellService ?: return false
        val mode = if (enabled) "1" else "0"
        scope.launch(Dispatchers.IO) {
            runCatching {
                svc.exec("settings put system screen_brightness_mode $mode")
            }
        }
        return true
    }

    /**
     * Hides or restores Android's system status bar notification icons on the left side via Shizuku.
     * On Pixel Android 16/17 (NotificationClutterModel):
     *   0 = ShowAll, 1 = HideSilent (default), 2 = ShowNone (hide all status bar notification icons).
     */
    fun setStatusBarNotifIconsHidden(hide: Boolean, silent: Boolean = false) {
        scope.launch(Dispatchers.IO) {
            val svc = shellService ?: return@launch
            val prefs = context.getSharedPreferences("aura_island_shizuku_backup", Context.MODE_PRIVATE)
            runCatching {
                if (hide) {
                    val cur = svc.exec("settings get secure notification_icons_status").trim()
                    if (cur == "0" || cur == "1") {
                        prefs.edit().putString("prev_notif_icons_status", cur).apply()
                    }
                    svc.exec("settings put secure notification_icons_status 2")
                } else {
                    val restoreVal = prefs.getString("prev_notif_icons_status", "1")
                        ?.takeIf { it == "0" || it == "1" }
                        ?: "1"
                    svc.exec("settings put secure notification_icons_status $restoreVal")
                }
            }
            if (!silent) {
                _status.update {
                    it.copy(
                        lastActionMessage = if (hide) {
                            "Status bar notification icons hidden via Shizuku"
                        } else {
                            "Status bar notification icons restored"
                        }
                    )
                }
            }
        }
    }

    companion object {
        private const val REQUEST_CODE = 4201
        private val SHIZUKU_PACKAGES = listOf(
            "com.hamondev.shevery",
            "moe.shizuku.privileged.api"
        )
    }
}
