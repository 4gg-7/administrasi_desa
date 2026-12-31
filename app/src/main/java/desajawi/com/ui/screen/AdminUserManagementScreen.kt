package desajawi.com.ui.screen

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import desajawi.com.data.model.User
import desajawi.com.data.model.UserRole
import desajawi.com.ui.viewmodel.UserViewModel
import desajawi.com.ui.viewmodel.LaporanViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminUserManagementScreen(
    onNavigateBack: () -> Unit,
    userViewModel: UserViewModel,
    laporanViewModel: LaporanViewModel
) {
    val allUsers by userViewModel.allUsers.collectAsState()
    val currentUser by userViewModel.currentUser.collectAsState()
    val localPaths by laporanViewModel.localPaths.collectAsState()
    
    var isRefreshing by remember { mutableStateOf(false) }
    var userToEdit by remember { mutableStateOf<User?>(null) }
    var userToDelete by remember { mutableStateOf<User?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Manajemen Warga", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { 
                isRefreshing = true
                Handler(Looper.getMainLooper()).postDelayed({ isRefreshing = false }, 1000)
            },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "Daftar Akun Terdaftar (${allUsers.size})",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                items(allUsers, key = { it.id }) { user ->
                    val localProfilePath = localPaths["profile_${user.id}"]
                    val canDelete = !user.isAdmin() && user.id != currentUser?.id
                    
                    UserManageItem(
                        user = user,
                        localPath = localProfilePath,
                        canDelete = canDelete,
                        onEditRole = { if (user.id != currentUser?.id) userToEdit = user },
                        onDelete = { userToDelete = user }
                    )
                }
            }
        }
    }

    if (userToEdit != null) {
        AlertDialog(
            onDismissRequest = { userToEdit = null },
            title = { Text("Ubah Peran") },
            text = { Text("Ubah peran ${userToEdit?.name} menjadi ${if (userToEdit?.isAdmin() == true) "Warga Biasa" else "Administrator"}?") },
            confirmButton = {
                TextButton(onClick = {
                    val newRole = if (userToEdit?.isAdmin() == true) UserRole.WARGA else UserRole.ADMIN
                    userViewModel.ubahRoleWarga(userToEdit!!.id, newRole)
                    userToEdit = null
                }) { Text("Konfirmasi") }
            },
            dismissButton = {
                TextButton(onClick = { userToEdit = null }) { Text("Batal") }
            }
        )
    }

    if (userToDelete != null) {
        AlertDialog(
            onDismissRequest = { userToDelete = null },
            title = { Text("Hapus Akun") },
            text = { Text("Hapus akun ${userToDelete?.name} secara permanen?") },
            confirmButton = {
                Button(
                    onClick = {
                        userViewModel.hapusWarga(userToDelete!!.id)
                        userToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { userToDelete = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
fun UserManageItem(
    user: User, 
    localPath: String?, 
    canDelete: Boolean,
    onEditRole: () -> Unit, 
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            // Menggunakan komponen UserAvatar dari Components.kt
            UserAvatar(user.name, user.profilePicUrl, localPath, 44.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(user.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                Text(
                    text = if (user.isAdmin()) "Administrator" else "Warga Desa", 
                    fontSize = 12.sp, 
                    color = if (user.isAdmin()) Color(0xFFFF9800) else Color.Gray
                )
            }
            
            IconButton(onClick = onEditRole) { 
                Icon(
                    imageVector = Icons.Default.Shield, 
                    contentDescription = null, 
                    tint = if (user.isAdmin()) Color(0xFFFF9800) else MaterialTheme.colorScheme.primary 
                ) 
            }

            if (canDelete) {
                IconButton(onClick = onDelete) { 
                    Icon(Icons.Default.Delete, null, tint = Color.Red.copy(alpha = 0.7f)) 
                }
            } else {
                Spacer(modifier = Modifier.width(48.dp))
            }
        }
    }
}
