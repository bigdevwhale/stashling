package app.stashling.ui.kit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.stashling.BuildConfig
import app.stashling.data.Prefs
import app.stashling.domain.tr

/** One word of the glade explained: «Руны – это метки…». */
class Term(val ic: Ic?, val item: Int?, val ru: String, val en: String, val textRu: String, val textEn: String) {
    val name get() = tr(ru, en)
    val text get() = tr(textRu, textEn)
}

/** A page's help: a short line for the first visit and the words used on it. */
class Page(val key: String, val titleRu: String, val titleEn: String, val shortRu: String, val shortEn: String, val terms: List<Term>) {
    val title get() = tr(titleRu, titleEn)
    val short get() = tr(shortRu, shortEn)
}

/** What every page means, in plain words, for the «?» button and the first-visit notes. */
object Help {
    var open by mutableStateOf<Page?>(null)

    /** The one-line first-visit tips (page key → ru, en). Pages without one show none. */
    val tips = mapOf(
        "glade" to ("Нажмите на существо – там его находки" to "Tap a creature to see its finds"),
        "lair" to ("Удерживайте находку, чтобы отдать её другому" to "Hold a find to give it to another"),
        "guests" to ("Гости хранят ваши собственные категории" to "Guests keep categories of your own"),
        "ravine" to ("Отсюда находку можно вернуть" to "A find can come back from here"),
    )

