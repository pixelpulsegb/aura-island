package app.auraisland.pet

import androidx.compose.ui.graphics.Color

/**
 * High-craft 12x10 pixel-art sprite pack B (companions 6-10):
 * - star_corgi (Biscuit — Pembroke Corgi)
 * - bubble_otter (Nori — Sea Otter)
 * - ember_dragon (Ignis — Baby Dragon)
 * - luna_owl (Hoot — Moon Owl)
 * - cosmo_alien (Nova — Star Slime)
 *
 * Conventions:
 * - Every grid is exactly 10 rows x 12 columns.
 * - '.' is transparent.
 * - 'K' on rows <= 4 blinks to [bodyColorFor] during awake blink frames.
 * - Sleep poses occupy rows 3..8 with rows 0..2 and 9 transparent.
 */
internal object PetSpritePackB {

    // --- 6. star_corgi (Biscuit — Pembroke Corgi) ---
    private val corgiWalk1 = arrayOf(
        "GG........GG",
        "GPPG....GPPG",
        ".DGGGWWGGGD.",
        ".GGGGWWGGGG.",
        ".GGKWWWWKGG.",
        ".GWWWKKWWWG.",
        ".GDDWPPWDDG.",
        "GGGGWWWWGGGG",
        "DGGGWWWWGGGD",
        ".WW......WW."
    )
    private val corgiWalk2 = arrayOf(
        ".GG......GG.",
        "GPPG....GPPG",
        ".DGGGWWGGGD.",
        ".GGGGWWGGGG.",
        ".GGKWWWWKGG.",
        ".GWWWKKWWWG.",
        ".GDDWPPWDDG.",
        "GGGGWWWWGGGG",
        ".GGGWWWWGGG.",
        "...WW..WW..."
    )
    private val corgiSleep = arrayOf(
        "............",
        "............",
        "............",
        "GG........GG",
        "GPPG....GPPG",
        ".GGGGWWGGGG.",
        ".GGDDWWDDGG.",
        "GGGGWWWWGGGG",
        ".WWGGGGGGWW.",
        "............"
    )

    // --- 7. bubble_otter (Nori — Sea Otter) ---
    private val otterWalk1 = arrayOf(
        ".DD.BBBB.DD.",
        ".DBBBBBBBBD.",
        ".BBCCCCCCBB.",
        ".BCKCCCCKCB.",
        ".BCPCDDCCPB.",
        "..BBCCCCBB..",
        ".BBDSLLSDBB.",
        ".BBCDSSDCBB.",
        ".BBBCCCCBBB.",
        "..DD....DD.."
    )
    private val otterWalk2 = arrayOf(
        ".DD.BBBB.DD.",
        ".DBBBBBBBBD.",
        ".BBCCCCCCBB.",
        ".BCKCCCCKCB.",
        ".BCPCDDCCPB.",
        "..BDSLLSDB..",
        ".BBCDSSDCBB.",
        ".BBBCCCCBBB.",
        "..BBCCCCBB..",
        "...DD..DD..."
    )
    private val otterSleep = arrayOf(
        "............",
        "............",
        "............",
        ".DD.BBBB.DD.",
        ".DBCCCCCCBD.",
        ".BCDDCCDDCB.",
        ".BBDSLLSDBB.",
        ".BBCDSSDCBB.",
        "..DDCCCCDD..",
        "............"
    )

    // --- 8. ember_dragon (Ignis — Baby Dragon) ---
    private val dragonWalk1 = arrayOf(
        "..G......G..",
        "..AA.RR.AA..",
        "..RRRRRRRR..",
        ".RRKRRRRKRR.",
        ".RRRDRRDRRR.",
        "D..RRRRRR..D",
        "DDRRGGGGRRDD",
        ".DRRAAAARRD.",
        "..RRGGGGRR..",
        ".GGR....RGG."
    )
    private val dragonWalk2 = arrayOf(
        "..G......G..",
        "..AA.RR.AA..",
        "..RRRRRRRR..",
        ".RRKRRRRKRR.",
        "DRRRDRRDRRRD",
        "DDRRRRRRRRDD",
        ".DRRGGGGRRD.",
        "..RRAAAARR..",
        "..RRGGGGRR..",
        "..GGR..RGG.."
    )
    private val dragonSleep = arrayOf(
        "............",
        "............",
        "............",
        "..G......G..",
        "..AARRRRAA..",
        ".RRDDRRDDRR.",
        "DDRRGGGGRRDD",
        ".DRRAAAARRD.",
        "..GGRRRRGG..",
        "............"
    )

    // --- 9. luna_owl (Hoot — Moon Owl) ---
    private val owlWalk1 = arrayOf(
        "DD........DD",
        ".DVVVVVVVVD.",
        ".VCCCVVCCCV.",
        ".VCKCVVCKCV.",
        ".VCKCGGCKCV.",
        ".DVCCVVCCVD.",
        ".DVVLVVLVVD.",
        ".DVLVLLVLVD.",
        "..DVLLLLVD..",
        "..GG....GG.."
    )
    private val owlWalk2 = arrayOf(
        ".DD......DD.",
        ".DVVVVVVVVD.",
        ".VCCCVVCCCV.",
        ".VCKCVVCKCV.",
        ".VCKCGGCKCV.",
        "DDVCCVVCCVDD",
        "DDVVLVVLVVDD",
        ".DVLVLLVLVD.",
        "..DVLLLLVD..",
        "...GG..GG..."
    )
    private val owlSleep = arrayOf(
        "............",
        "............",
        "............",
        ".DD.VVVV.DD.",
        ".VCCCVVCCCV.",
        ".VCDDGGDDCV.",
        ".DVVLVVLVVD.",
        ".DVLVLLVLVD.",
        "..GGVVVVGG..",
        "............"
    )

