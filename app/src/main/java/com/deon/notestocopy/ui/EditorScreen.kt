package com.deon.notestocopy.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deon.notestocopy.data.Category
import com.deon.notestocopy.data.Note

/**
 * Add / Edit note screen. [existing] is null for a new note.
 * Warns before discarding unsaved changes (back button and Cancel).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    viewModel: NotesViewModel,
    existing: Note?,
    categories: List<Category>,
    noteCounts: Map<Long?, Int> = emptyMap(),
    onDone: () -> Unit
) {
    // Categories with notes first, empty categories last.
    val orderedCategories = androidx.compose.runtime.remember(categories, noteCounts) {
        com.deon.notestocopy.data.orderCategoriesEmptyLast(categories, noteCounts)
    }
    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var content by remember(existing?.id) { mutableStateOf(existing?.content.orEmpty()) }
    var categoryId by remember(existing?.id) { mutableStateOf(existing?.categoryId) }
    var isFavorite by remember(existing?.id) { mutableStateOf(existing?.isFavorite ?: false) }
    var isPinned by remember(existing?.id) { mutableStateOf(existing?.isPinned ?: false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showNewCategoryDialog by remember { mutableStateOf(false) }

    val isDirty = title != (existing?.title.orEmpty()) ||
        content != (existing?.content.orEmpty()) ||
        categoryId != existing?.categoryId ||
        isFavorite != (existing?.isFavorite ?: false) ||
        isPinned != (existing?.isPinned ?: false)

    fun attemptLeave() {
        if (isDirty) showDiscardDialog = true else onDone()
    }

    BackHandler { attemptLeave() }

    val titleFocus = remember { FocusRequester() }
    val contentFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        // New note: start at the title. Editing: jump into the content.
        if (existing == null) titleFocus.requestFocus() else contentFocus.requestFocus()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "Add note" else "Edit note") },
                navigationIcon = {
                    IconButton(onClick = { attemptLeave() }) {
                        Icon(AppIcons.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        enabled = title.isNotBlank() || content.isNotBlank(),
                        onClick = {
                            val now = System.currentTimeMillis()
                            val note = Note(
                                id = existing?.id ?: 0,
                                title = title.trim().ifBlank {
                                    content.lineSequence().firstOrNull()
                                        ?.trim()?.take(60)?.ifBlank { null }
                                        ?: "Untitled"
                                },
                                content = content,
                                categoryId = categoryId,
                                isFavorite = isFavorite,
                                isPinned = isPinned,
                                createdAt = existing?.createdAt ?: now,
                                modifiedAt = now,
                                sortOrder = existing?.sortOrder ?: 0
                            )
                            viewModel.saveNote(note) { onDone() }
                        }
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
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
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                placeholder = { Text("e.g. Thanks Message") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(titleFocus)
            )
            Spacer(Modifier.height(14.dp))
            Text("Category", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            LazyRow(
                contentPadding = PaddingValues(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = categoryId == null,
                        onClick = { categoryId = null },
                        label = { Text("Uncategorized") }
                    )
                }
                items(orderedCategories, key = { it.id }) { category ->
                    val label = if (category.emoji.isNotBlank()) {
                        "${category.emoji} ${category.name}"
                    } else category.name
                    FilterChip(
                        selected = categoryId == category.id,
                        onClick = { categoryId = category.id },
                        label = { Text(label) }
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { showNewCategoryDialog = true },
                        label = { Text("+ New category") }
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Note text") },
                placeholder = { Text("Type or paste the text you want to copy…") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .focusRequester(contentFocus)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (isFavorite) AppIcons.Star else AppIcons.StarBorder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(10.dp))
                Text("Favorite", modifier = Modifier.weight(1f))
                Switch(checked = isFavorite, onCheckedChange = { isFavorite = it })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (isPinned) AppIcons.Pin else AppIcons.PinBorder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(10.dp))
                Text("Pin to top", modifier = Modifier.weight(1f))
                Switch(checked = isPinned, onCheckedChange = { isPinned = it })
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { attemptLeave() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("Cancel") }
                Spacer(Modifier.width(12.dp))
                Button(
                    enabled = title.isNotBlank() || content.isNotBlank(),
                    onClick = {
                        val now = System.currentTimeMillis()
                        val note = Note(
                            id = existing?.id ?: 0,
                            title = title.trim().ifBlank {
                                content.lineSequence().firstOrNull()
                                    ?.trim()?.take(60)?.ifBlank { null }
                                    ?: "Untitled"
                            },
                            content = content,
                            categoryId = categoryId,
                            isFavorite = isFavorite,
                            isPinned = isPinned,
                            createdAt = existing?.createdAt ?: now,
                            modifiedAt = now,
                            sortOrder = existing?.sortOrder ?: 0
                        )
                        viewModel.saveNote(note) { onDone() }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Brand.Indigo,
                        contentColor = Brand.OnIndigo
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(AppIcons.Check, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Save note", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard changes?") },
            text = { Text("You have unsaved changes. Discard them?") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onDone()
                }) {
                    Text("Discard", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Keep editing")
                }
            }
        )
    }

    if (showNewCategoryDialog) {
        CategoryEditorDialog(
            existing = null,
            onSave = { category ->
                viewModel.saveCategory(category) { newId -> categoryId = newId }
                showNewCategoryDialog = false
            },
            onDismiss = { showNewCategoryDialog = false }
        )
    }
}
