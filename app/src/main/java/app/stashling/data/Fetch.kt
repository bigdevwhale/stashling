package app.stashling.data

import app.stashling.domain.Page
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

/** What a page gave us: its title, a line about it, its readable text and what it is. */
class Fetched(
    val url: String,
    val title: String,
    val summary: String,
    val text: String,
    val page: Page,
    /** HTTP status: 404 and 410 mean the link is dead. */
    val status: Int,
)

/** Reads a page: its title and description from the meta tags, its text from the biggest block of paragraphs. */
object Fetch {
    private const val UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36"

    fun get(url: String): Fetched {
        val res = Jsoup.connect(url).userAgent(UA).timeout(15_000).followRedirects(true)
            .ignoreHttpErrors(true).ignoreContentType(true).maxBodySize(4_000_000)
            .header("Accept-Language", "ru,en;q=0.8").execute()
        val status = res.statusCode()
        val type = res.contentType().orEmpty()
        val finalUrl = res.url().toString()
        if (!type.contains("html")) {
            return Fetched(finalUrl, "", "", "", Page(finalUrl), status)
        }
        return parse(res.parse(), finalUrl, status)
    }

    fun parse(doc: Document, url: String, status: Int = 200): Fetched {
        fun meta(vararg keys: String) = keys.firstNotNullOfOrNull { k ->
            doc.selectFirst("meta[property=$k], meta[name=$k]")?.attr("content")?.trim()?.takeIf { it.isNotEmpty() }
        }.orEmpty()
        val title = meta("og:title", "twitter:title").ifEmpty { doc.title().trim() }
        val summary = meta("og:description", "twitter:description", "description")
        val ogType = meta("og:type").lowercase()
        val ld = ldTypes(doc)
        val text = readable(doc)
        return Fetched(url, clean(title), clean(summary).take(400), text, Page(url, ogType, ld, title), status)
    }

    private fun clean(s: String) = s.replace(Regex("\\s+"), " ").trim()

    /** The @type values of the page's JSON-LD («Recipe», «Product», …). */
    private fun ldTypes(doc: Document): Set<String> {
        val out = HashSet<String>()
        fun walk(v: Any?) {
            when (v) {
                is JSONObject -> {
                    when (val t = v.opt("@type")) { is String -> out += t; is JSONArray -> for (i in 0 until t.length()) out += t.optString(i) }
                    v.optJSONArray("@graph")?.let { walk(it) }
                }
                is JSONArray -> for (i in 0 until v.length()) walk(v.opt(i))
            }
        }
        for (s in doc.select("script[type=application/ld+json]")) {
            val raw = s.data().trim()
            runCatching { walk(if (raw.startsWith("[")) JSONArray(raw) else JSONObject(raw)) }
        }
        return out
    }

    /**
     * The page's readable text: the <article> if there is one, otherwise the element whose direct paragraphs
     * hold the most text; headings, paragraphs, list items and quotes, one per line pair.
     */
    fun readable(doc: Document): String {
        val body = doc.body() ?: return ""
        body.select("script, style, noscript, nav, header, footer, aside, form, iframe, svg, button, [role=navigation], [aria-hidden=true], .comments, #comments").remove()
        val root: Element = body.selectFirst("article") ?: run {
            val score = HashMap<Element, Int>()
            // a paragraph counts fully for its parent and half for the grandparent, so text split into sections still wins
            for (p in body.select("p")) {
                val n = p.text().length
                val parent = p.parent() ?: continue
                score[parent] = (score[parent] ?: 0) + n
                parent.parent()?.let { score[it] = (score[it] ?: 0) + n / 2 }
            }
            score.maxByOrNull { it.value }?.key ?: body
        }
        val parts = ArrayList<String>()
        for (e in root.select("h1, h2, h3, h4, p, li, blockquote, pre")) {
            // a paragraph inside a quote or a list item is already in its parent's text
            if (e.parents().takeWhile { it != root }.any { it.tagName() in NESTS }) continue
            val t = clean(e.text())
            if (t.isEmpty()) continue
            if (e.tagName() == "li" && t.length < 3) continue
            parts += if (e.tagName().startsWith("h")) "## $t" else t
        }
        val text = parts.joinToString("\n\n")
        // A page of a few words isn't worth keeping as text (a shop, a map, a player).
        return if (text.split(' ').size < 60) "" else text.take(200_000)
    }

    private val NESTS = setOf("p", "li", "blockquote")

    /** Reading time: 180 words a minute, at least one. */
    fun minutes(text: String): Int = if (text.isBlank()) 0 else maxOf(1, text.split(Regex("\\s+")).size / 180)
}
