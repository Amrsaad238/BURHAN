package com.burhan.app.ui.quran

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.burhan.app.data.repository.QuranRepository
import kotlinx.coroutines.launch

@Composable
fun BookmarksScreen(
    userId: String,
    repository: QuranRepository,
    onOpenSurah: (surahId: Int, ayahNumber: Int) -> Unit
) {
    val softGold = Color(0xFFD4AF37)
    val ivory = Color(0xFFFDFBF7)
    val bookmarksFlow = remember(userId) { repository.getBookmarks(userId) }
    val surahsFlow = remember { repository.getSurahs() }
    val bookmarks by bookmarksFlow.collectAsState(initial = emptyList())
    val surahs by surahsFlow.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    if (bookmarks.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("لا توجد علامات مرجعية بعد.", color = ivory, fontSize = 18.sp)
        }
    } else {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(bookmarks, key = { it.id }) { bookmark ->
                val surahName = surahs.find { it.id == bookmark.surahId }?.name ?: "سورة ${bookmark.surahId}"
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2A4F))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$surahName - آية ${bookmark.ayahNumber}",
                            color = softGold,
                            fontSize = 18.sp,
                            modifier = Modifier.weight(1f).clickable {
                                onOpenSurah(bookmark.surahId, bookmark.ayahNumber)
                            }
                        )
                        IconButton(onClick = { scope.launch { repository.removeBookmark(bookmark.id) } }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف", tint = Color.Red)
                        }
                    }
                }
            }
        }
    }
}
