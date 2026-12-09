package com.burhan.quran.ui

import android.app.Activity
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.core.view.*
import kotlinx.coroutines.*
import org.json.JSONArray

/** 604 pages; each line is fixed by the layout data and never re-wrapped. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MushafPages(font: FontFamily, start: Int, onPage: suspend (Int, Int) -> Unit, onContinuous: (Int, Int) -> Unit, onExit: () -> Unit) {
    val ctx = LocalContext.current
    val view = LocalView.current
    val data by produceState<JSONArray?>(null) {
        value = withContext(Dispatchers.IO) {
            JSONArray(ctx.assets.open("quran/pages.json").bufferedReader().use { it.readText() })
        }
    }
    val pager = rememberPagerState(initialPage = start - 1) { 604 }
    var tools by remember { mutableStateOf(false) }
    fun first(i: Int): Pair<Int, Int>? {
        val p = data?.getJSONArray(i) ?: return null
        for (n in 0 until p.length()) p.getJSONObject(n).optJSONArray("w")?.let { return it.getInt(0) to it.getInt(1) }
        return null
    }
    LaunchedEffect(data) {
        if (data != null) snapshotFlow { pager.settledPage }.collect { i -> first(i)?.let { onPage(it.first, it.second) } }
    }
    LaunchedEffect(tools) { if (tools) { delay(4000); tools = false } }
    DisposableEffect(Unit) {
        val bars = WindowCompat.getInsetsController((view.context as Activity).window, view)
        view.keepScreenOn = true
        bars.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { view.keepScreenOn = false; bars.show(WindowInsetsCompat.Type.systemBars()) }
    }
    val measure = rememberTextMeasurer()
    val density = LocalDensity.current
    Box(Modifier.fillMaxSize().background(Color(0xFFF7F1E1))
        .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { tools = !tools }) {
        HorizontalPager(pager) { i ->
            val p = data?.getJSONArray(i) ?: return@HorizontalPager
            BoxWithConstraints(Modifier.fillMaxSize().padding(12.dp)) {
                val w = constraints.maxWidth
                val h = constraints.maxHeight
                val lines = List(p.length()) { p.getJSONObject(it) }
                val base = TextStyle(fontFamily = font, fontSize = 20.sp, textDirection = TextDirection.Rtl, color = Color(0xFF0A0E27))
                // one size per page: widest line fits the width, 15 rows fit the height
                val size = remember(i, w, h) {
                    val widest = lines.maxOf { measure.measure(it.getString("t"), base, softWrap = false).size.width }
                    val byHeight = with(density) { (h / 15f / 2f).toSp().value }
                    minOf(20f * w / widest * 0.98f, byHeight)
                }
                Column(Modifier.fillMaxSize(), Arrangement.SpaceEvenly) {
                    lines.forEach {
                        Text(it.getString("t"), Modifier.fillMaxWidth(), softWrap = false, maxLines = 1,
                            style = base.copy(fontSize = size.sp, textAlign = TextAlign.Center))
                    }
                }
            }
        }
        if (tools) Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0xFF0A0E27)),
            Arrangement.SpaceEvenly) {
            TextButton(onExit) { Text("خروج") }
            TextButton({ first(pager.currentPage)?.let { onContinuous(it.first, it.second) } }) { Text("قراءة مستمرة") }
            Text("صفحة ${pager.currentPage + 1}", color = Color.White)
        }
    }
}
