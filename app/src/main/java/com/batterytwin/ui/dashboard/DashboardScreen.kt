package com.batterytwin.ui.dashboard

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.batterytwin.collectors.NetType
import com.batterytwin.domain.model.BatteryData
import com.batterytwin.ui.theme.*
import com.batterytwin.viewmodel.BatteryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: BatteryViewModel,
    onNavigateToSettings: () -> Unit,
    onNavigateToPlanner: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val sampleCount by viewModel.sampleCount.collectAsState()
    val isRunning by viewModel.isServiceRunning.collectAsState()
    val networkType by viewModel.networkType.collectAsState()
    val recentSamples by viewModel.recentSamples.collectAsState()
    val hasSeenUsageGuide by viewModel.hasSeenUsageGuide.collectAsState()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("B", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(Kelly)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("BatteryTwin", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextMain)
                            Text("Predictive Intelligence", style = MaterialTheme.typography.labelMedium, color = TextDim)
                        }
                    }
                },
                actions = {
                    if (sampleCount > 0) {
                        IconButton(onClick = { viewModel.exportData(context) }) {
                            Icon(Icons.Default.Share, contentDescription = "Export CSV", tint = Kelly)
                        }
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Kelly)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Night
                )
            )
        },
        containerColor = Night
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Spacer(modifier = Modifier.height(8.dp)) }

            if (!uiState.hasUsageAccess) {
                item {
                    if (!hasSeenUsageGuide) {
                        FirstTimeUsageGuide(
                            onDismiss = { viewModel.dismissUsageGuide() },
                            onGrant = {
                                viewModel.dismissUsageGuide()
                                context.startActivity(
                                    Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        )
                    } else {
                        UsageAccessBanner {
                            context.startActivity(
                                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                }
            }

            // A. Battery Overview Card
            item {
                BatteryOverviewCard(uiState.batteryData)
            }

            // B. Historical Chart Card
            item {
                LevelHistoryCard(recentSamples)
            }

            // C. Service Control Card
            item {
                ServiceControlCard(
                    isRunning = isRunning,
                    sampleCount = sampleCount,
                    onToggle = { viewModel.toggleService(context) },
                    onPredict = onNavigateToPlanner
                )
            }

            // D. Live Telemetry section
            item {
                Text(
                    text = "Live Telemetry",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextMain,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            item {
                TelemetryGrid(uiState.batteryData, networkType, uiState.topApp, uiState.screenOn)
            }

            // Notice when no data is available to share
            if (sampleCount == 0) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "There is not Data to share",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextDim,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Privacy Reassurance Badge
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.VerifiedUser, 
                        null, 
                        tint = Kelly.copy(alpha = 0.5f), 
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Privacy Protected · Local Analysis Only",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextDim.copy(alpha = 0.7f)
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
fun FirstTimeUsageGuide(onDismiss: () -> Unit, onGrant: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "blink")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Night),
        border = androidx.compose.foundation.BorderStroke(2.dp, Kelly.copy(alpha = alpha))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(80.dp)
                        .scale(1f + alpha * 0.5f)
                        .clip(CircleShape)
                        .background(Kelly.copy(alpha = 0.1f))
                )
                Icon(
                    Icons.Default.AdsClick,
                    contentDescription = null,
                    tint = Kelly,
                    modifier = Modifier.size(40.dp)
                )
            }
            
            Spacer(Modifier.height(20.dp))
            
            Text(
                "Unlock Intelligence",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = TextMain,
                textAlign = TextAlign.Center
            )
            
            Spacer(Modifier.height(8.dp))
            
            Text(
                "To accurately simulate your battery life, BatteryTwin needs to understand your app usage patterns. Please grant access in settings.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextDim,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )

            // Privacy & Security reassurance
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Forest.copy(alpha = 0.5f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Shield, null, tint = Kelly, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Privacy First: Your usage data is processed 100% locally and never leaves this device.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextDim
                )
            }
            
            Spacer(Modifier.height(28.dp))
            
            Button(
                onClick = onGrant,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Kelly, contentColor = Night)
            ) {
                Text("Enable Usage Tracking", fontWeight = FontWeight.Black, fontSize = 16.sp)
            }
            
            TextButton(onClick = onDismiss, modifier = Modifier.padding(top = 8.dp)) {
                Text("Dismiss guide", color = TextDim, fontSize = 14.sp)
            }
        }
    }
}

