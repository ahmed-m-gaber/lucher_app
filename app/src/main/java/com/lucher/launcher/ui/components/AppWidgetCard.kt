package com.lucher.launcher.ui.components

import android.appwidget.AppWidgetHostView
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.SizeF
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.lucher.launcher.data.preferences.HostedWidgetConfig
import com.lucher.launcher.ui.theme.LucherColors
import com.lucher.launcher.widget.AppWidgetController
import kotlin.math.abs
import kotlin.math.roundToInt
import android.graphics.Outline
import android.view.View
import android.view.ViewOutlineProvider

private class HostViewHolder {
    var view: AppWidgetHostView? = null
}

private class WidgetTouchWrapper(context: Context) : FrameLayout(context) {
    var isEditMode: Boolean = false
    var onLongPressDetected: () -> Unit = {}

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var longPressTriggered = false

    private val longPressRunnable = Runnable {
        longPressTriggered = true
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        cancelChildTouch()
        onLongPressDetected()
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (isEditMode) {
            removeCallbacks(longPressRunnable)
            return true
        }

        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                longPressTriggered = false
                removeCallbacks(longPressRunnable)
                postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout().toLong())
            }

            MotionEvent.ACTION_MOVE -> {
                if (!longPressTriggered &&
                    (abs(ev.x - downX) > touchSlop || abs(ev.y - downY) > touchSlop)
                ) {
                    removeCallbacks(longPressRunnable)
                }
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
            }
        }
        return longPressTriggered
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_UP ||
            event.actionMasked == MotionEvent.ACTION_CANCEL
        ) {
            removeCallbacks(longPressRunnable)
        }
        return isEditMode || longPressTriggered || super.onTouchEvent(event)
    }

    private fun cancelChildTouch() {
        val now = SystemClock.uptimeMillis()
        val cancelEvent = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, downX, downY, 0)
        for (i in 0 until childCount) {
            getChildAt(i).dispatchTouchEvent(cancelEvent)
        }
        cancelEvent.recycle()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(longPressRunnable)
        super.onDetachedFromWindow()
    }

    var cornerRadiusPx: Float = 0f
    set(value) {
        field = value
        clipToOutline = value > 0f
        invalidateOutline()
    }

init {
    outlineProvider = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            if (cornerRadiusPx > 0f) {
                outline.setRoundRect(0, 0, view.width, view.height, cornerRadiusPx)
            } else {
                outline.setRect(0, 0, view.width, view.height)
            }
        }
    }
}
}

