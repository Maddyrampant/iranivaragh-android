package ir.iraniyaragh.feature.product

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.iraniyaragh.core.common.MoneyFormatter
import ir.iraniyaragh.core.common.Persian
import ir.iraniyaragh.core.designsystem.EmptyState
import ir.iraniyaragh.core.designsystem.ErrorRow
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.designsystem.NoticeCard
import ir.iraniyaragh.core.designsystem.PriceText
import ir.iraniyaragh.core.designsystem.SectionHeader
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.designsystem.errorLabel
import ir.iraniyaragh.core.model.Money
import ir.iraniyaragh.core.model.ProductDetail
import ir.iraniyaragh.core.model.ProductImage
import ir.iraniyaragh.core.model.ProductVariant
import ir.iraniyaragh.core.model.ReviewSummary
import ir.iraniyaragh.core.ui.CarouselRow
import ir.iraniyaragh.core.ui.ImageUrls
import ir.iraniyaragh.core.ui.RemoteImage
import ir.iraniyaragh.core.ui.StockBadge
import java.math.BigInteger
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.text.RegexOption

@Composable
fun ProductRoute(
    idOrSlug: String,
    requestedVariantId: String? = null,
    onComplementClick: (String) -> Unit = {},
    productAlerts: @Composable (ProductVariant) -> Unit = {},
    onReviewsClick: (String) -> Unit = {},
    onCartClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val viewModel: ProductViewModel = hiltViewModel()
    LaunchedEffect(idOrSlug, requestedVariantId) { viewModel.load(idOrSlug, requestedVariantId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    ProductScreen(
        state = state,
        onRetry = { viewModel.load(idOrSlug, requestedVariantId) },
        onReviewsClick = onReviewsClick,
        onCartClick = onCartClick,
        onSelectVariant = viewModel::selectVariant,
        onQuantityChange = viewModel::setQuantity,
        onAddToCart = viewModel::addToCart,
        onRemoveFromCart = viewModel::removeFromCart,
        onToggleWishlist = viewModel::toggleWishlist,
        onDismissCartNotice = viewModel::dismissCartNotice,
        onDismissCartError = viewModel::dismissCartError,
        onDismissWishlistError = viewModel::dismissWishlistError,
        onComplementClick = onComplementClick,
        productAlerts = productAlerts,
        modifier = modifier,
    )
}

@Composable
fun ProductScreen(
    state: ProductUiState,
    onRetry: () -> Unit,
    onReviewsClick: (String) -> Unit = {},
    onCartClick: () -> Unit = {},
    onSelectVariant: (String) -> Unit = {},
    onQuantityChange: (Int) -> Unit = {},
    onAddToCart: () -> Unit = {},
    onRemoveFromCart: () -> Unit = {},
    onToggleWishlist: () -> Unit = {},
    onDismissCartNotice: () -> Unit = {},
    onDismissCartError: () -> Unit = {},
    onDismissWishlistError: () -> Unit = {},
    onComplementClick: (String) -> Unit = {},
    productAlerts: @Composable (ProductVariant) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val detail = state.detail
    when {
        detail != null -> ProductContent(
            detail = detail,
            state = state,
            onRetry = onRetry,
            onReviewsClick = onReviewsClick,
            onCartClick = onCartClick,
            onSelectVariant = onSelectVariant,
            onQuantityChange = onQuantityChange,
            onAddToCart = onAddToCart,
            onRemoveFromCart = onRemoveFromCart,
            onToggleWishlist = onToggleWishlist,
            onDismissCartNotice = onDismissCartNotice,
            onDismissCartError = onDismissCartError,
            onDismissWishlistError = onDismissWishlistError,
            onComplementClick = onComplementClick,
            productAlerts = productAlerts,
            modifier = modifier,
        )

        state.error != null -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            ErrorRow(message = errorLabel(state.error), onRetry = onRetry)
        }

        state.isLoading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            LoadingRow()
        }

        else -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(title = stringResource(R.string.product_empty))
        }
    }
}

