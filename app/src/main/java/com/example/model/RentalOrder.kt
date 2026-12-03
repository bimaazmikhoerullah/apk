package com.example.model

import androidx.annotation.Keep
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.IgnoreExtraProperties
import com.google.firebase.database.ServerValue

@Keep
@IgnoreExtraProperties
data class RentalOrder(
    val id: String = "",
    val userId: String = "",
    val bookingCode: String = "",
    val carId: String = "",
    val carName: String = "",
    val carCategory: String = "",
    val carYearPlate: String = "",
    val carImageKey: String = "",
    val startDate: String = "",
    val dateRangeLabel: String = "",
    val days: Int = 1,
    val dailyRate: Long = 0L,
    val serviceFee: Long = FleetCatalog.SERVICE_FEE_RUPIAH,
    val totalAmount: Long = 0L,
    val paymentMethod: String = PAYMENT_QRIS,
    val paymentStatus: String = PAY_UNPAID,
    val adminStatus: String = ADMIN_PENDING,
    val orderStatus: String = ORDER_PENDING,
    val notes: String = "",
    val poolLocation: String = "",
    val paidAtLabel: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "id" to id,
        "userId" to userId,
        "bookingCode" to bookingCode.take(32),
        "carId" to carId.take(64),
        "carName" to carName.take(80),
        "carCategory" to carCategory.take(40),
        "carYearPlate" to carYearPlate.take(60),
        "carImageKey" to carImageKey.take(40),
        "startDate" to startDate.take(20),
        "dateRangeLabel" to dateRangeLabel.take(40),
        "days" to days.coerceIn(1, 30),
        "dailyRate" to dailyRate.coerceIn(10_000L, 10_000_000L),
        "serviceFee" to serviceFee.coerceIn(0L, 1_000_000L),
        "totalAmount" to totalAmount.coerceIn(10_000L, 300_000_000L),
        "paymentMethod" to paymentMethod,
        "paymentStatus" to paymentStatus,
        "adminStatus" to adminStatus,
        "orderStatus" to orderStatus,
        "notes" to notes.take(300),
        "poolLocation" to poolLocation.take(100),
        "paidAtLabel" to paidAtLabel.take(60),
        "createdAt" to ServerValue.TIMESTAMP,
        "updatedAt" to ServerValue.TIMESTAMP
    )

    companion object {
        const val PAYMENT_QRIS = "qris"
        const val PAYMENT_CASH = "cash"

        const val PAY_UNPAID = "unpaid"
        const val PAY_PAID = "paid"

        const val ADMIN_PENDING = "pending"
        const val ADMIN_APPROVED = "approved"
        const val ADMIN_REJECTED = "rejected"

        const val ORDER_PENDING = "pending"
        const val ORDER_ACTIVE = "active"
        const val ORDER_DONE = "done"

        fun fromSnapshot(snapshot: DataSnapshot, fallbackUserId: String = ""): RentalOrder? {
            val keyId = snapshot.key?.takeIf { it.isNotBlank() } ?: return null
            return RentalOrder(
                id = snapshot.child("id").getValue(String::class.java)?.ifBlank { keyId } ?: keyId,
                userId = snapshot.child("userId").getValue(String::class.java) ?: fallbackUserId,
                bookingCode = snapshot.child("bookingCode").getValue(String::class.java).orEmpty(),
                carId = snapshot.child("carId").getValue(String::class.java).orEmpty(),
                carName = snapshot.child("carName").getValue(String::class.java).orEmpty(),
                carCategory = snapshot.child("carCategory").getValue(String::class.java).orEmpty(),
                carYearPlate = snapshot.child("carYearPlate").getValue(String::class.java).orEmpty(),
                carImageKey = snapshot.child("carImageKey").getValue(String::class.java).orEmpty(),
                startDate = snapshot.child("startDate").getValue(String::class.java).orEmpty(),
                dateRangeLabel = snapshot.child("dateRangeLabel").getValue(String::class.java).orEmpty(),
                days = (snapshot.child("days").value as? Number)?.toInt() ?: 1,
                dailyRate = (snapshot.child("dailyRate").value as? Number)?.toLong() ?: 0L,
                serviceFee = (snapshot.child("serviceFee").value as? Number)?.toLong()
                    ?: FleetCatalog.SERVICE_FEE_RUPIAH,
                totalAmount = (snapshot.child("totalAmount").value as? Number)?.toLong() ?: 0L,
                paymentMethod = snapshot.child("paymentMethod").getValue(String::class.java)
                    ?: PAYMENT_QRIS,
                paymentStatus = snapshot.child("paymentStatus").getValue(String::class.java)
                    ?: PAY_UNPAID,
                adminStatus = snapshot.child("adminStatus").getValue(String::class.java)
                    ?: ADMIN_PENDING,
                orderStatus = snapshot.child("orderStatus").getValue(String::class.java)
                    ?: ORDER_PENDING,
                notes = snapshot.child("notes").getValue(String::class.java).orEmpty(),
                poolLocation = snapshot.child("poolLocation").getValue(String::class.java).orEmpty(),
                paidAtLabel = snapshot.child("paidAtLabel").getValue(String::class.java).orEmpty(),
                createdAt = (snapshot.child("createdAt").value as? Number)?.toLong() ?: 0L,
                updatedAt = (snapshot.child("updatedAt").value as? Number)?.toLong() ?: 0L
            )
        }
    }
}
