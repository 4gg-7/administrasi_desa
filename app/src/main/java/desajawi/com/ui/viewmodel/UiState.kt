package desajawi.com.ui.viewmodel

sealed class UiState {
    object Idle : UiState()
    object Loading : UiState()
    data class Success(val message: String) : UiState()
    data class Error(val message: String) : UiState()
}

data class LaporanStats(
    val total: Int = 0,
    val selesai: Int = 0,
    val proses: Int = 0,
    val baru: Int = 0,
    val progress: Float = 0f
)
