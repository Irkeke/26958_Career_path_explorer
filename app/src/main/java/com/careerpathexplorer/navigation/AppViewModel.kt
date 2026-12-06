package com.careerpathexplorer.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerpathexplorer.data.remote.NetworkMonitor
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** App-wide state shown around every screen (currently: connectivity). */
@HiltViewModel
class AppViewModel @Inject constructor(network: NetworkMonitor) : ViewModel() {
    val isOnline: StateFlow<Boolean> =
        network.isOnline.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
}
