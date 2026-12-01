package com.asisqr.ucv.ui.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.asisqr.ucv.ui.theme.DarkBlue
import com.asisqr.ucv.ui.theme.UcvBlue
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationDetailScreen(
    notificationId: String,
    viewModel: NotificationsViewModel,
    onBack: () -> Unit,
    onNavigateToCourseDetail: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val item = state.items.find { it.dto.id == notificationId }
    val notif = item?.dto

    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(notificationId) {
        if (notif != null && notif.readAt == null) {
            viewModel.markRead(notif.id)
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Eliminar notificación") },
            text = { Text("¿Estás seguro de que deseas eliminar esta notificación?") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        if (notif != null) {
                            viewModel.deleteNotification(notif.id)
                            onBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC8102E))
                ) {
                    Text("Eliminar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle de Notificación", color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar", tint = Color.White)
                    }
                },
                actions = {
                    if (notif != null) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = Color.White)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkBlue)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFF7F3EE))
        ) {
            if (notif == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Notificación no encontrada", style = MaterialTheme.typography.bodyLarge, color = Color(0xFF6B6865))
                }
            } else {
                val isRisk = notif.kind == "riesgo_asistencia"
                val iconVector = if (isRisk) Icons.Default.Warning else Icons.Default.Notifications
                val iconTint = if (isRisk) Color(0xFFC8102E) else UcvBlue

                val formattedDate = try {
                    val parsed = OffsetDateTime.parse(notif.createdAt)
                    val zoned = parsed.atZoneSameInstant(ZoneId.of("America/Lima"))
                    zoned.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                } catch (e: Exception) {
                    notif.createdAt.take(16).replace("T", " ")
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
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
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(iconTint.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = iconVector,
                                            contentDescription = null,
                                            tint = iconTint,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = if (isRisk) "Riesgo de Inasistencia" else "Notificación General",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = iconTint,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = formattedDate,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF6B6865)
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (notif.readAt != null) Color(0xFFEFEBE9) else Color(0xFFFDEDEC)
                                ) {
                                    Text(
                                        text = if (notif.readAt != null) "Leída" else "No leída",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (notif.readAt != null) Color(0xFF6B6865) else Color(0xFFC8102E),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            HorizontalDivider(color = Color(0xFFEFEBE9))

                            Text(
                                text = notif.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DarkBlue
                            )

                            if (!item.courseName.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = UcvBlue.copy(alpha = 0.1f)
                                ) {
                                    Text(
                                        text = "Curso: ${item.courseName}",
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DarkBlue,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Text(
                                text = notif.body,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (notif.refType == "section" && !notif.refId.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = { onNavigateToCourseDetail(notif.refId!!) },
                                    colors = ButtonDefaults.buttonColors(containerColor = UcvBlue),
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Ver detalle del curso", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (notif.readAt != null) {
                                    viewModel.markUnread(notif.id)
                                } else {
                                    viewModel.markRead(notif.id)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text(if (notif.readAt != null) "Marcar como no leída" else "Marcar como leída")
                        }

                        Button(
                            onClick = { showDeleteDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC8102E)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text("Eliminar", color = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(48.dp))
                }
            }
        }
    }
}
