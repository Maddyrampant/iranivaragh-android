package ir.iraniyaragh.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import ir.iraniyaragh.core.designsystem.BrandMark
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.feature.account.AccountServicesRoute
import ir.iraniyaragh.feature.account.CreditRoute
import ir.iraniyaragh.feature.account.InvoiceDetailRoute
import ir.iraniyaragh.feature.account.InvoicesRoute
import ir.iraniyaragh.feature.account.NotificationsRoute
import ir.iraniyaragh.feature.auth.AuthRoute
import ir.iraniyaragh.feature.auth.SessionStatusViewModel
import ir.iraniyaragh.feature.auth.SessionsRoute
import ir.iraniyaragh.feature.cart.CartRoute
import ir.iraniyaragh.feature.content.AboutRoute
import ir.iraniyaragh.feature.content.BlogDetailRoute
import ir.iraniyaragh.feature.content.BlogListRoute
import ir.iraniyaragh.feature.content.ContactRoute
import ir.iraniyaragh.feature.content.HelpRoute
import ir.iraniyaragh.feature.content.PrivacyRoute
import ir.iraniyaragh.feature.content.ReviewsRoute
import ir.iraniyaragh.feature.content.TermsRoute
import ir.iraniyaragh.feature.doors.DoorDesignerRoute
import ir.iraniyaragh.feature.doors.DoorOrderDetailRoute
import ir.iraniyaragh.feature.doors.DoorOrdersRoute
import ir.iraniyaragh.feature.catalog.CatalogRoute
import ir.iraniyaragh.feature.catalog.CategoriesRoute
import ir.iraniyaragh.feature.checkout.CheckoutRoute
import ir.iraniyaragh.feature.home.HomeRoute
import ir.iraniyaragh.feature.orders.OrderDetailRoute
import ir.iraniyaragh.feature.orders.OrdersRoute
import ir.iraniyaragh.feature.orders.PaymentResultRoute
import ir.iraniyaragh.feature.product.ProductRoute
import ir.iraniyaragh.feature.profile.ProfileRoute
import ir.iraniyaragh.feature.search.SearchRoute
import ir.iraniyaragh.feature.wishlist.WishlistRoute
import ir.iraniyaragh.feature.shop.ShopRoute
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute : NavKey {
    @Serializable
    data object Home : AppRoute

    @Serializable
    data object Shop : AppRoute

    @Serializable
    data object Categories : AppRoute

    @Serializable
    data object Search : AppRoute

    @Serializable
    data class Catalog(val categoryId: String? = null, val brandId: String? = null) : AppRoute

    @Serializable
    data object Cart : AppRoute

    @Serializable
    data object Checkout : AppRoute

    @Serializable
    data object Orders : AppRoute

    @Serializable
    data class OrderDetail(val orderId: String) : AppRoute

    @Serializable
    data class PaymentResult(val orderId: String) : AppRoute

    @Serializable
    data object Account : AppRoute

    @Serializable
    data class Product(val slug: String, val variantId: String? = null) : AppRoute

    @Serializable
    data object Sessions : AppRoute

    @Serializable
    data object Wishlist : AppRoute

    @Serializable
    data object AccountServices : AppRoute

    @Serializable
    data object Notifications : AppRoute

    @Serializable
    data object Credit : AppRoute

    @Serializable
    data object Invoices : AppRoute

    @Serializable
    data class InvoiceDetail(val invoiceId: String) : AppRoute

    @Serializable
    data object BlogList : AppRoute

    @Serializable
    data class BlogDetail(val slug: String) : AppRoute

    @Serializable
    data class Reviews(val slug: String) : AppRoute

    @Serializable
    data object DoorDesigner : AppRoute

    @Serializable
    data object DoorOrders : AppRoute

    @Serializable
    data class DoorOrderDetail(val orderId: String) : AppRoute

    @Serializable
    data object About : AppRoute

    @Serializable
    data object Contact : AppRoute

    @Serializable
    data object Help : AppRoute

    @Serializable
    data object Privacy : AppRoute

    @Serializable
    data object Terms : AppRoute
}

