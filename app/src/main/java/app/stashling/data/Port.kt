package app.stashling.data

import androidx.room.withTransaction
import app.stashling.domain.Kind
import app.stashling.domain.Links
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** A link coming in from elsewhere: a browser's bookmarks, Pocket, Raindrop, Telegram. */
data class Incoming(
    val url: String,
    val title: String = "",
    val tags: List<String> = emptyList(),
    val folder: String = "",
    val added: Long = 0,
    val note: String = "",
)

/** Bringing finds in from other places and taking them out. */
object Port {

    /** Guesses the format from the text and reads it. */
    fun read(text: String): List<Incoming> {
        val t = text.trimStart('\uFEFF', ' ', '\n', '\r', '\t')
        return when {
            t.startsWith("{") && t.contains("\"app\"") && t.contains("stashling") -> emptyList() // own backup: Port.restore
            t.startsWith("{") || t.startsWith("[") -> runCatching { telegram(t) }.getOrDefault(emptyList()).ifEmpty { plain(t) }
            t.contains("<a ", ignoreCase = true) && t.contains("href", ignoreCase = true) -> html(t)
            looksCsv(t) -> csv(t)
            else -> plain(t)
        }.filter { it.url.startsWith("http") }.distinctBy { Links.norm(it.url) }
    }

    fun isBackup(text: String) = text.trimStart('\uFEFF', ' ', '\n').let { it.startsWith("{") && it.contains("\"app\"") && it.contains("stashling") }

    /** A browser's (or Pocket's) bookmarks file: <A HREF ADD_DATE TAGS> in folders of <H3>. */
    fun html(text: String): List<Incoming> {
        val doc = Jsoup.parse(text)
        return doc.select("a[href]").map { a ->
            val dl = a.parents().firstOrNull { it.tagName() == "dl" }
            val h3 = dl?.previousElementSibling()?.takeIf { it.tagName() == "h3" }
            Incoming(
                url = a.attr("href").trim(),
                title = a.text().trim(),
                tags = a.attr("tags").split(',', '|').map { it.trim() }.filter { it.isNotEmpty() },
                folder = h3?.text()?.trim().orEmpty().takeUnless { it.equals("Bookmarks bar", true) || it.equals("Панель закладок", true) || it.equals("Unread", true) || it.equals("Read Archive", true) }.orEmpty(),
                added = (a.attr("add_date").ifEmpty { a.attr("time_added") }).toLongOrNull()?.let { if (it < 10_000_000_000L) it * 1000 else it } ?: 0,
            )
        }
    }

    private fun looksCsv(t: String): Boolean {
        val head = t.lineSequence().firstOrNull().orEmpty().lowercase()
        return head.contains(",") && (head.contains("url") || head.contains("link"))
    }

    /** Pocket's or Raindrop's export, or any table with a url column. */
    fun csv(text: String): List<Incoming> {
        val rows = csvRows(text)
        if (rows.isEmpty()) return emptyList()
        val head = rows[0].map { it.trim().lowercase() }
        fun col(vararg names: String) = names.firstNotNullOfOrNull { n -> head.indexOf(n).takeIf { it >= 0 } } ?: -1
        val cUrl = col("url", "link", "href"); val cTitle = col("title", "name"); val cTags = col("tags", "tag")
        val cTime = col("time_added", "created", "date", "added", "created_at"); val cFolder = col("folder", "collection")
        val cNote = col("note", "excerpt", "description")
        if (cUrl < 0) return emptyList()
        return rows.drop(1).mapNotNull { r ->
            fun at(i: Int) = if (i in r.indices) r[i].trim() else ""
            val url = at(cUrl).ifEmpty { return@mapNotNull null }
            Incoming(url, at(cTitle), at(cTags).split(',', '|').map { it.trim() }.filter { it.isNotEmpty() }, at(cFolder).takeUnless { it.equals("Unsorted", true) }.orEmpty(), time(at(cTime)), at(cNote))
        }
    }

