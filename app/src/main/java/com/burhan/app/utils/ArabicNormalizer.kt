package com.burhan.app.utils

object ArabicNormalizer {
    private const val BASMALA_NORMALIZED = "بسم الله الرحمن الرحيم"
    private val WHITESPACE = Regex("\\s+")

    fun normalize(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            when (ch.code) {
                in 0x064B..0x065F -> Unit   // التشكيل
                0x0670 -> Unit              // الألف الخنجرية
                in 0x06D6..0x06ED -> Unit   // علامات الوقف والعلامات القرآنية
                0x0640 -> Unit              // التطويل
                0x0671, 0x0622, 0x0623, 0x0625 -> sb.append('\u0627') // ٱ آ أ إ -> ا
                0x0629 -> sb.append('\u0647') // ة -> ه
                0x0649 -> sb.append('\u064A') // ى -> ي
                else -> sb.append(ch)
            }
        }
        return sb.toString().trim()
    }

    /** لو أول 4 كلمات بسملة، يشيلها. بنستخدمها في الـ UI لسور غير الفاتحة والتوبة. */
    fun stripLeadingBasmala(text: String): String {
        val words = text.trim().split(WHITESPACE)
        if (words.size < 4) return text
        val head = words.take(4).joinToString(" ") { normalize(it) }
        return if (head == BASMALA_NORMALIZED) words.drop(4).joinToString(" ") else text
    }
}
