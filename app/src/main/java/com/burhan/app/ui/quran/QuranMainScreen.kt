package com.burhan.app.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.burhan.app.data.repository.QuranLoadState
import com.burhan.app.data.repository.QuranRepository
import com.burhan.app.data.repository.TafsirRepository
import com.burhan.app.domain.quran.QuranAudioPlayer
import kotlinx.coroutines.launch

@Composable
fun QuranMainScreen(
    userId: String,
    repository: QuranRepository,
    tafsirRepository: TafsirRepository,
    audioPlayer: QuranAudioPlayer,
    onOpenSurah: (surahId: Int, ayahNumber: Int) -> Unit,
    onAboutClick: () -> Unit
) {
    val deepNavy = Color(0xFF0A0E27)
    val softGold = Color(0xFFD4AF37)
    val ivory = Color(0xFFFDFBF7)

    val loadState by repository.loadState.collectAsState()
    val progressFlow = remember(userId) { repository.getReadingProgress(userId) }
    val surahsFlow = remember { repository.getSurahs() }
    val progress by progressFlow.collectAsState(initial = null)
    val surahs by surahsFlow.collectAsState(initial = emptyList())

    val appContext = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("المصحف", "الختمة", "المفضلة", "بحث")

    Column(modifier = Modifier.fillMaxSize().background(deepNavy)) {
        when (val state = loadState) {
            is QuranLoadState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = softGold)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("جاري تحميل بيانات المصحف...", color = ivory, fontSize = 18.sp)
                    }
                }
            }

            is QuranLoadState.Failed -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("تعذر تحميل بيانات المصحف", color = softGold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(state.message, color = ivory, fontSize = 14.sp, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { scope.launch { repository.populateIfEmpty(appContext) } }) {
                            Text("إعادة المحاولة")
                        }
                    }
                }
            }

            is QuranLoadState.Ready -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val prog = progress
                    if (prog != null) {
                        val surahName = surahs.find { it.id == prog.lastSurahId }?.name.orEmpty()
                        Button(
                            onClick = { onOpenSurah(prog.lastSurahId, prog.lastAyahNumber) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E2A4F)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("أكمل من حيث توقفت: $surahName - آية ${prog.lastAyahNumber}", color = softGold, fontSize = 14.sp)
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    TextButton(onClick = onAboutClick) {
                        Text("عن التطبيق", color = softGold, fontSize = 14.sp)
                    }
                }

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color(0xFF1E2A4F),
                    contentColor = softGold
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                        )
                    }
                }

                when (selectedTab) {
                    0 -> SurahListScreen(repository, onOpenSurah)
                    1 -> KhatmaScreen(userId, repository)
                    2 -> BookmarksScreen(userId, repository, onOpenSurah)
                    3 -> SearchScreen(repository, onOpenSurah)
                }
            }
        }
    }
}
