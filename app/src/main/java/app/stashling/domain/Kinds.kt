package app.stashling.domain

/**
 * What a find is. Each kind has its keeper and its treasure: an article is a scroll, a video a seeing crystal,
 * a recipe a jar, a place a sealed map, a thing to buy a jewel, music a bell, a book a little tome,
 * a tool a key and a wrench, a picture a shard of stained glass, a note a rune stone.
 */
enum class Kind(val item: Int, val ru: String, val en: String, val oneRu: String, val oneEn: String) {
    ARTICLE(0, "Статьи", "Articles", "статья", "article"),
    VIDEO(1, "Видео", "Videos", "видео", "video"),
    RECIPE(2, "Рецепты", "Recipes", "рецепт", "recipe"),
    PLACE(3, "Места", "Places", "место", "place"),
    PRODUCT(4, "Хотелки", "Wishlist", "хотелка", "wish"),
    MUSIC(5, "Музыка", "Music", "музыка", "music"),
    BOOK(6, "Книги", "Books", "книга", "book"),
    TOOL(7, "Инструменты", "Tools", "инструмент", "tool"),
    IMAGE(8, "Картинки", "Pictures", "картинка", "picture"),
    NOTE(9, "Заметки", "Notes", "заметка", "note");

    val title get() = tr(ru, en)
    val one get() = tr(oneRu, oneEn)

    companion object {
        fun of(s: String) = entries.firstOrNull { it.name == s } ?: ARTICLE
        /** The treasures that aren't kinds: the dragon's gold coin and a dead link's fossil. */
        const val COIN = 10
        const val FOSSIL = 11
    }
}

/** What the page told us, enough to guess its kind. */
class Page(
    val url: String,
    val ogType: String = "",
    val ldTypes: Set<String> = emptySet(),
    val title: String = "",
)

/** A guess: the main kind and the kinds that may also claim it (a video recipe goes to the owl and the hedgehog). */
data class Guess(val kind: Kind, val also: Set<Kind> = emptySet())

object Kinds {
    private val VIDEO = listOf("youtube.com", "youtu.be", "vimeo.com", "rutube.ru", "vkvideo.ru", "twitch.tv", "tiktok.com", "coub.com", "ted.com", "dailymotion.com", "nebula.tv", "kinopoisk.ru", "ivi.ru", "okko.tv", "netflix.com")
    private val MUSIC = listOf("open.spotify.com", "spotify.com", "music.yandex.", "soundcloud.com", "bandcamp.com", "music.apple.com", "podcasts.apple.com", "deezer.com", "last.fm", "zvuk.com", "mixcloud.com", "castbox.fm", "music.youtube.com", "tidal.com", "pocketcasts.com")
    private val PLACE = listOf("maps.google.", "maps.app.goo.gl", "goo.gl/maps", "google.com/maps", "yandex.ru/maps", "yandex.com/maps", "2gis.", "openstreetmap.org", "booking.com", "airbnb.", "tripadvisor.", "ostrovok.ru", "foursquare.com", "sutochno.ru", "maps.apple.com", "yandex.ru/travel", "travel.yandex.")
    private val PRODUCT = listOf("ozon.ru", "wildberries.", "market.yandex.", "aliexpress.", "amazon.", "ebay.", "etsy.com", "avito.ru", "lamoda.ru", "ikea.com", "dns-shop.ru", "mvideo.ru", "megamarket.ru", "goldapple.ru", "letu.ru", "citilink.ru", "zara.com", "uniqlo.com", "kaspi.kz", "temu.com", "shein.com")
    private val BOOK = listOf("goodreads.com", "livelib.ru", "litres.ru", "bookmate.", "openlibrary.org", "gutenberg.org", "books.google.", "storytel.com", "labirint.ru", "chitai-gorod.ru", "fantlab.ru", "bookbub.com")
    private val RECIPE = listOf("eda.ru", "povarenok.ru", "allrecipes.com", "food.ru", "russianfood.com", "bbcgoodfood.com", "seriouseats.com", "gastronom.ru", "povar.ru", "say7.info", "1000.menu", "tasty.co", "epicurious.com", "bonappetit.com", "cookpad.com", "nytimes.com/recipes", "cooking.nytimes.com", "delish.com")
    private val TOOL = listOf("github.com", "gitlab.com", "stackoverflow.com", "stackexchange.com", "npmjs.com", "pypi.org", "play.google.com", "apps.apple.com", "chromewebstore.google.com", "addons.mozilla.org", "producthunt.com", "huggingface.co", "f-droid.org", "alternativeto.net", "crates.io", "developer.android.com", "developer.mozilla.org", "codepen.io", "figma.com/community")
    private val IMAGE = listOf("pinterest.", "pin.it", "behance.net", "dribbble.com", "unsplash.com", "artstation.com", "deviantart.com", "flickr.com", "imgur.com", "500px.com", "pexels.com")
    private val IMAGE_EXT = listOf(".jpg", ".jpeg", ".png", ".gif", ".webp", ".avif")
    private val RECIPE_WORDS = listOf("рецепт", "recipe", "как приготовить", "how to cook", "how to make")

