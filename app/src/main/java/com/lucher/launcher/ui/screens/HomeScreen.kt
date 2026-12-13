package com.lucher.launcher.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucher.launcher.data.repository.AppItem
import com.lucher.launcher.data.repository.SystemStatusState
import com.lucher.launcher.ui.HomeSheet
import com.lucher.launcher.ui.LauncherUiState
import com.lucher.launcher.ui.components.FreeformAppWidgetCard
import com.lucher.launcher.ui.components.RenameAppDialog
import com.lucher.launcher.ui.components.SheetActionRow
import com.lucher.launcher.ui.theme.LucherColors
import com.lucher.launcher.widget.AppWidgetController
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    uiState: LauncherUiState,
    widgetController: AppWidgetController,
    onOpenSheet: (HomeSheet) -> Unit,
    onOpenDrawer: () -> Unit,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
    onAppClick: (AppItem) -> Unit,
    onRenameApp: (packageName: String, newName: String?) -> Unit,
    onUnpinApp: (packageName: String) -> Unit,
    onUpdateWidgetGeometry: (appWidgetId: Int, offsetXDp: Float, offsetYDp: Float, widthDp: Int, heightDp: Int) -> Unit,
    onRemoveWidget: (appWidgetId: Int) -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 72.dp.toPx() }
    val pinnedGridScrollState = rememberScrollState()

    var rootTopY by remember { mutableFloatStateOf(0f) }
    var pinnedGridTopPx by remember { mutableFloatStateOf(Float.POSITIVE_INFINITY) }
    var pinnedGridBottomPx by remember { mutableFloatStateOf(Float.POSITIVE_INFINITY) }

    var canvasWidthDp by remember { mutableFloatStateOf(0f) }
    var canvasHeightDp by remember { mutableFloatStateOf(0f) }
    var editingWidgetId by remember { mutableStateOf<Int?>(null) }
    var isWidgetGestureActive by remember { mutableStateOf(false) }

    var selectedPinnedApp by remember { mutableStateOf<AppItem?>(null) }
    var pinnedAppToRename by remember { mutableStateOf<AppItem?>(null) }

    BackHandler(enabled = editingWidgetId != null) {
        editingWidgetId = null
        isWidgetGestureActive = false
    }

    LaunchedEffect(uiState.activeSheet, uiState.isDrawerOpen) {
        if (uiState.activeSheet != null || uiState.isDrawerOpen) {
            editingWidgetId = null
            isWidgetGestureActive = false
        }
    }

    LaunchedEffect(uiState.hostedWidgets) {
        val currentEditId = editingWidgetId
        if (currentEditId != null && uiState.hostedWidgets.none { it.appWidgetId == currentEditId }) {
            editingWidgetId = null
            isWidgetGestureActive = false
        }
    }

    val wallpaperBitmap = produceState<ImageBitmap?>(initialValue = null, uiState.wallpaperUri) {
        val uriStr = uiState.wallpaperUri
        if (uriStr == null) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            try {
                val uri = Uri.parse(uriStr)
                if (uri.scheme == "file") {
                    val file = uri.path?.let { File(it) }
                    if (file != null && file.exists()) {
                        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                    } else {
                        null
                    }
                } else {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LucherColors.Black)
            .onGloballyPositioned { coords ->
                rootTopY = coords.positionInRoot().y
            }
            .pointerInput(swipeThresholdPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val startPos = down.position
                    val startedInsidePinnedGrid =
                        startPos.y in pinnedGridTopPx..pinnedGridBottomPx
                    var lastPos = startPos
                    var handled = false

                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        lastPos = change.position

                        if (!change.pressed) {
                            break
                        }

                        if (isWidgetGestureActive || editingWidgetId != null) {
                            continue
                        }

                        val dx = lastPos.x - startPos.x
                        val dy = lastPos.y - startPos.y

                        if (!handled && abs(dx) > swipeThresholdPx && abs(dx) > abs(dy) * 1.4f) {
                            handled = true
                            if (dx < 0f) onSwipeLeft() else onSwipeRight()
                        } else if (
                            !handled &&
                            dy < -swipeThresholdPx &&
                            abs(dy) > abs(dx) * 1.4f &&
                            (!startedInsidePinnedGrid || !pinnedGridScrollState.canScrollForward)
                        ) {
                            handled = true
                            onOpenDrawer()
                        }
                    }
                }
            }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    if (editingWidgetId != null) {
                        editingWidgetId = null
                    }
                },
                onLongClick = {
                    if (editingWidgetId == null) {
                        onOpenSheet(HomeSheet.SETTINGS)
                    }
                }
            )
    ) {
        wallpaperBitmap.value?.let { bitmap ->
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.58f))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.displayCutout.union(WindowInsets.navigationBars))
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Top Status Header Bar + subtle settings trigger
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusHeaderBar(
                    status = uiState.systemStatus,
                    onOpenUsageAccessSettings = onOpenUsageAccessSettings,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        editingWidgetId = null
                        onOpenSheet(HomeSheet.SETTINGS)
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreHoriz,
                        contentDescription = "Launcher settings",
                        tint = LucherColors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Freeform Android Widget Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { size ->
                        canvasWidthDp = with(density) { size.width.toDp().value }
                        canvasHeightDp = with(density) { size.height.toDp().value }
                    }
            ) {
                if (uiState.hostedWidgets.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Long-press to add widgets or configure home",
                            fontSize = 13.sp,
                            color = LucherColors.TextMuted
                        )
                    }
                } else {
                    uiState.hostedWidgets.forEach { widgetConfig ->
                        FreeformAppWidgetCard(
                            config = widgetConfig,
                            widgetController = widgetController,
                            canvasWidthDp = canvasWidthDp,
                            canvasHeightDp = canvasHeightDp,
                            isEditing = editingWidgetId == widgetConfig.appWidgetId,
                            onEnterEditMode = {
                                editingWidgetId = widgetConfig.appWidgetId
                            },
                            onExitEditMode = {
                                editingWidgetId = null
                            },
                            onRemove = {
                                editingWidgetId = null
                                isWidgetGestureActive = false
                                onRemoveWidget(widgetConfig.appWidgetId)
                            },
                            onGestureActiveChanged = { active ->
                                isWidgetGestureActive = active
                            },
                            onCommitGeometry = { offsetXDp, offsetYDp, widthDp, heightDp ->
                                onUpdateWidgetGeometry(
                                    widgetConfig.appWidgetId,
                                    offsetXDp,
                                    offsetYDp,
                                    widthDp,
                                    heightDp
                                )
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3-Rectangle Productivity Strip (To-Do | Habits | Notes)
            val pendingTodos = uiState.todos.count { !it.isCompleted }
            val todoSummary = when {
                uiState.todos.isEmpty() -> "0 tasks"
                pendingTodos == 0 -> "All done"
                else -> "$pendingTodos left"
            }

            val completedHabitsToday = uiState.habits.count {
                it.isCompletedOn(uiState.currentEpochDay)
            }
            val habitsSummary = if (uiState.habits.isEmpty()) {
                "0 habits"
            } else {
                "$completedHabitsToday/${uiState.habits.size} today"
            }

            val notesCount = uiState.notes.size
            val notesSummary = if (notesCount == 1) "1 note" else "$notesCount notes"

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProductivityCard(
                    title = "To-Do",
                    summary = todoSummary,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        editingWidgetId = null
                        onOpenSheet(HomeSheet.TODO)
                    }
                )
                ProductivityCard(
                    title = "Habits",
                    summary = habitsSummary,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        editingWidgetId = null
                        onOpenSheet(HomeSheet.HABITS)
                    }
                )
                ProductivityCard(
                    title = "Notes",
                    summary = notesSummary,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        editingWidgetId = null
                        onOpenSheet(HomeSheet.NOTES)
                    }
                )
            }

            // Fixed 2-Column Olauncher-style Pinned Apps Grid directly below the 3 productivity cards
            if (uiState.pinnedHomeApps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))

                val rows = remember(uiState.pinnedHomeApps) {
                    uiState.pinnedHomeApps.chunked(2)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 210.dp)
                        .onGloballyPositioned { coords ->
                            val top = coords.positionInRoot().y - rootTopY
                            pinnedGridTopPx = top
                            pinnedGridBottomPx = top + coords.size.height
                        }
                        .verticalScroll(pinnedGridScrollState),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { app ->
                                PinnedAppGridCell(
                                    app = app,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        editingWidgetId = null
                                        onAppClick(app)
                                    },
                                    onLongClick = {
                                        editingWidgetId = null
                                        selectedPinnedApp = app
                                    }
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Subtle swipe-up cue at bottom
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            editingWidgetId = null
                            onOpenDrawer()
                        }
                    )
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Swipe up for apps",
                    fontSize = 11.sp,
                    letterSpacing = 0.6.sp,
                    color = LucherColors.TextMuted
                )
            }
        }
    }

    selectedPinnedApp?.let { app ->
        HomePinnedAppOptionsSheet(
            app = app,
            onDismiss = { selectedPinnedApp = null },
            onRename = {
                selectedPinnedApp = null
                pinnedAppToRename = app
            },
            onUnpin = {
                selectedPinnedApp = null
                onUnpinApp(app.packageName)
            }
        )
    }

    pinnedAppToRename?.let { app ->
        RenameAppDialog(
            app = app,
            onDismiss = { pinnedAppToRename = null },
            onSave = { newName ->
                onRenameApp(app.packageName, newName)
                pinnedAppToRename = null
            }
        )
    }
}