    // --- 10. cosmo_alien (Nova — Star Slime) ---
    private val alienWalk1 = arrayOf(
        ".....YY.....",
        ".....MM.....",
        "...MMMMMM...",
        "..MHHMMMMM..",
        ".MMKMMMMKMM.",
        ".MPMMMMMMPM.",
        ".MMMMMMMMMM.",
        ".TMMMMMMMMT.",
        "..TTMMMMTT..",
        "...TT..TT..."
    )
    private val alienWalk2 = arrayOf(
        "....HYYH....",
        ".....MM.....",
        "..MMMMMMMM..",
        ".MMHHMMMMMM.",
        ".MMKMMMMKMM.",
        "MMPMMMMMMPMM",
        "MMMMMMMMMMMM",
        "TMMMMMMMMMMT",
        ".TTTMMMMTTT.",
        ".TT......TT."
    )
    private val alienSleep = arrayOf(
        "............",
        "............",
        "............",
        ".....YY.....",
        "...MMMMMM...",
        ".MMHHMMMMMM.",
        "MMTTMMMMTTMM",
        "MPMMMMMMMMPM",
        ".TTTTTTTTTT.",
        "............"
    )

    private val corgiPalette = mapOf(
        'G' to Color(0xFFF59E0B), // Warm golden-tan coat
        'D' to Color(0xFFD97706), // Toasted caramel shading & sleep eyes
        'P' to Color(0xFFFDA4AF), // Soft pink inner ear & happy tongue
        'W' to Color(0xFFFFFBF0), // Snowy white blaze, snout, chest & paws
        'K' to Color(0xFF1F2937)  // Dark expressive eyes & nose
    )

    private val otterPalette = mapOf(
        'B' to Color(0xFF8D5B3E), // Warm cocoa fur
        'D' to Color(0xFF5C3A24), // Deep espresso ears, nose, paws & sleep eyes
        'C' to Color(0xFFFEF3C7), // Soft cream face & belly
        'S' to Color(0xFF38BDF8), // Sky-blue seashell
        'L' to Color(0xFFBAE6FD), // Pale blue seashell highlight
        'P' to Color(0xFFFDA4AF), // Rosy cheeks
        'K' to Color(0xFF1F2937)  // Dark bright eyes
    )

    private val dragonPalette = mapOf(
        'R' to Color(0xFFE11D48), // Ruby-crimson dragon scales
        'D' to Color(0xFF9F1239), // Deep garnet wing tips, nostrils & sleep eyes
        'G' to Color(0xFFFACC15), // Golden horns, belly plates & claws
        'A' to Color(0xFFF59E0B), // Warm amber-gold belly ribs & horn bases
        'K' to Color(0xFF111827)  // Dark expressive dragon eyes
    )

    private val owlPalette = mapOf(
        'V' to Color(0xFF4F46E5), // Rich indigo-violet plumage
        'D' to Color(0xFF312E81), // Deep twilight ear tufts, wings & sleep eyes
        'L' to Color(0xFF818CF8), // Soft periwinkle breast feathers
        'C' to Color(0xFFFEFCE8), // Moonlight-cream facial discs
        'G' to Color(0xFFFBBF24), // Golden beak & little talons
        'K' to Color(0xFF0F172A)  // Large dark expressive owl eyes
    )

    private val alienPalette = mapOf(
        'M' to Color(0xFF2DD4BF), // Glowing mint-teal cosmic slime
        'T' to Color(0xFF0D9488), // Deep teal jelly shading & sleep eyes
        'H' to Color(0xFFCCFBF1), // Shiny icy-mint glossy highlight
        'Y' to Color(0xFFFDE047), // Glowing starlight antenna bobble
        'P' to Color(0xFFF472B6), // Cute cosmic-pink blush
        'K' to Color(0xFF0F172A)  // Cute dark eyes
    )

    fun gridFor(speciesId: String, walkStep: Int, sleeping: Boolean): Array<String>? = when (speciesId) {
        "star_corgi" -> when {
            sleeping -> corgiSleep
            walkStep % 2 == 0 -> corgiWalk1
            else -> corgiWalk2
        }
        "bubble_otter" -> when {
            sleeping -> otterSleep
            walkStep % 2 == 0 -> otterWalk1
            else -> otterWalk2
        }
        "ember_dragon" -> when {
            sleeping -> dragonSleep
            walkStep % 2 == 0 -> dragonWalk1
            else -> dragonWalk2
        }
        "luna_owl" -> when {
            sleeping -> owlSleep
            walkStep % 2 == 0 -> owlWalk1
            else -> owlWalk2
        }
        "cosmo_alien" -> when {
            sleeping -> alienSleep
            walkStep % 2 == 0 -> alienWalk1
            else -> alienWalk2
        }
        else -> null
    }

    fun paletteFor(speciesId: String): Map<Char, Color>? = when (speciesId) {
        "star_corgi" -> corgiPalette
        "bubble_otter" -> otterPalette
        "ember_dragon" -> dragonPalette
        "luna_owl" -> owlPalette
        "cosmo_alien" -> alienPalette
        else -> null
    }

    fun bodyColorFor(speciesId: String): Color? = when (speciesId) {
        "star_corgi" -> corgiPalette['G']
        "bubble_otter" -> otterPalette['C']
        "ember_dragon" -> dragonPalette['R']
        "luna_owl" -> owlPalette['C']
        "cosmo_alien" -> alienPalette['M']
        else -> null
    }
}
