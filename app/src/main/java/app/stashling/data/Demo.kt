package app.stashling.data

import app.stashling.domain.Kind
import app.stashling.domain.Lang

private const val DAY = 86_400_000L

/**
 * The demo glade (`-Pdemo`, and the screen renders): eight months of finds in both languages,
 * some opened, some dusty, a few let go, a bundle and one collection of the owner's own.
 */
object Demo {
    private class D(
        val url: String, val ru: String, val en: String, val kind: Kind, val days: Int, val opened: Int = -1,
        val minutes: Int = 0, val runes: String = "", val gone: Int = -1, val noteRu: String = "", val noteEn: String = "",
    )

    private val LIST = listOf(
        D("https://habr.com/ru/articles/812345/", "Как устроен SQLite изнутри: страницы, B-деревья и журнал", "How SQLite works inside: pages, B-trees and the journal", Kind.ARTICLE, 2, minutes = 24, runes = "базы"),
        D("https://www.newyorker.com/magazine/2024/02/12/the-art-of-slowness", "Искусство медленности", "The art of slowness", Kind.ARTICLE, 5, opened = 4, minutes = 31),
        D("https://paulgraham.com/greatwork.html", "Как делать великую работу", "How to do great work", Kind.ARTICLE, 40, opened = 12, minutes = 55, runes = "работа"),
        D("https://aeon.co/essays/why-we-forget", "Почему мы забываем почти всё, что читаем", "Why we forget almost everything we read", Kind.ARTICLE, 75, minutes = 18),
        D("https://knife.media/bread-history/", "Короткая история хлеба", "A short history of bread", Kind.ARTICLE, 130, minutes = 14, runes = "хлеб"),
        D("https://www.theatlantic.com/technology/archive/2024/03/libraries/", "Тихая жизнь библиотек", "The quiet life of libraries", Kind.ARTICLE, 200, minutes = 22),
        D("https://arzamas.academy/materials/1234", "Как читать средневековые рукописи", "How to read medieval manuscripts", Kind.ARTICLE, 18, minutes = 12),
        D("https://www.youtube.com/watch?v=dQw4w9WgXcQ0", "Хлеб на закваске за 24 часа: пошагово", "Sourdough bread in 24 hours, step by step", Kind.VIDEO, 9, runes = "хлеб"),
        D("https://www.youtube.com/watch?v=k1linocut", "Линогравюра для начинающих", "Linocut for beginners", Kind.VIDEO, 33, opened = 30),
        D("https://vimeo.com/123456789", "Короткий фильм о маяках Норвегии", "A short film about Norway's lighthouses", Kind.VIDEO, 61),
        D("https://www.youtube.com/watch?v=lecture42", "Лекция о памяти и сне", "A lecture on memory and sleep", Kind.VIDEO, 150),
        D("https://rutube.ru/video/abc123/", "Как починить старый велосипед", "How to fix an old bicycle", Kind.VIDEO, 3, opened = 1),
        D("https://eda.ru/recepty/vypechka-deserty/tykvennyj-pirog", "Тыквенный пирог с корицей", "Pumpkin pie with cinnamon", Kind.RECIPE, 12, opened = 6, runes = "осень выпечка"),
        D("https://www.bbcgoodfood.com/recipes/shakshuka", "Шакшука на завтрак", "Shakshuka for breakfast", Kind.RECIPE, 26),
        D("https://povarenok.ru/recipes/show/170001/", "Борщ, как у бабушки", "Borscht like grandma's", Kind.RECIPE, 95, opened = 90),
        D("https://www.seriouseats.com/focaccia", "Фокачча без замеса", "No-knead focaccia", Kind.RECIPE, 7, runes = "хлеб выпечка"),
        D("https://www.google.com/maps/place/Vy%C5%A1ehrad", "Вышеград, Прага", "Vyšehrad, Prague", Kind.PLACE, 20, runes = "прага"),
        D("https://yandex.ru/maps/org/kofeynya_zerno/1234567/", "Кофейня «Зерно» у набережной", "Zerno café by the embankment", Kind.PLACE, 4, opened = 2),
        D("https://www.booking.com/hotel/ge/old-tbilisi.html", "Гостевой дом в старом Тбилиси", "A guest house in old Tbilisi", Kind.PLACE, 48, runes = "грузия"),
        D("https://2gis.ru/spb/firm/70000001", "Букинист на Литейном", "A second-hand bookshop on Liteyny", Kind.PLACE, 110),
        D("https://www.ozon.ru/product/chaynik-chugunnyy-123/", "Чугунный чайник", "A cast-iron teapot", Kind.PRODUCT, 6, runes = "подарок"),
        D("https://www.etsy.com/listing/1234/leather-notebook", "Кожаный блокнот ручной работы", "A handmade leather notebook", Kind.PRODUCT, 16, runes = "подарок"),
        D("https://www.wildberries.ru/catalog/1234567/detail.aspx", "Тёплые носки из шерсти альпаки", "Warm alpaca wool socks", Kind.PRODUCT, 52),
        D("https://www.ikea.com/ru/ru/p/lampa-1234/", "Настольная лампа с тканевым абажуром", "A desk lamp with a fabric shade", Kind.PRODUCT, 170),
        D("https://open.spotify.com/album/4abc", "Нильс Фрам – All Melody", "Nils Frahm – All Melody", Kind.MUSIC, 11, opened = 10),
        D("https://music.yandex.ru/album/12345", "Аквариум – «Равноденствие»", "Aquarium – Equinox", Kind.MUSIC, 29),
        D("https://soundcloud.com/rain-sounds/forest", "Дождь в лесу, три часа", "Rain in a forest, three hours", Kind.MUSIC, 140),
        D("https://www.livelib.ru/book/1000123", "Урсула Ле Гуин – «Волшебник Земноморья»", "Ursula K. Le Guin – A Wizard of Earthsea", Kind.BOOK, 22, runes = "фэнтези"),
        D("https://www.goodreads.com/book/show/1234", "Робин Слоун – «Круглосуточный книжный мистера Пенумбры»", "Robin Sloan – Mr. Penumbra's 24-Hour Bookstore", Kind.BOOK, 64, opened = 60),
        D("https://www.litres.ru/book/9876/", "Чистые реки, тёмные леса", "Clear rivers, dark forests", Kind.BOOK, 180),
        D("https://github.com/jsoup/jsoup", "jsoup – Java HTML-парсер", "jsoup – Java HTML parser", Kind.TOOL, 8, opened = 8, runes = "код"),
        D("https://play.google.com/store/apps/details?id=org.example.tide", "Приложение с таблицами приливов", "A tide tables app", Kind.TOOL, 35),
        D("https://stackoverflow.com/questions/1234/room-fts", "Полнотекстовый поиск в Room", "Full-text search in Room", Kind.TOOL, 1, runes = "код базы"),
        D("https://www.pinterest.com/pin/1234/", "Домики на деревьях: идеи", "Treehouse ideas", Kind.IMAGE, 14),
        D("https://www.behance.net/gallery/1234/botanical", "Ботанические гравюры", "Botanical engravings", Kind.IMAGE, 70, opened = 65),
        D("", "Читать медленно – это тоже чтение.", "Reading slowly is reading too.", Kind.NOTE, 0),
        D("", "Позвать Аню на выставку в субботу", "Ask Anna to the exhibition on Saturday", Kind.NOTE, 10, opened = 9),
        D("", "«Всё, что вам нужно, уже у вас под ногами»", "“All you need is already under your feet”", Kind.NOTE, 55),
        D("https://meduza.io/feature/2024/05/01/sleep", "Почему мы спим меньше, чем сто лет назад", "Why we sleep less than a hundred years ago", Kind.ARTICLE, 160, gone = 20, minutes = 9),
        D("https://www.youtube.com/watch?v=oldtalk", "Старый доклад про микросервисы", "An old talk on microservices", Kind.VIDEO, 210, gone = 3),
    )

