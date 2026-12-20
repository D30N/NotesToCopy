package com.deon.notestocopy.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deon.notestocopy.data.Category
import com.deon.notestocopy.data.CategoryPalette
import com.deon.notestocopy.data.Note
import com.deon.notestocopy.data.ViewStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Copy the full note content to the clipboard, preserving formatting. */
fun copyNoteToClipboard(context: Context, note: Note) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(note.title, note.content))
    Toast.makeText(context, "Copied to clipboard!", Toast.LENGTH_SHORT).show()
}

fun shareNote(context: Context, note: Note) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, note.title)
        putExtra(Intent.EXTRA_TEXT, note.content)
    }
    context.startActivity(Intent.createChooser(intent, "Share note"))
}

fun formatDate(millis: Long): String =
    SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault()).format(Date(millis))

@Composable
fun CategoryLabel(category: Category?, modifier: Modifier = Modifier) {
    val targetColor = category?.let { Color(it.colorArgb) }
        ?: MaterialTheme.colorScheme.outline
    val color by animateColorAsState(targetColor, label = "categoryColor")
    val label = category?.let {
        if (it.emoji.isNotBlank()) "${it.emoji} ${it.name}" else it.name
    } ?: "Uncategorized"
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.35f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Actions a note card can trigger. Copy/favorite never open the details. */
data class NoteActions(
    val onOpen: (Note) -> Unit,
    val onToggleFavorite: (Note) -> Unit,
    val onTogglePinned: (Note) -> Unit,
    val onEdit: (Note) -> Unit,
    val onDuplicate: (Note) -> Unit,
    val onDeleteRequest: (Note) -> Unit
)

@Composable
fun NoteCard(
    note: Note,
    category: Category?,
    viewStyle: ViewStyle,
    actions: NoteActions,
    modifier: Modifier = Modifier,
    /** Raised while the card is being drag-reordered. */
    isDragging: Boolean = false
) {
    val context = LocalContext.current
    val accent = category?.let { Color(it.colorArgb) } ?: MaterialTheme.colorScheme.outlineVariant
    Card(
        modifier = modifier.clickable { actions.onOpen(note) },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDragging) 12.dp else 2.dp)
    ) {
        Column {
            // Pastel category accent strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .background(accent)
            )
            when (viewStyle) {
                ViewStyle.LIST -> ListCardContent(note, category, actions) {
                    copyNoteToClipboard(context, note)
                }
                ViewStyle.GRID_2 -> GridCardContent(note, category, actions, compact = false) {
                    copyNoteToClipboard(context, note)
                }
                ViewStyle.GRID_3 -> GridCardContent(note, category, actions, compact = true) {
                    copyNoteToClipboard(context, note)
                }
            }
        }
    }
}

@Composable
private fun FavoriteButton(note: Note, actions: NoteActions, modifier: Modifier = Modifier) {
    val scale by animateFloatAsState(
        targetValue = if (note.isFavorite) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f),
        label = "favoriteScale"
    )
    IconButton(onClick = { actions.onToggleFavorite(note) }, modifier = modifier) {
        Icon(
            imageVector = if (note.isFavorite) AppIcons.Star else AppIcons.StarBorder,
            contentDescription = if (note.isFavorite) "Remove from favorites" else "Add to favorites",
            tint = if (note.isFavorite) Color(0xFFF5A623)
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale }
        )
    }
}

