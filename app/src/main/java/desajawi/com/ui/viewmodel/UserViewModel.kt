package desajawi.com.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import desajawi.com.data.model.User
import desajawi.com.data.model.UserRole
import desajawi.com.data.repository.UserRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class UserViewModel : ViewModel() {
    private val repository = UserRepository()

    val currentUser: StateFlow<User?> = repository.currentUser
    val isUserLoggedIn: StateFlow<Boolean?> = repository.isUserLoggedIn
    val isAuthChecking: StateFlow<Boolean> = repository.isAuthChecking

    @OptIn(ExperimentalCoroutinesApi::class)
    val allUsers: StateFlow<List<User>> = isUserLoggedIn
        .flatMapLatest { loggedIn ->
            if (loggedIn == true) repository.getAllUsers()
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState = _uiState.asStateFlow()

    // --- AUTH ACTIONS ---
    fun login(usernameOrEmail: String, pass: String) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            repository.login(usernameOrEmail, pass)
                .onSuccess { _uiState.value = UiState.Success("Berhasil masuk") }
                .onFailure { _uiState.value = UiState.Error(it.message ?: "Login gagal") }
        }
    }

    fun register(name: String, email: String, username: String, pass: String, role: UserRole, domisili: String = "Desa Jawi") {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            repository.register(name, email, username, pass, role, domisili)
                .onSuccess { _uiState.value = UiState.Success("Pendaftaran berhasil") }
                .onFailure { _uiState.value = UiState.Error(it.message ?: "Gagal daftar") }
        }
    }

    fun logout() = repository.logout()
    
    fun lupaSandi(email: String) = viewModelScope.launch {
        repository.lupaSandi(email)
            .onSuccess { _uiState.value = UiState.Success("Instruksi dikirim ke email") }
            .onFailure { _uiState.value = UiState.Error("Gagal mengirim email") }
    }

    // --- PROFILE ACTIONS ---
    fun updateProfile(name: String, domisili: String) = viewModelScope.launch {
        repository.updateProfile(name, domisili)
            .onSuccess { _uiState.value = UiState.Success("Profil diperbarui") }
            .onFailure { _uiState.value = UiState.Error("Gagal perbarui profil") }
    }

    fun updateProfilePicture(base64: String) = viewModelScope.launch {
        repository.updateProfilePicture(base64)
    }

    // --- ADMIN ACTIONS ---
    fun ubahRoleWarga(userId: String, newRole: UserRole) = viewModelScope.launch { repository.updateUserRole(userId, newRole) }
    fun hapusWarga(userId: String) = viewModelScope.launch { repository.deleteUser(userId) }

    fun resetUiState() { _uiState.value = UiState.Idle }
}
