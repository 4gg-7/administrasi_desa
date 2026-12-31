package desajawi.com.ui.viewmodel

import android.app.Application
import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import desajawi.com.data.local.ImageCacheManager
import desajawi.com.data.model.Comment
import desajawi.com.data.model.Laporan
import desajawi.com.data.model.Message
import desajawi.com.data.repository.LaporanRepository
import desajawi.com.util.NotificationHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class LaporanViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LaporanRepository()
    private val cacheManager = ImageCacheManager(application)
    private val notificationHelper = NotificationHelper(application)

    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    private val _localPaths = MutableStateFlow<Map<String, String>>(emptyMap())
    val localPaths = _localPaths.asStateFlow()

    private val isUserLoggedIn = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser != null) }
        FirebaseAuth.getInstance().addAuthStateListener(listener)
        awaitClose { FirebaseAuth.getInstance().removeAuthStateListener(listener) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, FirebaseAuth.getInstance().currentUser != null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val feed: StateFlow<List<Laporan>> = isUserLoggedIn
        .flatMapLatest { loggedIn ->
            if (loggedIn) repository.getLaporanFeed() else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stats: StateFlow<LaporanStats> = feed.map { list ->
        val total = list.size
        val selesai = list.count { it.status == "Selesai" }
        val proses = list.count { it.status == "Proses" }
        val baru = list.count { it.status == "Terkirim" }
        val progress = if (total > 0) selesai.toFloat() / total else 0f
        LaporanStats(total, selesai, proses, baru, progress)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LaporanStats())

    @OptIn(ExperimentalCoroutinesApi::class)
    val messages: StateFlow<List<Message>> = isUserLoggedIn
        .flatMapLatest { loggedIn ->
            if (loggedIn) repository.getMessages() else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _privateMessages = MutableStateFlow<List<Message>>(emptyList())
    val privateMessages = _privateMessages.asStateFlow()

    private val _selectedLaporanComments = MutableStateFlow<List<Comment>>(emptyList())
    val selectedLaporanComments = _selectedLaporanComments.asStateFlow()

    private val knownLaporanIds = mutableSetOf<String>()
    private val knownMessageIds = mutableSetOf<String>()
    private val knownFriendReqIds = mutableSetOf<String>()
    private var initialLaporanLoaded = false
    private var initialMessageLoaded = false
    private var initialFriendReqLoaded = false

    private val _unreadKabarIds = MutableStateFlow<Set<String>>(emptySet())
    val unreadKabarCount = _unreadKabarIds.map { it.size }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val _unreadGrupMsgIds = MutableStateFlow<Set<String>>(emptySet())
    val unreadCount = _unreadGrupMsgIds.map { it.size }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val _unreadPrivateSenderIds = MutableStateFlow<Set<String>>(emptySet())
    val unreadPrivateCount = _unreadPrivateSenderIds.map { it.size }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private var notificationJob: Job? = null
    private var privateMsgListener: ValueEventListener? = null
    private var friendReqListener: ValueEventListener? = null

    init {
        viewModelScope.launch { feed.collect { backupLaporanImages(it) } }
        viewModelScope.launch {
            isUserLoggedIn.collect { loggedIn ->
                if (loggedIn) startObservingNotifications() else stopObservingNotifications()
            }
        }
    }

    fun startObservingNotifications() {
        notificationJob?.cancel()
        notificationJob = viewModelScope.launch {
            launch {
                feed.collect { list ->
                    if (list.isEmpty()) { initialLaporanLoaded = true; return@collect }
                    if (!initialLaporanLoaded) { 
                        list.forEach { knownLaporanIds.add(it.id) }
                        initialLaporanLoaded = true
                        return@collect 
                    }
                    val myUid = FirebaseAuth.getInstance().currentUser?.uid
                    list.forEach { laporan ->
                        if (!knownLaporanIds.contains(laporan.id)) {
                            if (laporan.idWarga != myUid) {
                                notificationHelper.showNotification("KP News", "Kabar baru: ${laporan.judul}", laporan.id.hashCode(), "kabar", laporan.id)
                                _unreadKabarIds.value = _unreadKabarIds.value + laporan.id
                            }
                            knownLaporanIds.add(laporan.id)
                        }
                    }
                }
            }
            launch {
                messages.collect { list ->
                    if (!initialMessageLoaded) { 
                        list.forEach { knownMessageIds.add(it.id) }
                        initialMessageLoaded = true
                        return@collect 
                    }
                    val myUid = FirebaseAuth.getInstance().currentUser?.uid
                    list.forEach { msg ->
                        if (!knownMessageIds.contains(msg.id)) {
                            if (msg.senderId != myUid) {
                                notificationHelper.showNotification("Forum Warga", "${msg.senderName}: ${msg.text}", 999, "grup")
                                _unreadGrupMsgIds.value = _unreadGrupMsgIds.value + msg.id
                            }
                            knownMessageIds.add(msg.id)
                        }
                    }
                }
            }
            observePrivateMessages()
            observeFriendRequests()
        }
    }

    private fun observePrivateMessages() {
        val myUid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val privateRef = FirebaseDatabase.getInstance("https://desa-jawi-default-rtdb.asia-southeast1.firebasedatabase.app")
            .getReference("private_chats")

        privateMsgListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                snapshot.children.forEach { chatSnapshot ->
                    val chatId = chatSnapshot.key ?: ""
                    if (chatId.contains(myUid)) {
                        chatSnapshot.children.forEach { msgSnapshot ->
                            val msg = msgSnapshot.getValue(Message::class.java)
                            if (msg != null && !knownMessageIds.contains(msg.id)) {
                                if (msg.senderId != myUid) {
                                    notificationHelper.showNotification("Pesan Pribadi", "${msg.senderName}: ${msg.text}", msg.senderId.hashCode(), "private_chat", msg.senderId)
                                    _unreadPrivateSenderIds.value = _unreadPrivateSenderIds.value + msg.senderId
                                }
                                knownMessageIds.add(msg.id)
                            }
                        }
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        privateRef.addValueEventListener(privateMsgListener!!)
    }

    private fun observeFriendRequests() {
        val myUid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val reqRef = FirebaseDatabase.getInstance("https://desa-jawi-default-rtdb.asia-southeast1.firebasedatabase.app")
            .getReference("users").child(myUid).child("friendRequests")

        friendReqListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) { initialFriendReqLoaded = true; return }
                snapshot.children.forEach { reqSnapshot ->
                    val requesterId = reqSnapshot.key ?: return@forEach
                    if (!initialFriendReqLoaded) {
                        knownFriendReqIds.add(requesterId)
                    } else if (!knownFriendReqIds.contains(requesterId)) {
                        notificationHelper.showNotification("KP News", "Permintaan pertemanan baru!", 888, "warga")
                        knownFriendReqIds.add(requesterId)
                    }
                }
                initialFriendReqLoaded = true
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        reqRef.addValueEventListener(friendReqListener!!)
    }

    fun stopObservingNotifications() {
        notificationJob?.cancel()
        notificationJob = null
        val db = FirebaseDatabase.getInstance("https://desa-jawi-default-rtdb.asia-southeast1.firebasedatabase.app")
        privateMsgListener?.let { db.getReference("private_chats").removeEventListener(it) }
        friendReqListener?.let { 
            val myUid = FirebaseAuth.getInstance().currentUser?.uid
            if (myUid != null) db.getReference("users").child(myUid).child("friendRequests").removeEventListener(it)
        }
        privateMsgListener = null
        friendReqListener = null
        knownLaporanIds.clear()
        knownMessageIds.clear()
        knownFriendReqIds.clear()
        initialLaporanLoaded = false
        initialMessageLoaded = false
        initialFriendReqLoaded = false
    }

    fun clearNotifications() {
        notificationHelper.clearAllNotifications()
        _unreadKabarIds.value = emptySet()
        _unreadGrupMsgIds.value = emptySet()
        _unreadPrivateSenderIds.value = emptySet()
    }

    fun markKabarAsRead(id: String) { 
        _unreadKabarIds.value = _unreadKabarIds.value - id 
        notificationHelper.dismissNotification(id.hashCode())
    }
    fun markPrivateChatAsRead(senderId: String) { 
        _unreadPrivateSenderIds.value = _unreadPrivateSenderIds.value - senderId 
        notificationHelper.dismissNotification(senderId.hashCode())
    }
    fun markGrupMessagesAsRead() {
        _unreadGrupMsgIds.value = emptySet()
        notificationHelper.dismissNotification(999)
    }
    
    fun sukaLaporan(laporanId: String, userId: String) = viewModelScope.launch { repository.sukaLaporan(laporanId, userId) }
    fun updateStatusLaporan(id: String, status: String) = viewModelScope.launch { repository.updateStatusLaporan(id, status) }
    fun hapusLaporan(id: String) = viewModelScope.launch { repository.deleteLaporan(id) }
    
    fun fetchComments(laporanId: String) = viewModelScope.launch { 
        repository.getComments(laporanId).collect { comments ->
            _selectedLaporanComments.value = comments
            repository.syncKomentarCount(laporanId, comments.size)
        } 
    }

    fun submitComment(laporanId: String, comment: Comment) = viewModelScope.launch { repository.submitComment(laporanId, comment) }
    fun deleteComment(lapId: String, cId: String) = viewModelScope.launch { repository.deleteComment(lapId, cId) }
    
    fun sendMessage(message: Message) = viewModelScope.launch { repository.sendMessage(message) }
    fun deleteMessage(id: String) = viewModelScope.launch { repository.deleteMessage(id) }
    
    fun fetchPrivateMessages(chatId: String) = viewModelScope.launch { repository.getPrivateMessages(chatId).collect { _privateMessages.value = it } }
    fun sendPrivateMessage(chatId: String, message: Message) = viewModelScope.launch { repository.sendPrivateMessage(chatId, message) }
    
    fun kirimLaporan(laporan: Laporan) = viewModelScope.launch {
        _uiState.value = UiState.Loading
        try {
            repository.submitLaporan(laporan)
            _uiState.value = UiState.Success("Laporan terkirim!")
        } catch (e: Exception) { _uiState.value = UiState.Error("Gagal mengirim laporan") }
    }

    suspend fun uploadImage(uri: Uri, contentResolver: ContentResolver): String = repository.uploadImage(uri, contentResolver)

    fun refreshData() = viewModelScope.launch {
        _isRefreshing.value = true
        delay(1000)
        _isRefreshing.value = false
    }

    fun resetUnreadPrivateCount() { _unreadPrivateSenderIds.value = emptySet() }
    fun resetUiState() { _uiState.value = UiState.Idle }

    private fun backupLaporanImages(laporanList: List<Laporan>) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentPaths = _localPaths.value.toMutableMap()
            var changed = false
            for (laporan in laporanList) {
                val mainKey = "${laporan.id}_main"
                if (laporan.fotoUrl.isNotEmpty() && !currentPaths.containsKey(mainKey)) { cacheManager.saveBase64Image(mainKey, laporan.fotoUrl)?.let { currentPaths[mainKey] = it; changed = true } }
                for (index in laporan.fotoUrls.indices) {
                    val base64 = laporan.fotoUrls[index]
                    val subKey = "${laporan.id}_$index"
                    if (!currentPaths.containsKey(subKey)) { cacheManager.saveBase64Image(subKey, base64)?.let { currentPaths[subKey] = it; changed = true } }
                }
            }
            if (changed) _localPaths.value = currentPaths
        }
    }
}
