package app.stashling.ui.find

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.stashling.data.Find
import app.stashling.data.Growth
import app.stashling.data.Lite
import app.stashling.data.Store
import app.stashling.data.World
import app.stashling.data.species
import app.stashling.data.title
import app.stashling.domain.Kind
import app.stashling.domain.ago
import app.stashling.domain.minutes
import app.stashling.domain.tr
import app.stashling.ui.Screen
import app.stashling.ui.Toast
import app.stashling.ui.Ui
import app.stashling.ui.act
import app.stashling.ui.glade.tookLine
import app.stashling.ui.kit.Action
import app.stashling.ui.kit.Art
import app.stashling.ui.kit.Btn
import app.stashling.ui.kit.C
import app.stashling.ui.kit.Creature
import app.stashling.ui.kit.Field
import app.stashling.ui.kit.FirstNote
import app.stashling.ui.kit.Help
import app.stashling.ui.kit.HelpButton
import app.stashling.ui.kit.Ghost
import app.stashling.ui.kit.Ic
import app.stashling.ui.kit.Link
import app.stashling.ui.kit.Pose
import app.stashling.ui.kit.Sheet
import app.stashling.ui.kit.T
import app.stashling.ui.kit.Tabs
import app.stashling.ui.kit.Treasure
import app.stashling.ui.kit.label
import app.stashling.work.fetchSoon
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.flowOf

/** Opens a link in the browser (or whatever app owns it). */
fun openLink(ctx: Context, url: String) = runCatching {
    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}.isSuccess

fun shareText(ctx: Context, text: String) = runCatching {
    ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private enum class Edit { NONE, RUNES, NOTE, TITLE, BUNDLE, FORGET }

/** A find's page from below: what it is, who keeps it, and everything that can be done with it. */
@Composable
fun BoxScope.FindSheet(store: Store, w: World, scope: CoroutineScope) {
    val id = Ui.find
    val full by remember(id) { if (id == null) flowOf(null) else store.dao.findFlow(id) }.collectAsState(null)
    val lite = id?.let { w.finds[it] }
    var edit by remember(id) { mutableStateOf(Edit.NONE) }
    Sheet(id != null && lite != null, onClose = { Ui.find = null }) {
        val f = lite ?: return@Sheet
        val ctx = LocalContext.current
        val keepers = w.keepersOf[f.id].orEmpty()
        val treasure = w.isTreasure(f)
        Column(Modifier.heightIn(max = 640.dp).verticalScroll(rememberScrollState())) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Treasure(Growth.item(f), 64.dp, dust = Growth.dust(f, w.now))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(f.title.ifBlank { f.host.ifBlank { Kind.of(f.kind).one } }, style = T.h3, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    Text(meta(f, w.now), style = T.small)
                }
                HelpButton(Help.find, size = 38.dp)
            }
            if (f.pic.isNotEmpty()) {
                val img = remember(f.pic) { store.picFile(f.pic)?.let { Art.file(it, 1080) } }
                var big by remember(f.pic) { mutableStateOf(false) }
                // a tap opens it on the whole screen, to look closer (#5)
                if (img != null) Image(img, tr("Открыть картинку", "Open the picture"), Modifier.padding(top = 12.dp).fillMaxWidth().heightIn(max = 260.dp).clip(RoundedCornerShape(10.dp)).clickable { big = true }, contentScale = ContentScale.Fit)
                if (big) {
                    val whole = remember(f.pic) { store.picFile(f.pic)?.let { Art.file(it, 2048) } }
                    if (whole != null) PicViewer(whole) { big = false } else big = false
                }
            }
            val ff = full
            // only what the owner wrote: their note and runes
            if (f.note.isNotBlank() && Kind.of(f.kind) != Kind.NOTE) Text("“${f.note}”", style = T.italic.copy(color = C.ink), modifier = Modifier.padding(top = 10.dp), maxLines = 4, overflow = TextOverflow.Ellipsis)
            if (f.runes.isNotBlank()) Text(f.runes.split(' ').joinToString("   ") { "ᚱ $it" }, style = T.small.copy(color = C.rust), modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(16.dp))

            if (f.gone > 0) Ravine(store, f, scope, edit == Edit.FORGET) { edit = it }
            else when (edit) {
                Edit.NONE -> Main(store, w, f, ff, treasure, scope, ctx) { edit = it }
                Edit.RUNES -> Editor(f.runes, tr("Например: хлеб выходные", "E.g. bread weekend"), single = true,
                    about = tr("Руны – это метки. Напишите одно-два слова через пробел, и находка найдётся по ним в поиске.", "Runes are tags. Write a word or two separated by spaces, and the search will find this by them.")) { v ->
                    edit = Edit.NONE; if (v != null) scope.act { store.edit(f.id, runes = v) }
                }
                Edit.NOTE -> Editor(f.note, tr("Ваши слова о находке", "Your words about the find"), single = false,
                    about = tr("Зачем вы это сохранили, что здесь важно. По заметке тоже ищется.", "Why you saved it, what matters here. The search reads notes too.")) { v ->
                    edit = Edit.NONE; if (v != null) scope.act { store.edit(f.id, note = v.trim()) }
                }
                Edit.TITLE -> Editor(f.title, tr("Название", "Title"), single = true) { v ->
                    edit = Edit.NONE; if (v != null && v.isNotBlank()) scope.act { store.edit(f.id, title = v.trim()) }
                }
                Edit.BUNDLE -> Bundles(store, w, f, scope) { edit = Edit.NONE }
                Edit.FORGET -> edit = Edit.NONE
            }
        }
    }
}

