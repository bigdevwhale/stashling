package app.stashling

import app.stashling.bridge.VillageProvider
import app.stashling.data.Hold
import app.stashling.data.Keeper
import app.stashling.data.Lite
import app.stashling.data.World
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VillageTest {
    private val day = 86_400_000L
    private fun lite(id: Long, saved: Long, opened: Long = 0, minutes: Int = 0) =
        Lite(id, "https://e.com/$id", "Find $id", "", "", "e.com", "ARTICLE", "", "", minutes, saved, opened, if (opened > 0) 1 else 0, 0, false, 1)

    @Test fun snapshotSpeaksTheVillageProtocol() {
        val now = 1_800_000_000_000L
        val keepers = listOf(Keeper(1, "worm", kinds = "ARTICLE", pos = 0, created = now - 50 * day), Keeper(2, "owl", kinds = "VIDEO", pos = 1, created = now - 50 * day))
        // the worm: 10 opened finds (grown), the owl: 25 never opened (asleep under the heap)
        val worm = (1L..10L).map { lite(it, now - 20 * day, now - day, minutes = 5) }
        val owl = (11L..35L).map { lite(it, now - 2 * day) }
        val w = World(keepers, (worm + owl).associateBy { it.id }, worm.map { Hold(it.id, 1) } + owl.map { Hold(it.id, 2) }, now = now)
        val o = VillageProvider.snapshot(w)
        assertEquals("stashling", o.getString("app"))
        val pets = o.getJSONArray("pets")
        assertEquals(2, pets.length())
        val p1 = pets.getJSONObject(0); val p2 = pets.getJSONObject(1)
        assertEquals(3, p1.getInt("stage")); assertEquals(1, p1.getInt("frame")); assertEquals(0, p1.getInt("slot"))
        assertEquals(1, p2.getInt("stage")); assertEquals(4, p2.getInt("frame")); assertEquals(1, p2.getInt("slot"))
        assertTrue(o.getJSONArray("species").length() > 20)
        val days = o.getJSONArray("days")
        val total = (0 until days.length()).sumOf { days.getJSONObject(it).getInt("n") }
        assertEquals(35 + 10, total)
        assertEquals(50, (0 until days.length()).sumOf { days.getJSONObject(it).getInt("min") })
        assertEquals(25 + 10, o.getJSONArray("events").length())
    }
}
