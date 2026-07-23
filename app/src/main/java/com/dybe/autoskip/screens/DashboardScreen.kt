package com.dybe.autoskip.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dybe.autoskip.services.ServiceState

@Composable
fun DashboardScreen() {
    val isServiceActive by ServiceState.isServiceActive.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "AutoSkip Dashboard",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Status Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (isServiceActive) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isServiceActive) "RUNNING" else "STOPPED",
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (isServiceActive) Color(0xFF2E7D32) else Color(0xFFC62828),
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = if (isServiceActive) "Automation is active" else "Automation is disabled",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        val context = androidx.compose.ui.platform.LocalContext.current
        if (!isServiceActive) {
            Button(
                onClick = { ServiceState.setServiceActive(context, true) },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Enable Automation", style = MaterialTheme.typography.titleMedium)
            }
        } else {
            Button(
                onClick = { ServiceState.setServiceActive(context, false) },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Disable Automation", style = MaterialTheme.typography.titleMedium)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Placeholder for Overlay Settings
        Text(
            text = "Border Settings",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.align(Alignment.Start)
        )
        
        OutlinedCard(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Settings coming soon: Color, Thickness, Opacity, etc.")
                Text("The border is currently shown automatically when enabled.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}