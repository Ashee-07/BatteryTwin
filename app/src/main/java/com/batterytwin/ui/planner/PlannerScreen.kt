package com.batterytwin.ui.planner
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.batterytwin.domain.twin.*
import com.batterytwin.ui.theme.*
import com.batterytwin.viewmodel.TwinUiState
import com.batterytwin.viewmodel.TwinViewModel
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannerScreen(onBack: () -> Unit, vm: TwinViewModel = viewModel()) {
    val s by vm.ui.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    
    LaunchedEffect(Unit) { vm.recompute() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Intelligence Dashboard", color = TextMain, fontWeight = FontWeight.Black, fontSize = 22.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Kelly)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Night)
            )
        },
        containerColor = Night
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(horizontal = 20.dp)) {
            ScenarioBar(s.demo, vm)
            Spacer(Modifier.height(24.dp))
            PredictHero(s)
            Spacer(Modifier.height(28.dp))
            TabBar(tab, s.tasks.size + s.calendarTasks.size) { tab = it }
            Spacer(Modifier.height(24.dp))
            
            Crossfade(targetState = tab, label = "tab", animationSpec = tween(200)) { t ->
                when (t) {
                    0 -> ForecastTab(s)
                    1 -> PlanTabV2(s, vm)
                    else -> InsightsTab(s)
                }
            }
        }
    }
}

@Composable
private fun ScenarioBar(active: String?, vm: TwinViewModel) {
    val items = listOf(
        "Live" to null, "Commute" to "Commute",
        "Travel" to "Travel day", "Gaming" to "Gaming evening"
    )
    Column {
        Text(
            if (active == null) "MODE: REAL-TIME TRACKING" else "MODE: SIMULATED (${active})",
            color = if (active == null) TextDim else Kelly, 
            fontSize = 11.sp, 
            fontWeight = FontWeight.Black,
            letterSpacing = 1.2.sp
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEach { (label, key) ->
                Segment(label, key == active, Modifier.weight(1f)) {
                    if (key == null) vm.exitDemo() else vm.loadDemo(key)
                }
            }
        }
    }
}

@Composable
private fun TabBar(selected: Int, planCount: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Forest).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TabItem("Overview", Icons.Default.Analytics, selected == 0, Modifier.weight(1f)) { onSelect(0) }
        TabItem(if (planCount > 0) "Plan ($planCount)" else "Plan", Icons.AutoMirrored.Filled.List, selected == 1, Modifier.weight(1f)) { onSelect(1) }
        TabItem("Twin Engine", Icons.Default.Insights, selected == 2, Modifier.weight(1f)) { onSelect(2) }
    }
}

@Composable
private fun TabItem(label: String, icon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(42.dp).clip(RoundedCornerShape(12.dp))
            .background(if (selected) Night else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (selected) Kelly else TextDim, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, color = if (selected) Kelly else TextDim, fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
        }
    }
}

