package app.stashling.ui.more

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.stashling.BuildConfig
import app.stashling.currentLanguage
import app.stashling.data.Port
import app.stashling.data.Store
import app.stashling.data.World
import app.stashling.domain.finds
import app.stashling.domain.tr
import app.stashling.setLanguage
import app.stashling.ui.Screen
import app.stashling.ui.Toast
import app.stashling.ui.Ui
import app.stashling.ui.act
import app.stashling.ui.find.shareText
import app.stashling.ui.kit.Btn
import app.stashling.ui.kit.C
import app.stashling.ui.kit.Field
import app.stashling.ui.kit.FindRow
import app.stashling.ui.kit.Ghost
import app.stashling.ui.kit.FirstNote
import app.stashling.ui.kit.Help
import app.stashling.ui.kit.HelpButton
import app.stashling.ui.kit.Hint
import app.stashling.ui.kit.Link
import app.stashling.ui.kit.Sheet
import app.stashling.ui.kit.Ic
import app.stashling.ui.kit.Icon
import app.stashling.ui.kit.Pic
import app.stashling.ui.kit.Round
import app.stashling.ui.kit.Section
import app.stashling.ui.kit.Segments
import app.stashling.ui.kit.T
import app.stashling.ui.kit.TopBar
import app.stashling.ui.kit.page
import app.stashling.work.fetchSoon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The StillCraft bot: deep links file a bug or an idea for this app, or follow its releases. */
object Community {
    private const val BOT = "https://t.me/ArcaneWhisperBot?start="
    const val SLUG = "stashling"
    const val BUG = "${BOT}bug_$SLUG"
    const val IDEA = "${BOT}wish_$SLUG"
    const val FOLLOW = "${BOT}f_$SLUG"
    const val CHAT = "https://t.me/+Q4gFEDk8O842OGVi"
    const val SUPPORT = "https://bigdevwhale.github.io/stillcraft/support/"
}

private enum class Out(val mime: String, val file: String) { HTML("text/html", "stashlings.html"), MD("text/markdown", "stashlings.md"), JSON("application/json", "stashlings.json") }

