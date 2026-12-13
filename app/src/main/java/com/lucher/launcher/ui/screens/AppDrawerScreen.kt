package com.lucher.launcher.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucher.launcher.data.repository.AppItem
import com.lucher.launcher.ui.components.RenameAppDialog
import com.lucher.launcher.ui.components.SheetActionRow
import com.lucher.launcher.ui.theme.LucherColors
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    apps: List<AppItem>,
    pinnedPackageNames: Set<String>,
    onAppClick: (AppItem) -> Unit,
    onTogglePinToHome: (packageName: String) -> Unit,
    onRenameApp: (packageName: String, newName: String?) -> Unit,
    onHideApp: (packageName: String) -> Unit,
    onOpenAppInfo: (packageName: String) -> Unit,
    onUninstallApp: (packageName: String) -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val closeSwipeThresholdPx = with(density) { 80.dp.toPx() }
    var selectedAppForOptions by remember { mutableStateOf<AppItem?>(null) }
    var appToRename by remember { mutableStateOf<AppItem?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LucherColors.Black)
            .systemBarsPadding()
            .pointerInput(closeSwipeThresholdPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val startPos = down.position
                    val isAtTop = listState.firstVisibleItemIndex == 0 &&
                        listState.firstVisibleItemScrollOffset == 0
                    var handled = false

                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break

                        val dx = change.position.x - startPos.x
                        val dy = change.position.y - startPos.y
                        if (!handled && isAtTop && dy > closeSwipeThresholdPx && abs(dy) > abs(dx) * 1.4f) {
                            handled = true
                            onCloseDrawer()
                        }
                    }
                }
            }
    ) {
        if (apps.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No visible apps",
                    color = LucherColors.TextMuted,
                    fontSize = 15.sp
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 32.dp)
            ) {
                items(apps, key = { it.packageName }) { app ->
                    Text(
                        text = app.displayName,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Normal,
                        color = LucherColors.TextPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onAppClick(app) },
                                onLongClick = { selectedAppForOptions = app }
                            )
                            .padding(vertical = 13.dp)
                    )
                }
            }
        }
    }

    selectedAppForOptions?.let { app ->
        AppOptionsSheet(
            app = app,
            isPinned = app.packageName in pinnedPackageNames,
            onDismiss = { selectedAppForOptions = null },
            onTogglePin = {
                selectedAppForOptions = null
                onTogglePinToHome(app.packageName)
            },
            onRename = {
                selectedAppForOptions = null
                appToRename = app
            },
            onHide = {
                selectedAppForOptions = null
                onHideApp(app.packageName)
            },
            onAppInfo = {
                selectedAppForOptions = null
                onOpenAppInfo(app.packageName)
            },
            onUninstall = {
                selectedAppForOptions = null
                onUninstallApp(app.packageName)
            }
        )
    }

    appToRename?.let { app ->
        RenameAppDialog(
            app = app,
            onDismiss = { appToRename = null },
            onSave = { newName ->
                onRenameApp(app.packageName, newName)
                appToRename = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppOptionsSheet(
    app: AppItem,
    isPinned: Boolean,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onRename: () -> Unit,
    onHide: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = app.displayName,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = LucherColors.TextPrimary
            )
            if (app.customName != null) {
                Text(
                    text = "Original: ${app.originalLabel}",
                    fontSize = 12.sp,
                    color = LucherColors.TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            SheetActionRow(
                label = if (isPinned) "Unpin from Home" else "Pin to Home",
                onClick = onTogglePin
            )
            SheetActionRow(label = "Rename App", onClick = onRename)
            SheetActionRow(label = "Hide App", onClick = onHide)
            SheetActionRow(label = "App Info", onClick = onAppInfo)
            if (!app.isSystemApp) {
                SheetActionRow(
                    label = "Uninstall",
                    isDestructive = true,
                    onClick = onUninstall
                )
            }
        }
    }
}
