package app.stashling.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.stashling.data.Hit
import app.stashling.data.Store
import app.stashling.data.World
import app.stashling.data.species
import app.stashling.data.title
import app.stashling.domain.Ask
import app.stashling.domain.tr
import app.stashling.ui.Ui
import app.stashling.ui.kit.C
import app.stashling.ui.kit.Creature
import app.stashling.ui.kit.Field
import app.stashling.ui.kit.FindRow
import app.stashling.ui.kit.Help
import app.stashling.ui.kit.HelpButton
import app.stashling.ui.kit.Hint
import app.stashling.ui.kit.Ic
import app.stashling.ui.kit.Link
import app.stashling.ui.kit.Pose
import app.stashling.ui.kit.Round
import app.stashling.ui.kit.Still
import app.stashling.ui.kit.T
import app.stashling.ui.kit.page
import kotlinx.coroutines.delay

/**
 * «Спросить всех»: the owner says what they remember, and the keepers who have something raise their paws.
 * A tap on a keeper shows only its finds.
 */
@Composable
fun SearchScreen(store: Store, w: World) {
    var result by remember { mutableStateOf<Pair<Ask, List<Hit>>?>(null) }
    var only by remember { mutableStateOf<Long?>(null) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (!Still.on && !app.stashling.BuildConfig.SHOTS) runCatching { focus.requestFocus() } }
    LaunchedEffect(Ui.query, w.finds.size) {
        if (Ui.query.isBlank()) { result = null; return@LaunchedEffect }
        if (!Still.on) delay(180)
        result = store.search(Ui.query, w)
        only = null
    }
    Column(Modifier.fillMaxSize().background(C.paper2).statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 14.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Round(Ic.BACK, size = 42.dp) { Ui.back() }
            Spacer(Modifier.width(10.dp))
            Field(Ui.query, { Ui.query = it }, tr("Что вы помните?", "What do you remember?"), Modifier.weight(1f).focusRequester(focus), style = T.ui)
            Spacer(Modifier.width(8.dp))
            HelpButton(Help.search, size = 42.dp)
        }
        val r = result
        if (r == null) {
            Examples()
            return@Column
        }
        val (ask, hits) = r
        if (ask.understood.isNotEmpty()) Text(tr("Понял: ", "Understood: ") + ask.understood.joinToString(", "), style = T.tiny, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
        // who raises a paw
        val byKeeper = hits.groupBy { w.keeperOf(it.find)?.id }.filterKeys { it != null }
        if (byKeeper.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (k in w.keepers.filter { byKeeper.containsKey(it.id) }) {
                val on = only == k.id
                Column(
                    Modifier.clip(RoundedCornerShape(12.dp)).background(if (on) C.goldLight else C.paper.copy(alpha = 0f))
                        .clickable { only = if (on) null else k.id }.padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Creature(k.species().id, Pose.GLAD, 58.dp, breathe = false)
                    Text("${k.title()} · ${byKeeper[k.id]?.size}", style = T.tiny.copy(color = C.ink), maxLines = 1)
                }
            }
        }
        val shown = if (only == null) hits else hits.filter { w.keeperOf(it.find)?.id == only }
        Column(Modifier.weight(1f).fillMaxWidth().page().padding(horizontal = 6.dp)) {
            if (shown.isEmpty()) Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Hint(tr("Никто ничего такого не помнит. Попробуйте другие слова или меньше слов.", "Nobody remembers anything like that. Try other words, or fewer."))
            } else LazyColumn(Modifier.fillMaxSize()) {
                items(shown, key = { it.find.id }) { h -> FindRow(h.find, w.now, snippet = h.snippet) { Ui.find = h.find.id } }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Examples() {
    Column(Modifier.fillMaxWidth().padding(top = 24.dp, start = 8.dp, end = 8.dp)) {
        Text(tr("Спросите, как помните:", "Ask the way you remember it:"), style = T.h3)
        Spacer(Modifier.height(6.dp))
        val ex = if (app.stashling.domain.Lang.ru) listOf("видео про хлеб летом", "что-то с хабра в прошлом месяце", "рецепт с тыквой")
        else listOf("bread video last summer", "something from github last month", "pumpkin recipe")
        for (e in ex) Link("«$e»", color = C.ink) { Ui.query = e }
    }
}
