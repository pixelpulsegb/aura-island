package app.auraisland.pet

import java.time.LocalDate

enum class PetPlacementMode(
    val label: String,
    val description: String
) {
    PERCHED(
        label = "Perched on Pill",
        description = "Walks, naps & reacts along the top edge of the Dynamic Island"
    ),
    INSIDE(
        label = "Inside Pill",
        description = "Pet roams freely inside the pill, ducking behind the camera lens and yielding to active cards"
    )
}

data class PetSpecies(
    val name: String,
    val id: String,
    val defaultName: String,
    val speciesLabel: String,
    val unlockCostCoins: Int,
    val accentArgb: Long,
    val lightAccentArgb: Long,
    val tagline: String
) {
    companion object {
        val MOCHI_CAT = PetSpecies(
            name = "MOCHI_CAT",
            id = "mochi_cat",
            defaultName = "Mochi",
            speciesLabel = "Pixel Cat",
            unlockCostCoins = 0,
            accentArgb = 0xFFF6AD55,
            lightAccentArgb = 0xFF9A3412,
            tagline = "Cozy ginger kitty who loves afternoon naps"
        )
        val YUZU_SHIBA = PetSpecies(
            name = "YUZU_SHIBA",
            id = "yuzu_shiba",
            defaultName = "Yuzu",
            speciesLabel = "Shiba Inu",
            unlockCostCoins = 180,
            accentArgb = 0xFFED8936,
            lightAccentArgb = 0xFF92400E,
            tagline = "Zoomie-powered pup fueled by daily walks"
        )
        val PIP_AXOLOTL = PetSpecies(
            name = "PIP_AXOLOTL",
            id = "pip_axolotl",
            defaultName = "Pip",
            speciesLabel = "Axolotl",
            unlockCostCoins = 240,
            accentArgb = 0xFFF687B3,
            lightAccentArgb = 0xFF9D174D,
            tagline = "Smiling pastel buddy who bounces to music"
        )
        val KITSUNE_FOX = PetSpecies(
            name = "KITSUNE_FOX",
            id = "kitsune_fox",
            defaultName = "Kitsune",
            speciesLabel = "Pixel Fox",
            unlockCostCoins = 320,
            accentArgb = 0xFFFB923C,
            lightAccentArgb = 0xFF9A3412,
            tagline = "Nimble spirit fox unlocked by dedicated walkers"
        )
        val BAMBOO_PANDA = PetSpecies(
            name = "BAMBOO_PANDA",
            id = "bamboo_panda",
            defaultName = "Boba",
            speciesLabel = "Giant Panda",
            unlockCostCoins = 120,
            accentArgb = 0xFFA7F3D0,
            lightAccentArgb = 0xFF065F46,
            tagline = "Sleepy bamboo muncher who loves slow strolls"
        )
        val CLOUD_BUNNY = PetSpecies(
            name = "CLOUD_BUNNY",
            id = "cloud_bunny",
            defaultName = "Mallow",
            speciesLabel = "Lop Bunny",
            unlockCostCoins = 150,
            accentArgb = 0xFFC4B5FD,
            lightAccentArgb = 0xFF5B21B6,
            tagline = "Fluffy cloud hopper who bounces on every beat"
        )
        val PEBBLE_PENGUIN = PetSpecies(
            name = "PEBBLE_PENGUIN",
            id = "pebble_penguin",
            defaultName = "Pingu",
            speciesLabel = "Emperor Penguin",
            unlockCostCoins = 200,
            accentArgb = 0xFF7DD3FC,
            lightAccentArgb = 0xFF075985,
            tagline = "Dapper waddler who slides across the island"
        )
        val SPROUT_FROG = PetSpecies(
            name = "SPROUT_FROG",
            id = "sprout_frog",
            defaultName = "Matcha",
            speciesLabel = "Leaf Frog",
            unlockCostCoins = 220,
            accentArgb = 0xFF86EFAC,
            lightAccentArgb = 0xFF166534,
            tagline = "Cheerful pond buddy who leaps for step streaks"
        )
        val RUSTY_RED_PANDA = PetSpecies(
            name = "RUSTY_RED_PANDA",
            id = "rusty_red_panda",
            defaultName = "Maple",
            speciesLabel = "Red Panda",
            unlockCostCoins = 280,
            accentArgb = 0xFFFCA5A5,
            lightAccentArgb = 0xFF991B1B,
            tagline = "Fluffy autumn acrobat who loves juggling"
        )
        val STAR_CORGI = PetSpecies(
            name = "STAR_CORGI",
            id = "star_corgi",
            defaultName = "Biscuit",
            speciesLabel = "Pembroke Corgi",
            unlockCostCoins = 300,
            accentArgb = 0xFFFDE047,
            lightAccentArgb = 0xFF854D0E,
            tagline = "Royal loaf pup powered by treats and walkies"
        )
        val BUBBLE_OTTER = PetSpecies(
            name = "BUBBLE_OTTER",
            id = "bubble_otter",
            defaultName = "Nori",
            speciesLabel = "Sea Otter",
            unlockCostCoins = 360,
            accentArgb = 0xFF67E8F9,
            lightAccentArgb = 0xFF155E75,
            tagline = "Playful river buddy who never drops its shell"
        )
        val EMBER_DRAGON = PetSpecies(
            name = "EMBER_DRAGON",
            id = "ember_dragon",
            defaultName = "Ignis",
            speciesLabel = "Baby Dragon",
            unlockCostCoins = 440,
            accentArgb = 0xFFFB7185,
            lightAccentArgb = 0xFF9F1239,
            tagline = "Tiny pocket dragon with a fiery step streak"
        )
        val LUNA_OWL = PetSpecies(
            name = "LUNA_OWL",
            id = "luna_owl",
            defaultName = "Hoot",
            speciesLabel = "Moon Owl",
            unlockCostCoins = 500,
            accentArgb = 0xFFA5B4FC,
            lightAccentArgb = 0xFF3730A3,
            tagline = "Starry night watchman perched above your apps"
        )
        val COSMO_ALIEN = PetSpecies(
            name = "COSMO_ALIEN",
            id = "cosmo_alien",
            defaultName = "Nova",
            speciesLabel = "Star Slime",
            unlockCostCoins = 600,
            accentArgb = 0xFF5EEAD4,
            lightAccentArgb = 0xFF115E59,
            tagline = "Glowing space jelly unlocked by legend walkers"
        )

        val builtInEntries: List<PetSpecies> = listOf(
            MOCHI_CAT,
            YUZU_SHIBA,
            PIP_AXOLOTL,
            KITSUNE_FOX,
            BAMBOO_PANDA,
            CLOUD_BUNNY,
            PEBBLE_PENGUIN,
            SPROUT_FROG,
            RUSTY_RED_PANDA,
            STAR_CORGI,
            BUBBLE_OTTER,
            EMBER_DRAGON,
            LUNA_OWL,
            COSMO_ALIEN
        )

        val entries: List<PetSpecies>
            get() = builtInEntries + LocalPetPackLoader.extraSpecies

        fun fromId(id: String?): PetSpecies =
            entries.firstOrNull { it.id == id || it.name == id } ?: MOCHI_CAT
    }
}

