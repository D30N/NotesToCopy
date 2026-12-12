package com.deon.notestocopy.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.deon.notestocopy.data.InstallResult
import com.deon.notestocopy.data.UpdateChecker
import com.deon.notestocopy.data.UpdateInstaller

/**
 * App-level in-app update dialogs: update available, downloading with
 * progress, install-permission explanation and errors. The UpToDate result
 * of a manual check is reported as a toast in Settings instead.
 */
@Composable
fun UpdateDialogHost(viewModel: NotesViewModel) {
    val state by viewModel.updateState.collectAsState()
    val context = LocalContext.current

    // Once the APK is downloaded and verified, launch the system installer
    // right away. If the install permission is missing, explain first.
    LaunchedEffect(state) {
        val ready = state as? UpdateUiState.ReadyToInstall ?: return@LaunchedEffect
        when (UpdateInstaller.install(context, ready.file)) {
            InstallResult.LAUNCHED -> viewModel.dismissUpdate()
            InstallResult.NEEDS_PERMISSION ->
                viewModel.onInstallPermissionNeeded(ready.info, ready.file)
        }
    }

    when (val current = state) {
        is UpdateUiState.Available -> {
            val installed = UpdateChecker.installedVersionName(context)
            AlertDialog(
                onDismissRequest = { viewModel.dismissUpdate() },
                title = { Text("Update available") },
                text = {
                    Column {
                        Text(
                            "Notes to Copy ${current.info.versionName} is available" +
                                if (installed.isNotBlank()) " (you have $installed)." else "."
                        )
                        if (current.info.changelog.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                current.info.changelog,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.downloadUpdate(current.info) }) {
                        Text("Update")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissUpdate() }) {
                        Text("Later")
                    }
                }
            )
        }

        is UpdateUiState.Downloading -> {
            AlertDialog(
                onDismissRequest = { /* wait for the download */ },
                title = { Text("Downloading update…") },
                text = {
                    Column {
                        val progress = current.progress
                        if (progress != null) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "${(progress * 100).toInt()}%",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                },
                confirmButton = {}
            )
        }

        is UpdateUiState.NeedsInstallPermission -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissUpdate() },
                title = { Text("Allow installing updates") },
                text = {
                    Text(
                        "To install the update, Android needs your permission " +
                            "for Notes to Copy to install apps. Tap Open settings, " +
                            "turn on \"Allow from this source\", then come back — " +
                            "the installer will open."
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        UpdateInstaller.openInstallPermissionSettings(context)
                        viewModel.retryInstall(current.info, current.file)
                    }) { Text("Open settings") }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissUpdate() }) {
                        Text("Later")
                    }
                }
            )
        }

        is UpdateUiState.Error -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissUpdate() },
                title = { Text("Update") },
                text = { Text(current.message) },
                confirmButton = {
                    if (current.info != null) {
                        TextButton(onClick = { viewModel.downloadUpdate(current.info) }) {
                            Text("Try again")
                        }
                    } else {
                        TextButton(onClick = { viewModel.dismissUpdate() }) {
                            Text("OK")
                        }
                    }
                },
                dismissButton = {
                    if (current.info != null) {
                        TextButton(onClick = { viewModel.dismissUpdate() }) {
                            Text("Later")
                        }
                    }
                }
            )
        }

        // Idle / Checking / UpToDate / ReadyToInstall: no dialog here.
        else -> Unit
    }
}
