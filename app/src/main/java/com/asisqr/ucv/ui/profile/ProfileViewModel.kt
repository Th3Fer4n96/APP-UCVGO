package com.asisqr.ucv.ui.profile

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.exifinterface.media.ExifInterface
import com.asisqr.ucv.data.remote.ProfileDto
import com.asisqr.ucv.data.remote.StudentDto
import com.asisqr.ucv.data.repository.AuthRepository
import com.asisqr.ucv.data.repository.StudentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object AvatarCache {
    var cachedUpdatedAt: String? = null
    var cachedBitmap: Bitmap? = null
}

data class ProfileUiState(
    val isLoading: Boolean = true,
    val profile: ProfileDto? = null,
    val student: StudentDto? = null,
    val careerName: String? = null,
    val facultyName: String? = null,
    val avatarBitmap: Bitmap? = null,
    val showAvatarConsentDialog: Boolean = false,
    val avatarConsentAccepted: Boolean = false,
    val pendingImageBytes: ByteArray? = null,
    val isUploadingAvatar: Boolean = false,
    val avatarMessage: String? = null,
    val showLogoutConfirmation: Boolean = false,
    val isLoggedOut: Boolean = false,
    val errorMessage: String? = null
)

class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val studentRepository = StudentRepository(application)
    private val authRepository = AuthRepository(application)

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadProfileData()
    }

    fun loadProfileData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val profile = studentRepository.getProfile()
                val (student, career, faculty) = studentRepository.getStudentInfo()

                var avatarBmp: Bitmap? = null
                if (profile != null && !profile.id.isBlank()) {
                    avatarBmp = studentRepository.getAvatarBitmap(profile.id, profile.avatarUpdatedAt)
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        profile = profile,
                        student = student,
                        careerName = career,
                        facultyName = faculty,
                        avatarBitmap = avatarBmp
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Error al cargar el perfil"
                    )
                }
            }
        }
    }

    fun processSelectedImage(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val inputStream = context.contentResolver.openInputStream(uri) ?: return@launch
                val bytes = inputStream.readBytes()
                inputStream.close()

                val tempFile = File(context.cacheDir, "temp_avatar_${System.currentTimeMillis()}.jpg")
                val fos = FileOutputStream(tempFile)
                fos.write(bytes)
                fos.close()

                val rotatedBmp = rotateAndProcessBitmap(context, Uri.fromFile(tempFile))
                tempFile.delete()

                if (rotatedBmp != null) {
                    val jpegBytes = compressToMax150Kb(rotatedBmp)
                    if (!hasConsentAccepted()) {
                        _uiState.update {
                            it.copy(
                                pendingImageBytes = jpegBytes,
                                showAvatarConsentDialog = true,
                                avatarConsentAccepted = false
                            )
                        }
                    } else {
                        uploadAvatarBytes(jpegBytes)
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(avatarMessage = "No se pudo procesar la imagen") }
            }
        }
    }

    fun processBitmapFromCamera(context: Context, bitmap: Bitmap) {
        viewModelScope.launch {
            try {
                val squared = cropCenterSquare(bitmap)
                val resized = Bitmap.createScaledBitmap(squared, 256, 256, true)
                val jpegBytes = compressToMax150Kb(resized)

                if (!hasConsentAccepted()) {
                    _uiState.update {
                        it.copy(
                            pendingImageBytes = jpegBytes,
                            showAvatarConsentDialog = true,
                            avatarConsentAccepted = false
                        )
                    }
                } else {
                    uploadAvatarBytes(jpegBytes)
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(avatarMessage = "No se pudo procesar la imagen") }
            }
        }
    }

    fun setAvatarConsent(accepted: Boolean) {
        _uiState.update { it.copy(avatarConsentAccepted = accepted) }
    }

    fun confirmUploadAfterConsent() {
        val bytes = _uiState.value.pendingImageBytes
        _uiState.update { it.copy(showAvatarConsentDialog = false, pendingImageBytes = null) }
        setConsentAccepted()
        if (bytes != null) {
            uploadAvatarBytes(bytes)
        }
    }

    fun dismissConsentDialog() {
        _uiState.update { it.copy(showAvatarConsentDialog = false, pendingImageBytes = null) }
    }

    private fun hasConsentAccepted(): Boolean {
        val prefs = getApplication<Application>().getSharedPreferences("avatar_prefs", Context.MODE_PRIVATE)
        return prefs.getBoolean("consent_accepted", false)
    }

    private fun setConsentAccepted() {
        val prefs = getApplication<Application>().getSharedPreferences("avatar_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("consent_accepted", true).apply()
    }

    private fun uploadAvatarBytes(jpegBytes: ByteArray) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingAvatar = true, avatarMessage = null) }
            try {
                val userId = authRepository.getUserId()
                if (userId != null) {
                    val success = studentRepository.uploadAvatar(userId, jpegBytes)
                    if (success) {
                        AvatarCache.cachedUpdatedAt = null
                        AvatarCache.cachedBitmap = null
                        _uiState.update { it.copy(isUploadingAvatar = false, avatarMessage = "Foto actualizada") }
                        loadProfileData()
                    } else {
                        _uiState.update { it.copy(isUploadingAvatar = false, avatarMessage = "No se pudo subir la foto") }
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isUploadingAvatar = false,
                        avatarMessage = e.localizedMessage ?: "No se pudo subir la foto"
                    )
                }
            }
        }
    }

    fun removeAvatar() {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingAvatar = true, avatarMessage = null) }
            try {
                val userId = authRepository.getUserId()
                if (userId != null) {
                    val success = studentRepository.removeAvatar(userId)
                    if (success) {
                        AvatarCache.cachedUpdatedAt = null
                        AvatarCache.cachedBitmap = null
                        _uiState.update { it.copy(isUploadingAvatar = false, avatarMessage = "Foto quitada", avatarBitmap = null) }
                        loadProfileData()
                    } else {
                        _uiState.update { it.copy(isUploadingAvatar = false, avatarMessage = "No se pudo quitar la foto") }
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isUploadingAvatar = false,
                        avatarMessage = "No se pudo quitar la foto"
                    )
                }
            }
        }
    }

    private fun rotateAndProcessBitmap(context: Context, uri: Uri): Bitmap? {
        try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val bytes = inputStream.readBytes()
            inputStream.close()

            val tempFile = File(context.cacheDir, "exif_temp_${System.currentTimeMillis()}.jpg")
            val fos = FileOutputStream(tempFile)
            fos.write(bytes)
            fos.close()

            val exif = ExifInterface(tempFile.absolutePath)
            val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            tempFile.delete()

            val originalBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            }

            val rotated = if (!matrix.isIdentity) {
                Bitmap.createBitmap(originalBitmap, 0, 0, originalBitmap.width, originalBitmap.height, matrix, true)
            } else {
                originalBitmap
            }

            val squared = cropCenterSquare(rotated)
            return Bitmap.createScaledBitmap(squared, 256, 256, true)
        } catch (e: Exception) {
            return null
        }
    }

    private fun cropCenterSquare(bitmap: Bitmap): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val dim = minOf(width, height)
        val x = (width - dim) / 2
        val y = (height - dim) / 2
        return Bitmap.createBitmap(bitmap, x, y, dim, dim)
    }

    private fun compressToMax150Kb(bitmap: Bitmap): ByteArray {
        var quality = 80
        var stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
        var bytes = stream.toByteArray()
        while (bytes.size > 150 * 1024 && quality > 10) {
            quality -= 10
            stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
            bytes = stream.toByteArray()
        }
        return bytes
    }

    fun clearAvatarMessage() {
        _uiState.update { it.copy(avatarMessage = null) }
    }

    fun showLogoutDialog(show: Boolean) {
        _uiState.update { it.copy(showLogoutConfirmation = show) }
    }

    fun logout() {
        viewModelScope.launch {
            try {
                authRepository.logout()
            } catch (e: Exception) {}
            _uiState.update { it.copy(showLogoutConfirmation = false, isLoggedOut = true) }
        }
    }
}
