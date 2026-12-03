package ir.iraniyaragh.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import ir.iraniyaragh.core.designsystem.designScale
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun <T> CarouselRow(
    items: List<T>,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    itemSpacing: Dp? = null,
    contentPadding: PaddingValues? = null,
    showIndicators: Boolean = false,
    key: ((T) -> Any)? = null,
    itemContent: @Composable (T) -> Unit,
) {
    val scale = designScale()
    Column(modifier = modifier) {
        LazyRow(
            state = state,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = contentPadding ?: PaddingValues(),
            horizontalArrangement = Arrangement.spacedBy(itemSpacing ?: scale.spaceSm),
            flingBehavior = rememberSnapFlingBehavior(state),
        ) {
            itemsIndexed(items, key = { index, item -> key?.invoke(item) ?: index }) { _, item ->
                itemContent(item)
            }
        }
        if (showIndicators && items.size > 1) {
            CarouselIndicators(
                state = state,
                count = items.size,
                modifier = Modifier.padding(top = scale.spaceXs),
            )
        }
    }
}

@Composable
private fun CarouselIndicators(
    state: LazyListState,
    count: Int,
    modifier: Modifier = Modifier,
) {
    val scale = designScale()
    val scope = rememberCoroutineScope()
    val current by remember {
        derivedStateOf {
            val nearest = state.layoutInfo.visibleItemsInfo.minByOrNull { abs(it.offset) }
            (nearest?.index ?: state.firstVisibleItemIndex).coerceIn(0, count - 1)
        }
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count.coerceAtMost(MAX_INDICATORS)) { index ->
            val selected = index == current
            val label = stringResource(
                ir.iraniyaragh.core.designsystem.R.string.carousel_page,
                index + 1,
                count,
            )
            Box(
                modifier = Modifier
                    .size(scale.touchTarget)
                    .clickable(onClickLabel = label) {
                        scope.launch { state.animateScrollToItem(index) }
                    }
                    .semantics {
                        contentDescription = label
                        this.selected = selected
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(if (selected) scale.spaceSm else scale.spaceXs)
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f),
                        ),
                )
            }
        }
        if (count > MAX_INDICATORS) {
            Text(
                text = stringResource(
                    ir.iraniyaragh.core.designsystem.R.string.carousel_page,
                    current + 1,
                    count,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = scale.spaceSm),
            )
        }
    }
}

@Composable
fun SelectablePillRow(
    labels: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    CarouselRow(
        items = labels,
        modifier = modifier,
        key = { it },
    ) { label ->
        SelectablePill(label = label, onClick = { onSelect(label) })
    }
}

private const val MAX_INDICATORS = 8
