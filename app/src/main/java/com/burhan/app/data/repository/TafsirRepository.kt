package com.burhan.app.data.repository

import android.content.Context
import com.burhan.app.data.local.quran.QuranDatabase
import com.burhan.app.data.local.quran.TafsirCacheDao
import com.burhan.app.data.local.quran.TafsirCacheEntity
import com.burhan.app.domain.quran.TafsirEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TafsirRepository(private val context: Context) {
    private val database = QuranDatabase.getInstance(context)
    private val cacheDao: TafsirCacheDao = database.tafsirCacheDao()

    suspend fun getTafsir(surahId: Int, ayahId: Int): TafsirEntity? {
        val cached = cacheDao.getTafsir(ayahId)
        if (cached != null && isOnline()) {
            return TafsirEntity(
                surah = cached.surahId ?: surahId,
                ayah = cached.ayahId ?: ayahId,
                text = cached.tafsirText,
                source = cached.source ?: "تفسير ابن كثير"
            )
        }

        val apiUrl = "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@v1.2.1/tafsir/ar-tafsir-ibn-kathir/" + surahId + "/" + ayahId + ".json"

        return withContext(Dispatchers.IO) {
            try {
                val url = java.net.URL(apiUrl)
                val connection = url.openConnection() as java.net.HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                if (connection.responseCode == 200) {
                    val reader = java.io.BufferedReader(java.io.InputStreamReader(connection.inputStream))
                    val response = reader.readText()
                    reader.close()
                    connection.disconnect()

                    val tafsirJson = com.google.gson.Gson().fromJson(response, com.google.gson.JsonObject::class.java)
                    val text = tafsirJson.get("text")?.asString ?: ""
                    val source = tafsirJson.get("source")?.asString ?: "تفسير ابن كثير عبر spa5k/tafsir_api"

                    val tafsirEntity = TafsirEntity(
                        surah = surahId,
                        ayah = ayahId,
                        text = text,
                        source = source
                    )

                    cacheDao.insertTafsirCache(
                        TafsirCacheEntity(
                            ayahId = ayahId,
                            tafsirText = text,
                            source = source,
                            lastUpdated = System.currentTimeMillis()
                        )
                    )

                    tafsirEntity
                } else {
                    null
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    private fun isOnline(): Boolean {
        try {
            val address = java.net.InetAddress.getByName("cdn.jsdelivr.net")
            return !address.equals(java.net.InetAddress.getByName("0.0.0.0"))
        } catch (e: Exception) {
            return false
        }
    }
}
