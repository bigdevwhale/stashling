package app.stashling.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import app.stashling.domain.Ask
import app.stashling.domain.Guess
import app.stashling.domain.Kind
import app.stashling.domain.Kinds
import app.stashling.domain.Links
import app.stashling.domain.Page
import app.stashling.domain.Query
import app.stashling.domain.Stem
import app.stashling.domain.Zoo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

private const val DAY = 86_400_000L

/** A save's outcome: the find, who took it, and whether it was already there. */
class Saved(val find: Find, val keepers: List<Keeper>, val dup: Boolean)

/** One result of a search, with the line of text where the words were found. */
class Hit(val find: Lite, val snippet: String)

/** The glade's memory: finds, keepers, and everything done with them. */
class Store(val ctx: Context?, val db: Db, val prefs: Prefs, scope: CoroutineScope) {
    val dao = db.dao()

    val world: StateFlow<World> = combine(
        combine(dao.keepers(), dao.lites(), dao.holds()) { k, f, h -> Triple(k, f, h) },
        combine(dao.bundles(), dao.bundleItems()) { b, i -> b to i },
    ) { (k, f, h), (b, i) -> World(k, f.associateBy { it.id }, h, b, i) }
        .stateIn(scope, SharingStarted.Eagerly, World())

    suspend fun now(): World = World(dao.keepersNow(), dao.lites().first().associateBy { it.id }, dao.holds().first(), dao.bundles().first(), dao.bundleItems().first())

    /** On the first run the glade gets its eleven keepers. */
    private val firstRun = Mutex()

    suspend fun ensureKeepers() = firstRun.withLock {
        if (dao.keepersNow().isNotEmpty()) return@withLock
        val t = System.currentTimeMillis()
        Zoo.all.filter { it.kind != null || it.id == "dragon" }.forEachIndexed { i, s ->
            dao.insert(Keeper(species = s.id, kinds = s.kind?.name.orEmpty(), pos = i, created = t))
        }
    }

    // ——— saving ———

    /** Saves what another app shared: a link (with the words around it) or plain text as a note. */
    suspend fun saveShared(text: String, subject: String = "", now: Long = System.currentTimeMillis()): Saved {
        val url = Links.first(text)
        if (url == null) return saveNote(listOf(subject, text).filter { it.isNotBlank() }.joinToString("\n\n"), now)
        val rest = text.replace(url, "").replace(Regex("\\s+"), " ").trim().trim('-', '—', '–', ':', '|').trim()
        val hint = subject.ifBlank { if (rest.length in 1..140) rest else "" }
        val note = if (rest.length > 140) rest else ""
        return saveLink(url, hint, note, now)
    }

    suspend fun saveLink(url: String, title: String = "", note: String = "", now: Long = System.currentTimeMillis(), kind: Kind? = null, runes: String = "", fetched: Int = 0): Saved {
        val norm = Links.norm(url)
        dao.byNorm(norm)?.let { old ->
            // a second save of a forgotten find brings it back from the ravine
            val back = if (old.gone > 0) old.copy(gone = 0).also { dao.update(it) } else old
            return Saved(back, dao.holdsOf(old.id).mapNotNull { h -> dao.keepersNow().firstOrNull { it.id == h.keeperId } }, dup = true)
        }
        val guess = if (kind != null) Guess(kind) else Kinds.guess(Page(url, title = title))
        val f0 = Find(url = url, norm = norm, title = title, note = note, host = Links.host(url), kind = guess.kind.name, runes = runes, saved = now, fetched = fetched)
        val id = dao.insert(f0)
        val f = f0.copy(id = id)
        index(f)
        val ks = route(f, guess)
        ks.forEach { dao.hold(Hold(id, it.id)) }
        return Saved(f, ks, dup = false)
    }

    suspend fun saveNote(text: String, now: Long = System.currentTimeMillis(), runes: String = ""): Saved {
        val clean = text.trim()
        val title = clean.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty().take(90)
        val f0 = Find(title = title, text = clean, kind = Kind.NOTE.name, saved = now, fetched = 1, minutes = Fetch.minutes(clean), runes = runes)
        val id = dao.insert(f0)
        val f = f0.copy(id = id)
        index(f)
        val ks = route(f, Guess(Kind.NOTE))
        ks.forEach { dao.hold(Hold(id, it.id)) }
        return Saved(f, ks, dup = false)
    }

