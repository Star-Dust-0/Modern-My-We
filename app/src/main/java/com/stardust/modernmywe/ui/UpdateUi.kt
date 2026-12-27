package com.stardust.modernmywe.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stardust.modernmywe.BuildConfig
import com.stardust.modernmywe.R
import com.stardust.modernmywe.update.UpdateState
import java.util.Locale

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
    LaunchedEffect(Unit) { if (state is UpdateState.Idle) onCheck() }

    AppBottomSheet(title = stringResource(R.string.app_update), onDismiss = onDismiss) {
        when (state) {
            is UpdateState.Idle, is UpdateState.Checking -> Row(
                Modifier.fillMaxWidth().padding(vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(Modifier.size(18.dp), color = c.accent, strokeWidth = 2.dp)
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
                            painterResource(Oui.checked),
                            contentDescription = null,
                            tint = c.primarySoftInk,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Body(stringResource(R.string.update_up_to_date), 16f, c.ink, FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        Body(stringResource(R.string.update_current_version, state.currentVersion), 12.5f, c.sec)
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
                    Body(apkSize(state.apkSizeBytes), 12.5f, c.sec, FontWeight.Medium)
                }
                if (state.releaseNotes.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    val notesShape = RoundedCornerShape(14.dp)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                            .clip(notesShape)
                            .background(c.fieldBg)
                            .border(1.dp, c.divider, notesShape)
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
                    15f,
                    c.ink,
                    FontWeight.SemiBold,
                    tabular = true,
                )
                Spacer(Modifier.height(10.dp))
                ProgressBar(state.progress.coerceIn(0f, 1f), height = 8.dp)
                Spacer(Modifier.height(8.dp))
                Body(
                    stringResource(
                        R.string.update_progress_sizes,
                        megabytes(state.downloadedBytes),
                        megabytes(state.totalBytes),
                    ),
                    12f,
                    c.sec,
                    tabular = true,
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
                Body(stringResource(R.string.update_ready), 16f, c.ink, FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Body(stringResource(R.string.update_ready_body), 12.5f, c.sec)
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

@Composable
fun AboutSheet(onCheckUpdates: () -> Unit, onOpenGitHub: () -> Unit, onDismiss: () -> Unit) {
    val c = appColors()
    AppBottomSheet(title = stringResource(R.string.about_title), onDismiss = onDismiss) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painterResource(R.drawable.we_mark),
                contentDescription = null,
                modifier = Modifier.size(64.dp).clip(CircleShape),
            )
            Spacer(Modifier.height(12.dp))
            Body(stringResource(R.string.app_name), 20f, c.ink, FontWeight.Bold, align = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Pill(
                stringResource(R.string.update_version_pill_single, BuildConfig.VERSION_NAME),
                c.primarySoft,
                c.primarySoftInk,
            )
            Spacer(Modifier.height(14.dp))
            Body(stringResource(R.string.about_description), 13f, c.sec, align = TextAlign.Center)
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

@Composable
private fun QuietLink(text: String, onClick: () -> Unit) {
    val c = appColors()
    Clickable(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            Body(text, 13.5f, c.accent, FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ErrorBoxText(message: String) {
    val c = appColors()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.errorBg)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(painterResource(Oui.error), contentDescription = null, tint = c.errorInk, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Body(message, 13f, c.errorInk, FontWeight.Medium, Modifier.weight(1f))
    }
}

private fun megabytes(bytes: Long): String =
    String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))

private fun apkSize(bytes: Long): String = if (bytes > 0) megabytes(bytes) else ""
