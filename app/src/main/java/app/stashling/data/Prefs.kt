package app.stashling.data

import android.content.Context
import android.content.SharedPreferences

/** Small things to remember: deeds for the guests, the morning visit, what was already shown. */
class Prefs(ctx: Context?) {
    private val sp: SharedPreferences? = ctx?.getSharedPreferences("stashling", Context.MODE_PRIVATE)
    private val mem = HashMap<String, Any>()

    private fun getS(k: String, d: String) = sp?.getString(k, d) ?: (mem[k] as? String ?: d)
    private fun putS(k: String, v: String) { sp?.edit()?.putString(k, v)?.apply() ?: mem.put(k, v) }
    private fun getL(k: String, d: Long) = sp?.getLong(k, d) ?: (mem[k] as? Long ?: d)
    private fun putL(k: String, v: Long) { sp?.edit()?.putLong(k, v)?.apply() ?: mem.put(k, v) }
    private fun getSet(k: String): Set<String> = sp?.getStringSet(k, emptySet())?.toSet() ?: (mem[k] as? Set<String> ?: emptySet())
    private fun putSet(k: String, v: Set<String>) { sp?.edit()?.putStringSet(k, v)?.apply() ?: mem.put(k, v) }

    /** Deeds done once (Guests.Deed names). */
    var deeds: Set<String>
        get() = getSet("deeds")
        set(v) = putSet("deeds", v)
    fun did(d: String) { if (d !in deeds) deeds = deeds + d }

    /** Days (epoch days) when something was opened, the last few weeks. */
    var openDays: Set<String>
        get() = getSet("openDays")
        set(v) = putSet("openDays", v)

    var nightOpens: Long
        get() = getL("nightOpens", 0)
        set(v) = putL("nightOpens", v)

    /** Guests whose arrival the owner has already seen. */
    var greeted: Set<String>
        get() = getSet("greeted")
        set(v) = putSet("greeted", v)

    /** The morning visit: the day and whether it's dealt with. */
    var morningDay: Long
        get() = getL("morningDay", -1)
        set(v) = putL("morningDay", v)
    var morningDone: Long
        get() = getL("morningDone", -1)
        set(v) = putL("morningDone", v)

    /** The last link offered from the clipboard, so it's offered once. */
    var clip: String
        get() = getS("clip", "")
        set(v) = putS("clip", v)

    /** Hints already shown. */
    var hints: Set<String>
        get() = getSet("hints")
        set(v) = putSet("hints", v)
    fun hinted(h: String) { if (h !in hints) hints = hints + h }

    var lastFair: Long
        get() = getL("lastFair", 0)
        set(v) = putL("lastFair", v)

    fun wipe() { sp?.edit()?.clear()?.apply(); mem.clear() }
}
