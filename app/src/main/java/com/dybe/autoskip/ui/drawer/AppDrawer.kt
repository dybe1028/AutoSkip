package com.dybe.autoskip.ui.drawer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dybe.autoskip.R

/**
 * Main App Navigation Drawer Sheet containing expandable Appearance items,
 * Settings, and About sections.
 */
@Composable
fun AppDrawer(
    onNavigate: (String) -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    var appearanceExpanded by rememberSaveable { mutableStateOf(false) }

    ModalDrawerSheet(
        modifier = modifier.width(300.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
        ) {
            // Header: "☰ More"
            DrawerHeader(title = stringResource(R.string.drawer_title))

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // Expandable Appearance section
            ExpandableDrawerItem(
                label = stringResource(R.string.drawer_appearance),
                icon = Icons.Outlined.Palette,
                isExpanded = appearanceExpanded,
                onToggle = { appearanceExpanded = !appearanceExpanded }
            )

            // Animated expansion for sub-items: Cursor, Border, Themes
            AnimatedVisibility(
                visible = appearanceExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(start = 24.dp)) {
                    AppDrawerItem(
                        label = stringResource(R.string.drawer_cursor),
                        icon = Icons.Outlined.NearMe,
                        onClick = {
                            onNavigate("cursor")
                            onCloseDrawer()
                        }
                    )
                    AppDrawerItem(
                        label = stringResource(R.string.drawer_border),
                        icon = Icons.Outlined.CropFree,
                        onClick = {
                            onNavigate("border")
                            onCloseDrawer()
                        }
                    )
                    AppDrawerItem(
                        label = stringResource(R.string.drawer_themes),
                        icon = Icons.Outlined.ColorLens,
                        onClick = {
                            onNavigate("themes")
                            onCloseDrawer()
                        }
                    )
                    AppDrawerItem(
                        label = stringResource(R.string.drawer_popup),
                        icon = Icons.Outlined.Widgets,
                        onClick = {
                            onNavigate("popup_appearance")
                            onCloseDrawer()
                        }
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // Settings section
            AppDrawerItem(
                label = stringResource(R.string.drawer_settings),
                icon = Icons.Outlined.Settings,
                onClick = {
                    onNavigate("settings")
                    onCloseDrawer()
                }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // About section
            AppDrawerItem(
                label = stringResource(R.string.drawer_about),
                icon = Icons.Outlined.Info,
                onClick = {
                    onNavigate("about")
                    onCloseDrawer()
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
