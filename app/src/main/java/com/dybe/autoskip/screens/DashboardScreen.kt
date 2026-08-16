package com.dybe.autoskip.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.dybe.autoskip.R
import com.dybe.autoskip.models.ActivationMode
import com.dybe.autoskip.services.ServiceState
import com.dybe.autoskip.settings.SettingsViewModel
import com.dybe.autoskip.ui.drawer.AppDrawer
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    navController: NavController? = null,
    settingsViewModel: SettingsViewModel = viewModel()
) {
    val isServiceActive by ServiceState.isServiceActive.collectAsState()
    val isPaused by ServiceState.isAutomationPaused.collectAsState()
    val context = LocalContext.current
    val prefs by settingsViewModel.uiState.collectAsState()

    // State for mode-selection dialog
    var showModeDialog by remember { mutableStateOf(false) }

    // Overlay permission launcher — used when user picks Popup mode without SYSTEM_ALERT_WINDOW
    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        // After returning from permission screen: check again; if granted, start popup mode
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && Settings.canDrawOverlays(context)) {
            ServiceState.setActivationMode(ActivationMode.POPUP)
            ServiceState.setServiceActive(true)
        }
    }

    val statusCardBg by animateColorAsState(
        targetValue = if (isServiceActive && !isPaused) Color(0xFFE8F5E9)
                      else if (isServiceActive && isPaused) Color(0xFFFFF3E0) // Orange light
                      else Color(0xFFFFEBEE),
        label = "statusCardBg"
    )
    val statusColor by animateColorAsState(
        targetValue = if (isServiceActive && !isPaused) Color(0xFF2E7D32)
                      else if (isServiceActive && isPaused) Color(0xFFE65100) // Orange dark
                      else Color(0xFFC62828),
        label = "statusColor"
    )

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // Mode selection dialog
    if (showModeDialog) {
        ActivationModeDialog(
            currentMode = prefs.activationMode,
            dontAskAgain = prefs.dontAskAgain,
            onConfirm = { chosenMode, dontAsk ->
                showModeDialog = false
                if (dontAsk) {
                    // Persist the chosen mode + don't-ask-again flag
                    settingsViewModel.updateActivationMode(chosenMode, dontAskAgain = true)
                }
                activateWithMode(
                    mode = chosenMode,
                    context = context,
                    overlayPermissionLauncher = overlayPermissionLauncher
                )
            },
            onDismiss = { showModeDialog = false }
        )
    }

    // RTL wrapper so the navigation drawer slides in from the right
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    AppDrawer(
                        onNavigate = { route -> navController?.navigate(route) },
                        onCloseDrawer = { scope.launch { drawerState.close() } }
                    )
                }
            }
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {
                                Text(
                                    text = stringResource(R.string.dashboard_title),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            },
                            actions = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = stringResource(R.string.drawer_open),
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        )
                    },
                    bottomBar = {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 20.dp, top = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.app_version),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.5.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))

                        // Status Card
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp)),
                            colors = CardDefaults.cardColors(containerColor = statusCardBg),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp, horizontal = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(statusColor)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = if (isServiceActive) {
                                            if (isPaused) "TẠM DỪNG" else stringResource(R.string.dashboard_status_running)
                                        } else {
                                            stringResource(R.string.dashboard_status_stopped)
                                        },
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 1.sp
                                        ),
                                        color = statusColor
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = if (isServiceActive) {
                                        if (isPaused) "Tự động hóa đang tạm dừng" else stringResource(R.string.dashboard_status_active_desc)
                                    } else {
                                        stringResource(R.string.dashboard_status_inactive_desc)
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                    color = statusColor.copy(alpha = 0.85f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(28.dp))

                        // Main Action Button
                        Button(
                            onClick = {
                                if (isServiceActive) {
                                    // Stop automation
                                    ServiceState.setServiceActive(false)
                                } else {
                                    // Start automation — show mode dialog or use saved preference
                                    if (prefs.dontAskAgain) {
                                        // Use saved mode directly
                                        activateWithMode(
                                            mode = prefs.activationMode,
                                            context = context,
                                            overlayPermissionLauncher = overlayPermissionLauncher
                                        )
                                    } else {
                                        showModeDialog = true
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isServiceActive) Color(0xFFD32F2F)
                                                 else MaterialTheme.colorScheme.primary
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                        ) {
                            Text(
                                text = if (isServiceActive) stringResource(R.string.dashboard_btn_disable)
                                       else stringResource(R.string.dashboard_btn_enable),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(32.dp))

                        // Overlay info section
                        Text(
                            text = stringResource(R.string.dashboard_overlay_section_title),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            ),
                            modifier = Modifier.align(Alignment.Start)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    text = stringResource(R.string.dashboard_overlay_card_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.dashboard_overlay_card_body),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Kích hoạt automation với chế độ đã chọn.
 * Nếu POPUP và chưa có quyền SYSTEM_ALERT_WINDOW → mở màn hình cấp quyền.
 * Nếu POPUP và đã có quyền → đặt mode + bật automation.
 * Nếu DIRECT → đặt mode + bật automation ngay.
 */
private fun activateWithMode(
    mode: ActivationMode,
    context: android.content.Context,
    overlayPermissionLauncher: ActivityResultLauncher<Intent>
) {
    when (mode) {
        ActivationMode.POPUP -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
                // Cần xin quyền "Xuất hiện trên cùng"
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
                overlayPermissionLauncher.launch(intent)
            } else {
                // Đã có quyền hoặc Android < M → bật popup
                ServiceState.setActivationMode(ActivationMode.POPUP)
                ServiceState.setServiceActive(true)
            }
        }
        ActivationMode.DIRECT -> {
            ServiceState.setActivationMode(ActivationMode.DIRECT)
            ServiceState.setServiceActive(true)
        }
    }
}

// ── Mode Selection Dialog ─────────────────────────────────────────────────────

@Composable
private fun ActivationModeDialog(
    currentMode: ActivationMode,
    dontAskAgain: Boolean,
    onConfirm: (ActivationMode, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMode by remember { mutableStateOf(currentMode) }
    var dontAsk by remember { mutableStateOf(dontAskAgain) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.dialog_mode_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Option A: Direct
                ModeOption(
                    title = stringResource(R.string.dialog_mode_direct),
                    description = stringResource(R.string.dialog_mode_direct_desc),
                    selected = selectedMode == ActivationMode.DIRECT,
                    onClick = { selectedMode = ActivationMode.DIRECT }
                )

                Spacer(Modifier.height(4.dp))

                // Option B: Popup
                ModeOption(
                    title = stringResource(R.string.dialog_mode_popup),
                    description = stringResource(R.string.dialog_mode_popup_desc),
                    selected = selectedMode == ActivationMode.POPUP,
                    onClick = { selectedMode = ActivationMode.POPUP }
                )

                Spacer(Modifier.height(12.dp))

                // "Không hỏi lại" checkbox
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { dontAsk = !dontAsk }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = dontAsk,
                        onCheckedChange = { dontAsk = it }
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.dialog_mode_dont_ask),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedMode, dontAsk) }) {
                Text(stringResource(R.string.btn_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )
}

@Composable
private fun ModeOption(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}