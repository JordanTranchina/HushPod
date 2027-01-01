package app.hushpod.ui.route.home

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.hushpod.ui.component.ui.UiColors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import sh.calvin.reorderable.DragGestureDetector
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/** Order rules for [DragSortList] (pure, unit-tested). */
internal object DragSort {
    /** [keys] in the order of [dragged]; keys that [dragged] does not have keep their order at the end. */
    fun merge(keys: List<String>, dragged: List<String>?): List<String> {
        if (dragged == null) return keys
        val present = keys.toSet()
        val placed = dragged.filter { it in present }
        return placed + (keys - placed.toSet())
    }

    fun move(keys: List<String>, key: String, to: Int): List<String> {
        if (key !in keys) return keys
        val rest = keys - key
        return rest.toMutableList().apply { add(to.coerceIn(0, rest.size), key) }
    }
}

/** What a row of [DragSortList] needs: [modifier] goes on its touch area, clicks go through [click]. */
internal class DragSortRow(
    val modifier: Modifier,
    private val isHeld: () -> Boolean,
    private val onHold: () -> Unit
) {
    /** A finger lifted after a hold, without a drag, is a long press and not a tap. */
    fun click(action: () -> Unit) {
        if (isHeld()) onHold() else action()
    }
}

/**
 * A list sorted by hand, as in Pocket Casts: hold a row, then drag it. A hold without movement
 * calls [onHold]. [onReorder] gets the whole new order once, on the drop.
 */
@Composable
internal fun DragSortList(
    keys: List<String>,
    state: LazyListState,
    onReorder: (List<String>) -> Unit,
    onHold: (key: String) -> Unit,
    holdLabel: (key: String) -> String?,
    modifier: Modifier = Modifier,
    coveredBottom: Dp = 0.dp,
    footer: @Composable () -> Unit = {},
    row: @Composable (key: String, drag: DragSortRow) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val currentKeys by rememberUpdatedState(keys)
    val currentOnReorder by rememberUpdatedState(onReorder)
    val currentOnHold by rememberUpdatedState(onHold)

    // The order on screen while a row is dragged, and until the saved order arrives.
    var draggedOrder by remember { mutableStateOf<List<String>?>(null) }
    var heldKey by remember { mutableStateOf<String?>(null) }
    // Derived state, so that the list measures with the new order at once. With a plain value it
    // measures the old order first, follows the dragged first row, and that row never settles.
    val order by remember { derivedStateOf { DragSort.merge(currentKeys, draggedOrder) } }
    LaunchedEffect(draggedOrder, heldKey) {
        val waitingFor = draggedOrder ?: return@LaunchedEffect
        if (heldKey != null) return@LaunchedEffect
        withTimeoutOrNull(3_000) { snapshotFlow { currentKeys }.first { it == waitingFor } }
        draggedOrder = null
    }

    val reorderState = rememberReorderableLazyListState(
        lazyListState = state,
        scrollThresholdPadding = PaddingValues(bottom = coveredBottom)
    ) { _, to ->
        val key = heldKey ?: return@rememberReorderableLazyListState
        draggedOrder = DragSort.move(DragSort.merge(currentKeys, draggedOrder), key, to.index)
        haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
    }

    LazyColumn(modifier = modifier.fillMaxSize(), state = state) {
        items(items = order, key = { it }) { key ->
            ReorderableItem(reorderState, key = key) { dragging ->
                val detector = remember { HoldDragDetector() }
                val startDrag = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    heldKey = key
                    detector.startCenter = state.layoutInfo.visibleItemsInfo
                        .firstOrNull { it.key == key }?.let { it.offset + it.size / 2f }
                }
                val stopDrag = {
                    val shown = DragSort.merge(currentKeys, draggedOrder)
                    if (detector.moved) {
                        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                        // A quick drag can end before the rows have followed: the drop decides.
                        val center = detector.startCenter?.plus(detector.distance)
                        val slot = center?.let { y ->
                            val rows = state.layoutInfo.visibleItemsInfo
                            (rows.firstOrNull { y < it.offset + it.size } ?: rows.lastOrNull())?.index
                        }
                        val dropped = if (slot != null) DragSort.move(shown, key, slot) else shown
                        if (dropped != currentKeys) {
                            draggedOrder = dropped
                            currentOnReorder(dropped)
                        } else {
                            draggedOrder = null
                        }
                    }
                    heldKey = null
                }
                fun moveBy(step: Int): Boolean {
                    val shown = DragSort.merge(currentKeys, draggedOrder)
                    val moved = DragSort.move(shown, key, shown.indexOf(key) + step)
                    draggedOrder = moved
                    currentOnReorder(moved)
                    return true
                }
                val index = order.indexOf(key)
                val drag = DragSortRow(
                    modifier = Modifier
                        .draggableHandle(
                            onDragStarted = { startDrag() },
                            onDragStopped = { stopDrag() },
                            dragGestureDetector = detector
                        )
                        .semantics {
                            // Dragging needs a gesture; TalkBack gets actions.
                            holdLabel(key)?.let { label ->
                                onLongClick(label) { currentOnHold(key); true }
                            }
                            customActions = buildList {
                                if (index > 0) add(CustomAccessibilityAction("Move up") { moveBy(-1) })
                                if (index < order.lastIndex) add(CustomAccessibilityAction("Move down") { moveBy(1) })
                            }
                        },
                    isHeld = { heldKey != null },
                    onHold = { currentOnHold(key) }
                )
                Surface(
                    color = UiColors.background,
                    shadowElevation = if (dragging) 6.dp else 0.dp
                ) {
                    row(key, drag)
                }
            }
        }
        // Never empty: a list that ends in a row without height always says that it can scroll further.
        item(key = "FOOTER") { Box(Modifier.heightIn(min = 1.dp)) { footer() } }
    }
}

/** A drag after a long press that also reports how far the finger went. */
private class HoldDragDetector : DragGestureDetector {
    var startCenter: Float? = null
    var distance = 0f
        private set
    var moved = false
        private set

    override suspend fun PointerInputScope.detect(
        onDragStart: (Offset) -> Unit,
        onDragEnd: () -> Unit,
        onDragCancel: () -> Unit,
        onDrag: (change: PointerInputChange, dragAmount: Offset) -> Unit
    ) {
        detectDragGesturesAfterLongPress(
            onDragStart = {
                distance = 0f
                moved = false
                onDragStart(it)
            },
            onDragEnd = onDragEnd,
            onDragCancel = onDragCancel,
            onDrag = { change, amount ->
                distance += amount.y
                // A finger is never quite still: a small movement is still a hold.
                if (kotlin.math.abs(distance) > viewConfiguration.touchSlop) moved = true
                onDrag(change, amount)
            }
        )
    }
}
