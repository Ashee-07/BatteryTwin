package com.batterytwin.ui.planner

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.batterytwin.domain.twin.*
import com.batterytwin.ui.theme.*
import com.batterytwin.viewmodel.Suggestion
import com.batterytwin.viewmodel.TwinUiState
import java.text.SimpleDateFormat
import java.util.*

private val AmberColor = Color(0xFFE6B84C)

private fun verdictColor(v: Verdict?) = when (v) {
    Verdict.SAFE -> Kelly
    Verdict.RISKY -> AmberColor
    Verdict.WILL_NOT_MAKE_IT -> Danger
    null -> TextDim
}

fun getActivityIcon(type: ActivityType): ImageVector = when(type) {
    ActivityType.BROWSING -> Icons.Default.Language
    ActivityType.NAVIGATION -> Icons.Default.Explore
    ActivityType.VIDEO_CALL -> Icons.Default.VideoCall
    ActivityType.STREAMING -> Icons.Default.PlayCircle
    ActivityType.GAMING -> Icons.Default.SportsEsports
    ActivityType.MUSIC -> Icons.Default.MusicNote
    ActivityType.CAMERA -> Icons.Default.PhotoCamera
    ActivityType.HOTSPOT -> Icons.Default.WifiTethering
    else -> Icons.Default.Bolt
}

@Composable
fun UiPanel(modifier: Modifier = Modifier, color: Color = Forest, content: @Composable ColumnScope.() -> Unit) =
    Card(
        modifier = Modifier.fillMaxWidth().animateContentSize().then(modifier),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = color)
    ) {
        Column(Modifier.padding(24.dp), content = content)
    }

