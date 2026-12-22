package org.syncloud.mood.cube

class KeyedCache<K, V>(
    private val create: (K) -> V,
    private val release: (V) -> Unit,
) {

    private val entries = LinkedHashMap<K, V>()

    val keys: Set<K>
        get() = entries.keys.toSet()

    fun get(key: K): V? = entries[key]

    fun retain(wanted: List<K>, budget: Int = Int.MAX_VALUE): Int {
        val keep = wanted.toSet()
        entries.keys.filter { it !in keep }.forEach { key -> entries.remove(key)?.let(release) }
        var created = 0
        wanted.forEach { key ->
            if (created < budget && key !in entries) {
                entries[key] = create(key)
                created++
            }
        }
        return wanted.count { it !in entries }
    }

    fun forget() {
        entries.clear()
    }
}
