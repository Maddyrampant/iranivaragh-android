package com.agon.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.agon.app.data.ThemeMode
import com.agon.app.data.toPersian
import com.agon.app.ui.screens.AccountScreen
import com.agon.app.ui.screens.ArticleDetailScreen
import com.agon.app.ui.screens.ArticlesScreen
import com.agon.app.ui.screens.AuthScreen
import com.agon.app.ui.screens.CartScreen
import com.agon.app.ui.screens.CheckoutScreen
import com.agon.app.ui.screens.CreditInvoicesScreen
import com.agon.app.ui.screens.CustomDoorScreen
import com.agon.app.ui.screens.HomeScreen
import com.agon.app.ui.screens.NotificationsScreen
import com.agon.app.ui.screens.OrderDetailScreen
import com.agon.app.ui.screens.OrdersScreen
import com.agon.app.ui.screens.ProductDetailScreen
import com.agon.app.ui.screens.ReturnsScreen
import com.agon.app.ui.screens.ReviewsScreen
import com.agon.app.ui.screens.SearchScreen
import com.agon.app.ui.screens.SettingsScreen
import com.agon.app.ui.screens.ShopScreen
import com.agon.app.ui.screens.SupportAboutScreen
import com.agon.app.ui.screens.WishlistScreen
import com.agon.app.ui.theme.AgonAppTheme
import com.agon.app.ui.theme.IraniyaraghTheme
import com.agon.app.viewmodel.AppViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val vm: AppViewModel = viewModel()
            val darkTheme = when (vm.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AgonAppTheme(darkTheme = darkTheme) {
                    IraniyaraghApp(vm = vm)
                }
            }
        }
    }
}

