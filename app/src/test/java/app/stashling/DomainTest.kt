package app.stashling

import app.stashling.data.Port
import app.stashling.domain.Kind
import app.stashling.domain.Kinds
import app.stashling.domain.Links
import app.stashling.domain.Page
import app.stashling.domain.Query
import app.stashling.domain.Stem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DomainTest {
    @Test fun stemsMeetAcrossForms() {
        assertEquals(Stem.stem("котов"), Stem.stem("кот"))
        assertEquals(Stem.stem("рецепты"), Stem.stem("рецепт"))
        assertTrue(Stem.stem("тыквенный").startsWith(Stem.stem("тыквой")))
        assertEquals(Stem.stem("cooking"), Stem.stem("cook"))
    }

    @Test fun linksOneSpelling() {
        assertEquals(Links.norm("https://youtu.be/abc?si=xyz"), Links.norm("https://www.youtube.com/watch?v=abc&feature=share"))
        assertEquals(Links.norm("https://habr.com/ru/articles/1/?utm_source=tg#comments"), Links.norm("http://m.habr.com/ru/articles/1"))
        // #6: Magnit keeps the recipe itself in utm_target, two recipes are two links
        val a = "https://sitelinker.prod.ya.magnit.ru/?utm_target=online-journal/recipes/detail/790"
        val b = "https://sitelinker.prod.ya.magnit.ru/?utm_target=online-journal/recipes/detail/7851"
        assertNotEquals(Links.norm(a), Links.norm(b))
        assertEquals(Links.norm(a), Links.norm("$a&utm_medium=share&utm_campaign=x"))
        assertEquals("habr.com", Links.host("https://www.habr.com/ru/"))
        assertEquals(listOf("https://example.com/a(b)"), Links.all("see https://example.com/a(b)."))
    }

    @Test fun kindsByAddressAndPage() {
        assertEquals(Kind.VIDEO, Kinds.guess(Page("https://www.youtube.com/watch?v=1")).kind)
        assertEquals(Kind.PRODUCT, Kinds.guess(Page("https://www.ozon.ru/product/x")).kind)
        assertEquals(Kind.RECIPE, Kinds.guess(Page("https://example.com/x", ldTypes = setOf("Recipe"))).kind)
        val g = Kinds.guess(Page("https://www.youtube.com/watch?v=2", title = "Рецепт хлеба на закваске"))
        assertEquals(Kind.VIDEO, g.kind); assertTrue(Kind.RECIPE in g.also)
        assertEquals(Kind.ARTICLE, Kinds.guess(Page("https://habr.com/ru/articles/1/")).kind)
    }

    @Test fun queryUnderstandsKindsTimesSites() {
        val now = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 1, 12, 0) }.timeInMillis
        val a = Query.parse("видео про хлеб летом", now = now)
        assertEquals(setOf(Kind.VIDEO), a.kinds)
        assertEquals(listOf(Stem.stem("хлеб")), a.terms)
        val c = Calendar.getInstance().apply { timeInMillis = a.from }
        assertEquals(Calendar.JUNE, c.get(Calendar.MONTH)); assertEquals(2026, c.get(Calendar.YEAR))
        val b = Query.parse("что-то с хабра в прошлом месяце", now = now)
        assertEquals("habr", b.site)
        assertEquals(Calendar.NOVEMBER, Calendar.getInstance().apply { timeInMillis = b.from }.get(Calendar.MONTH))
        assertTrue(b.terms.isEmpty())
    }

    @Test fun importsCsvAndTelegram() {
        val csv = "title,url,time_added,tags,status\n\"Bread, a history\",https://a.com/x,1700000000,food|history,unread\n"
        val r = Port.csv(csv)
        assertEquals(1, r.size); assertEquals("Bread, a history", r[0].title); assertEquals(listOf("food", "history"), r[0].tags)
        assertEquals(1_700_000_000_000L, r[0].added)
        val html = """<DL><p><DT><H3>Рецепты</H3><DL><p><DT><A HREF="https://b.com" ADD_DATE="1700000000">B</A></DL></DL>"""
        val h = Port.html(html)
        assertEquals("Рецепты", h[0].folder)
    }
}
