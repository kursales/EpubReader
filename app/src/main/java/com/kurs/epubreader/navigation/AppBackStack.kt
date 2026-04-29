package com.kurs.epubreader.navigation

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.kurs.epubreader.domain.navigation.NavKey
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppBackStack @Inject constructor() {
    val stack: SnapshotStateList<NavKey> = mutableStateListOf(NavKey.Library)
}
