package app.stashling.ui.find

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.stashling.data.Store
import app.stashling.domain.minutes
import app.stashling.domain.tr
import app.stashling.ui.Ui
import app.stashling.ui.act
import app.stashling.ui.kit.C
import app.stashling.ui.kit.Help
import app.stashling.ui.kit.HelpButton
import app.stashling.ui.kit.Hint
import app.stashling.ui.kit.Ic
import app.stashling.ui.kit.Round
import app.stashling.ui.kit.T
import app.stashling.ui.kit.TopBar

/**
 * The saved text on a page of the book. Opening it polishes the find; a tap on a paragraph
 * marks it with a sparkle (and again takes the sparkle off); reading to the end counts for the salamander.
 */
@Composable
fun ReaderScreen(store: Store, findId: Long) {
    val f by remember(findId) { store.dao.findFlow(findId) }.collectAsState(null)
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    LaunchedEffect(findId) { store.open(findId) }
    val list = rememberLazyListState()
    val paras = remember(f?.text) { f?.text.orEmpty().split("\n\n").map { it.trim() }.filter { it.isNotEmpty() } }
    val atEnd by remember { derivedStateOf { val l = list.layoutInfo; l.totalItemsCount > 0 && l.visibleItemsInfo.lastOrNull()?.index == l.totalItemsCount - 1 } }
    LaunchedEffect(atEnd) { if (atEnd && paras.size > 3) store.readToEnd(findId) }
    val sparkles = remember(f?.sparkles) { f?.sparkles.orEmpty().split(',').mapNotNull { it.toIntOrNull() }.toSet() }
    Column(Modifier.fillMaxSize().background(C.paper).statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp)) {
        val ff = f
        TopBar(sub = listOfNotNull(ff?.host?.takeIf { it.isNotEmpty() }, ff?.minutes?.takeIf { it > 0 }?.let { minutes(it) }).joinToString(" · "),
            right = { HelpButton(Help.reader, size = 40.dp); if (ff?.url?.isNotEmpty() == true) { Spacer(Modifier.padding(start = 6.dp)); Round(Ic.OPEN, size = 40.dp) { openLink(ctx, ff.url) } } }) { Ui.back() }
        if (ff == null) return@Column
        LazyColumn(Modifier.fillMaxSize(), state = list) {
            item {
                Text(ff.title, style = T.big.copy(fontSize = T.title.fontSize, lineHeight = T.title.lineHeight), modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
                if (sparkles.isEmpty() && paras.size > 2) Text(tr("Коснитесь абзаца, чтобы отметить его блёсткой.", "Tap a paragraph to mark it with a sparkle."), style = T.tiny, modifier = Modifier.padding(bottom = 10.dp))
            }
            itemsIndexed(paras) { i, p ->
                val on = i in sparkles
                val head = p.startsWith("## ")
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(8.dp))
                        .background(if (on) C.goldLight.copy(alpha = 0.75f) else C.paper)
                        .clickable { scope.act { store.sparkle(findId, i) } }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                ) {
                    Text(p.removePrefix("## "), style = if (head) T.h3 else T.read)
                }
            }
            item {
                Spacer(Modifier.height(20.dp))
                Hint(tr("Конец. Находка начищена.", "The end. The find is polished."), Modifier.fillMaxWidth())
                Spacer(Modifier.height(40.dp))
            }
        }
    }
}
