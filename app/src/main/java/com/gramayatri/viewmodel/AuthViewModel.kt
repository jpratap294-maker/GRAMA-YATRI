package com.gramayatri.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gramayatri.repository.PreferenceRepository
import com.gramayatri.repository.UserRepository
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val preferenceRepository: PreferenceRepository
) : ViewModel() {

    enum class AuthState { LOADING, LOGGED_OUT, NEEDS_ALIAS, LOGGED_IN }

    data class SessionState(
        val authState: AuthState = AuthState.LOADING,
        val isAdmin: Boolean = false,
        val alias: String? = null
    )

    private val _sessionState = MutableStateFlow(SessionState())
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    @Deprecated("Use sessionState instead")
    val isAdmin: StateFlow<Boolean> = _sessionState.map { it.isAdmin }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    @Deprecated("Use sessionState instead")
    val authState: StateFlow<AuthState> = _sessionState.map { it.authState }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AuthState.LOADING)

    init {
        checkSession()
    }

    private fun checkSession() {
        viewModelScope.launch {
            resolveSession()
        }
    }

    private suspend fun resolveSession() {
        if (isVerifying) return // Don't redirect if we are in the middle of OTP verification
        
        if (userRepository.isUserLoggedIn()) {
            try {
                // Try to get fresh data with a short timeout (3s)
                withTimeout(3000) {
                    val user = userRepository.getUserData()
                    updateSessionState(user)
                }
            } catch (e: Exception) {
                Log.w("AuthViewModel", "Firestore slow/offline, falling back to cache", e)
                // Use cached preferences if Firestore is slow or offline
                val cachedAlias = preferenceRepository.getUserAlias()
                val cachedIsAdmin = preferenceRepository.getIsAdmin()
                
                if (!cachedAlias.isNullOrBlank()) {
                    _sessionState.value = SessionState(
                        authState = AuthState.LOGGED_IN,
                        isAdmin = cachedIsAdmin,
                        alias = cachedAlias
                    )
                } else {
                    // Firebase says logged in, but no alias cached
                    _sessionState.value = SessionState(authState = AuthState.NEEDS_ALIAS)
                }
            }
        } else {
            Log.d("AuthViewModel", "resolveSession: user is null")
            _sessionState.value = SessionState(authState = AuthState.LOGGED_OUT)
        }
    }

    private fun updateSessionState(user: com.gramayatri.data.model.User?) {
        val hasAlias = !user?.alias.isNullOrBlank()
        _sessionState.value = SessionState(
            authState = if (hasAlias) AuthState.LOGGED_IN else AuthState.NEEDS_ALIAS,
            isAdmin = user?.isAdmin ?: false,
            alias = user?.alias ?: ""
        )
    }

    private var pendingPhoneNumber: String? = null
    private var pendingEmail: String? = null
    private var pendingPassword: String? = null
    private var pendingAlias: String? = null
    private var verificationId: String? = null
    private var resendToken: PhoneAuthProvider.ForceResendingToken? = null
    private var isVerifying = false

    private val _otpState = MutableStateFlow<OtpState>(OtpState.Idle)
    val otpState: StateFlow<OtpState> = _otpState.asStateFlow()

    private val _emailOtpState = MutableStateFlow<OtpState>(OtpState.Idle)
    val emailOtpState: StateFlow<OtpState> = _emailOtpState.asStateFlow()

    sealed class OtpState {
        object Idle : OtpState()
        object Loading : OtpState()
        object CodeSent : OtpState()
        data class Error(val message: String) : OtpState()
        object Verified : OtpState()
    }


    fun sendOtp(phoneNumber: String, activity: android.app.Activity) {
        _otpState.value = OtpState.Loading
        pendingPhoneNumber = phoneNumber
        userRepository.sendOtp(
            phoneNumber = phoneNumber,
            activity = activity,
            onCodeSent = { id, token ->
                verificationId = id
                resendToken = token
                _otpState.value = OtpState.CodeSent
            },
            onVerificationCompleted = { credential ->
                signInWithCredential(credential)
            },
            onVerificationFailed = { e ->
                _otpState.value = OtpState.Error(e.message ?: "Verification failed")
            }
        )
    }

    fun resendOtp(activity: android.app.Activity) {
        val phone = pendingPhoneNumber ?: return
        val token = resendToken ?: return
        _otpState.value = OtpState.Loading
        
        val options = PhoneAuthOptions.newBuilder(com.google.firebase.auth.FirebaseAuth.getInstance())
            .setPhoneNumber(phone)
            .setTimeout(60L, java.util.concurrent.TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    signInWithCredential(credential)
                }
                override fun onVerificationFailed(e: com.google.firebase.FirebaseException) {
                    _otpState.value = OtpState.Error(e.message ?: "Resend failed")
                }
                override fun onCodeSent(id: String, t: PhoneAuthProvider.ForceResendingToken) {
                    verificationId = id
                    resendToken = t
                    _otpState.value = OtpState.CodeSent
                }
            })
            .setForceResendingToken(token)
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    fun verifyOtp(otp: String) {
        val id = verificationId ?: return
        _otpState.value = OtpState.Loading
        val credential = PhoneAuthProvider.getCredential(id, otp)
        signInWithCredential(credential)
    }

    fun sendEmailOtp(email: String) {
        _emailOtpState.value = OtpState.Loading
        viewModelScope.launch {
            val result = userRepository.sendEmailOtp(email)
            if (result.isSuccess) {
                _emailOtpState.value = OtpState.CodeSent
            } else {
                _emailOtpState.value = OtpState.Error(result.exceptionOrNull()?.message ?: "Email OTP failed")
            }
        }
    }

    fun verifyEmailOtp(otp: String) {
        _emailOtpState.value = OtpState.Loading
        if (userRepository.verifyEmailOtp(otp)) {
            _emailOtpState.value = OtpState.Verified
            completeHybridVerification("EMAIL")
        } else {
            _emailOtpState.value = OtpState.Error("Invalid or expired OTP")
        }
    }

    private fun signInWithCredential(credential: PhoneAuthCredential) {
        viewModelScope.launch {
            val result = userRepository.signInWithCredential(credential)
            if (result.isSuccess) {
                _otpState.value = OtpState.Verified
                completeHybridVerification("PHONE")
            } else {
                _otpState.value = OtpState.Error(result.exceptionOrNull()?.message ?: "Sign in failed")
            }
        }
    }

    private fun completeHybridVerification(method: String) {
        viewModelScope.launch {
            // Only create user profile if we have enough info
            val alias = pendingAlias ?: ""
            val email = pendingEmail ?: ""
            val phone = pendingPhoneNumber ?: ""
            
            val result = userRepository.createUser(
                phoneNumber = phone.ifBlank { null },
                email = email.ifBlank { null },
                alias = alias,
                verifiedVia = method
            )
            
            if (result.isSuccess) {
                isVerifying = false // Unlock navigation
                // Important: Update session state immediately so UI can react
                val user = result.getOrNull()
                updateSessionState(user)
            } else {
                Log.e("AuthViewModel", "Profile creation failed: ${result.exceptionOrNull()?.message}")
            }
        }
    }

    fun signInWithEmail(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            _sessionState.value = _sessionState.value.copy(authState = AuthState.LOADING)
            val result = userRepository.signInWithEmail(email, password)
            if (result.isSuccess) {
                resolveSession()
                onResult(true, null)
            } else {
                _sessionState.value = _sessionState.value.copy(authState = AuthState.LOGGED_OUT)
                onResult(false, result.exceptionOrNull()?.message)
            }
        }
    }

    fun signUpWithEmail(email: String, password: String, alias: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            _sessionState.value = _sessionState.value.copy(authState = AuthState.LOADING)
            isVerifying = true // Lock navigation during OTP flow
            pendingEmail = email
            pendingPassword = password
            pendingAlias = alias
            
            val result = userRepository.signUpWithEmail(email, password)
            if (result.isSuccess) {
                // Account created, now send OTP for verification
                sendEmailOtp(email)
                onResult(true, null)
            } else {
                _sessionState.value = _sessionState.value.copy(authState = AuthState.LOGGED_OUT)
                onResult(false, result.exceptionOrNull()?.message)
            }
        }
    }

    fun saveAlias(
        alias: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val result = userRepository.saveAlias(alias)
                if (result.isSuccess) {
                    val current = _sessionState.value
                    _sessionState.value = current.copy(
                        authState = AuthState.LOGGED_IN,
                        alias = alias
                    )
                    Log.d("AuthViewModel", "saveAlias success: $alias")
                    onSuccess()
                } else {
                    val errorMsg = result.exceptionOrNull()?.message ?: "Error saving alias"
                    Log.e("AuthViewModel", "saveAlias failed: $errorMsg")
                    onError(errorMsg)
                }
            } catch (e: Exception) {
                Log.e("AuthViewModel", "saveAlias exception", e)
                onError(e.message ?: "Exception occurred")
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            userRepository.logout()
            _sessionState.value = SessionState(authState = AuthState.LOGGED_OUT)
        }
    }

    fun resetPassword(email: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            _sessionState.value = _sessionState.value.copy(authState = AuthState.LOADING)
            val result = userRepository.resetPassword(email)
            _sessionState.value = _sessionState.value.copy(authState = AuthState.LOGGED_OUT)
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.message)
            }
        }
    }

    fun getLastRouteId(): String? = preferenceRepository.getLastRouteId()

    fun clearLastRouteId() = preferenceRepository.clearLastRouteId()
}
