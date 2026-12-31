package desajawi.com.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.tasks.await

class SocialRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseDatabase.getInstance("https://desa-jawi-default-rtdb.asia-southeast1.firebasedatabase.app")
    private val usersRef = db.getReference("users")

    private val currentUid: String? get() = auth.currentUser?.uid

    suspend fun sendFriendRequest(targetUid: String): Result<Unit> {
        return try {
            val myUid = currentUid ?: throw Exception("Sesi berakhir")
            if (myUid == targetUid) throw Exception("Tidak bisa menambah diri sendiri")
            
            // Tulis ke data penerima (Permintaan Masuk)
            usersRef.child(targetUid).child("friendRequests").child(myUid).setValue(true).await()
            // Tulis ke data pengirim (Permintaan Keluar)
            usersRef.child(myUid).child("sentRequests").child(targetUid).setValue(true).await()
            
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun cancelFriendRequest(targetUid: String): Result<Unit> {
        return try {
            val myUid = currentUid ?: throw Exception("Sesi berakhir")
            usersRef.child(targetUid).child("friendRequests").child(myUid).removeValue().await()
            usersRef.child(myUid).child("sentRequests").child(targetUid).removeValue().await()
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun acceptFriendRequest(targetUid: String): Result<Unit> {
        return try {
            val myUid = currentUid ?: throw Exception("Sesi berakhir")
            
            // Tambahkan sebagai teman di kedua sisi
            usersRef.child(myUid).child("friends").child(targetUid).setValue(true).await()
            usersRef.child(targetUid).child("friends").child(myUid).setValue(true).await()
            
            // Hapus data permintaan
            usersRef.child(myUid).child("friendRequests").child(targetUid).removeValue().await()
            usersRef.child(targetUid).child("sentRequests").child(myUid).removeValue().await()
            
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun declineFriendRequest(targetUid: String): Result<Unit> {
        return try {
            val myUid = currentUid ?: throw Exception("Sesi berakhir")
            usersRef.child(myUid).child("friendRequests").child(targetUid).removeValue().await()
            usersRef.child(targetUid).child("sentRequests").child(myUid).removeValue().await()
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun removeFriend(targetUid: String): Result<Unit> {
        return try {
            val myUid = currentUid ?: throw Exception("Sesi berakhir")
            usersRef.child(myUid).child("friends").child(targetUid).removeValue().await()
            usersRef.child(targetUid).child("friends").child(myUid).removeValue().await()
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }
}
