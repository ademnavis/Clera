package app.clera.launcher.core.common

import app.clera.launcher.core.model.AppInfo

/**
 * Lightweight, zero-allocation-friendly ranked search engine for installed apps.
 * Supports exact prefix, word-boundary prefix, acronym matching, substring match,
 * ordered subsequence matching, and package-name fallback.
 */
object AppSearchEngine {

    fun search(
        apps: List<AppInfo>,
        rawQuery: String,
        hiddenComponentKeys: Set<String> = emptySet(),
        includeHidden: Boolean = false,
    ): List<AppInfo> {
        val visible = if (includeHidden) {
            apps
        } else {
            apps.filterNot { it.componentKey in hiddenComponentKeys }
        }

        val query = rawQuery.trim().lowercase()
        if (query.isEmpty()) {
            return visible.sortedWith(compareBy({ it.label.lowercase() }, { it.packageName }))
        }

        return visible
            .mapNotNull { app ->
                val score = scoreApp(app, query)
                if (score > 0) app to score else null
            }
            .sortedWith(
                compareByDescending<Pair<AppInfo, Int>> { it.second }
                    .thenBy { it.first.label.lowercase() }
                    .thenBy { it.first.packageName },
            )
            .map { it.first }
    }

    internal fun scoreApp(app: AppInfo, query: String): Int {
        val label = app.label.lowercase()
        val pkg = app.packageName.lowercase()

        if (label == query) return 1000
        if (label.startsWith(query)) return 850 - (label.length - query.length).coerceAtMost(100)

        val words = label.split(' ', '-', '_', '.', '/').filter { it.isNotEmpty() }
        if (words.any { it.startsWith(query) }) {
            return 700 - (label.length - query.length).coerceAtMost(100)
        }

        // Acronym match: e.g. "ps" matches "Play Store"
        if (query.length >= 2 && words.size >= query.length) {
            val acronym = buildString(words.size) { words.forEach { append(it[0]) } }
            if (acronym.startsWith(query)) return 620
        }

        val substringIndex = label.indexOf(query)
        if (substringIndex >= 0) {
            return 500 - substringIndex.coerceAtMost(120)
        }

        if (pkg.contains(query)) {
            return 280
        }

        if (query.length >= 2 && isSubsequence(query, label)) {
            return 160
        }

        return 0
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        var i = 0
        var j = 0
        while (i < needle.length && j < haystack.length) {
            if (needle[i] == haystack[j]) {
                i++
            }
            j++
        }
        return i == needle.length
    }
}
