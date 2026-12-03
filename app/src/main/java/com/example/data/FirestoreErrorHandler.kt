package com.example.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE
}

fun handleDatabaseError(
    error: Throwable,
    operationType: OperationType,
    path: String?
): Exception {
    val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
    val user = auth?.currentUser

    val providerData = JSONArray()
    user?.providerData?.forEach { profile ->
        providerData.put(
            JSONObject().apply {
                put("providerId", profile.providerId)
                put("displayName", profile.displayName)
                put("email", profile.email)
            }
        )
    }

    val errInfo = JSONObject().apply {
        put("error", error.message ?: "Unknown Realtime Database error")
        put("operationType", operationType.name.lowercase())
        put("path", path ?: JSONObject.NULL)
        put(
            "authInfo",
            JSONObject().apply {
                put("userId", user?.uid)
                put("email", user?.email)
                put("emailVerified", user?.isEmailVerified)
                put("isAnonymous", user?.isAnonymous)
                put("providerInfo", providerData)
            }
        )
    }

    Log.e("RealtimeDatabaseError", errInfo.toString(), error)
    val userMessage = when {
        error is DatabaseException &&
            error.message?.contains("Permission denied", ignoreCase = true) == true ->
            "Akses database ditolak. Periksa aturan Realtime Database atau konfigurasi proyek Firebase."
        error is IllegalArgumentException ->
            error.message ?: "Data yang dimasukkan tidak valid."
        error.message?.contains("network", ignoreCase = true) == true ||
            error.message?.contains("disconnected", ignoreCase = true) == true ->
            "Jaringan tidak stabil. Data akan disinkronkan saat online."
        else -> error.message ?: "Terjadi kesalahan pada Realtime Database."
    }
    return Exception(userMessage, error)
}

fun handleRtdbCancelledError(
    error: DatabaseError,
    operationType: OperationType,
    path: String?
): Exception {
    val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
    val user = auth?.currentUser
    val errInfo = JSONObject().apply {
        put("code", error.code)
        put("error", error.message)
        put("details", error.details)
        put("operationType", operationType.name.lowercase())
        put("path", path ?: JSONObject.NULL)
        put("userId", user?.uid)
    }
    Log.e("RealtimeDatabaseError", errInfo.toString(), error.toException())

    val userMessage = when (error.code) {
        DatabaseError.PERMISSION_DENIED ->
            "Akses Realtime Database ditolak. Periksa Rules atau google-services.json proyek otwin-89dca."
        DatabaseError.DISCONNECTED, DatabaseError.NETWORK_ERROR ->
            "Koneksi ke Realtime Database terputus. Periksa jaringan Anda."
        else -> "Gagal memuat data (${error.message})."
    }
    return DatabaseException(userMessage)
}
