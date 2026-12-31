package desajawi.com.ui.screen

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import desajawi.com.ui.viewmodel.UserViewModel
import desajawi.com.ui.viewmodel.LaporanViewModel
import desajawi.com.ui.viewmodel.SocialViewModel
import desajawi.com.ui.viewmodel.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onNavigateToAdminScreen: (String) -> Unit,
    onShowImageFullScreen: (String) -> Unit,
    userViewModel: UserViewModel,
    socialViewModel: SocialViewModel,
    laporanViewModel: LaporanViewModel
) {
    val currentUser by userViewModel.currentUser.collectAsState()
    val allUsers by userViewModel.allUsers.collectAsState()
    val uiState by userViewModel.uiState.collectAsState()
    
    val feed by laporanViewModel.feed.collectAsState()
    val localPaths by laporanViewModel.localPaths.collectAsState()
    val isRefreshing by laporanViewModel.isRefreshing.collectAsState()
    
    val context = LocalContext.current
    val contentResolver = context.contentResolver
    val scope = rememberCoroutineScope()
    
    var showEditDialog by remember { mutableStateOf(false) }

    // Dapatkan daftar objek User yang mengirimkan permintaan ke kita
    val pendingRequests = remember(allUsers, currentUser) {
        allUsers.filter { currentUser?.friendRequests?.containsKey(it.id) == true }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            uri?.let { 
                scope.launch {
                    val base64 = laporanViewModel.uploadImage(it, contentResolver)
                    userViewModel.updateProfilePicture(base64)
                }
            }
        }
    )
    
    if (currentUser == null) return

    val isAdmin = currentUser?.isAdmin() == true
    val adminColor = Color(0xFFFF9800)

    val reportsCount = if (isAdmin) feed.size else feed.count { it.idWarga == currentUser?.id }
    val peopleCount = if (isAdmin) allUsers.size else (currentUser?.friends?.size ?: 0)
    val peopleLabel = if (isAdmin) "Warga" else "Teman"

    val localProfilePath = localPaths["profile_${currentUser?.id}"]

    val headerGradient = Brush.verticalGradient(
        colors = listOf(
            if (isAdmin) adminColor.copy(alpha = 0.9f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
            Color.Transparent
        )
    )

    LaunchedEffect(uiState) {
        if (uiState is UiState.Success) {
            Toast.makeText(context, (uiState as UiState.Success).message, Toast.LENGTH_SHORT).show()
            userViewModel.resetUiState()
            showEditDialog = false
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { laporanViewModel.refreshData() },
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
            Box(modifier = Modifier.fillMaxWidth().height(240.dp).background(headerGradient))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                item {
                    Spacer(modifier = Modifier.height(60.dp))
                    
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Surface(
                            modifier = Modifier.size(130.dp).clip(CircleShape).clickable {
                                if (currentUser?.profilePicUrl?.isNotEmpty() == true) {
                                    onShowImageFullScreen(currentUser!!.profilePicUrl)
                                }
                            },
                            color = MaterialTheme.colorScheme.surface,
                            shape = CircleShape,
                            shadowElevation = 8.dp
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(6.dp).clip(CircleShape).background(
                                    if (isAdmin) Color(0xFFFFE0B2) else MaterialTheme.colorScheme.primaryContainer
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                CurrentUserCachedAvatar(
                                    name = currentUser?.name ?: "?",
                                    base64 = currentUser?.profilePicUrl ?: "",
                                    localPath = localProfilePath
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.size(36.dp).offset(x = (-4).dp, y = (-4).dp),
                            color = if (isAdmin) adminColor else MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                            shadowElevation = 4.dp
                        ) {
                            IconButton(onClick = {
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = currentUser?.name ?: "", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.size(10.dp).background(Color(0xFF4CAF50), shape = CircleShape))
                    }

                    Text(text = "@${currentUser?.username}", style = MaterialTheme.typography.bodyLarge, color = Color.Gray)

                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        color = (if (isAdmin) adminColor else Color(0xFF2196F3)).copy(alpha = 0.15f),
                        shape = RoundedCornerShape(20.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, (if (isAdmin) adminColor else Color(0xFF2196F3)).copy(alpha = 0.5f))
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isAdmin) Icons.Default.VerifiedUser else Icons.Default.Person,
                                contentDescription = null,
                                tint = if (isAdmin) adminColor else Color(0xFF2196F3),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isAdmin) "PETUGAS ADMINISTRASI" else "WARGA DESA",
                                color = if (isAdmin) adminColor else Color(0xFF2196F3),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // SEKSI: PERMINTAAN PERTEMANAN (Maksimal dengan Avatar)
                if (pendingRequests.isNotEmpty()) {
                    item {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                            Text(
                                "Permintaan Pertemanan (${pendingRequests.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                    items(pendingRequests) { requester ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                // Menambahkan UserAvatar dari Components.kt
                                UserAvatar(
                                    name = requester.name,
                                    base64 = requester.profilePicUrl,
                                    localPath = localPaths["profile_${requester.id}"],
                                    size = 40.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(requester.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                IconButton(
                                    onClick = { socialViewModel.acceptFriendRequest(requester.id) },
                                    colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) { Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(
                                    onClick = { socialViewModel.declineFriendRequest(requester.id) },
                                    colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) { Icon(Icons.Default.Close, null, modifier = Modifier.size(20.dp)) }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }

                item {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = if (isAdmin) "Ringkasan Data Desa" else "Aktivitas Saya",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.Gray,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                StatItem(label = "Laporan", value = reportsCount.toString(), color = if (isAdmin) adminColor else MaterialTheme.colorScheme.primary)
                                StatItem(label = peopleLabel, value = peopleCount.toString(), color = Color(0xFF2196F3))
                                StatItem(label = "Status", value = "Aktif", color = Color(0xFF4CAF50))
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                }

                if (isAdmin) {
                    item {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                            Text("Panel Kontrol Admin", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = adminColor)
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            AdminToolCard(
                                icon = Icons.Default.People, 
                                title = "Manajemen Akun Warga", 
                                onClick = { onNavigateToAdminScreen("user_management") }
                            )
                            AdminToolCard(
                                icon = Icons.Default.BarChart, 
                                title = "Laporan Statistik Desa", 
                                onClick = { onNavigateToAdminScreen("statistics") }
                            )
                            AdminToolCard(
                                icon = Icons.Default.Settings, 
                                title = "Pengaturan Sistem", 
                                onClick = { onNavigateToAdminScreen("settings") }
                            )
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }

                item {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Detail Akun", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { showEditDialog = true }) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                        ModernInfoRow(icon = Icons.Default.Email, label = "Email", value = currentUser?.email ?: "-")
                        ModernInfoRow(icon = Icons.Default.LocationOn, label = "Domisili", value = currentUser?.domisili ?: "Desa Jawi")
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                }

                item {
                    Button(
                        onClick = { userViewModel.logout() },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Keluar dari Sistem", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(currentUser?.name ?: "") }
        var domisili by remember { mutableStateOf(currentUser?.domisili ?: "") }
        AlertDialog(
            onDismissRequest = { if (uiState !is UiState.Loading) showEditDialog = false },
            title = { Text("Ubah Profil") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = domisili, onValueChange = { domisili = it }, label = { Text("Domisili") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { Button(onClick = { userViewModel.updateProfile(name, domisili) }) { Text("Simpan") } },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun CurrentUserCachedAvatar(name: String, base64: String, localPath: String?) {
    var bitmap by remember(base64, localPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(base64, localPath) {
        withContext(Dispatchers.IO) {
            try {
                if (localPath != null && File(localPath).exists()) {
                    bitmap = BitmapFactory.decodeFile(localPath)
                } else if (base64.isNotEmpty()) {
                    val bytes = Base64.decode(base64, Base64.DEFAULT)
                    bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
            } catch (e: Exception) { }
        }
    }
    bitmap?.let {
        Image(bitmap = it.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    } ?: Text(name.take(1).uppercase(), style = MaterialTheme.typography.displayLarge)
}

@Composable
fun StatItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = color)
        Text(text = label, fontSize = 11.sp, color = Color.Gray)
    }
}

@Composable
fun AdminToolCard(icon: ImageVector, title: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFF9800).copy(alpha = 0.05f))
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(40.dp).background(Color(0xFFFF9800).copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Color(0xFFFF9800), modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.LightGray)
        }
    }
}

@Composable
fun ModernInfoRow(icon: ImageVector, label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(text = label, fontSize = 10.sp, color = Color.Gray)
            Text(text = value, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
    }
}
