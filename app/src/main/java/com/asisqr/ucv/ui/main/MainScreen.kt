package com.asisqr.ucv.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.asisqr.ucv.ui.attendance.AttendanceScreen
import com.asisqr.ucv.ui.attendance.AttendanceViewModel
import com.asisqr.ucv.ui.courses.CoursesScreen
import com.asisqr.ucv.ui.courses.CoursesViewModel
import com.asisqr.ucv.ui.home.HomeScreen
import com.asisqr.ucv.ui.home.HomeViewModel
import com.asisqr.ucv.ui.profile.ProfileScreen
import com.asisqr.ucv.ui.profile.ProfileViewModel
import com.asisqr.ucv.ui.qr.QrScannerScreen
import com.asisqr.ucv.ui.qr.QrScannerViewModel
import com.asisqr.ucv.ui.schedule.ScheduleScreen
import com.asisqr.ucv.ui.schedule.ScheduleViewModel
import com.asisqr.ucv.ui.theme.DarkBlue
import com.asisqr.ucv.ui.theme.UcvBlue

sealed class BottomNavTab(val route: String, val title: String, val icon: ImageVector) {
    object Home : BottomNavTab("home", "Inicio", Icons.Default.Home)
    object Courses : BottomNavTab("courses", "Cursos", Icons.Default.Book)
    object Schedule : BottomNavTab("schedule", "Horario", Icons.Default.DateRange)
    object Attendance : BottomNavTab("attendance", "Asistencia", Icons.AutoMirrored.Filled.Assignment)
    object Profile : BottomNavTab("profile", "Perfil", Icons.Default.Person)
}

@Composable
fun MainScreen(
    onNavigateToCourseDetail: (String) -> Unit,
    onNavigateToNotifications: () -> Unit,
    onLoggedOut: () -> Unit,
    initialOpenQr: Boolean = false
) {
    var selectedTab by remember { mutableStateOf<BottomNavTab>(BottomNavTab.Home) }
    var showQrScanner by remember { mutableStateOf(initialOpenQr) }

    val tabs = listOf(
        BottomNavTab.Home,
        BottomNavTab.Courses,
        BottomNavTab.Schedule,
        BottomNavTab.Attendance,
        BottomNavTab.Profile
    )

    if (showQrScanner) {
        val qrScannerViewModel: QrScannerViewModel = viewModel()
        QrScannerScreen(
            viewModel = qrScannerViewModel,
            onBack = { showQrScanner = false }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F3EE))
    ) {
        // Content with bottom padding so floating bar doesn't hide anything
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 90.dp)
        ) {
            when (selectedTab) {
                BottomNavTab.Home -> {
                    val homeViewModel: HomeViewModel = viewModel()
                    HomeScreen(
                        viewModel = homeViewModel,
                        onNavigateToSchedule = { selectedTab = BottomNavTab.Schedule },
                        onNavigateToCourses = { selectedTab = BottomNavTab.Courses },
                        onNavigateToNotifications = onNavigateToNotifications,
                        onOpenQrScanner = { showQrScanner = true }
                    )
                }
                BottomNavTab.Courses -> {
                    val coursesViewModel: CoursesViewModel = viewModel()
                    CoursesScreen(
                        viewModel = coursesViewModel,
                        onNavigateToCourseDetail = onNavigateToCourseDetail
                    )
                }
                BottomNavTab.Schedule -> {
                    val scheduleViewModel: ScheduleViewModel = viewModel()
                    ScheduleScreen(
                        viewModel = scheduleViewModel,
                        onNavigateToCourseDetail = onNavigateToCourseDetail
                    )
                }
                BottomNavTab.Attendance -> {
                    val attendanceViewModel: AttendanceViewModel = viewModel()
                    AttendanceScreen(viewModel = attendanceViewModel)
                }
                BottomNavTab.Profile -> {
                    val profileViewModel: ProfileViewModel = viewModel()
                    ProfileScreen(
                        viewModel = profileViewModel,
                        onLoggedOut = onLoggedOut
                    )
                }
            }
        }

        // Floating Pill Bottom Navigation Bar
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .navigationBarsPadding()
                .shadow(8.dp, RoundedCornerShape(32.dp)),
            shape = RoundedCornerShape(32.dp),
            color = Color(0xE6FFFFFF)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val isSelected = selectedTab == tab
                    if (isSelected) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = DarkBlue,
                            modifier = Modifier.clickable { selectedTab = tab }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.title,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = tab.title,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(24.dp))
                                .clickable { selectedTab = tab }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.title,
                                    tint = Color(0xFF6B6865),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = tab.title,
                                    color = Color(0xFF6B6865),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
