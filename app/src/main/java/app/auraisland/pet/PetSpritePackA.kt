package app.auraisland.pet

import androidx.compose.ui.graphics.Color

/**
 * Pixel-art sprite pack A: 5 handcrafted 12x10 companion species
 * (Giant Panda, Lop Bunny, Emperor Penguin, Leaf Frog, Red Panda).
 *
 * Conventions matched to [PixelPetSprites]:
 * - Every grid is 10 rows x 12 columns; '.' is transparent.
 * - 'K' pixels on rows <= 4 blink to [bodyColorFor] when awake.
 * - Sleep poses curl cleanly inside rows 3..8.
 */
internal object PetSpritePackA {

    // 1. "bamboo_panda" — Boba (Giant Panda)
    private val pandaWalk1 = arrayOf(
        "..BB....BB..",
        ".BBWWWWWWBB.",
        ".WWWWWWWWWW.",
        ".WGGWWWWGGW.",
        ".WGKWWWWKGW.",
        ".WPWWBBWWPW.",
        "..BBWWWWBB..",
        ".BBWWWWWWBB.",
        "..BB....BB..",
        "..GG....GG.."
    )
    private val pandaWalk2 = arrayOf(
        "..BB....BB..",
        ".BBWWWWWWBB.",
        ".WWWWWWWWWW.",
        ".WGGWWWWGGW.",
        ".WGKWWWWKGW.",
        ".WPWWBBWWPW.",
        ".BBBWWWWBBB.",
        "..BWWWWWWB..",
        "...BB..BB...",
        "...GG..GG..."
    )
    private val pandaSleep = arrayOf(
        "............",
        "............",
        "............",
        "..BB....BB..",
        ".BBWWWWWWBB.",
        ".WWWWWWWWWW.",
        ".WBBWWWWBBW.",
        ".WPWWBBWWPW.",
        ".BBWWWWWWBB.",
        "............"
    )

    // 2. "cloud_bunny" — Mallow (Lop Bunny)
    private val bunnyWalk1 = arrayOf(
        "..WW....WW..",
        "..WP....PW..",
        "..WPWWWWPW..",
        ".WWWWWWWWWW.",
        ".WWKWWWWKWW.",
        ".WPWWNNWWPW.",
        "..WWCCCCWW..",
        ".WWWCCCCWWW.",
        "..WW....WW..",
        "..SS....SS.."
    )
    private val bunnyWalk2 = arrayOf(
        ".WW......WW.",
        "..WP....PW..",
        "..WPWWWWPW..",
        ".WWWWWWWWWW.",
        ".WWKWWWWKWW.",
        ".WPWWNNWWPW.",
        "..WWCCCCWW..",
        ".WWWCCCCWWW.",
        "...WW..WW...",
        "...SS..SS..."
    )
    private val bunnySleep = arrayOf(
        "............",
        "............",
        "............",
        ".WW......WW.",
        ".WPWWWWWWPW.",
        ".WWWWWWWWWW.",
        ".WSSWWWWSSW.",
        ".WPWWNNWWPW.",
        ".SSWWWWWWSS.",
        "............"
    )

    // 3. "pebble_penguin" — Pingu (Emperor Penguin)
    private val penguinWalk1 = arrayOf(
        "...NNNNNN...",
        "..NNBBBBNN..",
        "..NWWNNWWN..",
        "..NWKWWKWN..",
        "..NWWOOWWN..",
        "..NWYYYYWN..",
        ".NNWWWWWWNN.",
        "NNWWWWWWWWNN",
        "..NNWWWWNN..",
        "..OO....OO.."
    )
    private val penguinWalk2 = arrayOf(
        "...NNNNNN...",
        "..NNBBBBNN..",
        "..NWWNNWWN..",
        "..NWKWWKWN..",
        "..NWWOOWWN..",
        ".NNWYYYYWNN.",
        "NNWWWWWWWWNN",
        "..NWWWWWWN..",
        "..NNWWWWNN..",
        "...OO..OO..."
    )
    private val penguinSleep = arrayOf(
        "............",
        "............",
        "............",
        "...NNNNNN...",
        "..NWWNNWWN..",
        "..NBBWWBBN..",
        ".NNWWOOWWNN.",
        ".NNWYYYYWNN.",
        "..OOWWWWOO..",
        "............"
    )

    // 4. "sprout_frog" — Matcha (Leaf Frog)
    private val frogWalk1 = arrayOf(
        "..GG....GG..",
        ".GLKG..GKLG.",
        ".GGGGGGGGGG.",
        ".GPGGGGGGPG.",
        "..GGDDDDGG..",
        ".GGCCCCCCGG.",
        ".DGCCCCCCGD.",
        ".DDCCCCCCDD.",
        ".DD......DD.",
        "DDD......DDD"
    )
    private val frogWalk2 = arrayOf(
        "..GG....GG..",
        ".GLKG..GKLG.",
        ".GGGGGGGGGG.",
        ".GPGGGGGGPG.",
        "..GGDDDDGG..",
        ".GGCCCCCCGG.",
        ".GGCCCCCCGG.",
        ".DDCCCCCCDD.",
        "..DD....DD..",
        "..DDD..DDD.."
    )
    private val frogSleep = arrayOf(
        "............",
        "............",
        "............",
        "..GG....GG..",
        ".GDDG..GDDG.",
        ".GGGGGGGGGG.",
        ".GPGGDDGGPG.",
        ".GGCCCCCCGG.",
        ".DDGGGGGGDD.",
        "............"
    )

