package app.stashling.domain

/** Links: finding them in shared text, telling two spellings of one link apart from two links. */
object Links {
    private val URL = Regex("""(?i)\b((?:https?://|www\.)[^\s<>"'«»]+)""")
    private val TRACKING = setOf("fbclid", "gclid", "yclid", "dclid", "msclkid", "igshid", "si", "feature", "ref_src", "_openstat", "utm_referrer", "mc_cid", "mc_eid",
        "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "utm_id", "utm_name", "utm_place", "utm_reader", "utm_social", "utm_brand")

    /** Every link in a piece of text, trimmed of trailing punctuation. */
    fun all(text: String): List<String> = URL.findAll(text).map { m ->
        var u = m.value.trimEnd('.', ',', ';', ':', '!', '?', ']', '…')
        // a closing bracket belongs to the link only when the link opened one: «(see https://x.org/a)» vs «…/Foo_(bar)»
        while (u.endsWith(")") && u.count { it == '(' } < u.count { it == ')' }) u = u.dropLast(1).trimEnd('.', ',', ';', ':', '!', '?')
        if (!u.startsWith("http", ignoreCase = true)) u = "https://$u"
        u
    }.distinct().toList()

    fun first(text: String): String? = all(text).firstOrNull()

    /** «habr.com» for https://www.habr.com/ru/articles/1/ – no www., no m. */
    fun host(url: String): String {
        val h = url.substringAfter("://", url).substringBefore('/').substringBefore('?').substringBefore('#').substringBefore(':').lowercase()
        return h.removePrefix("www.").removePrefix("m.").removePrefix("mobile.")
    }

    /** Host and path, lower case, for matching against known sites: «youtube.com/watch». */
    fun hostPath(url: String): String {
        val rest = url.substringAfter("://", url).substringBefore('#').substringBefore('?').lowercase()
        val h = rest.substringBefore('/').removePrefix("www.").removePrefix("m.")
        val p = rest.substringAfter('/', "")
        return if (p.isEmpty()) h else "$h/$p"
    }

    /**
     * One spelling for one link, to catch a second save of the same thing: no scheme, no www., no fragment,
     * no tracking tags (only the known ones: some sites keep the page itself in «utm_target», #6), no trailing slash; youtu.be and shorts become watch?v=.
     */
    fun norm(url: String): String {
        if (url.isBlank()) return ""
        val noFrag = url.trim().substringBefore('#')
        val host = host(noFrag)
        var path = noFrag.substringAfter("://", noFrag).substringAfter('/', "").substringBefore('?')
        val query = noFrag.substringAfter('?', "")
        var params = query.split('&').filter { it.isNotBlank() }
            .filterNot { val k = it.substringBefore('=').lowercase(); k in TRACKING }
            .sorted()
        var h = host
        if (h == "youtu.be") { params = listOf("v=$path") + params.filterNot { it.startsWith("t=") }; path = "watch"; h = "youtube.com" }
        if (h == "youtube.com" && path.startsWith("shorts/")) { params = listOf("v=" + path.removePrefix("shorts/")); path = "watch" }
        if (h == "youtube.com" && path == "watch") params = params.filter { it.startsWith("v=") || it.startsWith("list=") }
        path = path.trimEnd('/')
        return buildString {
            append(h)
            if (path.isNotEmpty()) append('/').append(path)
            if (params.isNotEmpty()) append('?').append(params.joinToString("&"))
        }
    }

    fun isLink(text: String) = URL.matches(text.trim())
}
