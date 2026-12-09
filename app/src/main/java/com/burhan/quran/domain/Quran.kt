package com.burhan.quran.domain

data class Ayah(val s: Int, val a: Int, val t: String, val b: String? = null)

object Integrity {
    fun check(l: List<Ayah>) {
        require(l.size == 6236) { "ayah count ${l.size}" }
        var s = 0; var a = 0
        l.forEach {
            require((it.s == s && it.a == a + 1) || (it.s == s + 1 && it.a == 1)) { "order ${it.s}:${it.a}" }
            require(it.t.isNotBlank()); s = it.s; a = it.a
        }
        require(s == 114)
    }
}

object Search {
    private val marks = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640\\uFEFF]")
    fun normalize(t: String) = t.replace(marks, "")
        .replace(Regex("[أإآٱ]"), "ا").replace('ى', 'ي').replace('ة', 'ه')
        .replace(Regex("\\s+"), " ")
    /** Two spellings: dagger alif dropped (هذا، موسى) and expanded (الصلاة). */
    fun index(t: String) = listOf(
        normalize(t),
        normalize(t.replace(Regex("و\\u064E?\\u0670(?=ة)"), "ا").replace('\u0670', 'ا'))
    )
    fun find(all: List<Ayah>, q: String): List<Ayah> {
        val n = normalize(q.trim()); if (n.isEmpty()) return emptyList()
        return all.filter { x -> index(x.t).any { n in it } }
    }
}
