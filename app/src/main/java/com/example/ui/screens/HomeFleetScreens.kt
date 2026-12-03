package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BookingDraft
import com.example.model.CarCategory
import com.example.model.FleetCar
import com.example.model.FleetCatalog
import com.example.model.RentalOrder
import com.example.model.formatShortDateRange
import com.example.ui.components.MainNavTab
import com.example.ui.components.OtwBottomNavBar
import com.example.ui.components.OtwFilterChip
import com.example.ui.components.OtwMainTopBar
import com.example.ui.components.OtwVehicleCard

@Composable
fun DashboardScreen(
    firstName: String,
    city: String,
    hasUnreadNotice: Boolean,
    searchQuery: String,
    selectedCategory: CarCategory,
    bookingDraft: BookingDraft,
    activeOrder: RentalOrder?,
    onSearchChange: (String) -> Unit,
    onCategorySelected: (CarCategory) -> Unit,
    onCityClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onQuickDateClick: () -> Unit,
    onSelectCar: (FleetCar) -> Unit,
    onOpenOrderStatus: (RentalOrder) -> Unit,
    onNavigateTab: (MainNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val dashboardCategories = remember {
        listOf(CarCategory.ALL, CarCategory.CITY, CarCategory.MPV, CarCategory.EV)
    }

    val filteredCars = remember(searchQuery, selectedCategory) {
        val query = searchQuery.trim().lowercase()
        val base = if (selectedCategory == CarCategory.ALL && query.isEmpty()) {
            FleetCatalog.cars.filter { it.featuredOnDashboard }
        } else {
            FleetCatalog.cars
        }
        base.filter { car ->
            val catMatch = selectedCategory == CarCategory.ALL || car.category == selectedCategory
            val queryMatch = query.isEmpty() ||
                car.name.lowercase().contains(query) ||
                car.categoryLabel.lowercase().contains(query) ||
                car.poolLocation.lowercase().contains(query)
            catMatch && queryMatch
        }
    }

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
                selectedTab = MainNavTab.HOME,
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
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item(key = "quick_search") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Mau jalan ke mana hari ini?",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Pilih lokasi jemput dan durasi sewa sesuai kebutuhan.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = onSearchChange,
                                singleLine = true,
                                placeholder = {
                                    Text(
                                        text = "Cari Brio, Xpander, atau Ioniq...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = "Cari mobil",
                                        tint = MaterialTheme.colorScheme.outline
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dashboard_search_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuickSchedulePill(
                                    icon = Icons.Filled.CalendarToday,
                                    label = "Tanggal",
                                    value = formatShortDateRange(
                                        bookingDraft.startDateIso,
                                        bookingDraft.days,
                                        includeYear = false
                                    ),
                                    onClick = onQuickDateClick,
                                    testTag = "dashboard_date_pill",
                                    modifier = Modifier.weight(1f)
                                )
                                QuickSchedulePill(
                                    icon = Icons.Filled.Schedule,
                                    label = "Durasi",
                                    value = "${bookingDraft.days} Hari",
                                    onClick = onQuickDateClick,
                                    testTag = "dashboard_duration_pill",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                if (activeOrder != null) {
                    item(key = "active_order_banner") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenOrderStatus(activeOrder) }
                                .testTag("dashboard_active_order_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DirectionsCar,
                                        contentDescription = "Pesanan aktif",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Pesanan aktif • ${activeOrder.bookingCode}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "${activeOrder.carName} (${activeOrder.dateRangeLabel})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    text = "Lihat",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }

                item(key = "fleet_header_and_chips") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Armada siap jalan",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${filteredCars.size} mobil tersedia",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            dashboardCategories.forEach { category ->
                                OtwFilterChip(
                                    label = category.label,
                                    selected = category == selectedCategory,
                                    onClick = { onCategorySelected(category) },
                                    testTag = "dashboard_filter_${category.key}"
                                )
                            }
                        }
                    }
                }

                if (filteredCars.isEmpty()) {
                    item(key = "empty_search") {
                        EmptyFleetSearchCard(
                            onResetClick = {
                                onSearchChange("")
                                onCategorySelected(CarCategory.ALL)
                            }
                        )
                    }
                } else {
                    items(filteredCars, key = { it.id }) { car ->
                        OtwVehicleCard(
                            car = car,
                            ctaLabel = "Sewa mobil",
                            showAvailableBadge = false,
                            onSelectClick = { onSelectCar(car) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ArmadaScreen(
    firstName: String,
    city: String,
    hasUnreadNotice: Boolean,
    searchQuery: String,
    selectedCategory: CarCategory,
    onSearchChange: (String) -> Unit,
    onCategorySelected: (CarCategory) -> Unit,
    onCityClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onSelectCar: (FleetCar) -> Unit,
    onNavigateTab: (MainNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val filteredCars = remember(searchQuery, selectedCategory) {
        val query = searchQuery.trim().lowercase()
        FleetCatalog.cars.filter { car ->
            val catMatch = selectedCategory == CarCategory.ALL || car.category == selectedCategory
            val queryMatch = query.isEmpty() ||
                car.name.lowercase().contains(query) ||
                car.categoryLabel.lowercase().contains(query) ||
                car.fuelLabel.lowercase().contains(query)
            catMatch && queryMatch
        }
    }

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
                selectedTab = MainNavTab.FLEET,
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
                item(key = "armada_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Katalog Armada",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Pilih unit siap jalan dengan inspeksi harian dan asuransi dasar.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            placeholder = {
                                Text(
                                    text = "Cari Brio, HR-V, Innova, atau Ioniq...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = "Cari model armada",
                                    tint = MaterialTheme.colorScheme.outline
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("armada_search_input")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CarCategory.entries.forEach { category ->
                                OtwFilterChip(
                                    label = category.label,
                                    selected = category == selectedCategory,
                                    onClick = { onCategorySelected(category) },
                                    testTag = "armada_filter_${category.key}"
                                )
                            }
                        }

                        Text(
                            text = "${filteredCars.size} unit tersedia",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (filteredCars.isEmpty()) {
                    item(key = "armada_empty") {
                        EmptyFleetSearchCard(
                            onResetClick = {
                                onSearchChange("")
                                onCategorySelected(CarCategory.ALL)
                            }
                        )
                    }
                } else {
                    items(filteredCars, key = { it.id }) { car ->
                        OtwVehicleCard(
                            car = car,
                            ctaLabel = "Pilih unit",
                            showAvailableBadge = true,
                            onSelectClick = { onSelectCar(car) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSchedulePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EmptyFleetSearchCard(onResetClick: () -> Unit) {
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Unit belum ditemukan",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Coba kata kunci lain atau tampilkan semua kategori armada.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onResetClick)
                    .testTag("reset_fleet_filter_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "Tampilkan semua unit",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}
