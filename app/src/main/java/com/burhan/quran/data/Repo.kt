package com.burhan.quran.data

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.burhan.quran.domain.*
import org.json.JSONArray
import java.security.MessageDigest

class QuranText(private val c: Context) {
    fun load(): List<Ayah> {
        val bytes = c.assets.open("quran/ayahs.json").use { it.readBytes() }
        val hash = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        require(hash == "1bf046404862c616374307757e898deabdd11c4ebe36f5070c0809f45c42a47b") { "text changed" }
        val j = JSONArray(String(bytes, Charsets.UTF_8))
        return List(j.length()) { j.getJSONObject(it).run { Ayah(getInt("s"), getInt("a"), getString("t"), if (has("b")) getString("b") else null) } }
            .also(Integrity::check)
    }
}

@Entity(tableName = "position") data class Position(@PrimaryKey val accountId: String, val s: Int, val a: Int)
@Entity(tableName = "bookmark") data class Bookmark(
    @PrimaryKey(autoGenerate = true) val id: Long = 0, val accountId: String, val s: Int, val a: Int, val name: String)
@Entity(tableName = "note", primaryKeys = ["accountId", "s", "a"])
data class Note(val accountId: String, val s: Int, val a: Int, val text: String, val category: String?)

@Entity(tableName = "memo", primaryKeys = ["accountId", "s", "a"])
data class Memo(val accountId: String, val s: Int, val a: Int, val status: String)

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) = db.execSQL(
        "CREATE TABLE IF NOT EXISTS `memo` (`accountId` TEXT NOT NULL, `s` INTEGER NOT NULL, `a` INTEGER NOT NULL, `status` TEXT NOT NULL, PRIMARY KEY(`accountId`, `s`, `a`))")
}

@Dao interface QuranDao {
    @Query("SELECT * FROM memo WHERE accountId=:u AND s=:s") suspend fun memos(u: String, s: Int): List<Memo>
    @Upsert suspend fun save(m: Memo)
    @Query("SELECT * FROM position WHERE accountId=:u") suspend fun position(u: String): Position?
    @Upsert suspend fun save(p: Position)
    @Query("SELECT * FROM bookmark WHERE accountId=:u ORDER BY id DESC") suspend fun bookmarks(u: String): List<Bookmark>
    @Upsert suspend fun save(b: Bookmark)
    @Query("DELETE FROM bookmark WHERE accountId=:u AND id=:id") suspend fun deleteBookmark(u: String, id: Long)
    @Query("SELECT * FROM note WHERE accountId=:u") suspend fun notes(u: String): List<Note>
    @Upsert suspend fun save(n: Note)
    @Query("DELETE FROM note WHERE accountId=:u AND s=:s AND a=:a") suspend fun deleteNote(u: String, s: Int, a: Int)
}

@Database(entities = [Position::class, Bookmark::class, Note::class, Memo::class], version = 2, exportSchema = false)
abstract class QuranDb : RoomDatabase() {
    abstract fun dao(): QuranDao
    companion object {
        @Volatile private var i: QuranDb? = null
        fun get(c: Context) = i ?: synchronized(this) {
            i ?: Room.databaseBuilder(c.applicationContext, QuranDb::class.java, "burhan_quran.db").addMigrations(MIGRATION_1_2).build().also { i = it }
        }
    }
}
