package com.personal.peritafield.features.review.presentation.viewmodels

import androidx.lifecycle.ViewModel
import com.personal.peritafield.features.auth.domain.entities.User
import com.personal.peritafield.features.auth.domain.usescases.ObserveSessionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/** Usuario con sesión para el encabezado de la lista (nombre, rol y equipo). */
@HiltViewModel
class ReviewHomeViewModel @Inject constructor(
    observeSession: ObserveSessionUseCase,
) : ViewModel() {
    val user: Flow<User?> = observeSession()
}
