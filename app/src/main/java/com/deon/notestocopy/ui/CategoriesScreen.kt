package com.deon.notestocopy.ui

import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deon.notestocopy.data.Category
import com.deon.notestocopy.data.Note
import com.deon.notestocopy.data.noteCountsByCategory
import com.deon.notestocopy.data.orderCategoriesEmptyLast

/**
 * Category management: create, rename/recolor, delete (notes move to
 * Uncategorized), with note counts.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CategoriesScreen(
    viewModel: NotesViewModel,
    categories: List<Category>,
    notes: List<Note>,
    onBack: () -> Unit
) {
    val counts = remember(notes) { noteCountsByCategory(notes) }
    var editing by remember { mutableStateOf<Category?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Category?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Categories") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(AppIcons.ArrowBack, contentDescription = "Back")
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
            Text(
                text = "Organize your notes. Deleting a category never deletes " +
                    "its notes — they move to Uncategorized.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            // Categories with notes first, empty categories last.
            val ordered = orderCategoriesEmptyLast(categories, counts)
            val nonEmpty = ordered.filter { (counts[it.id] ?: 0) > 0 }
            val empty = ordered.filter { (counts[it.id] ?: 0) == 0 }
            val uncategorizedCount = counts[null] ?: 0
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(nonEmpty, key = { it.id }) { category ->
                    CategoryRow(
                        category = category,
                        count = counts[category.id] ?: 0,
                        onEdit = { editing = category },
                        onDelete = { deleting = category },
                        modifier = Modifier.animateItemPlacement(tween(220))
                    )
                }
                if (uncategorizedCount > 0) {
                    item(key = "uncategorized") {
                        UncategorizedRow(
                            uncategorizedCount,
                            Modifier.animateItemPlacement(tween(220))
                        )
                    }
                }
                items(empty, key = { it.id }) { category ->
                    CategoryRow(
                        category = category,
                        count = 0,
                        onEdit = { editing = category },
                        onDelete = { deleting = category },
                        modifier = Modifier.animateItemPlacement(tween(220))
                    )
                }
                if (uncategorizedCount == 0) {
                    item(key = "uncategorized") {
                        UncategorizedRow(
                            0,
                            Modifier.animateItemPlacement(tween(220))
                        )
                    }
                }
            }
            Button(
                onClick = { creating = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Brand.Indigo,
                    contentColor = Brand.OnIndigo
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(AppIcons.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("New category", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (creating) {
        CategoryEditorDialog(
            existing = null,
            onSave = { category ->
                viewModel.saveCategory(category)
                creating = false
            },
            onDismiss = { creating = false }
        )
    }

    editing?.let { category ->
        CategoryEditorDialog(
            existing = category,
            onSave = { updated ->
                viewModel.saveCategory(updated)
                editing = null
            },
            onDismiss = { editing = null }
        )
    }

    deleting?.let { category ->
        val count = counts[category.id] ?: 0
        ConfirmDialog(
            title = "Delete category?",
            message = "\"${category.name}\" will be deleted. Its $count " +
                (if (count == 1) "note" else "notes") +
                " will move to Uncategorized — nothing is deleted.",
            confirmLabel = "Delete category",
            onConfirm = {
                viewModel.deleteCategory(category)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun CategoryRow(
    category: Category,
    count: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(category.colorArgb)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = category.emoji.ifBlank { "🏷️" },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = if (count == 1) "1 note" else "$count notes",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onEdit) {
                Icon(
                    AppIcons.Edit,
                    contentDescription = "Edit ${category.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    AppIcons.Delete,
                    contentDescription = "Delete ${category.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun UncategorizedRow(count: Int, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant),
                contentAlignment = Alignment.Center
            ) {
                Text("📂", style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "Uncategorized",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = if (count == 1) "1 note" else "$count notes",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
