package com.balloonvr.send.ui.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.balloonvr.send.data.AuthRepository
import com.balloonvr.send.data.AuthValidator
import com.balloonvr.send.data.FirebaseAuthRepository
import com.balloonvr.send.data.ValidationResult
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class LoginTab(val label: String, val subtitle: String) {
    BALLOON_VR("BalloonVR", "Acesso Administrativo (Firebase Auth)"),
    ARENA("Arena", "Acesso do Operador da Arena")
}

data class ArenaOperatorSession(
    val arenaId: String,
    val arenaName: String,
    val username: String
)

data class AuthUiState(
    val selectedTab: LoginTab = LoginTab.ARENA,
    val emailInput: String = "",
    val passwordInput: String = "",
    val isPasswordVisible: Boolean = false,
    val rememberOperatorPassword: Boolean = true,
    val isLoading: Boolean = false,
    val currentUser: FirebaseUser? = null,
    val operatorSession: ArenaOperatorSession? = null,
    val errorMessage: String? = null
) {
    val isLoggedIn: Boolean
        get() = (currentUser != null && !currentUser.isAnonymous) || operatorSession != null

    val effectiveEmail: String?
        get() = operatorSession?.username ?: (if (currentUser != null && !currentUser.isAnonymous) currentUser.email else null)
}

