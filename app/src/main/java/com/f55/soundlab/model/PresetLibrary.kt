package com.f55.soundlab.model

/**
 * Curated presets including Galaxy F55 5G (SM-E556B/DS) speaker-safe tuning
 * and punchy headphone/earbud profiles.
 */
object PresetLibrary {

    fun builtInPresets(): List<EqProfile> = listOf(
        // 1. Flat / Reference
        EqProfile(
            name = "Flat",
            bandsDb = FloatArray(31) { 0f }
        ),

        // 2. Samsung Galaxy F55 5G Speaker Clarity (reduces boxiness, protects speaker from distortion)
        EqProfile(
            name = "F55 Speaker+",
            inputGainDb = 0f,
            autoPreamp = true,
            bandsDb = floatArrayOf(
                -6.0f, -5.0f, -4.0f, -2.5f, -1.0f, 0.5f, 1.5f, 2.0f,
                1.5f, 0.5f, -1.5f, -2.5f, -2.0f, -1.0f, 0.0f, 0.5f,
                1.0f, 1.5f, 2.0f, 2.5f, 3.0f, 3.0f, 2.5f, 2.0f,
                1.5f, 1.5f, 2.0f, 2.0f, 1.5f, 1.0f, 0.5f
            ),
            bassBoostStrength = 120,
            virtualizerStrength = 250,
            loudnessGainMb = 250,
            mbcEnabled = true,
            limiter = LimiterConfig(enabled = true, thresholdDb = -0.8f, ratio = 12f, attackMs = 1f, releaseMs = 50f)
        ),

        // 3. Punjabi / Hip-Hop Punch (deep 50-80 Hz kick + crisp vocals)
        EqProfile(
            name = "Bass Punch",
            inputGainDb = -1.5f,
            autoPreamp = true,
            bandsDb = floatArrayOf(
                3.5f, 4.5f, 5.5f, 6.0f, 6.5f, 6.0f, 5.0f, 3.5f,
                2.0f, 0.5f, -1.0f, -1.5f, -1.0f, -0.5f, 0.0f, 0.5f,
                1.0f, 1.5f, 2.0f, 2.5f, 2.5f, 2.0f, 1.5f, 1.5f,
                2.0f, 2.5f, 3.0f, 3.0f, 2.5f, 2.0f, 1.5f
            ),
            bassBoostStrength = 350,
            virtualizerStrength = 200,
            loudnessGainMb = 100,
            mbcEnabled = true,
            limiter = LimiterConfig(enabled = true, thresholdDb = -1.0f, ratio = 10f, attackMs = 1f, releaseMs = 60f)
        ),

        // 4. Studio V-Shape (rich lows, detailed highs, wide soundstage)
        EqProfile(
            name = "Studio V",
            autoPreamp = true,
            bandsDb = floatArrayOf(
                2.5f, 3.5f, 4.0f, 4.5f, 4.0f, 3.5f, 2.5f, 1.5f,
                0.5f, -0.5f, -1.5f, -2.0f, -2.0f, -1.5f, -1.0f, -0.5f,
                0.0f, 0.5f, 1.0f, 1.5f, 2.0f, 2.5f, 3.0f, 3.5f,
                4.0f, 4.0f, 3.5f, 3.0f, 2.5f, 2.0f, 1.5f
            ),
            bassBoostStrength = 180,
            virtualizerStrength = 400,
            mbcEnabled = false
        ),

        // 5. Vocal & Podcast
        EqProfile(
            name = "Vocals",
            autoPreamp = true,
            bandsDb = floatArrayOf(
                -5.0f, -4.5f, -4.0f, -3.5f, -3.0f, -2.5f, -2.0f, -1.5f,
                -1.0f, -0.5f, 0.0f, 0.5f, 1.0f, 2.0f, 3.0f, 3.5f,
                4.0f, 4.0f, 3.5f, 3.0f, 2.5f, 2.0f, 1.5f, 1.0f,
                0.5f, 0.0f, -0.5f, -1.0f, -1.5f, -2.0f, -2.5f
            ),
            bassBoostStrength = 0,
            virtualizerStrength = 100
        ),

        // 6. Gaming (Footsteps & Directional Detail)
        EqProfile(
            name = "Gaming",
            autoPreamp = true,
            bandsDb = floatArrayOf(
                -4.0f, -3.5f, -3.0f, -2.0f, -1.0f, -0.5f, 0.0f, 0.5f,
                0.0f, -1.0f, -1.5f, -1.0f, 0.0f, 1.0f, 2.0f, 2.5f,
                3.0f, 3.5f, 4.0f, 4.5f, 5.0f, 4.5f, 4.0f, 3.5f,
                3.0f, 2.5f, 2.0f, 1.5f, 1.0f, 0.5f, 0.0f
            ),
            virtualizerStrength = 550,
            bassBoostStrength = 0,
            mbcEnabled = true,
            limiter = LimiterConfig(enabled = true, thresholdDb = -0.5f, ratio = 12f, attackMs = 0.8f, releaseMs = 40f)
        ),

        // 7. Crisp Treble / Air
        EqProfile(
            name = "Treble Air",
            autoPreamp = true,
            bandsDb = floatArrayOf(
                -1.0f, -1.0f, -0.5f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f,
                0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.5f, 0.5f, 1.0f,
                1.5f, 2.0f, 2.5f, 3.0f, 3.5f, 4.0f, 4.5f, 5.0f,
                5.0f, 5.5f, 5.5f, 5.0f, 4.5f, 4.0f, 3.5f
            ),
            virtualizerStrength = 300
        )
    )
}
