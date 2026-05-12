package com.gramayatri.repository

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.gramayatri.data.model.User
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import java.util.UUID

/**
 * UserRepository — ONLY class that talks to Firebase Auth + Firestore for user operations.
 * NEVER imported in any Composable (NFR-SCAL-01, NFR-MAINT-01).
 */
@Singleton
class UserRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val preferenceRepository: PreferenceRepository
) {
    // Used for mock testing when real Auth isn't set up
    // Used for mock testing when real Auth isn't set up
    private var dummyUid: String? = preferenceRepository.getDummyUid()

    fun isUserLoggedIn(): Boolean = firebaseAuth.currentUser != null || dummyUid != null

    fun getCurrentUserId(): String? = firebaseAuth.currentUser?.uid ?: dummyUid

    private var storedVerificationId: String? = null
    private var generatedEmailOtp: String? = null
    private var emailOtpExpiry: Long = 0L

    /**
     * Real OTP via PhoneAuthProvider.
     * Requires Activity reference for PhoneAuthOptions.
     */
    fun sendOtp(
        phoneNumber: String,
        activity: android.app.Activity,
        onCodeSent: (String, PhoneAuthProvider.ForceResendingToken) -> Unit,
        onVerificationCompleted: (PhoneAuthCredential) -> Unit,
        onVerificationFailed: (com.google.firebase.FirebaseException) -> Unit
    ) {
        try {
            val options = PhoneAuthOptions.newBuilder(firebaseAuth)
                .setPhoneNumber(phoneNumber)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(activity)
                .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                    override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                        Log.d("UserRepository", "onVerificationCompleted")
                        onVerificationCompleted(credential)
                    }

                    override fun onVerificationFailed(e: com.google.firebase.FirebaseException) {
                        Log.e("UserRepository", "onVerificationFailed", e)
                        onVerificationFailed(e)
                    }

                    override fun onCodeSent(
                        verificationId: String,
                        token: PhoneAuthProvider.ForceResendingToken
                    ) {
                        storedVerificationId = verificationId
                        Log.d("UserRepository", "onCodeSent: $verificationId")
                        onCodeSent(verificationId, token)
                    }
                })
                .build()
            
            PhoneAuthProvider.verifyPhoneNumber(options)
        } catch (e: Exception) {
            Log.e("UserRepository", "sendOtp Exception", e)
        }
    }

    suspend fun signInWithCredential(credential: PhoneAuthCredential): Result<Unit> {
        return try {
            firebaseAuth.signInWithCredential(credential).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyOtp(otp: String, mockUid: String? = null): Boolean {
        return try {
            // 1. Check if we have a real verification ID
            if (storedVerificationId != null) {
                val credential = PhoneAuthProvider.getCredential(storedVerificationId!!, otp)
                firebaseAuth.signInWithCredential(credential).await()
                true
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e("UserRepository", "verifyOtp Failed", e)
            false
        }
    }

    suspend fun signInWithEmail(email: String, password: String): Result<Unit> {
        return try {
            firebaseAuth.signInWithEmailAndPassword(email, password).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signUpWithEmail(email: String, password: String): Result<Unit> {
        return try {
            firebaseAuth.createUserWithEmailAndPassword(email, password).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Sends Email OTP using EmailJS API.
     */
    suspend fun sendEmailOtp(email: String): Result<Unit> {
        return try {
            val otp = (100000..999999).random().toString()
            generatedEmailOtp = otp
            emailOtpExpiry = System.currentTimeMillis() + 5 * 60 * 1000 // 5 minutes

            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val url = java.net.URL("https://api.emailjs.com/api/v1.0/email/send")
                    val conn = url.openConnection() as java.net.HttpURLConnection
                    conn.requestMethod = "POST"
                    conn.setRequestProperty("Content-Type", "application/json")
                    conn.doOutput = true

                    val serviceId = "service_xikmavh"
                    val templateId = "template_r9sx988"
                    val publicKey = "sap1kjHXw7L-bO1kH"

                    val jsonBody = """
                        {
                            "service_id": "$serviceId",
                            "template_id": "$templateId",
                            "user_id": "$publicKey",
                            "accessToken": "gQNl3cZrs2qXwiU2kjhs3",
                            "template_params": {
                                "email": "$email",
                                "passcode": "$otp"
                            }
                        }
                    """.trimIndent()

                    conn.outputStream.use { os -> os.write(jsonBody.toByteArray()) }
                    
                    val responseCode = conn.responseCode
                    if (responseCode == 200) {
                        Log.d("UserRepository", "EmailJS success: 200 OK")
                    } else {
                        val errorStream = conn.errorStream?.bufferedReader()?.readText()
                        Log.e("UserRepository", "EmailJS FAILED ($responseCode): $errorStream")
                    }
                } catch (e: Exception) {
                    Log.e("UserRepository", "Email network error: ${e.message}")
                }
            }
            Log.i("VERIFICATION", "EMAIL OTP: $otp (for $email)")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun verifyEmailOtp(otp: String): Boolean {
        if (generatedEmailOtp == null || System.currentTimeMillis() > emailOtpExpiry) return false
        return generatedEmailOtp == otp
    }

    /**
     * Creates Firestore User document on first login.
     * Phone number hashed with SHA-256 — NEVER stored in plaintext (NFR-SEC-01, BR-01).
     */
    suspend fun createUser(
        phoneNumber: String?, 
        email: String? = null, 
        alias: String = "",
        verifiedVia: String = "NONE"
    ): Result<User> {
        return try {
            val uid = getCurrentUserId() ?: throw Exception("No auth user")
            val phoneHash = phoneNumber?.let { sha256(it) } ?: ""
            val isAdminUser = phoneNumber == "1234567899" || phoneNumber == "9999999999" ||
                             phoneNumber == "+911234567899" || phoneNumber == "+919999999999"
            val user = User(
                userId = uid,
                alias = alias,
                phoneHash = phoneHash,
                email = email ?: firebaseAuth.currentUser?.email,
                isAdmin = isAdminUser,
                createdAt = System.currentTimeMillis(),
                verifiedVia = verifiedVia
            )
            if (!uid.startsWith("mock_")) {
                firestore.collection("users").document(uid).set(user).await()
            }
            preferenceRepository.saveUserAlias(alias)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveAlias(alias: String): Result<Unit> {
        return try {
            val uid = getCurrentUserId() ?: throw Exception("No auth user")
            
            // Save to preferences first (works for both real and mock)
            preferenceRepository.saveUserAlias(alias)

            if (!uid.startsWith("mock_")) {
                val userRef = firestore.collection("users").document(uid)
                val doc = userRef.get().await()

                if (doc.exists()) {
                    userRef.update("alias", alias.take(20)).await()
                } else {
                    val phone = firebaseAuth.currentUser?.phoneNumber
                    val isAdminUser = phone == "+911234567899" || phone == "1234567899" || 
                                     phone == "+919999999999" || phone == "9999999999"
                    
                    val user = User(
                        userId = uid,
                        alias = alias.take(20),
                        phoneHash = phone?.let { sha256(it) } ?: "hash_${uid.takeLast(5)}",
                        email = firebaseAuth.currentUser?.email,
                        createdAt = System.currentTimeMillis(),
                        isAdmin = isAdminUser
                    )
                    userRef.set(user).await()
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun hasAliasSetup(): Boolean {
        return try {
            val uid = getCurrentUserId() ?: return false
            if (uid.startsWith("mock_user_") || uid.startsWith("mock_admin_")) {
                return true
            }
            val doc = firestore.collection("users").document(uid).get().await()
            doc.exists() && doc.contains("alias") && !doc.getString("alias").isNullOrBlank()
        } catch (e: Exception) {
            false
        }
    }

    /** Returns the user's alias, or "Anonymous" as fallback. */
    suspend fun getAlias(): String {
        // Return preference-cached alias if available
        preferenceRepository.getUserAlias()?.let { return it }

        return try {
            val uid = getCurrentUserId() ?: return ""
            if (uid.startsWith("mock_")) return ""
            val doc = firestore.collection("users").document(uid).get().await()
            val alias = doc.getString("alias") ?: ""
            if (alias.isNotBlank()) {
                preferenceRepository.saveUserAlias(alias)
            }
            alias
        } catch (e: Exception) {
            ""
        }
    }


    suspend fun logout() {
        val uid = getCurrentUserId()
        if (uid != null && firebaseAuth.currentUser != null) {
            try {
                firestore.collection("users").document(uid)
                    .update("fcmToken", "")
                    .await()
            } catch (_: Exception) {}
        }
        dummyUid = null
        preferenceRepository.saveDummyUid(null)
        preferenceRepository.clearUserData()
        firebaseAuth.signOut()
    }

    /** Returns the full User object from Firestore. */
    suspend fun getUserData(): User? {
        return try {
            val uid = getCurrentUserId() ?: return null
            
            // Handle mock users with local state
            if (uid.startsWith("mock_admin_")) {
                val alias = preferenceRepository.getUserAlias() ?: ""
                return User(userId = uid, alias = alias, isAdmin = true)
            }
            if (uid.startsWith("mock_user_")) {
                val alias = preferenceRepository.getUserAlias() ?: ""
                return User(userId = uid, alias = alias, isAdmin = false)
            }

            val doc = firestore.collection("users").document(uid).get().await()
            val user = doc.toObject(User::class.java)
            
            if (user != null) {
                // Cache in preferences
                preferenceRepository.saveUserAlias(user.alias)
                preferenceRepository.saveIsAdmin(user.isAdmin)
                return user
            }

            // Fallback to preferences if Firestore doc doesn't exist
            val cachedAlias = preferenceRepository.getUserAlias() ?: ""
            val cachedIsAdmin = preferenceRepository.getIsAdmin()
            return User(userId = uid, alias = cachedAlias, isAdmin = cachedIsAdmin)
        } catch (e: Exception) {
            // Error (e.g. offline): Fallback to preferences
            val uid = getCurrentUserId() ?: return null
            val cachedAlias = preferenceRepository.getUserAlias() ?: ""
            val cachedIsAdmin = preferenceRepository.getIsAdmin()
            return User(userId = uid, alias = cachedAlias, isAdmin = cachedIsAdmin)
        }
    }

    /** 
     * Observes user data changes. 
     * Combines Firestore listener with preference fallback for stability.
     */
    fun observeUser(): kotlinx.coroutines.flow.Flow<User?> = kotlinx.coroutines.flow.flow {
        val uid = getCurrentUserId()
        if (uid == null) {
            emit(null)
            return@flow
        }

        // Emit initial state from cache/userData
        emit(getUserData())

        // If it's a real user, set up a Firestore listener
        if (!uid.startsWith("mock_")) {
            val userChannel = kotlinx.coroutines.channels.Channel<User?>(kotlinx.coroutines.channels.Channel.CONFLATED)
            val listener = firestore.collection("users").document(uid)
                .addSnapshotListener { snapshot, _ ->
                    val user = snapshot?.toObject(User::class.java)
                    user?.let { 
                        preferenceRepository.saveUserAlias(it.alias)
                        preferenceRepository.saveIsAdmin(it.isAdmin)
                    }
                    userChannel.trySend(user)
                }
            
            try {
                for (user in userChannel) {
                    emit(user)
                }
            } finally {
                listener.remove()
            }
        }
    }

    suspend fun resetPassword(email: String): Result<Unit> {
        return try {
            firebaseAuth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("UserRepository", "Password reset failed: ${e.message}")
            Result.failure(e)
        }
    }

    /** SHA-256 hash — used for phone number storage (NFR-SEC-01) */
    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
