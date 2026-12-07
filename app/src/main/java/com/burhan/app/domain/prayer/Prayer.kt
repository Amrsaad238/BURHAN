package com.burhan.app.domain.prayer

enum class Prayer(val key: String, val arabicName: String) {
    FAJR("fajr", "الفجر"),
    DHUHR("dhuhr", "الظهر"),
    ASR("asr", "العصر"),
    MAGHRIB("maghrib", "المغرب"),
    ISHA("isha", "العشاء");

    val defaultIqamahMinutes: Int get() = if (this == FAJR) 20 else 15

    companion object {
        fun fromKey(key: String?): Prayer? = values().firstOrNull { it.key == key }

        /** يحوّل اسم الصلاة (عربي أو إنجليزي) لقيمة ثابتة. الشروق وغيره بيرجع null ويتتجاهل. */
        fun fromName(raw: String?): Prayer? {
            val n = raw?.trim()?.lowercase() ?: return null
            return when {
                n.contains("فجر") || n.contains("fajr") || n.contains("fadjr") -> FAJR
                n.contains("ظهر") || n.contains("جمعة") || n.contains("dhuhr") ||
                    n.contains("zuhr") || n.contains("duhr") -> DHUHR
                n.contains("عصر") || n.contains("asr") -> ASR
                n.contains("مغرب") || n.contains("maghrib") -> MAGHRIB
                n.contains("عشاء") || n.contains("عشا") || n.contains("isha") -> ISHA
                else -> null
            }
        }
    }
}
