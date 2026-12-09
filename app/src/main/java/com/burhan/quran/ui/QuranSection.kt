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
                        Item("الفهرس") { screen = "index" }
                        Item("البحث") { screen = "search" }
                        Item("المصادر والحقوق") { screen = "sources" }
                    }
                }
                "index" -> Index(meta) { open = it }
                "search" -> SearchScreen(meta, font) { open = it }
                else -> Sources()
            }
        }
    }
}

@Composable
private fun Index(meta: Meta?, go: (Open) -> Unit) {
    if (meta == null) return Text("بيانات الفهرس غير متوفرة", color = Ivory)
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("السور", "الأجزاء", "الأحزاب", "الأرباع", "الصفحات")
    ScrollableTabRow(tab) { tabs.forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) } }
    key(tab) {
        LazyColumn {
            if (tab == 0) itemsIndexed(meta.suras) { i, s ->
                Item("${i + 1}. ${s.name}", "${s.count} آية - ${if (s.meccan) "مكية" else "مدنية"}") {
                    go(Open(i + 1, 1, true))
                }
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
            val ref = Regex("(\\d+):(\\d+)").matchEntire(q.trim())
            val l = all.orEmpty()
            if (ref != null) l.filter { "${it.s}:${it.a}" == "${ref.groupValues[1].toIntOrNull()}:${ref.groupValues[2].toIntOrNull()}" }
            else Search.find(l, q)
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
            Item(x.t, "${name(meta, x.s)} - الآية ${x.a}" + (meta?.let { " - الصفحة ${it.page(x.s, x.a)}" } ?: ""), font) {
                go(Open(x.s, x.a, false))
            }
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