@Composable
fun MoreScreen(store: Store, w: World) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var wipe by remember { mutableStateOf(false) }
    var out by remember { mutableStateOf(Out.HTML) }
    fun open(url: String) = runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.act {
            Ui.toast = Toast(tr("Кладовички разбирают…", "The stashlings are sorting…"))
            val text = withContext(Dispatchers.IO) { runCatching { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull() }.orEmpty()
            val n = if (Port.isBackup(text)) Port.restore(store, text) else Port.bring(store, withContext(Dispatchers.Default) { Port.read(text) })
            fetchSoon(ctx)
            Ui.toast = Toast(if (n > 0) tr("Принесено: ", "Brought: ") + finds(n) else tr("Новых ссылок не нашлось", "No new links found"))
        }
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.act {
            val text = when (out) { Out.HTML -> Port.toHtml(w); Out.MD -> Port.toMarkdown(w); Out.JSON -> Port.toJson(store) }
            withContext(Dispatchers.IO) { ctx.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } }
            Ui.toast = Toast(tr("Сохранено", "Saved"))
        }
    }

    var sheet by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize().background(C.paper)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp)) {
            TopBar(tr("Ещё", "More"), right = { HelpButton(Help.more, size = 40.dp) }) { Ui.back() }
            Spacer(Modifier.height(6.dp))
            // one line per thing; details open from below
            Line(Ic.BUNDLE, tr("Узелки", "Bundles"), tr("Подборки, чтобы поделиться", "Picks to share")) { Ui.go(Screen.Bundles) }
            Line(Ic.ARCHIVE, tr("Овраг", "The ravine"), tr("Отпущенные находки: ", "Let-go finds: ") + w.ravine.size) { Ui.go(Screen.Ravine) }
            Line(Ic.IMPORT, tr("Принести закладки", "Bring bookmarks"), tr("Из браузера, Pocket, Raindrop, Telegram", "From a browser, Pocket, Raindrop, Telegram")) { importer.launch(arrayOf("*/*")) }
            Line(Ic.EXPORT, tr("Сохранить в файл", "Save to a file"), tr("Закладки, Markdown или копия", "Bookmarks, Markdown or a backup")) { sheet = "out" }
            Line(Ic.CHAT, tr("Связь с автором", "Get in touch"), tr("Ошибка, идея, новости, поддержка", "A bug, an idea, news, support")) { sheet = "talk" }
            Section(tr("Язык", "Language"))
            Segments(listOf("" to tr("Как в системе", "System"), "ru" to "Русский", "en" to "English"), currentLanguage()) { setLanguage(it) }
            Spacer(Modifier.weight(1f))
            Text(
                tr("Кладовички ${BuildConfig.VERSION_NAME} · всё хранится только на этом телефоне", "Stashlings ${BuildConfig.VERSION_NAME} · everything stays on this phone"),
                style = T.tiny, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
            Link(
                if (wipe) tr("Нажмите ещё раз: всё исчезнет", "Tap again: everything will be gone") else tr("Очистить всё", "Clear everything"),
                Modifier.align(Alignment.CenterHorizontally), color = C.rust,
            ) { if (!wipe) wipe = true else { wipe = false; scope.act { store.wipe() }; Ui.home() } }
            Spacer(Modifier.height(8.dp))
        }
        Sheet(sheet == "out", onClose = { sheet = "" }) {
            Text(tr("Сохранить в файл", "Save to a file"), style = T.title)
            Spacer(Modifier.height(8.dp))
            Line(null, tr("Закладки для браузера", "Browser bookmarks"), tr("По папке на категорию", "A folder per category")) { out = Out.HTML; sheet = ""; exporter.launch(out.file) }
            Line(null, "Markdown", tr("Списки ссылок для заметок", "Link lists for notes")) { out = Out.MD; sheet = ""; exporter.launch(out.file) }
            Line(null, tr("Полная копия", "Full backup"), tr("Чтобы перенести всё на другой телефон", "To move everything to another phone")) { out = Out.JSON; sheet = ""; exporter.launch(out.file) }
        }
        Sheet(sheet == "talk", onClose = { sheet = "" }) {
            Text(tr("Связь с автором", "Get in touch"), style = T.title)
            Spacer(Modifier.height(8.dp))
            Line(Ic.BUG, tr("Сообщить об ошибке", "Report a bug")) { open(Community.BUG) }
            Line(Ic.IDEA, tr("Предложить идею", "Suggest an idea")) { open(Community.IDEA) }
            Line(Ic.BELL, tr("Следить за обновлениями", "Follow updates")) { open(Community.FOLLOW) }
            Line(Ic.CHAT, tr("Чат StillCraft в Telegram", "StillCraft chat on Telegram")) { open(Community.CHAT) }
            Line(Ic.HEART, tr("Поддержать проект", "Support the project")) { open(Community.SUPPORT) }
        }
    }
}

@Composable
private fun Line(ic: Ic?, text: String, sub: String = "", onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 6.dp).heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).background(C.paper2.copy(alpha = 0.6f))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (ic != null) { Icon(ic, C.ink2, 22.dp); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f)) {
            Text(text, style = T.uiM)
            if (sub.isNotEmpty()) Text(sub, style = T.tiny)
        }
        Icon(Ic.RIGHT, C.faint, 18.dp)
    }
}

