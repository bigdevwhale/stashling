package app.stashling.ui.guests

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.stashling.data.Guests
import app.stashling.data.Store
import app.stashling.data.World
import app.stashling.data.kindSet
import app.stashling.data.species
import app.stashling.data.title
import app.stashling.domain.Kind
import app.stashling.domain.Zoo
import app.stashling.domain.tr
import app.stashling.ui.Screen
import app.stashling.ui.Ui
import app.stashling.ui.Toast
import app.stashling.ui.act
import app.stashling.ui.kit.Btn
import app.stashling.ui.kit.C
import app.stashling.ui.kit.Creature
import app.stashling.ui.kit.Field
import app.stashling.ui.kit.FirstNote
import app.stashling.ui.kit.Ghost
import app.stashling.ui.kit.Help
import app.stashling.ui.kit.HelpButton
import app.stashling.ui.kit.Pic
import app.stashling.ui.kit.Pose
import app.stashling.ui.kit.Section
import app.stashling.ui.kit.Shadow
import app.stashling.ui.kit.T
import app.stashling.ui.kit.TopBar
import app.stashling.ui.kit.Treasure
import app.stashling.ui.kit.page
import app.stashling.ui.kit.season
import java.util.Calendar

/** The guests of the glade: who has come, who may still come and what brings them. */
@Composable
fun GuestsScreen(store: Store, w: World) {
    val arrived = Guests.arrived(w, store.prefs)
    val month = Calendar.getInstance().get(Calendar.MONTH)
    Box(Modifier.fillMaxSize()) {
        Pic("bg_glade_${season(month)}", Modifier.fillMaxSize(), ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Color(0x55000000)))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 14.dp)) {
            TopBar(tr("Гости поляны", "Guests of the glade"), tr("Пришли ${arrived.size} из ${Guests.all.size}", "${arrived.size} of ${Guests.all.size} came"), onDark = true, right = { HelpButton(Help.guests, size = 40.dp) }) { Ui.back() }
            FirstNote(Help.guests, store.prefs, Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(8.dp))
            // twelve small figures on one page: the creature, its name and one word; a locked one tells its deed on tap
            LazyVerticalGrid(GridCells.Fixed(3), Modifier.weight(1f).fillMaxWidth().page().padding(4.dp), userScrollEnabled = true) {
                items(Guests.all, key = { it.species }) { g ->
                    val s = Zoo.of(g.species)
                    val came = g.species in arrived
                    val keeper = w.keepers.firstOrNull { it.species == g.species }
                    Column(
                        Modifier.padding(2.dp).clip(RoundedCornerShape(12.dp))
                            .clickable {
                                when {
                                    keeper != null -> Ui.go(Screen.Lair(keeper.id))
                                    came -> Ui.go(Screen.KeeperEdit(0, g.species))
                                    else -> Ui.toast = Toast(g.why + g.progress(w, store.prefs).let { if (it.isEmpty()) "" else " ($it)" })
                                }
                            }
                            .padding(vertical = 6.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Creature(s.id, Pose.GROWN, 74.dp, filter = if (came) null else Shadow, alpha = if (came) 1f else 0.3f, breathe = false)
                        Text(if (came) s.nick else s.name, style = T.name.copy(color = if (came) C.ink else C.faint), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            when {
                                keeper != null -> keeper.title()
                                came -> tr(if (s.fem) "свободна" else "свободен", "free")
                                else -> g.progress(w, store.prefs).ifEmpty { "?" }
                            },
                            style = T.tiny.copy(color = if (keeper == null && came) C.moss else C.ink2), textAlign = TextAlign.Center,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

/** A new collection with its keeper, or an existing keeper's name, kinds and leaving. */
@Composable
fun KeeperEditScreen(store: Store, w: World, s: Screen.KeeperEdit) {
    val scope = rememberCoroutineScope()
    val existing = w.keeperById[s.keeperId]
    val arrived = Guests.arrived(w, store.prefs)
    // creatures that can take a new collection: guests who came and aren't busy, and kind keepers who left the glade
    val free = Zoo.all.filter { sp -> w.keepers.none { it.species == sp.id } && (sp.id in arrived || sp.kind != null || sp.id == "dragon") }
    var species by remember(s) { mutableStateOf(existing?.species ?: s.species.ifEmpty { free.firstOrNull()?.id ?: "squirrel" }) }
    var name by remember(s) { mutableStateOf(existing?.name ?: "") }
    var kinds by remember(s) { mutableStateOf(existing?.kindSet() ?: emptySet()) }
    var leaving by remember(s) { mutableStateOf(false) }
    val sp = Zoo.of(species)
    Column(Modifier.fillMaxSize().background(C.paper).statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 16.dp)) {
        TopBar(if (existing == null) tr("Новая категория", "A new category") else existing.title(), "${sp.nick} · ${sp.name.lowercase()}", right = { HelpButton(Help.keeper, size = 40.dp) }) { Ui.back() }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Row(verticalAlignment = Alignment.Bottom) {
                Creature(sp.id, Pose.GROWN, 110.dp)
                Text(
                    if (existing == null) tr("Назовите категорию – ${sp.nick} будет её хранить. Находки сюда можно перекладывать, а сайты ${sp.nick} запомнит.", "Name the collection – ${sp.nick} will keep it. Move finds here, and ${sp.nick} will learn the sites.")
                    else tr("Название категории и что ${sp.nick} забирает сам{}.".replace("{}", if (sp.fem) "а" else ""), "The collection's name and what ${sp.nick} takes on their own."),
                    style = T.italic, modifier = Modifier.weight(1f).padding(start = 8.dp, bottom = 12.dp),
                )
            }
            if (existing == null && free.size > 1) {
                Section(tr("Кто будет хранить", "Who keeps it"))
                Row(Modifier.fillMaxWidth().horizontalScrollCompat(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (f in free) {
                        Box(
                            Modifier.clip(RoundedCornerShape(12.dp)).background(if (f.id == species) C.goldLight else Color.Transparent).clickable { species = f.id }.padding(4.dp),
                        ) { Creature(f.id, Pose.GROWN, 62.dp, breathe = false) }
                    }
                }
            }
            Section(tr("Название", "Name"))
            Field(name, { name = it }, existing?.title() ?: tr("Например: Подарки маме", "E.g. Gifts for mum"), Modifier.fillMaxWidth())
            // which kinds come here by themselves: folded into one line until the owner wants to change it
            var pick by remember(s) { mutableStateOf(false) }
            Section(tr("Забирает сам{}".replace("{}", if (sp.fem) "а" else ""), "Takes on its own"))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(C.paper2.copy(alpha = 0.5f)).clickable { pick = !pick }.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (kinds.isEmpty()) tr("ничего – находки сюда перекладывают", "nothing – finds are moved here by hand") else kinds.joinToString(", ") { it.title },
                    style = T.ui, modifier = Modifier.weight(1f))
                app.stashling.ui.kit.Icon(if (pick) app.stashling.ui.kit.Ic.CHECK else app.stashling.ui.kit.Ic.DOWN, C.ink2, 18.dp)
            }
            Spacer(Modifier.height(6.dp))
            val owners = w.keepers.filter { it.id != existing?.id }.flatMap { k -> k.kindSet().map { it to k } }.toMap()
            if (pick) for (row in Kind.entries.chunked(2)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (k in row) {
                    val on = k in kinds
                    Row(
                        Modifier.weight(1f).padding(vertical = 3.dp).clip(RoundedCornerShape(10.dp)).background(if (on) C.mossLight else C.paper2.copy(alpha = 0.5f))
                            .border(1.dp, if (on) C.moss else C.paperEdge, RoundedCornerShape(10.dp)).clickable { kinds = if (on) kinds - k else kinds + k }.padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Treasure(k.item, 34.dp)
                        Column(Modifier.padding(start = 6.dp)) {
                            Text(k.title, style = T.uiM)
                            val o = owners[k]
                            if (o != null && !on) Text(tr("сейчас у ", "now with ") + o.species().nick, style = T.tiny)
                        }
                    }
                }
            }
            if (existing != null && w.keepers.size > 1) {
                Spacer(Modifier.height(18.dp))
                Ghost(
                    if (leaving) tr("Точно? Находки вернутся к хранителям их видов", "Sure? Its finds go back to their kinds' keepers") else tr("Распустить категорию", "Disband the category"),
                    Modifier.fillMaxWidth(), color = C.rust,
                ) {
                    if (!leaving) leaving = true else { scope.act { store.removeKeeper(existing.id) }; Ui.home() }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        Btn(tr("Готово", "Done"), Modifier.fillMaxWidth().padding(bottom = 10.dp), enabled = existing != null || name.isNotBlank()) {
            scope.act {
                if (existing == null) {
                    val id = store.addKeeper(species, name, kinds)
                    Ui.replace(Screen.Lair(id))
                } else {
                    if (name != existing.name) store.renameKeeper(existing.id, name)
                    if (kinds != existing.kindSet()) store.setKinds(existing.id, kinds)
                    Ui.back()
                }
            }
        }
    }
}

@Composable
private fun Modifier.horizontalScrollCompat() = this.then(Modifier.horizontalScroll(rememberScrollState()))
