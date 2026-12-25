package com.stardust.modernmywe.ui

import android.view.View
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.Icon
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.stardust.modernmywe.R
import com.stardust.modernmywe.applySystemBars
import com.stardust.modernmywe.portal.PortalHooks
import com.stardust.modernmywe.update.UpdateState

/**
 * The portal signs in and signs its own requests inside a WebView. The app types into the portal's
 * own sign-in page, reads the responses the page receives, and draws everything natively.
 *
 * This file is only layout and intents: the state machine lives in [AppViewModel] and the WebView
 * orchestration in [com.stardust.modernmywe.portal.PortalController].
 */
@Composable
fun App(launch: Launch) {
    val vm: AppViewModel = viewModel()
    val s by vm.state.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val dark = when (s.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    WeTheme(dark) { AppContent(launch, dark, vm, s) }
}

@Composable
private fun AppContent(launch: Launch, dark: Boolean, vm: AppViewModel, s: AppUiState) {
    val ctx = LocalContext.current
    val activity = ctx as? FragmentActivity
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
        // The bar's measured height, so the page below it is never covered by it.
        var siteBarHeight by remember { mutableStateOf(0.dp) }
        if (!s.demo) {
            AndroidView(
                // The page is laid out at the real screen size even while the app's own screen is on top:
                // a one-pixel viewport makes the portal's own layout degenerate, and the page then
                // never renders the parts the app has to read.
                // With the site open the page is laid out below the bar; on the app's own screens it
                // keeps the whole screen so the portal's layout stays the real one.
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = if (s.showSite) siteBarHeight else 0.dp)
                    .then(if (s.showSite) Modifier else Modifier.alpha(0f)),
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
                // While the app's own screens are on top the page must not take focus or be read out
                // by an accessibility service: it is invisible, so nothing on it is on screen.
                update = { web ->
                    web.isFocusable = s.showSite
                    web.isFocusableInTouchMode = s.showSite
                    web.importantForAccessibility = if (s.showSite) {
                        View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
                    } else {
                        View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    }
                },
            )
        }

        if (s.showSite) {
            BackHandler { vm.closeSite() }
            // No opaque surface over the page: the bar sits above it, and the WebView above is
            // laid out below the bar's measured height.
            Column(Modifier.fillMaxSize()) {
                SiteBar(
                    onClose = { vm.closeSite() },
                    onReload = { vm.reloadSite() },
                    switching = s.switchingLine,
                    onSwitchDone = { vm.finishSwitch() },
                    onMeasured = { siteBarHeight = it },
                )
                if (s.siteLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(2.dp),
                        color = c.primary,
                        backgroundColor = c.divider,
                    )
                }
            }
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
                                    onOpenSite = { vm.openSite() },
                                    onTheme = { vm.cycleTheme() },
                                    onSignOut = { vm.signOut() },
                                    onManagePlan = { vm.selectTab(1) },
                                    onOtherSystems = { vm.openManagePlan() },
                                    onExtraPackages = { vm.openManagePlan() },
                                    onRechargeLog = { vm.selectTab(2) },
                                    onRechargeSite = { vm.openRechargePage() },
                                    onBranch = { vm.openBranchLocator() },
                                    onSwitchLine = { vm.selectTab(3) },
                                )
                                1 -> UsageScreen(
                                    d = data,
                                    refreshing = s.isRefreshing,
                                    onRefresh = { vm.refresh() },
                                    onManagePlan = { vm.openManagePlan() },
                                    onBrowseAddOns = { vm.openManagePlan() },
                                    onPay = { vm.openRechargePage() },
                                )
                                2 -> RechargesScreen(
                                    d = data,
                                    refreshing = s.isRefreshing,
                                    onRefresh = { vm.refresh() },
                                    onRecharge = { vm.openRechargePage() },
                                )
                                else -> AccountScreen(
                                    d = data,
                                    hasSavedCreds = s.hasSavedCreds,
                                    onOpenSite = { vm.openSite() },
                                    onSignOut = { vm.signOut() },
                                    onSignOutAndClear = { vm.signOutAndClear() },
                                    onSelectLine = { vm.selectLine(it) },
                                    themeMode = s.themeMode,
                                    onTheme = { vm.setTheme(it) },
                                    onRefresh = { vm.refresh() },
                                    onBranch = { vm.openBranchLocator() },
                                    onRechargeLog = { vm.selectTab(2) },
                                    onRechargeOnSite = { vm.openRechargePage() },
                                    onBiometric = { vm.toggleBiometric() },
                                    savedAccounts = s.savedAccounts,
                                    activeAccountId = s.activeAccountId,
                                    sheet = s.sheet,
                                    onSheet = { vm.openSheet(it) },
                                    onOpenUpdate = { vm.openSheet(AppSheet.Update) },
                                    onOpenAbout = { vm.openSheet(AppSheet.About) },
                                    updateAvailable = (s.updateState as? UpdateState.Available)
                                        ?.let { stringResource(R.string.update_available_short, it.latestVersion) },
                                )
                            }
                        }
                        // The bar floats over the content, so a scrim behind it stops scrolled text
                        // from showing through the gap under the pill.
                        Box(
                            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        0.45f to c.bg.copy(alpha = 0.92f),
                                        1f to c.bg,
                                    ),
                                )
                                .navigationBarsPadding()
                                .padding(top = 20.dp, bottom = 12.dp),
                        ) {
                            BottomPill(s.tab, { vm.selectTab(it) })
                        }
                    }
                }

                s.phase == AppPhase.Working -> OpeningScreen(
                    stage = s.stage,
                    number = s.number,
                    onCancel = { vm.cancelSignIn() },
                    onOpenSite = { vm.openSite() },
                )

                s.phase == AppPhase.Locked -> {
                    val unlocking = s.savedAccounts.firstOrNull { it.id == s.activeAccountId }
                    UnlockScreen(
                        busy = s.busy,
                        error = s.error,
                        onUnlock = { vm.unlock() },
                        onUsePassword = { vm.usePassword() },
                        accountTitle = unlocking?.label?.takeIf { it.isNotBlank() }
                            ?: unlocking?.number
                            ?: stringResource(if (s.busy) R.string.waiting_fingerprint else R.string.saved_sign_in),
                        accountNumber = unlocking?.number,
                        onChooseAnother = if (s.savedAccounts.size > 1) ({ vm.usePassword() }) else null,
                    )
                }

                s.captcha != null -> VerificationScreen(
                    captcha = s.captcha?.bytes,
                    code = s.code,
                    number = s.number,
                    busy = s.busy,
                    error = s.error,
                    stage = s.stage,
                    onCode = { vm.onCode(it) },
                    onConfirm = { vm.submit() },
                    onRefresh = { vm.refreshCaptcha() },
                    onBack = { vm.cancelCaptcha() },
                )

                else -> LoginScreen(
                    number = s.number,
                    password = s.password,
                    error = s.error,
                    busy = s.busy,
                    canClear = !s.demo && s.hasSavedCreds,
                    serviceTypes = s.serviceTypes,
                    serviceType = s.serviceType,
                    readingTypes = s.readingServiceTypes,
                    stage = s.stage,
                    rememberMe = s.rememberMe,
                    onRememberMe = { vm.onRememberMe(it) },
                    onNumber = { vm.onNumber(it) },
                    onServiceType = { vm.onServiceType(it) },
                    onPassword = { vm.onPassword(it) },
                    onSubmit = { vm.submit() },
                    onClear = { vm.clearSaved() },
                    onOpenSite = { vm.openSite() },
                    onForgot = { vm.openForgot() },
                    onRegister = { vm.openRegister() },
                    savedAccounts = s.savedAccounts,
                    onSelectSavedAccount = { vm.unlockAccount(it) },
                    onManageSaved = { vm.openSheet(AppSheet.SavedAccounts) },
                    onOpenAbout = { vm.openSheet(AppSheet.About) },
                    onOpenUpdate = { vm.openSheet(AppSheet.Update) },
                )
            }
        }
    }

    // The sheets that belong to no single screen: the saved accounts are managed from the sign-in
    // screen and from Settings alike, so one sheet serves both.
    if (s.sheet == AppSheet.Update) {
        UpdateSheet(
            state = s.updateState,
            onCheck = { vm.checkForUpdates() },
            onDownload = { vm.downloadUpdate() },
            onCancelDownload = { vm.cancelUpdateDownload() },
            onInstall = { vm.installDownloadedUpdate() },
            onOpenReleases = { vm.openReleases() },
            onDismiss = { vm.closeSheet() },
        )
    }
    if (s.sheet == AppSheet.About) {
        AboutSheet(
            onCheckUpdates = { vm.openSheet(AppSheet.Update) },
            onOpenGitHub = { vm.openRepo() },
            onDismiss = { vm.closeSheet() },
        )
    }
    if (s.sheet == AppSheet.SavedAccounts) {
        SavedAccountsSheet(
            accounts = s.savedAccounts,
            activeAccountId = s.activeAccountId,
            onSwitch = { vm.unlockAccount(it) },
            onRename = { id, label -> vm.renameSavedAccount(id, label) },
            onRemove = { vm.removeSavedAccount(it) },
            onAdd = { vm.closeSheet(); vm.usePassword() },
            onClearAll = { vm.clearAllSaved() },
            onDismiss = { vm.closeSheet() },
        )
    }
}