private fun meta(f: Lite, now: Long) = buildList {
    if (f.host.isNotEmpty()) add(f.host)
    add(ago(f.saved, now))
    if (f.minutes > 0 && Kind.of(f.kind) != Kind.NOTE) add(minutes(f.minutes))
    if (f.lost) add(tr("окаменела", "turned to stone"))
}.joinToString(" · ")

@Composable
private fun Main(store: Store, w: World, f: Lite, full: Find?, treasure: Boolean, scope: CoroutineScope, ctx: Context, onEdit: (Edit) -> Unit) {
    val hasText = full?.text?.isNotBlank() == true
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (f.url.isNotEmpty()) Btn(if (f.lost) tr("Открыть (может не ответить)", "Open (may not answer)") else tr("Открыть", "Open"), Modifier.weight(1f)) {
            scope.act { store.open(f.id) }; openLink(ctx, f.url)
        }
        if (hasText) {
            val read = tr("Читать", "Read")
            if (f.url.isEmpty()) Btn(read, Modifier.weight(1f)) { Ui.find = null; Ui.go(Screen.Read(f.id)) }
            else Ghost(read, Modifier.weight(1f)) { Ui.find = null; Ui.go(Screen.Read(f.id)) }
        }
        if (!hasText && f.url.isEmpty() && f.opened == 0L) Ghost(tr("Отметить открытой", "Mark as opened"), Modifier.weight(1f)) { scope.act { store.open(f.id) } }
    }
    if (f.url.isNotEmpty() && f.fetched == 2 && !hasText) {
        Link(tr("Страница не прочиталась – попробовать ещё раз", "The page didn't load – try again")) {
            scope.act { store.dao.find(f.id)?.let { store.dao.update(it.copy(fetched = 0)) }; store.ctx?.let { fetchSoon(it) } }
        }
    }
    Spacer(Modifier.height(12.dp))
    var more by remember(f.id) { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth()) {
        Action(Ic.MOVE, tr("Переложить", "Move"), Modifier.weight(1f)) { Ui.moving = f.id to w.keeperOf(f)?.id }
        Action(Ic.GEM, tr("Сокровище", "Treasure"), Modifier.weight(1f), on = treasure) {
            scope.act { store.treasure(f.id, !treasure) }
            Ui.toast = Toast(if (!treasure) tr("Злат положил её к сокровищам: теперь она и в «Сокровищах»", "Goldie laid it with his treasures: it is in Treasures now too") else tr("Убрано из сокровищ", "Taken out of the treasures"))
        }
        Action(Ic.DROP, tr("Отпустить", "Let go"), Modifier.weight(1f), color = C.rust) {
            Ui.find = null
            scope.act { store.letGo(f.id) }
            Ui.toast = Toast(tr("Отпущено в овраг", "Let go into the ravine"), undo = { store.restore(f.id) })
        }
        Action(Ic.MORE, tr("Ещё", "More"), Modifier.weight(1f), on = more) { more = !more }
    }
    if (more) Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Action(Ic.RUNE, tr("Руны", "Runes"), Modifier.weight(1f)) { onEdit(Edit.RUNES) }
        Action(Ic.PEN, tr("Заметка", "Note"), Modifier.weight(1f)) { onEdit(Edit.NOTE) }
        Action(Ic.BUNDLE, tr("В узелок", "To a bundle"), Modifier.weight(1f)) { onEdit(Edit.BUNDLE) }
        Action(Ic.SHARE, tr("Поделиться", "Share"), Modifier.weight(1f)) {
            shareText(ctx, listOf(f.title, f.url.ifEmpty { full?.text.orEmpty() }).filter { it.isNotBlank() }.joinToString("\n"))
        }
        Action(Ic.TITLE, tr("Название", "Title"), Modifier.weight(1f)) { onEdit(Edit.TITLE) }
    }
}

