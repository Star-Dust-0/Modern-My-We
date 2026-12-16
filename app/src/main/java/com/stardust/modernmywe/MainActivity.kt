package com.stardust.modernmywe

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.stardust.modernmywe.data.DemoRepository
import com.stardust.modernmywe.data.KeystoreSessionStore
import com.stardust.modernmywe.data.UnconnectedPortalApi
import com.stardust.modernmywe.data.WeRepository
import com.stardust.modernmywe.ui.App
import com.stardust.modernmywe.ui.Launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        // Debug builds can start on a given screen with sample data for design checks.
        val debug = BuildConfig.DEBUG
        val launch = Launch(
            demo = debug && intent.getBooleanExtra("demo", false),
            screen = if (debug) intent.getStringExtra("screen").orEmpty() else "",
            prefill = debug && intent.getBooleanExtra("prefill", false),
            hideDemoButton = intent.getBooleanExtra("hideDemo", false),
        )
        val repo = if (debug && (launch.demo || intent.getBooleanExtra("demoRepo", false))) DemoRepository else WeRepository(UnconnectedPortalApi, KeystoreSessionStore(applicationContext))
        setContent { App(repo, launch) }
    }
}
