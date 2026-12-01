package app.stashling.bridge

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import app.stashling.App
import app.stashling.BuildConfig
import app.stashling.data.Growth
import app.stashling.data.Lite
import app.stashling.data.Port
import app.stashling.data.Store
import app.stashling.data.World
import app.stashling.data.kindSet
import app.stashling.domain.Kind
import app.stashling.domain.Lang
import app.stashling.domain.Zoo
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId

/**
 * The bridge to Lingvale, the village where the pets of all the -ling apps live together.
 *
 * Lingvale asks through ContentResolver.call() and nobody else gets an answer: the caller must be Lingvale signed
 * with its release key (a debug or demo build also answers a Lingvale built with the same debug key).
 * Protocol v2, the same in every -ling app:
 *  - "hello"    → {v}
 *  - "snapshot" → {json}: the keepers, the creatures, days of saving and reading, the last week's events
 *  - "art"      → {bytes}: one picture from res/drawable-nodpi (pet_*, bg_*)
 *  - "backup"   (extras {fd}: a file open for writing) → {ok, name}: writes the same full backup the settings save
 *  - "restore"  (extras {fd}: a file open for reading) → {ok, error}: loads such a file, as the settings' import does
 *    (finds already here are kept, the rest are added); error is "newer" (a file from a newer version), "busy" or "bad"
 * Only "restore" changes anything here, and Lingvale asks the player before it calls it.
 */