@Composable
private fun Ravine(store: Store, f: Lite, scope: CoroutineScope, confirm: Boolean, onEdit: (Edit) -> Unit) {
    Text(tr("Лежит в овраге: отпущено ", "In the ravine: let go ") + ago(f.gone), style = T.small)
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Btn(tr("Вернуть", "Bring back"), Modifier.weight(1f)) { scope.act { store.restore(f.id) }; Ui.find = null }
        Ghost(if (confirm) tr("Точно забыть?", "Forget for good?") else tr("Забыть навсегда", "Forget for good"), Modifier.weight(1f), color = C.rust) {
            if (!confirm) onEdit(Edit.FORGET) else { Ui.find = null; scope.act { store.forget(f.id) } }
        }
    }
}

@Composable
private fun Editor(start: String, hint: String, single: Boolean, about: String = "", onDone: (String?) -> Unit) {
    var v by remember { mutableStateOf(start) }
    if (about.isNotEmpty()) Text(about, style = T.small, modifier = Modifier.padding(bottom = 8.dp))
    Field(v, { v = it }, hint, Modifier.fillMaxWidth(), single = single, done = if (single) ImeAction.Done else ImeAction.Default) { if (single) onDone(v) }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Ghost(tr("Отмена", "Cancel"), Modifier.weight(1f)) { onDone(null) }
        Btn(tr("Готово", "Done"), Modifier.weight(1f)) { onDone(v) }
    }
}

@Composable
private fun Bundles(store: Store, w: World, f: Lite, scope: CoroutineScope, onDone: () -> Unit) {
    var name by remember { mutableStateOf("") }
    Text(tr("Узелки", "Bundles"), style = T.h3)
    Text(tr("Узелок – подборка, чтобы отправить кому-то несколько ссылок разом. Отметьте узелки, куда положить находку, или завяжите новый.",
        "A bundle is a pick to send someone several links at once. Tick the bundles to put this in, or tie a new one."), style = T.small)
    Spacer(Modifier.height(6.dp))
    for (b in w.bundles) {
        val inside = w.bundleItems.any { it.bundleId == b.id && it.findId == f.id }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { scope.act { store.bundle(b.id, f.id, !inside) } }.padding(vertical = 10.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            app.stashling.ui.kit.Icon(if (inside) Ic.CHECK else Ic.BUNDLE, if (inside) C.moss else C.faint, 22.dp)
            Spacer(Modifier.width(10.dp))
            Text(b.name, style = T.ui, modifier = Modifier.weight(1f))
            Text("${w.bundleItems.count { it.bundleId == b.id }}", style = T.small)
        }
    }
    Spacer(Modifier.height(6.dp))
    Field(name, { name = it }, tr("Новый узелок: «Для мамы», «Отпуск»", "New bundle: “For mum”, “Holiday”"), Modifier.fillMaxWidth()) {
        if (name.isNotBlank()) { val n = name; name = ""; scope.act { val b = store.newBundle(n); store.bundle(b, f.id, true) } }
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (name.isNotBlank()) Ghost(tr("Завязать узелок", "Tie a bundle"), Modifier.weight(1f)) {
            val n = name; name = ""; scope.act { val b = store.newBundle(n); store.bundle(b, f.id, true) }
        }
        Btn(tr("Готово", "Done"), Modifier.weight(1f), onClick = onDone)
    }
}

