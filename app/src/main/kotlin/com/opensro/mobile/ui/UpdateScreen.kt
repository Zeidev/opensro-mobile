package com.opensro.mobile.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.opensro.mobile.update.UpdateChecker
import com.opensro.mobile.update.UpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val UPDATE_POLL_MS = 15 * 60 * 1000L

/**
 * Checks GitHub for a newer release on launch and every 15 minutes. A release found at launch covers
 * the game with the update screen; one found later shows a small "update available" chip instead.
 */
@Composable
fun UpdateGate() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<UpdateInfo?>(null) }
    var currentVersion by remember { mutableStateOf("") }
    var downloading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var apk by remember { mutableStateOf<File?>(null) }
    var showDetails by remember { mutableStateOf(false) }
    var dismissedVersion by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val pkg = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }.getOrNull()
        val version = pkg?.versionName.orEmpty()
        val installedAt = pkg?.lastUpdateTime ?: 0L
        currentVersion = version
        var firstCheck = true
        while (true) {
            val found = withContext(Dispatchers.IO) { UpdateChecker.fetchLatest(version, installedAt) }
            if (found != null) {
                update = found
                if (firstCheck) showDetails = true
            }
            firstCheck = false
            delay(UPDATE_POLL_MS)
        }
    }

    val info = update
    if (info == null || info.version == dismissedVersion) return

    if (!showDetails) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 12.dp, end = 16.dp),
            contentAlignment = Alignment.TopEnd,
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SroColors.Surface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, SroColors.GoldDim.copy(alpha = 0.8f)),
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier.clickable { showDetails = true }
                        .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(SroColors.GoldPrimary))
                    Text("Update ${info.version} available", style = MaterialTheme.typography.labelMedium, color = SroColors.TextPrimary)
                    Text("Update", style = MaterialTheme.typography.labelMedium, color = SroColors.GoldPrimary, fontWeight = FontWeight.SemiBold)
                    IconButton(
                        onClick = { dismissedVersion = info.version },
                        modifier = Modifier.size(30.dp),
                    ) { Icon(Icons.Filled.Close, contentDescription = "Dismiss update", tint = SroColors.TextMuted) }
                }
            }
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SroColors.Background.copy(alpha = 0.97f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = SroColors.Surface,
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    "Update available",
                    style = MaterialTheme.typography.headlineSmall,
                    color = SroColors.TextPrimary,
                )
                Text(
                    if (currentVersion.isNotBlank()) "Version ${info.version} is ready. You have $currentVersion." else "Version ${info.version} is ready.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SroColors.TextMuted,
                )
                if (info.notes.isNotBlank()) {
                    Text(
                        "What's new",
                        style = MaterialTheme.typography.labelMedium,
                        color = SroColors.GoldPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        info.notes.take(1500),
                        style = MaterialTheme.typography.bodySmall,
                        color = SroColors.TextPrimary,
                        modifier = Modifier
                            .heightIn(max = 180.dp)
                            .verticalScroll(rememberScrollState()),
                    )
                }
                if (downloading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = SroColors.GoldPrimary,
                        trackColor = SroColors.SurfaceVariant,
                    )
                }
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = SroColors.Danger) }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { dismissedVersion = info.version },
                        enabled = !downloading,
                        modifier = Modifier.weight(1f),
                    ) { Text("Later", color = SroColors.TextPrimary) }
                    Button(
                        onClick = {
                            error = null
                            scope.launch {
                                val file = apk ?: run {
                                    downloading = true
                                    runCatching {
                                        withContext(Dispatchers.IO) { UpdateChecker.downloadApk(context, info) }
                                    }.onFailure {
                                        error = it.message?.takeIf { m -> m.isNotBlank() } ?: "Download failed."
                                    }.getOrNull()?.also { apk = it }
                                }
                                downloading = false
                                if (file != null && !UpdateChecker.install(context, file)) {
                                    error = "Allow installs from this app, then tap Update again."
                                }
                            }
                        },
                        enabled = !downloading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SroColors.GoldPrimary,
                            contentColor = Color(0xFF1B1405),
                        ),
                        modifier = Modifier.weight(1f),
                    ) { Text(if (apk != null) "Install update" else "Update now", fontWeight = FontWeight.SemiBold) }
                }
                Text(
                    "The game opens again after the update is installed.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SroColors.TextMuted,
                )
            }
        }
    }
}
