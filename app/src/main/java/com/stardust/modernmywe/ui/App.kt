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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.stardust.modernmywe.R
import com.stardust.modernmywe.applySystemBars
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
    val dark = isSystemInDarkTheme()
    WeTheme(dark) { AppContent(launch, dark) }
}

@Composable
private fun AppContent(launch: Launch, dark: Boolean) {
    val ctx = LocalContext.current
    val activity = ctx as? FragmentActivity
    val vm: AppViewModel = viewModel()
    val s by vm.state.collectAsState()
    val c = appColors()

    DisposableEffect(activity) {
        vm.setHost(activity)
        onDispose { vm.setHost(null) }
    }

    SideEffect { activity?.let { applySystemBars(it, dark) } }

    LaunchedEffect(Unit) { vm.start(launch) }

    val noteMessage = s.note?.let { noteText(it) }
    LaunchedEffect(s.note) {
        val message = noteMessage ?: return@LaunchedEffect
        Toast.makeText(ctx, message, Toast.LENGTH_LONG).show()
        vm.clearNote()
    }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        if (!s.demo) {
            AndroidView(
                // The page is laid out at the real screen size even while the app's own screen is on top:
                // a one-pixel viewport makes the portal's own layout degenerate, and the page then
                // never renders the parts the app has to read.
                modifier = if (s.showSite) Modifier.fillMaxSize().statusBarsPadding() else Modifier.fillMaxSize().alpha(0f),
                factory = { view ->
                    PortalHooks.create(view, vm.bridge).also { web ->
                        vm.attach(web)
                        web.loadUrl(PortalHooks.HOME)
                    }
                },
                onRelease = { web ->
                    vm.detach(web)
                    PortalHooks.dispose(web)
                },
            )
        }

        if (s.showSite) {
            BackHandler { vm.closeSite() }
            BasicText(
                stringResource(R.string.site_note),
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .background(c.bg)
                    .padding(12.dp),
                style = TextStyle(fontSize = 11.sp3, color = c.sec),
            )
        } else {
            val data = s.lineData
            when {
                s.phase == AppPhase.Ready && data != null -> {
                    BackHandler(enabled = s.tab != 0) { vm.selectTab(0) }
                    Box(Modifier.fillMaxSize()) {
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
                                0 -> HomeScreen(
                                    d = data,
                                    refreshing = s.isRefreshing,
                                    lastUpdated = s.lastUpdatedMillis,
                                    notice = errorText(s.error)
                                        ?: if (s.fromCache) stringResource(R.string.offline_cached) else null,
                                    onRefresh = { vm.refresh() },
                                )
                                1 -> UsageScreen(data) { vm.selectTab(0) }
                                2 -> RechargesScreen(data)
                                else -> AccountScreen(
                                    d = data,
                                    hasSavedCreds = s.hasSavedCreds,
                                    onOpenSite = { vm.openSite() },
                                    onSignOut = { vm.signOut() },
                                    onSelectLine = { vm.selectLine(it) },
                                )
                            }
                        }
                        BottomPill(
                            s.tab,
                            { vm.selectTab(it) },
                            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 12.dp),
                        )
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
                    captcha = s.captcha?.bytes,
                    error = s.error,
                    busy = s.busy,
                    canClear = !s.demo && s.hasSavedCreds,
                    serviceTypes = s.serviceTypes,
                    serviceType = s.serviceType,
                    readingTypes = s.readingServiceTypes,
                    stage = s.stage,
                    onNumber = { vm.onNumber(it) },
                    onServiceType = { vm.onServiceType(it) },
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
