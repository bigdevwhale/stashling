package app.stashling.domain

import java.util.Calendar

/**
 * A search as the owner remembers it: «видео про хлеб летом», «что-то с хабра в прошлом месяце».
 * Kind words, times and sites become filters; the rest are stems to look up in the text.
 */
data class Ask(
    val terms: List<String> = emptyList(),
    val kinds: Set<Kind> = emptySet(),
    val from: Long = 0,
    val to: Long = Long.MAX_VALUE,
    val site: String = "",
    /** The words recognised as filters, to show the owner what was understood. */
    val understood: List<String> = emptyList(),
) {
    val empty get() = terms.isEmpty() && kinds.isEmpty() && from == 0L && to == Long.MAX_VALUE && site.isEmpty()
}

object Query {
    private val FILLER = setOf(
        "что", "то", "про", "о", "об", "обо", "с", "со", "на", "в", "во", "из", "и", "а", "или", "это", "этот", "эта", "там", "где",
        "был", "была", "было", "были", "который", "которая", "которое", "мне", "я", "мой", "моя", "какой", "какая", "какое", "нибудь", "тот", "та",
        "the", "a", "an", "about", "on", "with", "from", "in", "of", "some", "something", "that", "this", "which", "my", "i", "was", "it", "to", "for", "at",
    )

    /** Russian and short names of sites people say aloud. */
    private val SITES = mapOf(
        "хабр" to "habr", "ютуб" to "youtube", "ютьюб" to "youtube", "вики" to "wikipedia", "википеди" to "wikipedia", "гитхаб" to "github",
        "озон" to "ozon", "вайлдберриз" to "wildberries", "вб" to "wildberries", "пикабу" to "pikabu", "дзен" to "dzen", "вк" to "vk",
        "вконтакт" to "vk", "телеграм" to "t.me", "медиум" to "medium", "реддит" to "reddit", "авито" to "avito", "кинопоиск" to "kinopoisk",
        "спотифа" to "spotify", "яндекс" to "yandex", "рутуб" to "rutube", "пинтерест" to "pinterest", "лайвлиб" to "livelib", "литрес" to "litres",
    )

    private val MONTHS = listOf(
        listOf("январ", "january", "jan"), listOf("феврал", "february", "feb"), listOf("март", "march", "mar"), listOf("апрел", "april", "apr"),
        listOf("мае", "май", "мая", "may"), listOf("июн", "june", "jun"), listOf("июл", "july", "jul"), listOf("август", "august", "aug"),
        listOf("сентябр", "september", "sep", "sept"), listOf("октябр", "october", "oct"), listOf("ноябр", "november", "nov"), listOf("декабр", "december", "dec"),
    )
    private val SEASONS = listOf(
        listOf("зим", "winter") to 11, listOf("весн", "spring") to 2, listOf("лето", "летом", "лета", "summer") to 5, listOf("осен", "autumn", "fall") to 8,
    )

    private fun monthOf(w: String) = if (w.length < 3) -1 else MONTHS.indexOfFirst { m -> m.any { if (it.length <= 3) w == it else w.startsWith(it) } }
    private fun seasonOf(w: String) = SEASONS.firstOrNull { (ws, _) -> ws.any { w.startsWith(it) } }?.second ?: -1

