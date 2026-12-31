package desajawi.com.ui.screen

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import desajawi.com.data.model.Laporan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun LaporanPostItem(
    modifier: Modifier = Modifier,
    laporan: Laporan, 
    localPaths: Map<String, String>,
    currentUserId: String,
    isAdmin: Boolean, 
    onLike: () -> Unit, 
    onCommentClick: () -> Unit,
    onImageClick: (String) -> Unit,
    onUpdateStatus: (String) -> Unit = {},
    onDelete: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    val isLiked = laporan.likes.containsKey(currentUserId)
    val showStatusMenu = remember { mutableStateOf(false) }
    val showDeleteDialog = remember { mutableStateOf(false) }
    
    val allPhotos = remember(laporan.fotoUrl, laporan.fotoUrls) {
        val list = mutableListOf<String>()
        if (laporan.fotoUrl.isNotBlank()) list.add(laporan.fotoUrl)
        if (laporan.fotoUrls.isNotEmpty()) list.addAll(laporan.fotoUrls)
        list.filter { it.isNotBlank() }.distinct()
    }

    if (showDeleteDialog.value) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog.value = false },
            title = { Text("Hapus Kabar") },
            text = { Text("Apakah Anda yakin ingin menghapus kabar ini secara permanen?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete()
                        showDeleteDialog.value = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Ya, Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog.value = false }) { Text("Batal") }
            }
        )
    }

    Card(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(laporan.namaWarga, laporan.wargaProfilePic, localPaths["profile_${laporan.idWarga}"], 38.dp, onProfileClick)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f).clickable { onProfileClick() }) {
                    Text(text = laporan.namaWarga, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    val dateStr = try { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(laporan.timestamp)) } catch (_: Exception) { "" }
                    Text(text = dateStr, fontSize = 11.sp, color = Color.Gray)
                }
                Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), shape = RoundedCornerShape(12.dp)) {
                    Text(text = laporan.status, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(text = laporan.judul, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
            Text(text = laporan.deskripsi, fontSize = 14.sp, color = Color.Gray, modifier = Modifier.padding(vertical = 4.dp))
            
            if (allPhotos.isNotEmpty()) {
                if (allPhotos.size == 1) {
                    LaporanImage(allPhotos[0], localPaths["${laporan.id}_main"], onImageClick)
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(allPhotos.size) { index ->
                            LaporanThumbnail(allPhotos[index], localPaths["${laporan.id}_$index"], onImageClick)
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(modifier = Modifier.clip(CircleShape).clickable { onLike() }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (isLiked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder, null, tint = if (isLiked) Color.Red else Color.Gray, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(6.dp)); Text(text = "${laporan.sukaCount}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Row(modifier = Modifier.clip(CircleShape).clickable { onCommentClick() }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.ChatBubbleOutline, null, modifier = Modifier.size(20.dp), tint = Color.Gray)
                    Spacer(modifier = Modifier.width(6.dp)); Text(text = "${laporan.komentarCount}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.weight(1f))
                
                if (isAdmin) {
                    IconButton(onClick = { showStatusMenu.value = true }) { Icon(Icons.Default.Edit, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary) }
                    DropdownMenu(expanded = showStatusMenu.value, onDismissRequest = { showStatusMenu.value = false }) {
                        listOf("Terkirim", "Proses", "Selesai").forEach { status -> DropdownMenuItem(text = { Text(status) }, onClick = { onUpdateStatus(status); showStatusMenu.value = false }) }
                    }
                }
                
                if (isAdmin || laporan.idWarga == currentUserId) {
                    IconButton(onClick = { showDeleteDialog.value = true }) { Icon(Icons.Default.Delete, null, modifier = Modifier.size(18.dp), tint = Color.Red.copy(alpha = 0.6f)) }
                }
            }
        }
    }
}

@Composable
fun UserAvatar(name: String, base64: String, localPath: String?, size: Dp = 44.dp, onClick: () -> Unit = {}) {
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
            } catch (_: Exception) {}
        }
    }
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        bitmap?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            ?: Text(name.take(1).uppercase(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = (size.value * 0.4).sp)
    }
}

@Composable
fun LaporanThumbnail(base64: String, localPath: String?, onClick: (String) -> Unit) {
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
            } catch (_: Exception) {}
        }
    }
    bitmap?.asImageBitmap()?.let {
        Image(it, null, Modifier.size(200.dp, 150.dp).clip(RoundedCornerShape(16.dp)).clickable { onClick(base64) }, contentScale = ContentScale.Crop)
    }
}

@Composable
fun LaporanImage(base64: String, localPath: String?, onClick: (String) -> Unit) {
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
            } catch (_: Exception) {}
        }
    }
    bitmap?.let {
        Spacer(modifier = Modifier.height(10.dp))
        Image(it.asImageBitmap(), null, Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(16.dp)).clickable { onClick(base64) }, contentScale = ContentScale.Crop)
    }
}
