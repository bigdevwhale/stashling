package app.stashling.ui.glade

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.stashling.data.Growth
import app.stashling.data.Guests
import app.stashling.data.Keeper
import app.stashling.data.Morning
import app.stashling.data.Store
import app.stashling.data.World
import app.stashling.data.species
import app.stashling.data.title
import app.stashling.domain.Links
import app.stashling.domain.Zoo
import app.stashling.domain.ago
import app.stashling.domain.finds
import app.stashling.domain.tr
import app.stashling.ui.Screen
import app.stashling.ui.Toast
import app.stashling.ui.Ui
import app.stashling.ui.act
import app.stashling.ui.kit.C
import app.stashling.ui.kit.Creature
import app.stashling.ui.kit.FirstNote
import app.stashling.ui.kit.Help
import app.stashling.ui.kit.HelpButton
import app.stashling.ui.kit.Ic
import app.stashling.ui.kit.Icon
import app.stashling.ui.kit.Pic
import app.stashling.ui.kit.Pose
import app.stashling.ui.kit.Round
import app.stashling.ui.kit.T
import app.stashling.ui.kit.label
import app.stashling.ui.kit.season
import java.util.Calendar

private const val DAY = 86_400_000L

/** Glade-wide one-shot offers that the activity sets: a link waiting in the clipboard. */
object Offers {
    var clip by androidx.compose.runtime.mutableStateOf<String?>(null)
}

@Composable
fun GladeScreen(store: Store, w: World) {
    val month = Calendar.getInstance().apply { timeInMillis = w.now }.get(Calendar.MONTH)
    Box(Modifier.fillMaxSize()) {
        Pic("bg_glade_${season(month)}", Modifier.fillMaxSize(), ContentScale.Crop)
        // a little shade at the top and bottom so the labels sit well
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0x55000000), 0.16f to Color.Transparent, 0.82f to Color.Transparent, 1f to Color(0x66000000))))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 14.dp)) {
            Header(w)
            var note by remember { mutableStateOf(!app.stashling.BuildConfig.SHOTS && "glade" !in store.prefs.hints) }
            if (note && w.kept.isNotEmpty()) FirstNote(Help.glade, store.prefs, Modifier.padding(top = 8.dp)) { note = false }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                Meadow(w, maxWidth, maxHeight)
            }
            if (!note || w.kept.isEmpty() || Offers.clip != null) Notice(store, w)
            SearchBar()
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun Header(w: World) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).label(10.dp).clickable { Help.open = Help.glade }.padding(horizontal = 14.dp, vertical = 7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Кладовички", "Stashlings"), style = T.title)
                Spacer(Modifier.width(6.dp))
                Icon(Ic.HELP, C.ink2, 18.dp)
            }
        }
        Spacer(Modifier.width(8.dp))
        Round(Ic.PAW, size = 42.dp) { Ui.go(Screen.Guests) }
        Spacer(Modifier.width(6.dp))
        Round(Ic.TENT, size = 42.dp) { Ui.go(Screen.Fair) }
        Spacer(Modifier.width(6.dp))
        Round(Ic.GEAR, size = 42.dp) { Ui.go(Screen.More) }
    }
}

/**
 * The keepers sit on the meadow by their homes, three to a row, the rows a little staggered;
 * the farther rows (higher up) are a little smaller.
 */
@Composable
private fun Meadow(w: World, width: Dp, height: Dp) {
    val ks = w.keepers
    if (ks.isEmpty()) return
    val cols = 3
    val rows = (ks.size + cols - 1) / cols
    val top = 8.dp
    val rowH = (height - top) / rows.coerceAtLeast(4)
    val used = rowH * rows
    val start = top + (height - top - used) * 0.35f
    ks.forEachIndexed { i, k ->
        val r = i / cols; val c = i % cols
        val inRow = minOf(cols, ks.size - r * cols)
        val depth = if (rows <= 1) 1f else 0.86f + 0.14f * r / (rows - 1)
        val spot = minOf(width / cols * 0.98f, rowH * 1.18f) * depth
        val slot = width / inRow
        val shift = if (r % 2 == 0) -width * 0.035f else width * 0.035f
        val x = slot * (c + 0.5f) + (if (inRow == cols) shift else 0.dp) - spot / 2
        val y = start + rowH * r + (rowH - spot * 1.02f)
        Spot(w, k, spot, Modifier.offset(x, y).zIndex(r.toFloat()))
    }
}