    private val RUNES_EN = mapOf("базы" to "databases", "работа" to "work", "хлеб" to "bread", "осень" to "autumn", "выпечка" to "baking",
        "прага" to "prague", "грузия" to "georgia", "подарок" to "gift", "фэнтези" to "fantasy", "код" to "code")

    private val TEXT_RU = """
## Почему мы забываем

Мы читаем больше, чем когда-либо, и помним меньше. Это не беда памяти, а свойство: мозг бережёт силы и оставляет только то, к чему мы возвращаемся.

Кривая забывания, которую описал Эббингауз, крута: через сутки остаётся меньше половины прочитанного, через неделю – совсем немного.

## Что помогает

Возвращаться. Перечитывать отмеченное, пересказывать своими словами, связывать новое с тем, что уже знаешь.

Отмечать немногое. Если подчеркнуть всё, не подчеркнуто ничего.

И не стыдиться отпускать. Не всё, что мы сохраняем, нужно прочитать: часть сохранённого – просто способ сказать себе «это интересно».
""".trim()

    private val TEXT_EN = """
## Why we forget

We read more than ever and remember less. It isn't a failure of memory but a feature: the brain saves its strength and keeps only what we come back to.

The forgetting curve Ebbinghaus described is steep: after a day less than half of what we read is left, after a week very little.

## What helps

Coming back. Rereading what you marked, retelling it in your own words, tying the new to what you already know.

Marking little. If you underline everything, nothing is underlined.

And not being ashamed to let go. Not everything we save needs reading: some of it is just a way of telling ourselves “this is interesting”.
""".trim()

