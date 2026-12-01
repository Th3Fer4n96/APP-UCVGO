package com.asisqr.ucv.ui.course

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.asisqr.ucv.ui.theme.DarkBlue
import com.asisqr.ucv.ui.theme.UcvBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseDetailScreen(
    viewModel: CourseDetailViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle de Asignatura", color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar", tint = Color.White)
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
            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = UcvBlue)
            } else if (state.errorMessage != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(text = state.errorMessage!!, color = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { viewModel.loadCourseDetail() }, colors = ButtonDefaults.buttonColors(containerColor = UcvBlue)) {
                        Text("Reintentar")
                    }
                }
            } else {
                val enrollment = state.enrollment
                val course = enrollment?.sections?.courseOfferings?.courses
                val period = enrollment?.sections?.courseOfferings?.periods
                val section = enrollment?.sections

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(28.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = course?.name ?: "Curso",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkBlue
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = "Código: ${course?.code ?: "-"}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF374151))
                                Text(text = "Créditos: ${course?.credits?.toString() ?: "No especificados"}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF374151))
                                Text(text = "Sección: ${section?.name ?: "-"}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF374151))
                                Text(text = "Cupos: ${section?.capacity?.toString() ?: "Sin límite"}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF374151))
                                Text(text = "Periodo: ${period?.name ?: "-"}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF374151))
                                Text(text = "Docente: ${state.teacherName ?: "Por asignar"}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF374151))
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Horarios",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DarkBlue
                        )
                    }

                    if (state.schedules.isEmpty()) {
                        item {
                            Text(text = "No hay horarios registrados", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF4B5563))
                        }
                    } else {
                        items(state.schedules) { schedule ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(28.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    val dayName = when (schedule.weekday) {
                                        1 -> "Lunes"
                                        2 -> "Martes"
                                        3 -> "Miércoles"
                                        4 -> "Jueves"
                                        5 -> "Viernes"
                                        6 -> "Sábado"
                                        7 -> "Domingo"
                                        else -> "Día ${schedule.weekday}"
                                    }
                                    Text(text = "$dayName: ${schedule.startsAt} - ${schedule.endsAt}", fontWeight = FontWeight.Bold, color = UcvBlue)
                                    val roomText = if (!schedule.room.isNullOrBlank()) schedule.room else "Sin aula asignada"
                                    Text(text = "Aula: $roomText", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF374151))
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Historial de Asistencia en este Curso",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DarkBlue
                        )
                    }

                    if (state.attendanceRecords.isEmpty()) {
                        item {
                            Text(text = "Todavía no hay registros de asistencia en esta asignatura", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF4B5563))
                        }
                    } else {
                        items(state.attendanceRecords) { record ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(28.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    val session = record.classSessions
                                    Text(text = "Fecha: ${session?.sessionDate ?: "-"}", fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                                    val topicText = if (!session?.topic.isNullOrBlank()) session.topic else "Sin tema asignado"
                                    Text(text = "Tema: $topicText", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF374151))
                                    val statusText = when (record.status.lowercase()) {
                                        "presente" -> "Presente"
                                        "tardanza" -> "Tardanza"
                                        "falta" -> "Falta"
                                        "justificado" -> "Justificado"
                                        else -> record.status
                                    }
                                    val statusColor = when (record.status.lowercase()) {
                                        "presente" -> Color(0xFF2E7D32)
                                        "tardanza" -> Color(0xFFED6C02)
                                        "falta" -> Color(0xFFC8102E)
                                        else -> UcvBlue
                                    }
                                    Text(text = "Estado: $statusText", fontWeight = FontWeight.Bold, color = statusColor)
                                    Text(text = "Método: ${record.method}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF4B5563))
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(48.dp))
                    }
                }
            }
        }
    }
}
