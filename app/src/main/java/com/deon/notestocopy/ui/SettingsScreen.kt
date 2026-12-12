package com.deon.notestocopy.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.deon.notestocopy.BuildConfig
import com.deon.notestocopy.data.SortOrder
import com.deon.notestocopy.data.ThemeMode
import com.deon.notestocopy.data.UserPreferences
import com.deon.notestocopy.data.ViewStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Settings: theme, default view style, default sorting, categories,
 * backup/restore (Storage Access Framework), sample notes, about, version.
 */
@Composable
fun SettingsScreen(
    viewModel: NotesViewModel,
    preferences: UserPreferences,
    noteCount: Int,
    categoryCount: Int,
    onOpenCategories: () -> Unit
) {
    val context = LocalContext.current
    var showThemeDialog by remember { mutableStateOf(false) }
    var showViewDialog by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    val updateState by viewModel.updateState.collectAsState()

    // Manual-check result: up to date is a toast; an available update and
    // errors are shown as dialogs by UpdateDialogHost at the app level.
    LaunchedEffect(updateState) {
        if (updateState is UpdateUiState.UpToDate) {
            Toast.makeText(
                context,
                "You're up to date (${BuildConfig.VERSION_NAME})",
                Toast.LENGTH_SHORT
            ).show()
            viewModel.dismissUpdate()
        }
    }

    // Export: user picks where the JSON backup goes (SAF CreateDocument).
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(
                onReady = { json ->
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: throw IllegalStateException("Could not open the file")
                        Toast.makeText(context, "Backup exported", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(
                            context,
                            "Export failed: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                onError = { message ->
                    Toast.makeText(context, "Export failed: $message", Toast.LENGTH_LONG).show()
                }
            )
        }
    }

    // Import: user picks a backup file (SAF OpenDocument); notes are merged.
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val json = try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    input.readBytes().toString(Charsets.UTF_8)
                }
            } catch (e: Exception) {
                null
            }
            if (json == null) {
                Toast.makeText(context, "Could not read that file", Toast.LENGTH_LONG).show()
            } else {
                viewModel.importBackup(
                    json = json,
                    onDone = { result ->
                        Toast.makeText(
                            context,
                            "Imported ${result.notesImported} notes" +
                                (if (result.notesSkipped > 0) {
                                    ", skipped ${result.notesSkipped} duplicates/invalid"
                                } else "") +
                                (if (result.categoriesCreated > 0) {
                                    ", created ${result.categoriesCreated} categories"
                                } else ""),
                            Toast.LENGTH_LONG
                        ).show()
                    },
                    onError = { message ->
                        Toast.makeText(context, "Import failed: $message", Toast.LENGTH_LONG)
                            .show()
                    }
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "$noteCount notes · $categoryCount categories · stored only on this device",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))

        SettingsSection("Appearance") {
            SettingsRow(
                icon = AppIcons.StarBorder,
                title = "Theme",
                subtitle = when (preferences.themeMode) {
                    ThemeMode.LIGHT -> "Light"
                    ThemeMode.DARK -> "Dark"
                    ThemeMode.SYSTEM -> "System default"
                },
                onClick = { showThemeDialog = true }
            )
            HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
            SettingsRow(
                icon = when (preferences.viewStyle) {
                    ViewStyle.LIST -> AppIcons.ViewList
                    ViewStyle.GRID_2 -> AppIcons.Grid2
                    ViewStyle.GRID_3 -> AppIcons.Grid3
                },
                title = "Default view style",
                subtitle = when (preferences.viewStyle) {
                    ViewStyle.LIST -> "List"
                    ViewStyle.GRID_2 -> "Grid · 2 columns"
                    ViewStyle.GRID_3 -> "Grid · 3 columns"
                },
                onClick = { showViewDialog = true }
            )
            HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
            SettingsRow(
                icon = AppIcons.Sort,
                title = "Default sorting",
                subtitle = when (preferences.sortOrder) {
                    SortOrder.RECENT_CREATED -> "Recently created"
                    SortOrder.RECENT_MODIFIED -> "Recently modified"
                    SortOrder.TITLE_AZ -> "Title A–Z"
                    SortOrder.TITLE_ZA -> "Title Z–A"
                    SortOrder.CUSTOM -> "Custom order (drag to rearrange)"
                },
                onClick = { showSortDialog = true }
            )
        }

        Spacer(Modifier.height(16.dp))
        SettingsSection("Notes") {
            SettingsRow(
                icon = AppIcons.Folder,
                title = "Manage categories",
                subtitle = "Create, rename, recolor or delete categories",
                onClick = onOpenCategories
            )
            // Sample notes are only offered while there are zero notes.
            if (noteCount == 0) {
                HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
                SettingsRow(
                    icon = AppIcons.Add,
                    title = "Add sample notes",
                    subtitle = "Adds the demo quick-reply notes",
                    onClick = {
                        viewModel.addSampleNotes { added ->
                            Toast.makeText(
                                context,
                                if (added > 0) "Added $added sample notes"
                                else "Sample notes can only be added when you have no notes",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        SettingsSection("Backup & restore") {
            SettingsRow(
                icon = AppIcons.Upload,
                title = "Export backup",
                subtitle = "Save all notes and categories as a JSON file",
                onClick = {
                    val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                    exportLauncher.launch("notes-to-copy-backup-$stamp.json")
                }
            )
            HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
            SettingsRow(
                icon = AppIcons.Download,
                title = "Import backup",
                subtitle = "Merge a backup file — existing notes are never overwritten",
                onClick = {
                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
            )
        }

        Spacer(Modifier.height(16.dp))
        SettingsSection("About") {
            SettingsRow(
                icon = AppIcons.Info,
                title = "About Notes to Copy",
                subtitle = "Your ready-to-copy notes & texts.",
                onClick = { showAboutDialog = true }
            )
            HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
            SettingsRow(
                icon = AppIcons.Download,
                title = "Check for updates",
                subtitle = when (updateState) {
                    is UpdateUiState.Checking -> "Checking…"
                    is UpdateUiState.Downloading -> "Downloading update…"
                    else -> "Version ${BuildConfig.VERSION_NAME}"
                },
                onClick = { viewModel.checkForUpdates() }
            )
            HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
            SettingsRow(
                icon = AppIcons.Check,
                title = "App version",
                subtitle = BuildConfig.VERSION_NAME,
                onClick = null
            )
        }

        Spacer(Modifier.height(28.dp))
        CreditLink()
        Spacer(Modifier.height(32.dp))
    }

    if (showThemeDialog) {
        ChoiceDialog(
            title = "Theme",
            options = listOf(
                ThemeMode.SYSTEM to "System default",
                ThemeMode.LIGHT to "Light",
                ThemeMode.DARK to "Dark"
            ),
            selected = preferences.themeMode,
            onSelect = {
                viewModel.setThemeMode(it)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }
    if (showViewDialog) {
        ChoiceDialog(
            title = "Default view style",
            options = listOf(
                ViewStyle.LIST to "List",
                ViewStyle.GRID_2 to "Grid · 2 columns",
                ViewStyle.GRID_3 to "Grid · 3 columns"
            ),
            selected = preferences.viewStyle,
            onSelect = {
                viewModel.setViewStyle(it)
                showViewDialog = false
            },
            onDismiss = { showViewDialog = false }
        )
    }
    if (showSortDialog) {
        ChoiceDialog(
            title = "Default sorting",
            options = listOf(
                SortOrder.RECENT_MODIFIED to "Recently modified",
                SortOrder.RECENT_CREATED to "Recently created",
                SortOrder.TITLE_AZ to "Title A–Z",
                SortOrder.TITLE_ZA to "Title Z–A",
                SortOrder.CUSTOM to "Custom order (drag to rearrange)"
            ),
            selected = preferences.sortOrder,
            onSelect = {
                viewModel.setSortOrder(it)
                showSortDialog = false
            },
            onDismiss = { showSortDialog = false }
        )
    }
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("Notes to Copy") },
            text = {
                Column {
                    Text("Your ready-to-copy notes & texts.")
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Save messages, captions and replies you use often, then " +
                            "copy any of them with one tap. Everything works offline " +
                            "and stays on your device — no account needed."
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Version ${BuildConfig.VERSION_NAME}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    CreditLink()
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
            }
        )
    }
}

/** Whole-sentence clickable credit link, per the app credit rule. */
@Composable
fun CreditLink() {
    val context = LocalContext.current
    val linkColor = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
        Brand.LinkBlueDark
    } else {
        Brand.LinkBlue
    }
    Text(
        text = "This app was made by Deon",
        color = linkColor,
        style = MaterialTheme.typography.bodyMedium.copy(
            textDecoration = TextDecoration.Underline,
            fontWeight = FontWeight.Medium
        ),
        modifier = Modifier.clickable {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://deepakdeon.in"))
            )
        }
    )
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column { content() }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(value) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = value == selected,
                            onClick = { onSelect(value) }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
