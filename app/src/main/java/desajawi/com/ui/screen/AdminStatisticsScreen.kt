package desajawi.com.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import desajawi.com.ui.viewmodel.UserViewModel
import desajawi.com.ui.viewmodel.LaporanViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminStatisticsScreen(
    onNavigateBack: () -> Unit,
    userViewModel: UserViewModel,
    laporanViewModel: LaporanViewModel
) {
    val stats by laporanViewModel.stats.collectAsState()
    val allUsers by userViewModel.allUsers.collectAsState()
    val isRefreshing by laporanViewModel.isRefreshing.collectAsState()

    // Hitung statistik sosial sederhana
    val totalFriends = remember(allUsers) {
        allUsers.sumOf { it.friends.size } / 2 // Dibagi 2 karena hubungan timbal balik
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Statistik Desa", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { laporanViewModel.refreshData() },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text("Ringkasan Laporan", fontWeight = FontWeight.Bold, color = Color(0xFFFF9800))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatBoxSmall("Masuk", stats.baru.toString(), Color(0xFF2196F3), Modifier.weight(1f))
                        StatBoxSmall("Proses", stats.proses.toString(), Color(0xFFFF9800), Modifier.weight(1f))
                        StatBoxSmall("Selesai", stats.selesai.toString(), Color(0xFF4CAF50), Modifier.weight(1f))
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Persentase Penyelesaian", fontSize = 14.sp, color = Color.Gray)
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { stats.progress },
                                modifier = Modifier.fillMaxWidth().height(12.dp).background(Color.LightGray, RoundedCornerShape(6.dp)),
                                color = Color(0xFF4CAF50),
                                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                            )
                            Text(
                                "${(stats.progress * 100).toInt()}% Laporan Selesai",
                                modifier = Modifier.align(Alignment.End).padding(top = 4.dp),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                item {
                    Text("Populasi & Interaksi", fontWeight = FontWeight.Bold, color = Color(0xFFFF9800))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatBoxSmall("Total Warga", allUsers.size.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        StatBoxSmall("Hubungan Teman", totalFriends.toString(), Color(0xFFE91E63), Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun StatBoxSmall(label: String, value: String, color: Color, modifier: Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = color)
            Text(label, fontSize = 11.sp, color = color)
        }
    }
}
