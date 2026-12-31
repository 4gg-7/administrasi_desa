package desajawi.com.data.model

data class Message(
    val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderProfilePic: String = "", // Base64 profile picture
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
