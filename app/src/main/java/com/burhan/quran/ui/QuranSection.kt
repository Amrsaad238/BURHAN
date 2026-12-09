package com.burhan.quran.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.*
import com.burhan.quran.data.*
import com.burhan.quran.domain.*
import kotlinx.coroutines.*

private val Navy = Color(0xFF0A0E27)
private val Gold = Color(0xFFD9C08C)
private val Ivory = Color(0xFFF7F1E1)

private const val FONT = "fonts/AmiriQuran.ttf"
private data class Open(val s: Int, val a: Int?, val track: Boolean)
private fun name(m: Meta?, s: Int) = m?.suras?.get(s - 1)?.name ?: "سورة رقم $s"

@Composable
private fun Item(title: String, sub: String = "", font: FontFamily? = null, onClick: () -> Unit) =
    Card(onClick, Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141B3D))) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = Ivory, fontFamily = font, style = MaterialTheme.typography.titleMedium)
            if (sub.isNotEmpty()) Text(sub, color = Gold)
        }
    }

@Composable
fun QuranSection(accountId: String, onExit: () -> Unit) {
    val ctx = LocalContext.current
    val dao = remember { QuranDb.get(ctx).dao() }
    val scope = rememberCoroutineScope()
    val meta = remember { loadMeta(ctx) }
    // Only a font that covers the Uthmani marks; no silent system fallback.
    val font = remember {
        runCatching {
            android.graphics.Typeface.createFromAsset(ctx.assets, FONT)
            FontFamily(Font(FONT, ctx.assets))
        }.getOrNull()
    }
    var screen by remember { mutableStateOf("home") }
    var open by remember { mutableStateOf<Open?>(null) }
    var last by remember { mutableStateOf<Position?>(null) }
    LaunchedEffect(accountId, open) { if (open == null) last = dao.position(accountId) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        if (font == null) {
            BackHandler { onExit() }
            Box(Modifier.fillMaxSize().background(Navy), Alignment.Center) { Text("خط المصحف غير متوفر", color = Ivory) }
            return@CompositionLocalProvider
        }
        open?.let { o ->
            BackHandler { open = null }
            SurahReader(accountId, o.s, font, o.a, o.track) { open = null }
            return@CompositionLocalProvider
        }
        if (screen == "pages") {
            BackHandler { screen = "home" }
            MushafPages(font, last?.let { meta?.page(it.s, it.a) } ?: 1,
                onPage = { s, a -> dao.save(Position(accountId, s, a)); last = Position(accountId, s, a) },
                onContinuous = { s, a -> screen = "home"; open = Open(s, a, true) },
                onExit = { screen = "home" })
            return@CompositionLocalProvider
        }
        BackHandler { if (screen == "home") onExit() else screen = "home" }
        Column(Modifier.fillMaxSize().background(Navy).safeDrawingPadding().padding(16.dp)) {
            Text("القرآن الكريم", color = Gold, style = MaterialTheme.typography.headlineMedium)
            when (screen) {
                "home" -> LazyColumn {
                    item {
                        last?.let { p ->
                            Item("متابعة القراءة", "${name(meta, p.s)} - الآية ${p.a}" +
                                (meta?.let { " - الصفحة ${it.page(p.s, p.a)} - الجزء ${it.juzOf(p.s, p.a)}" } ?: "")) {
                                open = Open(p.s, p.a, true)
                            }
                        }
                        Item("بدء قراءة جديدة", "من الفاتحة") {
                            scope.launch {
                                // keep the previous position as a bookmark
                                dao.position(accountId)?.let {
                                    dao.save(Bookmark(accountId = accountId, s = it.s, a = it.a, name = "موضع سابق"))
                                }
                                open = Open(1, 1, true)
                            }
                        }
                        Item("المصحف - صفحات") { screen = "pages" }
                        Item("وضع آية بآية") { screen = "ayah_by_ayah" }
                        Item("الفهرس") { screen = "index" }
                        Item("البحث") { screen = "search" }
                        Item("المصادر والحقوق") { screen = "sources" }
                    }
                }
                "index" -> Index(accountId, meta) { open = it }
                "search" -> SearchScreen(meta, font) { open = it }
                "ayah_by_ayah" -> AyahByAyahScreen(accountId, meta, font) { open = it }
                else -> Sources()
            }
        }
    }
}