@Composable
private fun CopyButton(onCopy: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onCopy, modifier = modifier) {
        Icon(
            imageVector = AppIcons.Copy,
            contentDescription = "Copy note",
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PinIndicator() {
    Icon(
        imageVector = AppIcons.Pin,
        contentDescription = "Pinned",
        tint = MaterialTheme.colorScheme.tertiary,
        modifier = Modifier.size(16.dp)
    )
}

@Composable
private fun NoteOverflowMenu(note: Note, actions: NoteActions) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = AppIcons.MoreVert,
                contentDescription = "More actions",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            MenuItem(AppIcons.Edit, "Edit") { expanded = false; actions.onEdit(note) }
            MenuItem(AppIcons.Duplicate, "Duplicate") { expanded = false; actions.onDuplicate(note) }
            MenuItem(
                AppIcons.Pin,
                if (note.isPinned) "Unpin" else "Pin"
            ) { expanded = false; actions.onTogglePinned(note) }
            MenuItem(
                if (note.isFavorite) AppIcons.Star else AppIcons.StarBorder,
                if (note.isFavorite) "Remove from favorites" else "Add to favorites"
            ) { expanded = false; actions.onToggleFavorite(note) }
            MenuItem(AppIcons.Share, "Share") { expanded = false; shareNote(context, note) }
            HorizontalDivider()
            MenuItem(AppIcons.Delete, "Delete") { expanded = false; actions.onDeleteRequest(note) }
        }
    }
}

@Composable
private fun MenuItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = onClick
    )
}

@Composable
private fun ListCardContent(
    note: Note,
    category: Category?,
    actions: NoteActions,
    onCopy: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (note.isPinned) {
                    PinIndicator()
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = note.title.ifBlank { "Untitled" },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = note.content,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            CategoryLabel(category)
        }
        FavoriteButton(note, actions)
        CopyButton(onCopy)
        NoteOverflowMenu(note, actions)
    }
}

@Composable
private fun GridCardContent(
    note: Note,
    category: Category?,
    actions: NoteActions,
    compact: Boolean,
    onCopy: () -> Unit
) {
    val padding = if (compact) 10.dp else 14.dp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(padding)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (note.isPinned) {
                PinIndicator()
                Spacer(Modifier.width(3.dp))
            }
            Text(
                text = note.title.ifBlank { "Untitled" },
                style = if (compact) MaterialTheme.typography.titleSmall
                else MaterialTheme.typography.titleMedium,
                maxLines = if (compact) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            FavoriteButton(
                note, actions,
                modifier = Modifier.size(if (compact) 34.dp else 40.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = note.content,
            style = if (compact) MaterialTheme.typography.bodySmall
            else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (compact) 4 else 5,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.height(if (compact) 64.dp else 100.dp)
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!compact) {
                CategoryLabel(category, modifier = Modifier.weight(1f, fill = false))
                Spacer(Modifier.weight(1f))
            } else {
                // Compact: just the category color dot to save space.
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(
                            category?.let { Color(it.colorArgb) }
                                ?: MaterialTheme.colorScheme.outline
                        )
                )
                Spacer(Modifier.weight(1f))
            }
            if (!compact) NoteOverflowMenu(note, actions)
            CopyButton(onCopy, modifier = Modifier.size(if (compact) 36.dp else 44.dp))
        }
    }
}

@Composable
fun EmptyState(
    emoji: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = emoji, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/**
 * Create/rename category dialog with name, optional emoji and color picker.
 * [existing] is null when creating.
 */
@Composable
fun CategoryEditorDialog(
    existing: Category?,
    onSave: (Category) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var emoji by remember { mutableStateOf(existing?.emoji.orEmpty()) }
    var colorArgb by remember {
        mutableStateOf(existing?.colorArgb ?: CategoryPalette.colors.first())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New category" else "Edit category") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = emoji,
                    onValueChange = { if (it.length <= 4) emoji = it },
                    label = { Text("Emoji (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(14.dp))
                Text("Color", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                // Color palette, 6 per row
                CategoryPalette.colors.chunked(6).forEach { rowColors ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowColors.forEach { color ->
                            val selected = color == colorArgb
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(color))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    )
                                    .clickable { colorArgb = color },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        AppIcons.Check,
                                        contentDescription = "Selected color",
                                        tint = Brand.DeepIndigo,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        (existing ?: Category(name = "", colorArgb = colorArgb)).copy(
                            name = name.trim(),
                            emoji = emoji.trim(),
                            colorArgb = colorArgb
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
