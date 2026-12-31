package desajawi.com.data.model

import com.google.firebase.database.IgnoreExtraProperties
import com.google.firebase.database.PropertyName

enum class UserRole {
    ADMIN, WARGA
}

@IgnoreExtraProperties
data class User(
    val id: String = "",
    val username: String = "",
    val email: String = "",
    val name: String = "",
    val domisili: String = "Desa Jawi",
    val profilePicUrl: String = "",
    val role: String = "WARGA",
    
    @get:PropertyName("isOnline")
    @set:PropertyName("isOnline")
    var isOnline: Boolean = false,
    
    val lastSeen: Long = 0,
    val friends: Map<String, Boolean> = emptyMap(),
    val friendRequests: Map<String, Boolean> = emptyMap(), // Permintaan masuk
    val sentRequests: Map<String, Boolean> = emptyMap()   // Permintaan keluar
) {
    fun isAdmin(): Boolean = role == "ADMIN"
}