    suspend fun seedIfEmpty(store: Store) {
        store.ensureKeepers()
        if (store.dao.allFinds().isNotEmpty()) return
        val now = System.currentTimeMillis()
        val ru = Lang.ru
        // the owner's own collection, kept by the squirrel
        val gifts = store.addKeeper("squirrel", if (ru) "Подарки маме" else "Gifts for mum")
        for ((i, d) in LIST.withIndex()) {
            val t = now - d.days * DAY - (i * 37L % 600) * 60_000L - 3_600_000L
            val title = if (ru) d.ru else d.en
            val runes = if (ru) d.runes else d.runes.split(' ').filter { it.isNotEmpty() }.joinToString(" ") { RUNES_EN[it] ?: it }
            val s = if (d.kind == Kind.NOTE) store.saveNote(title, t) else store.saveLink(d.url, title, now = t, kind = d.kind, runes = runes, fetched = 1)
            var f = s.find.copy(
                opened = if (d.opened >= 0) now - d.opened * DAY else 0, opens = if (d.opened >= 0) 1 else 0,
                minutes = if (d.minutes > 0) d.minutes else s.find.minutes,
                gone = if (d.gone >= 0) now - d.gone * DAY else 0,
                text = if (d.days == 75) (if (ru) TEXT_RU else TEXT_EN) else s.find.text,
                summary = if (d.kind == Kind.ARTICLE) (if (ru) "Длинный текст о том, что стоит прочитать не спеша." else "A long piece worth reading slowly.") else "",
            )
            if (d.days == 75) f = f.copy(sparkles = "4")
            store.dao.update(f)
            store.index(f)
            if (d.runes.contains("подарок")) store.move(f.id, null, gifts)
        }
        // a treasure and a bundle
        store.dao.allFinds().firstOrNull { it.url.contains("greatwork") }?.let { store.treasure(it.id, true) }
        store.dao.allFinds().firstOrNull { it.url.contains("tbilisi") }?.let { store.treasure(it.id, true) }
        val trip = store.newBundle(if (ru) "Выходные в Праге" else "A weekend in Prague")
        store.dao.allFinds().filter { it.url.contains("Vy%C5%A1ehrad") || it.url.contains("zerno") || it.url.contains("vimeo") }.forEach { store.bundle(trip, it.id, true) }
        store.prefs.greeted = setOf("otter")
        store.prefs.nightOpens = 3
    }
}
