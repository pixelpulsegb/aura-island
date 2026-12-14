package app.auraisland.pet

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * Optional local-only companion pack extension contract.
 * Public builds omit any local source set, so [LocalPetPackLoader.pack] returns null cleanly.
 */
interface LocalPetPack {
    val species: List<PetSpecies>
    fun gridFor(speciesId: String, walkStep: Int, sleeping: Boolean): Array<String>?
    fun paletteFor(speciesId: String): Map<Char, Color>?
    fun bodyColorFor(speciesId: String): Color?

    fun drawSmooth(
        drawScope: DrawScope,
        speciesId: String,
        centerX: Float,
        bottomY: Float,
        unit: Float,
        walkStep: Int,
        sleeping: Boolean,
        blinking: Boolean,
        flipX: Boolean,
        alpha: Float
    ): Boolean = false

    fun smoothHeadTopOffsetUnits(speciesId: String, sleeping: Boolean): Float? = null
}

internal object LocalPetPackLoader {
    val pack: LocalPetPack? by lazy {
        runCatching {
            val cls = Class.forName("app.auraisland.pet.local.LocalPetPackProvider")
            cls.getDeclaredConstructor().newInstance() as? LocalPetPack
        }.getOrNull()
    }

    val extraSpecies: List<PetSpecies>
        get() = pack?.species.orEmpty()
}
