package app.stashling.ui.lair

import androidx.compose.foundation.background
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import app.stashling.data.Growth
import app.stashling.data.Store
import app.stashling.data.World
import app.stashling.data.species
import app.stashling.data.title
import app.stashling.domain.Kind
import app.stashling.domain.plural
import app.stashling.domain.tr
import app.stashling.ui.Screen
import app.stashling.ui.Ui
import app.stashling.ui.kit.C
import app.stashling.ui.kit.Creature
import app.stashling.ui.kit.FirstNote
import app.stashling.ui.kit.Help
import app.stashling.ui.kit.HelpButton
import app.stashling.ui.kit.FindRow
import app.stashling.ui.kit.Hint
import app.stashling.ui.kit.Ic
import app.stashling.ui.kit.Pic
import app.stashling.ui.kit.Pose
import app.stashling.ui.kit.Round
import app.stashling.ui.kit.T
import app.stashling.ui.kit.Tabs
import app.stashling.ui.kit.TopBar
import app.stashling.ui.kit.page

private enum class Show { WAITING, ALL, POLISHED }

/** A keeper's burrow: the creature, a word about how it's doing, and its finds as treasures on a page. */
@Composable
fun LairScreen(store: Store, w: World, keeperId: Long) {
    val k = w.keeperById[keeperId]
    if (k == null) { if (w.loaded) Ui.back(); return }
    val sp = k.species()
    val mine = w.byKeeper[k.id].orEmpty()
    val kept = mine.filter { it.gone == 0L }
    val waiting = kept.filter { it.opened == 0L }
    val polished = mine.count { it.opened > 0 }
    val stage = Growth.stage(polished)
    val asleep = Growth.asleep(waiting.size)
    var show by remember(keeperId) { mutableStateOf(if (waiting.isEmpty()) Show.ALL else Show.WAITING) }
    val list = when (show) {
        Show.WAITING -> waiting.sortedBy { it.saved }
        Show.ALL -> kept
        Show.POLISHED -> kept.filter { it.opened > 0 }.sortedByDescending { it.opened }
    }
    Box(Modifier.fillMaxSize()) {
        Pic("bg_lair", Modifier.fillMaxSize(), ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x22000000), Color(0x00000000), Color(0x55000000)))))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 14.dp)) {
            TopBar(k.title(), "${sp.nick} · ${sp.name.lowercase()}", onDark = true, right = { HelpButton(Help.lair, size = 40.dp); Spacer(Modifier.width(6.dp)); Round(Ic.GEAR, size = 40.dp) { Ui.go(Screen.KeeperEdit(k.id)) } }) { Ui.back() }
            Row(Modifier.fillMaxWidth().height(150.dp), verticalAlignment = Alignment.Bottom) {
                Creature(sp.id, if (asleep) Pose.ASLEEP else Pose.of(stage), if (stage == 0 && !asleep) 118.dp else 140.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    mood(sp, kept.size, waiting.size, polished, stage, asleep),
                    style = T.h3.copy(color = C.paper), modifier = Modifier.weight(1f).padding(bottom = 22.dp),
                )
            }
            FirstNote(Help.lair, store.prefs, Modifier.padding(bottom = 8.dp))
            Column(Modifier.weight(1f).fillMaxWidth().page().padding(horizontal = 8.dp)) {
                Tabs(
                    listOf(
                        Show.WAITING to tr("Ждут ${waiting.size}", "Waiting ${waiting.size}"),
                        Show.ALL to tr("Все ${kept.size}", "All ${kept.size}"),
                        Show.POLISHED to (kept.size - waiting.size).let { tr("Открытые $it", "Opened $it") },
                    ),
                    show, Modifier.padding(top = 2.dp),
                ) { show = it }
                if (list.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Hint(
                            when {
                                kept.isEmpty() -> tr("Пока пусто. Всё подходящее, чем вы поделитесь, ${sp.nick} заберёт сюда.", "Empty for now. ${sp.nick} will take everything that fits.")
                                show == Show.WAITING -> tr("Всё открыто, ничего не пылится.", "All opened, nothing gathers dust.")
                                else -> tr("Ничего не открыто.", "Nothing opened yet.")
                            },
                        )
                    }
                } else LazyColumn(Modifier.fillMaxSize()) {
                    items(list, key = { it.id }) { f ->
                        FindRow(f, w.now, onLong = { Ui.moving = f.id to k.id }) { Ui.find = f.id }
                    }
                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

private fun mood(sp: app.stashling.domain.Species, kept: Int, waiting: Int, polished: Int, stage: Int, asleep: Boolean): String {
    if (asleep) return tr("${sp.nick} ${sp.v("уснул", "уснула")} под кучей", "${sp.nick} fell asleep under the heap")
    if (kept == 0) return tr("Пока пусто", "Empty for now")
    if (waiting == 0) return tr("Всё открыто", "All opened")
    return tr("Ждут: $waiting", "Waiting: $waiting")
}
