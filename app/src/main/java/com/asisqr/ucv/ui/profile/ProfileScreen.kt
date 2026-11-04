package com.asisqr.ucv.ui.profile

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.asisqr.ucv.R
import com.asisqr.ucv.ui.theme.DarkBlue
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
            title = { Text("¿Cerrar sesión?") },
            text = { Text("¿Estás seguro de que deseas cerrar sesión?") },
            confirmButton = {
                Button(
                    onClick = { viewModel.logout() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC8102E))
                ) {
                    Text("Cerrar sesión", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.showLogoutDialog(false) }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Consent Dialog
    if (state.showAvatarConsentDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissConsentDialog() },
            title = { Text("Consentimiento de Foto de Perfil") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Tu foto la verán el administrador y los profesores de tus cursos.")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = state.avatarConsentAccepted,
                            onCheckedChange = { viewModel.setAvatarConsent(it) }
                        )
                        Text("Acepto los términos de visualización de mi foto.")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmUploadAfterConsent() },
                    enabled = state.avatarConsentAccepted,
                    colors = ButtonDefaults.buttonColors(containerColor = UcvBlue)
                ) {
                    Text("Continuar")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissConsentDialog() }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Photo options dialog
    if (showPhotoOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoOptionsDialog = false },
            title = { Text("Actualizar foto de perfil") },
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
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Elegir de la galería", color = Color.White)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPhotoOptionsDialog = false }) {
                    Text("Cancelar")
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
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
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
                    // Avatar Section
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .clip(CircleShape)
                            .background(DarkBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = state.avatarBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Foto de perfil",
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            val initials = getInitials(state.profile?.firstNames, state.profile?.lastNames)
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (state.isUploadingAvatar) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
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
                            colors = ButtonDefaults.buttonColors(containerColor = UcvBlue)
                        ) {
                            Text("Cambiar foto", color = Color.White)
                        }

                        if (!state.profile?.avatarUpdatedAt.isNullOrBlank() || state.avatarBitmap != null) {
                            OutlinedButton(
                                onClick = { viewModel.removeAvatar() }
                            ) {
                                Text("Quitar foto")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // User Details Card
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                Text(text = "Código: $it")
                            }
                            state.profile?.email?.takeIf { it.isNotBlank() }?.let {
                                Text(text = "Correo: $it")
                            }
                            state.student?.cycle?.let {
                                Text(text = "Ciclo: $it")
                            }
                            state.careerName?.takeIf { it.isNotBlank() }?.let {
                                Text(text = "Carrera: $it")
                            }
                            state.facultyName?.takeIf { it.isNotBlank() }?.let {
                                Text(text = "Facultad: $it")
                            }
                            state.student?.status?.takeIf { it.isNotBlank() }?.let {
                                Text(text = "Estado: $it")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { viewModel.showLogoutDialog(true) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC8102E)),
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

private fun getInitials(firstNames: String?, lastNames: String?): String {
    val f = firstNames?.trim()?.take(1)?.uppercase() ?: ""
    val l = lastNames?.trim()?.take(1)?.uppercase() ?: ""
    val res = "$f$l"
    return if (res.isNotBlank()) res else "U"
}
