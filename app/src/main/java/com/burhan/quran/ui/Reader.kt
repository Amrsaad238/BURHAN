package com.burhan.quran.ui

import android.app.Activity
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.core.view.*
import com.burhan.quran.data.*
import com.burhan.quran.domain.*
import kotlinx.coroutines.*

private val Navy = Color(0xFF0A0E27)
private val Gold = Color(0xFFD9C08C)
private val Ivory = Color(0xFFF7F1E1)

/** accountId comes from the existing BURHAN session. One surah, continuous ayahs. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SurahReader(accountId: String, surah: Int, font: FontFamily, startAyah: Int? = null, track: Boolean = true, onExit: () -> Unit) {
    val ctx = LocalContext.current
    val view = LocalView.current
    val dao = remember { QuranDb.get(ctx).dao() }
    val scope = rememberCoroutineScope()
    var ayahs by remember { mutableStateOf<List<Ayah>?>(null) }
    var error by remember { mutableStateOf(false) }
    var tools by remember { mutableStateOf(false) }
    var dark by remember { mutableStateOf(true) }
    var size by remember { mutableFloatStateOf(26f) }
    val list = rememberLazyListState()
    var selected by remember { mutableStateOf<Int?>(null) }
    var memos by remember { mutableStateOf(emptyMap<Int, String>()) }
    var showOptions by remember { mutableStateOf(false) }
    LaunchedEffect(accountId, surah) { memos = dao.memos(accountId, surah).associate { it.a to it.status } }

    LaunchedEffect(accountId, surah) {
        runCatching { withContext(Dispatchers.IO) { QuranText(ctx).load().filter { it.s == surah } } }
            .onSuccess { l ->
                ayahs = l
                val start = startAyah ?: dao.position(accountId)?.takeIf { it.s == surah }?.a ?: 1
                list.scrollToItem(start - 1)
                if (track) snapshotFlow { list.firstVisibleItemIndex }.collect { dao.save(Position(accountId, surah, it + 1)) }
            }.onFailure { if (it is CancellationException) throw it; error = true }
    }
    DisposableEffect(Unit) {
        val w = (view.context as Activity).window
        val bars = WindowCompat.getInsetsController(w, view)
        view.keepScreenOn = true
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { view.keepScreenOn = false; bars.show(WindowInsetsCompat.Type.systemBars()) }
    }
    LaunchedEffect(tools, size, dark) { if (tools) { delay(4000); tools = false } }

    val ink = if (dark) Ivory else Navy
    val meta = remember { loadMeta(ctx) }
    val surahName = name(meta, surah)
    val lastAyah = ayahs?.last()?.a ?: 0
    val progress = if (lastAyah > 0) list.firstVisibleItemIndex + 1 else 0

    if (showOptions) {
        OptionsScreen(onDismiss = { showOptions = false }) { option ->
            when (option) {
                "resume" -> { /* already at current position */ }
                "new" -> { scope.launch { list.scrollToItem(0) }; showOptions = false }
                "index" -> { showOptions = false; /* navigate to index - handled by parent */ }
                "bookmarks" -> { showOptions = false; /* navigate to bookmarks - handled by parent */ }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(if (dark) Navy else Ivory)
        .pointerInput(Unit) { detectTapGestures { if (!showOptions) tools = !tools } }
        .pointerInput(Unit) {
            awaitEachGesture {
                do {
                    val e = awaitPointerEvent(PointerEventPass.Initial)
                    if (e.changes.count { it.pressed } > 1) {
                        size = (size * e.calculateZoom()).coerceIn(20f, 48f)
                        e.changes.forEach { it.consume() }
                    }
                } while (e.changes.any { it.pressed })
            }
        }) {
        if (error) Text("تعذر التحقق من ملف المصحف", color = ink, modifier = Modifier.align(Alignment.Center))
        Column(Modifier.fillMaxSize()) {
            // Header with surah name and navigation
            if (!showOptions) {
                Row(modifier = Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { /* handled by parent */ }) {
                        Text("← ${name(meta!!, surah - 1)}", color = Gold, fontSize = 14.sp)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(surahName, color = ink, style = MaterialTheme.typography.titleMedium)
                        Text("آية $progress / $lastAyah", color = Gold, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { /* handled by parent */ }) {
                        Text("${name(meta!!, surah + 1)} →", color = Gold, fontSize = 14.sp)
                    }
                }
            }
            if (showOptions) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    // Empty content for options overlay
                }
            } else {
                LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), state = list) {
                    items(ayahs.orEmpty(), key = { it.a }) { x ->
                        val basmala = x.b
                        val body = x.t
                        val style = TextStyle(fontFamily = font, fontSize = size.sp, lineHeight = (size * 2).sp,
                            color = ink, textDirection = TextDirection.Rtl, textAlign = TextAlign.Center)
                        Column(Modifier.fillMaxWidth().combinedClickable(
                            onClick = { if (!showOptions) tools = !tools },
                            onLongClick = { if (!showOptions) selected = x.a }
                        )) {
                            basmala?.let { Text(it, Modifier.fillMaxWidth(), style = style) }
                            Text("$body \u06DD${x.a.toString().map { '٠' + (it - '0') }.joinToString("")}",
                                Modifier.fillMaxWidth(), style = style)
                            memos[x.a]?.let { Text(it, color = Gold) }
                        }
                    }
                }
            }
            selected?.let { a ->
                AlertDialog(onDismissRequest = { selected = null }, confirmButton = {},
                    title = { Text("حالة الحفظ - الآية $a") },
                    text = {
                        Column {
                            listOf("بدأت الحفظ", "تم الحفظ", "تحتاج مراجعة").forEach { st ->
                                TextButton({
                                    scope.launch { dao.save(Memo(accountId, surah, a, st)); memos = memos + (a to st) }
                                    selected = null
                                }) { Text(st) }
                            }
                        }
                    })
            }
            if (tools && !showOptions) {
                Box(contentAlignment = Alignment.BottomCenter) {
                    Row(Modifier.fillMaxWidth().background(Navy).padding(8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        TextButton(onExit) { Text("خروج", color = Gold) }
                        TextButton({ dark = !dark }) { Text("المظهر", color = Gold) }
                        TextButton({ showOptions = true }) { Text("خيارات", color = Gold) }
                        TextButton({
                            val a = list.firstVisibleItemIndex + 1
                            scope.launch { dao.save(Bookmark(accountId = accountId, s = surah, a = a, name = "قراءة اليوم")) }
                        }) { Text("علامة", color = Gold) }
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionsScreen(onDismiss: () -> Unit, onOptionClick: (String) -> Unit) {
    val ctx = LocalContext.current
    Card(Modifier.fillMaxSize().padding(16.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF141B3D))) {
        Column(Modifier.padding(16.dp)) {
            Text("خيارات القارئ", color = Ivory, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.padding(16.dp))
            listOf(
                "استكمال القراءة" to "resume",
                "بدء قراءة جديدة" to "new",
                "الذهاب للفهرس" to "index",
                "علامات القراءة" to "bookmarks"
            ).forEach { (title, option) ->
                TextButton(
                    onClick = { onOptionClick(option); onDismiss() },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                ) { Text(title, color = Gold, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Start) }
            }
            Spacer(Modifier.padding(8.dp))
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("إلغاء", color = Gold) }
        }
    }
}

private fun name(meta: Meta?, s: Int) = meta?.suras?.get(s - 1)?.name ?: "سورة رقم $s"