@Composable
private fun ProductContent(
    detail: ProductDetail,
    state: ProductUiState,
    onRetry: () -> Unit,
    onReviewsClick: (String) -> Unit,
    onCartClick: () -> Unit,
    onSelectVariant: (String) -> Unit,
    onQuantityChange: (Int) -> Unit,
    onAddToCart: () -> Unit,
    onRemoveFromCart: () -> Unit,
    onToggleWishlist: () -> Unit,
    onDismissCartNotice: () -> Unit,
    onDismissCartError: () -> Unit,
    onDismissWishlistError: () -> Unit,
    onComplementClick: (String) -> Unit,
    productAlerts: @Composable (ProductVariant) -> Unit,
    modifier: Modifier,
) {
    val scale = designScale()
    val gallery = remember(detail.product.id) {
        (listOfNotNull(detail.product.image) + detail.media)
            .distinctBy { ImageUrls.preferred(it.sources) ?: it.id }
    }
    var selectedImage by remember(detail.product.id) { mutableIntStateOf(0) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(scale.contentPadding),
        verticalArrangement = Arrangement.spacedBy(scale.spaceSm),
    ) {
        if (state.isLoading) LoadingRow(compact = true)
        state.error?.let {
            ErrorRow(
                message = errorLabel(it, stringResource(ir.iraniyaragh.core.designsystem.R.string.error_partial)),
                onRetry = onRetry,
            )
        }
        if (state.showingCachedContent) NoticeCard(stringResource(R.string.product_cached_notice))
        ProductHeader(
            detail = detail,
            wishlisted = state.wishlisted,
            wishlistBusy = state.isWishlistBusy,
            onToggleWishlist = onToggleWishlist,
        )
        state.reviewSummary?.takeIf { it.count > 0 }?.let { summary ->
            ReviewSummaryRow(
                summary = summary,
                onClick = { onReviewsClick(detail.product.slug) },
            )
        }
        state.wishlistError?.let {
            InlineMessage(
                text = errorLabel(it, stringResource(R.string.product_wishlist_error)),
                isError = true,
                onDismiss = onDismissWishlistError,
            )
        }
        ProductHero(
            images = gallery,
            selectedIndex = selectedImage.coerceIn(0, (gallery.size - 1).coerceAtLeast(0)),
            onSelect = { selectedImage = it },
        )
        state.cartNotice?.let { notice ->
            InlineMessage(text = notice.message(), onDismiss = onDismissCartNotice)
        }
        state.cartError?.let {
            InlineMessage(
                text = errorLabel(it, stringResource(R.string.product_cart_error)),
                isError = true,
                onDismiss = onDismissCartError,
            )
        }
        ProductPurchaseSection(
            detail = detail,
            state = state,
            onSelectVariant = onSelectVariant,
            onQuantityChange = onQuantityChange,
            onAddToCart = onAddToCart,
            onRemoveFromCart = onRemoveFromCart,
            onCartClick = onCartClick,
        )
        ir.iraniyaragh.core.ui.CompareAction(detail.product)
        state.selectedVariant?.takeIf { state.canAddToCart && !state.showingCachedContent }?.let { selected ->
            PublicEstimatePanel(selected.id, state.quantity, onQuantityChange.takeIf { state.cartLine == null })
        }
        state.selectedVariant?.takeIf { it.isActive && !state.showingCachedContent }?.let { productAlerts(it) }
        SelectedVariantSpecs(state.selectedVariant)
        if (!state.showingCachedContent) ProductComplementsPanel(detail.product, onComplementClick)
        detail.description?.let { description ->
            Column {
                SectionHeader(title = stringResource(R.string.product_description))
                Text(
                    text = AnnotatedString.fromHtml(sanitizeHtml(description)),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        if (detail.product.slug.isNotBlank()) {
            OutlinedButton(
                onClick = { onReviewsClick(detail.product.slug) },
                modifier = Modifier.fillMaxWidth().height(scale.touchTarget),
            ) {
                Text(stringResource(R.string.product_reviews))
            }
        }
    }
}

@Composable
private fun ReviewSummaryRow(
    summary: ReviewSummary,
    onClick: () -> Unit,
) {
    val average = summary.average ?: return
    val scale = designScale()
    val rounded = average.roundToInt()
    val averageText = Persian.toPersianDigits(String.format(Locale.US, "%.1f", average))
    val countText = Persian.toPersianDigits(summary.count.toString())
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(scale.spaceSm))
            .clickable(onClick = onClick)
            .padding(vertical = scale.spaceXs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(scale.spaceXs),
    ) {
        repeat(5) { index ->
            Icon(
                imageVector = if (index < rounded) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = null,
                tint = if (index < rounded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = stringResource(R.string.product_reviews_summary, averageText, countText),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun ProductHeader(
    detail: ProductDetail,
    wishlisted: Boolean,
    wishlistBusy: Boolean,
    onToggleWishlist: () -> Unit,
) {
    val scale = designScale()
    val wishlistLabel = stringResource(
        if (wishlisted) R.string.product_wishlist_remove else R.string.product_wishlist_add,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(scale.spaceSm),
    ) {
        Column(Modifier.weight(1f)) {
            Text(detail.product.name, style = MaterialTheme.typography.headlineSmall)
            detail.brandName?.let {
                Text(
                    stringResource(R.string.product_brand, it),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = scale.spaceXs),
                )
            }
            detail.categoryName?.let {
                Text(
                    stringResource(R.string.product_category, it),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            StockBadge(
                status = detail.product.stockStatus,
                modifier = Modifier.padding(top = scale.spaceSm),
            )
        }
        IconButton(
            onClick = onToggleWishlist,
            enabled = !wishlistBusy,
            modifier = Modifier
                .size(scale.touchTarget)
                .semantics { contentDescription = wishlistLabel },
        ) {
            Icon(
                imageVector = if (wishlisted) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun ProductPurchaseSection(
    detail: ProductDetail,
    state: ProductUiState,
    onSelectVariant: (String) -> Unit,
    onQuantityChange: (Int) -> Unit,
    onAddToCart: () -> Unit,
    onRemoveFromCart: () -> Unit,
    onCartClick: () -> Unit,
) {
    val scale = designScale()
    val activeVariants = remember(detail.product.id, detail.variants) {
        detail.variants.filter { it.isActive }
    }
    val selected = state.selectedVariant
    val line = state.cartLine
    val price = selected?.salePrice ?: detail.product.startingPrice
    // The catalog summary previous price is not a price for an arbitrary SKU.
    val previousPrice = detail.product.previousPrice.takeIf { activeVariants.size <= 1 }
    val discount = price?.let { discountPercent(it, previousPrice) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(scale.radiusLg),
    ) {
        Column(
            modifier = Modifier.padding(scale.spaceMd),
            verticalArrangement = Arrangement.spacedBy(scale.spaceSm),
        ) {
            SectionHeader(title = stringResource(R.string.product_purchase))
            Text(
                text = stringResource(
                    if (activeVariants.size > 1 && selected == null) R.string.product_starting_price
                    else R.string.product_price_display,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(scale.spaceSm),
            ) {
                if (price == null) {
                    Text(
                        text = stringResource(R.string.product_price_unavailable),
                        style = MaterialTheme.typography.titleMedium,
                    )
                } else {
                    PriceText(amount = price.amount, emphasized = true)
                    if (previousPrice != null && discount != null) {
                        Text(
                            text = MoneyFormatter.toman(
                                previousPrice.amount,
                                stringResource(ir.iraniyaragh.core.designsystem.R.string.currency_toman),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough,
                        )
                        Text(
                            text = stringResource(R.string.product_discount, discount),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(scale.radiusSm))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = scale.spaceXs, vertical = scale.spaceXxs),
                        )
                    }
                }
            }
            StockBadge(status = selected?.stockStatus ?: detail.product.stockStatus)

            if (activeVariants.size > 1) {
                Text(
                    text = stringResource(R.string.product_select_variant),
                    style = MaterialTheme.typography.labelLarge,
                )
                CarouselRow(
                    items = activeVariants,
                    key = { it.id },
                ) { variant ->
                    FilterChip(
                        selected = variant.id == selected?.id,
                        onClick = { onSelectVariant(variant.id) },
                        label = { Text(variant.label()) },
                    )
                }
            }

            when {
                selected == null -> Text(
                    text = stringResource(R.string.product_no_purchasable_variant),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                line != null -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(scale.spaceSm),
                    ) {
                        QuantityControl(
                            value = line.quantity,
                            canDecrease = line.quantity > 1,
                            canIncrease = line.available > line.quantity &&
                                line.quantity < MAX_CART_LINE_QUANTITY,
                            enabled = !state.isCartBusy,
                            onDecrease = { onQuantityChange(line.quantity - 1) },
                            onIncrease = { onQuantityChange(line.quantity + 1) },
                        )
                        OutlinedButton(
                            onClick = onRemoveFromCart,
                            enabled = !state.isCartBusy,
                            modifier = Modifier.weight(1f).height(scale.touchTarget),
                        ) {
                            Text(stringResource(R.string.product_remove_from_cart))
                        }
                    }
                    Button(
                        onClick = onCartClick,
                        modifier = Modifier.fillMaxWidth().height(scale.touchTarget),
                    ) {
                        Icon(Icons.Filled.ShoppingCart, contentDescription = null)
                        Spacer(Modifier.width(scale.spaceXs))
                        Text(stringResource(R.string.product_view_cart))
                    }
                }

                else -> {
                    if (state.canAddToCart) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(scale.spaceSm),
                        ) {
                            QuantityControl(
                                value = state.quantity,
                                canDecrease = state.quantity > 1,
                                canIncrease = state.quantity < MAX_CART_LINE_QUANTITY,
                                enabled = !state.isCartBusy,
                                onDecrease = { onQuantityChange(state.quantity - 1) },
                                onIncrease = { onQuantityChange(state.quantity + 1) },
                            )
                            Button(
                                onClick = onAddToCart,
                                enabled = !state.isCartBusy,
                                modifier = Modifier.weight(1f).height(scale.touchTarget),
                            ) {
                                Icon(Icons.Filled.ShoppingCart, contentDescription = null)
                                Spacer(Modifier.width(scale.spaceXs))
                                Text(stringResource(R.string.product_add_to_cart))
                            }
                        }
                    } else {
                        Button(
                            onClick = onAddToCart,
                            enabled = false,
                            modifier = Modifier.fillMaxWidth().height(scale.touchTarget),
                        ) {
                            Text(stringResource(R.string.product_unavailable))
                        }
                    }
                    OutlinedButton(
                        onClick = onCartClick,
                        modifier = Modifier.fillMaxWidth().height(scale.touchTarget),
                    ) {
                        Text(stringResource(R.string.product_view_cart))
                    }
                }
            }

            Text(
                text = stringResource(R.string.product_shipping_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun QuantityControl(
    value: Int,
    canDecrease: Boolean,
    canIncrease: Boolean,
    enabled: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    val scale = designScale()
    val decreaseLabel = stringResource(R.string.product_decrease)
    val increaseLabel = stringResource(R.string.product_increase)
    Row(verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(
            onClick = onDecrease,
            enabled = enabled && canDecrease,
            modifier = Modifier
                .size(scale.touchTarget)
                .semantics { contentDescription = decreaseLabel },
        ) {
            Icon(Icons.Filled.Remove, contentDescription = null)
        }
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = scale.spaceXl),
        )
        FilledTonalIconButton(
            onClick = onIncrease,
            enabled = enabled && canIncrease,
            modifier = Modifier
                .size(scale.touchTarget)
                .semantics { contentDescription = increaseLabel },
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
        }
    }
}

@Composable
private fun SelectedVariantSpecs(variant: ProductVariant?) {
    val scale = designScale()
    if (variant == null) return
    val attributes = variant.attributeValues.map { attribute ->
        attribute.attributeName.ifBlank { attribute.attributeCode } to attribute.optionLabel
    }
    val dimensions = listOfNotNull(
        variant.lengthCm?.let { stringResource(R.string.product_dimension_length) to it.asMeasure() },
        variant.widthCm?.let { stringResource(R.string.product_dimension_width) to it.asMeasure() },
        variant.heightCm?.let { stringResource(R.string.product_dimension_height) to it.asMeasure() },
    )
    if (attributes.isEmpty() && dimensions.isEmpty()) return
    Column {
        SectionHeader(title = stringResource(R.string.product_specs))
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(scale.spaceSm),
                verticalArrangement = Arrangement.spacedBy(scale.spaceXs),
            ) {
                (attributes + dimensions).forEach { (label, value) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(scale.spaceSm),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineMessage(
    text: String,
    isError: Boolean = false,
    onDismiss: () -> Unit,
) {
    val scale = designScale()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isError) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.primaryContainer
            },
        ),
        shape = RoundedCornerShape(scale.radiusSm),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = scale.spaceSm, vertical = scale.spaceXs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                },
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.product_dismiss))
            }
        }
    }
}

@Composable
private fun ProductNotice.message(): String = when (this) {
    ProductNotice.Added -> stringResource(R.string.product_added_notice)
    ProductNotice.QuantityUpdated -> stringResource(R.string.product_quantity_updated_notice)
    ProductNotice.Removed -> stringResource(R.string.product_removed_notice)
    ProductNotice.QuoteChanged -> stringResource(R.string.product_quote_changed_notice)
    ProductNotice.StockConflict -> stringResource(R.string.product_stock_conflict_notice)
    is ProductNotice.QuantitiesAdjusted -> stringResource(R.string.product_adjusted_notice)
}

@Composable
private fun ProductHero(
    images: List<ProductImage>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val scale = designScale()
    val selectedImage = images.getOrNull(selectedIndex)
    var galleryOpen by remember(images) { mutableStateOf(false) }
    if (galleryOpen && images.isNotEmpty()) {
        FullScreenProductGallery(images, selectedIndex, onSelect) { galleryOpen = false }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(scale.heroHeight)
            .clip(RoundedCornerShape(scale.radiusLg))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(enabled = selectedImage != null, onClickLabel = stringResource(R.string.product_gallery_open)) {
                galleryOpen = true
            },
    ) {
        RemoteImage(
            url = ImageUrls.preferred(selectedImage?.sources),
            contentDescription = selectedImage?.alt?.takeIf { it.isNotBlank() }
                ?: stringResource(ir.iraniyaragh.core.ui.R.string.product_image_content_description),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
    if (images.size > 1) {
        Column {
            SectionHeader(
                title = stringResource(R.string.product_gallery),
                subtitle = galleryCountLabel(selectedIndex + 1, images.size),
            )
            CarouselRow(
                items = images.mapIndexed { index, image -> index to image },
                key = { it.first },
            ) { (index, image) ->
                val isSelected = index == selectedIndex
                val label = galleryCountLabel(index + 1, images.size)
                Box(
                    modifier = Modifier
                        .width(scale.cardWidth / 2)
                        .height(scale.cardImageHeight / 2)
                        .clip(RoundedCornerShape(scale.radiusSm))
                        .border(
                            width = if (isSelected) scale.spaceXxs else 0.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shape = RoundedCornerShape(scale.radiusSm),
                        )
                        .clickable { onSelect(index) }
                        .semantics {
                            contentDescription = label
                            selected = isSelected
                        },
                ) {
                    RemoteImage(
                        url = ImageUrls.preferred(image.sources),
                        contentDescription = image.alt.takeIf { it.isNotBlank() }
                            ?: stringResource(ir.iraniyaragh.core.ui.R.string.product_image_content_description),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

private fun ProductVariant.label(): String =
    title?.takeIf { it.isNotBlank() }
        ?: attributeValues.filter { it.isVariantAxis }
            .joinToString(" / ") { it.optionLabel }
            .takeIf { it.isNotBlank() }
        ?: sku

private fun discountPercent(price: Money, previous: Money?): Int? {
    if (previous == null || previous.currency != price.currency) return null
    if (previous.amount <= price.amount || previous.amount.signum() <= 0) return null
    return previous.amount
        .subtract(price.amount)
        .multiply(BigInteger.valueOf(100))
        .divide(previous.amount)
        .toInt()
        .takeIf { it > 0 }
}

private fun Double.asMeasure(): String =
    if (this % 1.0 == 0.0) toInt().toString() else String.format(Locale.US, "%.1f", this)

private fun sanitizeHtml(html: String): String {
    val withoutComments = htmlCommentRegex.replace(html, "")
    val withoutUnsafeBlocks = unsafeHtmlBlockRegex.replace(withoutComments, "")
    val withTableBreaks = withoutUnsafeBlocks
        .replace(Regex("</\\s*t[dh]\\s*>", RegexOption.IGNORE_CASE), "  |  ")
        .replace(Regex("</\\s*tr\\s*>", RegexOption.IGNORE_CASE), "\n")
    val safe = htmlTagRegex.replace(withTableBreaks) { match ->
        val tag = match.groupValues[1].lowercase()
        if (tag !in htmlTagAllowlist) {
            ""
        } else {
            val name = when (tag) {
                "strong" -> "b"
                "em" -> "i"
                else -> tag
            }
            if (match.value.startsWith("</")) "</$name>" else "<$name>"
        }
    }
    return safe.replace(Regex("""\n[ \t]*\n(?:[ \t]*\n)+"""), "\n\n").trim()
}

private val htmlCommentRegex = Regex("<!--[\\s\\S]*?-->")
private val unsafeHtmlBlockRegex = Regex(
    "<(script|style|iframe|object|embed|svg|video|audio|form)\\b[^>]*>[\\s\\S]*?</\\s*\\1\\s*>",
    RegexOption.IGNORE_CASE,
)
private val htmlTagRegex = Regex("</?\\s*([a-zA-Z][a-zA-Z0-9]*)\\b[^>]*>", RegexOption.IGNORE_CASE)
private val htmlTagAllowlist = setOf(
    "b", "strong", "i", "em", "u", "br", "p", "div", "blockquote", "code", "pre",
    "ul", "ol", "li", "h1", "h2", "h3", "h4", "h5", "h6",
)
