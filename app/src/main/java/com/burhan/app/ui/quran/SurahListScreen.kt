package com.burhan.app.ui.quran

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.burhan.app.data.repository.QuranRepository

@Composable
fun SurahListScreen(repository: QuranRepository, onOpenSurah: (surahId: Int, ayahNumber: Int) -> Unit) {
    val softGold = Color(0xFFD4AF37)
    val ivory = Color(0xFFFDFBF7)
    val surahsFlow = remember { repository.getSurahs() }
    val surahs by surahsFlow.collectAsState(initial = emptyList())

    if (surahs.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("لا توجد بيانات للسور.", color = ivory, fontSize = 18.sp)
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(surahs, key = { it.id }) { surah ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenSurah(surah.id, 1) },
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2A4F)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(surah.name, color = softGold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("${surah.revelationType} • ${surah.ayahCount} آية", color = ivory, fontSize = 14.sp)
                        }
                        Text(surah.id.toString(), color = softGold, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
