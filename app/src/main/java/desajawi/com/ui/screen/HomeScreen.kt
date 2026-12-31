@file:Suppress("SpellCheckingInspection", "UNUSED_VALUE", "UnusedAssignment", "CanBeVal")

package desajawi.com.ui.screen

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import desajawi.com.R
import desajawi.com.ui.viewmodel.LaporanViewModel
import desajawi.com.ui.viewmodel.UserViewModel
import desajawi.com.ui.viewmodel.SocialViewModel
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    currentTab: Int,
    onTabChange: (Int) -> Unit,
    onNavigateToPrivateChat: (String) -> Unit,
    onNavigateToComments: (String) -> Unit,
    onShowImageFullScreen: (String) -> Unit,
    onNavigateToAdminScreen: (String) -> Unit,
    onNavigateToOtherUserProfile: (String) -> Unit,
    userViewModel: UserViewModel,
    socialViewModel: SocialViewModel,
    laporanViewModel: LaporanViewModel
) {
    val currentUser by userViewModel.currentUser.collectAsState()
    val unreadCount by laporanViewModel.unreadCount.collectAsState()
    val unreadPrivateCount by laporanViewModel.unreadPrivateCount.collectAsState()
    
    val friendReqCount = currentUser?.friendRequests?.size ?: 0
    
    val pagerState = rememberPagerState(initialPage = currentTab, pageCount = { 5 })
    
    val showLogoutDialog = remember { mutableStateOf(false) }

    LaunchedEffect(currentTab) {
        if (pagerState.currentPage != currentTab) {
            pagerState.animateScrollToPage(currentTab)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                if (page != currentTab) {
                    onTabChange(page)
                }
                if (page == 3) {
                    laporanViewModel.markGrupMessagesAsRead()
                } else if (page == 1) {
                    laporanViewModel.resetUnreadPrivateCount()
                }
            }
    }

    if (showLogoutDialog.value) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog.value = false },
            title = { Text("Konfirmasi Keluar") },
            text = { Text("Apakah Anda yakin ingin keluar dari akun KP News?") },
            confirmButton = {
                Button(
                    onClick = {
                        userViewModel.logout()
                        laporanViewModel.stopObservingNotifications()
                        laporanViewModel.clearNotifications()
                        showLogoutDialog.value = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Keluar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog.value = false }) {
                    Text("Batal")
                }
            }
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_kampar),
                            contentDescription = null,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("KP News", fontSize = 18.sp, fontWeight = FontWeight.Black)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = currentUser?.name ?: "Memuat...",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                                if (currentUser?.isOnline == true) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(modifier = Modifier.size(6.dp).background(Color(0xFF4CAF50), shape = CircleShape))
                                }
                            }
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showLogoutDialog.value = true }) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, null, tint = MaterialTheme.colorScheme.error)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.shadow(8.dp)
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                windowInsets = NavigationBarDefaults.windowInsets
            ) {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { onTabChange(0) },
                    icon = { Icon(Icons.Default.Home, null) },
                    label = { Text("Home", fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { onTabChange(1) },
                    icon = { 
                        BadgedBox(badge = { if (unreadPrivateCount > 0) Badge { Text("$unreadPrivateCount") } }) {
                            Icon(if (currentTab == 1) Icons.Default.People else Icons.Default.PeopleOutline, null)
                        }
                    },
                    label = { Text("Warga", fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { onTabChange(2) },
                    icon = { 
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(24.dp))
                            }
                        }
                    },
                    label = { Text("Kabar", fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { onTabChange(3) },
                    icon = { 
                        BadgedBox(badge = { if (unreadCount > 0) Badge { Text("$unreadCount") } }) {
                            Icon(if (currentTab == 3) Icons.AutoMirrored.Filled.Chat else Icons.Outlined.ChatBubbleOutline, null)
                        }
                    },
                    label = { Text("Grup", fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = currentTab == 4,
                    onClick = { onTabChange(4) },
                    icon = { 
                        BadgedBox(badge = { if (friendReqCount > 0) Badge { Text("$friendReqCount") } }) {
                            Icon(if (currentTab == 4) Icons.Default.Person else Icons.Default.PersonOutline, null)
                        }
                    },
                    label = { Text("Profil", fontSize = 11.sp) }
                )
            }
        }
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            userScrollEnabled = false
        ) { page ->
            when (page) {
                0 -> MainFeedScreen(onNavigateToComments, onShowImageFullScreen, onNavigateToAdminScreen, onNavigateToOtherUserProfile, laporanViewModel, userViewModel)
                1 -> PeopleScreen(onNavigateToChat = onNavigateToPrivateChat, onNavigateToProfile = onNavigateToOtherUserProfile, userViewModel = userViewModel, socialViewModel = socialViewModel, laporanViewModel = laporanViewModel)
                2 -> LaporScreen(userViewModel, laporanViewModel)
                3 -> ChatScreen(onNavigateToOtherUserProfile, userViewModel, laporanViewModel)
                4 -> ProfileScreen(onNavigateToAdminScreen, onShowImageFullScreen, userViewModel, socialViewModel, laporanViewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainFeedScreen(
    onNavigateToComments: (String) -> Unit,
    onShowImageFullScreen: (String) -> Unit,
    onNavigateToAdminScreen: (String) -> Unit,
    onNavigateToOtherUserProfile: (String) -> Unit,
    laporanViewModel: LaporanViewModel,
    userViewModel: UserViewModel
) {
    val feed by laporanViewModel.feed.collectAsState()
    val localPaths by laporanViewModel.localPaths.collectAsState()
    val currentUser by userViewModel.currentUser.collectAsState()
    val isRefreshing by laporanViewModel.isRefreshing.collectAsState()
    
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Semua") }

    val filteredFeed = remember(feed, searchQuery, selectedCategory) {
        feed.filter { 
            (it.judul.contains(searchQuery, true) || it.deskripsi.contains(searchQuery, true)) &&
            (selectedCategory == "Semua" || it.status == selectedCategory)
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { laporanViewModel.refreshData() },
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (currentUser?.isAdmin() == true) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(16.dp).clickable { onNavigateToAdminScreen("") },
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AdminPanelSettings, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Panel Admin", fontWeight = FontWeight.Bold)
                            Text("Kelola laporan dan warga", fontSize = 12.sp, color = Color.Gray)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                placeholder = { Text("Cari kabar desa...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.LightGray.copy(alpha = 0.5f)
                )
            )

            LazyRow(
                modifier = Modifier.padding(vertical = 12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listOf("Semua", "Terkirim", "Proses", "Selesai")) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (filteredFeed.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Belum ada kabar yang cocok.", color = Color.Gray) 
                        } 
                    }
                } else {
                    items(filteredFeed, key = { it.id + it.timestamp }) { laporan ->
                        LaporanPostItem(
                            modifier = Modifier.animateItem(placementSpec = spring(stiffness = Spring.StiffnessMediumLow)),
                            laporan = laporan,
                            localPaths = localPaths,
                            currentUserId = currentUser?.id ?: "",
                            isAdmin = currentUser?.isAdmin() == true,
                            onLike = { laporanViewModel.sukaLaporan(laporan.id, currentUser?.id ?: "") },
                            onCommentClick = { onNavigateToComments(laporan.id) },
                            onImageClick = { onShowImageFullScreen(it) },
                            onUpdateStatus = { status -> laporanViewModel.updateStatusLaporan(laporan.id, status) },
                            onDelete = { laporanViewModel.hapusLaporan(laporan.id) },
                            onProfileClick = { onNavigateToOtherUserProfile(laporan.idWarga) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminManageScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAdminScreen: (String) -> Unit, 
    userViewModel: UserViewModel, 
    laporanViewModel: LaporanViewModel
) {
    val feed by laporanViewModel.feed.collectAsState()
    val allUsers by userViewModel.allUsers.collectAsState()
    val isRefreshing by laporanViewModel.isRefreshing.collectAsState()
    val stats = remember(feed, allUsers) {
        mapOf(
            "Total" to feed.size,
            "Selesai" to feed.count { it.status == "Selesai" },
            "Proses" to feed.count { it.status == "Proses" },
            "Baru" to feed.count { it.status == "Terkirim" },
            "Warga" to allUsers.size
        )
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Panel Admin", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.shadow(4.dp)
            )
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { laporanViewModel.refreshData() },
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
                Text("Pusat Kendali KP News", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                Spacer(modifier = Modifier.height(20.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("Masuk", stats["Baru"].toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    StatCard("Proses", stats["Proses"].toString(), Color(0xFFFF9800), Modifier.weight(1f))
                    StatCard("Selesai", stats["Selesai"].toString(), Color(0xFF4CAF50), Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(16.dp))
                StatCard("Total Warga Terdaftar", stats["Warga"].toString(), MaterialTheme.colorScheme.secondary, Modifier.fillMaxWidth())
                
                Spacer(modifier = Modifier.height(24.dp))
                Text("Laporan Terbaru", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                
                feed.take(5).forEach { laporan ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        onClick = { onNavigateToAdminScreen(laporan.id) }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(laporan.judul, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text(laporan.namaWarga, fontSize = 12.sp, color = Color.Gray)
                            }
                            Surface(
                                color = when(laporan.status) {
                                    "Selesai" -> Color(0xFFE8F5E9)
                                    "Proses" -> Color(0xFFFFF3E0)
                                    else -> Color(0xFFE3F2FD)
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    laporan.status,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    fontSize = 10.sp,
                                    color = when(laporan.status) {
                                        "Selesai" -> Color(0xFF2E7D32)
                                        "Proses" -> Color(0xFFEF6C00)
                                        else -> Color(0xFF1565C0)
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Black, color = color)
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = color.copy(alpha = 0.8f))
        }
    }
}
