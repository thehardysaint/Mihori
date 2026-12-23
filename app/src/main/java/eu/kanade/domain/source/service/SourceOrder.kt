package eu.kanade.domain.source.service

/**
 * The user's manual source order, stored as comma-separated source IDs.
 */
object SourceOrder {

    fun decode(raw: String): List<Long> =
        raw.split(',').mapNotNull { it.trim().toLongOrNull() }

    fun encode(ids: List<Long>): String = ids.joinToString(",")

    fun indexMap(raw: String): Map<Long, Int> =
        decode(raw).withIndex().associate { (index, id) -> id to index }

    /**
     * Sorts [sources] by the saved order. Sources that aren't in it keep their relative order
     * at the end, and an empty order leaves the list untouched.
     */
    fun <T> apply(sources: List<T>, raw: String, id: (T) -> Long): List<T> {
        val order = indexMap(raw)
        if (order.isEmpty()) return sources
        // sortedBy is stable, so unlisted sources stay in their original order.
        return sources.sortedBy { order[id(it)] ?: Int.MAX_VALUE }
    }
}