/** The bar over the embedded portal: close, the host with its lock, and a reload. */
@Composable
private fun SiteBar(
    onClose: () -> Unit,
    onReload: () -> Unit,
    switching: Boolean = false,
    onSwitchDone: () -> Unit = {},
    onMeasured: (Dp) -> Unit = {},
) {
    val c = appColors()
    val closeLabel = stringResource(R.string.close)
    val reloadLabel = stringResource(R.string.site_reload)
    val density = LocalDensity.current
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().background(c.bg)
            .onSizeChanged { onMeasured(with(density) { it.height.toDp() }) }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Clickable(onClick = onClose, modifier = Modifier.size(44.dp).semantics { contentDescription = closeLabel }) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    painterResource(Oui.close),
                    contentDescription = null,
                    tint = c.ink,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(Oui.lock),
                contentDescription = null,
                tint = c.sec,
                modifier = Modifier.size(14.dp),
            )
            Box(Modifier.size(6.dp))
            Body("my.te.eg", 14f, c.ink, FontWeight.SemiBold)
            Box(Modifier.size(6.dp))
            Body(stringResource(R.string.site_https), 11f, c.sec)
        }
        Clickable(
            onClick = if (switching) onSwitchDone else onReload,
            modifier = if (switching) {
                // The words need their own width; a 44 dp box cut them in half.
                Modifier.defaultMinSize(minHeight = 44.dp).wrapContentWidth()
                    .clip(RoundedCornerShape(50)).background(c.primarySoft)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .semantics { contentDescription = reloadLabel }
            } else {
                Modifier.size(44.dp).semantics { contentDescription = reloadLabel }
            },
        ) {
            if (switching) {
                Box(contentAlignment = Alignment.Center) {
                    Body(stringResource(R.string.switch_done_refresh), 13f, c.primarySoftInk, FontWeight.SemiBold)
                }
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(Oui.refresh),
                        contentDescription = null,
                        tint = c.ink,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
}
