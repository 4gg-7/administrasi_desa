package desajawi.com.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import desajawi.com.data.repository.SocialRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SocialViewModel : ViewModel() {
    private val repository = SocialRepository()

    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState = _uiState.asStateFlow()

    fun sendFriendRequest(targetId: String) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            repository.sendFriendRequest(targetId)
                .onSuccess { _uiState.value = UiState.Success("Permintaan terkirim") }
                .onFailure { _uiState.value = UiState.Error(it.message ?: "Gagal mengirim permintaan") }
        }
    }

    fun cancelFriendRequest(targetId: String) {
        viewModelScope.launch {
            repository.cancelFriendRequest(targetId)
                .onSuccess { _uiState.value = UiState.Success("Permintaan dibatalkan") }
                .onFailure { _uiState.value = UiState.Error(it.message ?: "Gagal membatalkan permintaan") }
        }
    }

    fun acceptFriendRequest(targetId: String) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            repository.acceptFriendRequest(targetId)
                .onSuccess { _uiState.value = UiState.Success("Pertemanan diterima!") }
                .onFailure { _uiState.value = UiState.Error(it.message ?: "Gagal menerima pertemanan") }
        }
    }

    fun declineFriendRequest(targetId: String) {
        viewModelScope.launch {
            repository.declineFriendRequest(targetId)
                .onSuccess { _uiState.value = UiState.Success("Permintaan ditolak") }
                .onFailure { _uiState.value = UiState.Error(it.message ?: "Gagal menolak permintaan") }
        }
    }

    fun removeFriend(targetId: String) {
        viewModelScope.launch {
            repository.removeFriend(targetId)
                .onSuccess { _uiState.value = UiState.Success("Pertemanan dihapus") }
                .onFailure { _uiState.value = UiState.Error(it.message ?: "Gagal menghapus teman") }
        }
    }

    fun resetUiState() {
        _uiState.value = UiState.Idle
    }
}
