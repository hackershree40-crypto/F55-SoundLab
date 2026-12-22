package com.f55.soundlab.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.f55.soundlab.R
import com.f55.soundlab.audio.EqualizerService
import com.f55.soundlab.data.ProfileStore
import com.f55.soundlab.model.EqFrequencies
import com.f55.soundlab.model.EqProfile
import com.f55.soundlab.model.PresetLibrary
import com.google.android.material.materialswitch.MaterialSwitch
import kotlin.math.max

class MainActivity : AppCompatActivity() {

    private lateinit var store: ProfileStore
    private lateinit var profile: EqProfile
    private var eqService: EqualizerService? = null
    private var isBound = false
    private var is31BandMode = true

    private lateinit var tvStatus: TextView
    private lateinit var tvPreampInfo: TextView
    private lateinit var tvModeBadge: TextView
    private lateinit var swMaster: MaterialSwitch
    private lateinit var curveView: ResponseCurveView
    private lateinit var presetContainer: LinearLayout
    private lateinit var faderContainer: LinearLayout
    private lateinit var mbcContainer: LinearLayout

    private lateinit var panelEq: View
    private lateinit var panelFx: View
    private lateinit var panelMbc: View
    private lateinit var panelInfo: View
    private lateinit var tabEq: TextView
    private lateinit var tabFx: TextView
    private lateinit var tabMbc: TextView
    private lateinit var tabInfo: TextView

    private lateinit var cbAutoPreamp: CheckBox
    private lateinit var cbGlobalSession: CheckBox
    private lateinit var sbInputGain: SeekBar
    private lateinit var tvInputGain: TextView
    private lateinit var sbBassBoost: SeekBar
    private lateinit var tvBassBoost: TextView
    private lateinit var sbVirtualizer: SeekBar
    private lateinit var tvVirtualizer: TextView
    private lateinit var sbLoudness: SeekBar
    private lateinit var tvLoudness: TextView

    private lateinit var cbMbcEnabled: CheckBox
    private lateinit var cbLimiterEnabled: CheckBox
    private lateinit var sbLimThresh: SeekBar
    private lateinit var tvLimThresh: TextView
    private lateinit var sbLimRatio: SeekBar
    private lateinit var tvLimRatio: TextView

    private val faderViews = mutableMapOf<Int, Pair<VerticalFaderView, TextView>>()

    private val serviceConn = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as EqualizerService.LocalBinder
            eqService = binder.getService()
            isBound = true
            eqService?.onStatusChanged = { count, dp, apps ->
                runOnUiThread { updateStatusText(count, dp, apps) }
            }
            eqService?.applyAndPersist(profile)
            val (c, dp, apps) = eqService!!.getStatusSummary()
            updateStatusText(c, dp, apps)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            eqService = null
            isBound = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        store = ProfileStore(this)
        profile = store.loadActiveProfile()

        bindViews()
        requestNotifPermissionIfNeeded()
        startAndBindEqService()

