package com.example.model

import androidx.annotation.Keep
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.IgnoreExtraProperties
import com.google.firebase.database.ServerValue

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val phone: String = "",
    val city: String = "Jakarta Selatan",
    val nik: String = "",
    val simNumber: String = "",
    val ktpFileName: String = "",
    val simFileName: String = "",
    val ktpUploaded: Boolean = false,
    val simUploaded: Boolean = false,
    val verificationStatus: String = VERIFICATION_UNVERIFIED,
    val notificationsEnabled: Boolean = true,
    val favoriteCarIds: List<String> = emptyList(),
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "fullName" to fullName.take(80).ifBlank { "Penyewa OTW.in" },
        "username" to username.take(40).ifBlank { "pengguna_otw" },
        "email" to email.take(120).ifBlank { "user@otw.in" },
        "phone" to phone.take(30),
        "city" to city.take(60).ifBlank { "Jakarta Selatan" },
        "nik" to nik.take(20),
        "simNumber" to simNumber.take(20),
        "ktpFileName" to ktpFileName.take(120),
        "simFileName" to simFileName.take(120),
        "ktpUploaded" to ktpUploaded,
        "simUploaded" to simUploaded,
        "verificationStatus" to verificationStatus,
        "notificationsEnabled" to notificationsEnabled,
        "favoriteCarIds" to favoriteCarIds.take(20),
        "createdAt" to ServerValue.TIMESTAMP,
        "updatedAt" to ServerValue.TIMESTAMP
    )

    val firstName: String
        get() = fullName.trim().substringBefore(" ").ifBlank { "Penyewa" }

    val hasCompleteKyc: Boolean
        get() = ktpUploaded && simUploaded && nik.isNotBlank() && simNumber.isNotBlank()

    companion object {
        const val VERIFICATION_UNVERIFIED = "unverified"
        const val VERIFICATION_PENDING = "pending"
        const val VERIFICATION_APPROVED = "approved"
        const val VERIFICATION_REJECTED = "rejected"

        fun fromSnapshot(snapshot: DataSnapshot, fallbackUserId: String = ""): UserProfile {
            val favs = snapshot.child("favoriteCarIds").children
                .mapNotNull { it.getValue(String::class.java) }
                .distinct()
                .take(20)
            return UserProfile(
                id = snapshot.key.orEmpty(),
                userId = snapshot.child("userId").getValue(String::class.java) ?: fallbackUserId,
                fullName = snapshot.child("fullName").getValue(String::class.java).orEmpty(),
                username = snapshot.child("username").getValue(String::class.java).orEmpty(),
                email = snapshot.child("email").getValue(String::class.java).orEmpty(),
                phone = snapshot.child("phone").getValue(String::class.java).orEmpty(),
                city = snapshot.child("city").getValue(String::class.java).orEmpty().ifBlank { "Jakarta Selatan" },
                nik = snapshot.child("nik").getValue(String::class.java).orEmpty(),
                simNumber = snapshot.child("simNumber").getValue(String::class.java).orEmpty(),
                ktpFileName = snapshot.child("ktpFileName").getValue(String::class.java).orEmpty(),
                simFileName = snapshot.child("simFileName").getValue(String::class.java).orEmpty(),
                ktpUploaded = snapshot.child("ktpUploaded").getValue(Boolean::class.java) ?: false,
                simUploaded = snapshot.child("simUploaded").getValue(Boolean::class.java) ?: false,
                verificationStatus = snapshot.child("verificationStatus").getValue(String::class.java)
                    ?: VERIFICATION_UNVERIFIED,
                notificationsEnabled = snapshot.child("notificationsEnabled").getValue(Boolean::class.java) ?: true,
                favoriteCarIds = favs,
                createdAt = (snapshot.child("createdAt").value as? Number)?.toLong() ?: 0L,
                updatedAt = (snapshot.child("updatedAt").value as? Number)?.toLong() ?: 0L
            )
        }
    }
}
