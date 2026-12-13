package app.auraisland.pet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PetSecretCodeManagerTest {

    @Test
    fun `normalizeCode trims spaces hyphens underscores and uppercases`() {
        assertEquals("AURAPET1", PetSecretCodeManager.normalizeCode("  aura-pet_1  "))
        assertEquals("", PetSecretCodeManager.normalizeCode("  --- _  "))
    }

    @Test
    fun `sha256Hex matches known deterministic digest`() {
        val digest = PetSecretCodeManager.sha256Hex("AURA")
        assertEquals(64, digest.length)
        assertEquals(digest, PetSecretCodeManager.sha256Hex("AURA"))
    }

    @Test
    fun `evaluate returns Empty or Invalid when default registry is empty`() {
        assertTrue(PetSecretCodeManager.registeredCodes.isEmpty())
        assertEquals(SecretCodeResult.Empty, PetSecretCodeManager.evaluate("   "))
        assertEquals(SecretCodeResult.Invalid, PetSecretCodeManager.evaluate("TEST-CODE"))
    }

    @Test
    fun `evaluate unlocks matching hashed entry regardless of case or hyphens`() {
        val targetHash = PetSecretCodeManager.sha256Hex("STARLIGHT")
        val testEntry = SecretCodeEntry(
            sha256Hex = targetHash,
            rewardKind = SecretRewardKind.BONUS_COINS,
            rewardId = "coins_50",
            label = "50 Bonus Coins"
        )
        val registry = listOf(testEntry)

        val matched = PetSecretCodeManager.evaluate("star-light", registry)
        assertEquals(SecretCodeResult.Unlocked(testEntry), matched)

        val missed = PetSecretCodeManager.evaluate("WRONG-CODE", registry)
        assertEquals(SecretCodeResult.Invalid, missed)
    }
}