enum class PetAccessory(
    val id: String,
    val displayName: String,
    val costCoins: Int,
    val emoji: String
) {
    NONE("none", "No Hat", 0, "—"),
    COZY_BEANIE("beanie", "Cozy Beanie", 90, "🧶"),
    TINY_CROWN("crown", "Tiny Crown", 120, "👑"),
    COOL_SHADES("shades", "Cool Shades", 150, "🕶️"),
    AURORA_HALO("halo", "Aurora Halo", 200, "✨"),
    PARTY_HAT("party_hat", "Party Hat", 80, "🥳"),
    BOW_TIE("bow_tie", "Bow Tie", 100, "🎀"),
    CHEF_HAT("chef_hat", "Chef Hat", 110, "👨‍🍳"),
    COZY_SCARF("cozy_scarf", "Cozy Scarf", 115, "🧣"),
    FLOWER_CROWN("flower_crown", "Flower Crown", 130, "🌸"),
    PIRATE_PATCH("pirate_patch", "Pirate Patch", 140, "🏴‍☠️"),
    WIZARD_HAT("wizard_hat", "Wizard Hat", 160, "🧙"),
    HEADPHONES("headphones", "DJ Headphones", 170, "🎧");

    companion object {
        fun fromId(id: String?): PetAccessory =
            entries.firstOrNull { it.id == id || it.name == id } ?: NONE
    }
}

