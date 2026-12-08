package com.example.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AccessUiState {
    data object Loading : AccessUiState
    data class NeedsPayment(val profile: UserAccessProfile) : AccessUiState
    data class PaidAccess(val profile: UserAccessProfile) : AccessUiState
    data class Error(val message: String) : AccessUiState
}

class AccessViewModel(
    private val uid: String,
    private val repository: UserAccessRepository,
    private val verifiedPhoneNumber: String? = null
) : ViewModel() {

    private val _isSubmittingPayment = MutableStateFlow(false)
    val isSubmittingPayment: StateFlow<Boolean> = _isSubmittingPayment.asStateFlow()

    private val _paymentMessage = MutableStateFlow<String?>(null)
    val paymentMessage: StateFlow<String?> = _paymentMessage.asStateFlow()

    private val _initError = MutableStateFlow<String?>(null)
    val initError: StateFlow<String?> = _initError.asStateFlow()

    val uiState: StateFlow<AccessUiState> = repository.observeUserProfile(uid)
        .map { profile ->
            when {
                profile == null -> AccessUiState.Loading
                profile.hasPaidAccess() -> AccessUiState.PaidAccess(profile)
                else -> AccessUiState.NeedsPayment(profile)
            }
        }
        .catch { e ->
            if (e is CancellationException) throw e
            val message = when (val ffe = e as? FirebaseFirestoreException) {
                null -> e.localizedMessage ?: "Unable to load account status."
                else -> when (ffe.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                        "Access permission error. Please sign out and sign in again."
                    FirebaseFirestoreException.Code.UNAVAILABLE ->
                        "Network unavailable. Please check your internet connection and retry."
                    else -> ffe.localizedMessage ?: "Unable to verify payment status."
                }
            }
            emit(AccessUiState.Error(message))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AccessUiState.Loading
        )

    init {
        ensureProfileInitialized()
    }

    fun ensureProfileInitialized() {
        val currentUser = Firebase.auth.currentUser ?: return
        viewModelScope.launch {
            _initError.value = null
            val result = repository.ensureUserProfile(currentUser, verifiedPhoneNumber)
            if (result.isFailure) {
                _initError.value = result.exceptionOrNull()?.localizedMessage
                    ?: "Could not initialize your account profile. Please retry."
            }
        }
    }

    fun recordPayment(
        payeeVpa: String,
        upiApp: String,
        transactionRef: String,
        verificationMethod: String,
        payerPhone: String
    ) {
        if (_isSubmittingPayment.value) return
        viewModelScope.launch {
            _isSubmittingPayment.value = true
            _paymentMessage.value = null
            val result = repository.recordUpiPayment(
                payeeVpa = payeeVpa,
                upiApp = upiApp,
                transactionRef = transactionRef,
                verificationMethod = verificationMethod,
                payerPhone = payerPhone
            )
            _isSubmittingPayment.value = false
            if (result.isFailure) {
                _paymentMessage.value = result.exceptionOrNull()?.localizedMessage
                    ?: "Could not record payment. Please check your internet connection and try again."
            }
        }
    }

    fun setPaymentFeedback(message: String?) {
        _paymentMessage.value = message
    }
}
