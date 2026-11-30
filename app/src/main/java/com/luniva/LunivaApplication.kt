package com.luniva

import android.app.Application
import com.luniva.audio.player.LunivaAudioController
import com.luniva.data.preferences.LunivaPreferences
import com.luniva.data.repositories.SoundCatalogRepository

class LunivaAppContainer(application: Application) {
    val catalogRepository: SoundCatalogRepository by lazy {
        SoundCatalogRepository(application.applicationContext)
    }
    val preferences: LunivaPreferences by lazy {
        LunivaPreferences(application.applicationContext)
    }
    val audioController: LunivaAudioController by lazy {
        LunivaAudioController(application.applicationContext, catalogRepository)
    }
}

class LunivaApplication : Application() {
    lateinit var container: LunivaAppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = LunivaAppContainer(this)
    }
}