    private val KEEPER = Term(Ic.PAW, null, "Хранители", "Keepers",
        "Каждое существо хранит свою категорию: книжный червь – статьи, филин – видео, ёж – рецепты, лис – места, сорока – хотелки, сверчок – музыку, мышь – книги, крот – инструменты, мотылёк – картинки, паучок – заметки. Что сохранили, само попадает к нужному.",
        "Each creature keeps its own category: the bookworm articles, the owl videos, the hedgehog recipes, the fox places, the magpie wishes, the cricket music, the mouse books, the mole tools, the moth pictures, the spider notes. What you save goes to the right one by itself.")
    private val SAVE = Term(Ic.PLUS, null, "Как сохранить", "How to save",
        "В любом приложении нажмите «Поделиться» и выберите «Отдать кладовичкам». Или «+» внизу поляны: вставьте ссылку или напишите мысль. Ещё можно выделить текст и выбрать «Отдать кладовичкам» в меню.",
        "In any app tap Share and pick “Give to the stashlings”. Or the + at the bottom of the glade: paste a link or write a thought. You can also select text and pick “Give to the stashlings” in its menu.")
    private val DUST = Term(null, 0, "Пыль и иней", "Dust and frost",
        "Находка, которую ни разу не открывали, со временем тускнеет: через неделю пылится, через месяц сереет, через четыре месяца покрывается инеем. Открытая – блестит. Так видно, что давно ждёт внимания.",
        "A find you never opened slowly fades: dusty after a week, grey after a month, frosted after four months. An opened one shines. So you can see what has waited long.")
    private val GROW = Term(null, null, "Как растут существа", "How creatures grow",
        "Существо растёт не от того, сколько сохранили, а от того, сколько открыли: после 8 открытых находок малыш взрослеет, после 40 становится старейшиной. Если неоткрытых 20 и больше, оно засыпает под кучей.",
        "A creature grows from what you open, not from what you save: after 8 opened finds the young one grows up, after 40 it becomes an elder. With 20 or more unopened finds it falls asleep under the heap.")
    private val RUNES = Term(Ic.RUNE, null, "Руны", "Runes",
        "Руны – это метки (теги). Напишите одно-два слова через пробел: «хлеб», «отпуск», «работа». Находка с руной найдётся по ней в поиске, сколько бы их ни было, и у какого бы существа она ни лежала.",
        "Runes are tags. Write a word or two separated by spaces: “bread”, “holiday”, “work”. A find with a rune is found by it in the search, whichever creature keeps it.")
    private val TREASURE = Term(Ic.GEM, 10, "Сокровище", "Treasure",
        "Самое ценное. Нажмите «Сокровище» – и дракончик Злат положит находку на своё золото, в отдельную категорию «Сокровища». Находка остаётся и у своего хранителя. Нажмите ещё раз, чтобы убрать.",
        "The most precious. Tap Treasure and Goldie the dragon lays the find on his gold, in the separate “Treasures” category. It stays with its keeper too. Tap again to take it back.")
    private val BUNDLE = Term(Ic.BUNDLE, null, "Узелок", "Bundle",
        "Узелок – это подборка, чтобы поделиться. Например «Для мамы» или «Отпуск в Грузии»: положите туда несколько находок из разных категорий и отправьте все ссылки одним сообщением. Узелки лежат в «Ещё».",
        "A bundle is a pick to share. Say “For mum” or “Holiday in Georgia”: put a few finds from different categories in it and send all the links in one message. Bundles live in More.")
    private val MOVE = Term(Ic.MOVE, null, "Переложить", "Move",
        "Если находка попала не к тому существу, отдайте её другому. «Ещё и к…» оставит её у обоих. Если дважды переложить находки с одного сайта, существа запомнят сайт и дальше будут класть сами.",
        "If a find went to the wrong creature, give it to another. “Also to…” keeps it with both. Move finds from one site twice and the creatures will learn that site.")
    private val NOTE = Term(Ic.PEN, null, "Заметка", "Note",
        "Ваши слова о находке: зачем сохранили, что в ней важного. По заметке тоже ищется.",
        "Your own words about the find: why you saved it, what matters in it. The search reads notes too.")
    private val LETGO = Term(Ic.DROP, null, "Отпустить", "Let go",
        "Не нужно читать всё, что сохранили. «Отпустить» уносит находку в овраг (это архив): с поляны она исчезает, но её можно вернуть. Насовсем забыть можно только из оврага.",
        "You don't have to read everything you saved. Let go takes a find to the ravine (the archive): it leaves the glade but can come back. Forget for good only from the ravine.")
    private val READ = Term(Ic.BOOK, null, "Читать", "Read",
        "Текст страницы сохраняется вместе со ссылкой, поэтому его можно прочитать здесь, даже если сайт закроется. «Открыть» ведёт на сам сайт.",
        "The page's text is saved with the link, so you can read it here even if the site goes away. Open goes to the site itself.")
    private val MORNING = Term(null, null, "Утренний гость", "The morning visitor",
        "Раз в день кто-нибудь из существ приносит давно забытую находку: откройте, переложите или отпустите.",
        "Once a day one of the creatures brings back a long-forgotten find: open it, move it or let it go.")
    private val GUESTS = Term(Ic.PAW, null, "Гости", "Guests",
        "Редкие существа, которые хранят ваши собственные категории («Подарки маме», «Ремонт»). Четверо живут на поляне сразу, остальные приходят за дела – посмотрите в лапке наверху.",
        "Rare creatures who keep your own categories (“Gifts for mum”, “Renovation”). Four live on the glade from the start, the others come for deeds – see the paw at the top.")
    private val FAIR = Term(Ic.TENT, null, "Ярмарка", "The fair",
        "Итоги недели: сколько принесли, открыли и отпустили, кто больше всех хлопотал и что было главным чтением.",
        "The week in short: how many finds came, were opened and let go, who was busiest and what was the read of the week.")
    private val SPARKLE = Term(Ic.SPARK, null, "Блёстки", "Sparkles",
        "Коснитесь абзаца – он подсветится золотом, как выделение маркером. Коснитесь ещё раз, чтобы снять.",
        "Tap a paragraph and it lights up in gold, like a highlighter. Tap again to clear it.")
    private val ASK = Term(Ic.SEARCH, null, "Спросить всех", "Ask everyone",
        "Пишите, как помните: «видео про хлеб летом», «что-то с хабра в прошлом месяце». Слова о типе (видео, рецепт, книга), времени (вчера, летом, в марте) и сайте становятся фильтрами, а остальные ищутся по названию, тексту, заметкам и рунам. Морфология учитывается: «котов» найдёт «кот».",
        "Write the way you remember: “bread video last summer”, “something from github last month”. Words for the kind (video, recipe, book), the time (yesterday, summer, in March) and the site become filters; the rest is looked up in titles, texts, notes and runes.")
    private val RAVINE = Term(Ic.ARCHIVE, null, "Овраг", "The ravine",
        "Архив отпущенного. Отсюда находку можно вернуть на поляну или забыть насовсем.",
        "The archive of what you let go. From here a find can go back to the glade or be forgotten for good.")
    private val STONE = Term(null, 11, "Окаменелость", "A fossil",
        "Раз в неделю существа проверяют старые ссылки. Если сайт ответил, что страницы больше нет, находка каменеет, но сохранённый текст остаётся.",
        "Once a week the creatures check old links. If a site says the page is gone, the find turns to stone, but its saved text stays.")
    private val OWN = Term(Ic.PEN, null, "Своя категория", "Your own category",
        "Назовите её и выберите хранителя из гостей. «Что забирает сам» – какие типы находок будут попадать сюда автоматически; можно не выбирать ничего и перекладывать вручную.",
        "Name it and pick a keeper among the guests. “What it takes on its own” – which kinds of finds come here automatically; you can pick none and move finds by hand.")
    private val PORT = Term(Ic.IMPORT, null, "Принести и унести", "Bring and take",
        "Можно забрать закладки из браузера, Pocket, Raindrop или Telegram и сохранить всё в файл: закладками для браузера, списком в Markdown или полной копией для другого телефона.",
        "Bring bookmarks from a browser, Pocket, Raindrop or Telegram, and save everything to a file: browser bookmarks, a Markdown list or a full copy for another phone.")

