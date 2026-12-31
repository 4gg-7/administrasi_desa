@file:Suppress("SpellCheckingInspection", "UnusedAssignment")

package desajawi.com.ui.screen

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import desajawi.com.data.model.User
import desajawi.com.ui.viewmodel.UserViewModel
import desajawi.com.ui.viewmodel.LaporanViewModel
import desajawi.com.ui.viewmodel.SocialViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeopleScreen(
    onNavigateToChat: (String) -> Unit,
    onNavigateToProfile: (String) -> Unit,
    userViewModel: UserViewModel,
    socialViewModel: SocialViewModel,
    laporanViewModel: LaporanViewModel
) {
    val allUsers by userViewModel.allUsers.collectAsState()
    val currentUser by userViewModel.currentUser.collectAsState()
    val localPaths by laporanViewModel.localPaths.collectAsState()
    val isRefreshing by laporanViewModel.isRefreshing.collectAsState()
    
    var searchQuery by remember { mutableStateOf("") }
    val userToUnfriend = remember { mutableStateOf<User?>(null) }

    // Filter warga (kecuali diri sendiri)
    val others = remember(allUsers, currentUser) {
        allUsers.filter { it.id != currentUser?.id }
    }

    // Kelompokkan berdasarkan hubungan
    val incomingRequests = others.filter { currentUser?.friendRequests?.containsKey(it.id) == true }
    val friendsList = others.filter { currentUser?.friends?.containsKey(it.id) == true }
    val villagersList = others.filter { 
        currentUser?.friends?.containsKey(it.id) != true && 
        currentUser?.friendRequests?.containsKey(it.id) != true 
    }

    // Fungsi filter pencarian
    fun List<User>.search() = filter { it.name.contains(searchQuery, true) || it.username.contains(searchQuery, true) }

    if (userToUnfriend.value != null) {
        AlertDialog(
            onDismissRequest = { userToUnfriend.value = null },
            title = { Text("Hapus Pertemanan") },
            text = { Text("Hapus ${userToUnfriend.value?.name} dari daftar teman?") },
            confirmButton = {
                Button(
                    onClick = {
                        socialViewModel.removeFriend(userToUnfriend.value!!.id)
                        userToUnfriend.value = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Ya, Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { userToUnfriend.value = null }) { Text("Batal") }
            }
        )
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { laporanViewModel.refreshData() },
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Cari warga desa...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))
            
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 80.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // 1. PERMINTAAN MASUK
                if (incomingRequests.isNotEmpty()) {
                    item { SectionHeader("Permintaan Pertemanan", incomingRequests.size) }
                    items(incomingRequests.search(), key = { "in_" + it.id }) { user ->
                        PeopleItem(user, localPaths["profile_${user.id}"], currentUser, socialViewModel, onNavigateToChat, onNavigateToProfile, { userToUnfriend.value = it })
                    }
                }

                // 2. TEMAN SAYA
                if (friendsList.isNotEmpty()) {
                    item { SectionHeader("Teman Saya", friendsList.size) }
                    items(friendsList.search(), key = { "fr_" + it.id }) { user ->
                        PeopleItem(user, localPaths["profile_${user.id}"], currentUser, socialViewModel, onNavigateToChat, onNavigateToProfile, { userToUnfriend.value = it })
                    }
                }

                // 3. WARGA LAINNYA
                if (villagersList.isNotEmpty()) {
                    item { SectionHeader("Warga Desa", villagersList.size) }
                    items(villagersList.search(), key = { "vg_" + it.id }) { user ->
                        PeopleItem(user, localPaths["profile_${user.id}"], currentUser, socialViewModel, onNavigateToChat, onNavigateToProfile, { userToUnfriend.value = it })
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, count: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(8.dp))
        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape) {
            Text("$count", modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun PeopleItem(
    user: User,
    localPath: String?,
    currentUser: User?,
    socialViewModel: SocialViewModel,
    onNavigateToChat: (String) -> Unit,
    onNavigateToProfile: (String) -> Unit,
    onUnfriendRequest: (User) -> Unit
) {
    val isFriend = currentUser?.friends?.containsKey(user.id) == true
    val hasSentRequest = currentUser?.sentRequests?.containsKey(user.id) == true
    val receivedRequest = currentUser?.friendRequests?.containsKey(user.id) == true

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = if (receivedRequest) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surface)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(user.name, user.profilePicUrl, localPath) { onNavigateToProfile(user.id) }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).clickable { onNavigateToProfile(user.id) }) {
                Text(user.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("@${user.username}", color = Color.Gray, fontSize = 12.sp)
            }
            
            Row {
                when {
                    isFriend -> {
                        IconButton(onClick = { onNavigateToChat(user.id) }) { Icon(Icons.AutoMirrored.Filled.Chat, null, tint = MaterialTheme.colorScheme.primary) }
                        IconButton(onClick = { onUnfriendRequest(user) }) { Icon(Icons.Default.PersonRemove, null, tint = Color.Red.copy(alpha = 0.6f)) }
                    }
                    receivedRequest -> {
                        IconButton(onClick = { socialViewModel.acceptFriendRequest(user.id) }, colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                            Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(onClick = { socialViewModel.declineFriendRequest(user.id) }) { Icon(Icons.Default.Close, null, tint = Color.Gray) }
                    }
                    hasSentRequest -> {
                        AssistChip(onClick = { socialViewModel.cancelFriendRequest(user.id) }, label = { Text("Batal") }, leadingIcon = { Icon(Icons.Default.Close, null, modifier = Modifier.size(14.dp)) })
                    }
                    else -> {
                        IconButton(onClick = { socialViewModel.sendFriendRequest(user.id) }) { Icon(Icons.Default.PersonAddAlt1, null, tint = MaterialTheme.colorScheme.primary) }
                    }
                }
            }
        }
    }
}
