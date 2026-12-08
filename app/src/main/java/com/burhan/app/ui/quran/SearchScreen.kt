package com.burhan.app.ui.quran

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.burhan.app.data.local.quran.AyahEntity
import com.burhan.app.data.repository.QuranRepository
import kotlinx.coroutines.launch

@Composable
fun SearchScreen(
    repository: QuranRepository,
    onOpenSurah: (surahId: Int, ayahNumber: Int) -> Unit
) {
    val softGold = Color(0xFFD4AF37)
    val ivory = Color(0xFFFDFBF7)
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<AyahEntity>>(emptyList()) }
    var hasSearched by remember { mutableStateOf(false) }
    val surahsFlow = remember { repository.getSurahs() }
    val surahs by surahsFlow.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("ابحث (بدون تشكيل أفضل)", color = ivory) },
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = softGold,
                unfocusedBorderColor = Color.Gray,
                focusedTextColor = ivory,
                unfocusedTextColor = ivory
            )
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                scope.launch {
                    if (query.isNotBlank()) {
                        results = repository.searchAyahs(query)
                        hasSearched = true
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("بحث") }

        Spacer(modifier = Modifier.height(16.dp))

        if (hasSearched && results.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("لا توجد نتائج مطابقة. جرب كلمة أخرى.", color = Color.Gray, fontSize = 16.sp)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(results, key = { it.id }) { ayah ->
                    val surahName = surahs.find { it.id == ayah.surahId }?.name.orEmpty()
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenSurah(ayah.surahId, ayah.ayahNumber) },
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2A4F))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("$surahName - آية ${ayah.ayahNumber}", color = softGold, fontSize = 14.sp)
                            Text(ayah.text, color = ivory, fontSize = 18.sp, maxLines = 2, textAlign = TextAlign.Start)
                        }
                    }
                }
            }
        }
    }
}
