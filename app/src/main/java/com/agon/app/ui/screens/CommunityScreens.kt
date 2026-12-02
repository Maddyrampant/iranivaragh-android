package com.agon.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.AssignmentReturn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.agon.app.data.ReturnStatus
import com.agon.app.data.formatToman
import com.agon.app.data.toPersian
import com.agon.app.data.toPersianDigits
import com.agon.app.ui.components.EmptyStateCard
import com.agon.app.ui.components.ProductCard
import com.agon.app.ui.components.ProductCardLayout
import com.agon.app.ui.theme.IraniyaraghSpacing
import com.agon.app.ui.theme.IraniyaraghTheme
import com.agon.app.viewmodel.AppViewModel

@Composable
fun WishlistScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onNavigateToProduct: (String) -> Unit,
    onNavigateToShop: () -> Unit,
) {
    val wishlistProducts = vm.allProducts.filter { it.id in vm.wishlistIds }

    Scaffold(
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
                    }
                    Text("لیست علاقه‌مندی‌ها (${wishlistProducts.size.toPersian()})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(IraniyaraghSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(IraniyaraghSpacing.md),
        ) {
            if (wishlistProducts.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.FavoriteBorder,
                        title = "لیست علاقه‌مندی‌ها خالی است",
                        description = "کالاهای موردنیاز پروژه خود را با لمس قلب ذخیره کنید تا دسترسی سریعی به آن‌ها داشته باشید.",
                        actionLabel = "مشاهده فروشگاه",
                        onAction = onNavigateToShop,
                    )
                }
            } else {
                items(wishlistProducts, key = { it.id }) { p ->
                    ProductCard(
                        product = p,
                        layout = ProductCardLayout.LIST,
                        isWishlisted = true,
                        onClick = { onNavigateToProduct(p.id) },
                        onToggleWishlist = { vm.toggleWishlist(p.id) },
                        onQuickAdd = { vm.addToCart(p) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewsScreen(
    productId: String,
    vm: AppViewModel,
    onBack: () -> Unit,
) {
    val product = vm.allProducts.find { it.id == productId } ?: vm.allProducts.first()
    val productReviews = vm.reviews.filter { it.productId == product.id }
    val brandColors = IraniyaraghTheme.brandColors
    var showAddSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
                        }
                        Text("دیدگاه‌ها و امتیازات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Button(onClick = { showAddSheet = true }, shape = MaterialTheme.shapes.small) {
                        Text("ثبت دیدگاه")
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(IraniyaraghSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(IraniyaraghSpacing.md),
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, brandColors.cardBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(product.rating.toString().toPersianDigits(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("از ۵ امتیاز", style = MaterialTheme.typography.labelSmall)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(5 to 0.85f, 4 to 0.12f, 3 to 0.03f).forEach { (star, pct) ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${star.toPersian()}★", style = MaterialTheme.typography.labelSmall)
                                    LinearProgressIndicator(progress = { pct }, modifier = Modifier.weight(1f).height(6.dp))
                                }
                            }
                        }
                    }
                }
            }

            if (productReviews.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.RateReview,
                        title = "اولین دیدگاه را شما ثبت کنید",
                        description = "تجربه نصب یا کیفیت این محصول را با سایر نصاب‌ها و خریداران به اشتراک بگذارید.",
                        actionLabel = "نوشتن دیدگاه",
                        onAction = { showAddSheet = true },
                    )
                }
            } else {
                items(productReviews, key = { it.id }) { rev ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, brandColors.cardBorder),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(rev.authorFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    if (rev.isVerifiedBuyer) {
                                        Icon(Icons.Outlined.Verified, contentDescription = null, tint = brandColors.success, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text("${rev.rating.toPersian()} از ۵", style = MaterialTheme.typography.labelLarge, color = brandColors.bronze)
                            }
                            Text("${rev.roleBadgeFa} • ${rev.dateFa}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(rev.commentFa, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            var stars by remember { mutableIntStateOf(5) }
            var comment by remember { mutableStateOf("") }
            Column(modifier = Modifier.padding(IraniyaraghSpacing.lg), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("ثبت دیدگاه برای ${product.titleFa}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..5).forEach { s ->
                        IconButton(onClick = { stars = s }) {
                            Icon(
                                imageVector = if (s <= stars) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = null,
                                tint = brandColors.bronze,
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("تجربه خود درباره کیفیت، بسته‌بندی یا نصب بنویسید") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        if (comment.isNotBlank()) {
                            vm.submitReview(product.id, stars, comment)
                            showAddSheet = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("ارسال دیدگاه")
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun ReturnsScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
) {
    val brandColors = IraniyaraghTheme.brandColors
    Scaffold(
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
                    }
                    Text("مرجوعی و بازگشت وجه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(IraniyaraghSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(IraniyaraghSpacing.md),
        ) {
            if (vm.returnRequests.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Outlined.AssignmentReturn,
                        title = "درخواست مرجوعی فعالی ندارید",
                        description = "در صورت نیاز به عودت کالای تحویل‌شده تا ۷ روز می‌توانید از صفحه جزئیات سفارش اقدام کنید.",
                    )
                }
            } else {
                items(vm.returnRequests, key = { it.id }) { req ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, brandColors.cardBorder),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("سفارش ${req.orderNumber}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (req.status == ReturnStatus.REFUNDED) brandColors.successContainer else brandColors.warningContainer,
                                ) {
                                    Text(
                                        text = req.status.labelFa,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (req.status == ReturnStatus.REFUNDED) brandColors.success else brandColors.warning,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Text(req.productTitleFa, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("علت: ${req.reasonFa}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            HorizontalDivider()
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("تاریخ ثبت: ${req.dateFa}", style = MaterialTheme.typography.labelSmall)
                                Text("مبلغ عودتی: ${formatToman(req.refundAmountToman)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArticlesScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onOpenArticle: (String) -> Unit,
) {
    Scaffold(
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
                    }
                    Text("مجله آموزشی و فنی ایرانی یراق", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(IraniyaraghSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(IraniyaraghSpacing.md),
        ) {
            items(vm.articles, key = { it.id }) { art ->
                Surface(
                    onClick = { onOpenArticle(art.id) },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, IraniyaraghTheme.brandColors.cardBorder),
                ) {
                    Column {
                        Image(
                            painter = painterResource(art.imageRes),
                            contentDescription = art.titleFa,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                        )
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(art.categoryFa, style = MaterialTheme.typography.labelSmall, color = IraniyaraghTheme.brandColors.bronze)
                                Text("${art.dateFa} • ${art.readMinutes.toPersian()} دقیقه", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(art.titleFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(art.summaryFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArticleDetailScreen(
    articleId: String,
    vm: AppViewModel,
    onBack: () -> Unit,
    onNavigateToProduct: (String) -> Unit,
) {
    val article = vm.articles.find { it.id == articleId } ?: vm.articles.first()
    val related = article.relatedProductIds.mapNotNull { pid -> vm.allProducts.find { it.id == pid } }

    Scaffold(
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
                    }
                    Text(article.categoryFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(IraniyaraghSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(IraniyaraghSpacing.md),
        ) {
            item {
                Image(
                    painter = painterResource(article.imageRes),
                    contentDescription = article.titleFa,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(MaterialTheme.shapes.medium),
                )
            }
            item {
                Text(article.titleFa, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("${article.dateFa} • زمان مطالعه ${article.readMinutes.toPersian()} دقیقه", style = MaterialTheme.typography.labelMedium, color = IraniyaraghTheme.brandColors.bronze)
            }
            items(article.contentParagraphsFa) { para ->
                Text(para, style = MaterialTheme.typography.bodyLarge)
            }
            if (related.isNotEmpty()) {
                item {
                    HorizontalDivider()
                    Spacer(Modifier.height(6.dp))
                    Text("یراق‌آلات مرتبط با این آموزش", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(related, key = { it.id }) { p ->
                    ProductCard(
                        product = p,
                        layout = ProductCardLayout.LIST,
                        isWishlisted = p.id in vm.wishlistIds,
                        onClick = { onNavigateToProduct(p.id) },
                        onToggleWishlist = { vm.toggleWishlist(p.id) },
                        onQuickAdd = { vm.addToCart(p) },
                    )
                }
            }
        }
    }
}
