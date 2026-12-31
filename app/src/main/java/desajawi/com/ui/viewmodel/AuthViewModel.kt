package desajawi.com.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import desajawi.com.data.model.User
import desajawi.com.data.model.UserRole
import desajawi.com.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {
    private val repository = AuthRepository()

    val currentUser: StateFlow<User?> = repository.currentUser
    val isUserLoggedIn: StateFlow<Boolean?> = repository.isUserLoggedIn
    val isAuthChecking: StateFlow<Boolean> = repository.isAuthChecking

    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState = _uiState.asStateFlow()

    fun login(usernameOrEmail: String, pass: String) {
        if (usernameOrEmail.isBlank() || pass.isBlank()) {
            _uiState.value = UiState.Error("Semua field wajib diisi")
            return
        }
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            repository.login(usernameOrEmail, pass)
                .onSuccess { _uiState.value = UiState.Success("Login berhasil") }
                .onFailure { _uiState.value = UiState.Error(it.message ?: "Login gagal") }
        }
    }

    fun register(name: String, email: String, username: String, pass: String, role: UserRole) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            repository.register(name, email, username, pass, role)
                .onSuccess { 
                    // Saat register sukses, Firebase otomatis login, 
                    // maka kita set Success agar UI bisa merespon (misal pindah screen)
                    _uiState.value = UiState.Success("Pendaftaran berhasil") 
                }
                .onFailure { _uiState.value = UiState.Error(it.message ?: "Gagal daftar") }
        }
    }

    fun logout() {
        repository.logout()
    }

    fun resetUiState() {
        _uiState.value = UiState.Idle
    }
}
