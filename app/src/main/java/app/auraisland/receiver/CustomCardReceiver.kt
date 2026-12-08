package app.auraisland.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Color
import app.auraisland.AuraIslandApp
import app.auraisland.core.model.IslandActivity

/**
 * Extensible Custom Card API for Tasker, MacroDroid, Termux, ADB, or third-party apps.
 *
 * Example via ADB:
 * adb shell am broadcast -a app.auraisland.ACTION_SHOW_CARD \
 *   --es id "deploy_prod" \
 *   --es title "Deploying v2.4" \
 *   --es subtitle "Build pipeline running…" \
 *   --es badge "CI" \
 *   --ei progress 68 \
 *   --es accent_color "#CE93D8" \
 *   --el duration_ms 10000
 */
class CustomCardReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = AuraIslandApp.instance
        val settings = app.stateEngine.uiState.value.settings
        if (!settings.customIntentApiEnabled) return

        val requiredToken = settings.customApiSecretToken
        if (requiredToken.isNotBlank()) {
            val provided = intent.getStringExtra(EXTRA_TOKEN).orEmpty()
            if (provided != requiredToken) return
        }

        val id = "custom_" + (intent.getStringExtra(EXTRA_ID)?.takeIf { it.isNotBlank() } ?: "default")

        when (intent.action) {
            ACTION_DISMISS_CARD -> {
                app.stateEngine.removeActivity(id)
            }
            ACTION_SHOW_CARD, ACTION_UPDATE_CARD -> {
                val existing = if (intent.action == ACTION_UPDATE_CARD) {
                    app.stateEngine.getActivity(id) as? IslandActivity.CustomCard
                } else {
                    null
                }
                val title = intent.getStringExtra(EXTRA_TITLE)?.takeIf { it.isNotBlank() }
                    ?: existing?.title
                    ?: return
                val subtitle = if (intent.hasExtra(EXTRA_SUBTITLE)) {
                    intent.getStringExtra(EXTRA_SUBTITLE).orEmpty()
                } else {
                    existing?.subtitle.orEmpty()
                }
                val badge = if (intent.hasExtra(EXTRA_BADGE)) {
                    intent.getStringExtra(EXTRA_BADGE).orEmpty()
                } else {
                    existing?.badgeText.orEmpty()
                }
                val progressFraction = if (intent.hasExtra(EXTRA_PROGRESS)) {
                    val progressRaw = readIntExtraCompat(intent, EXTRA_PROGRESS, -1)
                    if (progressRaw in 0..100) progressRaw / 100f else null
                } else {
                    existing?.progressFraction
                }
                val actionUri = if (intent.hasExtra(EXTRA_ACTION_URI)) {
                    intent.getStringExtra(EXTRA_ACTION_URI)?.takeIf { it.isNotBlank() }
                } else {
                    existing?.actionUri
                }
                val durationMs = if (intent.hasExtra(EXTRA_DURATION_MS)) {
                    readLongExtraCompat(intent, EXTRA_DURATION_MS, -1L).takeIf { it > 0L }
                } else {
                    existing?.autoDismissMillis
                }
                val accentColor = if (intent.hasExtra(EXTRA_ACCENT_COLOR)) {
                    intent.getStringExtra(EXTRA_ACCENT_COLOR)?.let { hex ->
                        runCatching { Color.parseColor(hex).toLong() and 0xFFFFFFFFL }.getOrNull()
                    } ?: (existing?.accentColorArgb ?: 0xFFCE93D8L)
                } else {
                    existing?.accentColorArgb ?: 0xFFCE93D8L
                }

                app.stateEngine.upsertActivity(
                    IslandActivity.CustomCard(
                        id = id,
                        title = title,
                        subtitle = subtitle,
                        badgeText = badge,
                        progressFraction = progressFraction,
                        actionUri = actionUri,
                        accentColorArgb = accentColor,
                        autoDismissMillis = durationMs
                    )
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun readIntExtraCompat(intent: Intent, key: String, default: Int): Int {
        val raw = intent.extras?.get(key) ?: return default
        return when (raw) {
            is Number -> raw.toInt()
            is String -> raw.toIntOrNull() ?: default
            else -> default
        }
    }

    @Suppress("DEPRECATION")
    private fun readLongExtraCompat(intent: Intent, key: String, default: Long): Long {
        val raw = intent.extras?.get(key) ?: return default
        return when (raw) {
            is Number -> raw.toLong()
            is String -> raw.toLongOrNull() ?: default
            else -> default
        }
    }

    companion object {
        const val ACTION_SHOW_CARD = "app.auraisland.ACTION_SHOW_CARD"
        const val ACTION_UPDATE_CARD = "app.auraisland.ACTION_UPDATE_CARD"
        const val ACTION_DISMISS_CARD = "app.auraisland.ACTION_DISMISS_CARD"

        const val EXTRA_ID = "id"
        const val EXTRA_TITLE = "title"
        const val EXTRA_SUBTITLE = "subtitle"
        const val EXTRA_BADGE = "badge"
        const val EXTRA_PROGRESS = "progress"
        const val EXTRA_ACCENT_COLOR = "accent_color"
        const val EXTRA_ACTION_URI = "action_uri"
        const val EXTRA_DURATION_MS = "duration_ms"
        const val EXTRA_TOKEN = "token"
    }
}
