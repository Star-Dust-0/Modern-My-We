package com.stardust.modernmywe.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import com.stardust.modernmywe.data.LineData
import com.stardust.modernmywe.data.LineRepository
import kotlinx.coroutines.launch

/** Debug-only start options so screens can be captured without a live account. */
data class Launch(val demo: Boolean = false, val screen: String = "", val prefill: Boolean = false, val hideDemoButton: Boolean = false)

@Composable
fun App(repo: LineRepository, launch: Launch) {
    var signedIn by rememberSaveable { mutableStateOf(launch.demo) }
    var tab by rememberSaveable { mutableStateOf(if (launch.screen == "usage") 1 else 0) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var data by remember { mutableStateOf<LineData?>(null) }
    var probe by remember { mutableStateOf(launch.screen == "portal") }
    var useDemo by remember { mutableStateOf(launch.demo) }
    val activeRepo = if (useDemo) com.stardust.modernmywe.data.DemoRepository else repo
    val scope = rememberCoroutineScope()

    LaunchedEffect(signedIn, useDemo) {
        if (signedIn) activeRepo.load().onSuccess { data = it }.onFailure { error = it.message; signedIn = false }
    }

    Box(Modifier.fillMaxSize().background(C.Bg)) {
        val d = data
        if (probe) {
            PortalProbe()
        } else if (signedIn && d == null) {
            // loading: keep the plain background instead of flashing the sign-in form
        } else if (!signedIn || d == null) {
            LoginScreen(
                initialNumber = if (launch.prefill) "0101 234 5678" else "",
                initialPassword = if (launch.prefill) "password" else "",
                busy = busy,
                error = error,
                showDemo = com.stardust.modernmywe.BuildConfig.DEBUG && !launch.hideDemoButton,
                onDemo = { useDemo = true; signedIn = true },
                onPortalProbe = { probe = true },
            ) { number, password ->
                scope.launch {
                    busy = true; error = null
                    repo.signIn(number, password).onSuccess { signedIn = true }.onFailure { error = it.message ?: "Sign-in failed" }
                    busy = false
                }
            }
        } else {
            BackHandler(enabled = tab != 0) { tab = 0 }
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally { it * dir / 4 } + fadeIn()) togetherWith (slideOutHorizontally { -it * dir / 4 } + fadeOut()) using SizeTransform(clip = false)
                },
                label = "tabs",
            ) { page ->
                when (page) {
                    0 -> HomeScreen(d)
                    1 -> UsageScreen(d) { tab = 0 }
                    else -> Placeholder(if (page == 2) "Bills" else "Account")
                }
            }
            BottomPill(tab, { tab = it }, Modifier.align(Alignment.BottomCenter).offset(y = (-79).px))
        }
    }
}

@Composable
private fun Placeholder(title: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        BasicText("$title is coming after v0.1", style = TextStyle(fontSize = 14.sp3, color = C.Sec))
    }
}
