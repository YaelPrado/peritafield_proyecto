package com.personal.peritafield.features.cases.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.peritafield.features.auth.domain.entities.User
import com.personal.peritafield.features.auth.domain.usescases.ObserveSessionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Usuario con sesión para el encabezado de "Mis expedientes". */
@HiltViewModel
class HomeUserViewModel @Inject constructor(observeSession: ObserveSessionUseCase) : ViewModel() {
    val user: StateFlow<User?> = observeSession().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
