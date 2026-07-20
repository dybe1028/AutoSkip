package com.dybe.autoskip

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.dybe.autoskip.screens.DashboardScreen
import com.dybe.autoskip.screens.SetupScreen
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val navController = rememberNavController()
            NavHost(navController = navController, startDestination = "setup") {
                composable("setup") { SetupScreen(navController) }
                composable("dashboard") { DashboardScreen() }
            }
        }
    }
}