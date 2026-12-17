package com.stardust.modernmywe.ui

import android.widget.Toast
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.stardust.modernmywe.portal.PortalHooks

/**
 * The portal signs in and signs its own requests inside a WebView. The app types into the portal's
 * own sign-in page, reads the responses the page receives, and draws everything natively.
 *
 * This file is only layout and intents: the state machine lives in [AppViewModel] and the WebView
 * orchestration in [com.stardust.modernmywe.portal.PortalController].
 */
@Composable
fun App(launch: Launch) {
    val ctx = LocalContext.current
    val activity = ctx as? FragmentActivity
    val vm: AppViewModel = viewModel()
    val s by vm.state.collectAsState()

    DisposableEffect(activity) {
        vm.setHost(activity)
        onDispose { vm.setHost(null) }
    }

    LaunchedEffect(Unit) { vm.start(launch) }

    LaunchedEffect(s.note) {
        val note = s.note ?: return@LaunchedEffect
        Toast.makeText(ctx, note, Toast.LENGTH_LONG).show()
        vm.clearNote()
    }

    Box(Modifier.fillMaxSize().background(C.Bg)) {
        if (!s.demo) {
            AndroidView(
                modifier = if (s.showSite) Modifier.fillMaxSize().statusBarsPadding() else Modifier.size(1.dp).alpha(0f),
                factory = { c ->
                    PortalHooks.create(c, vm.bridge).also { view ->
                        vm.attach(view)
                        view.loadUrl(PortalHooks.HOME)
                    }
                },
                onRelease = { view ->
                    vm.detach(view)
                    PortalHooks.dispose(view)
                },
            )
        }

        if (s.showSite) {
            BackHandler { vm.closeSite() }
            BasicText(
                "Sign in on my.te.eg, then go back.",
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(C.Bg).padding(12.dp),
                style = TextStyle(fontSize = 11.sp3, color = C.Sec),
            )
        } else {
            val data = s.lineData
            when {
                s.phase == AppPhase.Ready && data != null -> {
                    BackHandler(enabled = s.tab != 0) { vm.selectTab(0) }
                    Box(Modifier.fillMaxSize().background(C.Bg)) {
                        AnimatedContent(
                            targetState = s.tab,
                            transitionSpec = {
                                val dir = if (targetState > initialState) 1 else -1
                                (slideInHorizontally { it * dir / 4 } + fadeIn()) togetherWith
                                    (slideOutHorizontally { -it * dir / 4 } + fadeOut()) using SizeTransform(clip = false)
                            },
                            label = "tabs",
                        ) { page ->
                            when (page) {
                                0 -> HomeScreen(data, s.isRefreshing) { vm.refresh() }
                                1 -> UsageScreen(data) { vm.selectTab(0) }
                                else -> Placeholder(if (page == 2) "Recharges" else "Account")
                            }
                        }
                        BottomPill(s.tab, { vm.selectTab(it) }, Modifier.align(Alignment.BottomCenter).offset(y = (-79).px))
                    }
                }

                s.phase == AppPhase.Locked -> UnlockScreen(
                    busy = s.busy,
                    error = s.error,
                    onUnlock = { vm.unlock() },
                    onUsePassword = { vm.usePassword() },
                )

                else -> LoginScreen(
                    number = s.number,
                    password = s.password,
                    code = s.code,
                    captcha = s.captchaBytes,
                    error = s.error,
                    busy = s.busy,
                    canClear = !s.demo && s.hasSavedCreds,
                    onNumber = { vm.onNumber(it) },
                    onPassword = { vm.onPassword(it) },
                    onCode = { vm.onCode(it) },
                    onRefresh = { vm.refreshCaptcha() },
                    onSubmit = { vm.submit() },
                    onClear = { vm.clearSaved() },
                    onOpenSite = { vm.openSite() },
                )
            }
        }
    }
}

@Composable
private fun Placeholder(title: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        BasicText("$title is coming after v0.1", style = TextStyle(fontSize = 14.sp3, color = C.Sec))
    }
}