@Composable
fun FreeformAppWidgetCard(
    config: HostedWidgetConfig,
    widgetController: AppWidgetController,
    canvasWidthDp: Float,
    canvasHeightDp: Float,
    isEditing: Boolean,
    onEnterEditMode: () -> Unit,
    onExitEditMode: () -> Unit,
    onRemove: () -> Unit,
    onGestureActiveChanged: (Boolean) -> Unit,
    onCommitGeometry: (offsetXDp: Float, offsetYDp: Float, widthDp: Int, heightDp: Int) -> Unit
) {
    val density = LocalDensity.current
    val providerInfo = widgetController.getWidgetInfo(config.appWidgetId)

    key(config.appWidgetId) {
        val holder = remember { HostViewHolder() }
        var isInteracting by remember { mutableStateOf(false) }

        var draftX by remember { mutableFloatStateOf(config.offsetXDp) }
        var draftY by remember { mutableFloatStateOf(config.offsetYDp) }
        var draftW by remember { mutableFloatStateOf(config.widthDp.toFloat()) }
        var draftH by remember { mutableFloatStateOf(config.heightDp.toFloat()) }

        val currentCanvasW by rememberUpdatedState(canvasWidthDp)
        val currentCanvasH by rememberUpdatedState(canvasHeightDp)
        val currentOnEnterEdit by rememberUpdatedState(onEnterEditMode)
        val currentOnGestureActive by rememberUpdatedState(onGestureActiveChanged)
        val currentOnCommit by rememberUpdatedState(onCommitGeometry)

        LaunchedEffect(isEditing) {
            if (!isEditing) {
                isInteracting = false
                currentOnGestureActive(false)
            }
        }

        LaunchedEffect(
            config.offsetXDp,
            config.offsetYDp,
            config.widthDp,
            config.heightDp,
            canvasWidthDp,
            canvasHeightDp,
            isInteracting
        ) {
            if (!isInteracting) {
                val minW = HostedWidgetConfig.MIN_WIDTH_DP.toFloat()
                val minH = HostedWidgetConfig.MIN_HEIGHT_DP.toFloat()
                val maxW = if (canvasWidthDp > 0f) {
                    canvasWidthDp.coerceAtLeast(minW)
                } else {
                    HostedWidgetConfig.MAX_WIDTH_DP.toFloat()
                }
                val maxH = if (canvasHeightDp > 0f) {
                    canvasHeightDp.coerceAtLeast(minH)
                } else {
                    HostedWidgetConfig.MAX_HEIGHT_DP.toFloat()
                }
                val clampedW = config.widthDp.toFloat().coerceIn(minW, maxW)
                val clampedH = config.heightDp.toFloat().coerceIn(minH, maxH)
                val maxX = (canvasWidthDp - clampedW).coerceAtLeast(0f)
                val maxY = (canvasHeightDp - clampedH).coerceAtLeast(0f)
                draftW = clampedW
                draftH = clampedH
                draftX = config.offsetXDp.coerceIn(0f, maxX)
                draftY = config.offsetYDp.coerceIn(0f, maxY)
            }
        }

        fun commitCurrentGeometry() {
            currentOnCommit(
                draftX,
                draftY,
                draftW.roundToInt(),
                draftH.roundToInt()
            )
        }

        fun applyResizeDelta(
            dxDp: Float,
            dyDp: Float,
            left: Boolean,
            top: Boolean,
            right: Boolean,
            bottom: Boolean
        ) {
            val minW = HostedWidgetConfig.MIN_WIDTH_DP.toFloat()
            val minH = HostedWidgetConfig.MIN_HEIGHT_DP.toFloat()
            val maxCanvasW = if (currentCanvasW > 0f) {
                currentCanvasW.coerceAtLeast(minW)
            } else {
                HostedWidgetConfig.MAX_WIDTH_DP.toFloat()
            }
            val maxCanvasH = if (currentCanvasH > 0f) {
                currentCanvasH.coerceAtLeast(minH)
            } else {
                HostedWidgetConfig.MAX_HEIGHT_DP.toFloat()
            }

            if (left) {
                val maxRight = draftX + draftW
                val newX = (draftX + dxDp).coerceIn(0f, (maxRight - minW).coerceAtLeast(0f))
                draftW = (maxRight - newX).coerceIn(minW, maxCanvasW)
                draftX = newX
            }
            if (right) {
                val maxW = (maxCanvasW - draftX).coerceAtLeast(minW)
                draftW = (draftW + dxDp).coerceIn(minW, maxW)
            }
            if (top) {
                val maxBottom = draftY + draftH
                val newY = (draftY + dyDp).coerceIn(0f, (maxBottom - minH).coerceAtLeast(0f))
                draftH = (maxBottom - newY).coerceIn(minH, maxCanvasH)
                draftY = newY
            }
            if (bottom) {
                val maxH = (maxCanvasH - draftY).coerceAtLeast(minH)
                draftH = (draftH + dyDp).coerceIn(minH, maxH)
            }
        }

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = with(density) { draftX.dp.roundToPx() },
                        y = with(density) { draftY.dp.roundToPx() }
                    )
                }
                .size(width = draftW.dp, height = draftH.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .then(
                        if (isEditing) {
                            Modifier.border(
                                width = 1.5.dp,
                                color = LucherColors.TextPrimary.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(12.dp)
                            )
                        } else {
                            Modifier
                        }
                    )
                    .onSizeChanged { size ->
                        val wDp = with(density) { size.width.toDp().value.toInt() }
                            .coerceAtLeast(HostedWidgetConfig.MIN_WIDTH_DP)
                        val hDp = with(density) { size.height.toDp().value.toInt() }
                            .coerceAtLeast(HostedWidgetConfig.MIN_HEIGHT_DP)
                        holder.view?.let { updateWidgetHostViewSize(it, wDp, hDp) }
                    }
            ) {
                if (providerInfo == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(LucherColors.SurfaceDark),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Widget unavailable",
                            color = LucherColors.TextMuted,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    val cornerRadiusPx = with(density) { 20.dp.toPx() }

AndroidView(
    modifier = Modifier.fillMaxSize(),
    factory = { ctx ->
        val wrapper = WidgetTouchWrapper(ctx).apply {
            isEditMode = isEditing
            onLongPressDetected = { currentOnEnterEdit() }
        }
        val hostView = widgetController.createHostView(
            context = ctx,
            appWidgetId = config.appWidgetId,
            info = providerInfo
        )
        if (hostView != null) {
            holder.view = hostView
            applyRoundedOutlineToWidget(hostView, cornerRadiusPx)
            wrapper.addView(
                hostView,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }
        wrapper
    },
    update = { wrapper ->
        wrapper.isEditMode = isEditing
        wrapper.onLongPressDetected = { currentOnEnterEdit() }
        val child = wrapper.getChildAt(0)
        if (child is AppWidgetHostView) {
            holder.view = child
            updateWidgetHostViewSize(
                child,
                draftW.roundToInt(),
                draftH.roundToInt()
            )
            applyRoundedOutlineToWidget(child, cornerRadiusPx)
        }
    }
)
                }

                // In Edit Mode, capture body drags smoothly on top of the AndroidView.
                if (isEditing) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.12f))
                            .pointerInput(config.appWidgetId) {
                                detectDragGestures(
                                    onDragStart = {
                                        isInteracting = true
                                        currentOnGestureActive(true)
                                    },
                                    onDragEnd = {
                                        isInteracting = false
                                        currentOnGestureActive(false)
                                        commitCurrentGeometry()
                                    },
                                    onDragCancel = {
                                        isInteracting = false
                                        currentOnGestureActive(false)
                                        commitCurrentGeometry()
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val dxDp = with(density) { dragAmount.x.toDp().value }
                                        val dyDp = with(density) { dragAmount.y.toDp().value }
                                        val maxX = if (currentCanvasW > 0f) {
                                            (currentCanvasW - draftW).coerceAtLeast(0f)
                                        } else {
                                            Float.MAX_VALUE
                                        }
                                        val maxY = if (currentCanvasH > 0f) {
                                            (currentCanvasH - draftH).coerceAtLeast(0f)
                                        } else {
                                            Float.MAX_VALUE
                                        }
                                        draftX = (draftX + dxDp).coerceIn(0f, maxX)
                                        draftY = (draftY + dyDp).coerceIn(0f, maxY)
                                    }
                                )
                            }
                    )
                }
            }

            if (isEditing) {
                // Edge handles (Top, Bottom, Left, Right)
                ResizeEdgeHandle(
                    alignment = Alignment.TopCenter,
                    isHorizontal = true,
                    onDragStart = {
                        isInteracting = true
                        currentOnGestureActive(true)
                    },
                    onDragEnd = {
                        isInteracting = false
                        currentOnGestureActive(false)
                        commitCurrentGeometry()
                    },
                    onDragDp = { dx, dy -> applyResizeDelta(dx, dy, left = false, top = true, right = false, bottom = false) }
                )
                ResizeEdgeHandle(
                    alignment = Alignment.BottomCenter,
                    isHorizontal = true,
                    onDragStart = {
                        isInteracting = true
                        currentOnGestureActive(true)
                    },
                    onDragEnd = {
                        isInteracting = false
                        currentOnGestureActive(false)
                        commitCurrentGeometry()
                    },
                    onDragDp = { dx, dy -> applyResizeDelta(dx, dy, left = false, top = false, right = false, bottom = true) }
                )
                ResizeEdgeHandle(
                    alignment = Alignment.CenterStart,
                    isHorizontal = false,
                    onDragStart = {
                        isInteracting = true
                        currentOnGestureActive(true)
                    },
                    onDragEnd = {
                        isInteracting = false
                        currentOnGestureActive(false)
                        commitCurrentGeometry()
                    },
                    onDragDp = { dx, dy -> applyResizeDelta(dx, dy, left = true, top = false, right = false, bottom = false) }
                )
                ResizeEdgeHandle(
                    alignment = Alignment.CenterEnd,
                    isHorizontal = false,
                    onDragStart = {
                        isInteracting = true
                        currentOnGestureActive(true)
                    },
                    onDragEnd = {
                        isInteracting = false
                        currentOnGestureActive(false)
                        commitCurrentGeometry()
                    },
                    onDragDp = { dx, dy -> applyResizeDelta(dx, dy, left = false, top = false, right = true, bottom = false) }
                )

                // Corner handles (TL, TR, BL, BR)
                ResizeCornerHandle(
                    alignment = Alignment.TopStart,
                    onDragStart = {
                        isInteracting = true
                        currentOnGestureActive(true)
                    },
                    onDragEnd = {
                        isInteracting = false
                        currentOnGestureActive(false)
                        commitCurrentGeometry()
                    },
                    onDragDp = { dx, dy -> applyResizeDelta(dx, dy, left = true, top = true, right = false, bottom = false) }
                )
                ResizeCornerHandle(
                    alignment = Alignment.TopEnd,
                    onDragStart = {
                        isInteracting = true
                        currentOnGestureActive(true)
                    },
                    onDragEnd = {
                        isInteracting = false
                        currentOnGestureActive(false)
                        commitCurrentGeometry()
                    },
                    onDragDp = { dx, dy -> applyResizeDelta(dx, dy, left = false, top = true, right = true, bottom = false) }
                )
                ResizeCornerHandle(
                    alignment = Alignment.BottomStart,
                    onDragStart = {
                        isInteracting = true
                        currentOnGestureActive(true)
                    },
                    onDragEnd = {
                        isInteracting = false
                        currentOnGestureActive(false)
                        commitCurrentGeometry()
                    },
                    onDragDp = { dx, dy -> applyResizeDelta(dx, dy, left = true, top = false, right = false, bottom = true) }
                )
                ResizeCornerHandle(
                    alignment = Alignment.BottomEnd,
                    onDragStart = {
                        isInteracting = true
                        currentOnGestureActive(true)
                    },
                    onDragEnd = {
                        isInteracting = false
                        currentOnGestureActive(false)
                        commitCurrentGeometry()
                    },
                    onDragDp = { dx, dy -> applyResizeDelta(dx, dy, left = false, top = false, right = true, bottom = true) }
                )
            }
        }

        // Compact floating toolbar (Done & Remove) positioned safely outside or on top edge.
        if (isEditing) {
            val toolbarY = when {
                draftY >= 46f -> draftY - 44f
                currentCanvasH <= 0f || draftY + draftH + 46f <= currentCanvasH -> draftY + draftH + 6f
                else -> draftY + 8f
            }
            val toolbarX = draftX.coerceIn(0f, (currentCanvasW - 170f).coerceAtLeast(0f))

            WidgetEditToolbar(
                onDone = onExitEditMode,
                onRemove = onRemove,
                modifier = Modifier.offset {
                    IntOffset(
                        x = with(density) { toolbarX.dp.roundToPx() },
                        y = with(density) { toolbarY.dp.roundToPx() }
                    )
                }
            )
        }
    }
}

