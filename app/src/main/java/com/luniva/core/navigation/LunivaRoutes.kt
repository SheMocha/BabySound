package com.luniva.core.navigation

object LunivaRoutes {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val LIBRARY_WITH_ARG = "library?category={category}"
    const val MIX_STUDIO = "mix_studio"
    const val FAVORITES = "favorites"
    const val SETTINGS = "settings"
    const val PREMIUM = "premium"
    const val PLAYER = "player/{soundId}"

    fun libraryRoute(categoryId: String? = null): String {
        return if (categoryId.isNullOrBlank()) LIBRARY else "$LIBRARY?category=$categoryId"
    }

    fun playerRoute(soundId: String): String = "player/$soundId"
}
