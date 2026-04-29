package com.kurs.epubreader.navigation

import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.lifecycle.ViewModel
import com.kurs.epubreader.domain.navigation.NavKey
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class MainNavigationViewModel @Inject constructor(
    appBackStack: AppBackStack,
) : ViewModel() {
    val backStack: SnapshotStateList<NavKey> = appBackStack.stack
}