@Composable
private fun BoxScope.ResizeCornerHandle(
    alignment: Alignment,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onDragDp: (dxDp: Float, dyDp: Float) -> Unit
) {
    val density = LocalDensity.current
    val currentStart by rememberUpdatedState(onDragStart)
    val currentEnd by rememberUpdatedState(onDragEnd)
    val currentDrag by rememberUpdatedState(onDragDp)

    Box(
        modifier = Modifier
            .align(alignment)
            .size(26.dp)
            .pointerInput(alignment) {
                detectDragGestures(
                    onDragStart = { currentStart() },
                    onDragEnd = { currentEnd() },
                    onDragCancel = { currentEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val dxDp = with(density) { dragAmount.x.toDp().value }
                        val dyDp = with(density) { dragAmount.y.toDp().value }
                        currentDrag(dxDp, dyDp)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(LucherColors.TextPrimary)
                .border(1.5.dp, LucherColors.Black, CircleShape)
        )
    }
}

@Composable
private fun BoxScope.ResizeEdgeHandle(
    alignment: Alignment,
    isHorizontal: Boolean,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onDragDp: (dxDp: Float, dyDp: Float) -> Unit
) {
    val density = LocalDensity.current
    val currentStart by rememberUpdatedState(onDragStart)
    val currentEnd by rememberUpdatedState(onDragEnd)
    val currentDrag by rememberUpdatedState(onDragDp)

    Box(
        modifier = Modifier
            .align(alignment)
            .then(
                if (isHorizontal) {
                    Modifier.width(44.dp).height(24.dp)
                } else {
                    Modifier.width(24.dp).height(44.dp)
                }
            )
            .pointerInput(alignment) {
                detectDragGestures(
                    onDragStart = { currentStart() },
                    onDragEnd = { currentEnd() },
                    onDragCancel = { currentEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val dxDp = with(density) { dragAmount.x.toDp().value }
                        val dyDp = with(density) { dragAmount.y.toDp().value }
                        currentDrag(dxDp, dyDp)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .then(
                    if (isHorizontal) {
                        Modifier.width(24.dp).height(4.dp)
                    } else {
                        Modifier.width(4.dp).height(24.dp)
                    }
                )
                .clip(RoundedCornerShape(2.dp))
                .background(LucherColors.TextPrimary)
        )
    }
}

@Composable
private fun WidgetEditToolbar(
    onDone: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(LucherColors.SurfaceDark)
            .border(1.dp, LucherColors.BorderSubtle, RoundedCornerShape(12.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onDone)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = "Done editing widget",
                tint = LucherColors.TextPrimary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "Done",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = LucherColors.TextPrimary
            )
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onRemove)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = "Remove widget",
                tint = LucherColors.Danger,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "Remove",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = LucherColors.Danger
            )
        }
    }
}

private fun updateWidgetHostViewSize(
    hostView: AppWidgetHostView,
    widthDp: Int,
    heightDp: Int
) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            hostView.updateAppWidgetSize(
                Bundle(),
                listOf(SizeF(widthDp.toFloat(), heightDp.toFloat()))
            )
        } else {
            @Suppress("DEPRECATION")
            hostView.updateAppWidgetSize(
                Bundle(),
                widthDp,
                heightDp,
                widthDp,
                heightDp
            )
        }
    } catch (_: Exception) {
    }
}
private fun applyRoundedOutlineToWidget(view: android.view.View, radiusPx: Float) {
    view.outlineProvider = object : android.view.ViewOutlineProvider() {
        override fun getOutline(target: android.view.View, outline: android.graphics.Outline) {
            if (radiusPx > 0f && target.width > 0 && target.height > 0) {
                outline.setRoundRect(0, 0, target.width, target.height, radiusPx)
            } else {
                outline.setRect(0, 0, target.width, target.height)
            }
        }
    }
    view.clipToOutline = radiusPx > 0f
    view.invalidateOutline()

    if (view is ViewGroup) {
        for (i in 0 until view.childCount) {
            applyRoundedOutlineToWidget(view.getChildAt(i), radiusPx)
        }
    }
}