@Composable
private fun StatusHeaderBar(
    status: SystemStatusState,
    onOpenUsageAccessSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(LucherColors.SurfaceDark)
            .border(1.dp, LucherColors.BorderSubtle, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Live Clock & Full Date
        Column(
            modifier = Modifier.weight(1.25f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = status.timeText.ifEmpty { "--:--" },
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = LucherColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = status.dateText,
                fontSize = 11.sp,
                color = LucherColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(26.dp)
                .background(LucherColors.BorderSubtle)
        )

        // 2. Live Battery Level
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (status.isCharging) {
                    Icon(
                        imageVector = Icons.Outlined.Bolt,
                        contentDescription = "Charging",
                        tint = LucherColors.AccentSoft,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = "${status.batteryPercent}%",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = LucherColors.TextPrimary,
                    maxLines = 1
                )
            }
            Text(
                text = "Battery",
                fontSize = 10.sp,
                color = LucherColors.TextSecondary,
                maxLines = 1
            )
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(26.dp)
                .background(LucherColors.BorderSubtle)
        )

        // 3. Today's Total Phone Usage (Screen Time)
        if (status.hasUsageAccess) {
            Column(
                modifier = Modifier.weight(0.85f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = status.todayScreenTimeText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = LucherColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Today",
                    fontSize = 10.sp,
                    color = LucherColors.TextSecondary,
                    maxLines = 1
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenUsageAccessSettings)
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "Grant Usage",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = LucherColors.TextPrimary,
                    textAlign = TextAlign.End,
                    maxLines = 1
                )
                Text(
                    text = "Access",
                    fontSize = 10.sp,
                    color = LucherColors.TextSecondary,
                    textAlign = TextAlign.End,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PinnedAppGridCell(
    app: AppItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Text(
        text = app.displayName,
        fontSize = 19.sp,
        fontWeight = FontWeight.Light,
        color = LucherColors.TextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 6.dp, vertical = 10.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomePinnedAppOptionsSheet(
    app: AppItem,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onUnpin: () -> Unit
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

            SheetActionRow(label = "Rename App", onClick = onRename)
            SheetActionRow(
                label = "Unpin from Home",
                isDestructive = true,
                onClick = onUnpin
            )
        }
    }
}

@Composable
private fun ProductivityCard(
    title: String,
    summary: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(LucherColors.SurfaceDark)
            .border(1.dp, LucherColors.BorderSubtle, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = LucherColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = summary,
            fontSize = 12.sp,
            color = LucherColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