    // 5. "rusty_red_panda" — Maple (Red Panda)
    private val redPandaWalk1 = arrayOf(
        ".WR......RW.",
        ".WRR....RRW.",
        ".RRWRRRRWRR.",
        ".RRKRRRRKRR.",
        ".WWRWDDWRWW.",
        "..RRRRRRRR.L",
        "..RDDDDDDRRL",
        "..RDDDDDDRLR",
        "..DD....DD..",
        "..DD....DD.."
    )
    private val redPandaWalk2 = arrayOf(
        ".WR......RW.",
        ".WRR....RRW.",
        ".RRWRRRRWRR.",
        ".RRKRRRRKRR.",
        ".WWRWDDWRWW.",
        "..RRRRRRRR..",
        "..RDDDDDDRLR",
        "..RDDDDDDRRL",
        "...DD..DD.LR",
        "...DD..DD..."
    )
    private val redPandaSleep = arrayOf(
        "............",
        "............",
        "............",
        ".WR......RW.",
        ".WRRRRRRRRW.",
        ".RRDDRRDDRR.",
        ".WWRWDDWRWW.",
        ".RRDDDDDDRR.",
        ".DDRLRRLRDD.",
        "............"
    )

    private val pandaPalette: Map<Char, Color> = mapOf(
        'W' to Color(0xFFF8FAFC),
        'B' to Color(0xFF1F2937),
        'G' to Color(0xFF374151),
        'K' to Color(0xFF090D16),
        'P' to Color(0xFFF9A8D4)
    )

    private val bunnyPalette: Map<Char, Color> = mapOf(
        'W' to Color(0xFFFFFDF9),
        'C' to Color(0xFFF5ECE0),
        'S' to Color(0xFFB8ADA2),
        'P' to Color(0xFFFBCFE8),
        'N' to Color(0xFFF472B6),
        'K' to Color(0xFF1F2937)
    )

    private val penguinPalette: Map<Char, Color> = mapOf(
        'N' to Color(0xFF1E293B),
        'B' to Color(0xFF475569),
        'W' to Color(0xFFF8FAFC),
        'Y' to Color(0xFFFDE68A),
        'O' to Color(0xFFFB923C),
        'K' to Color(0xFF090D16)
    )

    private val frogPalette: Map<Char, Color> = mapOf(
        'G' to Color(0xFF4ADE80),
        'D' to Color(0xFF15803D),
        'L' to Color(0xFFBBF7D0),
        'C' to Color(0xFFFEF9C3),
        'P' to Color(0xFFFDA4AF),
        'K' to Color(0xFF0F172A)
    )

    private val redPandaPalette: Map<Char, Color> = mapOf(
        'R' to Color(0xFFC84B1F),
        'L' to Color(0xFFF4A261),
        'W' to Color(0xFFFFF8ED),
        'D' to Color(0xFF451E13),
        'K' to Color(0xFF0F172A)
    )

    fun gridFor(speciesId: String, walkStep: Int, sleeping: Boolean): Array<String>? = when (speciesId) {
        "bamboo_panda" -> when {
            sleeping -> pandaSleep
            walkStep % 2 == 0 -> pandaWalk1
            else -> pandaWalk2
        }
        "cloud_bunny" -> when {
            sleeping -> bunnySleep
            walkStep % 2 == 0 -> bunnyWalk1
            else -> bunnyWalk2
        }
        "pebble_penguin" -> when {
            sleeping -> penguinSleep
            walkStep % 2 == 0 -> penguinWalk1
            else -> penguinWalk2
        }
        "sprout_frog" -> when {
            sleeping -> frogSleep
            walkStep % 2 == 0 -> frogWalk1
            else -> frogWalk2
        }
        "rusty_red_panda" -> when {
            sleeping -> redPandaSleep
            walkStep % 2 == 0 -> redPandaWalk1
            else -> redPandaWalk2
        }
        else -> null
    }

    fun paletteFor(speciesId: String): Map<Char, Color>? = when (speciesId) {
        "bamboo_panda" -> pandaPalette
        "cloud_bunny" -> bunnyPalette
        "pebble_penguin" -> penguinPalette
        "sprout_frog" -> frogPalette
        "rusty_red_panda" -> redPandaPalette
        else -> null
    }

    fun bodyColorFor(speciesId: String): Color? = when (speciesId) {
        "bamboo_panda" -> pandaPalette['G']
        "cloud_bunny" -> bunnyPalette['W']
        "pebble_penguin" -> penguinPalette['W']
        "sprout_frog" -> frogPalette['G']
        "rusty_red_panda" -> redPandaPalette['R']
        else -> null
    }
}
