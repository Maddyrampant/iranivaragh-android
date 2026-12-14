package ir.iraniyaragh.feature.product

import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.iraniyaragh.core.model.ProductImage
import ir.iraniyaragh.core.ui.ImageUrls
import ir.iraniyaragh.core.ui.RemoteImage
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@Composable
internal fun galleryCountLabel(index: Int, total: Int): String {
    val digits = remember { NumberFormat.getIntegerInstance(Locale.forLanguageTag("fa-IR")) }
    return stringResource(R.string.product_gallery_count, digits.format(index), digits.format(total))
}

internal fun galleryZoom(value: Float): Float = if (value.isFinite()) value.coerceIn(1f, 4f) else 1f
internal fun galleryPanLimit(dimension: Int, scale: Float): Float = dimension.coerceAtLeast(0) * (galleryZoom(scale) - 1f) / 2f

@Composable
internal fun FullScreenProductGallery(
    images: List<ProductImage>,
    initialIndex: Int,
    onSelect: (Int) -> Unit,
    onClose: () -> Unit,
) {
    if (images.isEmpty()) return
    val pager = rememberPagerState(initialPage = initialIndex.coerceIn(images.indices)) { images.size }
    val scope = rememberCoroutineScope()
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.collect { onSelect(it) } }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().padding(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(galleryCountLabel(pager.currentPage + 1, images.size), Modifier.weight(1f))
                    TextButton(onClick = onClose) { Text(stringResource(R.string.product_gallery_close)) }
                }
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    key = { index -> images[index].id + ":" + index },
                ) { index ->
                    ZoomableGalleryPhoto(image = images[index], active = index == pager.settledPage)
                }
                if (images.size > 1) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(enabled = pager.currentPage > 0, onClick = {
                            scope.launch { pager.animateScrollToPage((pager.currentPage - 1).coerceIn(images.indices)) }
                        }) { Text(stringResource(R.string.product_gallery_previous)) }
                        TextButton(enabled = pager.currentPage < images.lastIndex, onClick = {
                            scope.launch { pager.animateScrollToPage((pager.currentPage + 1).coerceIn(images.indices)) }
                        }) { Text(stringResource(R.string.product_gallery_next)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomableGalleryPhoto(image: ProductImage, active: Boolean) {
    var zoom by remember(image.id) { mutableFloatStateOf(1f) }
    var pan by remember(image.id) { mutableStateOf(Offset.Zero) }
    var bounds by remember(image.id) { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(active) { if (!active) { zoom = 1f; pan = Offset.Zero } }
    val transforms = rememberTransformableState { zoomChange, panChange, _ ->
        val next = galleryZoom(zoom * zoomChange)
        val maxX = galleryPanLimit(bounds.width, next)
        val maxY = galleryPanLimit(bounds.height, next)
        zoom = next
        pan = Offset(
            (pan.x + panChange.x).coerceIn(-maxX, maxX),
            (pan.y + panChange.y).coerceIn(-maxY, maxY),
        )
    }
    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier.weight(1f).fillMaxWidth().clipToBounds()
                .onSizeChanged { bounds = it }
                .transformable(state = transforms, canPan = { zoom > 1f }, enabled = active),
        ) {
            RemoteImage(
                url = ImageUrls.preferred(image.sources),
                contentDescription = image.alt.takeIf { it.isNotBlank() }
                    ?: stringResource(ir.iraniyaragh.core.ui.R.string.product_image_content_description),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = pan.x
                    translationY = pan.y
                },
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            TextButton(onClick = { zoom = galleryZoom(zoom + 0.5f) }, enabled = active && zoom < 4f) {
                Text(stringResource(R.string.product_gallery_zoom_more))
            }
            TextButton(onClick = { zoom = 1f; pan = Offset.Zero }, enabled = active && zoom > 1f) {
                Text(stringResource(R.string.product_gallery_zoom_reset))
            }
        }
    }
}
