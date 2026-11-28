package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.AuthScreen
import com.example.auth.signOutUser
import com.example.data.firebase.StoreRepository
import com.example.data.preferences.UserPreferencesRepository
import com.example.ui.components.AmarDokanSplashOverlay
import com.example.ui.components.NotificationsBottomSheet
import com.example.ui.components.OrderReceiptDialog
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.CustomerHomeScreen
import com.example.ui.screens.CustomerOrdersScreen
import com.example.ui.screens.SettingsAndProfileScreen
import com.example.ui.state.AmarDokanUiModel
import com.example.ui.state.AmarDokanViewModel
import com.example.ui.state.UiState
import com.example.ui.theme.AmarDokanTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

object NavRoutes {
    const val HOME = "home"
    const val CART = "cart"
    const val ORDERS = "orders"
    const val SETTINGS = "settings"
}

private data class CustomerNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AmarDokanRoot()
        }
    }
}

@Composable
fun AmarDokanRoot() {
    val context = LocalContext.current
    val prefsRepo = remember(context) { UserPreferencesRepository(context.applicationContext) }
    val userSettings by prefsRepo.settingsFlow.collectAsStateWithLifecycle(
        initialValue = com.example.data.preferences.UserSettings()
    )

    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(1200L)
        showSplash = false
    }

    val firebaseReady = remember(context) {
        FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
    }

    if (!firebaseReady) {
        AmarDokanTheme(darkTheme = userSettings.darkMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Firebase কনফিগারেশন (app/google-services.json) ছাড়া এই APK তৈরি হয়েছে। অনুগ্রহ করে app/google-services.json যোগ করে নতুন APK বিল্ড করুন।",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        return
    }

    var pendingPhoneName by remember { mutableStateOf("") }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    AmarDokanTheme(darkTheme = userSettings.darkMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                    onPendingNameChange = { pendingPhoneName = it }
                )
            } else {
                val uid = user.uid
                key(uid) {
                    AuthenticatedAmarDokanShell(
                        currentUserId = uid,
                        currentUserEmail = user.email ?: "",
                        currentUserPhone = user.phoneNumber ?: "",
                        currentUserName = user.displayName?.takeIf { it.isNotBlank() }
                            ?: pendingPhoneName.takeIf { it.isNotBlank() }
                            ?: "আমার দোকান গ্রাহক",
                        isEmailVerified = user.isEmailVerified,
                        prefsRepo = prefsRepo,
                        onSignedOut = { pendingPhoneName = "" }
                    )
                }
            }

            AmarDokanSplashOverlay(visible = showSplash)
        }
    }
}

@Composable
private fun AuthenticatedAmarDokanShell(
    currentUserId: String,
    currentUserEmail: String,
    currentUserPhone: String,
    currentUserName: String,
    isEmailVerified: Boolean,
    prefsRepo: UserPreferencesRepository,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: AmarDokanViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val repo = StoreRepository(app)
                AmarDokanViewModel(
                    repository = repo,
                    prefsRepository = prefsRepo,
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail,
                    currentUserPhone = currentUserPhone,
                    currentUserName = currentUserName,
                    isEmailVerified = isEmailVerified
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showNotifications by remember { mutableStateOf(false) }

    when (val state = uiState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        is UiState.Success -> {
            val model = state.data

            LaunchedEffect(model.statusBannerMessage) {
                val msg = model.statusBannerMessage
                if (!msg.isNullOrBlank()) {
                    snackbarHostState.showSnackbar(msg)
                    viewModel.clearStatusMessage()
                }
            }

            if (model.isAdminMode && model.isAdmin) {
                BackHandler { viewModel.setAdminMode(false) }
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        AdminDashboardScreen(
                            model = model,
                            onExitAdminMode = { viewModel.setAdminMode(false) },
                            onSaveProduct = viewModel::saveProduct,
                            onRestockProduct = viewModel::restockProduct,
                            onDeleteProduct = viewModel::deleteProduct,
                            onUpdateOrderStatus = viewModel::updateOrderStatus,
                            onSaveCoupon = viewModel::saveCoupon,
                            onDeleteCoupon = viewModel::deleteCoupon,
                            onSaveBanner = viewModel::saveBanner,
                            onDeleteBanner = viewModel::deleteBanner,
                            onSaveStoreProfile = viewModel::saveStoreProfile,
                            onReceiptCopied = { /* snackbar handled */ }
                        )
                    }
                }
            } else {
                CustomerNavScaffold(
                    model = model,
                    snackbarHostState = snackbarHostState,
                    viewModel = viewModel,
                    onOpenNotifications = { showNotifications = true },
                    onSignOut = {
                        onSignedOut()
                        signOutUser(credentialManager = credentialManager, scope = scope)
                    }
                )
            }

            if (showNotifications) {
                NotificationsBottomSheet(
                    notifications = model.notifications,
                    onMarkRead = viewModel::markNotificationRead,
                    onDismiss = { showNotifications = false }
                )
            }

            model.latestPlacedOrder?.let { placedOrder ->
                OrderReceiptDialog(
                    order = placedOrder,
                    storeProfile = model.storeProfile,
                    onDismiss = { viewModel.clearLatestPlacedOrder() },
                    onCopied = { }
                )
            }
        }
    }
}

