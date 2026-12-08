package com.burhan.app.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.burhan.app.data.repository.QuranRepository
import com.burhan.app.data.repository.TafsirRepository
import com.burhan.app.domain.quran.QuranAudioPlayer
import com.burhan.app.domain.quran.QuranReciters
import com.burhan.app.utils.ArabicNormalizer
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private const val BASMALA_TEXT = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"

@Composable
fun QuranReaderScreen(
    tafsirRepository: TafsirRepository,
    userId: String,
    surahId: Int,
    startAyah: Int,
    repository: QuranRepository,
    audioPlayer: QuranAudioPlayer,
    onBack: () -> Unit
) {
    val deepNavy = Color(0xFF0A0E27)
    val ivory = Color(0xFFFDFBF7)
    val softGold = Color(0xFFD4AF37)

    val surahFlow = remember(surahId) { repository.getSurah(surahId) }
    val ayahsFlow = remember(surahId) { repository.getAyahs(surahId) }
    val surah by surahFlow.collectAsState(initial = null)
    val ayahs by ayahsFlow.collectAsState(initial = emptyList())
    val currentPlayingId by audioPlayer.currentAyahId.collectAsState()
    val isPlaying by audioPlayer.isPlaying.collectAsState()

    // البسملة قبل كل سورة ما عدا الفاتحة (1) والتوبة (9)
    val hasBasmala = surahId != 1 && surahId != 9
    val basmalaOffset = if (hasBasmala) 1 else 0

    var reciterId by remember { mutableStateOf(QuranReciters.DEFAULT_ID) }
    var progressLoaded by remember { mutableStateOf(false) }
    var initialScrollDone by remember(surahId, startAyah) { mutableStateOf(false) }
    var fontSize by remember { mutableFloatStateOf(24f) }
    var showTafsirDialog by remember { mutableStateOf<Int?>(null) }
    var showReciterDialog by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    // 1) تحميل القارئ المحفوظ مرة واحدة، وبعدها بس نسمح بالحفظ
    LaunchedEffect(userId) {
        val saved = repository.getReadingProgressOnce(userId)
        reciterId = saved?.reciterId ?: QuranReciters.DEFAULT_ID
        progressLoaded = true
    }

    // 2) scroll للآية المطلوبة (أكمل / مفضلة / بحث)
    LaunchedEffect(ayahs) {
        if (!initialScrollDone && ayahs.isNotEmpty()) {
            val index = ayahs.indexOfFirst { it.ayahNumber == startAyah }
            if (index > 0) listState.scrollToItem(index + basmalaOffset)
            initialScrollDone = true
        }
    }

    // 3) حفظ أول آية ظاهرة، بعد ما التحميل والـ scroll الأولي يخلصوا
    LaunchedEffect(progressLoaded, initialScrollDone, ayahs) {
        if (!progressLoaded || !initialScrollDone || ayahs.isEmpty()) return@LaunchedEffect
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { index ->
                val ayah = ayahs.getOrNull((index - basmalaOffset).coerceAtLeast(0)) ?: return@collect
                repository.saveReadingPosition(userId, surahId, ayah.ayahNumber)
            }
    }

    // تحرير المشغل عند ON_STOP أو مغادرة الشاشة
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) audioPlayer.release()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioPlayer.release()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(ivory)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(deepNavy).padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("رجوع", color = softGold) }
            Text(surah?.name.orEmpty(), color = softGold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Row {
                IconButton(onClick = { if (fontSize > 16f) fontSize -= 2f }) {
                    Icon(Icons.Default.Remove, contentDescription = "تصغير", tint = softGold)
                }
                IconButton(onClick = { if (fontSize < 48f) fontSize += 2f }) {
                    Icon(Icons.Default.Add, contentDescription = "تكبير", tint = softGold)
                }
                IconButton(onClick = { showReciterDialog = true }) {
                    Icon(Icons.Default.Person, contentDescription = "القارئ", tint = softGold)
                }
            }
        }

        if (ayahs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("لا توجد بيانات لهذه السورة.", color = Color.Gray)
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (hasBasmala) {
                    item(key = "basmala") {
                        Text(
                            text = BASMALA_TEXT,
                            color = deepNavy,
                            fontSize = fontSize.sp,
                            lineHeight = (fontSize * 1.8).sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                items(ayahs, key = { it.id }) { ayah ->
                    val shownText = if (hasBasmala && ayah.ayahNumber == 1) {
                        ArabicNormalizer.stripLeadingBasmala(ayah.text).ifBlank { ayah.text }
                    } else {
                        ayah.text
                    }
                    val isThisPlaying = currentPlayingId == ayah.id && isPlaying

                    Column {
                        Text(
                            text = "$shownText ﴿${ayah.ayahNumber}﴾",
                            color = Color.Black,
                            fontSize = fontSize.sp,
                            lineHeight = (fontSize * 1.8).sp,
                            textAlign = TextAlign.Justify
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                scope.launch { repository.addBookmark(userId, surahId, ayah.ayahNumber) }
                            }) {
                                Icon(Icons.Default.Bookmark, contentDescription = "حفظ", tint = softGold)
                            }

                            IconButton(onClick = {
                                if (isThisPlaying) audioPlayer.pause()
                                else audioPlayer.playAyah(ayah.id, reciterId)
                            }) {
                                Icon(
                                    imageVector = if (isThisPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "تشغيل",
                                    tint = softGold
                                )
                            }

                            TextButton(onClick = { showTafsirDialog = ayah.id }) {
                                Text("التفسير", color = softGold)
                            }
                        }
                        HorizontalDivider(color = Color.LightGray, modifier = Modifier.padding(vertical = 8.dp))
                    }
                }
            }
        }
    }

    showTafsirDialog?.let { ayahId ->
        TafsirDialog(
            ayahId = ayahId,
            surahId = surahId,
            tafsirRepository = tafsirRepository,
            onDismiss = { showTafsirDialog = null }
        )
    }

    if (showReciterDialog) {
        AlertDialog(
            onDismissRequest = { showReciterDialog = false },
            title = { Text("اختر القارئ", color = softGold) },
            text = {
                Column {
                    QuranReciters.all.forEach { reciter ->
                        TextButton(onClick = {
                            val currentAyah = ayahs
                                .getOrNull((listState.firstVisibleItemIndex - basmalaOffset).coerceAtLeast(0))
                                ?.ayahNumber ?: startAyah
                            audioPlayer.stop()
                            reciterId = reciter.id
                            scope.launch { repository.updateReciter(userId, surahId, currentAyah, reciter.id) }
                            showReciterDialog = false
                        }) {
                            Text(reciter.displayName, color = if (reciterId == reciter.id) softGold else Color.Gray)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReciterDialog = false }) { Text("إغلاق") }
            }
        )
    }
}

@Composable
fun TafsirDialog(ayahId: Int, surahId: Int, tafsirRepository: TafsirRepository, onDismiss: () -> Unit) {
    var tafsirText by remember { mutableStateOf("جاري التحميل...") }
    var source by remember { mutableStateOf("") }

    LaunchedEffect(ayahId) {
        val t = tafsirRepository.getTafsir(surahId, ayahId)
        tafsirText = t?.text ?: "التفسير غير متاح لهذه الآية."
        source = t?.source.orEmpty()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(source, color = Color(0xFFD4AF37)) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(tafsirText, fontSize = 18.sp, lineHeight = 28.sp)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
}
