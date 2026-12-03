package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.AuthHelper
import com.example.data.LocalPreferences
import com.example.model.FleetCatalog
import com.example.model.RentalOrder
import com.example.model.UiState
import com.example.ui.components.CityPickerDialog
import com.example.ui.components.MainNavTab
import com.example.ui.screens.AkunScreen
import com.example.ui.screens.ArmadaScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.KonfirmasiSewaScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.PembayaranCashScreen
import com.example.ui.screens.PembayaranQrisScreen
import com.example.ui.screens.PesananScreen
import com.example.ui.screens.PilihUnitScreen
import com.example.ui.screens.RegisterScreen
import com.example.ui.screens.StatusPembayaranScreen
import com.example.ui.screens.VerifikasiJaminanScreen
import com.example.ui.screens.WelcomeOnboardingScreen
import com.example.ui.theme.OtwInTheme
import com.example.ui.viewmodel.OtwViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private object Routes {
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val REGISTER = "register"

    const val DASHBOARD = "dashboard"
    const val ARMADA = "armada"
    const val PESANAN = "pesanan"
    const val AKUN = "akun"

    const val PILIH_UNIT = "pilih_unit/{carId}"
    const val VERIFIKASI_JAMINAN = "verifikasi_jaminan"
    const val KONFIRMASI_SEWA = "konfirmasi_sewa"
    const val PEMBAYARAN_QRIS = "pembayaran_qris/{orderId}"
    const val PEMBAYARAN_CASH = "pembayaran_cash/{orderId}"
    const val STATUS_PEMBAYARAN = "status_pembayaran/{orderId}"

    fun pilihUnit(carId: String) = "pilih_unit/$carId"
    fun pembayaranQris(orderId: String) = "pembayaran_qris/$orderId"
    fun pembayaranCash(orderId: String) = "pembayaran_cash/$orderId"
    fun statusPembayaran(orderId: String) = "status_pembayaran/$orderId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OtwInTheme {
                OtwRootApp()
            }
        }
    }
}

@Composable
private fun OtwRootApp() {
    val context = LocalContext.current
    val localPrefs = remember(context) { LocalPreferences(context.applicationContext) }
    val scope = rememberCoroutineScope()

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var authChecked by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            AuthHelper.attemptAutoSignIn(context)
        }
        authChecked = true
    }

    val hasSeenOnboarding by localPrefs.hasSeenOnboarding.collectAsStateWithLifecycle(initialValue = false)
    val rememberMe by localPrefs.rememberMe.collectAsStateWithLifecycle(initialValue = true)

    val user = currentUser
    if (!authChecked && user == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (user == null) {
        UnauthenticatedFlow(
            hasSeenOnboarding = hasSeenOnboarding,
            rememberMe = rememberMe,
            localPrefs = localPrefs,
            onSignInSuccess = { signedInUser ->
                currentUser = signedInUser
            }
        )
    } else {
        key(user.uid) {
            AuthenticatedFlow(
                user = user,
                onSignOut = {
                    scope.launch {
                        AuthHelper.signOut(context)
                    }
                }
            )
        }
    }
}