@Composable
private fun CustomerNavScaffold(
    model: AmarDokanUiModel,
    snackbarHostState: SnackbarHostState,
    viewModel: AmarDokanViewModel,
    onOpenNotifications: () -> Unit,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: NavRoutes.HOME

    val navItems = remember {
        listOf(
            CustomerNavItem(NavRoutes.HOME, "হোম", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
            CustomerNavItem(NavRoutes.CART, "কার্ট", Icons.Filled.ShoppingCart, Icons.Outlined.ShoppingCart, "nav_cart"),
            CustomerNavItem(NavRoutes.ORDERS, "অর্ডার", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_orders"),
            CustomerNavItem(NavRoutes.SETTINGS, "সেটিংস", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
        )
    }

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTab(item.route) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (item.route == NavRoutes.CART && model.cartCount > 0) {
                                                Badge { Text("${model.cartCount}") }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    }
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(item.route) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (item.route == NavRoutes.CART && model.cartCount > 0) {
                                                Badge { Text("${model.cartCount}") }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    }
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = NavRoutes.HOME
                    ) {
                        composable(NavRoutes.HOME) {
                            CustomerHomeScreen(
                                model = model,
                                onSearchChange = viewModel::setSearchQuery,
                                onCategorySelect = viewModel::selectCategory,
                                onAddProduct = viewModel::incrementProductInCart,
                                onRemoveProduct = viewModel::decrementProductInCart,
                                onApplyBannerCoupon = { code ->
                                    viewModel.applyCouponCode(code)
                                    navigateTab(NavRoutes.CART)
                                },
                                onOpenNotifications = onOpenNotifications,
                                onToggleAdminMode = { viewModel.setAdminMode(true) },
                                onGoToCart = { navigateTab(NavRoutes.CART) }
                            )
                        }
                        composable(NavRoutes.CART) {
                            CartCheckoutScreen(
                                model = model,
                                onUpdateQuantity = viewModel::updateCartItemQuantity,
                                onApplyCoupon = viewModel::applyCouponCode,
                                onClearCoupon = viewModel::clearCoupon,
                                onPlaceOrder = viewModel::placeOrder,
                                onContinueShopping = { navigateTab(NavRoutes.HOME) }
                            )
                        }
                        composable(NavRoutes.ORDERS) {
                            CustomerOrdersScreen(
                                model = model,
                                onCancelOrder = viewModel::cancelCustomerOrder,
                                onReceiptCopied = { }
                            )
                        }
                        composable(NavRoutes.SETTINGS) {
                            SettingsAndProfileScreen(
                                model = model,
                                userName = viewModel.currentUserName,
                                userEmail = viewModel.currentUserEmail,
                                userPhone = viewModel.currentUserPhone,
                                onToggleDarkMode = viewModel::toggleDarkMode,
                                onToggleOrderAlerts = viewModel::toggleOrderAlerts,
                                onTogglePromoAlerts = viewModel::togglePromoAlerts,
                                onToggleAdminMode = viewModel::setAdminMode,
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }
}