class VillageProvider : ContentProvider() {
    override fun onCreate() = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val ctx = context ?: return null
        if (!trusted(ctx)) throw SecurityException("Only Lingvale may ask")
        return when (method) {
            "hello" -> Bundle().apply { putInt("v", VERSION) }
            "snapshot" -> Bundle().apply { putString("json", runBlocking { snapshot(store(ctx).now()) }.toString()) }
            "art" -> art(ctx, arg)
            "backup" -> backup(ctx, extras)
            "restore" -> restore(ctx, extras)
            else -> null
        }
    }

    @Suppress("DEPRECATION")
    private fun fd(extras: Bundle?): ParcelFileDescriptor? = extras?.getParcelable("fd")

    private fun backup(ctx: Context, extras: Bundle?): Bundle {
        val fd = fd(extras) ?: return Bundle().apply { putBoolean("ok", false) }
        val ok = runCatching {
            val text = runBlocking { Port.toJson(store(ctx)) }
            ParcelFileDescriptor.AutoCloseOutputStream(fd).use { it.write(text.toByteArray()) }
        }.onFailure { runCatching { fd.close() } }.isSuccess
        return Bundle().apply { putBoolean("ok", ok); putString("name", "stashlings.json") }
    }

    private fun restore(ctx: Context, extras: Bundle?): Bundle {
        val fd = fd(extras) ?: return Bundle().apply { putBoolean("ok", false); putString("error", "bad") }
        val error = try {
            val text = ParcelFileDescriptor.AutoCloseInputStream(fd).use { it.readBytes().toString(Charsets.UTF_8) }
            when {
                !Port.isBackup(text) -> "bad"
                JSONObject(text).optInt("version", 1) > BACKUP -> "newer"
                else -> { runBlocking { Port.restore(store(ctx), text) }; null }
            }
        } catch (e: Exception) {
            runCatching { fd.close() }; "bad"
        }
        return Bundle().apply { putBoolean("ok", error == null); if (error != null) putString("error", error) }
    }

    private fun trusted(ctx: Context): Boolean {
        val pkg = callingPackage ?: return false
        if (pkg != HUB && !pkg.startsWith("$HUB.")) return false
        val pm = ctx.packageManager
        if (HUB_CERTS.any { pm.hasSigningCertificate(pkg, it, PackageManager.CERT_INPUT_SHA256) }) return true
        return BuildConfig.DEBUG && pm.checkSignatures(pkg, ctx.packageName) == PackageManager.SIGNATURE_MATCH
    }

    private fun art(ctx: Context, name: String?): Bundle? {
        if (name == null || !ART.matches(name)) return null
        @Suppress("DiscouragedApi")
        val id = ctx.resources.getIdentifier(name, "drawable", ctx.packageName)
        if (id == 0) return null
        return Bundle().apply { putByteArray("bytes", ctx.resources.openRawResource(id).use { it.readBytes() }) }
    }

    /** The provider can be asked before the application has finished starting; wait for it a little. */
    private fun store(ctx: Context): Store {
        repeat(100) {
            runCatching { return (ctx.applicationContext as App).store.also { runBlocking { it.ensureKeepers() } } }
            Thread.sleep(30)
        }
        error("not ready")
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0

    companion object {
        const val VERSION = 2
        /** The version of Port.toJson's file this build reads. */
        private const val BACKUP = 1
        const val HUB = "app.lingvale"
        /** SHA-256 of Lingvale's certificates: our release key (GitHub) and the key Google Play signs it with. */
        private val HUB_CERTS = listOf(
            hex("CEF40A1786896D829CFA53115693AC9A53FC0349EAB84BAF64EFA648592D1ABF"),
            hex("6C264B7D86407B8DD761F54A065D5EE47815209358E9A7D448737E0AE1535752"),
        )
        private val ART = Regex("""pet_[a-z]+_[0-5]|bg_[a-z_]+""")
        private const val DAY = 86_400_000L
        private fun hex(s: String) = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }

        /** The village counts 0 egg, 1 baby, 2 youngster, 3 grown, 4 master; here 0 young, 1 grown, 2 old and wise. */
        fun villageStage(stage: Int) = when (stage) { 0 -> 1; 1 -> 3; else -> 4 }

        private fun day(t: Long) = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
        private fun title(f: Lite) = f.title.ifBlank { f.host }.ifBlank { Kind.of(f.kind).oneRu }

        /**
         * Everything Lingvale shows of the glade: the keepers (grown by the finds of theirs ever opened, asleep under a heap),
         * the days finds were saved and opened, the last week. The three keepers with the most opened finds walk in the village.
         */
        fun snapshot(w: World): JSONObject {
            val today = day(w.now)
            val polished = w.keepers.associate { k -> k.id to w.byKeeper[k.id].orEmpty().count { it.opened > 0 } }
            val team = w.keepers.sortedWith(compareByDescending<app.stashling.data.Keeper> { polished[it.id] ?: 0 }.thenBy { it.pos }).take(3).map { it.id }
            val petsJson = JSONArray()
            for (k in w.keepers) {
                val p = polished[k.id] ?: 0
                val stage = Growth.stage(p)
                val next = Growth.nextAt(stage)
                val from = when (stage) { 0 -> 0; 1 -> Growth.nextAt(0); else -> Growth.nextAt(1) }
                val asleep = Growth.asleep(w.keptBy(k).count { it.opened == 0L })
                val s = Zoo.of(k.species)
                petsJson.put(JSONObject()
                    .put("id", k.id).put("species", s.id).put("name", s.nick)
                    .put("stage", villageStage(stage)).put("progress", if (next == 0) 1.0 else (p - from).toDouble() / (next - from))
                    .put("slot", team.indexOf(k.id)).put("shiny", s.id == "dragon")
                    .put("frame", if (asleep) 4 else stage)
                    .put("found", k.created).put("hatched", k.created))
            }
            val speciesJson = JSONArray()
            Zoo.all.forEach { s ->
                val guest = s.kind == null && s.id != "dragon"
                val (ru, en) = when {
                    s.kind != null -> "${s.nickRu} хранит: ${s.kind.ru.lowercase()}" to "${s.nickEn} keeps ${s.kind.en.lowercase()}"
                    s.id == "dragon" -> "${s.nickRu} хранит сокровища на своём золоте" to "${s.nickEn} keeps the treasures on his gold"
                    else -> "${s.nickRu} приходит на поляну за добрые дела и хранит ваши собственные собрания" to
                        "${s.nickEn} comes to the glade for good deeds and keeps collections of your own"
                }
                speciesJson.put(JSONObject().put("id", s.id).put("ru", s.nameRu).put("en", s.nameEn).put("color", COLORS[s.id] ?: "#6B7F3A")
                    .put("aboutRu", ru).put("aboutEn", en).put("rare", guest))
            }
            // a day counts the finds saved and the finds opened; the minutes are those of the texts opened
            val n = HashMap<Long, Int>(); val min = HashMap<Long, Int>()
            for (f in w.finds.values) {
                if (f.saved > 0) day(f.saved).let { n[it] = (n[it] ?: 0) + 1 }
                if (f.opened > 0) day(f.opened).let { n[it] = (n[it] ?: 0) + 1; min[it] = (min[it] ?: 0) + f.minutes }
            }
            val daysJson = JSONArray()
            n.toSortedMap().forEach { (d, c) -> if (d > today - 400) daysJson.put(JSONObject().put("d", d).put("n", c).put("min", min[d] ?: 0)) }
            val eventsJson = JSONArray()
            val since = w.now - 8 * DAY
            val events = w.finds.values.flatMap { f ->
                listOfNotNull(
                    if (f.saved > since) Triple(f.saved, 0, f to true) else null,
                    if (f.opened > since) Triple(f.opened, f.minutes, f to false) else null,
                )
            }.sortedBy { it.first }
            for ((at, m, x) in events) {
                val (f, saved) = x
                val t = title(f)
                eventsJson.put(JSONObject().put("at", at).put("min", m)
                    .put("ru", (if (saved) "Сохранено: " else "Открыто: ") + t).put("en", (if (saved) "Saved: " else "Opened: ") + t))
            }
            return JSONObject()
                .put("v", VERSION).put("app", "stashling").put("version", BuildConfig.VERSION_NAME)
                .put("ru", Lang.ru).put("scene", "bg_lair")
                .put("pets", petsJson).put("species", speciesJson).put("days", daysJson).put("events", eventsJson)
        }

        /** A colour for each creature, for its name in the village. */
        private val COLORS = mapOf(
            "worm" to "#B07A4F", "owl" to "#7A6A9E", "hedgehog" to "#9C6B3C", "fox" to "#C8693A", "magpie" to "#3E5A7A",
            "cricket" to "#6F8F3A", "mouse" to "#8C7F72", "mole" to "#5C4A3E", "moth" to "#B59A5A", "spider" to "#6A5A7A",
            "dragon" to "#C49A2E", "squirrel" to "#B8622E", "raven" to "#3A3E4A", "frog" to "#5E9A4A", "badger" to "#5A5A5A",
            "otter" to "#7A5A3E", "snail" to "#A88A5A", "bat" to "#4E3E5A", "hare" to "#A8957A", "raccoon" to "#6E6A66",
            "beaver" to "#8A5A34", "salamander" to "#C8553D", "turtle" to "#5E7A4E",
        )
    }
}