@Composable
fun PredictHero(s: TwinUiState) {
    val r = s.result
    val color by animateColorAsState(verdictColor(r?.verdict), tween(500), label = "vcol")
    val pct by animateIntAsState(((r?.probability ?: 0.0) * 100).toInt(), tween(700), label = "vpct")
    val tfmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    val gradient = Brush.verticalGradient(listOf(color.copy(alpha = 0.2f), Night))

    Card(
        modifier = Modifier.fillMaxWidth(), 
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        colors = CardDefaults.cardColors(containerColor = Night)
    ) {
        Column(Modifier.background(gradient).padding(24.dp)) {
            if (r == null) {
                Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Kelly, strokeWidth = 4.dp)
                }
                return@Column
            }

            val end = r.endP50.coerceIn(0.0, 100.0).toInt()
            val chargeTxt = tfmt.format(Date(s.chargeAtMs))
            val (headline, detail) = when (r.verdict) {
                Verdict.SAFE -> "Ready to go" to "Battery should have ~$end% left when you charge at $chargeTxt."
                Verdict.RISKY -> "Tight Margin" to "It's a close call. You may reach $chargeTxt with ~$end%, but it might run out."
                Verdict.WILL_NOT_MAKE_IT -> "Insufficient" to ("Your phone will run out before your planned charge at $chargeTxt.")
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(headline, color = color, fontSize = 32.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(6.dp))
                    Text(detail, color = TextMain, fontSize = 15.sp, lineHeight = 20.sp)
                }
                Spacer(Modifier.width(16.dp))
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { pct / 100f },
                        modifier = Modifier.size(80.dp),
                        color = color,
                        trackColor = color.copy(alpha = 0.1f),
                        strokeWidth = 10.dp,
                        strokeCap = StrokeCap.Round
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${pct}%", color = color, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        Text("chance", color = color.copy(alpha = 0.7f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp).clip(RoundedCornerShape(14.dp))
                    .background(Night.copy(alpha = 0.5f)).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Shield, null, tint = Kelly, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                Text("Secure Intelligence: Processed Locally", style = MaterialTheme.typography.labelSmall, color = TextDim, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun ResultTiles(r: SimResult) {
    val c = verdictColor(r.verdict)
    val startLv = r.p50.first().coerceIn(0.0, 100.0)
    val endLv = r.p50.last().coerceIn(0.0, 100.0)
    val lo = r.endP10.coerceIn(0.0, 100.0).toInt()
    val hi = r.endP90.coerceIn(0.0, 100.0).toInt()

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SmallTile("Currently", "${startLv.toInt()}%", Icons.Default.BatteryStd, Modifier.weight(1f))
        Column(
            Modifier.weight(1.5f).clip(RoundedCornerShape(24.dp))
                .background(Forest).border(2.dp, c.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("EXPECTED AT CHARGE", color = c, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Text("${endLv.toInt()}%", color = c, fontSize = 36.sp, fontWeight = FontWeight.Black)
            Text("likely $lo–$hi%", color = TextDim, fontSize = 12.sp)
        }
        SmallTile("Est. Use", "${(startLv - endLv).toInt().coerceAtLeast(0)}%", Icons.Default.Bolt, Modifier.weight(1f))
    }
}

@Composable
private fun SmallTile(label: String, value: String, icon: ImageVector, modifier: Modifier) {
    Column(
        modifier = Modifier.clip(RoundedCornerShape(24.dp)).background(Forest).padding(vertical = 16.dp).then(modifier),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = TextDim, modifier = Modifier.size(16.dp))
        Spacer(Modifier.height(4.dp))
        Text(value, color = TextMain, fontWeight = FontWeight.Black, fontSize = 24.sp)
        Text(label, color = TextDim, fontSize = 12.sp)
    }
}

@Composable
fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(Forest).padding(16.dp).then(modifier),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(label, color = TextDim, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun PlanTimeline(tasks: List<TwinTask>, nowMs: Long, endMs: Long) {
    val total = (endMs - nowMs).coerceAtLeast(1L).toFloat()
    val visible = tasks.filter { it.endMs > nowMs && it.startMs < endMs }.sortedBy { it.startMs }
    val tfmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    
    UiPanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.EventNote, null, tint = Kelly, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text("Journey Schedule", color = TextMain, fontWeight = FontWeight.Black, fontSize = 16.sp)
        }
        Spacer(Modifier.height(20.dp))
        
        if (visible.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(16.dp))
                    .background(Night).border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("Standard use only (no plan added)", color = TextDim, fontSize = 14.sp)
            }
        } else {
            val rowEnds = mutableListOf<Long>()
            val placed = visible.map { t ->
                var row = rowEnds.indexOfFirst { it <= t.startMs }
                if (row == -1) { 
                    rowEnds.add(t.endMs)
                    row = rowEnds.size - 1 
                } else {
                    rowEnds[row] = t.endMs
                }
                t to row
            }
            
            val maxRows = 5
            val actualRows = rowEnds.size.coerceAtMost(maxRows)
            val rowH = 40.dp
            val rowS = 12.dp
            val padV = 16.dp
            
            val containerHeight = (padV * 2) + (rowH * actualRows) + (rowS * (actualRows - 1).coerceAtLeast(0))
            
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(containerHeight)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Night)
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
            ) {
                val chartOffset = 48.dp
                val drawWidth = maxWidth - chartOffset
                
                // Hour grid lines for context
                val oneHour = 3600000f
                var gridTime = ((nowMs / oneHour).toLong() + 1) * oneHour
                while (gridTime < endMs) {
                    val r = (gridTime - nowMs).toFloat() / total
                    if (r in 0f..1f) {
                        val gx = chartOffset + drawWidth * r
                        Box(Modifier.offset(x = gx).fillMaxHeight().width(1.dp).background(Color.White.copy(alpha = 0.04f)))
                    }
                    gridTime += oneHour.toLong()
                }

                // NOW marker line
                Box(Modifier.offset(x = chartOffset).fillMaxHeight().width(2.dp).background(Kelly.copy(alpha = 0.5f)))

                placed.forEach { (t, row) ->
                    if (row < maxRows) {
                        val start = ((t.startMs - nowMs).toFloat() / total).coerceIn(0f, 1f)
                        val end = ((t.endMs - nowMs).toFloat() / total).coerceIn(0f, 1f)
                        
                        val bx = chartOffset + drawWidth * start
                        val bw = drawWidth * (end - start)
                        val by = padV + (rowH + rowS) * row

                        if (bw > 2.dp) {
                            val color = when (t.type) {
                                ActivityType.GAMING -> Danger
                                ActivityType.STREAMING -> AmberColor
                                ActivityType.NAVIGATION -> Color(0xFF4A90E2)
                                ActivityType.VIDEO_CALL -> Kelly
                                else -> if (t.onWifi) Kelly else Moss
                            }
                            val contentColor = if (color == AmberColor || color == Kelly) Night else Color.White
                            
                            Box(
                                modifier = Modifier
                                    .offset(x = bx, y = by)
                                    .width(bw.coerceAtLeast(4.dp))
                                    .height(rowH)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.8f), color)))
                                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Icon(getActivityIcon(t.type), null, tint = contentColor, modifier = Modifier.size(18.dp))
                                    if (bw > 80.dp) {
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = t.type.label,
                                            color = contentColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 48.dp, top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("NOW", color = TextDim, fontSize = 10.sp, fontWeight = FontWeight.Black)
                Text(tfmt.format(Date(endMs)).uppercase(), color = TextDim, fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun QuickAddSection(title: String = "Add to Simulation Plan", onAdd: (ActivityType) -> Unit) {
    val types = listOf(
        ActivityType.NAVIGATION, ActivityType.STREAMING, 
        ActivityType.GAMING, ActivityType.CAMERA, 
        ActivityType.VIDEO_CALL, ActivityType.BROWSING,
        ActivityType.MUSIC, ActivityType.HOTSPOT
    )
    val sortedTypes = types.sortedBy { it.label }
    Column {
        Text(title, color = Kelly, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            sortedTypes.forEach { type ->
                Card(
                    onClick = { onAdd(type) },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Forest),
                    modifier = Modifier.width(90.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 16.dp).fillMaxWidth()
                    ) {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(Night), contentAlignment = Alignment.Center) {
                            Icon(getActivityIcon(type), null, tint = Kelly, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(type.label.split(" ").first(), color = TextMain, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun EnergyDistributionChart(drainByType: Map<String, Double>) {
    val items = drainByType.entries.sortedByDescending { it.value }
    val maxVal = items.maxOfOrNull { it.value }?.coerceAtLeast(0.1) ?: 1.0

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        items.forEach { (label, value) ->
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val icon = when(label.lowercase()) {
                            "screen" -> Icons.Default.Screenshot
                            "radio", "cellular", "network" -> Icons.Default.CellTower
                            "wifi" -> Icons.Default.Wifi
                            "system", "baseline" -> Icons.Default.Settings
                            else -> Icons.Default.Bolt
                        }
                        Icon(icon, null, tint = Kelly, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(label.uppercase(), color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    }
                    Text("${"%.1f".format(value)}%", color = Kelly, fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(Night)) {
                    val progress = (value / maxVal).toFloat().coerceIn(0f, 1f)
                    Box(
                        Modifier.fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(Kelly.copy(alpha = 0.4f), Kelly)))
                    )
                }
            }
        }
    }
}

@Composable
fun SuggestionRow(s: Suggestion, onAdd: () -> Unit) {
    val diff = (System.currentTimeMillis() - s.lastUsedMs) / 60_000L
    val timeTxt = if (diff < 1) "Just now" else "$diff min ago"

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(Night), contentAlignment = Alignment.Center) {
            Icon(getActivityIcon(s.type), null, tint = Kelly, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(s.label, color = TextMain, fontWeight = FontWeight.Black, fontSize = 15.sp)
            Text(timeTxt, color = TextDim, fontSize = 12.sp)
        }
        if (s.isAdded) {
            Text("Added", color = Kelly, fontWeight = FontWeight.Bold, fontSize = 14.sp, 
                modifier = Modifier.padding(horizontal = 12.dp))
        } else {
            IconButton(onClick = onAdd) {
                Icon(Icons.Default.AddCircle, null, tint = Kelly)
            }
        }
    }
}

@Composable
fun PlanItem(t: TwinTask, fromCalendar: Boolean, now: Long, onDelete: () -> Unit) {
    val tfmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    val mins = ((t.startMs - now) / 60_000).toInt()
    val whenText = when {
        mins <= 0 -> "In progress, ends ${tfmt.format(Date(t.endMs))}"
        mins < 60 -> "Starts in $mins min"
        else -> "Starts ${tfmt.format(Date(t.startMs))}"
    } + " \u00b7 ${t.durationMin} min"
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp), 
        colors = CardDefaults.cardColors(containerColor = Forest),
        border = BorderStroke(1.dp, Moss.copy(alpha = 0.3f))
    ) {
        Row(Modifier.padding(start = 20.dp, top = 14.dp, bottom = 14.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(Night), contentAlignment = Alignment.Center) {
                Icon(getActivityIcon(t.type), null, tint = Kelly, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(t.type.label + if (t.onWifi) " (Wi-Fi)" else "", color = TextMain, fontWeight = FontWeight.Black, fontSize = 16.sp)
                Text(whenText + if (fromCalendar) " \u00b7 calendar" else "", color = TextDim, fontSize = 13.sp)
            }
            if (!fromCalendar) {
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(Danger.copy(alpha = 0.1f)).clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.DeleteOutline, "Remove", tint = Danger, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