    /** Saves a shared picture: a copy, at most 1600 px, in files/pics. */
    suspend fun savePic(uri: Uri, caption: String = "", now: Long = System.currentTimeMillis()): Saved? = withContext(Dispatchers.IO) {
        val c = ctx ?: return@withContext null
        val dir = File(c.filesDir, "pics").apply { mkdirs() }
        val file = File(dir, "p$now.jpg")
        val bmp = runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            var sample = 1
            while (maxOf(opts.outWidth, opts.outHeight) / sample > 1600) sample *= 2
            c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
        }.getOrNull() ?: return@withContext null
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        val f0 = Find(title = caption.take(90), note = if (caption.length > 90) caption else "", kind = Kind.IMAGE.name, pic = file.name, saved = now, fetched = 1)
        val id = dao.insert(f0)
        val f = f0.copy(id = id)
        index(f)
        val ks = route(f, Guess(Kind.IMAGE))
        ks.forEach { dao.hold(Hold(id, it.id)) }
        Saved(f, ks, dup = false)
    }

    fun picFile(name: String): File? = ctx?.let { File(File(it.filesDir, "pics"), name) }

    /**
     * Who takes a find: the keeper this site was taught to go to (twice by hand), otherwise the keeper of its kind;
     * a second kind (a video recipe) also goes to that kind's keeper.
     */
    private suspend fun route(f: Find, g: Guess): List<Keeper> {
        val ks = dao.keepersNow()
        if (ks.isEmpty()) return emptyList()
        val ruled = if (f.host.isNotEmpty()) dao.rules(f.host).firstOrNull { r -> r.n >= 2 && ks.any { it.id == r.keeperId } } else null
        val main = ruled?.let { r -> ks.first { it.id == r.keeperId } } ?: keeperFor(ks, g.kind)
        val also = g.also.mapNotNull { k -> ks.firstOrNull { k in it.kindSet() } }.filter { it.id != main.id }
        return listOf(main) + also
    }

    private fun keeperFor(ks: List<Keeper>, k: Kind) =
        ks.firstOrNull { k in it.kindSet() } ?: ks.firstOrNull { Kind.ARTICLE in it.kindSet() } ?: ks.first { it.species != "dragon" }

    suspend fun index(f: Find) {
        dao.index(FindFts(f.id, Stem.line(listOf(f.title, f.summary, f.note, f.runes, f.host.replace('.', ' '), f.text).joinToString(" "))))
    }

    // ——— reading pages ———

    /** Reads the page of a saved link: title, text, kind; a find still with its first keeper moves if the kind turns out different. */
    suspend fun fetch(id: Long): Boolean = withContext(Dispatchers.IO) {
        val f = dao.find(id) ?: return@withContext false
        if (f.url.isEmpty()) return@withContext true
        val got = runCatching { Fetch.get(f.url) }.getOrNull()
        if (got == null) { dao.update(f.copy(fetched = 2)); return@withContext false }
        val dead = got.status == 404 || got.status == 410
        val guess = Kinds.guess(Page(f.url, got.page.ogType, got.page.ldTypes, got.title.ifEmpty { f.title }))
        val newKind = if (f.kind == Kind.NOTE.name) Kind.NOTE else guess.kind
        val g = f.copy(
            title = got.title.ifEmpty { f.title }, summary = got.summary, text = got.text,
            minutes = Fetch.minutes(got.text), kind = newKind.name, fetched = if (got.status in 200..299) 1 else 2, lost = dead,
        )
        dao.update(g)
        index(g)
        // the first guess was only by the address: if the page says otherwise, hand it to the right keeper
        if (newKind.name != f.kind) {
            val ks = dao.keepersNow()
            val holds = dao.holdsOf(id)
            val first = keeperFor(ks, Kind.of(f.kind))
            if (holds.size == 1 && holds[0].keeperId == first.id && dao.rules(f.host).none { it.n >= 2 }) {
                dao.unholdAll(id)
                route(g, guess).forEach { dao.hold(Hold(id, it.id)) }
            }
        } else if (guess.also.isNotEmpty()) {
            val ks = dao.keepersNow()
            guess.also.mapNotNull { k -> ks.firstOrNull { k in it.kindSet() } }.forEach { dao.hold(Hold(id, it.id)) }
        }
        true
    }

    /** Pages not read yet, newest first, a few at a time (the worker comes back for the rest). */
    suspend fun fetchSome(n: Int = 12): Int {
        val ids = dao.unfetched(n)
        ids.forEach { fetch(it) }
        return ids.size
    }

    /** Walks round old links: those that answer 404 or 410 turn to stone. */
    suspend fun checkSome(n: Int = 25, now: Long = System.currentTimeMillis()): Int = withContext(Dispatchers.IO) {
        val ids = dao.toCheck(now - 30 * DAY, n)
        for (id in ids) {
            val f = dao.find(id) ?: continue
            val code = runCatching {
                org.jsoup.Jsoup.connect(f.url).ignoreHttpErrors(true).ignoreContentType(true).followRedirects(true).timeout(12_000)
                    .userAgent("Mozilla/5.0 (Linux; Android 14) Stashlings").maxBodySize(64_000).execute().statusCode()
            }.getOrNull()
            dao.update(f.copy(checked = now, lost = if (code == null) f.lost else code == 404 || code == 410))
        }
        ids.size
    }

    // ——— doing things with finds ———

    suspend fun open(id: Long, now: Long = System.currentTimeMillis()) {
        val f = dao.find(id) ?: return
        if (f.opened == 0L && now - f.saved >= 60 * DAY) prefs.did(Deed.WAITED)
        val h = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)
        if (h >= 22 || h < 4) prefs.nightOpens = prefs.nightOpens + 1
        val today = now / DAY
        prefs.openDays = (prefs.openDays.filter { (it.toLongOrNull() ?: 0) > today - 30 } + today.toString()).toSet()
        dao.update(f.copy(opened = now, opens = f.opens + 1))
    }

    suspend fun readToEnd(id: Long) {
        val f = dao.find(id) ?: return
        if (f.minutes >= 20) prefs.did(Deed.LONGREAD)
    }

    suspend fun letGo(id: Long, now: Long = System.currentTimeMillis()) { dao.find(id)?.let { dao.update(it.copy(gone = now)) } }
    suspend fun restore(id: Long) { dao.find(id)?.let { dao.update(it.copy(gone = 0)) } }

    /** Gone for good: out of the ravine, out of the index, its picture deleted. */
    suspend fun forget(id: Long) {
        val f = dao.find(id) ?: return
        if (f.pic.isNotEmpty()) picFile(f.pic)?.delete()
        dao.unholdAll(id); dao.unbundleAll(id); dao.unindex(id); dao.deleteFind(id)
    }

    suspend fun emptyRavine() { dao.allFinds().filter { it.gone > 0 }.forEach { forget(it.id) } }

    /** Hands a find from one keeper to another; the site is remembered, and twice makes a rule. */
    suspend fun move(findId: Long, from: Long?, to: Long) {
        if (from != null) dao.unhold(findId, from)
        dao.hold(Hold(findId, to))
        val f = dao.find(findId) ?: return
        val k = dao.keepersNow().firstOrNull { it.id == to } ?: return
        if (f.host.isNotEmpty() && k.species != "dragon") {
            val old = dao.rules(f.host).firstOrNull { it.keeperId == to }?.n ?: 0
            dao.rule(Rule(f.host, to, old + 1))
        }
    }

    suspend fun alsoTo(findId: Long, keeperId: Long) = dao.hold(Hold(findId, keeperId))
    suspend fun notTo(findId: Long, keeperId: Long) {
        if (dao.holdsOf(findId).size > 1) dao.unhold(findId, keeperId)
    }

    suspend fun treasure(findId: Long, on: Boolean) {
        val d = dao.keepersNow().firstOrNull { it.species == "dragon" } ?: return
        if (on) dao.hold(Hold(findId, d.id)) else dao.unhold(findId, d.id)
    }

    suspend fun edit(id: Long, title: String? = null, note: String? = null, runes: String? = null) {
        val f = dao.find(id) ?: return
        val g = f.copy(
            title = title ?: f.title, note = note ?: f.note,
            runes = runes?.lowercase()?.split(Regex("[\\s,#]+"))?.filter { it.isNotBlank() }?.distinct()?.joinToString(" ") ?: f.runes,
        )
        dao.update(g); index(g)
    }

    suspend fun sparkle(id: Long, para: Int) {
        val f = dao.find(id) ?: return
        val set = f.sparkles.split(',').filter { it.isNotBlank() }.toMutableSet()
        if (!set.add(para.toString())) set.remove(para.toString())
        dao.update(f.copy(sparkles = set.sortedBy { it.toInt() }.joinToString(",")))
    }

    // ——— keepers ———

    suspend fun addKeeper(species: String, name: String, kinds: Set<Kind> = emptySet()): Long {
        val ks = dao.keepersNow()
        val id = dao.insert(Keeper(species = species, name = name.trim(), pos = (ks.maxOfOrNull { it.pos } ?: 0) + 1, created = System.currentTimeMillis()))
        setKinds(id, kinds)
        return id
    }

    suspend fun renameKeeper(id: Long, name: String) { dao.keepersNow().firstOrNull { it.id == id }?.let { dao.update(it.copy(name = name.trim())) } }

    /** Gives a keeper these kinds; another keeper that had them lets them go. */
    suspend fun setKinds(id: Long, kinds: Set<Kind>) {
        for (k in dao.keepersNow()) {
            val mine = k.kindSet()
            val next = if (k.id == id) kinds else mine - kinds
            if (next != mine) dao.update(k.copy(kinds = next.joinToString(",") { it.name }))
        }
    }

    /** A keeper leaves the glade: the finds only it held go to the keepers of their kinds. */
    suspend fun removeKeeper(id: Long) {
        val held = dao.heldBy(id)
        val k = dao.keepersNow().firstOrNull { it.id == id } ?: return
        dao.dropKeeperHolds(id); dao.dropRules(id); dao.deleteKeeper(id)
        // its kinds go back to their own keepers, or to the bookworm
        val left = dao.keepersNow()
        for (kind in k.kindSet()) if (left.none { kind in it.kindSet() }) {
            val home = left.firstOrNull { it.species == Zoo.forKind(kind).id } ?: left.firstOrNull { Kind.ARTICLE in it.kindSet() }
            home?.let { dao.update(it.copy(kinds = (it.kindSet() + kind).joinToString(",") { x -> x.name })) }
        }
        val ks = dao.keepersNow()
        for (h in held) if (dao.holdsOf(h.findId).isEmpty()) {
            val f = dao.find(h.findId) ?: continue
            dao.hold(Hold(f.id, keeperFor(ks, Kind.of(f.kind)).id))
        }
    }

    suspend fun reorder(ids: List<Long>) {
        val ks = dao.keepersNow().associateBy { it.id }
        ids.forEachIndexed { i, id -> ks[id]?.let { if (it.pos != i) dao.update(it.copy(pos = i)) } }
    }

    // ——— bundles ———

    suspend fun newBundle(name: String): Long = dao.insert(Bundle(name = name.trim(), created = System.currentTimeMillis()))
    suspend fun renameBundle(b: Bundle, name: String) = dao.update(b.copy(name = name.trim()))
    suspend fun deleteBundle(id: Long) { dao.clearBundle(id); dao.deleteBundle(id) }
    suspend fun bundle(bundleId: Long, findId: Long, on: Boolean) {
        if (on) dao.insert(BundleItem(bundleId, findId, (System.currentTimeMillis() / 1000).toInt())) else dao.unbundle(bundleId, findId)
    }

    // ——— search ———

    suspend fun search(q: String, w: World): Pair<Ask, List<Hit>> {
        val ask = Query.parse(q, w.finds.values.map { it.host }.toSet())
        if (ask.empty) return ask to emptyList()
        val ids: Set<Long>? = if (ask.terms.isEmpty()) null else runCatching { dao.match(Query.match(ask.terms)).toSet() }.getOrDefault(emptySet())
        val found = w.kept.filter { f ->
            (ids == null || f.id in ids) &&
                (ask.kinds.isEmpty() || Kind.of(f.kind) in ask.kinds) &&
                f.saved >= ask.from && f.saved < ask.to &&
                (ask.site.isEmpty() || f.host.contains(ask.site))
        }
        // words in the title count most, then in the note and runes
        fun score(f: Lite): Int {
            val t = Stem.words(f.title).toSet(); val n = Stem.words(f.note + " " + f.runes).toSet()
            return ask.terms.sumOf { s -> (if (t.any { it.startsWith(s) }) 3 else 0) + (if (n.any { it.startsWith(s) }) 2 else 0) }
        }
        val sorted = found.sortedWith(compareByDescending<Lite> { score(it) }.thenByDescending { it.saved }).take(200)
        val hits = sorted.map { f -> Hit(f, if (ask.terms.isEmpty()) "" else snippet(f, ask.terms)) }
        return ask to hits
    }

    /** The sentence of the text (or note, or summary) where the first word was found. */
    private suspend fun snippet(f: Lite, terms: List<String>): String {
        val full = dao.find(f.id) ?: return ""
        for (src in listOf(full.note, full.summary, full.text)) {
            if (src.isBlank()) continue
            val sentences = src.split(Regex("(?<=[.!?…])\\s+|\\n+"))
            val hit = sentences.firstOrNull { s -> val ws = Stem.words(s); terms.any { t -> ws.any { it.startsWith(t) } } }
            if (hit != null) return hit.removePrefix("## ").trim().let { if (it.length > 180) it.take(177) + "…" else it }
        }
        return ""
    }

    // ——— everything ———

    suspend fun wipe() {
        ctx?.let { File(it.filesDir, "pics").deleteRecursively() }
        dao.wipeFinds(); dao.wipeIndex(); dao.wipeHolds(); dao.wipeRules(); dao.wipeBundles(); dao.wipeBundleItems(); dao.wipeKeepers()
        prefs.wipe()
        ensureKeepers()
    }
}
