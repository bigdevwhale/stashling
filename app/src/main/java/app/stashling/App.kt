package app.stashling

import android.app.Application
import android.content.Context
import app.stashling.data.Db
import app.stashling.data.Prefs
import app.stashling.data.Store
import app.stashling.domain.Lang
import app.stashling.work.scheduleChecks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class App : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    lateinit var store: Store
        private set

    override fun onCreate() {
        super.onCreate()
        Lang.ru = resources.configuration.locales[0].language == "ru"
        store = Store(this, Db.open(this), Prefs(this), scope)
        scope.launch { store.ensureKeepers() }
        if (!BuildConfig.DEMO) scheduleChecks(this)
    }
}

val Context.app: App get() = applicationContext as App
val Context.store: Store get() = app.store
