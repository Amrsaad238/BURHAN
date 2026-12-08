package com.burhan.app.domain.quran

data class TafsirEntity(
    val surah: Int,
    val ayah: Int,
    val text: String,
    val source: String
)
