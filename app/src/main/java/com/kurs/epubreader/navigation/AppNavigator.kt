package com.kurs.epubreader.navigation

import com.kurs.epubreader.domain.navigation.NavKey
import com.kurs.epubreader.domain.navigation.Navigator
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppNavigator @Inject constructor(
    private val backStack: AppBackStack,
) : Navigator {
    override fun goTo(destination: NavKey) {
        backStack.stack.add(destination)
    }

    override fun replace(destination: NavKey) {
        if (backStack.stack.isNotEmpty()) {
            backStack.stack[backStack.stack.lastIndex] = destination
        } else {
            backStack.stack.add(destination)
        }
    }

    override fun pop() {
        if (backStack.stack.size > 1) {
            backStack.stack.removeLastOrNull()
        }
    }
}
