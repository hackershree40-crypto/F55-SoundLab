package com.f55.soundlab.data

import android.content.Context
import com.f55.soundlab.model.EqProfile
import com.f55.soundlab.model.PresetLibrary
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class ProfileStore(context: Context) {
    private val prefs = context.getSharedPreferences("f55_soundlab_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun loadActiveProfile(): EqProfile {
        val json = prefs.getString(KEY_ACTIVE, null) ?: return PresetLibrary.builtInPresets()[1].copyDeep()
        return try {
            val loaded = gson.fromJson(json, EqProfile::class.java)
            if (loaded.bandsDb.size != 31) PresetLibrary.builtInPresets()[0].copyDeep() else loaded
        } catch (_: Exception) {
            PresetLibrary.builtInPresets()[0].copyDeep()
        }
    }

    fun saveActiveProfile(profile: EqProfile) {
        prefs.edit().putString(KEY_ACTIVE, gson.toJson(profile)).apply()
    }

    fun loadCustomPresets(): MutableList<EqProfile> {
        val json = prefs.getString(KEY_CUSTOM, null) ?: return mutableListOf()
        return try {
            val type = object : TypeToken<MutableList<EqProfile>>() {}.type
            gson.fromJson(json, type) ?: mutableListOf()
        } catch (_: Exception) {
            mutableListOf()
        }
    }

    fun saveCustomPreset(profile: EqProfile) {
        val list = loadCustomPresets()
        val idx = list.indexOfFirst { it.name.equals(profile.name, ignoreCase = true) }
        val copy = profile.copyDeep()
        if (idx >= 0) list[idx] = copy else list.add(copy)
        prefs.edit().putString(KEY_CUSTOM, gson.toJson(list)).apply()
    }

    fun deleteCustomPreset(name: String) {
        val list = loadCustomPresets()
        list.removeAll { it.name.equals(name, ignoreCase = true) }
        prefs.edit().putString(KEY_CUSTOM, gson.toJson(list)).apply()
    }

    companion object {
        private const val KEY_ACTIVE = "active_profile"
        private const val KEY_CUSTOM = "custom_presets"
    }
}
