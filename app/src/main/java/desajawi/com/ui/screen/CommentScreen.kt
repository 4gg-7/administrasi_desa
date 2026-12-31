package desajawi.com.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import desajawi.com.data.model.Comment
import desajawi.com.ui.viewmodel.UserViewModel
import desajawi.com.ui.viewmodel.LaporanViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentScreen(
    laporanId: String,
    onNavigateBack: () -> Unit,
    onShowImageFullScreen: (String) -> Unit,
    onNavigateToOtherUserProfile: (String) -> Unit,
    userViewModel: UserViewModel,
    laporanViewModel: LaporanViewModel
) {
    val comments by laporanViewModel.selectedLaporanComments.collectAsState()
    val feed by laporanViewModel.feed.collectAsState()
    val localPaths by laporanViewModel.localPaths.collectAsState()
    val isRefreshing by laporanViewModel.isRefreshing.collectAsState()
    
    val currentUser by userViewModel.currentUser.collectAsState()
    val allUsers by userViewModel.allUsers.collectAsState()
    
    val laporan = feed.find { it.id == laporanId }
    var commentText by remember { mutableStateOf("") }
    val isAdmin = currentUser?.isAdmin() == true

    LaunchedEffect(laporanId) {
        laporanViewModel.fetchComments(laporanId)
    }

    if (laporan == null) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Warning, null, modifier = Modifier.size(64.dp), tint = Color.LightGray)
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "Kabar ini sudah tidak tersedia atau telah dihapus oleh Admin.",
                    textAlign = TextAlign.Center,
                    color = Color.Gray,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(onClick = onNavigateBack) { Text("Kembali") }
            }
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Diskusi Kabar", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { laporanViewModel.refreshData() },
                modifier = Modifier.weight(1f)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        val author = allUsers.find { it.id == laporan.idWarga }
                        val isOnline = author?.isOnline ?: false
                        
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.padding(bottom = 16.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    UserAvatar(
                                        name = laporan.namaWarga,
                                        base64 = laporan.wargaProfilePic,
                                        localPath = localPaths["profile_${laporan.idWarga}"],
                                        size = 32.dp,
                                        onClick = { onNavigateToOtherUserProfile(laporan.idWarga) }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = laporan.namaWarga, 
                                                fontWeight = FontWeight.Bold, 
                                                fontSize = 13.sp, 
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.clickable { onNavigateToOtherUserProfile(laporan.idWarga) }
                                            )
                                            if (isOnline) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Box(modifier = Modifier.size(6.dp).background(Color(0xFF4CAF50), shape = CircleShape))
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(text = laporan.judul, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(text = laporan.deskripsi, fontSize = 14.sp)
                            }
                        }
                    }

                    items(comments, key = { it.id + it.timestamp }) { comment ->
                        val commenter = allUsers.find { it.id == comment.userId }
                        CommentItem(
                            comment = comment,
                            localPath = localPaths["profile_${comment.userId}"],
                            isAdmin = isAdmin || comment.userId == currentUser?.id,
                            isOnline = commenter?.isOnline ?: false,
                            onProfileClick = { onNavigateToOtherUserProfile(comment.userId) },
                            onDelete = { laporanViewModel.deleteComment(laporanId, comment.id) }
                        )
                    }
                }
            }

            Surface(tonalElevation = 8.dp, shadowElevation = 4.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text("Tulis tanggapan...") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 3
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (commentText.isNotBlank() && currentUser != null) {
                                val newComment = Comment(
                                    text = commentText,
                                    userId = currentUser!!.id,
                                    userName = currentUser!!.name,
                                    userProfilePic = currentUser!!.profilePicUrl,
                                    timestamp = System.currentTimeMillis()
                                )
                                laporanViewModel.submitComment(laporanId, newComment)
                                commentText = ""
                            }
                        },
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                        colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, null, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun CommentItem(
    comment: Comment, 
    localPath: String?,
    isAdmin: Boolean, 
    isOnline: Boolean,
    onProfileClick: () -> Unit, 
    onDelete: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Hapus Komentar") },
            text = { Text("Hapus tanggapan ini?") },
            confirmButton = {
                TextButton(onClick = { onDelete(); showDeleteDialog = false }) { Text("Hapus", color = Color.Red) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Batal") }
            }
        )
    }

    Row(modifier = Modifier.fillMaxWidth()) {
        UserAvatar(comment.userName, comment.userProfilePic, localPath, 36.dp, onProfileClick)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), shape = RoundedCornerShape(12.dp)) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = comment.userName, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.clickable { onProfileClick() })
                        if (isOnline) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Box(modifier = Modifier.size(5.dp).background(Color(0xFF4CAF50), shape = CircleShape))
                        }
                    }
                    Text(text = comment.text, fontSize = 14.sp)
                }
            }
            Text(
                text = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(comment.timestamp)),
                fontSize = 10.sp, color = Color.Gray, modifier = Modifier.padding(start = 4.dp, top = 2.dp)
            )
        }
        if (isAdmin) {
            IconButton(onClick = { showDeleteDialog = true }) {
                Icon(Icons.Default.Delete, null, tint = Color.Red.copy(alpha = 0.5f), modifier = Modifier.size(18.dp))
            }
        }
    }
}
