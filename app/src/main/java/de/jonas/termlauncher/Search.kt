package de.jonas.termlauncher

import java.util.Locale

object Search {

    /** Reihenfolge: Anfang des Namens, Wortanfang, irgendwo enthalten, Buchstabenfolge (fuzzy). */
    fun apps(apps: List<AppEntry>, query: String): List<AppEntry> {
        val q = query.trim().lowercase(Locale.GERMAN)
        if (q.isEmpty() || q.startsWith(":")) return emptyList()

        val seen = HashSet<String>()
        val out = ArrayList<AppEntry>()
        fun take(predicate: (AppEntry) -> Boolean) {
            apps.forEach { if (it.key !in seen && predicate(it)) { seen += it.key; out += it } }
        }
        take { it.label.startsWith(q) }
        take { a -> a.label.split(' ', '-', '.', '_').any { it.startsWith(q) } }
        take { it.label.contains(q) }
        if (q.length >= 2) take { isSubsequence(q, it.label) }
        return out
    }

    /** Text, der grau hinter der Eingabe als Vorschlag erscheint. */
    fun ghost(query: String, top: AppEntry?): String {
        if (query.isEmpty()) return ""
        if (query.startsWith(":")) return Commands.ghost(query)
        val label = top?.label ?: return ""
        return if (label.startsWith(query.lowercase(Locale.GERMAN))) label.substring(query.length) else ""
    }

    private fun isSubsequence(needle: String, hay: String): Boolean {
        var i = 0
        for (c in hay) if (i < needle.length && c == needle[i]) i++
        return i == needle.length
    }
}