@Composable
private fun ForecastTab(s: TwinUiState) {
    val r = s.result
    val now = remember(r) { System.currentTimeMillis() }
    val stepMs = 5 * 60_000L
    val endMs = if (r != null) now + (r.p50.size - 1) * stepMs else now

    LazyColumn(verticalArrangement = Arrangement.spacedBy(28.dp), contentPadding = PaddingValues(bottom = 40.dp)) {
        if (r == null) {
            item { 
                Box(Modifier.fillMaxWidth().padding(60.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Kelly)
                }
            }
        } else {
            item { ResultTiles(r) }
            
            item { ChartCard(r, now, endMs, s.tasks + s.calendarTasks) }
            
            item { 
                PlanTimeline(s.tasks + s.calendarTasks, now, endMs)
            }

            if (s.recs.isNotEmpty()) {
                item {
                    Column {
                        Text("Recommended Actions", color = Kelly, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(Modifier.height(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            s.recs.forEach { rec ->
                                Card(Modifier.fillMaxWidth(), RoundedCornerShape(24.dp), CardDefaults.cardColors(containerColor = Forest)) {
                                    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(rec.title, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                            Text("Success odds: ${(rec.newProbability * 100).toInt()}%", color = TextDim, fontSize = 12.sp)
                                        }
                                        Box(Modifier.clip(RoundedCornerShape(10.dp)).background(Kelly.copy(alpha = 0.15f)).padding(horizontal = 10.dp, vertical = 6.dp)) {
                                            Text("+${rec.gainPct.toInt()}%", color = Kelly, fontWeight = FontWeight.Black, fontSize = 13.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartCard(r: SimResult, now: Long, endMs: Long, tasks: List<TwinTask>) {
    val stepMs = 5 * 60_000L
    val n = r.p50.size
    val tfmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    var zoom by rememberSaveable { mutableStateOf(false) }
    var selX by remember { mutableStateOf<Float?>(null) }
    var widthPx by remember { mutableIntStateOf(0) }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.1f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "alpha"
    )

    var lo = 0
    var hi = 100
    if (zoom) {
        lo = (floor(((r.p10.minOrNull() ?: 0.0) - 5).coerceAtLeast(0.0) / 10) * 10).toInt()
        hi = (ceil(((r.p90.maxOrNull() ?: 100.0) + 5).coerceAtMost(100.0) / 10) * 10).toInt()
        if (hi - lo < 20) { hi = (lo + 20).coerceAtMost(100); if (hi - lo < 20) lo = hi - 20 }
    }
    val span = (hi - lo).toDouble()

    val idx = selX?.takeIf { widthPx > 0 }
        ?.let { ((it / widthPx) * (n - 1)).roundToInt().coerceIn(0, n - 1) }

    UiPanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.ShowChart, null, tint = Kelly, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Battery Trajectory", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Analyze specific moments", color = TextDim, fontSize = 12.sp)
            }
            Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Night).clickable { zoom = !zoom }.padding(horizontal = 12.dp, vertical = 6.dp)) {
                Text(if (zoom) "Reset" else "Zoom", color = Kelly, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(20.dp))

        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Night).padding(16.dp)) {
            if (idx == null) {
                Text("Forecast until ${tfmt.format(Date(endMs))}", color = TextDim, fontSize = 14.sp)
            } else {
                val t = now + idx * stepMs
                val level = r.p50[idx].coerceIn(0.0, 100.0).toInt()
                val act = tasks.firstOrNull { t >= it.startMs && t < it.endMs }?.type?.label ?: "Baseline"
                Text("${tfmt.format(Date(t))} \u00b7 $level% \u00b7 $act",
                    color = Kelly, fontSize = 14.sp, fontWeight = FontWeight.Black)
            }
        }
        Spacer(Modifier.height(20.dp))

        Row(Modifier.fillMaxWidth().height(220.dp)) {
            Column(Modifier.width(36.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.End) {
                listOf(100, 75, 50, 25, 0).forEach { 
                    if (it in lo..hi) {
                        Text("$it%", color = TextDim, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Canvas(
                Modifier.weight(1f).fillMaxHeight().padding(start = 12.dp, top = 8.dp, bottom = 8.dp)
                    .onSizeChanged { widthPx = it.width }
                    .pointerInput(n) { detectTapGestures { selX = it.x } }
                    .pointerInput(n) {
                        detectHorizontalDragGestures(onDragStart = { selX = it.x }) { change, _ ->
                            selX = change.position.x.coerceIn(0f, size.width.toFloat())
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                fun x(i: Int) = if (n <= 1) 0f else w * i / (n - 1)
                fun y(v: Double) = h * (1f - ((v - lo) / span).coerceIn(0.0, 1.0).toFloat())
                val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 12f))

                // Modern Subtle Grid
                listOf(0.0, 25.0, 50.0, 75.0, 100.0).forEach {
                    if (it >= lo && it <= hi) {
                        val py = y(it)
                        drawLine(Color.White.copy(alpha = 0.04f), Offset(0f, py), Offset(w, py), 1f)
                    }
                }

                fun zoneBrush(alpha: Float): Brush = Brush.verticalGradient(
                    0f to Kelly.copy(alpha),
                    h * 0.6f to Amber.copy(alpha),
                    h to Danger.copy(alpha)
                )

                // Cyberpunk Area Fill under the curve
                val fillPath = Path().apply {
                    moveTo(x(0), h)
                    for (i in 0 until n) lineTo(x(i), y(r.p50[i]))
                    lineTo(x(n-1), h)
                    close()
                }
                drawPath(fillPath, Brush.verticalGradient(
                    colors = listOf(Kelly.copy(alpha = 0.15f), Color.Transparent),
                    startY = y(r.p50.maxOrNull() ?: 100.0),
                    endY = h
                ))

                // Shaded Band (Confidence Interval)
                val band = Path().apply {
                    moveTo(x(0), y(r.p90[0]))
                    for (i in 1 until n) lineTo(x(i), y(r.p90[i]))
                    for (i in n - 1 downTo 0) lineTo(x(i), y(r.p10[i]))
                    close()
                }
                drawPath(band, zoneBrush(0.08f))
                
                // Technical Confidence Borders
                val p90Path = Path().apply {
                    moveTo(x(0), y(r.p90[0]))
                    for (i in 1 until n) lineTo(x(i), y(r.p90[i]))
                }
                val p10Path = Path().apply {
                    moveTo(x(0), y(r.p10[0]))
                    for (i in 1 until n) lineTo(x(i), y(r.p10[i]))
                }
                drawPath(p90Path, zoneBrush(0.15f), style = Stroke(width = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))))
                drawPath(p10Path, zoneBrush(0.15f), style = Stroke(width = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))))

                // High-End Neon Main Line
                val linePath = Path().apply {
                    moveTo(x(0), y(r.p50[0]))
                    for (i in 1 until n) lineTo(x(i), y(r.p50[i]))
                }
                drawPath(linePath, zoneBrush(0.15f), style = Stroke(width = 24f, cap = StrokeCap.Round))
                drawPath(linePath, zoneBrush(0.4f), style = Stroke(width = 12f, cap = StrokeCap.Round))
                drawPath(linePath, zoneBrush(1f), style = Stroke(width = 4f, cap = StrokeCap.Round))

                // "Now" Glow Dot
                drawCircle(Night, 8f, Offset(x(0), y(r.p50[0])))
                drawCircle(Kelly, 5f, Offset(x(0), y(r.p50[0])))
                drawCircle(Kelly.copy(pulseAlpha), 18f, Offset(x(0), y(r.p50[0])))

                // Expected End Dot
                drawCircle(Night, 10f, Offset(x(n-1), y(r.p50[n-1])))
                drawCircle(zoneBrush(1f), 6f, Offset(x(n-1), y(r.p50[n-1])))
                drawCircle(zoneBrush(0.3f), 16f, Offset(x(n-1), y(r.p50[n-1])))

                // Fail Point Marker
                r.failTimeMs?.let { ft ->
                    val fx = w * ((ft - now).toFloat() / (endMs - now).coerceAtLeast(1L)).coerceIn(0f, 1f)
                    drawLine(Danger, Offset(fx, 0f), Offset(fx, h), 2f, pathEffect = dash)
                    drawCircle(Danger, 8f, Offset(fx, h))
                    drawCircle(Color.White, 3f, Offset(fx, h))
                }
                
                // Enhanced Interaction Marker
                idx?.let { i ->
                    val ix = x(i)
                    val iy = y(r.p50[i])
                    val i90 = y(r.p90[i])
                    val i10 = y(r.p10[i])

                    // Vertical scanning line
                    drawLine(
                        brush = Brush.verticalGradient(listOf(Color.Transparent, Kelly.copy(0.3f), Color.Transparent)),
                        start = Offset(ix, 0f), end = Offset(ix, h), strokeWidth = 2f
                    )

                    // Confidence range indicator at this point
                    drawLine(Kelly.copy(0.4f), Offset(ix, i90), Offset(ix, i10), 4f, cap = StrokeCap.Round)
                    drawCircle(Kelly, 4f, Offset(ix, i90))
                    drawCircle(Kelly, 4f, Offset(ix, i10))

                    // Main point
                    drawCircle(Night, 12f, Offset(ix, iy))
                    drawCircle(Kelly, 7f, Offset(ix, iy))
                    drawCircle(Kelly.copy(0.2f), 24f, Offset(ix, iy))
                }
            }
        }

        Row(Modifier.fillMaxWidth().padding(start = 48.dp, top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("NOW", color = TextDim, fontSize = 10.sp, fontWeight = FontWeight.Black)
            Text(tfmt.format(Date(endMs)).uppercase(), color = TextDim, fontSize = 10.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun PlanTabV2(s: TwinUiState, vm: TwinViewModel) {
    val now = remember { System.currentTimeMillis() }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(24.dp),
        contentPadding = PaddingValues(bottom = 40.dp)
    ) {
        item {
            QuickAddSection(title = if (s.demo != null) "Customize Simulation Plan" else "Add to Daily Plan") { type ->
                vm.addTask(type, 0, 60, false)
            }
        }

        if (s.suggestions.isNotEmpty()) {
            item {
                Column {
                    Text("Suggestions", color = Kelly, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(14.dp))
                    UiPanel {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            s.suggestions.forEach { sug ->
                                SuggestionRow(sug) { vm.addSuggestion(sug) }
                            }
                        }
                    }
                }
            }
        }

        item {
            Column {
                Text(if (s.demo != null) "Simulated Activities" else "Active Plan", color = Kelly, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(14.dp))
                if (s.tasks.isEmpty() && s.calendarTasks.isEmpty()) {
                    UiPanel {
                        Text(
                            "No activities planned yet. Add suggestions or wait for calendar events to appear.",
                            color = TextDim, fontSize = 14.sp, lineHeight = 20.sp
                        )
                    }
                }
            }
        }

        items(s.tasks, key = { it.id }) { t ->
            PlanItem(t, fromCalendar = false, now = now) {
                vm.removeTask(t.id)
            }
        }

        if (s.calendarTasks.isNotEmpty()) {
            item {
                Spacer(Modifier.height(8.dp))
                Text("From Calendar", color = TextDim, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
            }
            items(s.calendarTasks, key = { it.id }) { t ->
                PlanItem(t, fromCalendar = true, now = now) {}
            }
        }
    }
}

@Composable
private fun InsightsTab(s: TwinUiState) {
    val r = s.result
    LazyColumn(verticalArrangement = Arrangement.spacedBy(28.dp), contentPadding = PaddingValues(bottom = 40.dp)) {
        item {
            Column {
                Text("Twin Engine Performance", color = Kelly, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(14.dp))
                UiPanel {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Stat("Neural Fit", "${(s.calibration * 100).toInt()}%", Modifier.weight(1f))
                        Stat("Precision", "${s.maeMw.toInt()} mW", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Stat("Bat. Integrity", if (s.learnedCapacityMah > 0) "${(s.learnedCapacityMah * 100 / s.capacityMah)}%" else "CALIBRATING", Modifier.weight(1f))
                        val livePowerText = if (s.liveMw <= 0) "STANDBY" else "${s.liveMw.toInt()} mW"
                        Stat(if (s.charging) "CHARGING" else "LIVE DRAIN", livePowerText, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(
                        if (s.charging) "Analysis paused during charge. Hardware profiling will resume once unplugged."
                        else "Neural model is optimizing device power signatures based on your usage.",
                        color = TextDim, fontSize = 13.sp, lineHeight = 18.sp
                    )
                }
            }
        }

        r?.let { res ->
            item {
                Column {
                    Text("Predicted Energy Distribution", color = Kelly, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(14.dp))
                    UiPanel {
                        EnergyDistributionChart(res.drainByType)
                    }
                }
            }
        }
    }
}

@Composable
private fun Segment(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(38.dp).clip(RoundedCornerShape(10.dp))
            .background(if (selected) Kelly else Forest).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (selected) Night else TextDim, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
