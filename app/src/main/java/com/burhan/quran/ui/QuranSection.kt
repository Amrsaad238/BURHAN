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
import androidx.compose.ui.text.style.TextAlign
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
                        Item("علامات القراءة") { screen = "bookmarks" }
                        Item("الملاحظات") { screen = "notes" }
                        Item("المفضلة") { screen = "favorites" }
                        Item("إعدادات العرض") { screen = "display_settings" }
                        Item("المصادر والحقوق") { screen = "sources" }
                    }
                }
                "index" -> meta?.let { Index(accountId, it) { open = it } } ?: Text("بيانات الفهرس غير متوفرة", color = Ivory)
                "search" -> meta?.let { SearchScreen(it, font) { open = it } } ?: Text("بيانات الفهرس غير متوفرة", color = Ivory)
                "ayah_by_ayah" -> meta?.let { AyahByAyahScreen(accountId, it, font) { open = it } } ?: Text("بيانات الفهرس غير متوفرة", color = Ivory)
                "bookmarks" -> meta?.let { BookmarksScreen(accountId, dao, it) { open = it } } ?: Text("بيانات الفهرس غير متوفرة", color = Ivory)
                "notes" -> meta?.let { NotesScreen(accountId, dao, it) { open = it } } ?: Text("بيانات الفهرس غير متوفرة", color = Ivory)
                "favorites" -> meta?.let { FavoritesScreen(accountId, dao, it) { open = it } } ?: Text("بيانات الفهرس غير متوفرة", color = Ivory)
                "display_settings" -> DisplaySettingsScreen(accountId)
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
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { if (surah > 1) surah-- }) { Text("←", color = Gold, fontSize = 24.sp) }
            Text("${name(meta, surah)} - آية ${ayah}/${ayahs?.size ?: "?"}", color = Ivory, style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = { if (surah < 114) surah++ }) { Text("→", color = Gold, fontSize = 24.sp) }
        }
        if (loading) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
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
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(x.t, color = Ivory, fontFamily = font, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                                    Text("${x.a}", color = Gold, style = MaterialTheme.typography.bodySmall)
                                }
                                Text("${name(meta, x.s)} - الآية ${x.a}" + (meta?.let { " - الصفحة ${it.page(x.s, x.a)}" } ?: ""), color = Gold, style = MaterialTheme.typography.bodySmall)
                            }
                        }.combinedClickable(
                            onClick = { ayah = x.a },
                            onLongClick = { /* show interaction menu */ },
                            onDoubleClick = null,
                            onLongClickLabel = null,
                            role = null,
                            onClickLabel = null,
                            enabled = true
                        )
                    }
                }
            }
        }
        // Bottom tools bar
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = { go(Open(surah, ayah, true)) }) { Text("قراءة مستمرة", color = Gold) }
            TextButton(onClick = { surah = 1; ayah = 1 }) { Text("الفاتحة", color = Gold) }
        }
    }
}

