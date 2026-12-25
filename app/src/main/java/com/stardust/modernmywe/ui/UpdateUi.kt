package com.stardust.modernmywe.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.stardust.modernmywe.BuildConfig
import com.stardust.modernmywe.R
import com.stardust.modernmywe.update.UpdateState

/**
 * Checking for, downloading and installing a new release of this app, in one sheet that always says
 * which of those it is doing: a spinner while the release API is asked, the notes when there is
 * something new, a live bar while the APK comes down, and the hand-off to Android's installer.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun UpdateSheet(
    state: UpdateState,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpenReleases: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = appColors()
    val current = BuildConfig.VERSION_NAME
    // Opening the sheet is the request to look: an idle sheet asks once and then shows the answer.
    LaunchedEffect(Unit) { if (state is UpdateState.Idle) onCheck() }

    SheetFrame(title = stringResource(R.string.app_update), onDismiss = onDismiss) {
        when (state) {
            is UpdateState.Idle, is UpdateState.Checking -> Row(
                Modifier.fillMaxWidth().padding(vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(Modifier.size(18.dp), color = c.primary, strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
                Body(stringResource(R.string.update_checking), 14f, c.sec)
            }

            is UpdateState.UpToDate -> {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(c.primarySoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painterResource(Oui.checked), contentDescription = null,
                            tint = c.primarySoftInk, modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Body(stringResource(R.string.update_up_to_date), 16f, c.ink, FontWeight.Bold)
                        Spacer(Modifier.height(2.dp))
                        Body(stringResource(R.string.update_current_version, state.currentVersion), 12f, c.sec)
                    }
                }
                Spacer(Modifier.height(16.dp))
                PillButton(
                    text = stringResource(R.string.update_check_again),
                    onClick = onCheck,
                    modifier = Modifier.fillMaxWidth(),
                    primary = false,
                )
            }

            is UpdateState.Available -> {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Pill(
                        stringResource(R.string.update_version_pill, state.currentVersion, state.latestVersion),
                        c.primarySoft,
                        c.primarySoftInk,
                        maxWidth = 240.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                    Body(apkSize(state.apkSizeBytes), 12f, c.sec)
                }
                if (state.releaseNotes.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Column(
                        Modifier.fillMaxWidth().heightIn(max = 180.dp)
                            .background(c.fieldBg, RoundedCornerShape(16.dp))
                            .padding(14.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Body(state.releaseNotes, 12.5f, c.sec)
                    }
                }
                Spacer(Modifier.height(16.dp))
                PillButton(
                    text = stringResource(R.string.update_download_install),
                    onClick = onDownload,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                QuietLink(stringResource(R.string.update_open_github), onOpenReleases)
            }

            is UpdateState.Downloading -> {
                Body(
                    stringResource(R.string.update_downloading, (state.progress * 100).toInt()),
                    15f, c.ink, FontWeight.SemiBold,
                )
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = state.progress.coerceIn(0f, 1f),
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                    color = c.primary,
                    backgroundColor = c.track,
                )
                Spacer(Modifier.height(8.dp))
                Body(
                    stringResource(
                        R.string.update_progress_sizes,
                        megabytes(state.downloadedBytes),
                        megabytes(state.totalBytes),
                    ),
                    12f, c.sec,
                )
                Spacer(Modifier.height(16.dp))
                PillButton(
                    text = stringResource(R.string.cancel),
                    onClick = onCancelDownload,
                    modifier = Modifier.fillMaxWidth(),
                    primary = false,
                )
            }

            is UpdateState.ReadyToInstall -> {
                Body(stringResource(R.string.update_ready), 16f, c.ink, FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Body(stringResource(R.string.update_ready_body), 12f, c.sec)
                Spacer(Modifier.height(16.dp))
                PillButton(
                    text = stringResource(R.string.update_install),
                    onClick = onInstall,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            is UpdateState.Error -> {
                ErrorBoxText(state.message)
                Spacer(Modifier.height(16.dp))
                PillButton(
                    text = stringResource(R.string.update_try_again),
                    onClick = onCheck,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                QuietLink(stringResource(R.string.update_open_github), onOpenReleases)
            }
        }
    }
}

/** What this app is, where it comes from, and the way to its own updates. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun AboutSheet(onCheckUpdates: () -> Unit, onOpenGitHub: () -> Unit, onDismiss: () -> Unit) {
    val c = appColors()
    SheetFrame(title = stringResource(R.string.about_title), onDismiss = onDismiss) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painterResource(R.drawable.we_mark),
                contentDescription = null,
                modifier = Modifier.size(64.dp).clip(CircleShape),
            )
            Spacer(Modifier.height(12.dp))
            Body(stringResource(R.string.app_name), 20f, c.ink, FontWeight.ExtraBold, align = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Pill(
                stringResource(R.string.update_version_pill_single, BuildConfig.VERSION_NAME),
                c.primarySoft,
                c.primarySoftInk,
            )
            Spacer(Modifier.height(14.dp))
            Body(stringResource(R.string.about_description), 12.5f, c.sec, align = TextAlign.Center)
        }
        Spacer(Modifier.height(18.dp))
        PillButton(
            text = stringResource(R.string.update_check),
            onClick = onCheckUpdates,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(4.dp))
        QuietLink(stringResource(R.string.about_github), onOpenGitHub)
    }
}

/** The one bottom-sheet frame the two app sheets share: scrim, handle, title, content. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun SheetFrame(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = appColors()
    Popup(
        alignment = Alignment.BottomCenter,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize()) {
            Clickable(onClick = onDismiss, modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
            }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(c.card, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .navigationBarsPadding()
                    .padding(top = 10.dp, bottom = 16.dp, start = 20.dp, end = 20.dp),
            ) {
                Box(
                    Modifier.align(Alignment.CenterHorizontally)
                        .size(width = 38.dp, height = 5.dp)
                        .background(c.divider, RoundedCornerShape(50)),
                )
                Spacer(Modifier.height(16.dp))
                Body(title, 18f, c.ink, FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                content()
            }
        }
    }
}

@Composable
private fun QuietLink(text: String, onClick: () -> Unit) {
    val c = appColors()
    Clickable(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            Body(text, 13f, c.primary, FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ErrorBoxText(message: String) {
    val c = appColors()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.errorBg)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(painterResource(Oui.error), contentDescription = null, tint = c.errorInk, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Body(message, 13f, c.errorInk, FontWeight.Medium, Modifier.weight(1f))
    }
}

/** A size in megabytes, the way a download is usually read. */
private fun megabytes(bytes: Long): String =
    String.format(java.util.Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))

/** The APK's own size, or an empty string when GitHub did not say. */
private fun apkSize(bytes: Long): String = if (bytes > 0) megabytes(bytes) else ""
