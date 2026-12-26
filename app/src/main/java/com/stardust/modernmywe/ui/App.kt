package com.stardust.modernmywe.ui

import android.view.View
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Icon
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.stardust.modernmywe.R
import com.stardust.modernmywe.applySystemBars
import com.stardust.modernmywe.portal.PortalHooks
import com.stardust.modernmywe.update.UpdateState

/**
 * Root composition: collects lifecycle-aware UI state from [AppViewModel], hosts the hidden
 * WebView portal session, paints the ambient WE glass backdrop, and coordinates all tabs and
 * modal glass sheets.
 */
@Composable
fun App(launch: Launch) {
    val vm: AppViewModel = viewModel()
    val s by vm.state.collectAsStateWithLifecycle()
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
    val rtlSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1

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
        var siteBarHeight by remember { mutableStateOf(0.dp) }
        if (!s.demo) {
            AndroidView(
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
                        modifier = Modifier.fillMaxWidth().height(2.5.dp),
                        color = c.primary,
                        backgroundColor = c.divider,
                    )
                }
            }
        } else {
            // Living ambient WE violet aura behind all frosted glass surfaces.
            AmbientBackdrop()

            val data = s.lineData
            when {
                s.phase == AppPhase.Ready && data != null -> {
                    BackHandler(enabled = s.tab != 0) { vm.selectTab(0) }
                    Box(Modifier.fillMaxSize()) {
                        AnimatedContent(
                            targetState = s.tab,
                            transitionSpec = {
                                val dir = (if (targetState > initialState) 1 else -1) * rtlSign
                                val anim = tween<androidx.compose.ui.unit.IntOffset>(250, easing = FastOutSlowInEasing)
                                (slideInHorizontally(anim) { it * dir / 5 } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(anim) { -it * dir / 5 } + fadeOut(tween(150))) using
                                    SizeTransform(clip = false)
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
                                    refreshing = s.isRefreshing,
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
                                    sheet = s.sheet,
                                    onSheet = { vm.openSheet(it) },
                                    onOpenUpdate = { vm.openSheet(AppSheet.Update) },
                                    onOpenAbout = { vm.openSheet(AppSheet.About) },
                                    updateAvailable = (s.updateState as? UpdateState.Available)
                                        ?.let { stringResource(R.string.update_available_short, it.latestVersion) },
                                )
                            }
                        }

                        // Soft fade scrim beneath the floating frosted glass dock
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        0.42f to c.bg.copy(alpha = 0.88f),
                                        1f to c.bg.copy(alpha = 0.98f),
                                    ),
                                )
                                .navigationBarsPadding()
                                .padding(top = 22.dp, bottom = 12.dp),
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

/** The frosted bar over the embedded portal: close, HTTPS host pill, and reload/finish switch. */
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
        Modifier
            .fillMaxWidth()
            .background(c.surfaceElevated)
            .onSizeChanged { onMeasured(with(density) { it.height.toDp() }) }
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Clickable(
            onClick = onClose,
            scaleOnPress = true,
            modifier = Modifier
                .size(42.dp)
                .glassIconSurface(CircleShape)
                .semantics { contentDescription = closeLabel },
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    painterResource(Oui.close),
                    contentDescription = null,
                    tint = c.ink,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Row(
            Modifier
                .clip(PillShape)
                .background(c.fieldBg)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painterResource(Oui.lock),
                contentDescription = null,
                tint = c.green,
                modifier = Modifier.size(13.dp),
            )
            Box(Modifier.size(6.dp))
            Body("my.te.eg", 13.5f, c.ink, FontWeight.SemiBold)
            Box(Modifier.size(6.dp))
            Body(stringResource(R.string.site_https), 10.5f, c.sec)
        }
        Clickable(
            onClick = if (switching) onSwitchDone else onReload,
            scaleOnPress = true,
            modifier = if (switching) {
                Modifier
                    .defaultMinSize(minHeight = 42.dp)
                    .wrapContentWidth()
                    .clip(PillShape)
                    .background(c.primarySoft)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .semantics { contentDescription = reloadLabel }
            } else {
                Modifier
                    .size(42.dp)
                    .glassIconSurface(CircleShape)
                    .semantics { contentDescription = reloadLabel }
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
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
}
