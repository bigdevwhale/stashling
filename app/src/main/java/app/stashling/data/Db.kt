package app.stashling.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** One saved thing: a link, a note or a picture. */
@Entity(tableName = "finds", indices = [Index("norm")])
data class Find(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String = "",
    /** The link in one spelling, for catching a second save (Links.norm). */
    val norm: String = "",
    val title: String = "",
    /** The page's own short description. */
    val summary: String = "",
    /** The readable text of the page (or the whole note), kept so the find outlives its site. */
    val text: String = "",
    /** The owner's own words about it. */
    val note: String = "",
    val host: String = "",
    val kind: String = "ARTICLE",
    /** Runes (tags), lower case, space separated. */
    val runes: String = "",
    /** A picture saved with it: a file in files/pics. */
    val pic: String = "",
    /** Reading time of the text, minutes. */
    val minutes: Int = 0,
    val saved: Long = 0,
    /** When it was last opened (0 – never: it gathers dust). */
    val opened: Long = 0,
    val opens: Int = 0,
    /** When it was let go into the ravine (0 – it's kept). */
    val gone: Long = 0,
    /** The link no longer answers: it turned to stone, the text is still here. */
    val lost: Boolean = false,
    val checked: Long = 0,
    /** 0 – the page isn't read yet, 1 – read, 2 – couldn't be read. */
    val fetched: Int = 0,
    /** Paragraphs of the text marked in the reader («sparkles»), comma separated. */
    val sparkles: String = "",
)

/** A creature on the glade and its collection. */
@Entity(tableName = "keepers")
data class Keeper(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val species: String,
    /** The collection's name; empty – the kind's own name. */
    val name: String = "",
    /** The kinds it takes on its own, comma separated (the dragon and guests: none). */
    val kinds: String = "",
    val pos: Int = 0,
    val created: Long = 0,
)

/** Which keeper holds which find: a find may be held by two. */
@Entity(tableName = "holds", primaryKeys = ["findId", "keeperId"], indices = [Index("keeperId")])
data class Hold(val findId: Long, val keeperId: Long)

/** A lesson: finds from this site went to this keeper [n] times by hand. */
@Entity(tableName = "rules", primaryKeys = ["host", "keeperId"])
data class Rule(val host: String, val keeperId: Long, val n: Int)

/** A bundle of finds tied up to share. */
@Entity(tableName = "bundles")
data class Bundle(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val created: Long)

@Entity(tableName = "bundle_items", primaryKeys = ["bundleId", "findId"])
data class BundleItem(val bundleId: Long, val findId: Long, val pos: Int)

/** The search index: stems of a find's words (Stem.line), kept by hand next to the find. */
@Fts4
@Entity(tableName = "finds_fts")
data class FindFts(
    @PrimaryKey @ColumnInfo(name = "rowid") val rowid: Long,
    val words: String,
)

/** A find without its long text, for lists. */
data class Lite(
    val id: Long, val url: String, val title: String, val summary: String, val note: String, val host: String,
    val kind: String, val runes: String, val pic: String, val minutes: Int, val saved: Long, val opened: Long,
    val opens: Int, val gone: Long, val lost: Boolean, val fetched: Int,
) {
    val hasText get() = minutes > 0
}

@Dao
interface Dao_ {
    @Query("SELECT id, url, title, summary, note, host, kind, runes, pic, minutes, saved, opened, opens, gone, lost, fetched FROM finds")
    fun lites(): Flow<List<Lite>>

    @Query("SELECT * FROM finds WHERE id = :id")
    suspend fun find(id: Long): Find?

    @Query("SELECT * FROM finds WHERE id = :id")
    fun findFlow(id: Long): Flow<Find?>

    @Query("SELECT * FROM finds WHERE norm = :norm AND norm != '' LIMIT 1")
    suspend fun byNorm(norm: String): Find?

    @Query("SELECT * FROM finds")
    suspend fun allFinds(): List<Find>

    @Insert suspend fun insert(f: Find): Long
    @Update suspend fun update(f: Find)
    @Query("DELETE FROM finds WHERE id = :id") suspend fun deleteFind(id: Long)