@Composable
fun UsageAccessBanner(onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Danger.copy(alpha = 0.1f)),
        border = androidx.compose.foundation.BorderStroke(1.dp, Danger)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = Danger)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("Grant usage access", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = TextMain)
                Text("Required to log the top foreground app", style = MaterialTheme.typography.labelSmall, color = TextDim)
            }
        }
    }
}

@Composable
fun BatteryOverviewCard(data: BatteryData?) {
    val level = data?.level ?: 0
    val isCharging = data?.isCharging == true
    val batteryColor = Kelly

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Forest)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center) {
                // 1. "Sport" Background FX
                val infiniteTransition = rememberInfiniteTransition(label = "charging_fx")
                val glowAlpha by infiniteTransition.animateFloat(
                    initialValue = 0.1f,
                    targetValue = if (isCharging) 0.5f else 0.2f,
                    animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
                    label = "glow"
                )
                val glowScale by infiniteTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = if (isCharging) 1.3f else 1.1f,
                    animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                    label = "scale"
                )

                Box(
                    modifier = Modifier
                        .size(170.dp)
                        .scale(glowScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Kelly.copy(alpha = glowAlpha * 0.5f), Color.Transparent)
                            )
                        )
                )

                // 2. High-Performance Spring Progress Ring
                val progress by animateFloatAsState(
                    targetValue = level / 100f,
                    animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "ring"
                )
                
                Canvas(Modifier.size(160.dp)) {
                    // Static Track
                    drawArc(
                        color = Night.copy(alpha = 0.4f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Dynamic Progress
                    drawArc(
                        color = batteryColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // 3. Charging "Speed" Effects
                if (isCharging) {
                    val rotation by infiniteTransition.animateFloat(
                        initialValue = 0f, targetValue = 360f,
                        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing)),
                        label = "rot"
                    )
                    
                    // High-speed energy sweep
                    Canvas(Modifier.size(160.dp).rotate(rotation)) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                0f to Color.Transparent,
                                0.2f to Color.White.copy(alpha = 0.8f),
                                0.4f to Color.Transparent,
                                center = center
                            ),
                            startAngle = 0f,
                            sweepAngle = 90f,
                            useCenter = false,
                            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Rising Particles
                    repeat(10) { index ->
                        val bubbleAlpha by infiniteTransition.animateFloat(
                            initialValue = 0f, targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(800, delayMillis = index * 100),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "b_alpha"
                        )
                        val bubbleOffset by infiniteTransition.animateFloat(
                            initialValue = 0f, targetValue = -80f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(800, delayMillis = index * 100),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "b_offset"
                        )

                        Canvas(Modifier.size(120.dp)) {
                            drawCircle(
                                color = Color.White.copy(alpha = bubbleAlpha * 0.6f),
                                radius = (2 + (index % 4)).dp.toPx(),
                                center = Offset(
                                    x = size.width / 2 + (index - 5) * 14f,
                                    y = size.height / 2 + 30f + bubbleOffset
                                )
                            )
                        }
                    }
                }

                // 4. Text Display
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$level%",
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Black,
                        fontSize = 46.sp,
                        color = TextMain
                    )
                    
                    Text(
                        text = powerText(data),
                        color = Kelly,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isCharging) {
                            Icon(Icons.Default.Bolt, null, tint = Kelly, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            text = chargeLabel(data),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isCharging) Kelly else TextDim
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TelemetryItem(
                    label = "Voltage",
                    value = "${if (data?.voltageApprox == true) "~" else ""}${"%.2f".format(data?.voltageV ?: 0f)}V",
                    icon = Icons.Default.Bolt
                )
                TelemetryItem(
                    label = "Temp",
                    value = "${data?.temperatureC ?: 0f}°C",
                    icon = Icons.Default.DeviceThermostat
                )
                TelemetryItem(
                    label = "Current",
                    value = currentText(data),
                    icon = Icons.Default.MonitorHeart
                )
            }
        }
    }
}

