package com.maoshi.app.storage

import android.content.Context
import com.maoshi.core.storage.KeyValueStore

class SharedPrefsKeyValueStore(context: Context) : KeyValueStore {

    private val prefs = context.getSharedPreferences("maoshi", Context.MODE_PRIVATE)

    override fun read(key: String): String? = prefs.getString(key, null)

    override fun write(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }
}
