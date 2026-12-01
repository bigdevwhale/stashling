package app.stashling.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.stashling.data.Store
import app.stashling.data.World
import app.stashling.ui.fair.FairScreen
import app.stashling.ui.find.AddSheet
import app.stashling.ui.find.FindSheet
import app.stashling.ui.find.MoveSheet
import app.stashling.ui.find.ReaderScreen
import app.stashling.ui.find.ToastBar
import app.stashling.ui.glade.GladeScreen
import app.stashling.ui.guests.GuestsScreen
import app.stashling.ui.guests.KeeperEditScreen
import app.stashling.ui.kit.C
import app.stashling.ui.kit.Help
import app.stashling.ui.kit.HelpSheet
import app.stashling.ui.kit.Still
import app.stashling.ui.lair.LairScreen
import app.stashling.ui.more.BundleScreen
import app.stashling.ui.more.BundlesScreen
import app.stashling.ui.more.MoreScreen
import app.stashling.ui.more.RavineScreen
import app.stashling.ui.search.SearchScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

sealed class Screen {
    data object Glade : Screen()
    data class Lair(val keeperId: Long) : Screen()
    data class Read(val findId: Long) : Screen()
    data object Search : Screen()
    data object Fair : Screen()
    data object Guests : Screen()
    /** A new keeper (keeperId 0, with the creature) or an existing one. */
    data class KeeperEdit(val keeperId: Long, val species: String = "") : Screen()
    data object Ravine : Screen()
    data object Bundles : Screen()
    data class Bundle(val id: Long) : Screen()
    data object More : Screen()
}

/** The moment-to-moment state of the interface. */
object Ui {
    var stack by mutableStateOf(listOf<Screen>(Screen.Glade))
    val screen get() = stack.last()
    /** The find whose page is open from below. */
    var find by mutableStateOf<Long?>(null)
    /** The find being handed to another keeper, and from whom. */
    var moving by mutableStateOf<Pair<Long, Long?>?>(null)
    var adding by mutableStateOf(false)
    var addText by mutableStateOf("")
    var query by mutableStateOf("")
    /** A short line at the bottom after an action, with an undo. */
    var toast by mutableStateOf<Toast?>(null)

    fun go(s: Screen) { find = null; stack = stack + s }
    fun back() { if (stack.size > 1) stack = stack.dropLast(1) }
    fun home() { find = null; stack = listOf(Screen.Glade) }
    fun replace(s: Screen) { stack = stack.dropLast(1) + s }

    fun reset() { stack = listOf(Screen.Glade); find = null; moving = null; adding = false; addText = ""; query = ""; toast = null }
}

class Toast(val text: String, val undo: (suspend () -> Unit)? = null, val at: Long = System.currentTimeMillis())

/** Runs a store action off the click, on the screen's scope. */
fun CoroutineScope.act(block: suspend () -> Unit) { launch { block() } }

@Composable
fun Root(store: Store) {
    val w by store.world.collectAsState()
    val scope = rememberCoroutineScope()
    BackHandler(enabled = Ui.stack.size > 1 && Ui.find == null && Ui.moving == null && !Ui.adding && Help.open == null) { Ui.back() }
    LaunchedEffect(Ui.toast) {
        val t = Ui.toast ?: return@LaunchedEffect
        kotlinx.coroutines.delay(4000)
        if (Ui.toast === t) Ui.toast = null
    }
    Box(Modifier.fillMaxSize().background(C.paper)) {
        Crossfade(Ui.screen, animationSpec = tween(if (Still.on) 0 else 260), label = "screen") { s ->
            Screens(s, store, w)
        }
        FindSheet(store, w, scope)
        MoveSheet(store, w, scope)
        AddSheet(store, scope)
        ToastBar(scope)
        HelpSheet()
    }
}

@Composable
private fun Screens(s: Screen, store: Store, w: World) {
    when (s) {
        Screen.Glade -> GladeScreen(store, w)
        is Screen.Lair -> LairScreen(store, w, s.keeperId)
        is Screen.Read -> ReaderScreen(store, s.findId)
        Screen.Search -> SearchScreen(store, w)
        Screen.Fair -> FairScreen(store, w)
        Screen.Guests -> GuestsScreen(store, w)
        is Screen.KeeperEdit -> KeeperEditScreen(store, w, s)
        Screen.Ravine -> RavineScreen(store, w)
        Screen.Bundles -> BundlesScreen(store, w)
        is Screen.Bundle -> BundleScreen(store, w, s.id)
        Screen.More -> MoreScreen(store, w)
    }
}
