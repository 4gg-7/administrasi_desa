package desajawi.com.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import desajawi.com.ui.viewmodel.LaporanViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminSettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: LaporanViewModel
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pengaturan Sistem", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Konfigurasi Aplikasi", fontWeight = FontWeight.Bold, color = Color(0xFFFF9800))
                Spacer(modifier = Modifier.height(8.dp))
            }
            
            item {
                SettingToggleItem(
                    icon = Icons.Default.Notifications,
                    title = "Notifikasi Laporan Baru",
                    description = "Terima pemberitahuan saat warga mengirim laporan baru",
                    initialValue = true
                )
            }
            
            item {
                SettingToggleItem(
                    icon = Icons.Default.Security,
                    title = "Moderasi Otomatis",
                    description = "Gunakan filter kata kasar pada komentar warga",
                    initialValue = false
                )
            }
            
            item {
                SettingToggleItem(
                    icon = Icons.Default.Storage,
                    title = "Mode Hemat Kuota",
                    description = "Kompres gambar lebih tinggi untuk database",
                    initialValue = true
                )
            }
        }
    }
}

@Composable
fun SettingToggleItem(icon: ImageVector, title: String, description: String, initialValue: Boolean) {
    var checked by remember { mutableStateOf(initialValue) }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFFFF9800))
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(description, fontSize = 12.sp, color = Color.Gray)
            }
            Switch(
                checked = checked,
                onCheckedChange = { checked = it },
                colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFFFF9800))
            )
        }
    }
}