    private fun has(list: List<String>, hostPath: String) = list.any { hostPath.contains(it) }

    fun guess(p: Page): Guess {
        val hp = Links.hostPath(p.url)
        val path = hp.substringAfter('/', "")
        val title = p.title.lowercase()
        val recipeish = "Recipe" in p.ldTypes || RECIPE_WORDS.any { title.contains(it) }
        val kind = when {
            "Recipe" in p.ldTypes || has(RECIPE, hp) -> Kind.RECIPE
            has(MUSIC, hp) -> Kind.MUSIC
            has(VIDEO, hp) || (hp.startsWith("vk.com") && (path.startsWith("video") || path.startsWith("clip"))) ||
                (hp.startsWith("dzen.ru") && (path.startsWith("video") || path.startsWith("shorts"))) || p.ogType.startsWith("video") -> Kind.VIDEO
            has(PLACE, hp) || "Place" in p.ldTypes || "Restaurant" in p.ldTypes || "Hotel" in p.ldTypes || "LodgingBusiness" in p.ldTypes -> Kind.PLACE
            has(BOOK, hp) || p.ogType == "book" || "Book" in p.ldTypes -> Kind.BOOK
            has(PRODUCT, hp) || p.ogType.contains("product") || "Product" in p.ldTypes -> Kind.PRODUCT
            has(TOOL, hp) || hp.startsWith("docs.") || "SoftwareApplication" in p.ldTypes || "MobileApplication" in p.ldTypes -> Kind.TOOL
            has(IMAGE, hp) || IMAGE_EXT.any { p.url.lowercase().substringBefore('?').endsWith(it) } -> Kind.IMAGE
            else -> Kind.ARTICLE
        }
        val also = buildSet { if (recipeish && kind != Kind.RECIPE) add(Kind.RECIPE) }
        return Guess(kind, also)
    }

    /** Search words that mean a kind: «видео», «рецепты», «videos». */
    val words: Map<String, Kind> = buildMap {
        fun put(k: Kind, vararg w: String) = w.forEach { put(it, k) }
        put(Kind.ARTICLE, "стат", "текст", "лонгрид", "article", "post", "longread", "blog")
        put(Kind.VIDEO, "видео", "ролик", "фильм", "кино", "video", "film", "movie", "clip")
        put(Kind.RECIPE, "рецепт", "блюд", "еда", "готов", "recipe", "dish", "cook")
        put(Kind.PLACE, "мест", "карт", "кафе", "ресторан", "отел", "поездк", "place", "map", "cafe", "restaurant", "hotel", "trip")
        put(Kind.PRODUCT, "товар", "покупк", "купит", "хотелк", "подарок", "подарк", "product", "buy", "wish", "gift", "shop")
        put(Kind.MUSIC, "музык", "песн", "песен", "альбом", "подкаст", "трек", "music", "song", "album", "podcast", "track")
        put(Kind.BOOK, "книг", "книжк", "book", "novel")
        put(Kind.TOOL, "инструмент", "сервис", "программ", "приложени", "библиотек", "код", "tool", "service", "app", "library", "code", "repo")
        put(Kind.IMAGE, "картинк", "фото", "изображени", "рисун", "скриншот", "скрин", "picture", "photo", "image", "screenshot", "art")
        put(Kind.NOTE, "заметк", "цитат", "мысл", "note", "quote", "thought")
    }
}
