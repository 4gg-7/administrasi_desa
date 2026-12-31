package desajawi.com.data.repository

import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import desajawi.com.data.model.User
import desajawi.com.data.model.UserRole
import desajawi.com.data.model.Comment
import desajawi.com.data.model.Laporan
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class UserRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseDatabase.getInstance("https://desa-jawi-default-rtdb.asia-southeast1.firebasedatabase.app")
    private val usersRef = db.getReference("users")
    private val usernamesRef = db.getReference("usernames")
    private val laporanRef = db.getReference("laporan")
    private val messagesRef = db.getReference("messages")
    private val privateChatsRef = db.getReference("private_chats")
    private val commentsRef = db.getReference("comments")

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser = _currentUser.asStateFlow()

    private val _isUserLoggedIn = MutableStateFlow<Boolean?>(null)
    val isUserLoggedIn = _isUserLoggedIn.asStateFlow()

    private val _isAuthChecking = MutableStateFlow(true)
    val isAuthChecking = _isAuthChecking.asStateFlow()

    private var profileListener: ValueEventListener? = null

    init {
        auth.addAuthStateListener { firebaseAuth ->
            val firebaseUser = firebaseAuth.currentUser
            _isUserLoggedIn.value = firebaseUser != null
            if (firebaseUser != null) {
                listenToUserProfile(firebaseUser.uid)
            } else {
                stopListening()
                _currentUser.value = null
                _isAuthChecking.value = false
            }
        }
    }

    private fun listenToUserProfile(uid: String) {
        stopListening()
        profileListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val user = snapshot.getValue(User::class.java)
                if (user != null) {
                    val fixedUser = user.copy(id = if (user.id.isEmpty()) snapshot.key ?: uid else user.id)
                    _currentUser.value = fixedUser
                    try { usersRef.child(uid).child("isOnline").setValue(true) } catch (_: Exception) {}
                }
                _isAuthChecking.value = false
            }
            override fun onCancelled(error: DatabaseError) {
                _isAuthChecking.value = false
            }
        }
        usersRef.child(uid).addValueEventListener(profileListener!!)
    }

    private fun stopListening() {
        profileListener?.let {
            val uid = auth.currentUser?.uid
            if (uid != null) try { usersRef.child(uid).removeEventListener(it) } catch (_: Exception) {}
        }
    }

    suspend fun login(usernameOrEmail: String, pass: String): Result<Boolean> {
        return try {
            val input = usernameOrEmail.trim()
            val email = if (input.contains("@")) {
                input
            } else {
                val snapshot = usernamesRef.child(input.lowercase()).get().await()
                if (!snapshot.exists()) throw Exception("Username tidak ditemukan")
                snapshot.value.toString()
            }
            auth.signInWithEmailAndPassword(email, pass).await()
            Result.success(true)
        } catch (e: Exception) {
            val msg = when {
                e is FirebaseNetworkException -> "Koneksi internet bermasalah."
                e.message?.contains("permission", true) == true -> "Akses database ditolak. Harap cek Rules di Console."
                else -> e.message ?: "Login gagal. Periksa Email/Username dan Password."
            }
            Result.failure(Exception(msg))
        }
    }

    suspend fun register(name: String, email: String, username: String, pass: String, role: UserRole, domisili: String): Result<Boolean> {
        var createdFirebaseUser: com.google.firebase.auth.FirebaseUser? = null
        val cleanUsername = username.trim().lowercase()
        val cleanEmail = email.trim().lowercase()

        return try {
            // 1. BUAT AKUN AUTH DULU (agar status terautentikasi aktif untuk database)
            val authResult = auth.createUserWithEmailAndPassword(cleanEmail, pass).await()
            createdFirebaseUser = authResult.user
            val uid = createdFirebaseUser?.uid ?: throw Exception("Gagal mendapatkan UID")

            // 2. CEK USERNAME UNIK
            val check = usernamesRef.child(cleanUsername).get().await()
            if (check.exists()) {
                createdFirebaseUser.delete().await()
                throw Exception("Username sudah digunakan orang lain.")
            }

            val newUser = User(
                id = uid,
                username = cleanUsername,
                email = cleanEmail,
                name = name.trim(),
                domisili = domisili.trim(),
                role = role.name,
                isOnline = true
            )

            // 3. SIMPAN DATA KE DATABASE
            val updates = hashMapOf<String, Any>(
                "/users/$uid" to newUser,
                "/usernames/$cleanUsername" to cleanEmail
            )
            db.reference.updateChildren(updates).await()

            _currentUser.value = newUser
            Result.success(true)
        } catch (e: Exception) {
            try { createdFirebaseUser?.delete()?.await() } catch (_: Exception) {}
            val msg = if (e.message?.contains("permission", true) == true) {
                "Permission Denied: Perbaiki Rules di Console (true tanpa kutip)."
            } else e.message ?: "Pendaftaran gagal"
            Result.failure(Exception(msg))
        }
    }

    fun logout() {
        val uid = auth.currentUser?.uid
        if (uid != null) try { usersRef.child(uid).child("isOnline").setValue(false) } catch (_: Exception) {}
        stopListening()
        auth.signOut()
    }

    fun getAllUsers(): Flow<List<User>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    try {
                        val u = child.getValue(User::class.java)
                        u?.copy(id = if (u.id.isEmpty()) child.key ?: "" else u.id)
                    } catch (e: Exception) { null }
                }
                trySend(list)
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        usersRef.addValueEventListener(listener)
        awaitClose { usersRef.removeEventListener(listener) }
    }

    suspend fun updateUserRole(targetUserId: String, newRole: UserRole) {
        usersRef.child(targetUserId).child("role").setValue(newRole.name).await()
    }

    suspend fun deleteUser(userId: String) {
        try {
            val userSnapshot = usersRef.child(userId).get().await()
            val user = userSnapshot.getValue(User::class.java)
            
            val reportsSnapshot = laporanRef.orderByChild("idWarga").equalTo(userId).get().await()
            for (reportChild in reportsSnapshot.children) {
                val reportId = reportChild.key ?: continue
                laporanRef.child(reportId).removeValue().await()
                commentsRef.child(reportId).removeValue().await()
            }
            
            val allCommentsSnapshot = commentsRef.get().await()
            for (reportComments in allCommentsSnapshot.children) {
                val reportId = reportComments.key ?: continue
                var commentRemoved = false
                var remainingCount = 0L
                for (commentChild in reportComments.children) {
                    val comment = commentChild.getValue(Comment::class.java)
                    if (comment?.userId == userId) {
                        commentChild.ref.removeValue().await()
                        commentRemoved = true
                    } else {
                        remainingCount++
                    }
                }
                if (commentRemoved) {
                    laporanRef.child(reportId).child("komentarCount").setValue(remainingCount).await()
                }
            }

            val messagesSnapshot = messagesRef.orderByChild("senderId").equalTo(userId).get().await()
            for (msgChild in messagesSnapshot.children) {
                msgChild.ref.removeValue().await()
            }

            val privateChatsSnapshot = privateChatsRef.get().await()
            for (chatChild in privateChatsSnapshot.children) {
                if (chatChild.key?.contains(userId) == true) {
                    chatChild.ref.removeValue().await()
                }
            }

            val allUsersSnapshot = usersRef.get().await()
            for (otherUserChild in allUsersSnapshot.children) {
                val otherUid = otherUserChild.key ?: continue
                if (otherUid == userId) continue
                otherUserChild.ref.child("friends").child(userId).removeValue().await()
                otherUserChild.ref.child("friendRequests").child(userId).removeValue().await()
                otherUserChild.ref.child("sentRequests").child(userId).removeValue().await()
            }

            user?.username?.let { usernamesRef.child(it).removeValue().await() }
            usersRef.child(userId).removeValue().await()
        } catch (e: Exception) {
            throw e
        }
    }

    suspend fun updateProfile(name: String, domisili: String): Result<Boolean> {
        return try {
            val uid = auth.currentUser?.uid ?: throw Exception("Sesi berakhir")
            usersRef.child(uid).updateChildren(mapOf("name" to name, "domisili" to domisili)).await()
            Result.success(true)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun updateProfilePicture(base64Image: String): Result<Boolean> {
        return try {
            val uid = auth.currentUser?.uid ?: throw Exception("Sesi berakhir")
            usersRef.child(uid).child("profilePicUrl").setValue(base64Image).await()
            Result.success(true)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun lupaSandi(emailOrUsername: String): Result<Boolean> {
        return try {
            val email = if (emailOrUsername.contains("@")) emailOrUsername.trim() else {
                val snapshot = usernamesRef.child(emailOrUsername.trim().lowercase()).get().await()
                if (!snapshot.exists()) throw Exception("User tidak ditemukan")
                snapshot.value.toString()
            }
            auth.sendPasswordResetEmail(email).await()
            Result.success(true)
        } catch (e: Exception) { Result.failure(e) }
    }
}