    private fun time(s: String): Long {
        if (s.isEmpty()) return 0
        s.toLongOrNull()?.let { return if (it < 10_000_000_000L) it * 1000 else it }
        for (p in listOf("yyyy-MM-dd'T'HH:mm:ss.SSSX", "yyyy-MM-dd'T'HH:mm:ssX", "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd")) {
            runCatching { return SimpleDateFormat(p, Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(s)!!.time }
        }
        return 0
    }

    /** RFC 4180-ish: quotes, doubled quotes, commas and line breaks inside quotes. */
    fun csvRows(text: String): List<List<String>> {
        val rows = ArrayList<List<String>>()
        var row = ArrayList<String>()
        val cell = StringBuilder()
        var q = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (q) {
                if (c == '"') { if (i + 1 < text.length && text[i + 1] == '"') { cell.append('"'); i++ } else q = false } else cell.append(c)
            } else when (c) {
                '"' -> q = true
                ',' -> { row += cell.toString(); cell.setLength(0) }
                '\n', '\r' -> {
                    if (c == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                    row += cell.toString(); cell.setLength(0)
                    if (row.any { it.isNotEmpty() }) rows += row
                    row = ArrayList()
                }
                else -> cell.append(c)
            }
            i++
        }
        row += cell.toString()
        if (row.any { it.isNotEmpty() }) rows += row
        return rows
    }

    /** Telegram Desktop's export (result.json): the links in messages, Saved Messages included. */
    fun telegram(text: String): List<Incoming> {
        val root = JSONObject(text)
        val msgs = root.optJSONArray("messages") ?: return emptyList()
        val out = ArrayList<Incoming>()
        for (i in 0 until msgs.length()) {
            val m = msgs.optJSONObject(i) ?: continue
            val added = m.optString("date_unixtime").toLongOrNull()?.times(1000) ?: 0
            val plain = StringBuilder()
            val urls = ArrayList<String>()
            when (val t = m.opt("text")) {
                is String -> plain.append(t)
                is JSONArray -> for (j in 0 until t.length()) {
                    when (val p = t.opt(j)) {
                        is String -> plain.append(p)
                        is JSONObject -> {
                            plain.append(p.optString("text"))
                            if (p.optString("type") == "text_link") urls += p.optString("href")
                        }
                    }
                }
            }
            urls += Links.all(plain.toString())
            val words = urls.fold(plain.toString()) { acc, u -> acc.replace(u, "") }.replace(Regex("\\s+"), " ").trim()
            for (u in urls.distinct()) out += Incoming(u, if (words.length in 1..140) words else "", added = added, note = if (words.length > 140) words else "")
        }
        return out
    }

    fun plain(text: String) = Links.all(text).map { Incoming(it) }

    /** Saves the incoming links; a folder named like a keeper goes to that keeper, other folders become runes. */
    suspend fun bring(store: Store, items: List<Incoming>): Int {
        var n = 0
        store.db.withTransaction {
            val ks = store.dao.keepersNow()
            for (it in items) {
                val keeper = ks.firstOrNull { k -> it.folder.isNotEmpty() && k.title().equals(it.folder, ignoreCase = true) }
                val runes = (it.tags + if (keeper == null && it.folder.isNotEmpty()) listOf(it.folder) else emptyList())
                    .map { t -> t.lowercase().trim().replace(Regex("\\s+"), "_") }.filter { t -> t.isNotEmpty() }.distinct().joinToString(" ")
                val s = store.saveLink(it.url, it.title, it.note, now = if (it.added > 0) it.added else System.currentTimeMillis(), runes = runes)
                if (!s.dup) {
                    n++
                    if (keeper != null && s.keepers.none { k -> k.id == keeper.id }) {
                        store.dao.unholdAll(s.find.id); store.dao.hold(Hold(s.find.id, keeper.id))
                    }
                }
            }
        }
        if (n > 0) store.prefs.did(Deed.IMPORTED)
        return n
    }

    // ——— out ———

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    /** The bookmarks format every browser imports: one folder per keeper. */
    fun toHtml(w: World): String = buildString {
        append("<!DOCTYPE NETSCAPE-Bookmark-file-1>\n<META HTTP-EQUIV=\"Content-Type\" CONTENT=\"text/html; charset=UTF-8\">\n<TITLE>Stashlings</TITLE>\n<H1>Stashlings</H1>\n<DL><p>\n")
        for (k in w.keepers) {
            val fs = w.keptBy(k).filter { it.url.isNotEmpty() }
            if (fs.isEmpty()) continue
            append("  <DT><H3>${esc(k.title())}</H3>\n  <DL><p>\n")
            for (f in fs) append("    <DT><A HREF=\"${esc(f.url)}\" ADD_DATE=\"${f.saved / 1000}\" TAGS=\"${esc(f.runes.replace(' ', ','))}\">${esc(f.title.ifEmpty { f.url })}</A>\n")
            append("  </DL><p>\n")
        }
        append("</DL><p>\n")
    }

    fun toMarkdown(w: World): String = buildString {
        append("# Stashlings\n")
        for (k in w.keepers) {
            val fs = w.keptBy(k)
            if (fs.isEmpty()) continue
            append("\n## ${k.title()}\n\n")
            for (f in fs) {
                val title = f.title.ifEmpty { f.url.ifEmpty { "…" } }.replace("[", "(").replace("]", ")")
                append("- ").append(if (f.url.isNotEmpty()) "[$title](${f.url})" else title)
                if (f.runes.isNotEmpty()) append(" ").append(f.runes.split(' ').joinToString(" ") { "#$it" })
                if (f.note.isNotEmpty()) append(" – ").append(f.note.replace('\n', ' '))
                append('\n')
            }
        }
    }

    /** Everything, texts included, to move to another phone. */
    suspend fun toJson(store: Store): String {
        val ks = store.dao.keepersNow()
        val holds = store.dao.holds().first().groupBy { it.findId }
        val root = JSONObject().put("app", "stashling").put("version", 1)
        root.put("keepers", JSONArray().apply { ks.forEach { put(JSONObject().put("id", it.id).put("species", it.species).put("name", it.name).put("kinds", it.kinds)) } })
        root.put("finds", JSONArray().apply {
            for (f in store.dao.allFinds()) put(JSONObject()
                .put("url", f.url).put("title", f.title).put("summary", f.summary).put("text", f.text).put("note", f.note)
                .put("kind", f.kind).put("runes", f.runes).put("minutes", f.minutes).put("saved", f.saved).put("opened", f.opened)
                .put("opens", f.opens).put("gone", f.gone).put("lost", f.lost).put("sparkles", f.sparkles)
                .put("keepers", JSONArray(holds[f.id].orEmpty().map { it.keeperId })))
        })
        return root.toString()
    }

    /** Brings back a Stashlings backup: keepers matched by creature and name, finds not already here. */
    suspend fun restore(store: Store, text: String): Int {
        val root = JSONObject(text)
        val dao = store.dao
        var n = 0
        store.db.withTransaction {
            val map = HashMap<Long, Long>()
            val ks = root.optJSONArray("keepers") ?: JSONArray()
            for (i in 0 until ks.length()) {
                val o = ks.getJSONObject(i)
                val here = dao.keepersNow().firstOrNull { it.species == o.optString("species") && it.name == o.optString("name") }
                map[o.optLong("id")] = here?.id ?: dao.insert(Keeper(species = o.optString("species"), name = o.optString("name"), pos = 100 + i, created = System.currentTimeMillis()))
            }
            val fs = root.optJSONArray("finds") ?: JSONArray()
            for (i in 0 until fs.length()) {
                val o = fs.getJSONObject(i)
                val url = o.optString("url")
                val norm = Links.norm(url)
                if (norm.isNotEmpty() && dao.byNorm(norm) != null) continue
                val f = Find(
                    url = url, norm = norm, title = o.optString("title"), summary = o.optString("summary"), text = o.optString("text"),
                    note = o.optString("note"), host = Links.host(url).takeIf { url.isNotEmpty() }.orEmpty(), kind = Kind.of(o.optString("kind")).name,
                    runes = o.optString("runes"), minutes = o.optInt("minutes"), saved = o.optLong("saved"), opened = o.optLong("opened"),
                    opens = o.optInt("opens"), gone = o.optLong("gone"), lost = o.optBoolean("lost"), fetched = 1, sparkles = o.optString("sparkles"),
                )
                val id = dao.insert(f)
                dao.index(FindFts(id, app.stashling.domain.Stem.line(listOf(f.title, f.summary, f.note, f.runes, f.host.replace('.', ' '), f.text).joinToString(" "))))
                val held = o.optJSONArray("keepers") ?: JSONArray()
                var any = false
                for (j in 0 until held.length()) map[held.optLong(j)]?.let { dao.hold(Hold(id, it)); any = true }
                if (!any) dao.keepersNow().firstOrNull { Kind.of(f.kind) in it.kindSet() }?.let { dao.hold(Hold(id, it.id)) }
                n++
            }
        }
        return n
    }
}