private data class RootDestination(
    val route: AppRoute,
    val icon: ImageVector,
    val labelRes: Int,
)

private data class TopBarMenuItem(
    val labelRes: Int,
    val onClick: () -> Unit,
)

private val rootDestinations = listOf(
    RootDestination(AppRoute.Home, Icons.Filled.Home, R.string.nav_home),
    RootDestination(AppRoute.Shop, Icons.Filled.Storefront, R.string.nav_shop),
    RootDestination(AppRoute.Categories, Icons.AutoMirrored.Filled.List, R.string.nav_categories),
    RootDestination(AppRoute.Cart, Icons.Filled.ShoppingCart, R.string.nav_cart),
    RootDestination(AppRoute.Account, Icons.Filled.AccountCircle, R.string.nav_account),
)

@Composable
private fun AppTopBar(
    currentRoute: AppRoute?,
    canNavigateBack: Boolean,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onCart: () -> Unit,
    onNavigate: (AppRoute) -> Unit,
) {
    val context = LocalContext.current
    val scale = designScale()
    var menuExpanded by remember { mutableStateOf(false) }
    val showSearch = currentRoute == AppRoute.Home || currentRoute == AppRoute.Shop ||
        currentRoute == AppRoute.Categories || currentRoute is AppRoute.Catalog
    val showCart = currentRoute != AppRoute.Cart && currentRoute != AppRoute.Checkout &&
        currentRoute !is AppRoute.PaymentResult
    val menuItems = buildList {
        if (currentRoute != AppRoute.Orders) {
            add(TopBarMenuItem(R.string.nav_orders) { onNavigate(AppRoute.Orders) })
        }
        add(TopBarMenuItem(R.string.nav_services) { onNavigate(AppRoute.AccountServices) })
        add(TopBarMenuItem(R.string.nav_blog) { onNavigate(AppRoute.BlogList) })
        add(TopBarMenuItem(R.string.nav_about) { onNavigate(AppRoute.About) })
        add(TopBarMenuItem(R.string.nav_contact) { onNavigate(AppRoute.Contact) })
        add(TopBarMenuItem(R.string.nav_help) { onNavigate(AppRoute.Help) })
        add(TopBarMenuItem(R.string.legal_privacy) { onNavigate(AppRoute.Privacy) })
        add(TopBarMenuItem(R.string.legal_terms) { onNavigate(AppRoute.Terms) })
        add(TopBarMenuItem(R.string.legal_disclosure) { openVerifiedLink(context, LegalLinks.DISCLOSURE_URL) })
    }

    Surface(
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = scale.contentPadding, vertical = scale.spaceXs),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = scale.elevation,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (canNavigateBack) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
            }
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                BrandMark()
                Text(
                    text = stringResource(R.string.app_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (showSearch) {
                IconButton(onClick = onSearch) {
                    Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.nav_search))
                }
            }
            if (showCart) {
                IconButton(onClick = onCart) {
                    Icon(Icons.Filled.ShoppingCart, contentDescription = stringResource(R.string.nav_cart))
                }
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_more))
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    menuItems.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(stringResource(item.labelRes)) },
                            onClick = {
                                menuExpanded = false
                                item.onClick()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppNavHost() {
    val context = LocalContext.current
    val backStack = rememberNavBackStack(AppRoute.Home)

    LaunchedEffect(Unit) {
        PaymentReturnHandler.returns.collect { orderId ->
            backStack.add(AppRoute.PaymentResult(orderId))
        }
    }

    val currentRoute = backStack.lastOrNull() as? AppRoute
    val selectedRoot = backStack.lastOrNull { route -> rootDestinations.any { it.route == route } } as? AppRoute
    val navigate: (AppRoute) -> Unit = { route ->
        if (backStack.lastOrNull() != route) backStack.add(route)
    }

    Scaffold(
        topBar = {
            AppTopBar(
                currentRoute = currentRoute,
                canNavigateBack = backStack.size > 1,
                onBack = { backStack.removeLastOrNull() },
                onSearch = { navigate(AppRoute.Search) },
                onCart = { navigate(AppRoute.Cart) },
                onNavigate = navigate,
            )
        },
        bottomBar = {
            NavigationBar {
                rootDestinations.forEach { destination ->
                    NavigationBarItem(
                        selected = selectedRoot == destination.route,
                        onClick = {
                            if (selectedRoot != destination.route) {
                                backStack.clear()
                                backStack.add(destination.route)
                            }
                        },
                        icon = {
                            Icon(destination.icon, contentDescription = null)
                        },
                        label = { Text(stringResource(destination.labelRes)) },
                    )
                }
            }
        },
    ) { padding ->
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            entryProvider = entryProvider {
                entry<AppRoute.Home> {
                    HomeRoute(
                        onProductClick = { slug -> backStack.add(AppRoute.Product(slug)) },
                        onCategoryClick = { id -> backStack.add(AppRoute.Catalog(categoryId = id)) },
                        onBrandClick = { id -> backStack.add(AppRoute.Catalog(brandId = id)) },
                        onSearchClick = {
                            backStack.clear()
                            backStack.add(AppRoute.Search)
                        },
                        onShopClick = {
                            backStack.clear()
                            backStack.add(AppRoute.Shop)
                        },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.Shop> {
                    ShopRoute(
                        onProductClick = { slug -> backStack.add(AppRoute.Product(slug)) },
                        onCategoryClick = { id -> backStack.add(AppRoute.Catalog(categoryId = id)) },
                        onBrandClick = { id -> backStack.add(AppRoute.Catalog(brandId = id)) },
                        onSearchClick = {
                            backStack.clear()
                            backStack.add(AppRoute.Search)
                        },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.Categories> {
                    CategoriesRoute(
                        onCategoryClick = { id -> backStack.add(AppRoute.Catalog(categoryId = id)) },
                        onBrandClick = { id -> backStack.add(AppRoute.Catalog(brandId = id)) },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.Search> {
                    SearchRoute(
                        onProductClick = { slug -> backStack.add(AppRoute.Product(slug)) },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.Catalog> { route ->
                    CatalogRoute(
                        categoryId = route.categoryId,
                        brandId = route.brandId,
                        onProductClick = { slug -> backStack.add(AppRoute.Product(slug)) },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.Cart> {
                    CartRoute(
                        onCheckoutClick = { backStack.add(AppRoute.Checkout) },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.Checkout> {
                    CheckoutRoute(
                        onOrderCreated = { orderId -> backStack.add(AppRoute.OrderDetail(orderId)) },
                        onBack = { backStack.removeLastOrNull() },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.Orders> {
                    OrdersRoute(
                        onOrderClick = { orderId -> backStack.add(AppRoute.OrderDetail(orderId)) },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.OrderDetail> { route ->
                    OrderDetailRoute(
                        orderId = route.orderId,
                        onBack = { backStack.removeLastOrNull() },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.PaymentResult> { route ->
                    PaymentResultRoute(
                        orderId = route.orderId,
                        onOrderClick = { backStack.add(AppRoute.OrderDetail(route.orderId)) },
                        onOrdersClick = { backStack.add(AppRoute.Orders) },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.Account> {
                    val sessionStatus: SessionStatusViewModel = hiltViewModel()
                    val identity by sessionStatus.sessionState.collectAsStateWithLifecycle()
                    if (identity == null) {
                        AuthRoute(
                            onAuthenticated = {
                                backStack.clear()
                                backStack.add(AppRoute.Account)
                            },
                            modifier = Modifier.padding(padding),
                        )
                    } else {
                        ProfileRoute(
                            onSessionsClick = { backStack.add(AppRoute.Sessions) },
                            onWishlistClick = { backStack.add(AppRoute.Wishlist) },
                            onServicesClick = { backStack.add(AppRoute.AccountServices) },
                            onSignedOut = {
                                backStack.clear()
                                backStack.add(AppRoute.Account)
                            },
                            modifier = Modifier.padding(padding),
                        )
                    }
                }
                entry<AppRoute.Product> { route ->
                    ProductRoute(
                        idOrSlug = route.slug,
                        requestedVariantId = route.variantId,
                        onReviewsClick = { slug -> backStack.add(AppRoute.Reviews(slug)) },
                        onCartClick = { backStack.add(AppRoute.Cart) },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.Sessions> {
                    SessionsRoute(
                        onSignedOut = {
                            backStack.clear()
                            backStack.add(AppRoute.Account)
                        },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.Wishlist> {
                    WishlistRoute(
                        onProductClick = { slug -> backStack.add(AppRoute.Product(slug)) },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.AccountServices> {
                    AccountServicesRoute(
                        onNotificationsClick = { backStack.add(AppRoute.Notifications) },
                        onCreditClick = { backStack.add(AppRoute.Credit) },
                        onInvoicesClick = { backStack.add(AppRoute.Invoices) },
                        onDoorsClick = { backStack.add(AppRoute.DoorDesigner) },
                        onBlogClick = { backStack.add(AppRoute.BlogList) },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.Notifications> {
                    NotificationsRoute(modifier = Modifier.padding(padding))
                }
                entry<AppRoute.Credit> {
                    CreditRoute(modifier = Modifier.padding(padding))
                }
                entry<AppRoute.Invoices> {
                    InvoicesRoute(
                        onInvoiceClick = { id -> backStack.add(AppRoute.InvoiceDetail(id)) },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.InvoiceDetail> { route ->
                    InvoiceDetailRoute(
                        invoiceId = route.invoiceId,
                        onBack = { backStack.removeLastOrNull() },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.BlogList> {
                    BlogListRoute(
                        onPostClick = { slug -> backStack.add(AppRoute.BlogDetail(slug)) },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.BlogDetail> { route ->
                    BlogDetailRoute(slug = route.slug, modifier = Modifier.padding(padding))
                }
                entry<AppRoute.Reviews> { route ->
                    ReviewsRoute(slug = route.slug, modifier = Modifier.padding(padding))
                }
                entry<AppRoute.About> {
                    AboutRoute(
                        onCategoriesClick = {
                            backStack.clear()
                            backStack.add(AppRoute.Categories)
                        },
                        onDoorsClick = { backStack.add(AppRoute.DoorDesigner) },
                        onContactClick = { backStack.add(AppRoute.Contact) },
                        onTermsClick = { backStack.add(AppRoute.Terms) },
                        onPrivacyClick = { backStack.add(AppRoute.Privacy) },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.Contact> {
                    ContactRoute(
                        onLinkClick = { link -> openContactLink(context, link) },
                        onHelpClick = { backStack.add(AppRoute.Help) },
                        onOrdersClick = { backStack.add(AppRoute.Orders) },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.Help> {
                    HelpRoute(
                        onContactClick = { backStack.add(AppRoute.Contact) },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.Privacy> {
                    PrivacyRoute(
                        onContactClick = { backStack.add(AppRoute.Contact) },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.Terms> {
                    TermsRoute(
                        onContactClick = { backStack.add(AppRoute.Contact) },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.DoorDesigner> {
                    DoorDesignerRoute(
                        onOrderClick = { id -> backStack.add(AppRoute.DoorOrderDetail(id)) },
                        onOrdersClick = { backStack.add(AppRoute.DoorOrders) },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.DoorOrders> {
                    DoorOrdersRoute(
                        onOrderClick = { id -> backStack.add(AppRoute.DoorOrderDetail(id)) },
                        modifier = Modifier.padding(padding),
                    )
                }
                entry<AppRoute.DoorOrderDetail> { route ->
                    DoorOrderDetailRoute(orderId = route.orderId, modifier = Modifier.padding(padding))
                }
            },
        )
    }
}