@Composable
private fun UnauthenticatedFlow(
    hasSeenOnboarding: Boolean,
    rememberMe: Boolean,
    localPrefs: LocalPreferences,
    onSignInSuccess: (FirebaseUser) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    var isSigningIn by rememberSaveable { mutableStateOf(false) }
    var authError by rememberSaveable { mutableStateOf<String?>(null) }

    val startDestination = remember(hasSeenOnboarding) {
        if (hasSeenOnboarding) Routes.LOGIN else Routes.ONBOARDING
    }

    fun triggerGoogleSignIn() {
        if (isSigningIn) return
        authError = null
        scope.launch {
            isSigningIn = true
            val result = AuthHelper.onGoogleSignInClicked(context)
            isSigningIn = false
            result.onSuccess { signedInUser ->
                onSignInSuccess(signedInUser)
            }.onFailure { err ->
                if (err !is GetCredentialCancellationException) {
                    authError = err.message ?: "Gagal masuk dengan Google."
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Routes.ONBOARDING) {
            WelcomeOnboardingScreen(
                onSkipToLogin = {
                    scope.launch { localPrefs.setOnboardingSeen(true) }
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                },
                onStartRegister = {
                    scope.launch { localPrefs.setOnboardingSeen(true) }
                    navController.navigate(Routes.REGISTER)
                },
                onGoToLogin = {
                    scope.launch { localPrefs.setOnboardingSeen(true) }
                    navController.navigate(Routes.LOGIN)
                }
            )
        }

        composable(Routes.LOGIN) {
            LoginScreen(
                isSigningIn = isSigningIn,
                errorMessage = authError,
                initialRememberMe = rememberMe,
                onLoginSubmit = { identifier, remember ->
                    scope.launch {
                        localPrefs.setRememberMe(remember)
                        if (identifier.contains("@")) {
                            localPrefs.saveDraftRegistration("", "", identifier)
                        } else if (identifier.isNotBlank()) {
                            localPrefs.saveDraftRegistration("", identifier, "")
                        }
                    }
                    triggerGoogleSignIn()
                },
                onGoogleLoginClick = { remember ->
                    scope.launch { localPrefs.setRememberMe(remember) }
                    triggerGoogleSignIn()
                },
                onGoToRegister = {
                    authError = null
                    navController.navigate(Routes.REGISTER)
                }
            )
        }

        composable(Routes.REGISTER) {
            RegisterScreen(
                isSigningIn = isSigningIn,
                errorMessage = authError,
                onRegisterSubmit = { fullName, username, email, _ ->
                    scope.launch {
                        localPrefs.saveDraftRegistration(fullName, username, email)
                    }
                    triggerGoogleSignIn()
                },
                onGoogleRegisterClick = { fullName, username, email ->
                    scope.launch {
                        localPrefs.saveDraftRegistration(fullName, username, email)
                    }
                    triggerGoogleSignIn()
                },
                onGoToLogin = {
                    authError = null
                    if (!navController.popBackStack()) {
                        navController.navigate(Routes.LOGIN)
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedFlow(
    user: FirebaseUser,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: OtwViewModel = viewModel(
        key = user.uid,
        factory = OtwViewModel.provideFactory(
            context = context,
            currentUserId = user.uid,
            authDisplayName = user.displayName.orEmpty(),
            authEmail = user.email.orEmpty()
        )
    )

    LaunchedEffect(user.uid) {
        viewModel.ensureProfileInitialized()
    }

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val bookingDraft by viewModel.bookingDraft.collectAsStateWithLifecycle()
    val dashboardSearch by viewModel.dashboardSearch.collectAsStateWithLifecycle()
    val dashboardCategory by viewModel.dashboardCategory.collectAsStateWithLifecycle()
    val armadaSearch by viewModel.armadaSearch.collectAsStateWithLifecycle()
    val armadaCategory by viewModel.armadaCategory.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    val profile = (profileState as? UiState.Success)?.data
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val firstName = profile?.firstName ?: user.displayName?.substringBefore(" ")?.ifBlank { "Budi" } ?: "Budi"
    val city = profile?.city?.ifBlank { "Jakarta Selatan" } ?: "Jakarta Selatan"
    val activeOrder = remember(orders) {
        orders.firstOrNull { it.orderStatus != RentalOrder.ORDER_DONE }
    }
    val hasUnreadNotice = (profile?.notificationsEnabled ?: true) && activeOrder != null

    var showCityDialog by rememberSaveable { mutableStateOf(false) }
    var showNotificationsDialog by rememberSaveable { mutableStateOf(false) }
    var showQuickScheduleDialog by rememberSaveable { mutableStateOf(false) }

    fun navigateBottomTab(tab: MainNavTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openOrderDetails(order: RentalOrder) {
        when {
            order.paymentMethod == RentalOrder.PAYMENT_QRIS &&
                order.paymentStatus == RentalOrder.PAY_UNPAID -> {
                navController.navigate(Routes.pembayaranQris(order.id))
            }
            order.paymentMethod == RentalOrder.PAYMENT_CASH -> {
                navController.navigate(Routes.pembayaranCash(order.id))
            }
            else -> {
                navController.navigate(Routes.statusPembayaran(order.id))
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.surface
    ) { outerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = outerPadding.calculateBottomPadding().coerceAtMost(0.dp))
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.DASHBOARD
            ) {
                composable(Routes.DASHBOARD) {
                    DashboardScreen(
                        firstName = firstName,
                        city = city,
                        hasUnreadNotice = hasUnreadNotice,
                        searchQuery = dashboardSearch,
                        selectedCategory = dashboardCategory,
                        bookingDraft = bookingDraft,
                        activeOrder = activeOrder,
                        onSearchChange = viewModel::setDashboardSearch,
                        onCategorySelected = viewModel::setDashboardCategory,
                        onCityClick = { showCityDialog = true },
                        onNotificationClick = { showNotificationsDialog = true },
                        onQuickDateClick = { showQuickScheduleDialog = true },
                        onSelectCar = { car ->
                            viewModel.selectCarForBooking(car.id)
                            navController.navigate(Routes.pilihUnit(car.id))
                        },
                        onOpenOrderStatus = { order -> openOrderDetails(order) },
                        onNavigateTab = ::navigateBottomTab
                    )
                }

                composable(Routes.ARMADA) {
                    ArmadaScreen(
                        firstName = firstName,
                        city = city,
                        hasUnreadNotice = hasUnreadNotice,
                        searchQuery = armadaSearch,
                        selectedCategory = armadaCategory,
                        onSearchChange = viewModel::setArmadaSearch,
                        onCategorySelected = viewModel::setArmadaCategory,
                        onCityClick = { showCityDialog = true },
                        onNotificationClick = { showNotificationsDialog = true },
                        onSelectCar = { car ->
                            viewModel.selectCarForBooking(car.id)
                            navController.navigate(Routes.pilihUnit(car.id))
                        },
                        onNavigateTab = ::navigateBottomTab
                    )
                }

                composable(Routes.PESANAN) {
                    PesananScreen(
                        firstName = firstName,
                        city = city,
                        hasUnreadNotice = hasUnreadNotice,
                        ordersState = ordersState,
                        onCityClick = { showCityDialog = true },
                        onNotificationClick = { showNotificationsDialog = true },
                        onOpenOrderAction = ::openOrderDetails,
                        onRentAgain = { carId ->
                            viewModel.selectCarForBooking(carId)
                            navController.navigate(Routes.pilihUnit(carId))
                        },
                        onCompleteOrder = viewModel::markOrderCompleted,
                        onBrowseFleet = { navigateBottomTab(MainNavTab.FLEET) },
                        onNavigateTab = ::navigateBottomTab
                    )
                }

                composable(Routes.AKUN) {
                    AkunScreen(
                        profile = profile,
                        orderCount = orders.size,
                        hasUnreadNotice = hasUnreadNotice,
                        onCityClick = { showCityDialog = true },
                        onNotificationClick = { showNotificationsDialog = true },
                        onSaveContactProfile = viewModel::updateContactProfile,
                        onOpenVerificationDocs = {
                            navController.navigate(Routes.VERIFIKASI_JAMINAN)
                        },
                        onOpenOrdersHistory = { navigateBottomTab(MainNavTab.ORDERS) },
                        onToggleNotifications = viewModel::updateNotificationsEnabled,
                        onSignOutClick = onSignOut,
                        onNavigateTab = ::navigateBottomTab
                    )
                }

                composable(
                    route = Routes.PILIH_UNIT,
                    arguments = listOf(navArgument("carId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val carId = backStackEntry.arguments?.getString("carId")
                    val car = FleetCatalog.findById(carId)
                    LaunchedEffect(car.id) {
                        viewModel.selectCarForBooking(car.id)
                    }
                    val isFav = profile?.favoriteCarIds?.contains(car.id) == true
                    PilihUnitScreen(
                        car = car,
                        bookingDraft = bookingDraft,
                        profile = profile,
                        isFavorite = isFav,
                        onBackClick = { navController.popBackStack() },
                        onToggleFavorite = { viewModel.toggleFavorite(car.id) },
                        onDateSelected = viewModel::updateStartDate,
                        onDaysChanged = viewModel::updateDays,
                        onUploadPhoto = { docType, uri ->
                            viewModel.attachDocumentPhoto(context, docType, uri)
                        },
                        onConfirmRentalClick = {
                            if (profile?.hasCompleteKyc == true) {
                                navController.navigate(Routes.KONFIRMASI_SEWA)
                            } else {
                                navController.navigate(Routes.VERIFIKASI_JAMINAN)
                            }
                        },
                        onNavigateTab = ::navigateBottomTab
                    )
                }

                composable(Routes.VERIFIKASI_JAMINAN) {
                    VerifikasiJaminanScreen(
                        profile = profile,
                        isBusy = isBusy,
                        onBackClick = { navController.popBackStack() },
                        onUploadPhoto = { docType, uri ->
                            viewModel.attachDocumentPhoto(context, docType, uri)
                        },
                        onSubmitVerification = { nik, simNumber ->
                            viewModel.submitKycVerification(nik, simNumber) {
                                navController.navigate(Routes.KONFIRMASI_SEWA)
                            }
                        },
                        onNavigateTab = ::navigateBottomTab
                    )
                }

                composable(Routes.KONFIRMASI_SEWA) {
                    KonfirmasiSewaScreen(
                        car = bookingDraft.car,
                        bookingDraft = bookingDraft,
                        profile = profile,
                        isBusy = isBusy,
                        onBackClick = { navController.popBackStack() },
                        onNotesChange = viewModel::updateNotes,
                        onPaymentMethodChange = viewModel::updatePaymentMethod,
                        onPayClick = {
                            viewModel.createBookingOrder { createdOrder ->
                                if (createdOrder.paymentMethod == RentalOrder.PAYMENT_CASH) {
                                    navController.navigate(Routes.pembayaranCash(createdOrder.id))
                                } else {
                                    navController.navigate(Routes.pembayaranQris(createdOrder.id))
                                }
                            }
                        },
                        onNavigateTab = ::navigateBottomTab
                    )
                }

                composable(
                    route = Routes.PEMBAYARAN_QRIS,
                    arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val orderId = backStackEntry.arguments?.getString("orderId").orEmpty()
                    val order = orders.firstOrNull { it.id == orderId } ?: orders.firstOrNull()
                    if (order != null) {
                        PembayaranQrisScreen(
                            order = order,
                            isBusy = isBusy,
                            onBackClick = { navController.popBackStack() },
                            onCheckStatusClick = {
                                viewModel.confirmQrisPayment(order) {
                                    navController.navigate(Routes.statusPembayaran(order.id))
                                }
                            },
                            onShowMessage = viewModel::showMessage,
                            onNavigateTab = ::navigateBottomTab
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }

                composable(
                    route = Routes.PEMBAYARAN_CASH,
                    arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val orderId = backStackEntry.arguments?.getString("orderId").orEmpty()
                    val order = orders.firstOrNull { it.id == orderId } ?: orders.firstOrNull()
                    if (order != null) {
                        PembayaranCashScreen(
                            order = order,
                            onBackClick = { navController.popBackStack() },
                            onAdminStatusChange = { status ->
                                viewModel.simulateAdminStatus(order, status)
                            },
                            onReuploadDocuments = {
                                navController.navigate(Routes.VERIFIKASI_JAMINAN)
                            },
                            onDoneToDashboard = {
                                navigateBottomTab(MainNavTab.HOME)
                            },
                            onNavigateTab = ::navigateBottomTab
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }

                composable(
                    route = Routes.STATUS_PEMBAYARAN,
                    arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val orderId = backStackEntry.arguments?.getString("orderId").orEmpty()
                    val order = orders.firstOrNull { it.id == orderId } ?: orders.firstOrNull()
                    if (order != null) {
                        StatusPembayaranScreen(
                            order = order,
                            onBackClick = { navController.popBackStack() },
                            onAdminStatusChange = { status ->
                                viewModel.simulateAdminStatus(order, status)
                            },
                            onReuploadDocuments = {
                                navController.navigate(Routes.VERIFIKASI_JAMINAN)
                            },
                            onDoneToDashboard = {
                                navigateBottomTab(MainNavTab.HOME)
                            },
                            onRefreshStatus = {
                                viewModel.showMessage("Status pesanan ${order.bookingCode} sudah terbaru.")
                            },
                            onNavigateTab = ::navigateBottomTab
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
            }
        }
    }

    if (showCityDialog) {
        CityPickerDialog(
            currentCity = city,
            cities = FleetCatalog.availableCities,
            onCitySelected = viewModel::updateCity,
            onDismiss = { showCityDialog = false }
        )
    }

    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            title = { Text("Notifikasi OTW.in") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (activeOrder != null) {
                        Text(
                            text = "• Pesanan ${activeOrder.bookingCode} (${activeOrder.carName}) berstatus ${
                                when (activeOrder.adminStatus) {
                                    RentalOrder.ADMIN_APPROVED -> "Di-ACC Admin"
                                    RentalOrder.ADMIN_REJECTED -> "Dokumen perlu diunggah ulang"
                                    else -> "Menunggu verifikasi admin"
                                }
                            }."
                        )
                    } else {
                        Text("• Belum ada pemberitahuan transaksi baru.")
                    }
                    Text("• Inspeksi kebersihan dan asuransi dasar aktif untuk semua unit OTW.in.")
                }
            },
            confirmButton = {
                if (activeOrder != null) {
                    TextButton(
                        onClick = {
                            showNotificationsDialog = false
                            openOrderDetails(activeOrder)
                        }
                    ) {
                        Text("Buka Pesanan")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotificationsDialog = false }) {
                    Text("Tutup")
                }
            }
        )
    }

    if (showQuickScheduleDialog) {
        val initialMillis = remember(bookingDraft.startDateIso) {
            runCatching {
                LocalDate.parse(bookingDraft.startDateIso, DateTimeFormatter.ISO_LOCAL_DATE)
                    .atStartOfDay(ZoneOffset.UTC)
                    .toInstant()
                    .toEpochMilli()
            }.getOrElse {
                LocalDate.of(2026, 12, 12).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            }
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showQuickScheduleDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedMillis = datePickerState.selectedDateMillis
                        if (selectedMillis != null) {
                            val iso = Instant.ofEpochMilli(selectedMillis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .format(DateTimeFormatter.ISO_LOCAL_DATE)
                            viewModel.updateStartDate(iso)
                        }
                        showQuickScheduleDialog = false
                    }
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = { viewModel.updateDays((bookingDraft.days - 1).coerceAtLeast(1)) }
                    ) {
                        Text("-1 Hari")
                    }
                    TextButton(
                        onClick = { viewModel.updateDays((bookingDraft.days + 1).coerceAtMost(30)) }
                    ) {
                        Text("+1 Hari (${bookingDraft.days}h)")
                    }
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