@Composable
private fun Index(accountId: String, meta: Meta?, go: (Open) -> Unit) {
    val ctx = LocalContext.current
    val dao = remember { QuranDb.get(ctx).dao() }
    if (meta == null) return Text("بيانات الفهرس غير متوفرة", color = Ivory)
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("السور", "الأجزاء", "الأحزاب", "الأرباع", "الصفحات", "الملاحظات", "بحث برقم")
    ScrollableTabRow(tab) { tabs.forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) } }
    key(tab) {
        LazyColumn {
            if (tab == 0) itemsIndexed(meta.suras) { i, s ->
                Item("${i + 1}. ${s.name}", "${s.count} آية - ${if (s.meccan) "مكية" else "مدنية"}") {
                    go(Open(i + 1, 1, true))
                }
            } else if (tab == 5) { // الملاحظات - بحث في الملاحظات
                NotesSearchScreen(accountId, dao, meta, go)
            } else if (tab == 6) { // بحث برقم الجزء/الحزب
                NumberSearchScreen(meta, go)
            } else {
                val refs = when (tab) {
                    1 -> meta.juz
                    2 -> meta.quarters.filterIndexed { i, _ -> i % 4 == 0 }
                    3 -> meta.quarters
                    else -> meta.pages
                }
                val label = listOf("", "الجزء", "الحزب", "ربع الحزب رقم", "الصفحة")[tab]
                itemsIndexed(refs) { i, r ->
                    Item("$label ${i + 1}", "${name(meta, r.s)} - الآية ${r.a}") { go(Open(r.s, r.a, false)) }
                }
            }
        }
    }
}

@Composable
private fun NotesSearchScreen(accountId: String, dao: QuranDao, meta: Meta, go: (Open) -> Unit) {
    var q by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf(emptyList<Note>()) }
    var loading by remember { mutableStateOf(false) }
    LaunchedEffect(q) {
        loading = true
        delay(300)
        notes = withContext(Dispatchers.IO) {
            if (q.trim().isEmpty()) emptyList() else dao.notes(accountId).filter { Search.normalize(it.text).contains(Search.normalize(q.trim())) }
        }
        loading = false
    }
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(),
            label = { Text("بحث في الملاحظات (نص، تصنيف: تدبر/فائدة/حفظ/سؤال/بدون)") },
            textStyle = LocalTextStyle.current.copy(color = Ivory))
        if (loading) Text("جاري البحث...", color = Gold)
        Text("الملاحظات المطابقة: ${notes.size}", color = Gold)
        LazyColumn {
            items(notes) { n ->
                Item("${name(meta, n.s)} - الآية ${n.a} [${n.category ?: "بدون"}]", n.text) {
                    go(Open(n.s, n.a, false))
                }
            }
        }
    }
}

