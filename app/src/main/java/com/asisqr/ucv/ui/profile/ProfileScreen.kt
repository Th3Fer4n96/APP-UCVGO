package com.asisqr.ucv.ui.profile

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.asisqr.ucv.R
import com.asisqr.ucv.ui.common.AvatarImage
import com.asisqr.ucv.ui.theme.DarkBlue
import com.asisqr.ucv.ui.theme.TextDetail
import com.asisqr.ucv.ui.theme.UcvBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onLoggedOut: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()

    var showPhotoOptionsDialog by remember { mutableStateOf(false) }
    val areNotificationsEnabled = remember { NotificationManagerCompat.from(context).areNotificationsEnabled() }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.processSelectedImage(context, uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            viewModel.processBitmapFromCamera(context, bitmap)
        }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            cameraLauncher.launch(null)
        }
    }

    LaunchedEffect(state.isLoggedOut) {
        if (state.isLoggedOut) {
            onLoggedOut()
        }
    }

    LaunchedEffect(state.avatarMessage) {
        if (state.avatarMessage != null) {
            kotlinx.coroutines.delay(3000L)
            viewModel.clearAvatarMessage()
        }
    }

    // Logout Confirmation Dialog
    if (state.showLogoutConfirmation) {
        AlertDialog(
            onDismissRequest = { viewModel.showLogoutDialog(false) },
            title = { Text("¿Cerrar sesión?", color = DarkBlue, fontWeight = FontWeight.Bold) },
            text = { Text("¿Estás seguro de que deseas cerrar sesión?", color = TextDetail) },
            confirmButton = {
                Button(
                    onClick = { viewModel.logout() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC8102E)),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("Cerrar sesión", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.showLogoutDialog(false) }) {
                    Text("Cancelar", color = DarkBlue)
                }
            }
        )
    }

    // Consent Dialog
    if (state.showAvatarConsentDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissConsentDialog() },
            title = { Text("Consentimiento de Foto de Perfil", color = DarkBlue, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Tu foto la verán el administrador y los profesores de tus cursos.", color = TextDetail)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = state.avatarConsentAccepted,
                            onCheckedChange = { viewModel.setAvatarConsent(it) }
                        )
                        Text("Acepto los términos de visualización de mi foto.", color = TextDetail)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmUploadAfterConsent() },
                    enabled = state.avatarConsentAccepted,
                    colors = ButtonDefaults.buttonColors(containerColor = UcvBlue),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("Continuar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissConsentDialog() }) {
                    Text("Cancelar", color = DarkBlue)
                }
            }
        )
    }

    // Photo options dialog
    if (showPhotoOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoOptionsDialog = false },
            title = { Text("Actualizar foto de perfil", color = DarkBlue, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            showPhotoOptionsDialog = false
                            if (hasCameraPermission) {
                                cameraLauncher.launch(null)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = UcvBlue),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Tomar foto", color = Color.White)
                    }
                    Button(
                        onClick = {
                            showPhotoOptionsDialog = false
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = UcvBlue),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Elegir de la galería", color = Color.White)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPhotoOptionsDialog = false }) {
                    Text("Cancelar", color = DarkBlue)
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White)
                                .padding(2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ucvgo_logo),
                                contentDescription = "Logo de UCVGO",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Text("Perfil de Alumno", color = Color.White, fontWeight = FontWeight.Bold)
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
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp)
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Avatar Section using AvatarImage component
                    AvatarImage(
                        userId = state.profile?.id,
                        avatarUpdatedAt = state.profile?.avatarUpdatedAt,
                        firstNames = state.profile?.firstNames,
                        lastNames = state.profile?.lastNames,
                        size = 110.dp
                    )

                    if (state.isUploadingAvatar) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = UcvBlue)
                    }

                    if (!state.avatarMessage.isNullOrBlank()) {
                        Text(
                            text = state.avatarMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.avatarMessage == "Foto actualizada" || state.avatarMessage == "Foto quitada") Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { showPhotoOptionsDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = UcvBlue),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text("Cambiar foto", color = Color.White)
                        }

                        if (!state.profile?.avatarUpdatedAt.isNullOrBlank() || state.avatarBitmap != null) {
                            OutlinedButton(
                                onClick = { viewModel.removeAvatar() },
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text("Quitar foto", color = DarkBlue)
                            }
                        }
                    }

                    if (!areNotificationsEnabled) {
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
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Notificaciones desactivadas",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold
                                )
                                Button(
                                    onClick = {
                                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        }
                                        context.startActivity(intent)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = UcvBlue),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text("Activar", color = Color.White)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // User Details Card
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(),
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val firstName = state.profile?.firstNames?.takeIf { it.isNotBlank() }
                            val lastName = state.profile?.lastNames?.takeIf { it.isNotBlank() }
                            val fullName = listOfNotNull(firstName, lastName).joinToString(" ").ifBlank { null }
                            if (fullName != null) {
                                Text(
                                    text = fullName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkBlue
                                )
                            }

                            state.profile?.code?.takeIf { it.isNotBlank() }?.let {
                                Text(text = "Código: $it", color = TextDetail, style = MaterialTheme.typography.bodyMedium)
                            }
                            state.profile?.email?.takeIf { it.isNotBlank() }?.let {
                                Text(text = "Correo: $it", color = TextDetail, style = MaterialTheme.typography.bodyMedium)
                            }
                            state.student?.cycle?.let {
                                Text(text = "Ciclo: $it", color = TextDetail, style = MaterialTheme.typography.bodyMedium)
                            }

                            val careerDisplay = state.profile?.career?.name ?: state.careerName?.takeIf { it.isNotBlank() } ?: "Sin carrera asignada"
                            Text(text = "Carrera: $careerDisplay", color = TextDetail, style = MaterialTheme.typography.bodyMedium)

                            state.facultyName?.takeIf { it.isNotBlank() }?.let {
                                Text(text = "Facultad: $it", color = TextDetail, style = MaterialTheme.typography.bodyMedium)
                            }
                            state.student?.status?.takeIf { it.isNotBlank() }?.let {
                                Text(text = "Estado: $it", color = TextDetail, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { viewModel.showLogoutDialog(true) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC8102E)),
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cerrar sesión", color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    // Extra bottom padding / spacing for navigation bar safety
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }
}
