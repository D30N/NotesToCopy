package com.deon.notestocopy.ui

import android.widget.Toast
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deon.notestocopy.data.Category
import com.deon.notestocopy.data.Note

/**
 * Full note view with a prominent Copy button and all note actions:
 * Copy, Edit, Delete, Favorite, Pin, Share, Duplicate.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreen(
    viewModel: NotesViewModel,
    note: Note,
    category: Category?,
    onBack: () -> Unit,
    onEdit: (Note) -> Unit
) {
    val context = LocalContext.current
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Note") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(AppIcons.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleFavorite(note) }) {
                        Icon(
                            if (note.isFavorite) AppIcons.Star else AppIcons.StarBorder,
                            contentDescription = if (note.isFavorite) {
                                "Remove from favorites"
                            } else "Add to favorites",
                            tint = if (note.isFavorite) Color(0xFFF5A623)
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { viewModel.togglePinned(note) }) {
                        Icon(
                            if (note.isPinned) AppIcons.Pin else AppIcons.PinBorder,
                            contentDescription = if (note.isPinned) "Unpin" else "Pin",
                            tint = if (note.isPinned) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onEdit(note) }) {
                        Icon(AppIcons.Edit, contentDescription = "Edit note")
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(AppIcons.Delete, contentDescription = "Delete note")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Text(
                text = note.title.ifBlank { "Untitled" },
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.height(10.dp))
            CategoryLabel(category)
            Spacer(Modifier.height(16.dp))
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SelectionContainer {
                    Text(
                        text = note.content,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Created: ${formatDate(note.createdAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Last modified: ${formatDate(note.modifiedAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { copyNoteToClipboard(context, note) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Brand.Indigo,
                    contentColor = Brand.OnIndigo
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Icon(AppIcons.Copy, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Copy text", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { shareNote(context, note) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(AppIcons.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
                Spacer(Modifier.width(12.dp))
                OutlinedButton(
                    onClick = {
                        viewModel.duplicateNote(note) {
                            Toast.makeText(context, "Note duplicated", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(AppIcons.Duplicate, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Duplicate")
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { onEdit(note) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(AppIcons.Edit, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Edit note")
            }
        }
    }

    if (showDeleteDialog) {
        ConfirmDialog(
            title = "Delete note?",
            message = "\"${note.title.ifBlank { "Untitled" }}\" will be deleted permanently.",
            confirmLabel = "Delete",
            onConfirm = {
                showDeleteDialog = false
                viewModel.deleteNote(note)
                onBack()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}
