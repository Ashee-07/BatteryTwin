package com.batterytwin

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.batterytwin.collectors.BatteryCollector
import com.batterytwin.collectors.ContextCollector
import com.batterytwin.collectors.NetworkMonitor
import com.batterytwin.collectors.UsageCollector
import com.batterytwin.data.database.BatteryDatabase
import com.batterytwin.data.repository.BatteryRepository
import com.batterytwin.data.repository.SettingsRepository
import com.batterytwin.ui.dashboard.DashboardScreen
import com.batterytwin.ui.settings.SettingsScreen
import com.batterytwin.ui.planner.PlannerScreen
import com.batterytwin.ui.theme.BatteryTwinTheme
import com.batterytwin.ui.theme.Kelly
import com.batterytwin.ui.theme.Night
import com.batterytwin.viewmodel.BatteryViewModel
import com.batterytwin.viewmodel.TwinViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: BatteryViewModel by viewModels {
        val database = BatteryDatabase.getDatabase(applicationContext)
        val repository = BatteryRepository(database.batteryDao())
        val settingsRepository = SettingsRepository(applicationContext)
        val batteryCollector = BatteryCollector(applicationContext)
        val usageCollector = UsageCollector(applicationContext)
        val contextCollector = ContextCollector(applicationContext)
        val networkMonitor = NetworkMonitor(applicationContext)
        BatteryViewModel.Factory(
            repository,
            settingsRepository,
            batteryCollector,
            usageCollector,
            contextCollector,
            networkMonitor
        )
    }

    private val requestPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Install splash screen - we use the theme to make it a solid color (no logo)
        installSplashScreen()
        
        super.onCreate(savedInstanceState)
        
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Night.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Night.toArgb())
        )
        
        checkPermissions()

        setContent {
            BatteryTwinTheme {
                val isLoading by viewModel.isAppLoading.collectAsState()
                
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Night
                ) {
                    // Crossfade ensures a smooth transition between the loading sequence and the dashboard
                    Crossfade(
                        targetState = isLoading,
                        animationSpec = tween(1000, easing = FastOutSlowInEasing),
                        label = "app_startup"
                    ) { loading ->
                        if (loading) {
                            LoadingScreen()
                        } else {
                            BatteryTwinApp(viewModel)
                        }
                    }
                }
            }
        }
    }

    private fun checkPermissions() {
        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissions.add(Manifest.permission.READ_CALENDAR)

        val toRequest = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }.toTypedArray()

        if (toRequest.isNotEmpty()) {
            requestPermissionsLauncher.launch(toRequest)
        }
    }
}

@Composable
fun LoadingScreen() {
    val infiniteTransition = rememberInfiniteTransition(label = "loading")
    
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    val scanProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scan"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Night),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            // Background pulsing aura
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .scale(scale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Kelly.copy(alpha = 0.15f), Color.Transparent)
                        )
                    )
            )

            // Scanning ring
            CircularProgressIndicator(
                progress = { scanProgress },
                modifier = Modifier
                    .size(150.dp)
                    .rotate(rotation),
                color = Kelly,
                strokeWidth = 3.dp,
                strokeCap = StrokeCap.Round
            )

            // Branded Logo Box
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "B",
                    color = Color.White,
                    fontSize = 58.sp,
                    fontWeight = FontWeight.Black
                )
                // Activity Dot
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Kelly)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(56.dp))
        
        Text(
            text = "BatteryTwin",
            color = Color.White,
            fontSize = 32.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 4.sp
        )
        Text(
            text = "INITIALIZING INTELLIGENCE",
            color = Kelly,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 6.sp,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
fun BatteryTwinApp(batteryVm: BatteryViewModel) {
    val navController = rememberNavController()
    val twinVm: TwinViewModel = androidx.lifecycle.viewmodel.compose.viewModel()

    NavHost(navController, startDestination = "dashboard") {
        composable("dashboard") {
            DashboardScreen(
                viewModel = batteryVm,
                onNavigateToSettings = { navController.navigate("settings") },
                onNavigateToPlanner = { navController.navigate("planner") }
            )
        }
        composable("settings") { SettingsScreen(viewModel = batteryVm, onBack = { navController.popBackStack() }) }
        composable("planner") { 
            PlannerScreen(
                onBack = { navController.popBackStack() }, 
                vm = twinVm
            )
        }
    }
}
