package app.stashling.share

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import app.stashling.MainActivity
import app.stashling.data.Saved
import app.stashling.data.species
import app.stashling.data.title
import app.stashling.domain.Lang
import app.stashling.domain.tr
import app.stashling.store
import app.stashling.ui.glade.tookLine
import app.stashling.ui.kit.Btn
import app.stashling.ui.kit.C
import app.stashling.ui.kit.Creature
import app.stashling.ui.kit.Ghost
import app.stashling.ui.kit.Pose
import app.stashling.ui.kit.StashTheme
import app.stashling.ui.kit.T
import app.stashling.ui.kit.label
import app.stashling.work.fetchSoon
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * What other apps share lands here: a link, some text or pictures. It's saved at once, a creature takes it
 * (the page is read later in the background), and a small card says who; it can be handed to another keeper there.
 */
class ShareActivity : AppCompatActivity() {
    private var saved by mutableStateOf<List<Saved>>(emptyList())
    private var failed by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Lang.ru = resources.configuration.locales[0].language == "ru"
        if (savedInstanceState == null) lifecycleScope.launch { save(intent) }
        setContent { StashTheme { Card() } }
    }

    @Suppress("DEPRECATION")
    private fun uris(i: Intent): List<Uri> = when (i.action) {
        Intent.ACTION_SEND -> listOfNotNull(if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java) else i.getParcelableExtra(Intent.EXTRA_STREAM))
        Intent.ACTION_SEND_MULTIPLE -> (if (Build.VERSION.SDK_INT >= 33) i.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java) else i.getParcelableArrayListExtra(Intent.EXTRA_STREAM)).orEmpty()
        else -> emptyList()
    }

    private suspend fun save(i: Intent) {
        val s = store
        s.ensureKeepers()
        val text = (i.getCharSequenceExtra(Intent.EXTRA_TEXT) ?: i.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT))?.toString().orEmpty()
        val subject = i.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
        val out = ArrayList<Saved>()
        val pics = if (i.type?.startsWith("image/") == true) uris(i) else emptyList()
        if (pics.isNotEmpty()) pics.forEachIndexed { n, u -> s.savePic(u, if (n == 0) text.ifBlank { subject } else "", System.currentTimeMillis() + n)?.let { out += it } }
        else if (text.isNotBlank()) out += s.saveShared(text, subject)
        saved = out
        failed = out.isEmpty()
        if (out.any { it.find.url.isNotEmpty() }) fetchSoon(this)
    }

    @Composable
    private fun Card() {
        val w by store.world.collectAsState()
        var moving by remember { mutableStateOf(false) }
        var touched by remember { mutableStateOf(false) }
        val first = saved.firstOrNull()
        LaunchedEffect(first, touched) {
            if ((first != null || failed) && !touched) { delay(3200); finish() }
        }
        Box(
            Modifier.fillMaxSize().background(C.scrim.copy(alpha = 0.35f)).clickable(remember { MutableInteractionSource() }, null) { finish() },
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(first != null || failed, enter = slideInVertically { it }) {
                Column(
                    Modifier.navigationBarsPadding().padding(12.dp).fillMaxWidth().label(20.dp)
                        .clickable(remember { MutableInteractionSource() }, null) { touched = true }.padding(16.dp),
                ) {
                    if (first == null) {
                        Text(tr("Тут нечего забрать: нет ни ссылки, ни текста.", "Nothing to take here: no link and no text."), style = T.ui)
                        return@Column
                    }
                    val k = first.keepers.firstOrNull()?.let { w.keeperById[it.id] ?: it }
                    val f = w.finds[first.find.id]
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Creature(k?.species()?.id ?: "magpie", Pose.CARRY, 84.dp, breathe = false)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(tookLine(k, first.dup), style = T.h3)
                            val t = if (saved.size > 1) tr("Картинок: ${saved.size}", "${saved.size} pictures") else (f?.title ?: first.find.title).ifBlank { f?.host ?: first.find.host }
                            if (t.isNotBlank()) Text(t, style = T.small, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (moving) {
                        val held = w.keepersOf[first.find.id].orEmpty().map { it.id }.toSet()
                        LazyVerticalGrid(GridCells.Fixed(4), Modifier.heightIn(max = 300.dp).padding(top = 8.dp)) {
                            items(w.keepers.filter { it.id !in held }, key = { it.id }) { to ->
                                Column(
                                    Modifier.clip(RoundedCornerShape(10.dp)).clickable {
                                        lifecycleScope.launch {
                                            saved.forEach { s -> store.move(s.find.id, k?.id, to.id) }
                                            saved = saved.map { Saved(it.find, listOf(to), it.dup) }
                                            moving = false; touched = false
                                        }
                                    }.padding(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Creature(to.species().id, Pose.GROWN, 52.dp, breathe = false)
                                    Text(to.title(), style = T.tiny.copy(color = C.ink), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Ghost(tr("Отдать другому", "Give to another"), Modifier.weight(1f)) { touched = true; moving = true }
                            Btn(tr("На поляну", "To the glade"), Modifier.weight(1f)) {
                                startActivity(Intent(this@ShareActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
                                finish()
                            }
                        }
                    }
                }
            }
        }
    }
}
