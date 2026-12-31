package desajawi.com.data.repository

import android.net.Uri
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import desajawi.com.data.model.Comment
import desajawi.com.data.model.Laporan
import desajawi.com.data.model.Message
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import java.util.UUID

class LaporanRepository {

    private val db = FirebaseDatabase.getInstance("https://desa-jawi-default-rtdb.asia-southeast1.firebasedatabase.app")
    private val laporanRef = db.getReference("laporan")
    private val messagesRef = db.getReference("messages")
    private val privateChatsRef = db.getReference("private_chats")
    private val commentsRef = db.getReference("comments")

    init {
        laporanRef.keepSynced(true)
        messagesRef.keepSynced(true)
    }

    // --- LOGIKA LAPORAN / KABAR ---
    fun getLaporanFeed(): Flow<List<Laporan>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    try { 
                        val item = child.getValue(Laporan::class.java)
                        // Pastikan ID sinkron dengan Key database agar saat dihapus tepat sasaran
                        item?.copy(id = child.key ?: item.id)
                    } catch(e: Exception) { null }
                }.sortedByDescending { it.timestamp }
                trySend(list)
            }
            override fun onCancelled(error: DatabaseError) { }
        }
        laporanRef.addValueEventListener(listener)
        awaitClose { laporanRef.removeEventListener(listener) }
    }

    suspend fun submitLaporan(laporan: Laporan) {
        val id = laporanRef.push().key ?: UUID.randomUUID().toString()
        laporanRef.child(id).setValue(laporan.copy(id = id)).await()
    }

    suspend fun updateStatusLaporan(laporanId: String, newStatus: String) = 
        laporanRef.child(laporanId).child("status").setValue(newStatus).await()

    // FUNGSI HAPUS TOTAL
    suspend fun deleteLaporan(laporanId: String) {
        // 1. Hapus dari daftar laporan
        laporanRef.child(laporanId).removeValue().await()
        // 2. Hapus semua komentar yang terkait dengan laporan tersebut
        commentsRef.child(laporanId).removeValue().await()
    }

    suspend fun sukaLaporan(laporanId: String, userId: String) {
        val snapshot = laporanRef.child(laporanId).get().await()
        val laporan = snapshot.getValue(Laporan::class.java) ?: return
        val likes = laporan.likes.toMutableMap()
        if (likes.containsKey(userId)) likes.remove(userId) else likes[userId] = true
        laporanRef.child(laporanId).updateChildren(mapOf("likes" to likes, "sukaCount" to likes.size.toLong()))
    }

    // --- LOGIKA KOMENTAR ---
    fun getComments(laporanId: String): Flow<List<Comment>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    try {
                        val item = child.getValue(Comment::class.java)
                        item?.copy(id = child.key ?: item.id)
                    } catch(e: Exception) { null }
                }
                trySend(list)
            }
            override fun onCancelled(error: DatabaseError) { }
        }
        commentsRef.child(laporanId).addValueEventListener(listener)
        awaitClose { commentsRef.child(laporanId).removeEventListener(listener) }
    }

    suspend fun submitComment(laporanId: String, comment: Comment) {
        val id = commentsRef.child(laporanId).push().key ?: UUID.randomUUID().toString()
        commentsRef.child(laporanId).child(id).setValue(comment.copy(id = id)).await()
        laporanRef.child(laporanId).updateChildren(mapOf("komentarCount" to ServerValue.increment(1L))).await()
    }

    suspend fun deleteComment(laporanId: String, commentId: String) {
        commentsRef.child(laporanId).child(commentId).removeValue().await()
        laporanRef.child(laporanId).updateChildren(mapOf("komentarCount" to ServerValue.increment(-1L))).await()
    }

    suspend fun syncKomentarCount(laporanId: String, count: Int) {
        try { laporanRef.child(laporanId).updateChildren(mapOf("komentarCount" to count.toLong())).await() } catch (e: Exception) { }
    }

    // --- LOGIKA CHAT ---
    fun getMessages(): Flow<List<Message>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) { 
                val list = snapshot.children.mapNotNull { child ->
                    try {
                        val item = child.getValue(Message::class.java)
                        item?.copy(id = child.key ?: item.id)
                    } catch(e: Exception) { null }
                }
                trySend(list) 
            }
            override fun onCancelled(error: DatabaseError) { }
        }
        messagesRef.addValueEventListener(listener)
        awaitClose { messagesRef.removeEventListener(listener) }
    }

    suspend fun sendMessage(message: Message) {
        val id = messagesRef.push().key ?: UUID.randomUUID().toString()
        messagesRef.child(id).setValue(message.copy(id = id)).await()
    }

    suspend fun deleteMessage(messageId: String) = messagesRef.child(messageId).removeValue().await()

    fun getPrivateMessages(chatId: String): Flow<List<Message>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) { 
                val list = snapshot.children.mapNotNull { child ->
                    try {
                        val item = child.getValue(Message::class.java)
                        item?.copy(id = child.key ?: item.id)
                    } catch(e: Exception) { null }
                }
                trySend(list) 
            }
            override fun onCancelled(error: DatabaseError) { }
        }
        privateChatsRef.child(chatId).addValueEventListener(listener)
        awaitClose { privateChatsRef.child(chatId).removeEventListener(listener) }
    }

    suspend fun sendPrivateMessage(chatId: String, message: Message) {
        val id = privateChatsRef.child(chatId).push().key ?: UUID.randomUUID().toString()
        privateChatsRef.child(chatId).child(id).setValue(message.copy(id = id)).await()
    }

    // --- UTIL ---
    suspend fun uploadImage(imageUri: Uri, contentResolver: android.content.ContentResolver): String {
        return withTimeout(30000L) {
            val inputStream = contentResolver.openInputStream(imageUri)
            val originalBitmap = BitmapFactory.decodeStream(inputStream)
            val outputStream = ByteArrayOutputStream()
            originalBitmap.compress(Bitmap.CompressFormat.JPEG, 25, outputStream)
            Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
        }
    }
}
