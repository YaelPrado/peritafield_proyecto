package com.personal.peritafield.core.hardware.camera.presentation

import androidx.camera.view.PreviewView
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.peritafield.core.hardware.HardwareState
import com.personal.peritafield.core.hardware.camera.data.CameraDataSource
import com.personal.peritafield.core.hardware.toHardwareError
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Enlaza la vista previa de CameraX con la pantalla. Es la única pieza de presentación de core:
 * la vista previa necesita un LifecycleOwner y un PreviewView, que no pueden pasar por el dominio.
 */
@HiltViewModel
class CameraPreviewViewModel @Inject constructor(
    private val dataSource: CameraDataSource,
) : ViewModel() {

    private val _state = MutableStateFlow<HardwareState<Unit>>(HardwareState.Idle)
    val state: StateFlow<HardwareState<Unit>> = _state.asStateFlow()

    fun bind(lifecycleOwner: LifecycleOwner, previewView: PreviewView) {
        viewModelScope.launch {
            _state.value = try {
                dataSource.bind(lifecycleOwner, previewView)
                HardwareState.Active(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                e.toHardwareError()
            }
        }
    }

    fun release() = dataSource.release()
}
