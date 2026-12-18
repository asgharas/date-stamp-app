package com.luminalabs.datestamp.data

/** Result of adding photos to the batch. Counts drive the snackbar message. */
data class AddOutcome(
    val selection: List<String>,
    val added: Int,
    val duplicates: Int,
    val overLimit: Int,
)

/**
 * Batch rules, kept free of Android types so they are unit-tested on the JVM.
 * Photos are keyed by their content URI string; order is the order they were added.
 */
object Selection {
    const val MAX_PHOTOS = 100

    fun add(current: List<String>, incoming: List<String>, max: Int = MAX_PHOTOS): AddOutcome {
        val seen = LinkedHashSet(current)
        var duplicates = 0
        var overLimit = 0
        var added = 0
        for (key in incoming) {
            when {
                key in seen -> duplicates++
                seen.size >= max -> overLimit++
                else -> {
                    seen += key
                    added++
                }
            }
        }
        return AddOutcome(seen.toList(), added, duplicates, overLimit)
    }

    /** How many more the picker may return; 0 means the batch is full. */
    fun remaining(currentSize: Int, max: Int = MAX_PHOTOS): Int = (max - currentSize).coerceAtLeast(0)
}