enum class PetVisualStyle(val id: String, val label: String) {
    PIXEL("pixel", "Pixel"),
    REAL("real", "Real");

    companion object {
        fun fromId(id: String?): PetVisualStyle =
            entries.firstOrNull { it.id == id || it.name == id } ?: PIXEL
    }
}

enum class PetReactionMood {
    WALKING,
    SLEEPING,
    MUSIC_JAM,
    CHARGING_ZOOM,
    CELEBRATING
}

data class DayStepRecord(
    val epochDay: Long,
    val steps: Int,
    val goalReached: Boolean
)

data class PetMilestoneEvent(
    val title: String,
    val subtitle: String,
    val bonusCoins: Int,
    val stepsCount: Int
)

data class PetState(
    val enabled: Boolean = true,
    val placementMode: PetPlacementMode = PetPlacementMode.PERCHED,
    val visualStyle: PetVisualStyle = PetVisualStyle.PIXEL,
    val activeSpecies: PetSpecies = PetSpecies.MOCHI_CAT,
    val unlockedSpecies: Set<PetSpecies> = PetSpecies.entries.filter { it.unlockCostCoins == 0 }.toSet(),
    val equippedAccessory: PetAccessory = PetAccessory.NONE,
    val unlockedAccessories: Set<PetAccessory> = setOf(PetAccessory.NONE),
    val petName: String = "Mochi",
    val coins: Int = 120,
    val xp: Int = 0,
    val level: Int = 1,
    val mood: Int = 86,
    val energy: Int = 82,
    val hunger: Int = 84,
    val isSleeping: Boolean = false,
    val poopCount: Int = 0,
    val mealsSinceLastPoop: Int = 0,
    val lastCareUpdateMillis: Long = System.currentTimeMillis(),
    val todaySteps: Int = 0,
    val lifetimeSteps: Long = 0L,
    val rewardedStepBuckets: Int = 0,
    val dailyStepGoal: Int = 8000,
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val recentDays: List<DayStepRecord> = emptyList(),
    val lastMilestoneAwardedToday: Int = 0,
    val todayEpochDay: Long = LocalDate.now().toEpochDay(),
    val jumpHighScore: Int = 0,
    val catchHighScore: Int = 0,
    val starsHighScore: Int = 0,
    val lastSensorTotalSteps: Float = -1f,
    val hasHardwareStepSensor: Boolean = true,
    val stepPermissionGranted: Boolean = false,
    val healthConnectSupported: Boolean = false,
    val healthConnectGranted: Boolean = false,
    val lastMilestoneBanner: String? = null
) {
    val hygiene: Int
        get() = (100 - poopCount * 22).coerceIn(15, 100)

    val xpForNextLevel: Int
        get() = 150 + (level - 1) * 75

    val xpProgressFraction: Float
        get() = if (xpForNextLevel <= 0) 0f else (xp.toFloat() / xpForNextLevel).coerceIn(0f, 1f)

    val dailyGoalProgressFraction: Float
        get() = if (dailyStepGoal <= 0) 0f else (todaySteps.toFloat() / dailyStepGoal).coerceIn(0f, 1f)

    val formattedCompactSteps: String
        get() = when {
            todaySteps >= 10_000 -> String.format("%.1fk", todaySteps / 1000f)
            todaySteps >= 1_000 -> String.format("%.1fk", todaySteps / 1000f)
            else -> todaySteps.toString()
        }
}
