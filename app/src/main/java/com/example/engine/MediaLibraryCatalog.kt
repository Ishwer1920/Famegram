package com.example.engine

import com.example.R
import com.example.model.CuratedMediaAsset

/**
 * Phase 5: Expanded Curated Starter Media Library covering all 10 editorial categories:
 * Nature, Architecture, Travel, Fashion, Street Photography, Food, Technology, Fitness, Lifestyle, Art.
 *
 * Replaces the previous 4-image preset limitation while pairing seamlessly with the zero-permission
 * Android Photo Picker (gallery images & videos) and CameraX photo/video capture.
 * All bundled presets are original in-app FameGram assets or clean procedural studio compositions
 * with clear attribution (never unverified scraped images).
 */
object MediaLibraryCatalog {

    val CATEGORIES = listOf(
        "All",
        "Nature",
        "Architecture",
        "Travel",
        "Fashion",
        "Street Photography",
        "Food",
        "Technology",
        "Fitness",
        "Lifestyle",
        "Art"
    )

    val ASSETS: List<CuratedMediaAsset> = listOf(
        // Bundled high-res photographic presets
        CuratedMediaAsset(
            key = "preset_lifestyle",
            title = "Morning Studio Coffee",
            category = "Lifestyle",
            photographerCredit = "FameGram Editorial Collection",
            licenseNote = "Licensed In-App Starter Asset",
            primaryHex = "#5C4033",
            secondaryHex = "#C48A5A",
            accentHex = "#F5D0A9",
            drawableRes = R.drawable.img_feed_lifestyle
        ),
        CuratedMediaAsset(
            key = "preset_travel",
            title = "Coastal Sunset Cliffs",
            category = "Travel",
            photographerCredit = "FameGram Editorial Collection",
            licenseNote = "Licensed In-App Starter Asset",
            primaryHex = "#1E3A5F",
            secondaryHex = "#D97757",
            accentHex = "#F5C97B",
            drawableRes = R.drawable.img_feed_travel
        ),
        CuratedMediaAsset(
            key = "preset_fashion",
            title = "Evening Runway Edit",
            category = "Fashion",
            photographerCredit = "FameGram Editorial Collection",
            licenseNote = "Licensed In-App Starter Asset",
            primaryHex = "#241B2F",
            secondaryHex = "#9D4EDD",
            accentHex = "#F4A261",
            drawableRes = R.drawable.img_feed_fashion
        ),
        CuratedMediaAsset(
            key = "preset_studio",
            title = "Minimal Creator Desk",
            category = "Technology",
            photographerCredit = "FameGram Editorial Collection",
            licenseNote = "Licensed In-App Starter Asset",
            primaryHex = "#18222F",
            secondaryHex = "#2A4D69",
            accentHex = "#63B3ED",
            drawableRes = R.drawable.img_feed_studio
        ),
        // Curated editorial compositions across all 10 categories
        CuratedMediaAsset(
            key = "curated_nature_alpine",
            title = "Alpine Pine Ridge",
            category = "Nature",
            photographerCredit = "FameGram Nature Archive",
            licenseNote = "Original Vector/Editorial Backdrop",
            primaryHex = "#1B3B2B",
            secondaryHex = "#3E6B48",
            accentHex = "#A8C69F"
        ),
        CuratedMediaAsset(
            key = "curated_nature_mist",
            title = "Monsoon Valley Mist",
            category = "Nature",
            photographerCredit = "FameGram Nature Archive",
            licenseNote = "Original Vector/Editorial Backdrop",
            primaryHex = "#1E2D2F",
            secondaryHex = "#486B6B",
            accentHex = "#B7D3CE"
        ),
        CuratedMediaAsset(
            key = "curated_arch_brutalist",
            title = "Concrete & Glass Atrium",
            category = "Architecture",
            photographerCredit = "FameGram Studio Archive",
            licenseNote = "Original Vector/Editorial Backdrop",
            primaryHex = "#26282A",
            secondaryHex = "#5A6066",
            accentHex = "#D8CFC4"
        ),
        CuratedMediaAsset(
            key = "curated_arch_courtyard",
            title = "Terracotta Courtyard Arches",
            category = "Architecture",
            photographerCredit = "FameGram Studio Archive",
            licenseNote = "Original Vector/Editorial Backdrop",
            primaryHex = "#6B3A2C",
            secondaryHex = "#B5654B",
            accentHex = "#F2D5B8"
        ),
        CuratedMediaAsset(
            key = "curated_travel_desert",
            title = "Dune Horizon Trail",
            category = "Travel",
            photographerCredit = "FameGram Travel Archive",
            licenseNote = "Original Vector/Editorial Backdrop",
            primaryHex = "#7A4B2A",
            secondaryHex = "#C98A4B",
            accentHex = "#F5DFB0"
        ),
        CuratedMediaAsset(
            key = "curated_fashion_linen",
            title = "Editorial Linen Lookbook",
            category = "Fashion",
            photographerCredit = "FameGram Style Archive",
            licenseNote = "Original Vector/Editorial Backdrop",
            primaryHex = "#3B312B",
            secondaryHex = "#8C7568",
            accentHex = "#E6D9CE"
        ),
        CuratedMediaAsset(
            key = "curated_street_rain",
            title = "After-Rain Boulevard",
            category = "Street Photography",
            photographerCredit = "FameGram Urban Archive",
            licenseNote = "Original Vector/Editorial Backdrop",
            primaryHex = "#151922",
            secondaryHex = "#374357",
            accentHex = "#E08E45"
        ),
        CuratedMediaAsset(
            key = "curated_street_metro",
            title = "Golden Hour Crosswalk",
            category = "Street Photography",
            photographerCredit = "FameGram Urban Archive",
            licenseNote = "Original Vector/Editorial Backdrop",
            primaryHex = "#2B211E",
            secondaryHex = "#7C4D3B",
            accentHex = "#F2B880"
        ),
        CuratedMediaAsset(
            key = "curated_food_espresso",
            title = "Artisan Pour-Over Bar",
            category = "Food",
            photographerCredit = "FameGram Culinary Archive",
            licenseNote = "Original Vector/Editorial Backdrop",
            primaryHex = "#332018",
            secondaryHex = "#7A4B32",
            accentHex = "#E7C19A"
        ),
        CuratedMediaAsset(
            key = "curated_food_table",
            title = "Sourdough & Citrus Table",
            category = "Food",
            photographerCredit = "FameGram Culinary Archive",
            licenseNote = "Original Vector/Editorial Backdrop",
            primaryHex = "#4C3524",
            secondaryHex = "#B36A3C",
            accentHex = "#F6D59D"
        ),
        CuratedMediaAsset(
            key = "curated_tech_synth",
            title = "Analog Audio Workstation",
            category = "Technology",
            photographerCredit = "FameGram Tech Archive",
            licenseNote = "Original Vector/Editorial Backdrop",
            primaryHex = "#141A24",
            secondaryHex = "#2D3B55",
            accentHex = "#7FA6D6"
        ),
        CuratedMediaAsset(
            key = "curated_fitness_track",
            title = "Dawn Track Sprint",
            category = "Fitness",
            photographerCredit = "FameGram Wellness Archive",
            licenseNote = "Original Vector/Editorial Backdrop",
            primaryHex = "#2E1E1B",
            secondaryHex = "#A44232",
            accentHex = "#F2B591"
        ),
        CuratedMediaAsset(
            key = "curated_fitness_studio",
            title = "Minimalist Yoga Loft",
            category = "Fitness",
            photographerCredit = "FameGram Wellness Archive",
            licenseNote = "Original Vector/Editorial Backdrop",
            primaryHex = "#2A3631",
            secondaryHex = "#627C71",
            accentHex = "#DAE5DF"
        ),
        CuratedMediaAsset(
            key = "curated_lifestyle_books",
            title = "Sunday Reading Corner",
            category = "Lifestyle",
            photographerCredit = "FameGram Editorial Collection",
            licenseNote = "Original Vector/Editorial Backdrop",
            primaryHex = "#3E2F28",
            secondaryHex = "#8D6E5E",
            accentHex = "#EFE3D8"
        ),
        CuratedMediaAsset(
            key = "curated_art_gallery",
            title = "Sculpture Gallery Light",
            category = "Art",
            photographerCredit = "FameGram Fine Art Archive",
            licenseNote = "Original Vector/Editorial Backdrop",
            primaryHex = "#232129",
            secondaryHex = "#645C75",
            accentHex = "#E4DCEF"
        ),
        CuratedMediaAsset(
            key = "curated_art_canvas",
            title = "Warm Ochre Abstract Canvas",
            category = "Art",
            photographerCredit = "FameGram Fine Art Archive",
            licenseNote = "Original Vector/Editorial Backdrop",
            primaryHex = "#5A3321",
            secondaryHex = "#BA6E3E",
            accentHex = "#F2D0A4"
        )
    )

    fun findByKey(key: String): CuratedMediaAsset? =
        ASSETS.firstOrNull { it.key == key }

    fun byCategory(category: String): List<CuratedMediaAsset> =
        if (category == "All") ASSETS else ASSETS.filter { it.category.equals(category, ignoreCase = true) }
}
