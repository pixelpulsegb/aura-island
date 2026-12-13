package app.auraisland.pet

import java.security.MessageDigest
import java.util.Locale

enum class SecretRewardKind {
    PET_SPECIES,
    ACCESSORY,
    BONUS_COINS
}

data class SecretCodeEntry(
    val sha256Hex: String,
    val rewardKind: SecretRewardKind,
    val rewardId: String,
    val label: String
)

sealed interface SecretCodeResult {
    data class Unlocked(val entry: SecretCodeEntry) : SecretCodeResult
    data object Empty : SecretCodeResult
    data object Invalid : SecretCodeResult
}

/**
 * 100% offline SHA-256 secret code framework for Pet Studio.
 * No hidden characters or codes are registered yet; codes are matched purely by hash on-device.
 */
object PetSecretCodeManager {

    val registeredCodes: List<SecretCodeEntry> = emptyList()

    fun normalizeCode(raw: String): String =
        raw.trim()
            .uppercase(Locale.US)
            .replace(" ", "")
            .replace("-", "")
            .replace("_", "")

    fun sha256Hex(normalized: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(normalized.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            for (b in digest) {
                append("%02x".format(Locale.US, b.toInt() and 0xFF))
            }
        }
    }

    fun evaluate(
        rawCode: String,
        registry: List<SecretCodeEntry> = registeredCodes
    ): SecretCodeResult {
        val normalized = normalizeCode(rawCode)
        if (normalized.isEmpty()) return SecretCodeResult.Empty
        val digestHex = sha256Hex(normalized)
        val matched = registry.firstOrNull { it.sha256Hex.equals(digestHex, ignoreCase = true) }
        return if (matched != null) {
            SecretCodeResult.Unlocked(matched)
        } else {
            SecretCodeResult.Invalid
        }
    }
}
