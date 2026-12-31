package desajawi.com.data.model

data class Comment(
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userProfilePic: String = "", // Base64 profile picture
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
