package org.syncloud.mood.settings

import android.content.SharedPreferences

class MemoryEditor(private val target: MutableMap<String?, Any?>) : SharedPreferences.Editor {

    private val changes = mutableMapOf<String?, Any?>()
    private var clearing = false

    override fun putString(key: String?, value: String?): SharedPreferences.Editor = put(key, value)

    override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = put(key, values)

    override fun putInt(key: String?, value: Int): SharedPreferences.Editor = put(key, value)

    override fun putLong(key: String?, value: Long): SharedPreferences.Editor = put(key, value)

    override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = put(key, value)

    override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = put(key, value)

    override fun remove(key: String?): SharedPreferences.Editor = put(key, null)

    override fun clear(): SharedPreferences.Editor {
        clearing = true
        return this
    }

    override fun commit(): Boolean {
        apply()
        return true
    }

    override fun apply() {
        if (clearing) target.clear()
        for ((key, value) in changes) {
            if (value == null) target.remove(key) else target[key] = value
        }
        changes.clear()
        clearing = false
    }

    private fun put(key: String?, value: Any?): SharedPreferences.Editor {
        changes[key] = value
        return this
    }
}
