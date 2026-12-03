package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.LocalPreferences
import com.example.data.OtwRepository
import com.example.model.BookingDraft
import com.example.model.CarCategory
import com.example.model.FleetCatalog
import com.example.model.RentalOrder
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.database.DatabaseException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class OtwViewModel(
    private val repository: OtwRepository,
    private val localPreferences: LocalPreferences,
    val currentUserId: String,
    private val authDisplayName: String,
    private val authEmail: String
) : ViewModel() {

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val dbError = generateSequence(error) { it.cause }
                    .filterIsInstance<DatabaseException>()
                    .firstOrNull()
                if (dbError != null) {
                    emit(UiState.Error(dbError.message ?: "Gagal memuat profil"))
                } else if (error is CancellationException) {
                    throw error
                } else {
                    emit(UiState.Error(error.message ?: "Terjadi kesalahan"))
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = UiState.Loading
            )

    val ordersState: StateFlow<UiState<List<RentalOrder>>> =
        repository.observeOrders(currentUserId)
            .map<List<RentalOrder>, UiState<List<RentalOrder>>> { UiState.Success(it) }
            .catch { error ->
                val dbError = generateSequence(error) { it.cause }
                    .filterIsInstance<DatabaseException>()
                    .firstOrNull()
                if (dbError != null) {
                    emit(UiState.Error(dbError.message ?: "Gagal memuat pesanan"))
                } else if (error is CancellationException) {
                    throw error
                } else {
                    emit(UiState.Error(error.message ?: "Terjadi kesalahan"))
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = UiState.Loading
            )

    private val _bookingDraft = MutableStateFlow(BookingDraft())
    val bookingDraft: StateFlow<BookingDraft> = _bookingDraft.asStateFlow()

    private val _dashboardSearch = MutableStateFlow("")
    val dashboardSearch: StateFlow<String> = _dashboardSearch.asStateFlow()

    private val _dashboardCategory = MutableStateFlow(CarCategory.ALL)
    val dashboardCategory: StateFlow<CarCategory> = _dashboardCategory.asStateFlow()

    private val _armadaSearch = MutableStateFlow("")
    val armadaSearch: StateFlow<String> = _armadaSearch.asStateFlow()

    private val _armadaCategory = MutableStateFlow(CarCategory.ALL)
    val armadaCategory: StateFlow<CarCategory> = _armadaCategory.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var initializedProfile = false

    fun ensureProfileInitialized() {
        if (initializedProfile) return
        initializedProfile = true
        viewModelScope.launch {
            val draft = localPreferences.readDraftRegistration()
            val result = repository.ensureUserProfile(
                userId = currentUserId,
                displayName = authDisplayName,
                email = authEmail,
                draftInfo = draft
            )
            if (result.isSuccess) {
                localPreferences.clearDraftRegistration()
            } else {
                _snackbarMessage.value = result.exceptionOrNull()?.message
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun setDashboardSearch(query: String) {
        _dashboardSearch.value = query
    }

    fun setDashboardCategory(category: CarCategory) {
        _dashboardCategory.value = category
    }

    fun setArmadaSearch(query: String) {
        _armadaSearch.value = query
    }

    fun setArmadaCategory(category: CarCategory) {
        _armadaCategory.value = category
    }

    fun selectCarForBooking(carId: String) {
        _bookingDraft.update { it.copy(carId = FleetCatalog.findById(carId).id) }
    }

    fun updateStartDate(startDateIso: String) {
        _bookingDraft.update { it.copy(startDateIso = startDateIso) }
    }

    fun updateDays(days: Int) {
        _bookingDraft.update { it.copy(days = days.coerceIn(1, 30)) }
    }

    fun updateNotes(notes: String) {
        _bookingDraft.update { it.copy(notes = notes.take(300)) }
    }

    fun updatePaymentMethod(method: String) {
        _bookingDraft.update { it.copy(paymentMethod = method) }
    }

    fun toggleFavorite(carId: String) {
        val currentProfile = (userProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = repository.toggleFavoriteCar(
                userId = currentUserId,
                currentFavorites = currentProfile.favoriteCarIds,
                carId = carId
            )
            res.onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun updateCity(city: String) {
        val currentProfile = (userProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = repository.updateContactProfile(
                userId = currentUserId,
                fullName = currentProfile.fullName,
                username = currentProfile.username,
                phone = currentProfile.phone,
                city = city
            )
            res.onSuccess {
                _snackbarMessage.value = "Lokasi diubah ke $city"
            }.onFailure {
                _snackbarMessage.value = it.message
            }
        }
    }

    fun updateContactProfile(fullName: String, username: String, phone: String, city: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateContactProfile(
                userId = currentUserId,
                fullName = fullName,
                username = username,
                phone = phone,
                city = city
            )
            _isBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Data diri & kontak berhasil disimpan."
            }.onFailure {
                _snackbarMessage.value = it.message
            }
        }
    }

    fun updateNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val res = repository.updateNotificationsEnabled(currentUserId, enabled)
            res.onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun attachDocumentPhoto(context: Context, docType: String, uri: Uri) {
        val currentProfile = (userProfileState.value as? UiState.Success)?.data ?: UserProfile(userId = currentUserId)
        val fileName = resolveFileName(context, uri, if (docType == "ktp") "ktp_otw.jpg" else "sim_otw.jpg")
        val nextKtpUploaded = if (docType == "ktp") true else currentProfile.ktpUploaded
        val nextSimUploaded = if (docType == "sim") true else currentProfile.simUploaded
        val nextKtpFile = if (docType == "ktp") fileName else currentProfile.ktpFileName
        val nextSimFile = if (docType == "sim") fileName else currentProfile.simFileName
        val nextStatus = if (nextKtpUploaded && nextSimUploaded) {
            UserProfile.VERIFICATION_APPROVED
        } else {
            UserProfile.VERIFICATION_PENDING
        }

        viewModelScope.launch {
            val res = repository.updateVerificationDocuments(
                userId = currentUserId,
                nik = currentProfile.nik,
                simNumber = currentProfile.simNumber,
                ktpFileName = nextKtpFile,
                simFileName = nextSimFile,
                ktpUploaded = nextKtpUploaded,
                simUploaded = nextSimUploaded,
                verificationStatus = nextStatus
            )
            res.onSuccess {
                _snackbarMessage.value = if (docType == "ktp") {
                    "Foto KTP terunggah: $fileName"
                } else {
                    "Foto SIM A terunggah: $fileName"
                }
            }.onFailure {
                _snackbarMessage.value = it.message
            }
        }
    }

    fun submitKycVerification(
        nik: String,
        simNumber: String,
        onSuccess: () -> Unit
    ) {
        val currentProfile = (userProfileState.value as? UiState.Success)?.data
        val ktpUploaded = currentProfile?.ktpUploaded == true
        val simUploaded = currentProfile?.simUploaded == true

        if (nik.trim().length < 12) {
            _snackbarMessage.value = "Masukkan NIK valid (minimal 12 digit)."
            return
        }
        if (simNumber.trim().length < 10) {
            _snackbarMessage.value = "Masukkan nomor SIM A valid (minimal 10 digit)."
            return
        }
        if (!ktpUploaded || !simUploaded) {
            _snackbarMessage.value = "Unggah foto KTP dan SIM A terlebih dahulu."
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateVerificationDocuments(
                userId = currentUserId,
                nik = nik.trim(),
                simNumber = simNumber.trim(),
                ktpFileName = currentProfile?.ktpFileName.orEmpty().ifBlank { "ktp_otw.jpg" },
                simFileName = currentProfile?.simFileName.orEmpty().ifBlank { "sim_otw.jpg" },
                ktpUploaded = true,
                simUploaded = true,
                verificationStatus = UserProfile.VERIFICATION_APPROVED
            )
            _isBusy.value = false
            res.onSuccess {
                onSuccess()
            }.onFailure {
                _snackbarMessage.value = it.message
            }
        }
    }

    fun createBookingOrder(onOrderCreated: (RentalOrder) -> Unit) {
        val draft = _bookingDraft.value
        val car = draft.car
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createOrder(
                userId = currentUserId,
                car = car,
                startDateIso = draft.startDateIso,
                days = draft.days,
                paymentMethod = draft.paymentMethod,
                notes = draft.notes
            )
            _isBusy.value = false
            res.onSuccess { createdOrder ->
                onOrderCreated(createdOrder)
            }.onFailure {
                _snackbarMessage.value = it.message
            }
        }
    }

    fun confirmQrisPayment(order: RentalOrder, onConfirmed: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.confirmQrisPayment(currentUserId, order)
            _isBusy.value = false
            res.onSuccess {
                onConfirmed()
            }.onFailure {
                _snackbarMessage.value = it.message
            }
        }
    }

    fun simulateAdminStatus(order: RentalOrder, newAdminStatus: String) {
        viewModelScope.launch {
            val res = repository.updateOrderAdminStatus(currentUserId, order, newAdminStatus)
            res.onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun markOrderCompleted(order: RentalOrder) {
        viewModelScope.launch {
            val res = repository.completeOrder(currentUserId, order.id)
            res.onSuccess {
                _snackbarMessage.value = "Pesanan ${order.bookingCode} ditandai selesai."
            }.onFailure {
                _snackbarMessage.value = it.message
            }
        }
    }

    private fun resolveFileName(context: Context, uri: Uri, fallback: String): String {
        val cursor = runCatching {
            context.contentResolver.query(uri, null, null, null, null)
        }.getOrNull()
        cursor?.use {
            val nameIdx = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIdx >= 0 && it.moveToFirst()) {
                val display = it.getString(nameIdx)
                if (!display.isNullOrBlank()) return display.take(120)
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.take(120)?.ifBlank { fallback } ?: fallback
    }

    companion object {
        fun provideFactory(
            context: Context,
            currentUserId: String,
            authDisplayName: String,
            authEmail: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                OtwViewModel(
                    repository = OtwRepository(context.applicationContext),
                    localPreferences = LocalPreferences(context.applicationContext),
                    currentUserId = currentUserId,
                    authDisplayName = authDisplayName,
                    authEmail = authEmail
                )
            }
        }
    }
}