    val glade = Page("glade", "Поляна", "The glade",
        "Это ваша поляна. Каждое существо хранит свою категорию: статьи, видео, рецепты… Число у имени – сколько у него находок, рыжим – сколько из них ещё не открыто. Нажмите на существо, чтобы увидеть его находки, а «+» или «Поделиться» в любом приложении – чтобы принести новую.",
        "This is your glade. Each creature keeps its own category: articles, videos, recipes… The number by its name is how many finds it keeps, in rust how many of them are still unopened. Tap a creature to see its finds; tap + or Share in any app to bring a new one.",
        listOf(KEEPER, SAVE, MORNING, GROW, GUESTS, FAIR, ASK))
    val lair = Page("lair", "Логово", "The burrow",
        "Здесь лежат находки одного существа. «Ждут» – ещё не открытые, самые давние сверху. Нажмите на находку, чтобы открыть её; долгое нажатие – переложить другому.",
        "Here are one creature's finds. “Waiting” are the unopened ones, oldest first. Tap a find to open it; long-press to give it to another.",
        listOf(DUST, GROW, MOVE, STONE))
    val find = Page("find", "Находка", "A find",
        "Это карточка находки. «Открыть» ведёт на сайт, «Читать» – сохранённый текст. Ниже – что ещё можно с ней сделать: значок «?» объяснит каждое действие.",
        "This is a find's card. Open goes to the site, Read shows the saved text. Below is what else you can do with it; the ? explains each action.",
        listOf(READ, MOVE, RUNES, NOTE, TREASURE, BUNDLE, LETGO))
    val reader = Page("reader", "Чтение", "Reading",
        "Сохранённый текст страницы. Коснитесь абзаца, чтобы отметить его блёсткой.",
        "The page's saved text. Tap a paragraph to mark it with a sparkle.",
        listOf(SPARKLE, READ))
    val search = Page("search", "Поиск", "Search",
        "Напишите, что помните, своими словами – существа, у которых что-то нашлось, поднимут лапы. Нажмите на существо, чтобы оставить только его находки.",
        "Write what you remember in your own words – creatures who found something raise their paws. Tap one to see only its finds.",
        listOf(ASK, RUNES))
    val fair = Page("fair", "Ярмарка", "The fair",
        "Итоги недели. Стрелками можно листать прошлые недели.",
        "The week in short. Use the arrows for earlier weeks.",
        listOf(FAIR))
    val guests = Page("guests", "Гости", "Guests",
        "Гости хранят ваши собственные категории – четверо живут на поляне сразу, остальные приходят за дела. Нажмите на пришедшего гостя, чтобы завести с ним категорию, например «Подарки маме».",
        "Guests keep your own categories. Tap a guest who came to start a category with them, like “Gifts for mum”.",
        listOf(GUESTS, OWN))
    val keeper = Page("keeper", "Категория", "Category",
        "Здесь задаются название категории и то, какие находки хранитель забирает сам.",
        "Set the category's name and which finds its keeper takes on its own.",
        listOf(OWN, MOVE))
    val ravine = Page("ravine", "Овраг", "The ravine",
        "Здесь лежит то, что вы отпустили. Нажмите на находку, чтобы вернуть её или забыть насовсем.",
        "Here lies what you let go. Tap a find to bring it back or forget it for good.",
        listOf(RAVINE, LETGO))
    val bundles = Page("bundles", "Узелки", "Bundles",
        "Узелок – подборка ссылок, чтобы отправить кому-то разом. Создайте узелок здесь, а находки кладите в него из их карточек кнопкой «В узелок».",
        "A bundle is a pick of links to send someone at once. Create one here and put finds in it from their cards with “To a bundle”.",
        listOf(BUNDLE))
    val more = Page("more", "Ещё", "More",
        "Узелки, овраг, перенос закладок из других мест, язык и связь с автором.",
        "Bundles, the ravine, moving bookmarks in and out, language and contact.",
        listOf(BUNDLE, RAVINE, PORT))
}

