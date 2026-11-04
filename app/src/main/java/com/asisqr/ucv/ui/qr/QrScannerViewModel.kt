package com.asisqr.ucv.ui.qr

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.asisqr.ucv.data.repository.StudentRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.contentOrNull

const val FILL_BY_PIECE_INDEX = false

data class QrResultState(
    val message: String,
    val type: ResultType,
    val trackingStatus: String? = null
)

enum class ResultType {
    PENDING, INFO, ERROR, SUCCESS, SUCCESS_LATE
}

data class V2GroupState(
    val sid: String,
    val g: Int,
    val pieces: MutableMap<Int, String> = mutableMapOf(),
    val firstSeenTimestamp: Long = System.currentTimeMillis()
)

data class QrScannerUiState(
    val isScanning: Boolean = true,
    val isSubmitting: Boolean = false,
    val resultState: QrResultState? = null,
    val isTorchOn: Boolean = false,
    val filledPieces: Set<Int> = emptySet()
)

class QrScannerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = StudentRepository(application)
    private val json = Json { ignoreUnknownKeys = true }

    private val _uiState = MutableStateFlow(QrScannerUiState())
    val uiState: StateFlow<QrScannerUiState> = _uiState.asStateFlow()

    private var pollingJob: Job? = null
    private var activeV2Group: V2GroupState? = null

    fun toggleTorch() {
        _uiState.update { it.copy(isTorchOn = !it.isTorchOn) }
    }

    fun resumeScanning() {
        pollingJob?.cancel()
        activeV2Group = null
        _uiState.update {
            it.copy(
                isScanning = true,
                isSubmitting = false,
                resultState = null,
                filledPieces = emptySet()
            )
        }
    }

    fun processScannedContent(rawValue: String) {
        if (!_uiState.value.isScanning) return
        parseAndExecuteScan(rawValue)
    }

    private fun parseAndExecuteScan(rawValue: String) {
        try {
            val element = json.parseToJsonElement(rawValue)
            val obj = element.jsonObject
            val v = obj["v"]?.jsonPrimitive?.intOrNull

            if (v == 1) {
                val sid = obj["sid"]?.jsonPrimitive?.contentOrNull
                val tok = obj["tok"]?.jsonPrimitive?.contentOrNull
                if (!sid.isNullOrBlank() && !tok.isNullOrBlank()) {
                    activeV2Group = null
                    _uiState.update {
                        it.copy(
                            isScanning = false,
                            filledPieces = setOf(0, 1, 2, 3),
                            isSubmitting = true
                        )
                    }
                    validateAndSubmit(sid, tok)
                    return
                }
            } else if (v == 2) {
                val sid = obj["sid"]?.jsonPrimitive?.contentOrNull
                val g = obj["g"]?.jsonPrimitive?.intOrNull
                val n = obj["n"]?.jsonPrimitive?.intOrNull
                val i = obj["i"]?.jsonPrimitive?.intOrNull
                val p = obj["p"]?.jsonPrimitive?.contentOrNull

                if (n == 4 && i != null && i in 0..3 && !sid.isNullOrBlank() && g != null && !p.isNullOrBlank() && p.length == 16 && p.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
                    val now = System.currentTimeMillis()
                    var group = activeV2Group

                    if (group == null || group.sid != sid || group.g != g || (now - group.firstSeenTimestamp > 6000L)) {
                        group = V2GroupState(sid = sid, g = g)
                        activeV2Group = group
                    }

                    group.pieces[i] = p
                    val count = group.pieces.size
                    val filled = if (FILL_BY_PIECE_INDEX) {
                        group.pieces.keys
                    } else {
                        (0 until count).toSet()
                    }

                    _uiState.update {
                        it.copy(filledPieces = filled)
                    }

                    if (group.pieces.size == 4) {
                        val tok = (0..3).joinToString("") { group.pieces[it]!! }
                        activeV2Group = null
                        _uiState.update { it.copy(isScanning = false, isSubmitting = true) }
                        validateAndSubmit(sid, tok)
                    }
                    return
                }
            }
        } catch (e: Exception) {
            // Not valid JSON v1 or v2
        }
    }

    private fun validateAndSubmit(sid: String, tok: String) {
        viewModelScope.launch {
            try {
                val rpcResponse = repository.submitAttendanceRequest(sid, tok)
                handleRpcResponse(rpcResponse, sid)
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "No se pudo confirmar el envío"
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        resultState = QrResultState(
                            message = msg,
                            type = ResultType.ERROR
                        )
                    )
                }
            }
        }
    }

    private fun handleRpcResponse(responseCode: String, sid: String) {
        val cleanCode = responseCode.trim().trim('"')
        val (message, type) = translateRpcResponse(cleanCode)
        val resultType = when (type) {
            "success" -> ResultType.SUCCESS
            "success_late" -> ResultType.SUCCESS_LATE
            "pending" -> ResultType.PENDING
            "info" -> ResultType.INFO
            else -> ResultType.ERROR
        }

        _uiState.update {
            it.copy(
                isSubmitting = false,
                resultState = QrResultState(
                    message = message,
                    type = resultType,
                    trackingStatus = if (type == "pending") "pendiente" else null
                )
            )
        }

        if (type == "success" || type == "success_late") {
            viewModelScope.launch {
                enrichSuccessResult(sid, message, resultType)
            }
        } else if (type == "pending") {
            startTrackingRequest(sid)
        }
    }

    private suspend fun enrichSuccessResult(sid: String, baseMessage: String, resultType: ResultType) {
        try {
            val record = repository.getAttendanceRecordForSession(sid)
            if (record != null) {
                val enrollments = repository.getActiveEnrollments()
                val enrollment = enrollments.find { it.sectionId == record.classSessions?.sectionId }
                val courseName = enrollment?.sections?.courseOfferings?.courses?.name ?: "Asignatura"
                val regTime = record.registeredAt.take(19).replace("T", " ")
                val enhancedMsg = "$baseMessage\nAsignatura: $courseName\nHora: $regTime"
                _uiState.update {
                    it.copy(
                        resultState = QrResultState(
                            message = enhancedMsg,
                            type = resultType
                        )
                    )
                }
            }
        } catch (e: Exception) {
            // keep base message
        }
    }

    private fun startTrackingRequest(sid: String) {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            var attempts = 0
            val maxAttempts = 60
            while (isActive && attempts < maxAttempts) {
                delay(3000L)
                attempts++
                try {
                    val requests = repository.getAttendanceRequests(sid)
                    val req = requests.firstOrNull()
                    if (req != null) {
                        val status = req.status.lowercase()
                        val (statusText, statusType) = translateRequestStatus(status)
                        _uiState.update {
                            it.copy(
                                resultState = it.resultState?.copy(
                                    message = statusText,
                                    type = if (statusType == "approved") ResultType.SUCCESS else if (statusType == "rejected" || statusType == "expired") ResultType.ERROR else ResultType.PENDING,
                                    trackingStatus = status
                                )
                            )
                        }
                        if (status != "pendiente" && status != "pending") {
                            break
                        }
                    }
                } catch (e: Exception) {
                    // Ignore transient polling error
                }
            }
        }
    }

    private fun translateRpcResponse(code: String): Pair<String, String> {
        val clean = code.trim().trim('"')
        return when (clean) {
            "success" -> Pair("Asistencia registrada: presente.", "success")
            "success_late" -> Pair("Asistencia registrada con tardanza.", "success_late")
            "already_registered" -> Pair("Ya tienes asistencia registrada en esta sesión.", "info")
            "qr_expired" -> Pair("El código QR expiró. Escanea el código que se muestra ahora.", "error")
            "invalid_qr" -> Pair("Código QR no válido.", "error")
            "session_closed" -> Pair("La asistencia de esta sesión ya está cerrada.", "error")
            "not_enrolled" -> Pair("No estás matriculado en esta asignatura.", "error")
            "unauthorized" -> Pair("No tienes permiso para registrar asistencia.", "error")
            "approval_pending" -> Pair("Solicitud enviada. Espera la aprobación del profesor.", "pending")
            "request_rejected" -> Pair("El profesor rechazó tu solicitud.", "error")
            else -> Pair("Respuesta inesperada: $clean", "error")
        }
    }

    private fun translateRequestStatus(status: String?): Pair<String, String> {
        return when (status?.lowercase()) {
            "pendiente", "pending" -> Pair("Pendiente", "pending")
            "aprobada", "approved" -> Pair("Aprobada por el profesor", "approved")
            "rechazada", "rejected" -> Pair("Rechazada por el profesor", "rejected")
            "expirada", "expired", "caducó" -> Pair("Caducó: la sesión se cerró sin resolverla", "expired")
            else -> Pair(status ?: "Desconocido", "unknown")
        }
    }

    override fun onCleared() {
        super.onCleared()
        pollingJob?.cancel()
    }
}