@Composable
private fun NumberSearchScreen(meta: Meta, go: (Open) -> Unit) {
    var juz by remember { mutableStateOf("") }
    var hizb by remember { mutableStateOf("") }
    var quarter by remember { mutableStateOf("") }
    var page by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        OutlinedTextField(juz, { juz = it }, Modifier.fillMaxWidth(),
            label = { Text("رقم الجزء (1-30)") },
            textStyle = LocalTextStyle.current.copy(color = Ivory))
        OutlinedTextField(hizb, { hizb = it }, Modifier.fillMaxWidth().padding(top = 8.dp),
            label = { Text("رقم الحزب (1-60)") },
            textStyle = LocalTextStyle.current.copy(color = Ivory))
        OutlinedTextField(quarter, { quarter = it }, Modifier.fillMaxWidth().padding(top = 8.dp),
            label = { Text("رقم ربع الحزب (1-240)") },
            textStyle = LocalTextStyle.current.copy(color = Ivory))
        OutlinedTextField(page, { page = it }, Modifier.fillMaxWidth().padding(top = 8.dp),
            label = { Text("رقم الصفحة (1-604)") },
            textStyle = LocalTextStyle.current.copy(color = Ivory))
        val results = remember { mutableStateOf<List<Ref>>(emptyList()) }
        Button(onClick = {
            results.value = when {
                juz.isNotBlank() -> {
                    val n = juz.toIntOrNull() ?: 0
                    if (n in 1..30) listOf(meta.juz[n - 1]) else emptyList()
                }
                hizb.isNotBlank() -> {
                    val n = hizb.toIntOrNull() ?: 0
                    if (n in 1..60) listOf(meta.quarters.filterIndexed { i, _ -> i % 4 == 0 }[n - 1]) else emptyList()
                }
                quarter.isNotBlank() -> {
                    val n = quarter.toIntOrNull() ?: 0
                    if (n in 1..240) listOf(meta.quarters[n - 1]) else emptyList()
                }
                page.isNotBlank() -> {
                    val n = page.toIntOrNull() ?: 0
                    if (n in 1..604) listOf(meta.pages[n - 1]) else emptyList()
                }
                else -> emptyList()
            }
        }, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("بحث", color = Navy) }
        Text("النتائج: ${results.value.size}", color = Gold)
        LazyColumn {
            items(results.value) { r ->
                Item("${name(meta, r.s)} - الآية ${r.a}", "الصفحة ${meta.page(r.s, r.a)} - الجزء ${meta.juzOf(r.s, r.a)}") {
                    go(Open(r.s, r.a, false))
                }
            }
        }
    }
}

@Composable
private fun SearchScreen(meta: Meta?, font: FontFamily, go: (Open) -> Unit) {
    val ctx = LocalContext.current
    var q by remember { mutableStateOf("") }
    var all by remember { mutableStateOf<List<Ayah>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var hits by remember { mutableStateOf(emptyList<Ayah>()) }
    LaunchedEffect(Unit) {
        all = withContext(Dispatchers.IO) { runCatching { QuranText(ctx).load() }.getOrNull() }
        failed = all == null
    }
    LaunchedEffect(q, all) {
        delay(300)
        hits = withContext(Dispatchers.Default) {
            val trimmed = q.trim()
            val l = all.orEmpty()
            // Parse verse reference: 2:255 or "2 : 255" or "سورة 2 آية 255"
            val ref = Regex("(\\d+)\\s*:\\s*(\\d+)").matchEntire(trimmed)
                ?: Regex("سورة\\s*(\\d+)\\s*(?:آية|اية)\\s*(\\d+)").matchEntire(trimmed)
            if (ref != null) {
                val s = ref.groupValues[1].toIntOrNull() ?: 0
                val a = ref.groupValues[2].toIntOrNull() ?: 0
                if (s >= 1 && s <= 114 && a >= 1) {
                    l.filter { it.s == s && it.a == a }
                } else emptyList()
            }
            // Surah name + verse number: "البقرة 255" or "سورة البقرة آية 255"
            else {
                val surahNameMatch = Regex("(.+?)\\s+(\\d+)").matchEntire(trimmed)
                if (surahNameMatch != null) {
                    val nameQuery = surahNameMatch.groupValues[1].trim()
                    val a = surahNameMatch.groupValues[2].toIntOrNull() ?: 0
                    val sura = meta?.suras?.firstOrNull { Search.normalize(it.name) == Search.normalize(nameQuery) }
                    if (sura != null && a >= 1 && a <= sura.count) {
                        l.filter { it.s == suraIndex(meta!!, sura.name) && it.a == a }
                    } else {
                        Search.find(l, trimmed)
                    }
                } else {
                    Search.find(l, trimmed)
                }
            }
        }
    }
    OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(),
        label = { Text("كلمة أو جملة أو اسم سورة أو 2:255") },
        textStyle = LocalTextStyle.current.copy(color = Ivory))
    if (failed) Text("تعذر تحميل نص المصحف", color = Ivory)
    val n = Search.normalize(q.trim())
    val suras = if (n.isEmpty()) emptyList() else
        meta?.suras.orEmpty().withIndex().filter { n in Search.normalize(it.value.name) }
    Text("الآيات المطابقة: ${hits.size}", color = Gold)
    LazyColumn {
        items(suras) { Item("سورة ${it.value.name}") { go(Open(it.index + 1, 1, true)) } }
        items(hits) { x ->
            Item(x.t, "${name(meta, x.s)} - الآية ${x.a}" + (meta?.let { " - الصفحة ${it.page(x.s, x.a)} - الجزء ${it.juzOf(x.s, x.a)}" } ?: ""), font) {
                go(Open(x.s, x.a, false))
            }
        }
    }
}

