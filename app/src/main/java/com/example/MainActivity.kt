package com.example

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.luniva.LunivaApplication
import com.luniva.core.navigation.LunivaApp
import com.luniva.core.theme.LunivaTheme
import com.luniva.core.utils.LocaleHelper
import com.luniva.features.common.LunivaViewModel

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        val savedLanguage = LocaleHelper.getSavedLanguageSync(newBase)
        super.attachBaseContext(LocaleHelper.createLocalizedContext(newBase, savedLanguage))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val container = (application as LunivaApplication).container
        container.consentAndAdManager.gatherConsentAndInitialize(
            activity = this,
            isPremium = container.entitlementManager.entitlementState.value.isPremium
        )

        setContent {
            val viewModel: LunivaViewModel = viewModel(
                factory = LunivaViewModel.factory(container)
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val baseContext = LocalContext.current
            val localizedContext = remember(uiState.language, baseContext) {
                LocaleHelper.createLocalizedContextWrapper(baseContext, uiState.language)
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration,
                LocalActivityResultRegistryOwner provides this@MainActivity,
                LocalOnBackPressedDispatcherOwner provides this@MainActivity
            ) {
                LunivaTheme {
                    LunivaApp(viewModel = viewModel)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val container = (application as LunivaApplication).container
        container.billingManager.refreshProductsAndEntitlements()
    }
}
