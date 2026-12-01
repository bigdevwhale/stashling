package app.stashling

import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import app.stashling.data.Demo
import app.stashling.domain.Lang
import app.stashling.domain.Links
import app.stashling.ui.Root
import app.stashling.ui.Screen
import app.stashling.ui.Ui
import app.stashling.ui.kit.Help
import app.stashling.ui.glade.Offers
import app.stashling.ui.kit.StashTheme
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (BuildConfig.DEMO && BuildConfig.DEMO_LANG.isNotEmpty() && AppCompatDelegate.getApplicationLocales().toLanguageTags() != BuildConfig.DEMO_LANG) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(BuildConfig.DEMO_LANG)); return
        }
        Lang.ru = resources.configuration.locales[0].language == "ru"
        if (BuildConfig.DEMO) lifecycleScope.launch { Demo.seedIfEmpty(store) }
        val t = android.graphics.Color.TRANSPARENT
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(t), navigationBarStyle = SystemBarStyle.dark(t))
        setContent { StashTheme { Root(store) } }
        if (BuildConfig.DEMO) lifecycleScope.launch { openDemo(intent.getStringExtra("open")) }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        if (BuildConfig.DEMO) lifecycleScope.launch { openDemo(intent.getStringExtra("open")) }
    }

    /** Demo builds only: `--es open lair:0|find:3|read|search:<q>|fair|guests|keeper|more|ravine|bundles|bundle|add|move|help:<page>` for screenshots. */
    private suspend fun openDemo(what: String?) {
        if (what == null) return
        kotlinx.coroutines.delay(1500)
        val w = store.now()
        val arg = what.substringAfter(':', "")
        Ui.reset()
        Help.open = null
        val U = Ui
                val article = w.finds.values.firstOrNull { it.minutes == 18 } ?: w.finds.values.first()
        when (what.substringBefore(':')) {
            "lair" -> U.go(Screen.Lair(w.keepers[arg.toIntOrNull() ?: 0].id))
            "find" -> { U.go(Screen.Lair(w.keepers[0].id)); U.find = article.id }
            "read" -> U.go(Screen.Read(article.id))
            "search" -> { U.query = arg; U.go(Screen.Search) }
            "fair" -> U.go(Screen.Fair)
            "guests" -> U.go(Screen.Guests)
            "keeper" -> U.go(Screen.KeeperEdit(0, "raven"))
            "more" -> U.go(Screen.More)
            "ravine" -> { U.go(Screen.More); U.go(Screen.Ravine) }
            "bundles" -> { U.go(Screen.More); U.go(Screen.Bundles) }
            "bundle" -> { U.go(Screen.More); U.go(Screen.Bundles); U.go(Screen.Bundle(w.bundles.first().id)) }
            "add" -> U.adding = true
            "move" -> U.moving = article.id to w.keepers[0].id
            "help" -> Help.open = when (arg) { "find" -> Help.find; else -> Help.glade }
        }
    }

    /** A link copied in another app is offered once, when the app comes to the front. */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus || BuildConfig.SHOTS) return
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val desc = cm.primaryClipDescription ?: return
        if (!desc.hasMimeType("text/*")) return
        val text = runCatching { cm.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString() }.getOrNull() ?: return
        val url = Links.first(text) ?: return
        if (url == store.prefs.clip) return
        lifecycleScope.launch {
            if (store.dao.byNorm(Links.norm(url)) != null) store.prefs.clip = url else Offers.clip = url
        }
    }
}

/** Switches the app language: "" follows the phone, "ru" or "en" pins it. */
fun setLanguage(tag: String) = AppCompatDelegate.setApplicationLocales(if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag))
fun currentLanguage(): String = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-')
