@file:Suppress("SpellCheckingInspection")

package desajawi.com

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import desajawi.com.ui.screen.*
import desajawi.com.ui.viewmodel.UserViewModel
import desajawi.com.ui.viewmodel.LaporanViewModel
import desajawi.com.ui.viewmodel.SocialViewModel
import com.google.firebase.FirebaseApp

class MainActivity : ComponentActivity() {

    private val _navIntent = mutableStateOf<Intent?>(null)

    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (!isGranted) {
            Toast.makeText(this, "Izin notifikasi ditolak.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try { FirebaseApp.initializeApp(this) } catch (_: Exception) { }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        _navIntent.value = intent
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val context = LocalContext.current
                    
                    // Main ViewModels
                    val userViewModel: UserViewModel = viewModel()
                    val laporanViewModel: LaporanViewModel = viewModel()
                    val socialViewModel: SocialViewModel = viewModel()
                    
                    val isUserLoggedIn by userViewModel.isUserLoggedIn.collectAsState()
                    val isAuthChecking by userViewModel.isAuthChecking.collectAsState()
                    
                    var splashAnimationFinished by remember { mutableStateOf(false) }
                    val shouldShowMainUI = splashAnimationFinished && !isAuthChecking

                    var currentTab by remember { mutableIntStateOf(0) }
                    val tabHistory = remember { mutableStateListOf<Int>() }
                    var currentScreen by remember { mutableStateOf("login") }
                    val screenHistory = remember { mutableStateListOf<String>() }
                    
                    var selectedFriendId by remember { mutableStateOf<String?>(null) }
                    var selectedLaporanId by remember { mutableStateOf<String?>(null) }
                    var selectedOtherUserId by remember { mutableStateOf<String?>(null) }
                    var fullScreenImageUrl by remember { mutableStateOf<String?>(null) }
                    var activeAdminScreen by remember { mutableStateOf<String?>(null) }
                    var lastBackPressedTime by remember { mutableLongStateOf(0L) }

                    // Notification Navigation Logic
                    val navIntent by _navIntent
                    LaunchedEffect(navIntent, isUserLoggedIn, shouldShowMainUI) {
                        if (isUserLoggedIn == true && shouldShowMainUI && navIntent != null) {
                            val target = navIntent?.getStringExtra("target")
                            val targetId = navIntent?.getStringExtra("targetId")
                            
                            when (target) {
                                "kabar" -> {
                                    currentTab = 0
                                    selectedLaporanId = targetId
                                    targetId?.let { laporanViewModel.markKabarAsRead(it) }
                                }
                                "grup" -> {
                                    currentTab = 3
                                    laporanViewModel.markGrupMessagesAsRead()
                                }
                                "private_chat" -> {
                                    currentTab = 1
                                    selectedFriendId = targetId
                                    targetId?.let { laporanViewModel.markPrivateChatAsRead(it) }
                                }
                            }
                            _navIntent.value = null
                        }
                    }

                    BackHandler(enabled = true) {
                        when {
                            fullScreenImageUrl != null -> fullScreenImageUrl = null
                            selectedOtherUserId != null -> selectedOtherUserId = null
                            selectedLaporanId != null -> selectedLaporanId = null
                            selectedFriendId != null -> selectedFriendId = null
                            activeAdminScreen != null -> activeAdminScreen = null
                            isUserLoggedIn == true && tabHistory.isNotEmpty() -> currentTab = tabHistory.removeAt(tabHistory.size - 1)
                            isUserLoggedIn == false && screenHistory.isNotEmpty() -> currentScreen = screenHistory.removeAt(screenHistory.size - 1)
                            else -> {
                                val currentTime = System.currentTimeMillis()
                                if (currentTime - lastBackPressedTime < 2000) finish()
                                else {
                                    lastBackPressedTime = currentTime
                                    Toast.makeText(context, "Tekan sekali lagi untuk keluar", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }

                    Crossfade(targetState = shouldShowMainUI, animationSpec = tween(durationMillis = 800), label = "MainAppTransition") { ready ->
                        if (!ready) {
                            SplashScreen(onAnimationFinished = { splashAnimationFinished = true })
                        } else {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (isUserLoggedIn == true) {
                                    HomeScreen(
                                        currentTab = currentTab,
                                        onTabChange = { newTab ->
                                            if (currentTab != newTab) {
                                                if (tabHistory.contains(newTab)) tabHistory.remove(newTab)
                                                tabHistory.add(currentTab)
                                                currentTab = newTab
                                            }
                                        },
                                        onNavigateToPrivateChat = { id -> selectedFriendId = id },
                                        onNavigateToComments = { id -> selectedLaporanId = id },
                                        onShowImageFullScreen = { url -> fullScreenImageUrl = url },
                                        onNavigateToAdminScreen = { screen -> activeAdminScreen = screen },
                                        onNavigateToOtherUserProfile = { id -> selectedOtherUserId = id },
                                        userViewModel = userViewModel,
                                        socialViewModel = socialViewModel, // Sekarang diteruskan ke HomeScreen
                                        laporanViewModel = laporanViewModel
                                    )

                                    if (selectedOtherUserId != null) {
                                        OtherUserProfileScreen(
                                            userId = selectedOtherUserId!!, 
                                            onNavigateBack = { selectedOtherUserId = null }, 
                                            onNavigateToComments = { id -> selectedLaporanId = id },
                                            onNavigateToPrivateChat = { id -> selectedFriendId = id },
                                            onShowImageFullScreen = { fullScreenImageUrl = it }, 
                                            userViewModel = userViewModel, 
                                            socialViewModel = socialViewModel,
                                            laporanViewModel = laporanViewModel
                                        )
                                    }
                                    if (selectedLaporanId != null) {
                                        CommentScreen(laporanId = selectedLaporanId!!, onNavigateBack = { selectedLaporanId = null }, onShowImageFullScreen = { fullScreenImageUrl = it }, onNavigateToOtherUserProfile = { selectedOtherUserId = it }, userViewModel = userViewModel, laporanViewModel = laporanViewModel)
                                    }
                                    if (selectedFriendId != null) {
                                        PrivateChatScreen(friendId = selectedFriendId!!, onNavigateBack = { selectedFriendId = null }, userViewModel = userViewModel, laporanViewModel = laporanViewModel)
                                    }
                                    
                                    if (activeAdminScreen != null) {
                                        when (activeAdminScreen) {
                                            "user_management" -> AdminUserManagementScreen(onNavigateBack = { activeAdminScreen = "" }, userViewModel = userViewModel, laporanViewModel = laporanViewModel)
                                            "statistics" -> AdminStatisticsScreen(onNavigateBack = { activeAdminScreen = "" }, userViewModel = userViewModel, laporanViewModel = laporanViewModel)
                                            "settings" -> AdminSettingsScreen(onNavigateBack = { activeAdminScreen = "" }, viewModel = laporanViewModel)
                                            else -> AdminManageScreen(
                                                onNavigateBack = { activeAdminScreen = null },
                                                onNavigateToAdminScreen = { activeAdminScreen = it },
                                                userViewModel = userViewModel,
                                                laporanViewModel = laporanViewModel
                                            )
                                        }
                                    }

                                    if (fullScreenImageUrl != null) {
                                        FullScreenImageScreen(base64Image = fullScreenImageUrl!!, onDismiss = { fullScreenImageUrl = null })
                                    }
                                } else {
                                    when (currentScreen) {
                                        "register" -> RegisterScreen(
                                            onNavigateToLogin = { currentScreen = screenHistory.removeAt(screenHistory.size - 1) },
                                            userViewModel = userViewModel
                                        )
                                        "forgot_password" -> ForgotPasswordScreen(
                                            onNavigateBack = { currentScreen = screenHistory.removeAt(screenHistory.size - 1) },
                                            userViewModel = userViewModel
                                        )
                                        else -> LoginScreen(
                                            onNavigateToRegister = { 
                                                screenHistory.add(currentScreen)
                                                currentScreen = "register" 
                                            },
                                            onNavigateToForgot = { 
                                                screenHistory.add(currentScreen)
                                                currentScreen = "forgot_password" 
                                            },
                                            userViewModel = userViewModel
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        _navIntent.value = intent
    }
}
