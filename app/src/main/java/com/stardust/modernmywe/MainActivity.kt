package com.stardust.modernmywe

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.stardust.modernmywe.demo.Demos
import com.stardust.modernmywe.ui.App
import com.stardust.modernmywe.ui.Launch

class MainActivity : androidx.fragment.app.FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        // Debug builds can start with sample data on a given screen for design checks.
        val debug = BuildConfig.DEBUG && Demos.available
        val launch = Launch(
            demo = debug && intent.getBooleanExtra("demo", false),
            screen = if (debug) intent.getStringExtra("screen").orEmpty() else "",
        )
        setContent { App(launch) }
    }
}