@Composable
fun TelemetryItem(label: String, value: String, icon: ImageVector) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = Moss, modifier = Modifier.size(20.dp))
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = TextMain)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextDim)
    }
}

@Composable
fun ServiceControlCard(isRunning: Boolean, sampleCount: Int, onToggle: () -> Unit, onPredict: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Forest
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isRunning) {
                        val a by rememberInfiniteTransition(label = "live")
                            .animateFloat(0.3f, 1f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "a")
                        Box(Modifier.size(10.dp).clip(CircleShape).background(Kelly.copy(alpha = a)))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = if (isRunning) "Twin Engine Active" else "Twin Engine Stopped",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isRunning) Kelly else Danger
                    )
                }
                Text(
                    text = "$sampleCount data points logged",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextDim
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onPredict,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Kelly)
                ) {
                    Text("Predict", color = Kelly)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onToggle,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRunning) Danger else Kelly,
                        contentColor = Night
                    )
                ) {
                    Text(if (isRunning) "Stop" else "Start")
                }
            }
        }
    }
}

@Composable
fun TelemetryGrid(data: BatteryData?, netType: NetType, topApp: String?, screenOn: Boolean) {
    val netString = when (netType.name) {
        "WIFI" -> "Online · Wi-Fi"
        "CELLULAR" -> "Online · Cellular"
        "OTHER" -> "Online · Other"
        else -> "Offline"
    }
    val netIcon = when (netType.name) {
        "WIFI" -> Icons.Default.Wifi
        "CELLULAR" -> Icons.Default.SignalCellularAlt
        else -> Icons.Default.SignalCellularOff
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusCard(Modifier.weight(1f), "Plugged", getPluggedString(data?.plugType ?: 0), Icons.Default.Bolt)
            StatusCard(Modifier.weight(1f), "Health", getHealthString(data?.health ?: 1), Icons.Default.MonitorHeart)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusCard(Modifier.weight(1f), "Network", netString, netIcon)
            StatusCard(Modifier.weight(1f), "Screen", if (screenOn) "Active" else "Idle", Icons.Default.Screenshot)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusCard(Modifier.weight(1f), "Temperature", "${data?.temperatureC ?: 0f}°C", Icons.Default.DeviceThermostat)
            StatusCard(Modifier.weight(1f), "Voltage (${data?.voltageSource ?: "-"})", 
                "${if (data?.voltageApprox == true) "~" else ""}${"%.2f".format(data?.voltageV ?: 0f)} V", 
                Icons.Default.ElectricBolt)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusCard(Modifier.weight(1f), "Current (${data?.currentSource?.removePrefix("derived-") ?: "-"})", currentText(data), Icons.Default.MonitorHeart)
            StatusCard(Modifier.weight(1f), "Top App", topApp?.substringAfterLast('.') ?: "None", Icons.Default.Apps)
        }
    }
}

fun getPluggedString(type: Int): String = when (type) {
    1 -> "AC"
    2 -> "USB"
    4 -> "Wireless"
    else -> "None"
}

fun getHealthString(health: Int): String = when (health) {
    2 -> "Good"
    3 -> "Overheat"
    4 -> "Dead"
    5 -> "Over Voltage"
    else -> "Monitoring"
}

@Composable
fun StatusCard(modifier: Modifier, title: String, status: String, icon: ImageVector) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Forest)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = Moss, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelSmall, color = TextDim)
                Text(status, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = TextMain, maxLines = 1)
            }
        }
    }
}