/** The ravine: what was let go, still here to bring back until it's forgotten for good. */
@Composable
fun RavineScreen(store: Store, w: World) {
    val scope = rememberCoroutineScope()
    var sure by remember { mutableStateOf(false) }
    val list = w.ravine
    Box(Modifier.fillMaxSize()) {
        Pic("bg_ravine", Modifier.fillMaxSize(), ContentScale.Crop)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 14.dp)) {
            TopBar(tr("Овраг", "The ravine"), tr("Отпущенное можно вернуть", "What was let go can come back"), right = { HelpButton(Help.ravine, size = 40.dp) }) { Ui.back() }
            Spacer(Modifier.height(8.dp))
            FirstNote(Help.ravine, store.prefs, Modifier.padding(bottom = 8.dp))
            Column(Modifier.weight(1f).fillMaxWidth().page().padding(horizontal = 8.dp)) {
                if (list.isEmpty()) Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Hint(tr("Здесь тихо. Отпущенные находки лежат тут, пока вы их не забудете насовсем.", "It's quiet here. Finds you let go lie here until you forget them for good."))
                } else LazyColumn(Modifier.fillMaxSize()) {
                    items(list, key = { it.id }) { f -> FindRow(f, w.now) { Ui.find = f.id } }
                }
            }
            if (list.isNotEmpty()) Ghost(
                if (sure) tr("Точно забыть ${finds(list.size)}?", "Forget ${finds(list.size)} for good?") else tr("Забыть всё в овраге", "Forget everything here"),
                Modifier.fillMaxWidth().padding(vertical = 10.dp), color = C.rust,
            ) { if (!sure) sure = true else { sure = false; scope.act { store.emptyRavine() } } }
            else Spacer(Modifier.height(10.dp))
        }
    }
}

/** Bundles: little picks of finds tied up to share with someone. */
@Composable
fun BundlesScreen(store: Store, w: World) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().background(C.paper).statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 16.dp)) {
        TopBar(tr("Узелки", "Bundles"), tr("Подборки, чтобы поделиться", "Picks to share"), right = { HelpButton(Help.bundles, size = 40.dp) }) { Ui.back() }
        Text(tr("Завяжите узелок – «Для мамы», «Отпуск в Грузии» – и кладите в него находки из их карточек.", "Tie a bundle – “For mum”, “Holiday in Georgia” – and put finds in it from their pages."), style = T.small)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Field(name, { name = it }, tr("Название узелка", "Bundle name"), Modifier.weight(1f)) {
                if (name.isNotBlank()) { val n = name; name = ""; scope.act { store.newBundle(n) } }
            }
            Spacer(Modifier.width(8.dp))
            Round(Ic.PLUS) { if (name.isNotBlank()) { val n = name; name = ""; scope.act { store.newBundle(n) } } }
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(w.bundles, key = { it.id }) { b ->
                Line(Ic.BUNDLE, b.name, finds(w.bundleFinds(b).size)) { Ui.go(Screen.Bundle(b.id)) }
            }
        }
    }
}

@Composable
fun BundleScreen(store: Store, w: World, id: Long) {
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    val b = w.bundles.firstOrNull { it.id == id }
    if (b == null) { if (w.loaded) Ui.back(); return }
    val list = w.bundleFinds(b)
    var sure by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(C.paper).statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp)) {
        TopBar(b.name, finds(list.size), right = {
            Round(Ic.SHARE) {
                shareText(ctx, b.name + "\n\n" + list.joinToString("\n\n") { f -> listOf(f.title, f.url).filter { it.isNotBlank() }.joinToString("\n") })
            }
        }) { Ui.back() }
        LazyColumn(Modifier.weight(1f)) {
            if (list.isEmpty()) item { Hint(tr("Пока пусто: откройте находку и нажмите «В узелок».", "Empty: open a find and tap “To a bundle”."), Modifier.fillMaxWidth().padding(top = 40.dp)) }
            items(list, key = { it.id }) { f ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FindRow(f, w.now, Modifier.weight(1f)) { Ui.find = f.id }
                    Round(Ic.CLOSE, size = 36.dp) { scope.act { store.bundle(b.id, f.id, false) } }
                }
            }
        }
        Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Ghost(if (sure) tr("Точно развязать?", "Untie it?") else tr("Развязать узелок", "Untie the bundle"), Modifier.weight(1f), color = C.rust) {
                if (!sure) sure = true else { scope.act { store.deleteBundle(b.id) }; Ui.back() }
            }
            if (list.isNotEmpty()) Btn(tr("Поделиться", "Share"), Modifier.weight(1f)) {
                shareText(ctx, b.name + "\n\n" + list.joinToString("\n\n") { f -> listOf(f.title, f.url).filter { it.isNotBlank() }.joinToString("\n") })
            }
        }
    }
}
