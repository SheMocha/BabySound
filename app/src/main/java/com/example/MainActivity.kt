package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.luniva.LunivaApplication
import com.luniva.core.navigation.LunivaApp
import com.luniva.core.theme.LunivaTheme
import com.luniva.features.common.LunivaViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val container = (application as LunivaApplication).container

        setContent {
            LunivaTheme {
                val viewModel: LunivaViewModel = viewModel(
                    factory = LunivaViewModel.factory(container)
                )
                LunivaApp(viewModel = viewModel)
            }
        }
    }
}
