package com.maoshi.core.storage

/** 键值存储接口：Android 侧接 SharedPreferences，规则层用内存实现 */
interface KeyValueStore {
    fun read(key: String): String?
    fun write(key: String, value: String)
}

class InMemoryKeyValueStore : KeyValueStore {

    private val values = mutableMapOf<String, String>()

    override fun read(key: String): String? = values[key]

    override fun write(key: String, value: String) {
        values[key] = value
    }
}
