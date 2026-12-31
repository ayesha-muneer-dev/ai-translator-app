package com.aitranslatorpro.main_feature.domain.view_model

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aitranslatorpro.core.analytics.Analytics
import com.aitranslatorpro.main_feature.domain.repository.TextRecognitionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ScanState {
    data object Idle : ScanState
    data object Reading : ScanState
    data class Found(val text: String) : ScanState
    data object NoText : ScanState
    data object Failed : ScanState
}

class CameraViewModel(private val repository: TextRecognitionRepository) : ViewModel() {

    private val _state = MutableStateFlow<ScanState>(ScanState.Idle)
    val state: StateFlow<ScanState> = _state.asStateFlow()

    fun recognize(bitmap: Bitmap, rotationDegrees: Int) {
        if (_state.value == ScanState.Reading) return
        _state.value = ScanState.Reading
        viewModelScope.launch {
            _state.value = try {
                val text = repository.recognize(bitmap, rotationDegrees)
                Analytics.log("camera_scan", "result" to if (text.isBlank()) "no_text" else "found")
                if (text.isBlank()) ScanState.NoText else ScanState.Found(text)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Analytics.log("camera_scan", "result" to "failed")
                ScanState.Failed
            }
        }
    }

    /** Call once the result has been shown, so it is not shown again. */
    fun consume() {
        _state.value = ScanState.Idle
    }
}
