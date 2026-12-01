package com.luniva

import android.app.Application
import com.luniva.audio.player.LunivaAudioController
import com.luniva.data.database.LunivaDatabase
import com.luniva.data.mix.CustomMixRepository
import com.luniva.data.preferences.LunivaPreferences
import com.luniva.data.repositories.SoundCatalogRepository
import com.luniva.monetization.ads.LunivaConsentAndAdManager
import com.luniva.monetization.billing.LunivaBillingManager
import com.luniva.monetization.entitlement.PremiumEntitlementManager

class LunivaAppContainer(application: Application) {
    val catalogRepository: SoundCatalogRepository by lazy {
        SoundCatalogRepository(application.applicationContext)
    }
    val preferences: LunivaPreferences by lazy {
        LunivaPreferences(application.applicationContext)
    }
    val database: LunivaDatabase by lazy {
        LunivaDatabase.create(application.applicationContext)
    }
    val customMixRepository: CustomMixRepository by lazy {
        CustomMixRepository(database.customMixDao())
    }
    val audioController: LunivaAudioController by lazy {
        LunivaAudioController(application.applicationContext, catalogRepository)
    }
    val entitlementManager: PremiumEntitlementManager by lazy {
        PremiumEntitlementManager(application.applicationContext)
    }
    val billingManager: LunivaBillingManager by lazy {
        LunivaBillingManager(application.applicationContext, entitlementManager)
    }
    val consentAndAdManager: LunivaConsentAndAdManager by lazy {
        LunivaConsentAndAdManager(application.applicationContext)
    }
}

class LunivaApplication : Application() {
    lateinit var container: LunivaAppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = LunivaAppContainer(this)
        container.billingManager.startConnectionAndSync()
    }
}
