package app.stashling.ui.fair

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.stashling.data.Store
import app.stashling.data.Week
import app.stashling.data.World
import app.stashling.data.species
import app.stashling.data.title
import app.stashling.domain.MONTHS_EN
import app.stashling.domain.finds
import app.stashling.domain.tr
import app.stashling.ui.Ui
import app.stashling.ui.kit.C
import app.stashling.ui.kit.Creature
import app.stashling.ui.kit.FindRow
import app.stashling.ui.kit.Help
import app.stashling.ui.kit.HelpButton
import app.stashling.ui.kit.Hint
import app.stashling.ui.kit.Ic
import app.stashling.ui.kit.Pic
import app.stashling.ui.kit.Pose
import app.stashling.ui.kit.Round
import app.stashling.ui.kit.Section
import app.stashling.ui.kit.T
import app.stashling.ui.kit.TopBar
import app.stashling.ui.kit.label
import app.stashling.ui.kit.page
import java.util.Calendar

private val MONTHS_OF = listOf("января", "февраля", "марта", "апреля", "мая", "июня", "июля", "августа", "сентября", "октября", "ноября", "декабря")

/** The Sunday fair: what was brought, opened and let go this week, laid out on three stalls. */
@Composable
fun FairScreen(store: Store, w: World) {
    var back by remember { mutableIntStateOf(0) }
    val (from, to) = weekOf(w.now, back)
    val wk = remember(w.finds, back) { Week(w, from, to) }
    Box(Modifier.fillMaxSize()) {
        Pic("bg_fair", Modifier.fillMaxSize(), ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x44000000), Color.Transparent, Color(0x33000000)))))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 14.dp)) {
            TopBar(tr("Ярмарка", "The fair"), span(from, to), onDark = true, right = {
                HelpButton(Help.fair, size = 40.dp)
            }) { Ui.back() }
            Spacer(Modifier.height(90.dp))
            var stall by remember(back) { mutableIntStateOf(-1) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stall(wk.brought.size, tr("принесли", "brought"), stall == 0, Modifier.weight(1f)) { stall = if (stall == 0) -1 else 0 }
                Stall(wk.polished.size, tr("открыли", "opened"), stall == 1, Modifier.weight(1f)) { stall = if (stall == 1) -1 else 1 }
                Stall(wk.letGo.size, tr("отпустили", "let go"), stall == 2, Modifier.weight(1f)) { stall = if (stall == 2) -1 else 2 }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                app.stashling.ui.kit.Link(tr("‹ прошлая неделя", "‹ previous week"), Modifier.label(10.dp), color = C.ink) { back++ }
                Spacer(Modifier.weight(1f))
                if (back > 0) app.stashling.ui.kit.Link(tr("следующая ›", "next ›"), Modifier.label(10.dp), color = C.ink) { back-- }
            }
            Spacer(Modifier.weight(0.15f))
            Column(Modifier.fillMaxWidth().page().padding(horizontal = 12.dp, vertical = 8.dp)) {
                val list = when (stall) { 0 -> wk.brought; 1 -> wk.polished; 2 -> wk.letGo; else -> null }
                when {
                    list != null -> {
                        // a stall opened: its finds, and nothing else
                        if (list.isEmpty()) Hint(tr("Пусто.", "Empty."), Modifier.fillMaxWidth().padding(16.dp))
                        else LazyColumn(Modifier.heightIn(max = 420.dp)) {
                            items(list.sortedByDescending { it.saved }, key = { it.id }) { f -> FindRow(f, w.now) { Ui.find = f.id } }
                        }
                    }
                    wk.brought.isEmpty() && wk.polished.isEmpty() ->
                        Hint(tr("Тихая неделя: прилавки пустые.", "A quiet week: the stalls are empty."), Modifier.fillMaxWidth().padding(24.dp))
                    else -> {
                        // the week's hero and its read, one each
                        wk.busiest?.let { k ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Creature(k.species().id, Pose.GLAD, 84.dp, breathe = false)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(tr("Больше всех хлопотал{}", "The busiest this week").replace("{}", if (k.species().fem) "а" else ""), style = T.small)
                                    Text("${k.species().nick} · ${k.title()}", style = T.h3)
                                }
                            }
                        }
                        wk.best?.let { b ->
                            Section(tr("Главное чтение недели", "The read of the week"))
                            FindRow(b, w.now) { Ui.find = b.id }
                        }
                        Text(tr("Нажмите на прилавок, чтобы увидеть его находки.", "Tap a stall to see its finds."), style = T.tiny, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun Stall(n: Int, word: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.label(10.dp, if (on) C.goldLight else C.paper).clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("$n", style = T.big, textAlign = TextAlign.Center)
        Text(word, style = T.small, textAlign = TextAlign.Center)
    }
}

/** Monday to Monday, [back] weeks ago. */
fun weekOf(now: Long, back: Int): Pair<Long, Long> {
    val c = Calendar.getInstance().apply {
        timeInMillis = now; firstDayOfWeek = Calendar.MONDAY
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        if (timeInMillis > now) add(Calendar.DAY_OF_YEAR, -7)
        add(Calendar.DAY_OF_YEAR, -7 * back)
    }
    val from = c.timeInMillis
    c.add(Calendar.DAY_OF_YEAR, 7)
    return from to c.timeInMillis
}

private fun span(from: Long, to: Long): String {
    val a = Calendar.getInstance().apply { timeInMillis = from }
    val b = Calendar.getInstance().apply { timeInMillis = to - 1 }
    val d1 = a.get(Calendar.DAY_OF_MONTH); val d2 = b.get(Calendar.DAY_OF_MONTH)
    val m1 = a.get(Calendar.MONTH); val m2 = b.get(Calendar.MONTH)
    return if (app.stashling.domain.Lang.ru) {
        if (m1 == m2) "$d1–$d2 ${MONTHS_OF[m2]}" else "$d1 ${MONTHS_OF[m1]} – $d2 ${MONTHS_OF[m2]}"
    } else {
        if (m1 == m2) "${MONTHS_EN[m1]} $d1–$d2" else "${MONTHS_EN[m1]} $d1 – ${MONTHS_EN[m2]} $d2"
    }
}
