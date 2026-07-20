package com.dybe.autoskip.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavController
import com.dybe.autoskip.utils.isAccessibilityEnabled

@Composable
fun SetupScreen(navController: NavController) {
    val context = LocalContext.current
    var isGranted by remember { mutableStateOf(isAccessibilityEnabled(context)) }

    // Re-check permission when the user returns to the app
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        isGranted = isAccessibilityEnabled(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(48.dp))
            Text(
                text = "Welcome to AutoSkip",
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "To automatically click 'Skip' buttons, this app needs Accessibility Permission.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "We do NOT collect data or monitor your personal information.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (isGranted) MaterialTheme.colorScheme.primaryContainer 
                                 else MaterialTheme.colorScheme.errorContainer
            )
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isGranted) "✅ Permission Granted" else "❌ Permission Missing",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                if (!isGranted) {
                    Button(onClick = { 
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) 
                    }) {
                        Text("Grant")
                    }
                }
            }
        }

        Button(
            onClick = { navController.navigate("dashboard") },
            enabled = isGranted,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text("Start", style = MaterialTheme.typography.titleLarge)
        }
    }
}