private data class BottomNavTab(
    val route: String,
    val labelFa: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val primaryTabs = listOf(
    BottomNavTab("home", "خانه", Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavTab("shop", "فروشگاه", Icons.Filled.Storefront, Icons.Outlined.Storefront),
    BottomNavTab("search", "جستجو", Icons.Filled.Search, Icons.Outlined.Search),
    BottomNavTab("cart", "سبد خرید", Icons.Filled.ShoppingCart, Icons.Outlined.ShoppingCart),
    BottomNavTab("account", "حساب کاربری", Icons.Filled.Person, Icons.Outlined.Person),
)

@Composable
fun IraniyaraghApp(vm: AppViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute in primaryTabs.map { it.route }

    LaunchedEffect(vm.transientMessage) {
        val msg = vm.transientMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearTransientMessage()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                IraniyaraghBottomBar(
                    navController = navController,
                    currentRoute = currentRoute,
                    cartBadge = vm.cartBadgeCount,
                    unreadNotifs = vm.unreadNotificationCount,
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding),
        ) {
            composable("home") {
                HomeScreen(
                    vm = vm,
                    onNavigateToSearch = { navigatePrimaryTab(navController, "search") },
                    onNavigateToShopCategory = { catId ->
                        vm.openCategoryInShop(catId)
                        navigatePrimaryTab(navController, "shop")
                    },
                    onNavigateToProduct = { pid -> navController.navigate("product/$pid") },
                    onNavigateToCustomDoor = { navController.navigate("custom_door") },
                    onNavigateToNotifications = { navController.navigate("notifications") },
                    onNavigateToArticle = { aid -> navController.navigate("article/$aid") },
                    onNavigateToArticlesList = { navController.navigate("articles") },
                )
            }

            composable("shop") {
                ShopScreen(
                    vm = vm,
                    onNavigateToProduct = { pid -> navController.navigate("product/$pid") },
                )
            }

            composable("search") {
                SearchScreen(
                    vm = vm,
                    onNavigateToProduct = { pid -> navController.navigate("product/$pid") },
                    onNavigateToShopCategory = { catId ->
                        vm.openCategoryInShop(catId)
                        navigatePrimaryTab(navController, "shop")
                    },
                )
            }

            composable("cart") {
                CartScreen(
                    vm = vm,
                    onNavigateToProduct = { pid -> navController.navigate("product/$pid") },
                    onNavigateToShop = { navigatePrimaryTab(navController, "shop") },
                    onNavigateToCheckout = { navController.navigate("checkout") },
                )
            }

            composable("account") {
                AccountScreen(
                    vm = vm,
                    onNavigateToAuth = { navController.navigate("auth") },
                    onNavigateToOrders = { tab -> navController.navigate("orders/$tab") },
                    onNavigateToWishlist = { navController.navigate("wishlist") },
                    onNavigateToCreditInvoices = { navController.navigate("credit_invoices") },
                    onNavigateToReturns = { navController.navigate("returns") },
                    onNavigateToNotifications = { navController.navigate("notifications") },
                    onNavigateToArticles = { navController.navigate("articles") },
                    onNavigateToSettings = { navController.navigate("settings") },
                    onNavigateToSupport = { navController.navigate("support") },
                )
            }

            composable(
                route = "product/{productId}",
                arguments = listOf(navArgument("productId") { type = NavType.StringType }),
            ) { entry ->
                val pid = entry.arguments?.getString("productId") ?: "p1"
                ProductDetailScreen(
                    productId = pid,
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onNavigateToProduct = { nextId -> navController.navigate("product/$nextId") },
                    onNavigateToReviews = { revPid -> navController.navigate("reviews/$revPid") },
                )
            }

            composable("custom_door") {
                CustomDoorScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onViewCustomOrders = { navController.navigate("orders/1") },
                )
            }

            composable("checkout") {
                CheckoutScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onNavigateToAuth = { navController.navigate("auth") },
                    onOrderCompletedGoOrders = {
                        navController.navigate("orders/0") {
                            popUpTo("home")
                        }
                    },
                    onReturnToCart = { navController.popBackStack() },
                )
            }

            composable("auth") {
                AuthScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onAuthSuccess = { navController.popBackStack() },
                )
            }

            composable(
                route = "orders/{initialTab}",
                arguments = listOf(navArgument("initialTab") { type = NavType.IntType }),
            ) { entry ->
                val tab = entry.arguments?.getInt("initialTab") ?: 0
                OrdersScreen(
                    vm = vm,
                    initialTab = tab,
                    onBack = { navController.popBackStack() },
                    onNavigateToOrderDetail = { oid -> navController.navigate("order_detail/$oid") },
                    onNavigateToNewCustomDoor = { navController.navigate("custom_door") },
                )
            }

            composable("custom_door_orders") {
                OrdersScreen(
                    vm = vm,
                    initialTab = 1,
                    onBack = { navController.popBackStack() },
                    onNavigateToOrderDetail = { oid -> navController.navigate("order_detail/$oid") },
                    onNavigateToNewCustomDoor = { navController.navigate("custom_door") },
                )
            }

            composable(
                route = "order_detail/{orderId}",
                arguments = listOf(navArgument("orderId") { type = NavType.StringType }),
            ) { entry ->
                val oid = entry.arguments?.getString("orderId") ?: "ord1"
                OrderDetailScreen(
                    orderId = oid,
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onNavigateToInvoices = { navController.navigate("credit_invoices") },
                    onNavigateToCart = { navigatePrimaryTab(navController, "cart") },
                )
            }

            composable("credit_invoices") {
                CreditInvoicesScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                )
            }

            composable("notifications") {
                NotificationsScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onDeepLink = { route ->
                        if (route == "shop") {
                            navigatePrimaryTab(navController, "shop")
                        } else {
                            navController.navigate(route)
                        }
                    },
                )
            }

            composable("wishlist") {
                WishlistScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onNavigateToProduct = { pid -> navController.navigate("product/$pid") },
                    onNavigateToShop = { navigatePrimaryTab(navController, "shop") },
                )
            }

            composable(
                route = "reviews/{productId}",
                arguments = listOf(navArgument("productId") { type = NavType.StringType }),
            ) { entry ->
                val pid = entry.arguments?.getString("productId") ?: "p1"
                ReviewsScreen(
                    productId = pid,
                    vm = vm,
                    onBack = { navController.popBackStack() },
                )
            }

            composable("returns") {
                ReturnsScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                )
            }

            composable("articles") {
                ArticlesScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onOpenArticle = { aid -> navController.navigate("article/$aid") },
                )
            }

            composable(
                route = "article/{articleId}",
                arguments = listOf(navArgument("articleId") { type = NavType.StringType }),
            ) { entry ->
                val aid = entry.arguments?.getString("articleId") ?: "art1"
                ArticleDetailScreen(
                    articleId = aid,
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onNavigateToProduct = { pid -> navController.navigate("product/$pid") },
                )
            }

            composable("settings") {
                SettingsScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onTriggerAuthScreen = { navController.navigate("auth") },
                )
            }

            composable("support") {
                SupportAboutScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

private fun navigatePrimaryTab(navController: NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun IraniyaraghBottomBar(
    navController: NavHostController,
    currentRoute: String?,
    cartBadge: Int,
    unreadNotifs: Int,
) {
    val bronze = IraniyaraghTheme.brandColors.bronze
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        // Because LocalLayoutDirection is RTL, items render from Right to Left:
        // خانه -> فروشگاه -> جستجو -> سبد خرید -> حساب کاربری
        primaryTabs.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationBarItem(
                selected = selected,
                onClick = { navigatePrimaryTab(navController, tab.route) },
                icon = {
                    BadgedBox(
                        badge = {
                            when {
                                tab.route == "cart" && cartBadge > 0 -> {
                                    Badge(containerColor = bronze) {
                                        Text(cartBadge.toPersian(), color = Color.White)
                                    }
                                }
                                tab.route == "account" && unreadNotifs > 0 -> {
                                    Badge(containerColor = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.labelFa,
                        )
                    }
                },
                label = {
                    Text(
                        text = tab.labelFa,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            )
        }
    }
}
