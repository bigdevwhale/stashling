package app.stashling.domain

import kotlin.math.abs

/** The language the app speaks right now (set from the activity's locale). */
object Lang { @Volatile var ru = true }

fun tr(ru: String, en: String) = if (Lang.ru) ru else en

fun plural(n: Long, one: String, few: String, many: String): String {
    val a = abs(n) % 100; val b = a % 10
    return if (a in 11..14) many else when (b) { 1L -> one; 2L, 3L, 4L -> few; else -> many }
}

/** «5 находок» / «5 finds». */
fun finds(n: Int) = if (Lang.ru) "$n ${plural(n.toLong(), "находка", "находки", "находок")}" else "$n ${if (n == 1) "find" else "finds"}"
fun minutes(n: Int) = if (Lang.ru) "$n мин" else "$n min"

private const val DAY = 86_400_000L

/** How long ago, in plain words: «сегодня», «вчера», «3 дня назад», «в марте», «в марте 2025». */
fun ago(t: Long, now: Long = System.currentTimeMillis()): String {
    val days = ((now - t) / DAY).toInt()
    return when {
        days <= 0 -> tr("сегодня", "today")
        days == 1 -> tr("вчера", "yesterday")
        days < 7 -> if (Lang.ru) "$days ${plural(days.toLong(), "день", "дня", "дней")} назад" else "$days days ago"
        days < 30 -> { val w = days / 7; if (Lang.ru) (if (w == 1) "неделю назад" else "$w ${plural(w.toLong(), "неделю", "недели", "недель")} назад") else if (w == 1) "a week ago" else "$w weeks ago" }
        else -> {
            val c = java.util.Calendar.getInstance().apply { timeInMillis = t }
            val n = java.util.Calendar.getInstance().apply { timeInMillis = now }
            val m = c.get(java.util.Calendar.MONTH)
            val y = c.get(java.util.Calendar.YEAR)
            val month = if (Lang.ru) MONTHS_IN[m] else MONTHS_EN[m]
            if (Lang.ru) (if (y == n.get(java.util.Calendar.YEAR)) "в $month" else "в $month $y") else (if (y == n.get(java.util.Calendar.YEAR)) "in $month" else "in $month $y")
        }
    }
}

val MONTHS_IN = listOf("январе", "феврале", "марте", "апреле", "мае", "июне", "июле", "августе", "сентябре", "октябре", "ноябре", "декабре")
val MONTHS_EN = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
