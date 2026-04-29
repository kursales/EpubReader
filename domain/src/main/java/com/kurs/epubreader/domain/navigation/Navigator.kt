package com.kurs.epubreader.domain.navigation

interface Navigator {
    fun goTo(destination: NavKey)
    fun replace(destination: NavKey)
    fun pop()
}
