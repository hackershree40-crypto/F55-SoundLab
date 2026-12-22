package com.f55.soundlab.model

/**
 * Standard 31-band ISO 1/3-octave center frequencies (20 Hz to 20 kHz).
 * Matches full studio graphic equalizer control supported by Android DynamicsProcessing.
 */
object EqFrequencies {
    val BANDS_31_HZ = floatArrayOf(
        20f, 25f, 31.5f, 40f, 50f, 63f, 80f, 100f,
        125f, 160f, 200f, 250f, 315f, 400f, 500f, 630f,
        800f, 1000f, 1250f, 1600f, 2000f, 2500f, 3150f, 4000f,
        5000f, 6300f, 8000f, 10000f, 12500f, 16000f, 20000f
    )

    val LABELS_31 = arrayOf(
        "20", "25", "31", "40", "50", "63", "80", "100",
        "125", "160", "200", "250", "315", "400", "500", "630",
        "800", "1k", "1.2k", "1.6k", "2k", "2.5k", "3.1k", "4k",
        "5k", "6.3k", "8k", "10k", "12k", "16k", "20k"
    )

    /** Indices inside BANDS_31_HZ used when 10-band quick mode is active */
    val INDICES_10 = intArrayOf(2, 5, 8, 11, 14, 17, 20, 23, 26, 29)
}

data class MbcBandConfig(
    var name: String,
    var cutoffHz: Float,
    var thresholdDb: Float = -18f,
    var ratio: Float = 2.0f,
    var attackMs: Float = 15f,
    var releaseMs: Float = 120f,
    var postGainDb: Float = 0f,
    var enabled: Boolean = true
)

data class LimiterConfig(
    var enabled: Boolean = true,
    var thresholdDb: Float = -1.0f,
    var ratio: Float = 10.0f,
    var attackMs: Float = 1.0f,
    var releaseMs: Float = 60.0f,
    var postGainDb: Float = 0.0f
)

data class EqProfile(
    var name: String,
    var masterEnabled: Boolean = true,
    var inputGainDb: Float = 0f,
    var autoPreamp: Boolean = true,
    var globalSessionEnabled: Boolean = true,
    var bandsDb: FloatArray = FloatArray(31) { 0f },
    var bassBoostStrength: Int = 0,       // 0..1000
    var virtualizerStrength: Int = 0,     // 0..1000
    var loudnessGainMb: Int = 0,          // 0..1200 millibels
    var mbcEnabled: Boolean = false,
    var mbcBands: MutableList<MbcBandConfig> = defaultMbcBands(),
    var limiter: LimiterConfig = LimiterConfig()
) {
    fun copyDeep(): EqProfile = EqProfile(
        name = name,
        masterEnabled = masterEnabled,
        inputGainDb = inputGainDb,
        autoPreamp = autoPreamp,
        globalSessionEnabled = globalSessionEnabled,
        bandsDb = bandsDb.copyOf(),
        bassBoostStrength = bassBoostStrength,
        virtualizerStrength = virtualizerStrength,
        loudnessGainMb = loudnessGainMb,
        mbcEnabled = mbcEnabled,
        mbcBands = mbcBands.map { it.copy() }.toMutableList(),
        limiter = limiter.copy()
    )

    companion object {
        fun defaultMbcBands(): MutableList<MbcBandConfig> = mutableListOf(
            MbcBandConfig("Sub & Bass", 120f, -20f, 2.2f, 20f, 150f, 0f, true),
            MbcBandConfig("Low-Mid", 600f, -18f, 1.8f, 15f, 120f, 0f, true),
            MbcBandConfig("Mid-High", 4000f, -18f, 2.0f, 10f, 100f, 0f, true),
            MbcBandConfig("Treble", 20000f, -16f, 2.0f, 8f, 80f, 0f, true)
        )
    }
}
