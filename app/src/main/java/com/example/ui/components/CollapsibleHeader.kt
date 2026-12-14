package com.example.ui.components

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt

private class HeaderHeightHolder(var heightPx: Float = 0f)

/**
 * A quick-return collapsible header layout driven by nested scrolling and vertical header drags:
 * - Scrolling content downward (finger moving up) smoothly slides the header upward until hidden.
 * - Scrolling content upward even slightly (finger moving down) immediately reveals the header 1:1.
 *
 * Uses dynamic layout height measurement without mutating Compose snapshot state during measure,
 * adapting safely to any screen size, font scaling, orientation change, or dynamic header content.
 */
@Composable
fun CollapsibleHeaderLayout(
    modifier: Modifier = Modifier,
    resetKey: Any? = null,
    canCollapse: () -> Boolean = { true },
    headerContent: @Composable () -> Unit,
    bodyContent: @Composable (Modifier) -> Unit
) {
    val heightHolder = remember { HeaderHeightHolder() }
    var headerOffsetPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(resetKey) {
        headerOffsetPx = 0f
    }

    fun applyScrollDelta(delta: Float): Float {
        val headerHeightPx = heightHolder.heightPx
        if (headerHeightPx <= 0f || delta == 0f) return 0f

        val currentOffset = headerOffsetPx.coerceIn(-headerHeightPx, 0f)

        // Scrolling down (finger swiping up): hide header smoothly
        if (delta < 0f) {
            if (currentOffset == 0f && !canCollapse()) {
                return 0f
            }
            if (currentOffset > -headerHeightPx) {
                val newOffset = (currentOffset + delta).coerceIn(-headerHeightPx, 0f)
                val consumed = newOffset - currentOffset
                headerOffsetPx = newOffset
                return consumed
            }
            return 0f
        }

        // Scrolling up even slightly (finger swiping down): reveal header immediately
        if (delta > 0f && currentOffset < 0f) {
            val newOffset = (currentOffset + delta).coerceIn(-headerHeightPx, 0f)
            val consumed = newOffset - currentOffset
            headerOffsetPx = newOffset
            return consumed
        }

        return 0f
    }

    val nestedScrollConnection = remember(canCollapse) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val consumedY = applyScrollDelta(available.y)
                return if (consumedY != 0f) Offset(0f, consumedY) else Offset.Zero
            }
        }
    }

    val headerDragState = rememberDraggableState { delta ->
        applyScrollDelta(delta)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds()
                .draggable(
                    state = headerDragState,
                    orientation = Orientation.Vertical
                )
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(
                        constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
                    )
                    val measuredHeight = placeable.height.toFloat()
                    heightHolder.heightPx = measuredHeight

                    val clampedOffset = headerOffsetPx.coerceIn(-measuredHeight, 0f)
                    val maxAllowedHeight = if (constraints.hasBoundedHeight) {
                        constraints.maxHeight
                    } else {
                        placeable.height
                    }
                    val visibleHeight = (placeable.height + clampedOffset.roundToInt())
                        .coerceIn(0, minOf(placeable.height, maxAllowedHeight))
                    layout(placeable.width, visibleHeight) {
                        placeable.placeRelative(0, clampedOffset.roundToInt())
                    }
                }
        ) {
            headerContent()
        }

        bodyContent(Modifier.weight(1f))
    }
}
