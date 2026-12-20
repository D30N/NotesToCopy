package com.deon.notestocopy.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.deon.notestocopy.data.Category
import com.deon.notestocopy.data.CategoryFilter
import com.deon.notestocopy.data.Note
import com.deon.notestocopy.data.SortOrder
import com.deon.notestocopy.data.ViewStyle
import com.deon.notestocopy.data.filterNotes
import com.deon.notestocopy.data.noteCountsByCategory
import com.deon.notestocopy.data.orderCategoriesEmptyLast
import com.deon.notestocopy.data.sortNotes
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Bounds of a visible note item, in lazy-layout coordinates (px). */
private data class ItemBounds(
    val id: Long,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

/** Mutable drag-reorder state shared by the list and grid layouts. */
private class DragState {
    var draggingId by mutableStateOf<Long?>(null)
    var offset by mutableStateOf(Offset.Zero)
    var moved by mutableStateOf(false)
}

private enum class LayoutKey { SEARCH_EMPTY, FAVORITES_EMPTY, FILTER_EMPTY, EMPTY, LIST, GRID_2, GRID_3 }

/**
 * Home and Favorites share this screen; [favoritesOnly] switches the mode.
 * Search, category chips, view-style selector and sorting live here.
 *
 * On Home (no search, no category filter) notes can be long-press dragged
 * to rearrange them in every layout; the order is persisted and sorting
 * switches to Custom order. Pinned notes stay on top — an item can only be
 * dragged within its pinned/unpinned group.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NotesListScreen(
    viewModel: NotesViewModel,
    notes: List<Note>,
    categories: List<Category>,
    viewStyle: ViewStyle,
    sortOrder: SortOrder,
    favoritesOnly: Boolean,
    actions: NoteActions,
    onAddNote: () -> Unit,
    onOpenCategories: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf<CategoryFilter>(CategoryFilter.All) }
    var noteToDelete by remember { mutableStateOf<Note?>(null) }

    val countSource = remember(notes, favoritesOnly) {
        if (favoritesOnly) notes.filter { it.isFavorite } else notes
    }
    val counts = remember(countSource) { noteCountsByCategory(countSource) }
    val orderedCategories = remember(categories, counts) {
        orderCategoriesEmptyLast(categories, counts)
    }
    val visibleNotes = remember(notes, categories, filter, query, sortOrder, favoritesOnly) {
        sortNotes(
            filterNotes(notes, categories, filter, query, favoritesOnly),
            sortOrder
        )
    }
    val categoryById = remember(categories) { categories.associateBy { it.id } }
    val cardActions = actions.copy(onDeleteRequest = { noteToDelete = it })

    // Local order shown on screen; synced from the database whenever the
    // user is not mid-drag, so drag swaps can animate locally first.
    val displayNotes = remember { mutableStateListOf<Note>() }
    val drag = remember { DragState() }
    LaunchedEffect(visibleNotes) {
        if (drag.draggingId == null) {
            displayNotes.clear()
            displayNotes.addAll(visibleNotes)
        }
    }

    val dragEnabled = !favoritesOnly && query.isBlank() &&
        filter == CategoryFilter.All && displayNotes.size > 1

    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    var autoScrollJob by remember { mutableStateOf<Job?>(null) }

    fun autoScroll(state: ScrollableState, delta: Float) {
        if (autoScrollJob?.isActive == true) return
        autoScrollJob = scope.launch { state.scrollBy(delta) }
    }

    fun finishDrag() {
        if (drag.draggingId != null && drag.moved) {
            viewModel.reorderNotes(displayNotes.map { it.id })
        }
        drag.draggingId = null
        drag.offset = Offset.Zero
        drag.moved = false
    }

    fun onDrag(
        note: Note,
        amount: Offset,
        boundsProvider: () -> List<ItemBounds>,
        viewportHeight: () -> Int,
        scrollState: ScrollableState
    ) {
        drag.offset += amount
        val bounds = boundsProvider()
        val dragged = bounds.firstOrNull { it.id == note.id } ?: return
        val center = Offset(
            (dragged.left + dragged.right) / 2f + drag.offset.x,
            (dragged.top + dragged.bottom) / 2f + drag.offset.y
        )
        // Gentle auto-scroll near the top/bottom edges.
        val edge = 150f
        when {
            center.y < edge -> autoScroll(scrollState, -24f)
            center.y > viewportHeight() - edge -> autoScroll(scrollState, 24f)
        }
        val target = bounds.firstOrNull {
            center.x >= it.left && center.x <= it.right &&
                center.y >= it.top && center.y <= it.bottom
        } ?: return
        if (target.id == note.id) return
        val fromIndex = displayNotes.indexOfFirst { it.id == note.id }
        val toIndex = displayNotes.indexOfFirst { it.id == target.id }
        if (fromIndex < 0 || toIndex < 0) return
        // Pinned notes stay on top: never cross the pinned boundary.
        if (displayNotes[fromIndex].isPinned != displayNotes[toIndex].isPinned) return
        val item = displayNotes.removeAt(fromIndex)
        displayNotes.add(toIndex, item)
        // Keep the dragged card under the finger after the swap.
        drag.offset -= Offset(target.left - dragged.left, target.top - dragged.top)
        drag.moved = true
    }

    fun Modifier.noteDrag(
        note: Note,
        boundsProvider: () -> List<ItemBounds>,
        viewportHeight: () -> Int,
        scrollState: ScrollableState
    ): Modifier = pointerInput(note.id, dragEnabled) {
        if (!dragEnabled) return@pointerInput
        detectDragGesturesAfterLongPress(
            onDragStart = {
                drag.draggingId = note.id
                drag.offset = Offset.Zero
                drag.moved = false
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            onDragEnd = { finishDrag() },
            onDragCancel = { finishDrag() }
        ) { change, dragAmount ->
            change.consume()
            onDrag(note, dragAmount, boundsProvider, viewportHeight, scrollState)
        }
    }

    @Composable
    fun DraggableNoteCard(
        note: Note,
        modifier: Modifier,
        boundsProvider: () -> List<ItemBounds>,
        viewportHeight: () -> Int,
        scrollState: ScrollableState
    ) {
        val isDragging = drag.draggingId == note.id
        Box(
            modifier = modifier
                .then(if (isDragging) Modifier.zIndex(2f) else Modifier)
                .graphicsLayer {
                    if (isDragging) {
                        translationX = drag.offset.x
                        translationY = drag.offset.y
                        scaleX = 1.03f
                        scaleY = 1.03f
                    }
                }
                .noteDrag(note, boundsProvider, viewportHeight, scrollState)
        ) {
            NoteCard(
                note = note,
                category = note.categoryId?.let { categoryById[it] },
                viewStyle = viewStyle,
                actions = cardActions,
                modifier = Modifier.fillMaxWidth(),
                isDragging = isDragging
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header: title on one line, compact action icons, tagline below.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (favoritesOnly) "Favorites" else "Notes to Copy",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        searchActive = !searchActive
                        if (!searchActive) query = ""
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        if (searchActive) AppIcons.Close else AppIcons.Search,
                        contentDescription = if (searchActive) "Close search" else "Search notes"
                    )
                }
                ViewStyleMenu(viewStyle) { viewModel.setViewStyle(it) }
                SortMenu(sortOrder) { viewModel.setSortOrder(it) }
                IconButton(onClick = onOpenCategories, modifier = Modifier.size(40.dp)) {
                    Icon(AppIcons.Folder, contentDescription = "Manage categories")
                }
            }
            Text(
                text = if (favoritesOnly) "Your starred notes, ready to copy."
                else "Your ready-to-copy notes & texts.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        AnimatedVisibility(
            visible = searchActive,
            enter = expandVertically(tween(220)) + fadeIn(tween(220)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(150))
        ) {
            val focusRequester = remember { FocusRequester() }
            LaunchedEffect(Unit) { focusRequester.requestFocus() }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search title, text or category…") },
                leadingIcon = { Icon(AppIcons.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(AppIcons.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .focusRequester(focusRequester)
            )
        }

        // Category filter chips: All first, categories with notes next,
        // empty categories (and empty Uncategorized) last.
        val nonEmptyCategories = orderedCategories.filter { (counts[it.id] ?: 0) > 0 }
        val emptyCategories = orderedCategories.filter { (counts[it.id] ?: 0) == 0 }
        val uncategorizedCount = counts[null] ?: 0

        @Composable
        fun CategoryChip(category: Category, modifier: Modifier = Modifier) {
            val label = if (category.emoji.isNotBlank()) {
                "${category.emoji} ${category.name}"
            } else category.name
            FilterChip(
                selected = filter == CategoryFilter.Of(category.id),
                onClick = { filter = CategoryFilter.Of(category.id) },
                label = { Text("$label (${counts[category.id] ?: 0})") },
                modifier = modifier
            )
        }

        @Composable
        fun UncategorizedChip(modifier: Modifier = Modifier) {
            FilterChip(
                selected = filter == CategoryFilter.Uncategorized,
                onClick = { filter = CategoryFilter.Uncategorized },
                label = { Text("Uncategorized ($uncategorizedCount)") },
                modifier = modifier
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "all") {
                FilterChip(
                    selected = filter == CategoryFilter.All,
                    onClick = { filter = CategoryFilter.All },
                    label = { Text("All (${countSource.size})") },
                    modifier = Modifier.animateItemPlacement(tween(220))
                )
            }
            items(nonEmptyCategories, key = { it.id }) { category ->
                CategoryChip(category, Modifier.animateItemPlacement(tween(220)))
            }
            if (uncategorizedCount > 0) {
                item(key = "uncategorized") {
                    UncategorizedChip(Modifier.animateItemPlacement(tween(220)))
                }
            }
            items(emptyCategories, key = { it.id }) { category ->
                CategoryChip(category, Modifier.animateItemPlacement(tween(220)))
            }
            if (uncategorizedCount == 0) {
                item(key = "uncategorized") {
                    UncategorizedChip(Modifier.animateItemPlacement(tween(220)))
                }
            }
        }

        AnimatedVisibility(
            visible = dragEnabled,
            enter = expandVertically(tween(200)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(140))
        ) {
            Text(
                text = "Long-press a note and drag to rearrange.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
            )
        }

        // Notes in the selected layout, animated between layouts/states.
        val layoutKey = when {
            visibleNotes.isEmpty() && query.isNotBlank() -> LayoutKey.SEARCH_EMPTY
            visibleNotes.isEmpty() && favoritesOnly -> LayoutKey.FAVORITES_EMPTY
            visibleNotes.isEmpty() && notes.isEmpty() -> LayoutKey.EMPTY
            visibleNotes.isEmpty() -> LayoutKey.FILTER_EMPTY
            viewStyle == ViewStyle.LIST -> LayoutKey.LIST
            viewStyle == ViewStyle.GRID_2 -> LayoutKey.GRID_2
            else -> LayoutKey.GRID_3
        }
        Box(modifier = Modifier.weight(1f)) {
            AnimatedContent(
                targetState = layoutKey,
                transitionSpec = {
                    (fadeIn(tween(220)) + scaleIn(initialScale = 0.97f, animationSpec = tween(220)))
                        .togetherWith(fadeOut(tween(150)))
                },
                label = "notesLayout",
                modifier = Modifier.fillMaxSize()
            ) { layout ->
                when (layout) {
                    LayoutKey.SEARCH_EMPTY -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) { EmptyState(
                        emoji = "🔍",
                        title = "No notes found",
                        subtitle = "Nothing matches \"$query\". Try a different search.",
                        )
                    }
                    LayoutKey.FAVORITES_EMPTY -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) { EmptyState(
                        emoji = "⭐",
                        title = "No favorites yet",
                        subtitle = "Tap the star on any note to keep it here.",
                        )
                    }
                    LayoutKey.FILTER_EMPTY -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) { EmptyState(
                        emoji = "📂",
                        title = "No notes here yet",
                        subtitle = "This category is empty. Add a note or pick another category.",
                        )
                    }
                    LayoutKey.EMPTY -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                      Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        EmptyState(
                            emoji = "📝",
                            title = "No notes yet. Add your first note!",
                            subtitle = "Save texts you copy often and paste them anywhere in one tap."
                        )
                        Button(
                            onClick = onAddNote,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Brand.Indigo,
                                contentColor = Brand.OnIndigo
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(AppIcons.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Add note", fontWeight = FontWeight.Bold)
                        }
                        // Sample notes only while there are zero notes.
                        if (notes.isEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    viewModel.addSampleNotes { added ->
                                        Toast.makeText(
                                            context,
                                            if (added > 0) "Added $added sample notes"
                                            else "Sample notes can only be added when you have no notes",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                shape = RoundedCornerShape(14.dp)
                            ) { Text("Add sample notes") }
                        }
                      }
                    }
                    LayoutKey.LIST -> LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(displayNotes, key = { it.id }) { note ->
                            val isDragging = drag.draggingId == note.id
                            DraggableNoteCard(
                                note = note,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isDragging) Modifier
                                        else Modifier.animateItemPlacement(tween(220))
                                    ),
                                boundsProvider = {
                                    listState.layoutInfo.visibleItemsInfo.mapNotNull { info ->
                                        (info.key as? Long)?.let { id ->
                                            ItemBounds(
                                                id = id,
                                                left = 0f,
                                                top = info.offset.toFloat(),
                                                right = listState.layoutInfo.viewportSize.width.toFloat(),
                                                bottom = (info.offset + info.size).toFloat()
                                            )
                                        }
                                    }
                                },
                                viewportHeight = { listState.layoutInfo.viewportSize.height },
                                scrollState = listState
                            )
                        }
                        item(key = "spacer") { Spacer(Modifier.height(72.dp)) }
                    }
                    LayoutKey.GRID_2, LayoutKey.GRID_3 -> LazyVerticalGrid(
                        columns = GridCells.Fixed(if (layout == LayoutKey.GRID_2) 2 else 3),
                        state = gridState,
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(displayNotes, key = { it.id }) { note ->
                            val isDragging = drag.draggingId == note.id
                            DraggableNoteCard(
                                note = note,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isDragging) Modifier
                                        else Modifier.animateItemPlacement(tween(220))
                                    ),
                                boundsProvider = {
                                    gridState.layoutInfo.visibleItemsInfo.mapNotNull { info ->
                                        (info.key as? Long)?.let { id ->
                                            ItemBounds(
                                                id = id,
                                                left = info.offset.x.toFloat(),
                                                top = info.offset.y.toFloat(),
                                                right = (info.offset.x + info.size.width).toFloat(),
                                                bottom = (info.offset.y + info.size.height).toFloat()
                                            )
                                        }
                                    }
                                },
                                viewportHeight = { gridState.layoutInfo.viewportSize.height },
                                scrollState = gridState
                            )
                        }
                        item(key = "spacer") { Spacer(Modifier.height(72.dp)) }
                    }
                }
            }
        }
    }

    noteToDelete?.let { note ->
        ConfirmDialog(
            title = "Delete note?",
            message = "\"${note.title.ifBlank { "Untitled" }}\" will be deleted permanently.",
            confirmLabel = "Delete",
            onConfirm = {
                viewModel.deleteNote(note)
                noteToDelete = null
            },
            onDismiss = { noteToDelete = null }
        )
    }
}

@Composable
private fun ViewStyleMenu(current: ViewStyle, onSelect: (ViewStyle) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val icon = when (current) {
        ViewStyle.LIST -> AppIcons.ViewList
        ViewStyle.GRID_2 -> AppIcons.Grid2
        ViewStyle.GRID_3 -> AppIcons.Grid3
    }
    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.size(40.dp)) {
            Icon(icon, contentDescription = "View style")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Text(
                "View style",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            ViewStyleOption("List", AppIcons.ViewList, current == ViewStyle.LIST) {
                expanded = false; onSelect(ViewStyle.LIST)
            }
            ViewStyleOption("Grid · 2 columns", AppIcons.Grid2, current == ViewStyle.GRID_2) {
                expanded = false; onSelect(ViewStyle.GRID_2)
            }
            ViewStyleOption("Grid · 3 columns", AppIcons.Grid3, current == ViewStyle.GRID_3) {
                expanded = false; onSelect(ViewStyle.GRID_3)
            }
        }
    }
}

@Composable
private fun ViewStyleOption(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        trailingIcon = {
            if (selected) Icon(AppIcons.Check, contentDescription = "Selected")
        },
        onClick = onClick
    )
}

@Composable
private fun SortMenu(current: SortOrder, onSelect: (SortOrder) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.size(40.dp)) {
            Icon(AppIcons.Sort, contentDescription = "Sort notes")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Text(
                "Sort by",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            SortOption("Custom order", current == SortOrder.CUSTOM) {
                expanded = false; onSelect(SortOrder.CUSTOM)
            }
            SortOption("Recently modified", current == SortOrder.RECENT_MODIFIED) {
                expanded = false; onSelect(SortOrder.RECENT_MODIFIED)
            }
            SortOption("Recently created", current == SortOrder.RECENT_CREATED) {
                expanded = false; onSelect(SortOrder.RECENT_CREATED)
            }
            SortOption("Title A–Z", current == SortOrder.TITLE_AZ) {
                expanded = false; onSelect(SortOrder.TITLE_AZ)
            }
            SortOption("Title Z–A", current == SortOrder.TITLE_ZA) {
                expanded = false; onSelect(SortOrder.TITLE_ZA)
            }
            HorizontalDivider()
            Text(
                "Long-press and drag notes to rearrange.\nPinned notes always stay on top.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun SortOption(label: String, selected: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
        trailingIcon = {
            if (selected) Icon(AppIcons.Check, contentDescription = "Selected", modifier = Modifier.size(20.dp))
        },
        onClick = onClick
    )
}
