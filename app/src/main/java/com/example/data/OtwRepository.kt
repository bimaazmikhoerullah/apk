package com.example.data

import android.content.Context
import com.example.R
import com.example.model.FleetCar
import com.example.model.FleetCatalog
import com.example.model.RentalOrder
import com.example.model.UserProfile
import com.example.model.formatShortDateRange
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class OtwRepository(
    private val database: FirebaseDatabase
) {
    constructor(context: Context) : this(resolveRealtimeDatabase(context))

    private fun validateRtdbKey(key: String, label: String): String {
        val trimmed = key.trim()
        require(trimmed.isNotEmpty() && !INVALID_RTDB_KEY_REGEX.containsMatchIn(trimmed)) {
            "$label tidak valid."
        }
        return trimmed
    }

    private fun userRef(userId: String): DatabaseReference {
        val safeUserId = validateRtdbKey(userId, "ID pengguna")
        return database.reference.child("users").child(safeUserId)
    }

    private fun ordersRef(userId: String): DatabaseReference {
        val safeUserId = validateRtdbKey(userId, "ID pengguna")
        return database.reference.child("orders").child(safeUserId)
    }

    private fun orderItemRef(userId: String, orderId: String): DatabaseReference {
        val safeOrderId = validateRtdbKey(orderId, "ID pesanan")
        return ordersRef(userId).child(safeOrderId)
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = callbackFlow {
        val path = "users/$userId"
        val ref = runCatching { userRef(userId) }.getOrElse { err ->
            close(handleDatabaseError(err, OperationType.GET, path))
            return@callbackFlow
        }

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) {
                    trySend(null)
                } else {
                    trySend(UserProfile.fromSnapshot(snapshot, userId))
                }
            }

            override fun onCancelled(error: DatabaseError) {
                close(handleRtdbCancelledError(error, OperationType.GET, path))
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeOrders(userId: String): Flow<List<RentalOrder>> = callbackFlow {
        val path = "orders/$userId"
        val ref = runCatching { ordersRef(userId).orderByChild("createdAt") }.getOrElse { err ->
            close(handleDatabaseError(err, OperationType.LIST, path))
            return@callbackFlow
        }

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val orders = snapshot.children
                    .mapNotNull { child -> RentalOrder.fromSnapshot(child, userId) }
                    .sortedByDescending { it.createdAt }
                trySend(orders)
            }

            override fun onCancelled(error: DatabaseError) {
                close(handleRtdbCancelledError(error, OperationType.LIST, path))
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String,
        draftInfo: DraftRegistrationInfo
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val ref = userRef(userId)
            val snapshot = ref.get().await()
            if (!snapshot.exists()) {
                val resolvedName = draftInfo.fullName.ifBlank { displayName }
                    .ifBlank { email.substringBefore("@") }
                    .ifBlank { "Budi Santoso" }
                    .take(80)
                val resolvedUsername = draftInfo.username.ifBlank {
                    resolvedName.lowercase(Locale.ROOT)
                        .replace(Regex("[^a-z0-9_]"), "_")
                        .trim('_')
                        .ifBlank { "pengguna_otw" }
                }.take(40)
                val resolvedEmail = email.ifBlank { draftInfo.email }
                    .ifBlank { "user@otw.in" }
                    .take(120)

                val profile = UserProfile(
                    id = userId,
                    userId = userId,
                    fullName = resolvedName,
                    username = resolvedUsername,
                    email = resolvedEmail,
                    phone = "+62 812-3456-7890",
                    city = "Jakarta Selatan",
                    verificationStatus = UserProfile.VERIFICATION_UNVERIFIED,
                    notificationsEnabled = true,
                    favoriteCarIds = emptyList()
                )
                ref.setValue(profile.toCreateMap()).await()
            } else if (draftInfo.fullName.isNotBlank() || draftInfo.username.isNotBlank()) {
                val existing = UserProfile.fromSnapshot(snapshot, userId)
                val updates = mapOf<String, Any>(
                    "fullName" to draftInfo.fullName.ifBlank { existing.fullName }
                        .ifBlank { "Penyewa OTW.in" }.take(80),
                    "username" to draftInfo.username.ifBlank { existing.username }
                        .ifBlank { "pengguna_otw" }.take(40),
                    "phone" to existing.phone.take(30),
                    "city" to existing.city.ifBlank { "Jakarta Selatan" }.take(60),
                    "updatedAt" to ServerValue.TIMESTAMP
                )
                ref.updateChildren(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleDatabaseError(e, OperationType.WRITE, path))
        }
    }

    suspend fun updateContactProfile(
        userId: String,
        fullName: String,
        username: String,
        phone: String,
        city: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val cleanName = fullName.trim().take(80)
            val cleanUsername = username.trim().take(40)
            val cleanCity = city.trim().take(60)
            require(cleanName.isNotEmpty()) { "Nama lengkap tidak boleh kosong." }
            require(cleanUsername.isNotEmpty()) { "Username tidak boleh kosong." }
            require(cleanCity.isNotEmpty()) { "Kota tidak boleh kosong." }

            userRef(userId).updateChildren(
                mapOf<String, Any>(
                    "fullName" to cleanName,
                    "username" to cleanUsername,
                    "phone" to phone.trim().take(30),
                    "city" to cleanCity,
                    "updatedAt" to ServerValue.TIMESTAMP
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleDatabaseError(e, OperationType.UPDATE, path))
        }
    }

    suspend fun updateVerificationDocuments(
        userId: String,
        nik: String,
        simNumber: String,
        ktpFileName: String,
        simFileName: String,
        ktpUploaded: Boolean,
        simUploaded: Boolean,
        verificationStatus: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val allowedStatus = if (verificationStatus in listOf(
                    UserProfile.VERIFICATION_UNVERIFIED,
                    UserProfile.VERIFICATION_PENDING,
                    UserProfile.VERIFICATION_APPROVED,
                    UserProfile.VERIFICATION_REJECTED
                )
            ) verificationStatus else UserProfile.VERIFICATION_PENDING

            userRef(userId).updateChildren(
                mapOf<String, Any>(
                    "nik" to nik.trim().take(20),
                    "simNumber" to simNumber.trim().take(20),
                    "ktpFileName" to ktpFileName.trim().take(120),
                    "simFileName" to simFileName.trim().take(120),
                    "ktpUploaded" to ktpUploaded,
                    "simUploaded" to simUploaded,
                    "verificationStatus" to allowedStatus,
                    "updatedAt" to ServerValue.TIMESTAMP
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleDatabaseError(e, OperationType.UPDATE, path))
        }
    }

    suspend fun updateNotificationsEnabled(userId: String, enabled: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            userRef(userId).updateChildren(
                mapOf<String, Any>(
                    "notificationsEnabled" to enabled,
                    "updatedAt" to ServerValue.TIMESTAMP
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleDatabaseError(e, OperationType.UPDATE, path))
        }
    }

    suspend fun toggleFavoriteCar(
        userId: String,
        currentFavorites: List<String>,
        carId: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val next = if (carId in currentFavorites) {
                currentFavorites.filterNot { it == carId }
            } else {
                (currentFavorites + carId).distinct().take(20)
            }
            userRef(userId).updateChildren(
                mapOf<String, Any>(
                    "favoriteCarIds" to next,
                    "updatedAt" to ServerValue.TIMESTAMP
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleDatabaseError(e, OperationType.UPDATE, path))
        }
    }

    suspend fun createOrder(
        userId: String,
        car: FleetCar,
        startDateIso: String,
        days: Int,
        paymentMethod: String,
        notes: String
    ): Result<RentalOrder> {
        return try {
            val newOrderRef = ordersRef(userId).push()
            val generatedId = newOrderRef.key ?: "ord_${System.currentTimeMillis()}"
            val path = "orders/$userId/$generatedId"
            val validDays = days.coerceIn(1, 30)
            val serviceFee = FleetCatalog.SERVICE_FEE_RUPIAH
            val totalAmount = (car.dailyRate * validDays) + serviceFee
            val suffix = (100..999).random()
            val bookingCode = "OTW-2026-$suffix"
            val dateRangeLabel = formatShortDateRange(startDateIso, validDays, includeYear = true)

            val isCash = paymentMethod == RentalOrder.PAYMENT_CASH
            val order = RentalOrder(
                id = generatedId,
                userId = userId,
                bookingCode = bookingCode,
                carId = car.id,
                carName = car.name,
                carCategory = car.categoryLabel,
                carYearPlate = car.yearPlate,
                carImageKey = car.imageKey,
                startDate = startDateIso,
                dateRangeLabel = dateRangeLabel,
                days = validDays,
                dailyRate = car.dailyRate,
                serviceFee = serviceFee,
                totalAmount = totalAmount,
                paymentMethod = if (isCash) RentalOrder.PAYMENT_CASH else RentalOrder.PAYMENT_QRIS,
                paymentStatus = RentalOrder.PAY_UNPAID,
                adminStatus = if (isCash) RentalOrder.ADMIN_APPROVED else RentalOrder.ADMIN_PENDING,
                orderStatus = RentalOrder.ORDER_PENDING,
                notes = notes.trim().take(300),
                poolLocation = car.poolLocation,
                paidAtLabel = ""
            )
            newOrderRef.setValue(order.toCreateMap())
                .addOnFailureListener { err ->
                    handleDatabaseError(err, OperationType.CREATE, path)
                }
                .await()
            Result.success(order)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleDatabaseError(e, OperationType.CREATE, "orders/$userId"))
        }
    }

    suspend fun confirmQrisPayment(userId: String, order: RentalOrder): Result<Unit> {
        val path = "orders/$userId/${order.id}"
        return try {
            if (order.orderStatus == RentalOrder.ORDER_DONE) {
                return Result.success(Unit)
            }
            val now = LocalDateTime.now()
            val formattedTime = now.format(
                DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm 'WIB'", Locale("in", "ID"))
            )
            val nextAdminStatus = if (order.adminStatus == RentalOrder.ADMIN_PENDING) {
                RentalOrder.ADMIN_APPROVED
            } else {
                order.adminStatus
            }
            val nextOrderStatus = if (nextAdminStatus == RentalOrder.ADMIN_REJECTED) {
                RentalOrder.ORDER_PENDING
            } else {
                RentalOrder.ORDER_ACTIVE
            }

            orderItemRef(userId, order.id).updateChildren(
                mapOf<String, Any>(
                    "paymentStatus" to RentalOrder.PAY_PAID,
                    "paidAtLabel" to formattedTime.take(60),
                    "adminStatus" to nextAdminStatus,
                    "orderStatus" to nextOrderStatus,
                    "updatedAt" to ServerValue.TIMESTAMP
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleDatabaseError(e, OperationType.UPDATE, path))
        }
    }

    suspend fun updateOrderAdminStatus(
        userId: String,
        order: RentalOrder,
        newAdminStatus: String
    ): Result<Unit> {
        val path = "orders/$userId/${order.id}"
        return try {
            if (order.orderStatus == RentalOrder.ORDER_DONE) {
                return Result.success(Unit)
            }
            val validAdmin = if (newAdminStatus in listOf(
                    RentalOrder.ADMIN_PENDING,
                    RentalOrder.ADMIN_APPROVED,
                    RentalOrder.ADMIN_REJECTED
                )
            ) newAdminStatus else RentalOrder.ADMIN_PENDING

            val nextOrderStatus = when {
                validAdmin == RentalOrder.ADMIN_APPROVED &&
                    (order.paymentStatus == RentalOrder.PAY_PAID || order.paymentMethod == RentalOrder.PAYMENT_CASH) ->
                    RentalOrder.ORDER_ACTIVE
                else -> RentalOrder.ORDER_PENDING
            }

            orderItemRef(userId, order.id).updateChildren(
                mapOf<String, Any>(
                    "adminStatus" to validAdmin,
                    "orderStatus" to nextOrderStatus,
                    "updatedAt" to ServerValue.TIMESTAMP
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleDatabaseError(e, OperationType.UPDATE, path))
        }
    }

    suspend fun completeOrder(userId: String, orderId: String): Result<Unit> {
        val path = "orders/$userId/$orderId"
        return try {
            orderItemRef(userId, orderId).updateChildren(
                mapOf<String, Any>(
                    "orderStatus" to RentalOrder.ORDER_DONE,
                    "updatedAt" to ServerValue.TIMESTAMP
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleDatabaseError(e, OperationType.UPDATE, path))
        }
    }

    companion object {
        private const val RTDB_PROJECT_ID = "otwin-89dca"
        private const val RTDB_APP_NAME = "otwin_rtdb_app"
        private val INVALID_RTDB_KEY_REGEX = Regex("[.#$\\[\\]/]")

        private fun resolveRealtimeDatabase(context: Context): FirebaseDatabase {
            val url = context.getString(R.string.rtdb_database_url).trim()
            val defaultApp = FirebaseApp.getInstance()
            val appForRtdb = if (defaultApp.options.projectId == RTDB_PROJECT_ID) {
                defaultApp
            } else {
                FirebaseApp.getApps(context).firstOrNull { it.name == RTDB_APP_NAME }
                    ?: FirebaseApp.initializeApp(
                        context,
                        FirebaseOptions.Builder()
                            .setApplicationId(defaultApp.options.applicationId)
                            .setApiKey(defaultApp.options.apiKey)
                            .setProjectId(RTDB_PROJECT_ID)
                            .setDatabaseUrl(url)
                            .build(),
                        RTDB_APP_NAME
                    )
            }
            return FirebaseDatabase.getInstance(appForRtdb, url).apply {
                runCatching { setPersistenceEnabled(true) }
            }
        }
    }
}
