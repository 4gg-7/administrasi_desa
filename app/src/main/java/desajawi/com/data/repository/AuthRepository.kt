package desajawi.com.data.repository

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import desajawi.com.data.model.User
import desajawi.com.data.model.UserRole
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

class AuthRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseDatabase.getInstance("https://desa-jawi-default-rtdb.asia-southeast1.firebasedatabase.app")
    private val usersRef = db.getReference("users")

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
                    _currentUser.value = user
                    if (!user.isOnline) usersRef.child(uid).child("isOnline").setValue(true)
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
            if (uid != null) usersRef.child(uid).removeEventListener(it)
        }
    }

    suspend fun login(usernameOrEmail: String, pass: String): Result<Boolean> {
        return try {
            withTimeout(20000L) {
                val email = if (usernameOrEmail.contains("@")) {
                    usernameOrEmail.trim()
                } else {
                    val snapshot = usersRef.get().await()
                    val user = snapshot.children.find { 
                        it.child("username").value?.toString()?.equals(usernameOrEmail.trim(), ignoreCase = true) == true 
                    }?.getValue(User::class.java)
                    user?.email ?: throw Exception("Username tidak ditemukan")
                }
                auth.signInWithEmailAndPassword(email, pass).await()
                Result.success(true)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun register(name: String, email: String, username: String, pass: String, role: UserRole): Result<Boolean> {
        return try {
            withTimeout(40000L) {
                val cleanUsername = username.trim().lowercase()
                val cleanEmail = email.trim().lowercase()

                // 1. Cek duplikasi username secara manual
                val snapshot = usersRef.get().await()
                val isTaken = snapshot.children.any { 
                    it.child("username").value?.toString()?.lowercase() == cleanUsername 
                }
                if (isTaken) throw Exception("Username '$username' sudah digunakan")

                // 2. Buat akun di Auth
                val result = auth.createUserWithEmailAndPassword(cleanEmail, pass).await()
                val uid = result.user?.uid ?: throw Exception("Gagal mendapatkan User ID")

                // 3. Simpan ke Database
                val newUser = User(
                    id = uid,
                    username = cleanUsername,
                    email = cleanEmail,
                    name = name.trim(),
                    role = role.name,
                    isOnline = true
                )
                
                try {
                    usersRef.child(uid).setValue(newUser).await()
                    _currentUser.value = newUser
                    Result.success(true)
                } catch (e: Exception) {
                    auth.currentUser?.delete()?.await() // Rollback jika DB gagal
                    throw Exception("Gagal menyimpan profil: ${e.message}")
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun logout() {
        val uid = auth.currentUser?.uid
        if (uid != null) {
            usersRef.child(uid).child("isOnline").setValue(false)
            usersRef.child(uid).child("lastSeen").setValue(System.currentTimeMillis())
        }
        stopListening()
        auth.signOut()
    }

    suspend fun lupaSandi(emailOrUsername: String): Result<Boolean> {
        return try {
            val email = if (emailOrUsername.contains("@")) emailOrUsername.trim() else {
                val snapshot = usersRef.get().await()
                val user = snapshot.children.find { 
                    it.child("username").value?.toString()?.equals(emailOrUsername.trim(), ignoreCase = true) == true 
                }?.getValue(User::class.java) ?: throw Exception("Pengguna tidak ditemukan")
                user.email
            }
            auth.sendPasswordResetEmail(email).await()
            Result.success(true)
        } catch (e: Exception) { Result.failure(e) }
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
}
