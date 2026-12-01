package app.stashling.domain

/**
 * Words for the search index: lower case, ё as е, each word cut to its stem so «котов» finds «кот»
 * and «cooking» finds «cook». Russian is the Snowball (Porter) stemmer, English a light suffix cutter.
 */
object Stem {
    fun words(text: String): List<String> {
        val out = ArrayList<String>()
        val sb = StringBuilder()
        fun flush() {
            if (sb.length >= 2 || (sb.isNotEmpty() && sb[0].isDigit())) out += stem(sb.toString())
            sb.setLength(0)
        }
        for (c in text) {
            if (c.isLetterOrDigit()) sb.append(if (c == 'ё' || c == 'Ё') 'е' else c.lowercaseChar()) else flush()
        }
        flush()
        return out
    }

    /** The index line for a text: stems joined by spaces, each word once. */
    fun line(text: String, cap: Int = 60_000): String {
        val seen = LinkedHashSet<String>()
        for (w in words(if (text.length > cap) text.substring(0, cap) else text)) seen += w
        return seen.joinToString(" ")
    }

    fun stem(w: String): String = when {
        w.any { it in 'а'..'я' } -> ru(w)
        w.all { it in 'a'..'z' } -> en(w)
        else -> w
    }

    // ——— English: a light cut, enough for plurals and -ing/-ed ———

    private fun en(w: String): String {
        if (w.length <= 3) return w
        var s = w
        if (s.endsWith("'s")) s = s.dropLast(2)
        s = when {
            s.endsWith("ies") && s.length > 4 -> s.dropLast(3) + "y"
            s.endsWith("sses") -> s.dropLast(2)
            s.endsWith("es") && s.length > 4 && (s.endsWith("ches") || s.endsWith("shes") || s.endsWith("xes") || s.endsWith("zes")) -> s.dropLast(2)
            s.endsWith("s") && !s.endsWith("ss") && !s.endsWith("us") && !s.endsWith("is") -> s.dropLast(1)
            else -> s
        }
        s = when {
            s.endsWith("ing") && s.length > 5 -> undouble(s.dropLast(3))
            s.endsWith("ed") && s.length > 4 -> undouble(s.dropLast(2))
            s.endsWith("ly") && s.length > 4 -> s.dropLast(2)
            else -> s
        }
        return s
    }

    private fun undouble(s: String) =
        if (s.length > 3 && s[s.length - 1] == s[s.length - 2] && s.last() !in "lsz") s.dropLast(1) else s

    // ——— Russian: Snowball ———

    private const val V = "аеиоуыэюя"
    private val GERUND1 = listOf("вшись", "вши", "в")
    private val GERUND2 = listOf("ывшись", "ившись", "ывши", "ивши", "ыв", "ив")
    private val ADJ = listOf("ими", "ыми", "его", "ого", "ему", "ому", "ее", "ие", "ые", "ое", "ей", "ий", "ый", "ой", "ем", "им", "ым", "ом", "их", "ых", "ую", "юю", "ая", "яя", "ою", "ею")
    private val PART1 = listOf("ем", "нн", "вш", "ющ", "щ")
    private val PART2 = listOf("ивш", "ывш", "ующ")
    private val REFL = listOf("ся", "сь")
    private val VERB1 = listOf("ете", "йте", "ешь", "нно", "ла", "на", "ли", "ем", "ло", "но", "ет", "ют", "ны", "ть", "й", "л", "н")
    private val VERB2 = listOf("ейте", "уйте", "ила", "ыла", "ена", "ите", "или", "ыли", "ило", "ыло", "ено", "ует", "уют", "ены", "ить", "ыть", "ишь", "ей", "уй", "ил", "ыл", "им", "ым", "ен", "ят", "ит", "ыт", "ую", "ю")
    private val NOUN = listOf("иями", "ями", "ами", "ией", "иям", "ием", "иях", "ев", "ов", "ие", "ье", "еи", "ии", "ей", "ой", "ий", "ям", "ем", "ам", "ом", "ах", "ях", "ию", "ью", "ия", "ья", "а", "е", "и", "й", "о", "у", "ы", "ь", "ю", "я")

    /** The longest ending from [list] that [s] ends with (and that leaves a/я before it when [afterAYa]). */
    private fun ending(s: String, list: List<String>, afterAYa: Boolean = false): String? =
        list.sortedByDescending { it.length }.firstOrNull { e ->
            s.endsWith(e) && (!afterAYa || (s.length > e.length && s[s.length - e.length - 1] in "ая"))
        }

    private fun ru(word: String): String {
        val w = word.replace('ё', 'е')
        val firstV = w.indexOfFirst { it in V }
        if (firstV < 0) return w
        val pre = w.substring(0, firstV + 1)
        var rv = w.substring(firstV + 1)

        // step 1
        val g = ending(rv, GERUND1, true) ?: ending(rv, GERUND2)
        if (g != null) rv = rv.dropLast(g.length) else {
            ending(rv, REFL)?.let { rv = rv.dropLast(it.length) }
            val adj = ending(rv, ADJ)
            if (adj != null) {
                rv = rv.dropLast(adj.length)
                (ending(rv, PART1, true) ?: ending(rv, PART2))?.let { rv = rv.dropLast(it.length) }
            } else {
                val v = ending(rv, VERB1, true) ?: ending(rv, VERB2)
                if (v != null) rv = rv.dropLast(v.length) else ending(rv, NOUN)?.let { rv = rv.dropLast(it.length) }
            }
        }
        // step 2
        if (rv.endsWith("и")) rv = rv.dropLast(1)
        // step 3: -ост(ь) in R2
        val full = pre + rv
        val r2 = r2Start(full)
        for (e in listOf("ость", "ост")) if (full.endsWith(e) && full.length - e.length >= r2) { rv = rv.dropLast(e.length); break }
        // step 4
        when {
            rv.endsWith("нн") -> rv = rv.dropLast(1)
            rv.endsWith("ейше") || rv.endsWith("ейш") -> { rv = rv.dropLast(if (rv.endsWith("ейше")) 4 else 3); if (rv.endsWith("нн")) rv = rv.dropLast(1) }
            rv.endsWith("ь") -> rv = rv.dropLast(1)
        }
        return pre + rv
    }

    private fun r1Start(s: String, from: Int = 0): Int {
        var i = from
        while (i < s.length - 1) { if (s[i] in V && s[i + 1] !in V) return i + 2; i++ }
        return s.length
    }

    private fun r2Start(s: String) = r1Start(s, r1Start(s))
}
