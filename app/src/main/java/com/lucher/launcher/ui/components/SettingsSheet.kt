package com.lucher.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.lucher.launcher.data.preferences.HostedWidgetConfig
import com.lucher.launcher.data.repository.AppItem
import com.lucher.launcher.ui.theme.LucherColors
import com.lucher.launcher.widget.AppWidgetController
import com.lucher.launcher.widget.WidgetProviderItem

private enum class SwipeTarget {
    LEFT,
    RIGHT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsModalSheet(
    hostedWidgets: List<HostedWidgetConfig>,
    widgetController: AppWidgetController,
    allApps: List<AppItem>,
    pinnedHomeApps: List<AppItem>,
    hiddenApps: List<AppItem>,
    swipeLeftApp: AppItem?,
    swipeRightApp: AppItem?,
    hasCustomWallpaper: Boolean,
    onDismiss: () -> Unit,
    onAddSystemWidget: () -> Unit,
    onOpenFallbackWidgetPicker: () -> Unit,
    onResizeWidget: (appWidgetId: Int, deltaDp: Int) -> Unit,
    onRemoveWidget: (appWidgetId: Int) -> Unit,
    onTogglePinnedHomeApp: (String) -> Unit,
    onMovePinnedHomeApp: (packageName: String, delta: Int) -> Unit,
    onRemovePinnedHomeApp: (String) -> Unit,
    onSetSwipeLeft: (String?) -> Unit,
    onSetSwipeRight: (String?) -> Unit,
    onPickWallpaper: () -> Unit,
    onResetWallpaper: () -> Unit,
    onUnhideApp: (String) -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pickingSwipeTarget by remember { mutableStateOf<SwipeTarget?>(null) }
    var showHomeAppsSelector by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LucherColors.SurfaceDark,
        contentColor = LucherColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Launcher Settings",
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                color = LucherColors.TextPrimary
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Widgets Section
            SectionHeader("Widgets")
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionButtonCard(
                    title = "Add Widget",
                    subtitle = "System picker",
                    modifier = Modifier.weight(1f),
                    onClick = onAddSystemWidget
                )
                ActionButtonCard(
                    title = "Browse All",
                    subtitle = "App widget list",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenFallbackWidgetPicker
                )
            }

