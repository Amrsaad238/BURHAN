package com.burhan.quran.data

import android.content.Context
import org.json.*

data class Sura(val name: String, val count: Int, val meccan: Boolean)
data class Ref(val s: Int, val a: Int)
data class Meta(val suras: List<Sura>, val juz: List<Ref>, val quarters: List<Ref>, val pages: List<Ref>) {
    fun page(s: Int, a: Int) = pages.indexOfLast { it.s < s || (it.s == s && it.a <= a) } + 1
    fun juzOf(s: Int, a: Int) = juz.indexOfLast { it.s < s || (it.s == s && it.a <= a) } + 1
}

/** null when meta.json is absent or invalid; nothing is guessed. */
fun loadMeta(c: Context): Meta? = runCatching {
    val j = JSONObject(c.assets.open("quran/meta.json").bufferedReader().use { it.readText() })
    fun refs(k: String) = j.getJSONArray(k).let { l ->
        List(l.length()) { l.getJSONArray(it).run { Ref(getInt(0), getInt(1)) } }
    }
    val s = j.getJSONArray("suras")
    Meta(List(s.length()) { s.getJSONObject(it).run { Sura(getString("n"), getInt("c"), getBoolean("m")) } },
        refs("juz"), refs("quarters"), refs("pages")).also { require(it.suras.size == 114) }
}.getOrNull()