private fun suraIndex(meta: Meta, name: String): Int = meta.suras.indexOfFirst { it.name == name } + 1

@Composable
private fun AyahByAyahScreen(accountId: String, meta: Meta?, font: FontFamily, go: (Open) -> Unit) {
    val ctx = LocalContext.current
    val dao = remember { QuranDb.get(ctx).dao() }
    val scope = rememberCoroutineScope()
    var surah by remember { mutableStateOf(1) }
    var ayah by remember { mutableStateOf(1) }
    var ayahs by remember { mutableStateOf<List<Ayah>?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    LaunchedEffect(surah) {
        loading = true
        error = false
        ayahs = withContext(Dispatchers.IO) {
            runCatching { QuranText(ctx).load().filter { it.s == surah } }.getOrNull()
        }
        loading = false
        error = ayahs == null
    }
    Column(Modifier.fillMaxSize().background(Navy).safeDrawingPadding().padding(16.dp)) {
        // Header with surah name and navigation
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            TextButton(onClick = { if (surah > 1) surah-- }) { Text("←", color = Gold, fontSize = 24.sp) }
            Text("${name(meta, surah)} - آية ${ayah}/${ayahs?.size ?: "?"}", color = Ivory, style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = { if (surah < 114) surah++ }) { Text("→", color = Gold, fontSize = 24.sp) }
        }
        if (loading) {
            Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = Gold)
                Text("جاري التحميل...", color = Gold)
            }
        } else if (error) {
            Text("تعذر تحميل السورة", color = Ivory)
        } else {
            ayahs?.let { list ->
                LazyColumn {
                    items(list) { x ->
                        val isSelected = x.a == ayah
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) Color(0xFF1E2A4F) else Color(0xFF141B3D)
                            )
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                    Text(x.t, color = Ivory, fontFamily = font, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                                    Text("${x.a}", color = Gold, style = MaterialTheme.typography.bodySmall)
                                }
                                Text("${name(meta, x.s)} - الآية ${x.a}" + (meta?.let { " - الصفحة ${it.page(x.s, x.a)}" } ?: ""), color = Gold, style = MaterialTheme.typography.bodySmall)
                            }
                        }.combinedClickable(
                            onClick = { ayah = x.a },
                            onLongClick = { /* show interaction menu */ }
                        )
                    }
                }
            }
        }
        // Bottom tools bar
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.SpaceEvenly) {
            TextButton(onClick = { go(Open(surah, ayah, true)) }) { Text("قراءة مستمرة", color = Gold) }
            TextButton(onClick = { surah = 1; ayah = 1 }) { Text("الفاتحة", color = Gold) }
        }
    }
}

@Composable
private fun Sources() = LazyColumn {
    items(listOf(
        "النص" to "Tanzil.net (Uthmani 1.1) - CC BY 3.0\nhttps://tanzil.net",
        "بيانات السور والصفحات والأجزاء" to "Tanzil.net (quran-data.js 1.0) - CC BY 3.0",
        "الخط" to "Amiri Quran - SIL OFL 1.1",
        "تخطيط الصفحات" to "QUL - KFGQPC V1 1405هـ - الترخيص: Not yet confirmed. للاستخدام العائلي الخاص، ويلزم تأكيد مكتوب قبل أي نشر",
        "الصوت (غير مضاف بعد)" to "Quran Foundation - quranicaudio.com / verses.quran.com - الترخيص تحت التحقق",
        "التفسير (غير مضاف بعد)" to "Tarteel QUL - ابن كثير عبر spa5k/tafsir_api - الترخيص تحت التحقق"
    )) { Item(it.first, it.second) {} }
}
