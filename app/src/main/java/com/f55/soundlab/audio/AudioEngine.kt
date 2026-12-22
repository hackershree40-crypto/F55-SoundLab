package com.f55.soundlab.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.util.Log
import com.f55.soundlab.model.EqFrequencies
import com.f55.soundlab.model.EqProfile
import kotlin.math.max

/**
 * Wraps Android DynamicsProcessing (31-band Post-EQ, Input Gain, 4-band MBC, Brickwall Limiter)
 * plus BassBoost, Virtualizer, and LoudnessEnhancer on an audio session.
 */
class SessionEffectChain(val sessionId: Int) {
    private var dp: DynamicsProcessing? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudness: LoudnessEnhancer? = null

    init {
        initEffects()
    }

    private fun initEffects() {
        try {
            val config = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                2,       // stereo channels
                false,   // preEq in use
                0,
                true,    // MBC in use
                4,       // 4-band multiband compressor
                true,    // postEq in use
                31,      // full 31-band ISO graphic equalizer
                true     // brickwall limiter in use
            ).build()

            dp = DynamicsProcessing(PRIORITY, sessionId, config)
        } catch (t: Throwable) {
            Log.w(TAG, "DynamicsProcessing init failed for session=$sessionId: ${t.message}")
            dp = null
        }

        try {
            bassBoost = BassBoost(PRIORITY, sessionId)
        } catch (t: Throwable) {
            Log.w(TAG, "BassBoost init failed for session=$sessionId: ${t.message}")
        }

        try {
            virtualizer = Virtualizer(PRIORITY, sessionId)
        } catch (t: Throwable) {
            Log.w(TAG, "Virtualizer init failed for session=$sessionId: ${t.message}")
        }

        try {
            loudness = LoudnessEnhancer(sessionId)
        } catch (t: Throwable) {
            Log.w(TAG, "LoudnessEnhancer init failed for session=$sessionId: ${t.message}")
        }
    }

    fun apply(profile: EqProfile) {
        val enabled = profile.masterEnabled

        // Compute safe input gain (auto preamp prevents digital clipping when bands are boosted)
        val maxBoost = profile.bandsDb.maxOrNull()?.let { max(0f, it) } ?: 0f
        val effectiveInputGain = if (profile.autoPreamp) {
            (profile.inputGainDb - maxBoost).coerceIn(-24f, 15f)
        } else {
            profile.inputGainDb.coerceIn(-24f, 15f)
        }

        // 1. DynamicsProcessing (31-band EQ + MBC + Limiter)
        dp?.let { engine ->
            try {
                engine.enabled = enabled
                engine.setInputGainAllChannelsTo(effectiveInputGain)

                // Post-EQ (31 ISO bands)
                for (i in 0 until 31) {
                    val band = DynamicsProcessing.EqBand(
                        enabled,
                        EqFrequencies.BANDS_31_HZ[i],
                        profile.bandsDb[i].coerceIn(-15f, 15f)
                    )
                    engine.setPostEqBandAllChannelsTo(i, band)
                }

                // 4-Band Multiband Compressor (MBC)
                for (i in 0 until 4) {
                    val cfg = profile.mbcBands.getOrNull(i) ?: continue
                    val mbcBand = DynamicsProcessing.MbcBand(
                        enabled && profile.mbcEnabled && cfg.enabled,
                        cfg.cutoffHz,
                        cfg.attackMs.coerceIn(1f, 200f),
                        cfg.releaseMs.coerceIn(10f, 1000f),
                        cfg.ratio.coerceIn(1f, 20f),
                        cfg.thresholdDb.coerceIn(-60f, 0f),
                        2.0f,       // soft knee width dB
                        -90f,       // noise gate off
                        1.0f,       // expander ratio off
                        0.0f,       // pre-gain
                        cfg.postGainDb.coerceIn(-12f, 12f)
                    )
                    engine.setMbcBandAllChannelsTo(i, mbcBand)
                }

                // Brickwall Limiter
                val lim = profile.limiter
                val limiterObj = DynamicsProcessing.Limiter(
                    true,
                    enabled && lim.enabled,
                    0,
                    lim.attackMs.coerceIn(0.1f, 50f),
                    lim.releaseMs.coerceIn(1f, 500f),
                    lim.ratio.coerceIn(1f, 25f),
                    lim.thresholdDb.coerceIn(-18f, 0f),
                    lim.postGainDb.coerceIn(-6f, 6f)
                )
                engine.setLimiterAllChannelsTo(limiterObj)
            } catch (t: Throwable) {
                Log.w(TAG, "Error applying DynamicsProcessing on session=$sessionId: ${t.message}")
            }
        }

        // 2. BassBoost
        bassBoost?.let { bb ->
            try {
                bb.enabled = enabled && profile.bassBoostStrength > 0
                if (bb.strengthSupported) {
                    bb.setStrength(profile.bassBoostStrength.coerceIn(0, 1000).toShort())
                }
            } catch (t: Throwable) {
                Log.w(TAG, "BassBoost apply error: ${t.message}")
            }
        }

        // 3. Virtualizer (stereo width / surround)
        virtualizer?.let { vz ->
            try {
                vz.enabled = enabled && profile.virtualizerStrength > 0
                if (vz.strengthSupported) {
                    vz.setStrength(profile.virtualizerStrength.coerceIn(0, 1000).toShort())
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Virtualizer apply error: ${t.message}")
            }
        }

        // 4. Loudness Enhancer
        loudness?.let { le ->
            try {
                le.enabled = enabled && profile.loudnessGainMb > 0
                le.setTargetGain(profile.loudnessGainMb.coerceIn(0, 1200))
            } catch (t: Throwable) {
                Log.w(TAG, "LoudnessEnhancer apply error: ${t.message}")
            }
        }
    }

    fun isDpAvailable(): Boolean = dp != null

    fun release() {
        try { dp?.release() } catch (_: Throwable) {}
        try { bassBoost?.release() } catch (_: Throwable) {}
        try { virtualizer?.release() } catch (_: Throwable) {}
        try { loudness?.release() } catch (_: Throwable) {}
        dp = null
        bassBoost = null
        virtualizer = null
        loudness = null
    }

    companion object {
        private const val TAG = "F55SoundLab"
        private const val PRIORITY = 1000 // Higher priority over default system EQ
    }
}
