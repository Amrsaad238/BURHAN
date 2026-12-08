package com.burhan.app.data.repository

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import com.burhan.app.data.local.quran.*
import com.burhan.app.utils.ArabicNormalizer
import com.google.gson.Gson
import com.google.gson.stream.JsonReader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.InputStreamReader

sealed interface QuranLoadState {
    object Loading : QuranLoadState
    object Ready : QuranLoadState
    data class Failed(val message: String) : QuranLoadState
}

// Gson بيتخطى الـ constructor، فالحقول هنا nullable ونتحقق منها يدويًا
private data class SurahJson(val id: Int?, val name: String?, val revelationType: String?, val ayahCount: Int?)
private data class AyahJson(
    val id: Int?, val surahId: Int?, val ayahNumber: Int?, val text: String?,
    val juz: Int?, val hizb: Int?, val sajda: Boolean?
)
private data class TafsirJson(val ayahId: Int?, val text: String?, val source: String?)

private fun SurahJson.toEntity() = SurahEntity(
    id = requireNotNull(id) { "surahs.json: id مفقود" },
    name = requireNotNull(name?.takeIf { it.isNotBlank() }) { "surahs.json: name مفقود للسورة $id" },
    revelationType = revelationType.orEmpty(),
    ayahCount = requireNotNull(ayahCount) { "surahs.json: ayahCount مفقود للسورة $id" }
)

private fun AyahJson.toEntity(): AyahEntity {
    val ayahText = requireNotNull(text?.takeIf { it.isNotBlank() }) { "ayahs.json: text مفقود للآية $id" }
    return AyahEntity(
        id = requireNotNull(id) { "ayahs.json: id مفقود" },
        surahId = requireNotNull(surahId) { "ayahs.json: surahId مفقود للآية $id" },
        ayahNumber = requireNotNull(ayahNumber) { "ayahs.json: ayahNumber مفقود للآية $id" },
        text = ayahText,
        normalizedText = ArabicNormalizer.normalize(ayahText),
        juz = juz ?: 0,
        hizb = hizb ?: 0,
        sajda = sajda ?: false
    )
}

private fun TafsirJson.toEntityOrNull(): TafsirEntity? {
    val tafsirText = text?.takeIf { it.isNotBlank() } ?: return null
    val id = ayahId ?: return null
    return TafsirEntity(
        ayahId = id,
        text = tafsirText,
        source = source?.takeIf { it.isNotBlank() } ?: DEFAULT_TAFSIR_SOURCE
    )
}

class QuranRepository(private val db: QuranDatabase) {
    private val dao = db.quranDao()
    private val gson = Gson()

    private val _loadState = MutableStateFlow<QuranLoadState>(QuranLoadState.Loading)
    val loadState: StateFlow<QuranLoadState> = _loadState

    /** بتتنفذ مرة واحدة. لو فشلت، مفيش حاجة بتتحفظ، وبتتعاد في المرة الجاية. */
    suspend fun populateIfEmpty(context: Context) = withContext(Dispatchers.IO) {
        _loadState.value = QuranLoadState.Loading
        try {
            if (dao.getMeta(KEY_DATA_LOADED) == DATA_VERSION) {
                _loadState.value = QuranLoadState.Ready
                return@withContext
            }

            db.withTransaction {
                readJsonArrayInBatches<SurahJson>(context, "surahs.json") { batch ->
                    dao.insertSurahs(batch.map { it.toEntity() })
                }
                readJsonArrayInBatches<AyahJson>(context, "ayahs.json") { batch ->
                    dao.insertAyahs(batch.map { it.toEntity() })
                }
                readJsonArrayInBatches<TafsirJson>(context, "tafsir.json") { batch ->
                    dao.insertTafsir(batch.mapNotNull { it.toEntityOrNull() })
                }

                check(dao.getSurahCount() == EXPECTED_SURAHS) { "عدد السور غير صحيح" }
                check(dao.getAyahCount() == EXPECTED_AYAHS) { "عدد الآيات غير صحيح" }

                // علامة "تم" في الآخر، جوه نفس الـ transaction
                dao.upsertMeta(QuranMetaEntity(KEY_DATA_LOADED, DATA_VERSION))
            }
            _loadState.value = QuranLoadState.Ready
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "فشل تحميل بيانات القرآن", e)
            _loadState.value = QuranLoadState.Failed(e.message ?: e.javaClass.simpleName)
        }
    }

    private suspend inline fun <reified T : Any> readJsonArrayInBatches(
        context: Context,
        fileName: String,
        onBatch: suspend (List<T>) -> Unit
    ) {
        context.assets.open(fileName).use { stream ->
            JsonReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                val batch = ArrayList<T>(BATCH_SIZE)
                reader.beginArray()
                while (reader.hasNext()) {
                    batch.add(gson.fromJson(reader, T::class.java))
                    if (batch.size >= BATCH_SIZE) {
                        onBatch(batch.toList())
                        batch.clear()
                    }
                }
                reader.endArray()
                if (batch.isNotEmpty()) onBatch(batch.toList())
            }
        }
    }

    fun getSurahs() = dao.getAllSurahs()
    fun getSurah(surahId: Int) = dao.getSurah(surahId)
    fun getAyahs(surahId: Int) = dao.getAyahsBySurah(surahId)
    suspend fun getTafsir(ayahId: Int) = dao.getTafsir(ayahId)

    suspend fun searchAyahs(query: String): List<AyahEntity> {
        val normalized = ArabicNormalizer.normalize(query)
        if (normalized.isEmpty()) return emptyList()
        return dao.searchAyahs(normalized)
    }

    fun getBookmarks(userId: String) = dao.getUserBookmarks(userId)
    suspend fun addBookmark(userId: String, surahId: Int, ayahNumber: Int) {
        dao.insertBookmark(UserBookmarkEntity(userId = userId, surahId = surahId, ayahNumber = ayahNumber))
    }
    suspend fun removeBookmark(bookmarkId: Long) = dao.deleteBookmark(bookmarkId)

    fun getReadingProgress(userId: String) = dao.getReadingProgress(userId)
    suspend fun getReadingProgressOnce(userId: String) = dao.getReadingProgressOnce(userId)

    /** بتحفظ الموضع بس، ومبتلمسش القارئ. */
    suspend fun saveReadingPosition(userId: String, surahId: Int, ayahNumber: Int) {
        db.withTransaction {
            dao.insertProgressIfAbsent(UserQuranProgressEntity(userId, surahId, ayahNumber))
            dao.updatePosition(userId, surahId, ayahNumber, System.currentTimeMillis())
        }
    }

    /** بتحفظ القارئ + الآية الحالية، في استعلامين منفصلين. */
    suspend fun updateReciter(userId: String, surahId: Int, ayahNumber: Int, reciterId: String) {
        db.withTransaction {
            dao.insertProgressIfAbsent(UserQuranProgressEntity(userId, surahId, ayahNumber, reciterId))
            dao.updatePosition(userId, surahId, ayahNumber, System.currentTimeMillis())
            dao.updateReciterOnly(userId, reciterId)
        }
    }

    fun getKhatmaPlan(userId: String) = dao.getKhatmaPlan(userId)
    suspend fun saveKhatmaPlan(plan: UserKhatmaPlanEntity) = dao.updateKhatmaPlan(plan)

    private companion object {
        const val TAG = "QuranRepository"
        const val KEY_DATA_LOADED = "data_loaded"
        const val DATA_VERSION = "1"
        const val BATCH_SIZE = 500
        const val EXPECTED_SURAHS = 114
        const val EXPECTED_AYAHS = 6236
    }
}
