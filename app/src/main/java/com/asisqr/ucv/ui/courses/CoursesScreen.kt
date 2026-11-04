package com.asisqr.ucv.ui.courses

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.asisqr.ucv.ui.theme.DarkBlue
import com.asisqr.ucv.ui.theme.UcvBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoursesScreen(
    viewModel: CoursesViewModel,
    onNavigateToCourseDetail: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    val cardGradients = listOf(
        listOf(Color(0xFFFF6B5E), Color(0xFF8E0B1E)), // 1. Red
        listOf(Color(0xFFA78BFA), Color(0xFF3B2A9B)), // 2. Violet
        listOf(Color(0xFF5AD4F2), Color(0xFF0B4F8A)), // 3. Turquoise
        listOf(Color(0xFFF6A15F), Color(0xFFC2531B)), // 4. Orange
        listOf(Color(0xFF4B8FE0), Color(0xFF0B2A5B))  // 5. Blue
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F3EE))
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        if (state.isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = UcvBlue)
        } else if (state.errorMessage != null) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(text = state.errorMessage!!, color = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { viewModel.loadCourses() }, colors = ButtonDefaults.buttonColors(containerColor = UcvBlue)) {
                    Text("Reintentar")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 90.dp),
                verticalArrangement = Arrangement.spacedBy((-16).dp) // Slight deck overlap of ~24dp
            ) {
                // Header Row
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Periodo ${state.periodName ?: "PRE-202602"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF6B6865),
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Mis cursos",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkBlue
                                )
                            }

                            // Count badge card
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White,
                                shadowElevation = 2.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${state.courses.size}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = DarkBlue
                                    )
                                    Text(
                                        text = "cursos",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF6B6865)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Search Bar
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = { viewModel.setSearchQuery(it) },
                            placeholder = { Text("Buscar curso o docente", color = Color(0xFF9E9A95)) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF9E9A95)) },
                            shape = RoundedCornerShape(28.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                disabledContainerColor = Color.White,
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(2.dp, RoundedCornerShape(28.dp))
                        )
                    }
                }

                if (state.courses.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val emptyMsg = if (state.searchQuery.isNotBlank()) {
                                "No encontramos cursos con esa búsqueda"
                            } else {
                                "Todavía no tienes cursos matriculados"
                            }
                            Text(
                                text = emptyMsg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF6B6865),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    itemsIndexed(state.courses) { index, item ->
                        val course = item.enrollment.sections?.courseOfferings?.courses
                        val period = item.enrollment.sections?.courseOfferings?.periods
                        val teacher = item.teacherName
                        val gradientColors = cardGradients[index % cardGradients.size]
                        val courseNumberStr = String.format("%02d", index + 1)
                        val courseCode = course?.code ?: ""

                        val periodStatus = period?.status?.lowercase() ?: "activo"
                        val statusText = when (periodStatus) {
                            "activo" -> "En curso"
                            "planificado" -> "Por iniciar"
                            "finalizado" -> "Finalizado"
                            else -> "En curso"
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(index.toFloat())
                                .shadow(8.dp, RoundedCornerShape(32.dp))
                                .clickable { onNavigateToCourseDetail(item.enrollment.sectionId) },
                            shape = RoundedCornerShape(32.dp),
                            color = Color.Transparent
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(brush = Brush.linearGradient(colors = gradientColors))
                                    .padding(24.dp)
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "CURSO $courseNumberStr · $courseCode",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.85f),
                                            letterSpacing = 1.2.sp
                                        )

                                        // Arrow forward button
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.25f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = "Ver detalle",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = course?.name ?: "Curso",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (teacher != null) {
                                            val tName = "${teacher.firstNames} ${teacher.lastNames}"
                                            val tInitials = getInitials(teacher.firstNames, teacher.lastNames)
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.White.copy(alpha = 0.3f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = tInitials,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Text(
                                                    text = tName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = Color.White.copy(alpha = 0.95f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = "Sin docente asignado",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Color.White.copy(alpha = 0.8f)
                                            )
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = Color.White
                                        ) {
                                            Text(
                                                text = statusText,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DarkBlue,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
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

private fun getInitials(firstNames: String?, lastNames: String?): String {
    val f = firstNames?.trim()?.take(1)?.uppercase() ?: ""
    val l = lastNames?.trim()?.take(1)?.uppercase() ?: ""
    val res = "$f$l"
    return if (res.isNotBlank()) res else "U"
}
