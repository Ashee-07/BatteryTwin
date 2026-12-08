package com.batterytwin.ui.dashboard

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.batterytwin.data.database.Sample
import com.batterytwin.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs

private val HistAmber = Color(0xFFE6B84C)

@Composable
fun LevelHistoryCard(samples: List<Sample>) {
    val data = remember(samples) { samples.sortedBy { it.ts } }
    val tfmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    val anim = remember { Animatable(0f) }
    LaunchedEffect(Unit) { anim.animateTo(1f, tween(1000)) }
    val pulse by rememberInfiniteTransition(label = "pulse")
        .animateFloat(7f, 14f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "r")
    var selX by remember { mutableStateOf<Float?>(null) }
    var widthPx by remember { mutableIntStateOf(0) }

    Card(Modifier.fillMaxWidth().animateContentSize(), RoundedCornerShape(24.dp),
        CardDefaults.cardColors(containerColor = Forest)) {
        Column(Modifier.padding(20.dp)) {
            if (data.size < 2) {
                Text("Battery history", color = TextMain, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Collecting data… tap Start on the Twin Engine card. The chart appears after two samples.",
                    color = TextDim, fontSize = 13.sp)
                return@Column
            }

            val first = data.first(); val last = data.last()
            val t0 = first.ts; val t1 = maxOf(last.ts, t0 + 1)
            val spanMin = ((last.ts - first.ts) / 60_000).toInt()
            val rangeText = if (spanMin < 60) "Last $spanMin min" else "Last ${spanMin / 60} h ${spanMin % 60} min"
            val delta = last.level - first.level
            val (dText, dColor) = when {
                delta > 0 -> "+$delta%" to Kelly
                delta < 0 -> "$delta%" to HistAmber
                else -> "Steady" to TextDim
            }

            var lo = ((data.minOf { it.level } - 4).coerceAtLeast(0) / 5) * 5
            var hi = ((((data.maxOf { it.level } + 4).coerceAtMost(100)) + 4) / 5) * 5
            hi = hi.coerceAtMost(100)
            if (hi - lo < 20) { hi = (lo + 20).coerceAtMost(100); lo = (hi - 20).coerceAtLeast(0) }
            val mid = (lo + hi) / 2
            val span = (hi - lo).toFloat()

            val idx = selX?.takeIf { widthPx > 0 }?.let { sx ->
                val target = t0 + (sx / widthPx) * (t1 - t0)
                data.indices.minByOrNull { abs(data[it].ts - target) }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Battery history", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(rangeText, color = TextDim, fontSize = 12.sp)
                }
                Box(Modifier.clip(RoundedCornerShape(10.dp)).background(dColor.copy(alpha = 0.18f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)) {
                    Text(dText, color = dColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Night).padding(10.dp)) {
                val now = System.currentTimeMillis()
                val newest = data.last()
                val label = if (now - newest.ts > 120_000L) {
                    "Last logged ${newest.level}% at ${tfmt.format(Date(newest.ts))}  ·  tap the chart for any moment"
                } else {
                    "Now ${newest.level}%  ·  tap the chart to see any moment"
                }
                Text(
                    idx?.let { "${tfmt.format(Date(data[it].ts))}  ·  ${data[it].level}%" }
                        ?: label,
                    color = if (idx == null) TextDim else TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(10.dp))

            Row(Modifier.fillMaxWidth().height(150.dp)) {
                Column(Modifier.width(36.dp).fillMaxHeight().padding(end = 6.dp),
                    verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.End) {
                    listOf(hi, mid, lo).forEach { Text("$it%", color = TextDim, fontSize = 11.sp) }
                }
                Canvas(
                    Modifier.weight(1f).fillMaxHeight().padding(vertical = 7.dp)
                        .onSizeChanged { widthPx = it.width }
                        .pointerInput(data.size) { detectTapGestures { selX = it.x } }
                        .pointerInput(data.size) {
                            detectHorizontalDragGestures(onDragStart = { selX = it.x }) { c, _ ->
                                selX = c.position.x.coerceIn(0f, size.width.toFloat())
                            }
                        }
                ) {
                    val w = size.width; val h = size.height
                    fun x(i: Int) = w * (data[i].ts - t0).toFloat() / (t1 - t0).toFloat()
                    fun y(l: Int) = h * (1f - ((l - lo) / span).coerceIn(0f, 1f))
                    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))

                    listOf(lo, mid, hi).forEach {
                        drawLine(Moss.copy(alpha = 0.4f), Offset(0f, y(it)), Offset(w, y(it)), 2f, pathEffect = dash)
                    }
                    clipRect(0f, 0f, w * anim.value, h) {
                        val line = Path().apply {
                            moveTo(x(0), y(data[0].level))
                            for (i in 1 until data.size) lineTo(x(i), y(data[i].level))
                        }
                        val fill = Path().apply {
                            addPath(line); lineTo(x(data.size - 1), h); lineTo(x(0), h); close()
                        }
                        drawPath(fill, Brush.verticalGradient(listOf(Kelly.copy(alpha = 0.35f), Color.Transparent), 0f, h))
                        drawPath(line, Kelly, style = Stroke(width = 6f, cap = StrokeCap.Round))
                    }
                    val lp = Offset(x(data.size - 1), y(last.level))
                    drawCircle(Kelly.copy(alpha = 0.3f), pulse * 2f, lp)
                    drawCircle(Night, 11f, lp); drawCircle(Kelly, 7f, lp)
                    idx?.let { i ->
                        drawLine(TextMain.copy(alpha = 0.7f), Offset(x(i), 0f), Offset(x(i), h), 3f)
                        val c = Offset(x(i), y(data[i].level))
                        drawCircle(Night, 12f, c); drawCircle(TextMain, 8f, c)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(start = 36.dp, top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(0f, 0.5f, 1f).forEach {
                    Text(tfmt.format(Date(t0 + ((t1 - t0) * it).toLong())), color = TextDim, fontSize = 11.sp)
                }
            }
        }
    }
}
