package com.asisqr.ucv.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.asisqr.ucv.ui.notifications.NotificationsViewModel
import com.asisqr.ucv.ui.theme.DarkBlue
import com.asisqr.ucv.ui.theme.UcvBlue
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToSchedule: () -> Unit,
    onNavigateToCourses: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onOpenQrScanner: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val notifVm: NotificationsViewModel = viewModel()
    val notifState by notifVm.uiState.collectAsState()
    val unreadCount = notifState.unreadCount

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                notifVm.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        notifVm.refresh()
    }

    var showBlockedDialog by remember { mutableStateOf<String?>(null) }

    val zoneId = ZoneId.of("America/Lima")
    val today = LocalDate.now(zoneId)
    val currentTime = LocalTime.now(zoneId)

    val hour = currentTime.hour
    val greeting = when (hour) {
        in 0..11 -> "Buenos días"
        in 12..18 -> "Buenas tardes"
        else -> "Buenas noches"
    }

    val firstName = uiState.profile?.firstNames?.split(" ")?.firstOrNull() ?: "Alumno"
    val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale("es", "ES"))
    val monthYearText = today.format(monthYearFormatter).replaceFirstChar { it.uppercase() }

    val selectedDate = uiState.selectedDate
    val isToday = selectedDate == today

    val dateFormatter = DateTimeFormatter.ofPattern("EEEE d", Locale("es", "ES"))
    val selectedDateTitle = if (isToday) {
        "Hoy, ${today.format(DateTimeFormatter.ofPattern("d 'de' MMMM", Locale("es", "ES")))}"
    } else {
        selectedDate.format(dateFormatter).replaceFirstChar { it.uppercase() }
    }

    val dayClasses = uiState.dayClasses
    val hasEnrollments = uiState.enrollments.isNotEmpty()

    var cardStatusLabel = "DÍA LIBRE"
    var cardTitle = "No tienes clases programadas"
    var cardSubtitle = "${selectedDate.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale("es", "ES")))} · Aprovecha para repasar tus cursos."
    var showVerCursosButton = true

    if (!hasEnrollments && !uiState.isLoading) {
        cardStatusLabel = "SIN MATRÍCULA"
        cardTitle = "Todavía no tienes cursos"
        cardSubtitle = "Pide al administrador que te matricule."
        showVerCursosButton = false
    } else if (dayClasses.isNotEmpty()) {
        if (isToday) {
            val openSession = dayClasses.find { it.session?.status == "abierta" }
            val inProgressClass = dayClasses.find {
                try {
                    val start = LocalTime.parse(it.schedule.startsAt.take(5))
                    val end = LocalTime.parse(it.schedule.endsAt.take(5))
                    currentTime in start..end
                } catch (e: Exception) { false }
            }
            val upcomingClass = dayClasses.find {
                try {
                    val start = LocalTime.parse(it.schedule.startsAt.take(5))
                    currentTime.isBefore(start)
                } catch (e: Exception) { false }
            }

            if (openSession != null) {
                cardStatusLabel = "ASISTENCIA ABIERTA"
                cardTitle = openSession.courseName
                cardSubtitle = "Inicio: ${openSession.schedule.startsAt.take(5)} - Fin: ${openSession.schedule.endsAt.take(5)} | ${openSession.schedule.kind.replaceFirstChar { it.uppercase() }}"
                showVerCursosButton = false
            } else if (inProgressClass != null) {
                cardStatusLabel = "EN CURSO"
                cardTitle = inProgressClass.courseName
                cardSubtitle = "${inProgressClass.schedule.startsAt.take(5)} - ${inProgressClass.schedule.endsAt.take(5)} | ${inProgressClass.schedule.kind.replaceFirstChar { it.uppercase() }} · ${inProgressClass.schedule.room ?: "Aula virtual"}"
                showVerCursosButton = false
            } else if (upcomingClass != null) {
                cardStatusLabel = "PRÓXIMA CLASE"
                cardTitle = upcomingClass.courseName
                cardSubtitle = "${upcomingClass.schedule.startsAt.take(5)} - ${upcomingClass.schedule.endsAt.take(5)} | ${upcomingClass.schedule.kind.replaceFirstChar { it.uppercase() }} · ${upcomingClass.schedule.room ?: "Aula virtual"}"
                showVerCursosButton = false
            } else {
                cardStatusLabel = "YA TERMINASTE POR HOY"
                cardTitle = "¡Buen trabajo!"
                cardSubtitle = "Todas las clases de hoy ya finalizaron."
                showVerCursosButton = false
            }
        } else {
            val first = dayClasses.first()
            cardStatusLabel = "PRÓXIMA CLASE"
            cardTitle = first.courseName
            cardSubtitle = "${first.schedule.startsAt.take(5)} - ${first.schedule.endsAt.take(5)} | ${first.schedule.kind.replaceFirstChar { it.uppercase() }} · ${first.schedule.room ?: "Aula virtual"}"
            showVerCursosButton = false
        }
    }

    if (showBlockedDialog != null) {
        AlertDialog(
            onDismissRequest = { showBlockedDialog = null },
            title = { Text("Acceso Inhabilitado", fontWeight = FontWeight.Bold, color = Color(0xFFC8102E)) },
            text = { Text(showBlockedDialog ?: "") },
            confirmButton = {
                Button(
                    onClick = { showBlockedDialog = null },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBlue)
                ) {
                    Text("Aceptar")
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F3EE))
    ) {
        if (uiState.isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = UcvBlue)
        } else if (uiState.errorMessage != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(text = uiState.errorMessage!!, color = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { viewModel.loadData() }, colors = ButtonDefaults.buttonColors(containerColor = UcvBlue)) {
                    Text("Reintentar")
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                // Header with vertical gradient dark blue
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF0B2A5B), Color(0xFF1A3A7A))
                            ),
                            shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
                        )
                        .padding(horizontal = 20.dp, vertical = 24.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape),
                                    shape = CircleShape,
                                    color = DarkBlue,
                                    border = androidx.compose.foundation.BorderStroke(2.dp, Color.White.copy(alpha = 0.8f))
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        val bmp = uiState.avatarBitmap
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Foto de perfil",
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            val initials = getInitials(uiState.profile?.firstNames, uiState.profile?.lastNames)
                                            Text(
                                                text = initials,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "$greeting,",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                    Text(
                                        text = firstName,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            IconButton(onClick = onNavigateToNotifications) {
                                BadgedBox(
                                    badge = {
                                        if (unreadCount > 0) {
                                            Badge(
                                                containerColor = Color(0xFFC8102E),
                                                contentColor = Color.White
                                            ) {
                                                Text(
                                                    text = if (unreadCount > 99) "99+" else "$unreadCount",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Notifications,
                                        contentDescription = "Notificaciones",
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = monthYearText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f),
                                fontWeight = FontWeight.Medium
                            )
                            if (!uiState.periodName.isNullOrBlank()) {
                                Text(
                                    text = "Periodo ${uiState.periodName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }

                        // 7-day Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            uiState.weekDays.forEach { date ->
                                val isSelected = date == selectedDate
                                val isDateToday = date == today
                                val dayAbbr = if (isDateToday) {
                                    "Hoy"
                                } else {
                                    date.format(DateTimeFormatter.ofPattern("EEE", Locale("es", "ES")))
                                        .replace(".", "")
                                        .take(3)
                                        .lowercase()
                                        .replaceFirstChar { it.uppercase() }
                                }
                                val dayNum = date.dayOfMonth.toString()
                                val desc = date.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale("es", "ES")))

                                Surface(
                                    modifier = Modifier
                                        .width(44.dp)
                                        .height(64.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .clickable { viewModel.selectDate(date) }
                                        .semantics { contentDescription = desc },
                                    shape = RoundedCornerShape(22.dp),
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.15f)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = dayAbbr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) Color(0xFF0B2A5B) else Color.White.copy(alpha = 0.8f),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Text(
                                            text = dayNum,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (isSelected) Color(0xFF0B2A5B) else Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Large Card & Smaller Circular QR Button Box (68.dp size, bottom padding = 58.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(8.dp, RoundedCornerShape(32.dp)),
                            shape = RoundedCornerShape(32.dp),
                            color = Color.Transparent
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        brush = Brush.linearGradient(
                                            colors = listOf(Color(0xFFE0524A), Color(0xFF8E0B1E))
                                        )
                                    )
                                    .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 58.dp)
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White.copy(alpha = 0.25f)
                                    ) {
                                        Text(
                                            text = cardStatusLabel,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Text(
                                        text = cardTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )

                                    Text(
                                        text = cardSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )

                                    if (showVerCursosButton) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Button(
                                            onClick = onNavigateToCourses,
                                            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                            shape = RoundedCornerShape(20.dp),
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "Ver mis cursos",
                                                color = Color(0xFF8E0B1E),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Circular QR Button (68.dp size -> radius = 34.dp, offset y = 34.dp)
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = 34.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .shadow(8.dp, CircleShape)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.3f))
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val redCourse = uiState.courseStatuses.find { it.status == CourseStatus.RED }
                            Surface(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .clickable {
                                        if (redCourse != null) {
                                            showBlockedDialog = "Tu acceso a la asistencia de este curso está inhabilitado por acumular tres faltas. Comunícate con el administrador de tu universidad para solicitar tu rehabilitación"
                                        } else {
                                            onOpenQrScanner()
                                        }
                                    }
                                    .semantics { contentDescription = "Marcar asistencia con código QR" },
                                shape = CircleShape,
                                color = DarkBlue
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.QrCodeScanner,
                                        contentDescription = "Marcar asistencia con código QR",
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "MARCAR ASISTENCIA",
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkBlue,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(46.dp))

                // ESTADO DE MIS CURSOS Section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "ESTADO DE MIS CURSOS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DarkBlue
                    )

                    if (uiState.courseStatuses.isEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(28.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "No hay cursos registrados.", color = Color(0xFF6B6865))
                            }
                        }
                    } else {
                        uiState.courseStatuses.forEach { statusInfo ->
                            val statusColor = when (statusInfo.status) {
                                CourseStatus.GREEN -> Color(0xFF2E7D32)
                                CourseStatus.YELLOW -> Color(0xFFEF6C00)
                                CourseStatus.RED -> Color(0xFFC8102E)
                            }
                            val statusText = when (statusInfo.status) {
                                CourseStatus.GREEN -> "HABILITADO"
                                CourseStatus.YELLOW -> "ADVERTENCIA"
                                CourseStatus.RED -> "INHABILITADO"
                            }

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(28.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = statusInfo.courseName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = DarkBlue,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = statusColor.copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = statusText,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = statusColor,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    if (statusInfo.sectionName.isNotBlank()) {
                                        Text(
                                            text = "Sección: ${statusInfo.sectionName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF6B6865)
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Text(
                                            text = "Faltas: ${statusInfo.faltas}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (statusInfo.faltas >= 3) Color(0xFFC8102E) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Asistencias: ${statusInfo.asistencias}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF2E7D32)
                                        )
                                    }

                                    if (statusInfo.message.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = statusInfo.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = statusColor,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Day Section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedDateTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DarkBlue
                        )
                        TextButton(onClick = onNavigateToCourses) {
                            Text(
                                text = "Mis cursos",
                                color = UcvBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (dayClasses.isEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(28.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WbSunny,
                                    contentDescription = null,
                                    tint = Color(0xFFEF6C00),
                                    modifier = Modifier.size(36.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Sin clases este día",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = DarkBlue
                                    )
                                    Text(
                                        text = "Disfruta de tu tiempo libre o aprovecha para repasar.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        dayClasses.forEach { info ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(28.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(6.dp)
                                            .height(110.dp)
                                            .background(
                                                when (info.attendanceStatus.lowercase()) {
                                                    "presente" -> Color(0xFF2E7D32)
                                                    "tardanza" -> Color(0xFFEF6C00)
                                                    "falta" -> Color(0xFFC8102E)
                                                    else -> UcvBlue
                                                }
                                            )
                                    )

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${info.schedule.startsAt.take(5)} - ${info.schedule.endsAt.take(5)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Bold
                                            )
                                            val isOpen = info.session?.status == "abierta"
                                            if (isOpen) {
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = Color(0xFFE8F5E9)
                                                ) {
                                                    Text(
                                                        text = "Asistencia abierta",
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color(0xFF2E7D32),
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = info.courseName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = DarkBlue
                                        )

                                        Text(
                                            text = "${info.schedule.kind.replaceFirstChar { it.uppercase() }} · ${info.schedule.room ?: "Aula virtual"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val (statusColor, statusText) = when (info.attendanceStatus.lowercase()) {
                                                "presente" -> Pair(Color(0xFF2E7D32), "Presente")
                                                "tardanza" -> Pair(Color(0xFFEF6C00), "Tardanza")
                                                "falta" -> Pair(Color(0xFFC8102E), "Falta")
                                                "justificado" -> Pair(DarkBlue, "Justificado")
                                                else -> Pair(Color.Gray, "Sin registrar")
                                            }
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = statusColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = statusText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = statusColor,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(48.dp))
            }
        }
    }
}

private fun getInitials(firstNames: String?, lastNames: String?): String {
    val f = firstNames?.trim()?.take(1)?.uppercase() ?: ""
    val l = lastNames?.trim()?.take(1)?.uppercase() ?: ""
    val res = "$f$l"
    return if (res.isNotBlank()) res else "U"
}
