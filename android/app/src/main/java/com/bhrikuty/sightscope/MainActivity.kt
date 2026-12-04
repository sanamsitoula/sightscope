package com.bhrikuty.sightscope

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.bhrikuty.sightscope.theme.SightScopeTheme
import com.bhrikuty.sightscope.ui.screens.AcuityFlowScreen
import com.bhrikuty.sightscope.ui.screens.CalibrationScreen
import com.bhrikuty.sightscope.ui.screens.ColorVisionScreen
import com.bhrikuty.sightscope.ui.screens.ContrastScreen
import com.bhrikuty.sightscope.ui.screens.DepthPerceptionScreen
import com.bhrikuty.sightscope.ui.screens.DisclaimerScreen
import com.bhrikuty.sightscope.ui.screens.EducationScreen
import com.bhrikuty.sightscope.ui.screens.EyeFatigueScreen
import com.bhrikuty.sightscope.ui.screens.EyeWellnessScreen
import com.bhrikuty.sightscope.ui.screens.HistoryScreen
import com.bhrikuty.sightscope.ui.screens.HomeDashboardScreen
import com.bhrikuty.sightscope.ui.screens.MotionPerceptionScreen
import com.bhrikuty.sightscope.ui.screens.PeripheralVisionScreen
import com.bhrikuty.sightscope.ui.screens.PrivacyScreen
import com.bhrikuty.sightscope.ui.screens.ProfileScreen
import com.bhrikuty.sightscope.ui.screens.ReactionTimeScreen
import com.bhrikuty.sightscope.ui.screens.TrendsScreen
import com.bhrikuty.sightscope.ui.screens.VisualAttentionScreen
import com.bhrikuty.sightscope.ui.screens.VisualMemoryScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SightScopeTheme {
                SightScopeRoot()
            }
        }
    }
}

@Composable
fun SightScopeRoot() {
    val app = LocalContext.current.applicationContext as SightScopeApp
    var disclaimerAccepted by remember { mutableStateOf(app.prefs.disclaimerAccepted) }

    if (!disclaimerAccepted) {
        DisclaimerScreen(
            onAccepted = {
                app.prefs.disclaimerAccepted = true
                disclaimerAccepted = true
            }
        )
        return
    }

    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = "home",
        modifier = Modifier.safeDrawingPadding()
    ) {
        composable("home") {
            HomeDashboardScreen(onNavigate = { route -> navController.navigate(route) })
        }
        composable("calibration") { CalibrationScreen(onBack = { navController.popBackStack() }) }
        composable("history") { HistoryScreen(onBack = { navController.popBackStack() }) }
        composable("trends") { TrendsScreen(onBack = { navController.popBackStack() }) }
        composable("profile") { ProfileScreen(onBack = { navController.popBackStack() }) }
        composable("education") { EducationScreen(onBack = { navController.popBackStack() }) }
        composable("privacy") { PrivacyScreen(onBack = { navController.popBackStack() }) }
        composable("wellness") { EyeWellnessScreen(onBack = { navController.popBackStack() }) }
        composable("test/visual_acuity") { AcuityFlowScreen(isNearVision = false, onBack = { navController.popBackStack() }) }
        composable("test/near_vision") { AcuityFlowScreen(isNearVision = true, onBack = { navController.popBackStack() }) }
        composable("test/contrast") { ContrastScreen(onBack = { navController.popBackStack() }) }
        composable("test/color_vision") { ColorVisionScreen(onBack = { navController.popBackStack() }) }
        composable("test/reaction_time") { ReactionTimeScreen(onBack = { navController.popBackStack() }) }
        composable("test/depth") { DepthPerceptionScreen(onBack = { navController.popBackStack() }) }
        composable("test/peripheral") { PeripheralVisionScreen(onBack = { navController.popBackStack() }) }
        composable("test/attention") { VisualAttentionScreen(onBack = { navController.popBackStack() }) }
        composable("test/memory") { VisualMemoryScreen(onBack = { navController.popBackStack() }) }
        composable("test/motion") { MotionPerceptionScreen(onBack = { navController.popBackStack() }) }
        composable("test/fatigue") { EyeFatigueScreen(onBack = { navController.popBackStack() }) }
    }
}
