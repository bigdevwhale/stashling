package app.stashling.data

import app.stashling.domain.Kind
import app.stashling.domain.Species
import app.stashling.domain.Zoo
import app.stashling.domain.tr

private const val DAY = 86_400_000L

/** Everything on the glade at one moment, as the screens see it. */
class World(
    val keepers: List<Keeper> = emptyList(),
    val finds: Map<Long, Lite> = emptyMap(),
    val holds: List<Hold> = emptyList(),
    val bundles: List<Bundle> = emptyList(),
    val bundleItems: List<BundleItem> = emptyList(),
    val now: Long = System.currentTimeMillis(),
) {
    val keeperById = keepers.associateBy { it.id }
    /** Finds of each keeper, newest first. */
    val byKeeper: Map<Long, List<Lite>> = holds.groupBy { it.keeperId }
        .mapValues { (_, hs) -> hs.mapNotNull { finds[it.findId] }.sortedByDescending { it.saved } }
    val keepersOf: Map<Long, List<Keeper>> = holds.groupBy { it.findId }
        .mapValues { (_, hs) -> hs.mapNotNull { keeperById[it.keeperId] }.sortedBy { it.pos } }

    val kept get() = finds.values.filter { it.gone == 0L }
    val ravine get() = finds.values.filter { it.gone > 0L }.sortedByDescending { it.gone }

    fun keptBy(k: Keeper) = byKeeper[k.id].orEmpty().filter { it.gone == 0L }
    fun keeperOf(f: Lite) = keepersOf[f.id]?.firstOrNull()
    fun dragon() = keepers.firstOrNull { it.species == "dragon" }
    fun isTreasure(f: Lite) = keepersOf[f.id].orEmpty().any { it.species == "dragon" }
    fun bundleFinds(b: Bundle) = bundleItems.filter { it.bundleId == b.id }.mapNotNull { finds[it.findId] }

    val loaded get() = keepers.isNotEmpty()
}

fun Keeper.species(): Species = Zoo.of(species)
fun Keeper.kindSet(): Set<Kind> = kinds.split(',').filter { it.isNotBlank() }.map { Kind.of(it) }.toSet()
/** «Статьи» for the bookworm, «Сокровища» for the dragon, the owner's own name for the rest. */
fun Keeper.title(): String = name.ifBlank {
    kindSet().firstOrNull()?.title ?: if (species == "dragon") tr("Сокровища", "Treasures") else species().name
}

/** A find's look: shining, dusty or frosted, depending on how long it has waited unopened. */
enum class Dust { FRESH, BRIGHT, DUSTY, GREY, FROST }

object Growth {
    /** 0 young, 1 grown, 2 old and wise: by how many of its finds were ever opened. */
    fun stage(polished: Int) = when { polished >= 40 -> 2; polished >= 8 -> 1; else -> 0 }
    fun nextAt(stage: Int) = when (stage) { 0 -> 8; 1 -> 40; else -> 0 }

    /** Asleep under a heap: too many finds it keeps were never opened. */
    const val HEAP = 20
    fun asleep(unopened: Int) = unopened >= HEAP

    fun dust(f: Lite, now: Long): Dust {
        if (f.opened > 0) return if (now - f.opened < 3 * DAY) Dust.BRIGHT else Dust.FRESH
        val days = (now - f.saved) / DAY
        return when {
            days < 7 -> Dust.BRIGHT
            days < 30 -> Dust.DUSTY
            days < 120 -> Dust.GREY
            else -> Dust.FROST
        }
    }

    /** The art of the find: its kind's treasure, a fossil when the link died. */
    fun item(f: Lite) = if (f.lost) Kind.FOSSIL else Kind.of(f.kind).item
}

/** The morning visitor: one creature brings back one find the owner forgot. */
object Morning {
    fun pick(w: World, day: Long): Lite? {
        val kept = w.kept.filter { it.fetched != 0 || it.title.isNotEmpty() }
        val now = w.now
        val pool = kept.filter { it.opened == 0L && now - it.saved > 14 * DAY }.ifEmpty {
            kept.filter { it.opened == 0L && now - it.saved > 3 * DAY }
        }.ifEmpty { kept.filter { it.opened > 0 && now - it.opened > 60 * DAY } }
        if (pool.isEmpty()) return null
        val sorted = pool.sortedBy { it.id }
        return sorted[((day * 2654435761L) ushr 7).mod(sorted.size.toLong()).toInt()]
    }
}

/** What happened this week, for the Sunday fair. */
class Week(w: World, val from: Long, val to: Long) {
    val brought = w.finds.values.filter { it.saved in from until to }
    val polished = w.finds.values.filter { it.opened in from until to }
    val letGo = w.finds.values.filter { it.gone in from until to }
    val sites = brought.filter { it.host.isNotEmpty() }.groupingBy { it.host }.eachCount().entries.sortedByDescending { it.value }.take(3)
    /** The keeper who was busiest: brought plus polished. */
    val busiest: Keeper? = w.keepers.maxByOrNull { k ->
        val ids = w.byKeeper[k.id].orEmpty().map { it.id }.toSet()
        brought.count { it.id in ids } + polished.count { it.id in ids }
    }?.takeIf { brought.isNotEmpty() || polished.isNotEmpty() }
    /** The longest text opened this week. */
    val best = polished.filter { it.minutes > 0 }.maxByOrNull { it.minutes }
}