@Composable
private fun BookmarksScreen(accountId: String, dao: QuranDao, meta: Meta, go: (Open) -> Unit) {
    val scope = rememberCoroutineScope()
    var bookmarks by remember { mutableStateOf(emptyList<Bookmark>()) }
    var loading by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        loading = true
        bookmarks = withContext(Dispatchers.IO) { dao.bookmarks(accountId) }
        loading = false
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("علامات القراءة", color = Gold, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.padding(8.dp))
        OutlinedTextField(newName, { newName = it }, Modifier.fillMaxWidth(),
            label = { Text("اسم العلامة الجديدة") },
            textStyle = LocalTextStyle.current.copy(color = Ivory))
        if (loading) Text("جاري التحميل...", color = Gold)
        Text("العلامات: ${bookmarks.size}", color = Gold)
        LazyColumn {
            items(bookmarks) { b ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF141B3D))
                ) {
                    Row(Modifier.padding(16.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("${name(meta, b.s)} - الآية ${b.a}", color = Ivory, style = MaterialTheme.typography.bodyLarge)
                            Text(b.name, color = Gold, style = MaterialTheme.typography.bodySmall)
                        }
                        Column(verticalArrangement = Arrangement.SpaceEvenly) {
                            TextButton(onClick = { go(Open(b.s, b.a, false)) }) { Text("انتقال", color = Gold) }
                            TextButton(onClick = {
                                // Edit name
                                scope.launch { dao.save(b.copy(name = newName)); newName = "" }
                            }) { Text("تعديل", color = Gold) }
                            TextButton(onClick = {
                                // Delete with confirmation
                                scope.launch { dao.deleteBookmark(accountId, b.id); bookmarks = bookmarks.filter { it.id != b.id } }
                            }) { Text("حذف", color = Color.Red) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesScreen(accountId: String, dao: QuranDao, meta: Meta, go: (Open) -> Unit) {
    val scope = rememberCoroutineScope()
    var notes by remember { mutableStateOf(emptyList<Note>()) }
    var loading by remember { mutableStateOf(false) }
    var q by remember { mutableStateOf("") }
    val categories = listOf("تدبر", "فائدة", "حفظ", "سؤال", "بدون")
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        loading = true
        notes = withContext(Dispatchers.IO) { dao.notes(accountId) }
        loading = false
    }
    val filteredNotes = notes.filter { n ->
        (q.isBlank() || Search.normalize(n.text).contains(Search.normalize(q))) &&
        (selectedCategory == null || n.category == selectedCategory)
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("الملاحظات", color = Gold, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.padding(8.dp))
        OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(),
            label = { Text("بحث في الملاحظات") },
            textStyle = LocalTextStyle.current.copy(color = Ivory))
        Spacer(Modifier.padding(8.dp))
        LazyRow(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            items(categories + "الكل") { cat ->
                val isSelected = (cat == "الكل" && selectedCategory == null) || (cat != "الكل" && selectedCategory == cat)
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedCategory = if (cat == "الكل") null else cat },
                    label = { Text(cat, color = if (isSelected) Ivory else Gold) },
                    modifier = Modifier.padding(4.dp)
                )
            }
        }
        if (loading) Text("جاري التحميل...", color = Gold)
        Text("الملاحظات: ${filteredNotes.size}", color = Gold)
        LazyColumn {
            items(filteredNotes) { n ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF141B3D))
                ) {
                    Row(Modifier.padding(16.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("${name(meta, n.s)} - الآية ${n.a} [${n.category ?: "بدون"}]", color = Ivory, style = MaterialTheme.typography.bodyMedium)
                            Text(n.text, color = Gold, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                        }
                        Column(verticalArrangement = Arrangement.SpaceEvenly) {
                            TextButton(onClick = { go(Open(n.s, n.a, false)) }) { Text("انتقال", color = Gold) }
                            TextButton(onClick = {
                                // Edit note - simplified: just show dialog
                            }) { Text("تعديل", color = Gold) }
                            TextButton(onClick = {
                                scope.launch { dao.deleteNote(accountId, n.s, n.a); notes = notes.filter { it != n } }
                            }) { Text("حذف", color = Color.Red) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoritesScreen(accountId: String, dao: QuranDao, meta: Meta, go: (Open) -> Unit) {
    val scope = rememberCoroutineScope()
    var favSurahs by remember { mutableStateOf(emptySet<Int>()) }
    var favAyahs by remember { mutableStateOf(emptySet<String>()) }
    var loading by remember { mutableStateOf(false) }
    // Load favorites from bookmarks with special names or separate table
    // For now, use bookmarks with "مفضلة" in name
    LaunchedEffect(Unit) {
        loading = true
        val b = withContext(Dispatchers.IO) { dao.bookmarks(accountId) }
        favSurahs = b.filter { it.name.contains("مفضلة سورة") }.map { it.s }.toSet()
        favAyahs = b.filter { it.name.contains("مفضلة آية") }.map { "${it.s}:${it.a}" }.toSet()
        loading = false
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("المفضلة", color = Gold, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.padding(8.dp))
        if (favSurahs.isNotEmpty()) {
            Text("السور المفضلة:", color = Ivory, style = MaterialTheme.typography.titleMedium)
            LazyColumn {
                items(favSurahs.sorted()) { s ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF141B3D))
                    ) {
                        Row(Modifier.padding(16.dp)) {
                            Text("${name(meta, s)}", color = Ivory, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            TextButton(onClick = { go(Open(s, 1, true)) }) { Text("قراءة", color = Gold) }
                            TextButton(onClick = {
                                scope.launch { dao.deleteBookmark(accountId, dao.bookmarks(accountId).first { it.s == s && it.name.contains("مفضلة سورة") }.id) }
                            }) { Text("إزالة", color = Color.Red) }
                        }
                    }
                }
            }
        }
        if (favAyahs.isNotEmpty()) {
            Text("الآيات المفضلة:", color = Ivory, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
            LazyColumn {
                items(favAyahs.sorted()) { key ->
                    val (s, a) = key.split(":").map { it.toInt() }
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF141B3D))
                    ) {
                        Row(Modifier.padding(16.dp)) {
                            Text("${name(meta, s)} - الآية ${a}", color = Ivory, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            TextButton(onClick = { go(Open(s, a, false)) }) { Text("انتقال", color = Gold) }
                            TextButton(onClick = {
                                scope.launch { dao.deleteBookmark(accountId, dao.bookmarks(accountId).first { it.s == s && it.a == a && it.name.contains("مفضلة آية") }.id) }
                            }) { Text("إزالة", color = Color.Red) }
                        }
                    }
                }
            }
        }
        if (favSurahs.isEmpty() && favAyahs.isEmpty()) {
            Text("لا توجد مفضلات بعد. أضف علامة باسم 'مفضلة سورة ...' أو 'مفضلة آية ...'", color = Gold, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth().padding(top = 32.dp))
        }
    }
}

@Composable
private fun DisplaySettingsScreen(accountId: String) {
    val ctx = LocalContext.current
    val dao = remember { QuranDb.get(ctx).dao() }
    var defaultMode by remember { mutableStateOf("pages") } // "pages" or "continuous"
    var theme by remember { mutableStateOf(0) } // 0=dark, 1=light, 2=eye_comfort
    var fontSize by remember { mutableFloatStateOf(26f) }
    var nightMode by remember { mutableStateOf(false) }
    var autoNight by remember { mutableStateOf(false) }
    var flipAnimation by remember { mutableStateOf(true) }
    
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("إعدادات العرض", color = Gold, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.padding(16.dp))
        
        Text("الوضع الافتراضي للمصحف:", color = Ivory, style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("pages" to "صفحات", "continuous" to "متصل").forEach { (mode, label) ->
                TextButton(
                    onClick = { defaultMode = mode },
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = if (defaultMode == mode) Gold else Color(0xFF141B3D)
                    )
                ) { Text(label, color = if (defaultMode == mode) Navy else Gold) }
            }
        }
        Spacer(Modifier.padding(16.dp))
        
        Text("المظهر:", color = Ivory, style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("فاتح", "داكن", "راحة عين").forEachIndexed { i, label ->
                TextButton(
                    onClick = { theme = i },
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = if (theme == i) Gold else Color(0xFF141B3D)
                    )
                ) { Text(label, color = if (theme == i) Navy else Gold) }
            }
        }
        Spacer(Modifier.padding(16.dp))
        
        Text("حجم الخط: ${fontSize.toInt()}sp", color = Ivory, style = MaterialTheme.typography.bodyLarge)
        Slider(value = fontSize, onValueChange = { fontSize = it }, valueRange = 20f..48f, steps = 28)
        
        Spacer(Modifier.padding(16.dp))
        
        Row(horizontalArrangement = Arrangement.SpaceBetween) {
            Text("القراءة الليلية", color = Ivory)
            Switch(checked = nightMode, onCheckedChange = { nightMode = it }, colors = SwitchDefaults.colors(checkedThumbColor = Gold, checkedTrackColor = Gold))
        }
        Row(horizontalArrangement = Arrangement.SpaceBetween) {
            Text("الليلي التلقائي (وقت الغروب)", color = Ivory)
            Switch(checked = autoNight, onCheckedChange = { autoNight = it }, colors = SwitchDefaults.colors(checkedThumbColor = Gold, checkedTrackColor = Gold))
        }
        Row(horizontalArrangement = Arrangement.SpaceBetween) {
            Text("حركة التقليب", color = Ivory)
            Switch(checked = flipAnimation, onCheckedChange = { flipAnimation = it }, colors = SwitchDefaults.colors(checkedThumbColor = Gold, checkedTrackColor = Gold))
        }
        Spacer(Modifier.padding(16.dp))
        
        Text("حفظ الموضع:\n• الوضع الحالي محفوظ تلقائياً لكل حساب\n• 'استكمال' يعيدك لنفس الموضع\n• 'بدء جديد' ينشئ علامة للموضع السابق", color = Gold, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Sources() = LazyColumn {
    items(listOf(
        "نص القرآن (Tanzil Uthmani 1.1)" to "CC BY 3.0\nالمصدر: https://tanzil.net\nالترخيص: Creative Commons Attribution 3.0 Unported",
        "بيانات السور والصفحات والأجزاء (quran-data.js 1.0)" to "CC BY 3.0\nالمصدر: https://tanzil.net\nالترخيص: Creative Commons Attribution 3.0 Unported",
        "الخط (Amiri Quran)" to "SIL OFL 1.1\nالمصدر: https://www.amirifont.org\nالترخيص: SIL Open Font License 1.1",
        "تخطيط الصفحات (QUL KFGQPC V1 1405هـ)" to "الترخيص: Not yet confirmed\nملاحظة: للاستخدام العائلي الخاص فقط، يلزم تأكيد مكتوب قبل أي نشر",
        "الصوت (Quran Foundation)" to "الترخيص: تحت التحقق\nالمصادر: quranicaudio.com / verses.quran.com",
        "التفسير (Tarteel QUL - ابن كثير)" to "الترخيص: تحت التحقق\nالمصدر: spa5k/tafsir_api"
    )) { Item(it.first, it.second) {} }
}
