package com.balloonvr.send.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.balloonvr.send.data.FirestoreRemoteCommandRepository
import com.balloonvr.send.data.RemoteCommandRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ExperienceUiState(
    val isSending: Boolean = false,
    val lastRequestId: Long? = null,
    val lastSentTime: String? = null,
    val successMessage: String? = null,
    val errorMessage: String? = null
)

class ExperienceViewModel(
    private val commandRepository: RemoteCommandRepository = FirestoreRemoteCommandRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExperienceUiState())
    val uiState: StateFlow<ExperienceUiState> = _uiState.asStateFlow()

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    fun sendStartExperience() {
        if (_uiState.value.isSending) return

        _uiState.update {
            it.copy(
                isSending = true,
                errorMessage = null,
                successMessage = null
            )
        }

        viewModelScope.launch {
            val result = commandRepository.sendPlayCommand()
            val now = timeFormat.format(Date())

            result.fold(
                onSuccess = { newRequestId ->
                    _uiState.update {
                        it.copy(
                            isSending = false,
                            lastRequestId = newRequestId,
                            lastSentTime = now,
                            successMessage = "Comando #$newRequestId enviado com sucesso às $now!",
                            errorMessage = null
                        )
                    }
                },
                onFailure = { error ->
                    val userFriendlyError = when (error) {
                        is FirebaseNetworkException -> "Falha de rede: sem conexão com a internet."
                        is FirebaseFirestoreException -> {
                            if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                                "Permissão negada: o usuário não está autorizado a enviar comandos."
                            } else if (error.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                                "Servidor indisponível ou sem conexão com a internet."
                            } else {
                                "Erro no Firestore: ${error.message ?: error.code.name}"
                            }
                        }
                        else -> error.localizedMessage ?: "Erro desconhecido ao enviar comando."
                    }

                    _uiState.update {
                        it.copy(
                            isSending = false,
                            errorMessage = userFriendlyError,
                            successMessage = null
                        )
                    }
                }
            )
        }
    }

    fun dismissFeedback() {
        _uiState.update {
            it.copy(
                successMessage = null,
                errorMessage = null
            )
        }
    }
}