class AuthViewModel @JvmOverloads constructor(
    application: Application,
    private val authRepository: AuthRepository = FirebaseAuthRepository(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : AndroidViewModel(application) {

    companion object {
        private const val PREFS_NAME = "balloon_vr_auth_prefs"
        private const val KEY_SAVED_OPERATOR_USER = "saved_operator_user"
        private const val KEY_SAVED_OPERATOR_PASS = "saved_operator_pass"
        private const val KEY_SAVED_ARENA_ID = "saved_arena_id"
        private const val KEY_SAVED_ARENA_NAME = "saved_arena_name"
        private const val KEY_REMEMBER_OPERATOR = "remember_operator"
        private const val KEY_LAST_TAB = "last_login_tab"
    }

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(
        AuthUiState(
            currentUser = authRepository.currentUser,
            selectedTab = if (prefs.getString(KEY_LAST_TAB, "ARENA") == "BALLOON_VR") LoginTab.BALLOON_VR else LoginTab.ARENA,
            emailInput = prefs.getString(KEY_SAVED_OPERATOR_USER, "") ?: "",
            passwordInput = prefs.getString(KEY_SAVED_OPERATOR_PASS, "") ?: "",
            rememberOperatorPassword = prefs.getBoolean(KEY_REMEMBER_OPERATOR, true)
        )
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        // Observe Firebase Auth for Admin user
        viewModelScope.launch {
            authRepository.observeAuthState().collect { user ->
                _uiState.update { it.copy(currentUser = user, isLoading = false) }
            }
        }

        // Restore saved operator session for instant login if credentials saved
        restoreSavedOperatorSession()
    }

    private fun restoreSavedOperatorSession() {
        val remember = prefs.getBoolean(KEY_REMEMBER_OPERATOR, true)
        val savedUser = prefs.getString(KEY_SAVED_OPERATOR_USER, "") ?: ""
        val savedPass = prefs.getString(KEY_SAVED_OPERATOR_PASS, "") ?: ""
        val savedArenaId = prefs.getString(KEY_SAVED_ARENA_ID, "") ?: ""
        val savedArenaName = prefs.getString(KEY_SAVED_ARENA_NAME, "") ?: "Arena"

        if (remember && savedUser.isNotBlank() && savedPass.isNotBlank() && savedArenaId.isNotBlank()) {
            val session = ArenaOperatorSession(
                arenaId = savedArenaId,
                arenaName = savedArenaName,
                username = savedUser
            )
            _uiState.update {
                it.copy(
                    operatorSession = session,
                    selectedTab = LoginTab.ARENA,
                    emailInput = savedUser,
                    passwordInput = savedPass,
                    rememberOperatorPassword = true
                )
            }

            // Background verification to ensure arena & operator still valid in Firestore
            viewModelScope.launch {
                try {
                    if (authRepository.currentUser == null) {
                        val anonRes = authRepository.signInAnonymously()
                        if (anonRes.isFailure) {
                            Log.w("AuthViewModel", "Aviso: Login anônimo falhou (${anonRes.exceptionOrNull()?.message}).")
                        } else {
                            Log.i("AuthViewModel", "Login anônimo realizado com sucesso: ${anonRes.getOrNull()?.uid}")
                        }
                    }
                    val doc = firestore.collection("arenas").document(savedArenaId).get().await()
                    if (doc.exists()) {
                        val currentPass = doc.getString("operatorPassword") ?: ""
                        val currentName = doc.getString("name") ?: savedArenaName
                        if (currentPass == savedPass) {
                            prefs.edit().putString(KEY_SAVED_ARENA_NAME, currentName).apply()
                        }
                    }
                } catch (e: Exception) {
                    Log.w("AuthViewModel", "Erro ao restaurar sessão do operador: ${e.message}")
                }
            }
        }
    }

    fun onTabSelected(tab: LoginTab) {
        prefs.edit().putString(KEY_LAST_TAB, tab.name).apply()
        _uiState.update {
            it.copy(
                selectedTab = tab,
                errorMessage = null
            )
        }
    }

    fun onEmailChanged(email: String) {
        _uiState.update { it.copy(emailInput = email, errorMessage = null) }
    }

    fun onPasswordChanged(password: String) {
        _uiState.update { it.copy(passwordInput = password, errorMessage = null) }
    }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun onToggleRememberPassword(remember: Boolean) {
        _uiState.update { it.copy(rememberOperatorPassword = remember) }
        prefs.edit().putBoolean(KEY_REMEMBER_OPERATOR, remember).apply()
        if (!remember) {
            prefs.edit()
                .remove(KEY_SAVED_OPERATOR_USER)
                .remove(KEY_SAVED_OPERATOR_PASS)
                .remove(KEY_SAVED_ARENA_ID)
                .remove(KEY_SAVED_ARENA_NAME)
                .apply()
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun login() {
        val state = _uiState.value
        if (state.isLoading) return

        if (state.selectedTab == LoginTab.BALLOON_VR) {
            loginAdmin(state)
        } else {
            loginArenaOperator(state)
        }
    }

    private fun loginAdmin(state: AuthUiState) {
        val validation = AuthValidator.validateCredentials(state.emailInput, state.passwordInput)
        if (validation is ValidationResult.Invalid) {
            _uiState.update { it.copy(errorMessage = validation.message) }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            val result = authRepository.login(state.emailInput, state.passwordInput)
            result.fold(
                onSuccess = { user ->
                    prefs.edit().putString(KEY_LAST_TAB, LoginTab.BALLOON_VR.name).apply()
                    _uiState.update {
                        it.copy(
                            currentUser = user,
                            operatorSession = null,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { error ->
                    val userFriendlyError = when (error) {
                        is FirebaseAuthInvalidUserException,
                        is FirebaseAuthInvalidCredentialsException -> "E-mail ou senha de administrador incorretos."
                        is FirebaseNetworkException -> "Sem conexão com a internet. Verifique sua rede."
                        else -> error.localizedMessage ?: "Falha na autenticação Admin."
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = userFriendlyError
                        )
                    }
                }
            )
        }
    }

    private fun loginArenaOperator(state: AuthUiState) {
        val userInput = state.emailInput.trim()
        val passInput = state.passwordInput.trim()

        if (userInput.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Digite o usuário ou e-mail do operador da arena.") }
            return
        }

        if (passInput.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Digite a senha do operador da arena.") }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                // Try Firebase Auth if account was created in Auth
                val authTry = authRepository.login(userInput, passInput)
                if (authTry.isSuccess) {
                    val user = authTry.getOrNull()
                    _uiState.update {
                        it.copy(
                            currentUser = user,
                            operatorSession = null,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                    return@launch
                }

                // Query arenas in Firestore to match operator credentials
                val snapshot = firestore.collection("arenas").get().await()
                val matched = snapshot.documents.mapNotNull { doc ->
                    val opUser = doc.getString("operatorUsername") ?: ""
                    val opPass = doc.getString("operatorPassword") ?: ""
                    val name = doc.getString("name") ?: "Arena"

                    val isUserMatch = opUser.equals(userInput, ignoreCase = true) ||
                            opUser.substringBefore("@").equals(userInput.substringBefore("@"), ignoreCase = true)
                    val isPassMatch = opPass == passInput

                    if (opUser.isNotBlank() && isUserMatch && isPassMatch) {
                        ArenaOperatorSession(
                            arenaId = doc.id,
                            arenaName = name,
                            username = opUser
                        )
                    } else null
                }.firstOrNull()

                if (matched != null) {
                    // Autentica anonimamente em background para satisfazer regras do Firestore que exigem request.auth != null
                    if (authRepository.currentUser == null) {
                        try {
                            val anonRes = authRepository.signInAnonymously()
                            if (anonRes.isFailure) {
                                Log.w("AuthViewModel", "Aviso: Login anônimo falhou (${anonRes.exceptionOrNull()?.message}).")
                            } else {
                                Log.i("AuthViewModel", "Login anônimo realizado com sucesso: ${anonRes.getOrNull()?.uid}")
                            }
                        } catch (e: Exception) {
                            Log.w("AuthViewModel", "Falha ao chamar signInAnonymously: ${e.message}")
                        }
                    }

                    // Salvar credenciais e sessão do operador em SharedPreferences
                    if (state.rememberOperatorPassword) {
                        prefs.edit()
                            .putString(KEY_SAVED_OPERATOR_USER, matched.username)
                            .putString(KEY_SAVED_OPERATOR_PASS, passInput)
                            .putString(KEY_SAVED_ARENA_ID, matched.arenaId)
                            .putString(KEY_SAVED_ARENA_NAME, matched.arenaName)
                            .putBoolean(KEY_REMEMBER_OPERATOR, true)
                            .putString(KEY_LAST_TAB, LoginTab.ARENA.name)
                            .apply()
                    }

                    _uiState.update {
                        it.copy(
                            operatorSession = matched,
                            currentUser = null,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Credenciais do operador não conferem com nenhuma arena cadastrada."
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Erro ao validar operador: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    fun logout() {
        authRepository.logout()
        // Clear saved session token on explicit logout, but preserve saved user/password if remember is active
        prefs.edit().remove(KEY_SAVED_ARENA_ID).apply()

        val savedUser = if (_uiState.value.rememberOperatorPassword) prefs.getString(KEY_SAVED_OPERATOR_USER, "") ?: "" else ""
        val savedPass = if (_uiState.value.rememberOperatorPassword) prefs.getString(KEY_SAVED_OPERATOR_PASS, "") ?: "" else ""

        _uiState.update {
            AuthUiState(
                selectedTab = it.selectedTab,
                emailInput = savedUser,
                passwordInput = savedPass,
                rememberOperatorPassword = it.rememberOperatorPassword,
                currentUser = null,
                operatorSession = null
            )
        }
    }
}
