package com.example.model

import androidx.annotation.DrawableRes
import com.example.R
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class CarCategory(val key: String, val label: String) {
    ALL("all", "Semua"),
    CITY("city", "City Car"),
    MPV("mpv", "MPV"),
    SUV("suv", "SUV"),
    EV("ev", "Listrik")
}

data class FleetCar(
    val id: String,
    val name: String,
    val category: CarCategory,
    val categoryLabel: String,
    val yearPlate: String,
    val rating: String,
    val seatsLabel: String,
    val transmissionLabel: String,
    val fuelLabel: String,
    val isElectric: Boolean,
    val dailyRate: Long,
    val imageKey: String,
    @DrawableRes val imageRes: Int,
    val imageDescription: String,
    val poolLocation: String,
    val featuredOnDashboard: Boolean
)

object FleetCatalog {
    const val SERVICE_FEE_RUPIAH: Long = 10_000L

    val cars: List<FleetCar> = listOf(
        FleetCar(
            id = "brio_rs",
            name = "Honda Brio RS",
            category = CarCategory.CITY,
            categoryLabel = "City Car",
            yearPlate = "2024 • B 1824 KJA",
            rating = "4.9",
            seatsLabel = "5 Kursi",
            transmissionLabel = "Matic",
            fuelLabel = "Bensin",
            isElectric = false,
            dailyRate = 320_000L,
            imageKey = "brio_rs",
            imageRes = R.drawable.img_car_brio,
            imageDescription = "Honda Brio RS warna putih",
            poolLocation = "Pool Kemang, Jakarta Selatan",
            featuredOnDashboard = true
        ),
        FleetCar(
            id = "hrv_se",
            name = "Honda HR-V SE",
            category = CarCategory.SUV,
            categoryLabel = "SUV",
            yearPlate = "2024 • B 2049 HRV",
            rating = "4.9",
            seatsLabel = "5 Kursi",
            transmissionLabel = "Matic",
            fuelLabel = "Bensin",
            isElectric = false,
            dailyRate = 580_000L,
            imageKey = "hrv_se",
            imageRes = R.drawable.img_car_hrv,
            imageDescription = "Honda HR-V SE warna putih",
            poolLocation = "Pool Senopati, Jakarta Selatan",
            featuredOnDashboard = false
        ),
        FleetCar(
            id = "xpander_ult",
            name = "Mitsubishi Xpander",
            category = CarCategory.MPV,
            categoryLabel = "MPV Keluarga",
            yearPlate = "2024 • B 1582 XPD",
            rating = "4.8",
            seatsLabel = "7 Kursi",
            transmissionLabel = "Matic",
            fuelLabel = "Bensin",
            isElectric = false,
            dailyRate = 450_000L,
            imageKey = "xpander_ult",
            imageRes = R.drawable.img_car_xpander,
            imageDescription = "Mitsubishi Xpander warna putih",
            poolLocation = "Pool Kemang, Jakarta Selatan",
            featuredOnDashboard = true
        ),
        FleetCar(
            id = "innova_zenix",
            name = "Toyota Innova Zenix",
            category = CarCategory.MPV,
            categoryLabel = "MPV Hybrid",
            yearPlate = "2025 • B 1972 ZNX",
            rating = "4.9",
            seatsLabel = "7 Kursi",
            transmissionLabel = "Matic",
            fuelLabel = "Hybrid",
            isElectric = false,
            dailyRate = 720_000L,
            imageKey = "innova_zenix",
            imageRes = R.drawable.img_car_xpander,
            imageDescription = "Toyota Innova Zenix warna putih",
            poolLocation = "Pool Pondok Indah, Jakarta Selatan",
            featuredOnDashboard = false
        ),
        FleetCar(
            id = "ioniq_5",
            name = "Hyundai Ioniq 5",
            category = CarCategory.EV,
            categoryLabel = "Mobil Listrik",
            yearPlate = "2025 • B 1055 EVJ",
            rating = "5.0",
            seatsLabel = "5 Kursi",
            transmissionLabel = "Matic",
            fuelLabel = "Listrik",
            isElectric = true,
            dailyRate = 950_000L,
            imageKey = "ioniq_5",
            imageRes = R.drawable.img_car_ioniq,
            imageDescription = "Hyundai Ioniq 5 warna putih",
            poolLocation = "Pool SCBD, Jakarta Selatan",
            featuredOnDashboard = true
        )
    )

    val availableCities: List<String> = listOf(
        "Jakarta Selatan",
        "Jakarta Pusat",
        "Bandung",
        "Surabaya",
        "Yogyakarta",
        "Bali"
    )

    fun findById(carId: String?): FleetCar {
        return cars.firstOrNull { it.id == carId } ?: cars.first()
    }

    @DrawableRes
    fun drawableForKey(imageKey: String): Int {
        return cars.firstOrNull { it.imageKey == imageKey }?.imageRes ?: R.drawable.img_car_brio
    }
}

fun formatRupiah(amount: Long): String {
    val formatter = NumberFormat.getIntegerInstance(Locale("in", "ID"))
    return "Rp ${formatter.format(amount)}"
}

private val idMonthsShort = listOf(
    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
    "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
)

fun formatShortDateRange(startDateIso: String, days: Int, includeYear: Boolean = true): String {
    val start = runCatching { LocalDate.parse(startDateIso, DateTimeFormatter.ISO_LOCAL_DATE) }
        .getOrElse { LocalDate.of(2026, 12, 12) }
    val clampedDays = days.coerceIn(1, 30)
    val end = start.plusDays(clampedDays.toLong())
    val startMonth = idMonthsShort[start.monthValue - 1]
    val endMonth = idMonthsShort[end.monthValue - 1]
    val yearSuffix = if (includeYear) " ${end.year}" else ""
    return if (start.monthValue == end.monthValue && start.year == end.year) {
        "${start.dayOfMonth}–${end.dayOfMonth} $endMonth$yearSuffix"
    } else {
        "${start.dayOfMonth} $startMonth–${end.dayOfMonth} $endMonth$yearSuffix"
    }
}

fun extractInitials(fullName: String): String {
    val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "OT"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts[0].first()}${parts[1].first()}".uppercase()
    }
}
