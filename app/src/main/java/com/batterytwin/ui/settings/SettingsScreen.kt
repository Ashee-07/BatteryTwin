package com.batterytwin.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.batterytwin.data.TwinPrefs
import com.batterytwin.ui.theme.*
import com.batterytwin.viewmodel.BatteryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: BatteryViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val samplingInterval by viewModel.samplingInterval.collectAsState()
    val tempUnit by viewModel.tempUnit.collectAsState()
    val autoStart by viewModel.autoStartBoot.collectAsState()
    val showNotifications by viewModel.showNotifications.collectAsState()
    val batteryCapacity by viewModel.batteryCapacity.collectAsState()

    var showPrivacyDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", color = TextMain) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Moss)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Night)
            )
        },
        containerColor = Night
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SettingsSectionTitle("Data Collection")
            }
            
            item {
                IntervalSelector(samplingInterval) { viewModel.setSamplingInterval(it) }
            }

            item {
                SettingsToggleItem(
                    title = "Auto-start on boot",
                    subtitle = "Start service when device restarts",
                    checked = autoStart,
                    onCheckedChange = { viewModel.setAutoStartBoot(it) }
                )
            }

            item {
                SettingsActionItem(
                    title = "Usage Access",
                    subtitle = if (uiState.hasUsageAccess) "Granted" else "Tap to grant",
                    icon = Icons.Default.PrivacyTip,
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                )
            }

            item {
                SettingsSectionTitle("Privacy & Security")
            }

            item {
                SettingsActionItem(
                    title = "Data Security Policy",
                    subtitle = "See how we protect your privacy",
                    icon = Icons.Default.Shield,
                    onClick = { showPrivacyDialog = true }
                )
            }

            item {
                SettingsSectionTitle("Preferences")
            }

            item {
                SettingsToggleItem(
                    title = "Show Notifications",
                    subtitle = "Persistent notification while active",
                    checked = showNotifications,
                    onCheckedChange = { viewModel.setShowNotifications(it) }
                )
            }

            item {
                var textValue by remember(batteryCapacity) { 
                    mutableStateOf(if (batteryCapacity > 0) batteryCapacity.toString() else "") 
                }
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { 
                        textValue = it
                        it.toIntOrNull()?.let { mah -> 
                            if (mah >= 1000) {
                                viewModel.setBatteryCapacity(mah)
                                TwinPrefs(context).capacityMah = mah
                            }
                        }
                    },
                    label = { Text("Battery Capacity (mAh)", color = TextDim) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = appFieldColors()
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Temperature Units", color = TextMain)
                    SegmentedButtonGroup(
                        options = listOf("C", "F"),
                        selectedOption = tempUnit,
                        onOptionSelected = { viewModel.setTempUnit(it) }
                    )
                }
            }

            item {
                SettingsSectionTitle("Storage")
            }

            item {
                SettingsActionItem(
                    title = "Export to CSV",
                    subtitle = "Save all logged data points",
                    icon = Icons.Default.FileDownload,
                    onClick = { viewModel.exportData(context) }
                )
            }

            item {
                var showDialog by remember { mutableStateOf(false) }
                SettingsActionItem(
                    title = "Clear All Data",
                    subtitle = "Permanently delete all logs",
                    icon = Icons.Default.DeleteForever,
                    tint = Danger,
                    onClick = { showDialog = true }
                )
                if (showDialog) {
                    AlertDialog(
                        onDismissRequest = { showDialog = false },
                        title = { Text("Clear Data?", color = TextMain) },
                        text = { Text("This will delete all saved battery samples. This action cannot be undone.", color = TextDim) },
                        containerColor = Forest,
                        confirmButton = {
                            TextButton(onClick = { 
                                viewModel.clearData()
                                showDialog = false 
                            }) {
                                Text("Clear", color = Danger)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDialog = false }) {
                                Text("Cancel", color = TextMain)
                            }
                        }
                    )
                }
            }

            item {
                SettingsSectionTitle("About")
            }
            
            item {
                Column {
                    Text("BatteryTwin v1.0", style = MaterialTheme.typography.bodyLarge, color = TextMain)
                    Text(
                        "Intelligence-driven battery diagnostics.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextDim
                    )
                }
            }
        }
    }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(onDismiss = { showPrivacyDialog = false })
    }
}

@Composable
fun PrivacyPolicyDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Forest,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.VerifiedUser, null, tint = Kelly)
                Spacer(Modifier.width(12.dp))
                Text("Privacy & Security", color = TextMain, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                PrivacyDetailItem(
                    "Local Processing",
                    "BatteryTwin is designed with a 'Privacy-First' approach. All battery analysis and neural modeling happen directly on your device."
                )
                PrivacyDetailItem(
                    "No Data Transmission",
                    "We do not own any servers. Your usage statistics, battery logs, and calendar events never leave this device."
                )
                PrivacyDetailItem(
                    "Usage Access",
                    "Usage access is used exclusively to identify which apps are consuming the most power. This data is stored in a private local database and is not shared with any third parties."
                )
                PrivacyDetailItem(
                    "Security",
                    "Our local database is protected by Android's internal sandbox security, ensuring other apps cannot access your BatteryTwin logs."
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Understood", color = Kelly, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun PrivacyDetailItem(title: String, description: String) {
    Column(Modifier.padding(vertical = 8.dp)) {
        Text(title, color = Kelly, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(description, color = TextMain.copy(alpha = 0.8f), fontSize = 13.sp, lineHeight = 18.sp)
    }
}

@Composable
fun IntervalSelector(current: Long, onSelected: (Long) -> Unit) {
    val intervals = listOf(15L, 30L, 60L, 300L)
    val labels = mapOf(15L to "15s", 30L to "30s", 60L to "1m", 300L to "5m")
    
    Column {
        Text("Sampling Interval", style = MaterialTheme.typography.bodyLarge, color = TextMain)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            intervals.forEach { interval ->
                FilterChip(
                    selected = current == interval,
                    onClick = { onSelected(interval) },
                    label = { Text(labels[interval] ?: "") },
                    colors = appChipColors()
                )
            }
        }
    }
}

@Composable
fun SegmentedButtonGroup(options: List<String>, selectedOption: String, onOptionSelected: (String) -> Unit) {
    Row {
        options.forEachIndexed { index, option ->
            val shape = when (index) {
                0 -> RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)
                options.size - 1 -> RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)
                else -> RoundedCornerShape(0.dp)
            }
            Button(
                onClick = { onOptionSelected(option) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedOption == option) Moss else Night,
                    contentColor = TextMain
                ),
                shape = shape,
                modifier = Modifier.height(36.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Forest)
            ) {
                Text(option)
            }
        }
    }
}

@Composable
fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = Kelly,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

@Composable
fun SettingsToggleItem(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = TextMain)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextDim)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = appSwitchColors()
        )
    }
}

@Composable
fun SettingsActionItem(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: androidx.compose.ui.graphics.Color = Moss, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(title, style = MaterialTheme.typography.bodyLarge, color = TextMain)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextDim)
            }
        }
    }
}
