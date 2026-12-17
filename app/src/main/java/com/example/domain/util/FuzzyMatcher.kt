package com.example.domain.util

import com.example.domain.model.InstalledApp

object FuzzyMatcher {

    fun searchApps(query: String, apps: List<InstalledApp>): List<InstalledApp> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()

        return apps
            .mapNotNull { app ->
                val score = scoreMatch(q, app.label.lowercase(), app.packageName.lowercase())
                if (score > 0) app to score else null
            }
            .sortedWith(
                compareByDescending<Pair<InstalledApp, Int>> { it.second }
                    .thenBy { it.first.label.lowercase() }
            )
            .map { it.first }
    }

    private fun scoreMatch(query: String, label: String, pkg: String): Int {
        if (label == query) return 1000
        if (label.startsWith(query)) return 850 - (label.length - query.length).coerceAtMost(50)

        val words = label.split(' ', '-', '_', '.')
        if (words.any { it.startsWith(query) }) return 700

        val subIdx = label.indexOf(query)
        if (subIdx >= 0) return 550 - subIdx.coerceAtMost(80)

        // Acronym / initials match (e.g. "gm" -> "Google Maps")
        if (query.length >= 2) {
            val initials = words.mapNotNull { it.firstOrNull() }.joinToString("")
            if (initials.contains(query)) return 450
        }

        // Ordered subsequence fuzzy match (e.g. "wsp" -> "WhatsApp")
        val subseqScore = subsequenceScore(query, label)
        if (subseqScore > 0) return subseqScore

        // Package name substring fallback
        if (pkg.contains(query)) return 150

        return 0
    }

    private fun subsequenceScore(query: String, target: String): Int {
        var qi = 0
        var consecutive = 0
        var score = 0
        for (ti in target.indices) {
            if (qi < query.length && target[ti] == query[qi]) {
                qi++
                consecutive++
                score += 18 + consecutive * 8
            } else {
                consecutive = 0
            }
        }
        return if (qi == query.length) score.coerceAtLeast(180) else 0
    }
}
