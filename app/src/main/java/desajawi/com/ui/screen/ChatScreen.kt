@file:Suppress("SpellCheckingInspection")

package desajawi.com.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import desajawi.com.data.model.Message
import desajawi.com.ui.viewmodel.UserViewModel
import desajawi.com.ui.viewmodel.LaporanViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    onNavigateToProfile: (String) -> Unit,
    userViewModel: UserViewModel,
    laporanViewModel: LaporanViewModel
) {
    val messages by laporanViewModel.messages.collectAsState()
    val localPaths by laporanViewModel.localPaths.collectAsState()
    val isRefreshing by laporanViewModel.isRefreshing.collectAsState()
    
    val currentUser by userViewModel.currentUser.collectAsState()
    val allUsers by userViewModel.allUsers.collectAsState()
    
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val isAdmin = currentUser?.isAdmin() == true

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            laporanViewModel.markGrupMessagesAsRead()
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                .padding(12.dp)
        ) {
            Text(
                text = "Forum Warga Desa",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { laporanViewModel.refreshData() },
            modifier = Modifier.weight(1f)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages, key = { it.id + it.timestamp }) { message ->
                    val isMine = message.senderId == currentUser?.id
                    val sender = allUsers.find { it.id == message.senderId }
                    val isOnline = sender?.isOnline ?: false
                    val localProfilePath = localPaths["profile_${message.senderId}"]
                    
                    GroupChatMessageItem(
                        message = message, 
                        localPath = localProfilePath,
                        isMine = isMine, 
                        isAdmin = isAdmin,
                        isOnline = isOnline,
                        onProfileClick = { onNavigateToProfile(message.senderId) },
                        onDelete = { laporanViewModel.deleteMessage(message.id) }
                    )
                }
            }
        }

        Surface(tonalElevation = 8.dp, shadowElevation = 8.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Tulis pesan ke warga...") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 3
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (inputText.isNotBlank() && currentUser != null) {
                            val msg = Message(
                                text = inputText,
                                senderId = currentUser!!.id,
                                senderName = currentUser!!.name,
                                senderProfilePic = currentUser!!.profilePicUrl,
                                timestamp = System.currentTimeMillis()
                            )
                            laporanViewModel.sendMessage(msg)
                            inputText = ""
                        }
                    },
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                    colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim", modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
fun GroupChatMessageItem(
    message: Message, 
    localPath: String?,
    isMine: Boolean, 
    isAdmin: Boolean, 
    isOnline: Boolean,
    onProfileClick: () -> Unit, 
    onDelete: () -> Unit
) {
    val showDeleteDialog = remember { mutableStateOf(false) }

    if (showDeleteDialog.value) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog.value = false },
            title = { Text("Hapus Pesan") },
            text = { Text("Apakah Anda yakin ingin menghapus pesan ini?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete()
                        showDeleteDialog.value = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog.value = false }) {
                    Text("Batal")
                }
            }
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!isMine) {
            // Menggunakan UserAvatar dari Components.kt
            UserAvatar(message.senderName, message.senderProfilePic, localPath, 32.dp, onProfileClick)
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(horizontalAlignment = if (isMine) Alignment.End else Alignment.Start) {
            if (!isMine) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = message.senderName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { onProfileClick() }
                    )
                    if (isOnline) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Box(modifier = Modifier.size(5.dp).background(Color(0xFF4CAF50), shape = CircleShape))
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isAdmin && !isMine) {
                   IconButton(onClick = { showDeleteDialog.value = true }, modifier = Modifier.size(24.dp)) {
                       Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Color.Red.copy(alpha = 0.4f), modifier = Modifier.size(16.dp))
                   }
                }
                
                Surface(
                    color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isMine) 16.dp else 0.dp,
                        bottomEnd = if (isMine) 0.dp else 16.dp
                    ),
                    tonalElevation = 2.dp
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = message.text,
                            color = if (isMine) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
                            fontSize = 14.sp
                        )
                        Text(
                            text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestamp)),
                            fontSize = 10.sp,
                            color = if (isMine) Color.White.copy(alpha = 0.7f) else Color.Gray,
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }
                
                if (isMine) {
                    IconButton(onClick = { showDeleteDialog.value = true }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Color.Red.copy(alpha = 0.4f), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
