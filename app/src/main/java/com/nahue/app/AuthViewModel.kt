package com.nahue.app

import android.content.Intent
import androidx.lifecycle.ViewModel
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface AuthUiState {
    data object Loading : AuthUiState
    data object SignedOut : AuthUiState
    data class SignedIn(val user: UserData) : AuthUiState
    data class Error(val message: String) : AuthUiState
}

data class UserData(
    val displayName: String?,
    val email: String?
)

class AuthViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Loading)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var signInClient: GoogleSignInClient? = null

    fun configure(client: GoogleSignInClient) {
        signInClient = client
        if (_uiState.value == AuthUiState.Loading) {
            _uiState.value = AuthUiState.SignedOut
        }
    }

    fun signInIntent(): Intent {
        _uiState.value = AuthUiState.Loading
        return requireNotNull(signInClient) { "GoogleSignInClient no configurado" }.signInIntent
    }

    fun restoreLastSignedAccount(account: GoogleSignInAccount?) {
        if (account != null) {
            _uiState.value = AuthUiState.SignedIn(account.toUserData())
        } else if (_uiState.value == AuthUiState.Loading) {
            _uiState.value = AuthUiState.SignedOut
        }
    }

    fun handleSignInResult(task: Task<GoogleSignInAccount>) {
        try {
            val account = task.getResult(ApiException::class.java)
            _uiState.value = AuthUiState.SignedIn(account.toUserData())
        } catch (error: ApiException) {
            if (error.statusCode == CommonStatusCodes.CANCELED ||
                error.statusCode == GoogleSignInStatusCodes.SIGN_IN_CANCELLED
            ) {
                _uiState.value = AuthUiState.SignedOut
            } else {
                reportError(error)
            }
        }
    }

    fun reportError(throwable: Throwable) {
        _uiState.value = AuthUiState.Error(throwable.message ?: "Error desconocido")
    }

    fun signOut() {
        _uiState.value = AuthUiState.Loading
        signInClient?.signOut()?.addOnCompleteListener {
            _uiState.value = AuthUiState.SignedOut
        }
    }

    private fun GoogleSignInAccount.toUserData(): UserData =
        UserData(
            displayName = displayName,
            email = email
        )
}
