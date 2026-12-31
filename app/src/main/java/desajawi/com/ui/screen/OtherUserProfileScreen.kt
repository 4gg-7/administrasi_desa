package desajawi.com.ui.screen

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import desajawi.com.ui.viewmodel.UserViewModel
import desajawi.com.ui.viewmodel.LaporanViewModel
import desajawi.com.ui.viewmodel.SocialViewModel
import desajawi.com.ui.viewmodel.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtherUserProfileScreen(
    userId: String,
    onNavigateBack: () -> Unit,
    onNavigateToComments: (String) -> Unit,
    onNavigateToPrivateChat: (String) -> Unit,
    onShowImageFullScreen: (String) -> Unit,
    userViewModel: UserViewModel,
    socialViewModel: SocialViewModel,
    laporanViewModel: LaporanViewModel
) {
    val allUsers by userViewModel.allUsers.collectAsState()
    val currentUser by userViewModel.currentUser.collectAsState()
    val feed by laporanViewModel.feed.collectAsState()
    val localPaths by laporanViewModel.localPaths.collectAsState()
    val socialUiState by socialViewModel.uiState.collectAsState()
    val context = LocalContext.current
    
    val user = allUsers.find { it.id == userId }
    val userReports = feed.filter { it.idWarga == userId }

    // Feedback Visual
    LaunchedEffect(socialUiState) {
        when (socialUiState) {
            is UiState.Success -> {
                Toast.makeText(context, (socialUiState as UiState.Success).message, Toast.LENGTH_SHORT).show()
                socialViewModel.resetUiState()
            }
            is UiState.Error -> {
                Toast.makeText(context, (socialUiState as UiState.Error).message, Toast.LENGTH_SHORT).show()
                socialViewModel.resetUiState()
            }
            else -> {}
        }
    }

    if (user == null) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.PersonOff, null, modifier = Modifier.size(64.dp), tint = Color.LightGray)
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "Profil warga tidak ditemukan atau telah dihapus oleh Admin.",
                    textAlign = TextAlign.Center,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(onClick = onNavigateBack) { Text("Kembali") }
            }
        }
        return
    }

    val isFriend = currentUser?.friends?.containsKey(user.id) == true
    val hasSentRequest = currentUser?.sentRequests?.containsKey(user.id) == true
    val receivedRequest = currentUser?.friendRequests?.containsKey(user.id) == true

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profil Warga", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val localPath = localPaths["profile_${user.id}"]
                    OtherUserAvatarLarge(user.name, user.profilePicUrl, localPath)
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(user.name, fontSize = 22.sp, fontWeight = FontWeight.Black)
                    Text("@${user.username}", fontSize = 14.sp, color = Color.Gray)
                    
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.padding(top = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.LocationOn, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(user.domisili, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        when {
                            isFriend -> {
                                Button(
                                    onClick = { onNavigateToPrivateChat(user.id) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Kirim Pesan")
                                }
                                IconButton(
                                    onClick = { socialViewModel.removeFriend(user.id) },
                                    colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                                ) {
                                    Icon(Icons.Default.PersonRemove, null, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            receivedRequest -> {
                                Button(
                                    onClick = { socialViewModel.acceptFriendRequest(user.id) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Terima Pertemanan")
                                }
                                IconButton(
                                    onClick = { socialViewModel.declineFriendRequest(user.id) },
                                    colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Icon(Icons.Default.Close, null)
                                }
                            }
                            hasSentRequest -> {
                                Button(
                                    onClick = { socialViewModel.cancelFriendRequest(user.id) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                                ) {
                                    Icon(Icons.Default.Close, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Batal Minta")
                                }
                            }
                            else -> {
                                Button(
                                    onClick = { socialViewModel.sendFriendRequest(user.id) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.PersonAddAlt1, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Tambah Teman")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    "Kabar dari ${user.name}",
                    modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 8.dp),
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray,
                    fontSize = 13.sp
                )
            }

            if (userReports.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                        Text("Belum ada kabar yang dibagikan.", color = Color.LightGray, fontSize = 14.sp)
                    }
                }
            } else {
                items(userReports, key = { it.id + it.timestamp }) { laporan ->
                    LaporanPostItem(
                        laporan = laporan,
                        localPaths = localPaths,
                        currentUserId = currentUser?.id ?: "",
                        isAdmin = currentUser?.isAdmin() == true,
                        onLike = { laporanViewModel.sukaLaporan(laporan.id, currentUser?.id ?: "") },
                        onCommentClick = { onNavigateToComments(laporan.id) },
                        onImageClick = { onShowImageFullScreen(it) },
                        onUpdateStatus = { status -> laporanViewModel.updateStatusLaporan(laporan.id, status) },
                        onDelete = { laporanViewModel.hapusLaporan(laporan.id) }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
fun OtherUserAvatarLarge(name: String, base64: String, localPath: String?) {
    var bitmap by remember(base64, localPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(base64, localPath) {
        withContext(Dispatchers.IO) {
            try {
                if (!localPath.isNullOrEmpty() && File(localPath).exists()) {
                    bitmap = BitmapFactory.decodeFile(localPath)
                } else if (base64.isNotEmpty()) {
                    val bytes = Base64.decode(base64, Base64.DEFAULT)
                    bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
            } catch (e: Exception) { }
        }
    }
    Surface(
        modifier = Modifier.size(110.dp).clip(CircleShape),
        color = MaterialTheme.colorScheme.primaryContainer,
        shadowElevation = 4.dp
    ) {
        bitmap?.let {
            Image(bitmap = it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop)
        } ?: Box(contentAlignment = Alignment.Center) {
            Text(name.take(1).uppercase(), fontSize = 44.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
        }
    }
}
