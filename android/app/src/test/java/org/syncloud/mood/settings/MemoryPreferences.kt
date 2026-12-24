package org.syncloud.mood.settings

import android.content.SharedPreferences

class MemoryPreferences : SharedPreferences {

    val values = mutableMapOf<String?, Any?>()
    var reads = 0
        private set

    override fun getAll(): MutableMap<String, *> {
        val copy = mutableMapOf<String, Any?>()
        for ((key, value) in values) {
            if (key != null) copy[key] = value
        }
        return copy
    }

    override fun getString(key: String?, defValue: String?): String? {
        reads++
        return values[key] as String? ?: defValue
    }

    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? {
        reads++
        return values[key] as MutableSet<String>? ?: defValues
    }

    override fun getInt(key: String?, defValue: Int): Int {
        reads++
        return values[key] as Int? ?: defValue
    }

    override fun getLong(key: String?, defValue: Long): Long {
        reads++
        return values[key] as Long? ?: defValue
    }

    override fun getFloat(key: String?, defValue: Float): Float {
        reads++
        return values[key] as Float? ?: defValue
    }

    override fun getBoolean(key: String?, defValue: Boolean): Boolean {
        reads++
        return values[key] as Boolean? ?: defValue
    }

    override fun contains(key: String?): Boolean = values.containsKey(key)

    override fun edit(): SharedPreferences.Editor = MemoryEditor(values)

    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
}
