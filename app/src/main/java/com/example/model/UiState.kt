package com.example.model

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class BookingDraft(
    val carId: String = FleetCatalog.cars.first().id,
    val startDateIso: String = "2026-12-12",
    val days: Int = 2,
    val notes: String = "",
    val paymentMethod: String = RentalOrder.PAYMENT_QRIS
) {
    val car: FleetCar
        get() = FleetCatalog.findById(carId)

    val subtotal: Long
        get() = car.dailyRate * days.coerceIn(1, 30)

    val serviceFee: Long
        get() = FleetCatalog.SERVICE_FEE_RUPIAH

    val totalAmount: Long
        get() = subtotal + serviceFee
}