        renderPresets()
        renderFaders()
        renderMbcControls()
        syncAllControlsFromProfile()
        wireListeners()
    }

    private fun bindViews() {
        tvStatus = findViewById(R.id.tvStatus)
        tvPreampInfo = findViewById(R.id.tvPreampInfo)
        tvModeBadge = findViewById(R.id.tvModeBadge)
        swMaster = findViewById(R.id.swMaster)
        curveView = findViewById(R.id.curveView)
        presetContainer = findViewById(R.id.presetContainer)
        faderContainer = findViewById(R.id.faderContainer)
        mbcContainer = findViewById(R.id.mbcContainer)

        panelEq = findViewById(R.id.panelEq)
        panelFx = findViewById(R.id.panelFx)
        panelMbc = findViewById(R.id.panelMbc)
        panelInfo = findViewById(R.id.panelInfo)
        tabEq = findViewById(R.id.tabEq)
        tabFx = findViewById(R.id.tabFx)
        tabMbc = findViewById(R.id.tabMbc)
        tabInfo = findViewById(R.id.tabInfo)

        cbAutoPreamp = findViewById(R.id.cbAutoPreamp)
        cbGlobalSession = findViewById(R.id.cbGlobalSession)
        sbInputGain = findViewById(R.id.sbInputGain)
        tvInputGain = findViewById(R.id.tvInputGain)
        sbBassBoost = findViewById(R.id.sbBassBoost)
        tvBassBoost = findViewById(R.id.tvBassBoost)
        sbVirtualizer = findViewById(R.id.sbVirtualizer)
        tvVirtualizer = findViewById(R.id.tvVirtualizer)
        sbLoudness = findViewById(R.id.sbLoudness)
        tvLoudness = findViewById(R.id.tvLoudness)

        cbMbcEnabled = findViewById(R.id.cbMbcEnabled)
        cbLimiterEnabled = findViewById(R.id.cbLimiterEnabled)
        sbLimThresh = findViewById(R.id.sbLimThresh)
        tvLimThresh = findViewById(R.id.tvLimThresh)
        sbLimRatio = findViewById(R.id.sbLimRatio)
        tvLimRatio = findViewById(R.id.tvLimRatio)
    }

    private fun requestNotifPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }

    private fun startAndBindEqService() {
        val intent = Intent(this, EqualizerService::class.java)
        ContextCompat.startForegroundService(this, intent)
        bindService(intent, serviceConn, Context.BIND_AUTO_CREATE)
    }

    private fun updateStatusText(count: Int, dpReady: Boolean, apps: String) {
        val mode = if (dpReady) "31-Band DP Ready" else "Legacy FX Mode"
        tvStatus.text = "Galaxy F55 5G • $mode • Sessions: $count ($apps)"
    }

    private fun pushProfile() {
        store.saveActiveProfile(profile)
        eqService?.applyAndPersist(profile)
        curveView.setBands(profile.bandsDb, profile.masterEnabled)
        updatePreampReadout()
    }

    private fun updatePreampReadout() {
        val maxBoost = profile.bandsDb.maxOrNull()?.let { max(0f, it) } ?: 0f
        val eff = if (profile.autoPreamp) profile.inputGainDb - maxBoost else profile.inputGainDb
        tvPreampInfo.text = String.format("Effective Preamp: %.1f dB", eff)
    }

    private fun renderPresets() {
        presetContainer.removeAllViews()
        val allPresets = PresetLibrary.builtInPresets() + store.loadCustomPresets()
        val builtInNames = PresetLibrary.builtInPresets().map { it.name }.toSet()

        allPresets.forEach { preset ->
            val chip = TextView(this).apply {
                text = preset.name
                textSize = 12f
                setPadding(30, 14, 30, 14)
                val selected = preset.name.equals(profile.name, ignoreCase = true)
                background = ContextCompat.getDrawable(
                    context, if (selected) R.drawable.bg_chip_selected else R.drawable.bg_chip_normal
                )
                setTextColor(
                    ContextCompat.getColor(
                        context, if (selected) R.color.accent_cyan else R.color.text_primary
                    )
                )
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                lp.marginEnd = 12
                layoutParams = lp

                setOnClickListener {
                    val masterKeep = profile.masterEnabled
                    val globalKeep = profile.globalSessionEnabled
                    profile = preset.copyDeep().apply {
                        masterEnabled = masterKeep
                        globalSessionEnabled = globalKeep
                    }
                    syncAllControlsFromProfile()
                    renderPresets()
                    pushProfile()
                }

                setOnLongClickListener {
                    if (!builtInNames.contains(preset.name)) {
                        store.deleteCustomPreset(preset.name)
                        renderPresets()
                        Toast.makeText(context, "Deleted '${preset.name}'", Toast.LENGTH_SHORT).show()
                        true
                    } else false
                }
            }
            presetContainer.addView(chip)
        }
    }

    private fun renderFaders() {
        faderContainer.removeAllViews()
        faderViews.clear()
        val indices = if (is31BandMode) (0 until 31).toList() else EqFrequencies.INDICES_10.toList()
        val colWidthPx = if (is31BandMode) 118 else 142

        indices.forEach { idx ->
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(colWidthPx, ViewGroup.LayoutParams.MATCH_PARENT)
            }

            val tvDb = TextView(this).apply {
                text = String.format("%+.1f", profile.bandsDb[idx])
                textSize = 11f
                setTextColor(ContextCompat.getColor(context, R.color.accent_cyan))
                gravity = Gravity.CENTER
            }

            val fader = VerticalFaderView(this).apply {
                valueDb = profile.bandsDb[idx]
                layoutParams = LinearLayout.LayoutParams(colWidthPx, 0, 1f)
                onValueChanged = { v ->
                    profile.bandsDb[idx] = v
                    profile.name = "Custom"
                    tvDb.text = String.format("%+.1f", v)
                    pushProfile()
                }
            }

            val tvFreq = TextView(this).apply {
                text = EqFrequencies.LABELS_31[idx]
                textSize = 11f
                setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                gravity = Gravity.CENTER
            }

            col.addView(tvDb)
            col.addView(fader)
            col.addView(tvFreq)
            faderContainer.addView(col)
            faderViews[idx] = Pair(fader, tvDb)
        }
    }

    private fun renderMbcControls() {
        mbcContainer.removeAllViews()
        profile.mbcBands.forEachIndexed { idx, band ->
            val title = TextView(this).apply {
                text = "${band.name} (≤${band.cutoffHz.toInt()} Hz) • Thresh: ${band.thresholdDb.toInt()} dB | Ratio: ${String.format("%.1f", band.ratio)}:1"
                textSize = 12f
                setTextColor(ContextCompat.getColor(context, R.color.accent_cyan))
                setPadding(0, 18, 0, 4)
            }

            val sbThresh = SeekBar(this).apply {
                max = 60
                progress = (band.thresholdDb + 60f).toInt().coerceIn(0, 60)
                setOnSeekBarChangeListener(simpleSeek { p ->
                    band.thresholdDb = (p - 60).toFloat()
                    title.text = "${band.name} (≤${band.cutoffHz.toInt()} Hz) • Thresh: ${band.thresholdDb.toInt()} dB | Ratio: ${String.format("%.1f", band.ratio)}:1"
                    pushProfile()
                })
            }
            mbcContainer.addView(title)
            mbcContainer.addView(sbThresh)
        }
    }

    private fun syncAllControlsFromProfile() {
        swMaster.isChecked = profile.masterEnabled
        curveView.setBands(profile.bandsDb, profile.masterEnabled)
        updatePreampReadout()

        faderViews.forEach { (idx, pair) ->
            pair.first.valueDb = profile.bandsDb[idx]
            pair.second.text = String.format("%+.1f", profile.bandsDb[idx])
        }

        cbAutoPreamp.isChecked = profile.autoPreamp
        cbGlobalSession.isChecked = profile.globalSessionEnabled
        sbInputGain.progress = ((profile.inputGainDb + 15f) * 10f).toInt().coerceIn(0, 300)
        tvInputGain.text = String.format("Input Gain (Pre-amp): %.1f dB", profile.inputGainDb)

        sbBassBoost.progress = profile.bassBoostStrength
        tvBassBoost.text = "Bass Boost: ${profile.bassBoostStrength / 10}%"

        sbVirtualizer.progress = profile.virtualizerStrength
        tvVirtualizer.text = "Stereo Width / Virtualizer: ${profile.virtualizerStrength / 10}%"

        sbLoudness.progress = profile.loudnessGainMb
        tvLoudness.text = "Loudness Enhancer: ${profile.loudnessGainMb} mB"

        cbMbcEnabled.isChecked = profile.mbcEnabled
        cbLimiterEnabled.isChecked = profile.limiter.enabled
        sbLimThresh.progress = ((profile.limiter.thresholdDb + 18f) * 10f).toInt().coerceIn(0, 180)
        tvLimThresh.text = String.format("Limiter Threshold: %.1f dB", profile.limiter.thresholdDb)

        sbLimRatio.progress = ((profile.limiter.ratio - 1f) * 10f).toInt().coerceIn(0, 240)
        tvLimRatio.text = String.format("Limiter Ratio: %.1f:1", profile.limiter.ratio)
    }

    private fun wireListeners() {
        swMaster.setOnCheckedChangeListener { _, checked ->
            profile.masterEnabled = checked
            pushProfile()
        }

        tvModeBadge.setOnClickListener {
            is31BandMode = !is31BandMode
            tvModeBadge.text = if (is31BandMode) "31-Band Pro" else "10-Band Quick"
            renderFaders()
        }

        findViewById<TextView>(R.id.btnReset).setOnClickListener {
            profile.bandsDb = FloatArray(31) { 0f }
            profile.name = "Flat"
            profile.inputGainDb = 0f
            profile.bassBoostStrength = 0
            profile.virtualizerStrength = 0
            profile.loudnessGainMb = 0
            syncAllControlsFromProfile()
            renderPresets()
            pushProfile()
        }

        findViewById<TextView>(R.id.btnSavePreset).setOnClickListener {
            val input = EditText(this).apply { hint = "e.g. My Earbuds Bass" }
            AlertDialog.Builder(this)
                .setTitle("Save Custom Preset")
                .setView(input)
                .setPositiveButton("Save") { _, _ ->
                    val name = input.text.toString().trim()
                    if (name.isNotEmpty()) {
                        profile.name = name
                        store.saveCustomPreset(profile)
                        renderPresets()
                        pushProfile()
                        Toast.makeText(this, "Saved '$name'", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        // Tabs
        val tabs = listOf(tabEq to panelEq, tabFx to panelFx, tabMbc to panelMbc, tabInfo to panelInfo)
        tabs.forEach { (tab, panel) ->
            tab.setOnClickListener {
                tabs.forEach { (t, p) ->
                    p.visibility = if (p == panel) View.VISIBLE else View.GONE
                    t.background = if (t == tab) ContextCompat.getDrawable(this, R.drawable.bg_chip_selected) else null
                    t.setTextColor(ContextCompat.getColor(this, if (t == tab) R.color.accent_cyan else R.color.text_secondary))
                }
            }
        }

        // FX Panel Listeners
        cbAutoPreamp.setOnCheckedChangeListener { _, checked ->
            profile.autoPreamp = checked
            pushProfile()
        }
        cbGlobalSession.setOnCheckedChangeListener { _, checked ->
            profile.globalSessionEnabled = checked
            pushProfile()
        }
        sbInputGain.setOnSeekBarChangeListener(simpleSeek { p ->
            profile.inputGainDb = (p - 150) / 10f
            tvInputGain.text = String.format("Input Gain (Pre-amp): %.1f dB", profile.inputGainDb)
            pushProfile()
        })
        sbBassBoost.setOnSeekBarChangeListener(simpleSeek { p ->
            profile.bassBoostStrength = p
            tvBassBoost.text = "Bass Boost: ${p / 10}%"
            pushProfile()
        })
        sbVirtualizer.setOnSeekBarChangeListener(simpleSeek { p ->
            profile.virtualizerStrength = p
            tvVirtualizer.text = "Stereo Width / Virtualizer: ${p / 10}%"
            pushProfile()
        })
        sbLoudness.setOnSeekBarChangeListener(simpleSeek { p ->
            profile.loudnessGainMb = p
            tvLoudness.text = "Loudness Enhancer: $p mB"
            pushProfile()
        })

        // MBC & Limiter
        cbMbcEnabled.setOnCheckedChangeListener { _, checked ->
            profile.mbcEnabled = checked
            pushProfile()
        }
        cbLimiterEnabled.setOnCheckedChangeListener { _, checked ->
            profile.limiter.enabled = checked
            pushProfile()
        }
        sbLimThresh.setOnSeekBarChangeListener(simpleSeek { p ->
            val v = (p - 180) / 10f
            profile.limiter.thresholdDb = v
            tvLimThresh.text = String.format("Limiter Threshold: %.1f dB", v)
            pushProfile()
        })
        sbLimRatio.setOnSeekBarChangeListener(simpleSeek { p ->
            val v = 1f + (p / 10f)
            profile.limiter.ratio = v
            tvLimRatio.text = String.format("Limiter Ratio: %.1f:1", v)
            pushProfile()
        })
    }

    private fun simpleSeek(onChange: (Int) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
            if (fromUser) onChange(progress)
        }
        override fun onStartTrackingTouch(seekBar: SeekBar?) {}
        override fun onStopTrackingTouch(seekBar: SeekBar?) {}
    }

    override fun onDestroy() {
        if (isBound) {
            eqService?.onStatusChanged = null
            unbindService(serviceConn)
            isBound = false
        }
        super.onDestroy()
    }
}