/** Handing a find to another keeper, or to a second one as well. */
@Composable
fun BoxScope.MoveSheet(store: Store, w: World, scope: CoroutineScope) {
    val m = Ui.moving
    var both by remember(m) { mutableStateOf(false) }
    Sheet(m != null, onClose = { Ui.moving = null }) {
        val (findId, from) = m ?: return@Sheet
        val f = w.finds[findId] ?: return@Sheet
        Text(f.title.ifBlank { f.host }, style = T.small, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Tabs(listOf(false to tr("Переложить", "Move"), true to tr("Ещё и к…", "Also to…")), both) { both = it }
        val holders = w.keepersOf[findId].orEmpty().map { it.id }.toSet()
        LazyVerticalGrid(GridCells.Fixed(3), Modifier.heightIn(max = 460.dp)) {
            items(w.keepers.filter { it.id !in holders }, key = { it.id }) { k ->
                Column(
                    Modifier.padding(4.dp).clip(RoundedCornerShape(12.dp)).clickable {
                        Ui.moving = null; Ui.find = null
                        scope.act { if (both) store.alsoTo(findId, k.id) else store.move(findId, from, k.id) }
                        Ui.toast = Toast(tookLine(k, false) + if (!both && f.host.isNotEmpty()) tr(". Запомню этот сайт", ". I'll remember this site") else "")
                    }.padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Creature(k.species().id, Pose.GROWN, 64.dp, breathe = false)
                    Text(k.title(), style = T.small.copy(color = C.ink), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Bringing a find by hand: a link or some words. */
@Composable
fun BoxScope.AddSheet(store: Store, scope: CoroutineScope) {
    Sheet(Ui.adding, onClose = { Ui.adding = false }) {
        val ctx = LocalContext.current
        Text(tr("Принести находку", "Bring a find"), style = T.title)
        Text(tr("Ссылка, цитата, мысль – кто-нибудь заберёт.", "A link, a quote, a thought – someone will take it."), style = T.small)
        Spacer(Modifier.height(10.dp))
        Field(Ui.addText, { Ui.addText = it }, tr("Вставьте ссылку или напишите", "Paste a link or write"), Modifier.fillMaxWidth().heightIn(min = 110.dp), single = false)
        Link(tr("Вставить из буфера", "Paste from clipboard")) {
            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString()?.let { Ui.addText = (Ui.addText + " " + it).trim() }
        }
        Spacer(Modifier.height(6.dp))
        Btn(tr("Отдать кладовичкам", "Give to the stashlings"), Modifier.fillMaxWidth(), enabled = Ui.addText.isNotBlank()) {
            val t = Ui.addText
            Ui.adding = false; Ui.addText = ""
            scope.act {
                val s = store.saveShared(t)
                store.ctx?.let { fetchSoon(it) }
                Ui.toast = Toast(tookLine(s.keepers.firstOrNull(), s.dup))
            }
        }
    }
}

/** The bar at the bottom after an action, with «Вернуть». */
@Composable
fun BoxScope.ToastBar(scope: CoroutineScope) {
    val t = Ui.toast ?: return
    Row(
        Modifier.align(Alignment.BottomCenter).padding(bottom = 90.dp, start = 16.dp, end = 16.dp).fillMaxWidth()
            .label(12.dp, C.night).padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(t.text, style = T.ui.copy(color = C.paper), modifier = Modifier.weight(1f).padding(vertical = 14.dp))
        if (t.undo != null) Link(tr("Вернуть", "Undo"), color = C.goldLight) { Ui.toast = null; scope.act { t.undo.invoke() } }
    }
}