            if (hostedWidgets.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    hostedWidgets.forEach { widget ->
                        val info = widgetController.getWidgetInfo(widget.appWidgetId)
                        val pm = LocalContext.current.packageManager
                        val label = info?.loadLabel(pm)
                            ?.ifBlank { "Widget #${widget.appWidgetId}" }
                            ?: "Widget #${widget.appWidgetId}"

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(LucherColors.Black)
                                .border(1.dp, LucherColors.BorderSubtle, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = label,
                                    color = LucherColors.TextPrimary,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${widget.widthDp} × ${widget.heightDp} dp",
                                    color = LucherColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }

                            IconButton(
                                onClick = { onResizeWidget(widget.appWidgetId, -24) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Remove,
                                    contentDescription = "Decrease height",
                                    tint = LucherColors.TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = { onResizeWidget(widget.appWidgetId, 24) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = "Increase height",
                                    tint = LucherColors.TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = { onRemoveWidget(widget.appWidgetId) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Remove widget",
                                    tint = LucherColors.Danger,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Home Screen Apps Section
            SectionHeader("Home Screen Apps (${pinnedHomeApps.size})")
            Spacer(modifier = Modifier.height(8.dp))

            SettingsRowItem(
                title = "Home Screen Apps",
                value = if (pinnedHomeApps.isEmpty()) "Select apps" else "${pinnedHomeApps.size} selected",
                onClick = { showHomeAppsSelector = true }
            )

            if (pinnedHomeApps.isEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Select apps above or long-press any app in the drawer to pin it.",
                    fontSize = 13.sp,
                    color = LucherColors.TextMuted
                )
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pinnedHomeApps.forEachIndexed { index, app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(LucherColors.Black)
                                .border(1.dp, LucherColors.BorderSubtle, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = app.displayName,
                                color = LucherColors.TextPrimary,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            IconButton(
                                onClick = { onMovePinnedHomeApp(app.packageName, -1) },
                                enabled = index > 0,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.KeyboardArrowUp,
                                    contentDescription = "Move up",
                                    tint = if (index > 0) LucherColors.TextPrimary else LucherColors.TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = { onMovePinnedHomeApp(app.packageName, 1) },
                                enabled = index < pinnedHomeApps.lastIndex,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = "Move down",
                                    tint = if (index < pinnedHomeApps.lastIndex) LucherColors.TextPrimary else LucherColors.TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = { onRemovePinnedHomeApp(app.packageName) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Remove from home screen",
                                    tint = LucherColors.Danger,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Gestures Section
            SectionHeader("Swipe Gestures")
            Spacer(modifier = Modifier.height(8.dp))

            SettingsRowItem(
                title = "Swipe Left App",
                value = swipeLeftApp?.displayName ?: "Not set",
                onClick = { pickingSwipeTarget = SwipeTarget.LEFT }
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingsRowItem(
                title = "Swipe Right App",
                value = swipeRightApp?.displayName ?: "Not set",
                onClick = { pickingSwipeTarget = SwipeTarget.RIGHT }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Wallpaper Section
            SectionHeader("Wallpaper")
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionButtonCard(
                    title = "Pick from Gallery",
                    subtitle = "Set custom wallpaper",
                    modifier = Modifier.weight(1f),
                    onClick = onPickWallpaper
                )
                if (hasCustomWallpaper) {
                    ActionButtonCard(
                        title = "Reset to Black",
                        subtitle = "#000000 AMOLED",
                        modifier = Modifier.weight(1f),
                        onClick = onResetWallpaper
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Hidden Apps Section
            SectionHeader("Hidden Apps (${hiddenApps.size})")
            Spacer(modifier = Modifier.height(8.dp))

            if (hiddenApps.isEmpty()) {
                Text(
                    text = "Long-press any app in the drawer to hide it.",
                    fontSize = 13.sp,
                    color = LucherColors.TextMuted
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    hiddenApps.forEach { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(LucherColors.Black)
                                .border(1.dp, LucherColors.BorderSubtle, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = app.displayName,
                                color = LucherColors.TextPrimary,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            TextButton(onClick = { onUnhideApp(app.packageName) }) {
                                Text("Unhide", color = LucherColors.TextPrimary, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = LucherColors.BorderSubtle)
            Spacer(modifier = Modifier.height(14.dp))

            SettingsRowItem(
                title = "Default Home App",
                value = "Open Android settings",
                onClick = onOpenDefaultLauncherSettings
            )
        }
    }

    if (showHomeAppsSelector) {
        HomeAppsSelectorDialog(
            apps = allApps,
            pinnedPackageNames = remember(pinnedHomeApps) {
                pinnedHomeApps.map { it.packageName }.toSet()
            },
            onToggleApp = onTogglePinnedHomeApp,
            onDismiss = { showHomeAppsSelector = false }
        )
    }

    pickingSwipeTarget?.let { target ->
        AppPickerDialog(
            title = if (target == SwipeTarget.LEFT) "Swipe Left App" else "Swipe Right App",
            apps = allApps,
            onSelect = { pkg ->
                if (target == SwipeTarget.LEFT) onSetSwipeLeft(pkg) else onSetSwipeRight(pkg)
                pickingSwipeTarget = null
            },
            onDismiss = { pickingSwipeTarget = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InAppWidgetPickerSheet(
    providers: List<WidgetProviderItem>,
    onSelectProvider: (WidgetProviderItem) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LucherColors.SurfaceDark,
        contentColor = LucherColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Available Widgets",
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = LucherColors.TextPrimary
            )
            Text(
                text = "Select a widget to bind to your home screen",
                fontSize = 13.sp,
                color = LucherColors.TextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (providers.isEmpty()) {
                Text(
                    text = "No widgets found on this device.",
                    color = LucherColors.TextMuted,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = providers,
                        key = { it.info.provider.flattenToString() }
                    ) { item ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(LucherColors.Black)
                                .border(1.dp, LucherColors.BorderSubtle, RoundedCornerShape(12.dp))
                                .clickable { onSelectProvider(item) }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = item.label,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = LucherColors.TextPrimary
                            )
                            Text(
                                text = item.appName,
                                fontSize = 12.sp,
                                color = LucherColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeAppsSelectorDialog(
    apps: List<AppItem>,
    pinnedPackageNames: Set<String>,
    onToggleApp: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filteredApps = remember(apps, query) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            apps
        } else {
            apps.filter {
                it.displayName.contains(trimmed, ignoreCase = true) ||
                    it.originalLabel.contains(trimmed, ignoreCase = true)
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(LucherColors.SurfaceDark)
                .border(1.dp, LucherColors.BorderSubtle, RoundedCornerShape(18.dp))
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Home Screen Apps",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = LucherColors.TextPrimary
                )
                TextButton(onClick = onDismiss) {
                    Text("Done", color = LucherColors.TextPrimary, fontSize = 14.sp)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Search apps", color = LucherColors.TextMuted) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LucherColors.TextPrimary,
                    unfocusedBorderColor = LucherColors.BorderSubtle,
                    cursorColor = LucherColors.TextPrimary,
                    focusedTextColor = LucherColors.TextPrimary,
                    unfocusedTextColor = LucherColors.TextPrimary,
                    focusedContainerColor = LucherColors.Black,
                    unfocusedContainerColor = LucherColors.Black
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (filteredApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No matching apps",
                        fontSize = 13.sp,
                        color = LucherColors.TextMuted
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val isSelected = app.packageName in pinnedPackageNames
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) LucherColors.SurfaceElevated else LucherColors.Black
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) LucherColors.AccentSoft else LucherColors.BorderSubtle,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onToggleApp(app.packageName) }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = app.displayName,
                                fontSize = 15.sp,
                                color = LucherColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Selected",
                                    tint = LucherColors.TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppPickerDialog(
    title: String,
    apps: List<AppItem>,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(LucherColors.SurfaceDark)
                .border(1.dp, LucherColors.BorderSubtle, RoundedCornerShape(18.dp))
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = LucherColors.TextPrimary
                )
                TextButton(onClick = { onSelect(null) }) {
                    Text("Clear", color = LucherColors.Danger, fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
            ) {
                items(apps, key = { it.packageName }) { app ->
                    Text(
                        text = app.displayName,
                        fontSize = 16.sp,
                        color = LucherColors.TextPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelect(app.packageName) }
                            .padding(horizontal = 8.dp, vertical = 12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = LucherColors.TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.sp,
        color = LucherColors.TextSecondary
    )
}

@Composable
private fun SettingsRowItem(
    title: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(LucherColors.Black)
            .border(1.dp, LucherColors.BorderSubtle, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 15.sp,
            color = LucherColors.TextPrimary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            fontSize = 13.sp,
            color = LucherColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ActionButtonCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(LucherColors.Black)
            .border(1.dp, LucherColors.BorderSubtle, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = LucherColors.TextPrimary
        )
        Text(
            text = subtitle,
            fontSize = 12.sp,
            color = LucherColors.TextSecondary
        )
    }
}
