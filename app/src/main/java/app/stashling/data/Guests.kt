package app.stashling.data

import app.stashling.domain.tr

private const val DAY = 86_400_000L

/**
 * Rare guests: creatures who come to the glade when the owner does something worth it,
 * and then may keep one of the owner's own collections. Four are there from the start.
 */
class Guest(val species: String, val ru: String, val en: String, val met: (World, Prefs) -> Boolean, val progress: (World, Prefs) -> String = { _, _ -> "" }) {
    val why get() = tr(ru, en)
}

object Deed {
    const val WAITED = "waited"      // opened a find that had waited 60 days
    const val LONGREAD = "longread"  // read a text of 20+ minutes to the end
    const val IMPORTED = "imported"
}

object Guests {
    private fun polished(w: World) = w.finds.values.count { it.opened > 0 }

    val all = listOf(
        Guest("squirrel", "Живёт на поляне с самого начала", "Lives on the glade from the start", { _, _ -> true }),
        Guest("raven", "Живёт на поляне с самого начала", "Lives on the glade from the start", { _, _ -> true }),
        Guest("frog", "Живёт на поляне с самого начала", "Lives on the glade from the start", { _, _ -> true }),
        Guest("badger", "Живёт на поляне с самого начала", "Lives on the glade from the start", { _, _ -> true }),
        Guest("otter", "Откройте 10 находок", "Open 10 finds", { w, _ -> polished(w) >= 10 }, { w, _ -> "${minOf(polished(w), 10)}/10" }),
        Guest("hare", "Открывайте находки 5 дней за неделю", "Open finds on 5 days in a week", { w, p -> weekDays(w, p) >= 5 }, { w, p -> "${minOf(weekDays(w, p), 5)}/5" }),
        Guest("raccoon", "Соберите находки с 25 разных сайтов", "Gather finds from 25 different sites", { w, _ -> sites(w) >= 25 }, { w, _ -> "${minOf(sites(w), 25)}/25" }),
        Guest("beaver", "Отпустите 15 находок в овраг", "Let 15 finds go to the ravine", { w, _ -> gone(w) >= 15 }, { w, _ -> "${minOf(gone(w), 15)}/15" }),
        Guest("snail", "Откройте находку, которая ждала больше двух месяцев", "Open a find that waited more than two months", { _, p -> Deed.WAITED in p.deeds }),
        Guest("bat", "Откройте 5 находок поздно вечером", "Open 5 finds late at night", { _, p -> p.nightOpens >= 5 }, { _, p -> "${minOf(p.nightOpens, 5)}/5" }),
        Guest("salamander", "Дочитайте до конца лонгрид на 20 минут", "Read a 20-minute longread to the end", { _, p -> Deed.LONGREAD in p.deeds }),
        Guest("turtle", "Храните находки 100 дней", "Keep finds for 100 days", { w, _ -> keptDays(w) >= 100 }, { w, _ -> "${minOf(keptDays(w), 100)}/100" }),
    )

    private fun sites(w: World) = w.finds.values.map { it.host }.filter { it.isNotEmpty() }.toSet().size
    private fun gone(w: World) = w.finds.values.count { it.gone > 0 }
    private fun keptDays(w: World) = w.finds.values.minOfOrNull { it.saved }?.let { ((w.now - it) / DAY).toInt() } ?: 0
    private fun weekDays(w: World, p: Prefs): Int {
        val today = w.now / DAY
        return p.openDays.mapNotNull { it.toLongOrNull() }.count { today - it in 0..6 }
    }

    fun of(species: String) = all.firstOrNull { it.species == species }
    fun arrived(w: World, p: Prefs) = all.filter { it.met(w, p) }.map { it.species }.toSet()
}
