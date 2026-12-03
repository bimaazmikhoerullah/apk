package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FleetCatalog
import com.example.model.RentalOrder
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.extractInitials
import com.example.model.formatRupiah
import com.example.ui.components.MainNavTab
import com.example.ui.components.OtwBottomNavBar
import com.example.ui.components.OtwFilterChip
import com.example.ui.components.OtwMainTopBar
import com.example.ui.theme.MonoMediumStyle

enum class OrderFilterTab(val key: String, val label: String) {
    ALL("all", "Semua"),
    ACTIVE("active", "Aktif"),
    PENDING("pending", "Menunggu"),
    DONE("done", "Selesai")
}

@Composable
fun PesananScreen(
    firstName: String,
    city: String,
    hasUnreadNotice: Boolean,
    ordersState: UiState<List<RentalOrder>>,
    onCityClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onOpenOrderAction: (RentalOrder) -> Unit,
    onRentAgain: (String) -> Unit,
    onCompleteOrder: (RentalOrder) -> Unit,
    onBrowseFleet: () -> Unit,
    onNavigateTab: (MainNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by rememberSaveable { mutableStateOf(OrderFilterTab.ALL) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            OtwMainTopBar(
                firstName = firstName,
                city = city,
                hasUnreadNotice = hasUnreadNotice,
                onCityClick = onCityClick,
                onNotificationClick = onNotificationClick
            )
        },
        bottomBar = {
            OtwBottomNavBar(
                selectedTab = MainNavTab.ORDERS,
                onTabSelected = onNavigateTab
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "orders_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Daftar Pesanan",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Pantau status verifikasi, pembayaran, dan riwayat sewa Anda.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OrderFilterTab.entries.forEach { tab ->
                                OtwFilterChip(
                                    label = tab.label,
                                    selected = tab == selectedFilter,
                                    onClick = { selectedFilter = tab },
                                    testTag = "orders_filter_${tab.key}"
                                )
                            }
                        }
                    }
                }

                when (ordersState) {
                    UiState.Loading -> {
                        item(key = "orders_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    is UiState.Error -> {
                        item(key = "orders_error") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = ordersState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }

                    is UiState.Success -> {
                        val filteredOrders = ordersState.data.filter { order ->
                            selectedFilter == OrderFilterTab.ALL || order.orderStatus == selectedFilter.key
                        }

                        if (filteredOrders.isEmpty()) {
                            item(key = "orders_empty") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ReceiptLong,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Text(
                                            text = "Belum ada pesanan",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Pilih unit mobil dari katalog armada untuk memulai penyewaan pertama Anda.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(
                                            onClick = onBrowseFleet,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .padding(top = 6.dp)
                                                .heightIn(min = 48.dp)
                                                .testTag("orders_empty_browse_button")
                                        ) {
                                            Text(
                                                text = "Lihat katalog armada",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            items(filteredOrders, key = { it.id.ifBlank { it.bookingCode } }) { order ->
                                OrderSummaryCard(
                                    order = order,
                                    onPrimaryAction = {
                                        if (order.orderStatus == RentalOrder.ORDER_DONE) {
                                            onRentAgain(order.carId)
                                        } else {
                                            onOpenOrderAction(order)
                                        }
                                    },
                                    onCompleteOrder = { onCompleteOrder(order) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderSummaryCard(
    order: RentalOrder,
    onPrimaryAction: () -> Unit,
    onCompleteOrder: () -> Unit
) {
    val isDone = order.orderStatus == RentalOrder.ORDER_DONE
    val isActive = order.orderStatus == RentalOrder.ORDER_ACTIVE
    val isRejected = order.adminStatus == RentalOrder.ADMIN_REJECTED

    val statusBadgeLabel = when {
        isDone -> "Selesai"
        isRejected -> "Tidak Di-ACC"
        order.adminStatus == RentalOrder.ADMIN_APPROVED -> "Di-ACC Admin"
        else -> "Menunggu ACC"
    }
    val paymentLabel = when {
        order.paymentMethod == RentalOrder.PAYMENT_CASH -> "Cash • Bayar di Pool"
        order.paymentStatus == RentalOrder.PAY_PAID -> "QRIS • Lunas"
        else -> "QRIS • Menunggu bayar"
    }
    val actionLabel = when {
        isDone -> "Sewa lagi"
        order.paymentMethod == RentalOrder.PAYMENT_QRIS && order.paymentStatus == RentalOrder.PAY_UNPAID -> "Bayar QRIS"
        order.paymentMethod == RentalOrder.PAYMENT_CASH -> "Cek pesanan"
        else -> "Lihat status"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.bookingCode}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = order.bookingCode,
                    style = MonoMediumStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isRejected) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Text(
                        text = statusBadgeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = when {
                            isRejected -> MaterialTheme.colorScheme.onErrorContainer
                            isActive && !isDone -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(FleetCatalog.drawableForKey(order.carImageKey)),
                    contentDescription = order.carName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(80.dp)
                        .height(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = order.carName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${order.dateRangeLabel} • ${order.days} Hari",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = paymentLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (order.paymentStatus == RentalOrder.PAY_PAID) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (order.paymentMethod == RentalOrder.PAYMENT_CASH && !isDone) "Total tagihan" else "Total bayar",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatRupiah(order.totalAmount),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isActive) {
                        OutlinedButton(
                            onClick = onCompleteOrder,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("order_complete_${order.bookingCode}")
                        ) {
                            Text(
                                text = "Selesaikan",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (isActive || (order.paymentMethod == RentalOrder.PAYMENT_QRIS && order.paymentStatus == RentalOrder.PAY_UNPAID)) {
                        Button(
                            onClick = onPrimaryAction,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("order_action_${order.bookingCode}")
                        ) {
                            Text(
                                text = actionLabel,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = onPrimaryAction,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("order_action_${order.bookingCode}")
                        ) {
                            Text(
                                text = actionLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AkunScreen(
    profile: UserProfile?,
    orderCount: Int,
    hasUnreadNotice: Boolean,
    onCityClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onSaveContactProfile: (fullName: String, username: String, phone: String, city: String) -> Unit,
    onOpenVerificationDocs: () -> Unit,
    onOpenOrdersHistory: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSignOutClick: () -> Unit,
    onNavigateTab: (MainNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val fullName = profile?.fullName?.ifBlank { "Budi Santoso" } ?: "Budi Santoso"
    val email = profile?.email?.ifBlank { "budi.santoso@email.com" } ?: "budi.santoso@email.com"
    val phone = profile?.phone?.ifBlank { "+62 812-3456-7890" } ?: "+62 812-3456-7890"
    val city = profile?.city?.ifBlank { "Jakarta Selatan" } ?: "Jakarta Selatan"
    val notificationsEnabled = profile?.notificationsEnabled ?: true
    val kycDone = profile?.ktpUploaded == true && profile.simUploaded

    var showEditProfileDialog by rememberSaveable { mutableStateOf(false) }
    var showHelpDialog by rememberSaveable { mutableStateOf(false) }
    var showTermsDialog by rememberSaveable { mutableStateOf(false) }
    var showSignOutConfirm by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            OtwMainTopBar(
                firstName = profile?.firstName ?: "Budi",
                city = city,
                hasUnreadNotice = hasUnreadNotice,
                onCityClick = onCityClick,
                onNotificationClick = onNotificationClick
            )
        },
        bottomBar = {
            OtwBottomNavBar(
                selectedTab = MainNavTab.ACCOUNT,
                onTabSelected = onNavigateTab
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Akun Saya",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Kelola profil, dokumen jaminan, dan pengaturan sewa Anda.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Profile Identity Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = remember(fullName) { extractInitials(fullName) },
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = fullName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = email,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (kycDone) "Terverifikasi KTP & SIM" else "Belum verifikasi KTP & SIM",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Data & Jaminan Menu
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Data & Jaminan",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            AccountMenuItemRow(
                                icon = Icons.Filled.Badge,
                                title = "Data Diri & Kontak",
                                subtitle = phone,
                                subtitleHighlight = false,
                                onClick = { showEditProfileDialog = true },
                                testTag = "account_edit_profile_row"
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            AccountMenuItemRow(
                                icon = Icons.Filled.CreditCard,
                                title = "Dokumen Jaminan",
                                subtitle = if (kycDone) "KTP & SIM A lengkap" else "Lengkapi foto KTP & SIM A",
                                subtitleHighlight = true,
                                onClick = onOpenVerificationDocs,
                                testTag = "account_kyc_docs_row"
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            AccountMenuItemRow(
                                icon = Icons.Filled.ReceiptLong,
                                title = "Riwayat Pesanan",
                                subtitle = "$orderCount transaksi tercatat",
                                subtitleHighlight = false,
                                onClick = onOpenOrdersHistory,
                                testTag = "account_orders_history_row"
                            )
                        }
                    }
                }

                // Preferensi & Bantuan
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Preferensi & Bantuan",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerLow),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.NotificationsActive,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Notifikasi Pesanan",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Info ACC admin & jadwal",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = notificationsEnabled,
                                    onCheckedChange = onToggleNotifications,
                                    modifier = Modifier.testTag("account_notifications_switch")
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            AccountMenuItemRow(
                                icon = Icons.Filled.SupportAgent,
                                title = "Pusat Bantuan OTW.in",
                                subtitle = "Layanan pelanggan 24 jam",
                                subtitleHighlight = false,
                                onClick = { showHelpDialog = true },
                                testTag = "account_help_row"
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            AccountMenuItemRow(
                                icon = Icons.Filled.Description,
                                title = "Syarat & Ketentuan",
                                subtitle = "Aturan sewa & jaminan",
                                subtitleHighlight = false,
                                onClick = { showTermsDialog = true },
                                testTag = "account_terms_row"
                            )
                        }
                    }
                }

                // Isolated Sign Out Action
                OutlinedButton(
                    onClick = { showSignOutConfirm = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("account_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_sign_out),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            initialFullName = fullName,
            initialUsername = profile?.username?.ifBlank { "budi_otw" } ?: "budi_otw",
            initialPhone = phone,
            initialCity = city,
            onSave = { name, uname, phoneVal, cityVal ->
                showEditProfileDialog = false
                onSaveContactProfile(name, uname, phoneVal, cityVal)
            },
            onDismiss = { showEditProfileDialog = false }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("Pusat Bantuan OTW.in") },
            text = {
                Text(
                    "Tim layanan pelanggan OTW.in siap membantu 24 jam:\n• Darurat Jalan Raya: +62 21-5550-1988\n• Email: halo@otw.in\n• Pool Utama: Jl. Kemang Raya No. 42, Jakarta Selatan."
                )
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) { Text("Tutup") }
            }
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text("Syarat & Ketentuan OTW.in") },
            text = {
                Text(
                    "1. Penyewa wajib memiliki KTP dan SIM A aktif saat serah terima unit.\n2. Gratis pembatalan hingga 24 jam sebelum jadwal sewa dimulai.\n3. Perlindungan asuransi dasar dan layanan darurat 24 jam sudah termasuk di setiap transaksi.\n4. Penggunaan kendaraan hanya berlaku di wilayah Indonesia."
                )
            },
            confirmButton = {
                TextButton(onClick = { showTermsDialog = false }) { Text("Mengerti") }
            }
        )
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Keluar dari akun?") },
            text = { Text("Anda harus masuk kembali dengan akun Google untuk melihat pesanan dan menyewa unit.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOutClick()
                    },
                    modifier = Modifier.testTag("confirm_sign_out_dialog_button")
                ) {
                    Text(
                        text = "Keluar",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun AccountMenuItemRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    subtitleHighlight: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (subtitleHighlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun EditProfileDialog(
    initialFullName: String,
    initialUsername: String,
    initialPhone: String,
    initialCity: String,
    onSave: (fullName: String, username: String, phone: String, city: String) -> Unit,
    onDismiss: () -> Unit
) {
    var fullName by rememberSaveable { mutableStateOf(initialFullName) }
    var username by rememberSaveable { mutableStateOf(initialUsername) }
    var phone by rememberSaveable { mutableStateOf(initialPhone) }
    var city by rememberSaveable { mutableStateOf(initialCity) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Data Diri & Kontak") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Nama lengkap") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Nomor telepon") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("Kota utama") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (fullName.isNotBlank() && username.isNotBlank() && city.isNotBlank()) {
                        onSave(fullName, username, phone, city)
                    }
                }
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