    @Query("SELECT id FROM finds WHERE fetched = 0 AND url != '' ORDER BY saved DESC LIMIT :n")
    suspend fun unfetched(n: Int): List<Long>

    @Query("SELECT id FROM finds WHERE url != '' AND gone = 0 AND saved < :before AND checked < :before ORDER BY checked LIMIT :n")
    suspend fun toCheck(before: Long, n: Int): List<Long>

    @Query("SELECT * FROM keepers ORDER BY pos")
    fun keepers(): Flow<List<Keeper>>

    @Query("SELECT * FROM keepers ORDER BY pos")
    suspend fun keepersNow(): List<Keeper>

    @Insert suspend fun insert(k: Keeper): Long
    @Update suspend fun update(k: Keeper)
    @Query("DELETE FROM keepers WHERE id = :id") suspend fun deleteKeeper(id: Long)

    @Query("SELECT * FROM holds") fun holds(): Flow<List<Hold>>
    @Query("SELECT * FROM holds WHERE findId = :findId") suspend fun holdsOf(findId: Long): List<Hold>
    @Query("SELECT * FROM holds WHERE keeperId = :keeperId") suspend fun heldBy(keeperId: Long): List<Hold>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun hold(h: Hold)
    @Query("DELETE FROM holds WHERE findId = :findId AND keeperId = :keeperId") suspend fun unhold(findId: Long, keeperId: Long)
    @Query("DELETE FROM holds WHERE findId = :findId") suspend fun unholdAll(findId: Long)
    @Query("DELETE FROM holds WHERE keeperId = :keeperId") suspend fun dropKeeperHolds(keeperId: Long)

    @Query("SELECT * FROM rules WHERE host = :host ORDER BY n DESC") suspend fun rules(host: String): List<Rule>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun rule(r: Rule)
    @Query("DELETE FROM rules WHERE keeperId = :keeperId") suspend fun dropRules(keeperId: Long)

    @Query("SELECT * FROM bundles ORDER BY created DESC") fun bundles(): Flow<List<Bundle>>
    @Query("SELECT * FROM bundle_items ORDER BY pos") fun bundleItems(): Flow<List<BundleItem>>
    @Insert suspend fun insert(b: Bundle): Long
    @Update suspend fun update(b: Bundle)
    @Query("DELETE FROM bundles WHERE id = :id") suspend fun deleteBundle(id: Long)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(i: BundleItem)
    @Query("DELETE FROM bundle_items WHERE bundleId = :bundleId AND findId = :findId") suspend fun unbundle(bundleId: Long, findId: Long)
    @Query("DELETE FROM bundle_items WHERE bundleId = :bundleId") suspend fun clearBundle(bundleId: Long)
    @Query("DELETE FROM bundle_items WHERE findId = :findId") suspend fun unbundleAll(findId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun index(f: FindFts)
    @Query("DELETE FROM finds_fts WHERE rowid = :id") suspend fun unindex(id: Long)
    @Query("SELECT rowid FROM finds_fts WHERE finds_fts MATCH :q") suspend fun match(q: String): List<Long>

    @Query("DELETE FROM finds") suspend fun wipeFinds()
    @Query("DELETE FROM finds_fts") suspend fun wipeIndex()
    @Query("DELETE FROM holds") suspend fun wipeHolds()
    @Query("DELETE FROM rules") suspend fun wipeRules()
    @Query("DELETE FROM bundles") suspend fun wipeBundles()
    @Query("DELETE FROM bundle_items") suspend fun wipeBundleItems()
    @Query("DELETE FROM keepers") suspend fun wipeKeepers()
}

@Database(entities = [Find::class, Keeper::class, Hold::class, Rule::class, Bundle::class, BundleItem::class, FindFts::class], version = 1, exportSchema = true)
abstract class Db : RoomDatabase() {
    abstract fun dao(): Dao_

    companion object {
        const val NAME = "stashling.db"
        fun open(ctx: Context, memory: Boolean = false): Db =
            (if (memory) Room.inMemoryDatabaseBuilder(ctx, Db::class.java).allowMainThreadQueries()
            else Room.databaseBuilder(ctx, Db::class.java, NAME)).build()
    }
}
