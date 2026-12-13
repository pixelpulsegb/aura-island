package app.auraisland.pet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PetSpriteRosterTest {

    @Test
    fun rosterHasFourteenUniqueSpeciesWithRoundTripIds() {
        assertEquals(14, PetSpecies.builtInEntries.size)
        val entries = PetSpecies.entries
        assertTrue(entries.size >= 14)

        val uniqueIds = entries.map { it.id }.toSet()
        assertEquals(entries.size, uniqueIds.size)

        entries.forEach { species ->
            assertEquals(species, PetSpecies.fromId(species.id))
            assertEquals(species, PetSpecies.fromId(species.name))
            assertTrue("defaultName blank for ${species.id}", species.defaultName.isNotBlank())
            assertTrue("speciesLabel blank for ${species.id}", species.speciesLabel.isNotBlank())
            assertTrue("tagline blank for ${species.id}", species.tagline.isNotBlank())
            assertTrue("unlockCostCoins negative for ${species.id}", species.unlockCostCoins >= 0)
            assertEquals("accentArgb not opaque for ${species.id}", 0xFFL, (species.accentArgb ushr 24) and 0xFFL)
            assertEquals("lightAccentArgb not opaque for ${species.id}", 0xFFL, (species.lightAccentArgb ushr 24) and 0xFFL)
        }

        assertEquals(PetSpecies.MOCHI_CAT, PetSpecies.fromId(null))
        assertEquals(PetSpecies.MOCHI_CAT, PetSpecies.fromId("unknown_species"))
    }

    @Test
    fun everySpeciesHasValid12x10FramesAndCompletePalette() {
        PetSpecies.entries.forEach { species ->
            val palette = PixelPetSprites.paletteForSpecies(species)
            assertTrue("Empty palette for ${species.id}", palette.isNotEmpty())

            val walk1 = PixelPetSprites.gridFor(species, walkStep = 0, sleeping = false)
            val walk2 = PixelPetSprites.gridFor(species, walkStep = 1, sleeping = false)
            val sleep = PixelPetSprites.gridFor(species, walkStep = 0, sleeping = true)

            assertFalse("walk1 and walk2 identical for ${species.id}", walk1.contentEquals(walk2))
            assertFalse("walk1 and sleep identical for ${species.id}", walk1.contentEquals(sleep))

            val frames = listOf("walk1" to walk1, "walk2" to walk2, "sleep" to sleep)
            frames.forEach { (frameName, grid) ->
                assertEquals(
                    "${species.id} $frameName must have 10 rows",
                    10,
                    grid.size
                )
                grid.forEachIndexed { rowIdx, row ->
                    assertEquals(
                        "${species.id} $frameName row $rowIdx must have length 12",
                        12,
                        row.length
                    )
                    row.forEachIndexed { colIdx, ch ->
                        if (ch != '.') {
                            assertTrue(
                                "${species.id} $frameName ($rowIdx,$colIdx) char '$ch' missing from palette",
                                ch in palette
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun accessoriesHasTwelveUnlockablesPlusNoneWithRoundTripIds() {
        assertEquals(13, PetAccessory.entries.size)
        val uniqueIds = PetAccessory.entries.map { it.id }.toSet()
        assertEquals(13, uniqueIds.size)

        PetAccessory.entries.forEach { acc ->
            assertEquals(acc, PetAccessory.fromId(acc.id))
            assertEquals(acc, PetAccessory.fromId(acc.name))
            assertTrue("displayName blank for ${acc.id}", acc.displayName.isNotBlank())
            assertTrue("emoji blank for ${acc.id}", acc.emoji.isNotBlank())
            assertTrue("costCoins negative for ${acc.id}", acc.costCoins >= 0)
        }
        assertEquals(PetAccessory.NONE, PetAccessory.fromId(null))
        assertEquals(PetAccessory.NONE, PetAccessory.fromId("missing_acc"))
    }
}