@Composable
private fun Spot(w: World, k: Keeper, size: Dp, modifier: Modifier) {
    val sp = k.species()
    val mine = w.byKeeper[k.id].orEmpty()
    val kept = mine.filter { it.gone == 0L }
    val waiting = kept.count { it.opened == 0L }
    val stage = Growth.stage(mine.count { it.opened > 0 })
    val pose = if (Growth.asleep(waiting)) Pose.ASLEEP else Pose.of(stage)
    val young = stage == 0
    Column(
        modifier.width(size).clip(RoundedCornerShape(16.dp)).clickable { Ui.go(Screen.Lair(k.id)) },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.width(size).height(size * 0.74f)) {
            Pic("home_${sp.home}", Modifier.align(Alignment.BottomStart).offset(x = size * 0.02f).size(size * 0.62f))
            Creature(sp.id, pose, size * (if (young && pose != Pose.ASLEEP) 0.5f else 0.6f), Modifier.align(Alignment.BottomEnd).offset(x = -size * 0.04f, y = size * 0.02f))
        }
        // one line: the name, in rust how many wait, and quietly how many it keeps in all
        Row(
            Modifier.offset(y = (-4).dp).widthIn(max = size + 14.dp).label(8.dp).padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val name = k.title()
            Text(name, style = if (name.length > 10) T.name.copy(fontSize = T.name.fontSize * 0.8f) else T.name,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            if (kept.isNotEmpty()) Text(
                buildAnnotatedString {
                    append("  ")
                    if (waiting > 0) {
                        withStyle(SpanStyle(color = C.rust, fontWeight = FontWeight.Bold)) { append("$waiting") }
                        append("/")
                    }
                    append("${kept.size}")
                },
                style = T.tiny, maxLines = 1,
            )
        }
    }
}

/** One thing at a time above the search: a link in the clipboard, the morning visitor, a new guest, or the first hint. */
@Composable
private fun Notice(store: Store, w: World) {
    val scope = rememberCoroutineScope()
    val today = w.now / DAY
    val clip = Offers.clip
    if (clip != null) {
        Card(null, Pose.CARRY, tr("В клюве ссылка", "A link in the beak"), Links.host(clip).ifEmpty { clip }, onClose = { store.prefs.clip = clip; Offers.clip = null }) {
            store.prefs.clip = clip; Offers.clip = null
            scope.act {
                val s = store.saveShared(clip)
                app.stashling.work.fetchSoon(store.ctx ?: return@act)
                Ui.toast = Toast(tookLine(s.keepers.firstOrNull(), s.dup))
            }
        }
        return
    }
    if (!w.loaded) return
    if (w.kept.isEmpty()) {
        Card(Zoo.of("magpie").id, Pose.CARRY, tr("Как принести находку", "How to bring a find"),
            tr("Нажмите «Поделиться» в любом приложении и выберите Кладовичков – или «+» внизу.", "Tap Share in any app and pick Stashlings – or the + below."), onClose = null) { Ui.adding = true }
        return
    }
    val p = store.prefs
    if (p.morningDone != today) {
        val f = remember(today, w.finds.size) { Morning.pick(w, today) }
        if (f != null) {
            val k = w.keeperOf(f)
            val who = k?.species()
            Card(who?.id, Pose.CARRY,
                tr("${who?.nick ?: "Клара"} ${if (who?.fem == true) "принесла" else "принёс"} забытое", "${who?.nick ?: "Clara"} brought something back"),
                f.title.ifBlank { f.host } + " · " + ago(f.saved, w.now),
                onClose = { p.morningDone = today; p.morningDay = today },
            ) { p.morningDone = today; Ui.find = f.id }
            return
        }
    }
    val fresh = Guests.arrived(w, p) - Zoo.starters - p.greeted
    if (fresh.isNotEmpty()) {
        val s = Zoo.of(fresh.first())
        Card(s.id, Pose.GLAD, tr("На поляну пришёл гость", "A guest came to the glade"), "${s.name} ${s.nick}", onClose = { p.greeted = p.greeted + fresh }) {
            p.greeted = p.greeted + fresh; Ui.go(Screen.Guests)
        }
    }
}

fun tookLine(k: Keeper?, dup: Boolean): String {
    val s = k?.species() ?: return tr("Сохранено", "Saved")
    return if (dup) tr("Это уже лежит у ${s.nick}: ${k.title()}", "Already kept by ${s.nick}: ${k.title()}")
    else "${s.nick} ${s.takes}"
}

@Composable
private fun Card(species: String?, pose: Int, title: String, text: String, onClose: (() -> Unit)?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 8.dp).label(14.dp).clickable(onClick = onClick).padding(end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (species != null) Creature(species, pose, 64.dp, Modifier.padding(start = 6.dp, top = 4.dp, bottom = 2.dp), breathe = false)
        else Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f).padding(vertical = 10.dp, horizontal = 8.dp)) {
            Text(title, style = T.h3, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text, style = T.small, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (onClose != null) Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onClose), contentAlignment = Alignment.Center) { Icon(Ic.CLOSE, C.faint, 18.dp) }
    }
}

@Composable
private fun SearchBar() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).height(54.dp).label(27.dp).clickable { Ui.query = ""; Ui.go(Screen.Search) }.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Ic.SEARCH, C.ink2, 22.dp)
            Spacer(Modifier.width(10.dp))
            Text(tr("Спросить всех…", "Ask everyone…"), style = T.ui.copy(color = C.faint))
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.size(54.dp).shadow(3.dp, CircleShape).clip(CircleShape).background(C.moss).clickable { Ui.addText = ""; Ui.adding = true },
            contentAlignment = Alignment.Center,
        ) { Icon(Ic.PLUS, C.paper, 26.dp) }
    }
}