/** The «?» on every page. */
@Composable
fun HelpButton(page: Page, modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 44.dp) {
    Round(Ic.HELP, modifier, size) { Help.open = page }
}

/** A first-visit note on a page: a line about what's here, «Подробнее» and a cross. Shown once. */
@Composable
fun FirstNote(page: Page, prefs: Prefs, modifier: Modifier = Modifier, onClose: () -> Unit = {}) {
    var shown by androidx.compose.runtime.remember(page.key) { mutableStateOf(BuildConfig.SHOTS.not() && page.key !in prefs.hints) }
    val tip = Help.tips[page.key]
    if (!shown || tip == null) return
    Row(
        modifier.fillMaxWidth().label(12.dp, C.goldLight).clickable { Help.open = page }.padding(start = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Ic.HELP, C.ink2, 16.dp)
        Spacer(Modifier.width(8.dp))
        Text(tr(tip.first, tip.second), style = T.small.copy(color = C.ink), modifier = Modifier.weight(1f), maxLines = 1)
        androidx.compose.foundation.layout.Box(
            Modifier.size(40.dp).clip(CircleShape).clickable { prefs.hinted(page.key); shown = false; onClose() },
            contentAlignment = Alignment.Center,
        ) { Icon(Ic.CLOSE, C.ink2, 16.dp) }
    }
}

/** The help sheet: the page's words with their treasures and icons. */
@Composable
fun BoxScope.HelpSheet() {
    val p = Help.open
    Sheet(p != null, onClose = { Help.open = null }) {
        if (p == null) return@Sheet
        Text(p.title, style = T.title)
        Text(p.short, style = T.small, modifier = Modifier.padding(top = 4.dp, bottom = 6.dp))
        Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
            for (t in p.terms) {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
                    androidx.compose.foundation.layout.Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        when {
                            t.item != null -> Treasure(t.item, 38.dp)
                            t.ic != null -> Icon(t.ic, C.ink, 24.dp)
                            else -> Glint(size = 18.dp)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.name, style = T.h3)
                        Text(t.text, style = T.ui.copy(color = C.ink2))
                    }
                }
            }
        }
        Spacer(Modifier.padding(top = 8.dp))
        Btn(tr("Понятно", "Got it"), Modifier.fillMaxWidth()) { Help.open = null }
    }
}