    fun parse(q: String, hosts: Collection<String> = emptyList(), now: Long = System.currentTimeMillis()): Ask {
        val raw = q.lowercase().replace('ё', 'е').split(Regex("[^\\p{L}\\p{N}.]+")).filter { it.isNotEmpty() }
        val terms = ArrayList<String>()
        val kinds = HashSet<Kind>()
        val understood = ArrayList<String>()
        var site = ""
        var last = false
        var month = -1; var season = -1; var year = -1
        var span: String? = null
        for (w0 in raw) {
            val w = w0.trimEnd('.')
            if (w.isEmpty()) continue
            if (w.startsWith("прошл") || w == "last" || w == "previous" || w == "past") { last = true; continue }
            if (w in FILLER) continue
            when {
                w == "сегодня" || w == "today" -> { span = "today"; understood += w }
                w == "вчера" || w == "yesterday" -> { span = "yesterday"; understood += w }
                w.startsWith("недел") || w == "week" -> { span = "week"; understood += w }
                w.startsWith("месяц") || w == "month" -> { span = "month"; understood += w }
                (w == "год" || w == "году" || w == "года" || w == "year") -> { span = "year"; understood += w }
                w.length == 4 && w.all { it.isDigit() } && w.toInt() in 1990..2100 -> { year = w.toInt(); understood += w }
                monthOf(w) >= 0 -> { month = monthOf(w); understood += w }
                seasonOf(w) >= 0 -> { season = seasonOf(w); understood += w }
                SITES.entries.firstOrNull { w.startsWith(it.key) && (w.length - it.key.length) <= 2 } != null -> {
                    site = SITES.entries.first { w.startsWith(it.key) && (w.length - it.key.length) <= 2 }.value; understood += w
                }
                w.length >= 3 && hosts.any { it == w || it.startsWith("$w.") } -> { site = w; understood += w }
                w.length >= 3 && Kinds.words.entries.any { w.startsWith(it.key) } -> {
                    kinds += Kinds.words.entries.first { w.startsWith(it.key) }.value; understood += w
                }
                else -> terms += Stem.stem(w)
            }
        }
        var from = 0L; var to = Long.MAX_VALUE
        val c = Calendar.getInstance().apply { timeInMillis = now }
        fun dayStart(cal: Calendar) = (cal.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        when {
            month >= 0 -> {
                val y = if (year > 0) year else if (month > c.get(Calendar.MONTH)) c.get(Calendar.YEAR) - 1 else c.get(Calendar.YEAR)
                val s = Calendar.getInstance().apply { clear(); set(y, month, 1) }
                from = s.timeInMillis; s.add(Calendar.MONTH, 1); to = s.timeInMillis
            }
            season >= 0 -> {
                // the season's latest start that isn't in the future (winter starts in December of the year before)
                var y = if (year > 0) (if (season == 11) year - 1 else year) else c.get(Calendar.YEAR)
                val s = Calendar.getInstance().apply { clear(); set(y, season, 1) }
                if (year <= 0 && s.timeInMillis > now) { y -= 1; s.set(Calendar.YEAR, y) }
                from = s.timeInMillis; s.add(Calendar.MONTH, 3); to = s.timeInMillis
            }
            year > 0 -> {
                val s = Calendar.getInstance().apply { clear(); set(year, 0, 1) }
                from = s.timeInMillis; s.add(Calendar.YEAR, 1); to = s.timeInMillis
            }
            span == "today" -> from = dayStart(c).timeInMillis
            span == "yesterday" -> { val d = dayStart(c); to = d.timeInMillis; d.add(Calendar.DAY_OF_YEAR, -1); from = d.timeInMillis }
            span == "week" -> {
                val d = dayStart(c); d.firstDayOfWeek = Calendar.MONDAY; d.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                if (d.timeInMillis > now) d.add(Calendar.DAY_OF_YEAR, -7)
                if (last) { to = d.timeInMillis; d.add(Calendar.DAY_OF_YEAR, -7) }
                from = d.timeInMillis
            }
            span == "month" -> {
                val d = dayStart(c); d.set(Calendar.DAY_OF_MONTH, 1)
                if (last) { to = d.timeInMillis; d.add(Calendar.MONTH, -1) }
                from = d.timeInMillis
            }
            span == "year" -> {
                val d = dayStart(c); d.set(Calendar.DAY_OF_YEAR, 1)
                if (last) { to = d.timeInMillis; d.add(Calendar.YEAR, -1) }
                from = d.timeInMillis
            }
        }
        return Ask(terms.distinct(), kinds, from, to, site, understood)
    }

    /** The FTS4 query for the stems: every stem as a prefix, all of them needed. */
    fun match(terms: List<String>) = terms.map { t -> t.filter { it.isLetterOrDigit() } }.filter { it.isNotEmpty() }.joinToString(" ") { "$it*" }
}
