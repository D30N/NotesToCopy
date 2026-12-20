package com.deon.notestocopy.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deon.notestocopy.data.Note
import com.deon.notestocopy.data.noteCountsByCategory

private enum class Tab { HOME, FAVORITES, SETTINGS }

private sealed interface Screen {
    data object Main : Screen
    data class Details(val noteId: Long) : Screen
    /** [noteId] null = new note. */
    data class Editor(val noteId: Long?, val fromDetails: Boolean = false) : Screen
    data object Categories : Screen
}

/**
 * App shell: bottom navigation (Home / Favorites / Settings), FAB on the
 * note tabs, and simple state-based navigation to details/editor/categories.
 */
@Composable
fun NotesToCopyApp(viewModel: NotesViewModel = viewModel()) {
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var tab by remember { mutableStateOf(Tab.HOME) }
    var screen by remember { mutableStateOf<Screen>(Screen.Main) }

    val actions = remember(viewModel) {
        NoteActions(
            onOpen = { note -> screen = Screen.Details(note.id) },
            onToggleFavorite = { note -> viewModel.toggleFavorite(note) },
            onTogglePinned = { note -> viewModel.togglePinned(note) },
            onEdit = { note -> screen = Screen.Editor(note.id) },
            onDuplicate = { note ->
                viewModel.duplicateNote(note) {
                    Toast.makeText(context, "Note duplicated", Toast.LENGTH_SHORT).show()
                }
            },
            onDeleteRequest = { /* handled inside the list screen */ }
        )
    }

    UpdateDialogHost(viewModel)

    AnimatedContent(
        targetState = screen,
        transitionSpec = {
            val forward = initialState is Screen.Main && targetState !is Screen.Main
            if (forward) {
                (slideInHorizontally(tween(280)) { it / 4 } + fadeIn(tween(280)))
                    .togetherWith(slideOutHorizontally(tween(280)) { -it / 6 } + fadeOut(tween(200)))
            } else {
                (slideInHorizontally(tween(280)) { -it / 6 } + fadeIn(tween(280)))
                    .togetherWith(slideOutHorizontally(tween(280)) { it / 4 } + fadeOut(tween(200)))
            }
        },
        label = "screenTransition",
        modifier = Modifier.fillMaxSize()
    ) { current ->
    when (current) {
        is Screen.Details -> {
            val noteState by viewModel.noteById(current.noteId)
                .collectAsState(initial = notes.firstOrNull { it.id == current.noteId })
            val note = noteState
            BackHandler { screen = Screen.Main }
            if (note == null) {
                // Note was deleted while open.
                androidx.compose.runtime.LaunchedEffect(Unit) { screen = Screen.Main }
            } else {
                DetailsScreen(
                    viewModel = viewModel,
                    note = note,
                    category = categories.firstOrNull { it.id == note.categoryId },
                    onBack = { screen = Screen.Main },
                    onEdit = { screen = Screen.Editor(it.id, fromDetails = true) }
                )
            }
        }

        is Screen.Editor -> {
            val existing: Note? = current.noteId?.let { id ->
                notes.firstOrNull { it.id == id }
            }
            EditorScreen(
                viewModel = viewModel,
                existing = existing,
                categories = categories,
                noteCounts = noteCountsByCategory(notes),
                onDone = {
                    screen = if (current.fromDetails && current.noteId != null) {
                        Screen.Details(current.noteId)
                    } else {
                        Screen.Main
                    }
                }
            )
        }

        Screen.Categories -> {
            BackHandler { screen = Screen.Main }
            CategoriesScreen(
                viewModel = viewModel,
                categories = categories,
                notes = notes,
                onBack = { screen = Screen.Main }
            )
        }

        Screen.Main -> {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                floatingActionButton = {
                    AnimatedVisibility(
                        visible = tab != Tab.SETTINGS,
                        enter = scaleIn(tween(200)) + fadeIn(tween(200)),
                        exit = scaleOut(tween(150)) + fadeOut(tween(150))
                    ) {
                        ExtendedFloatingActionButton(
                            onClick = { screen = Screen.Editor(null) },
                            containerColor = Brand.Indigo,
                            contentColor = Brand.OnIndigo,
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Icon(AppIcons.Add, contentDescription = null)
                            Text(
                                "Add Note",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                },
                bottomBar = {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        NavigationBarItem(
                            selected = tab == Tab.HOME,
                            onClick = { tab = Tab.HOME },
                            icon = { Icon(AppIcons.Home, contentDescription = "Home") },
                            label = { Text("Home") }
                        )
                        NavigationBarItem(
                            selected = tab == Tab.FAVORITES,
                            onClick = { tab = Tab.FAVORITES },
                            icon = { Icon(AppIcons.Star, contentDescription = "Favorites") },
                            label = { Text("Favorites") }
                        )
                        NavigationBarItem(
                            selected = tab == Tab.SETTINGS,
                            onClick = { tab = Tab.SETTINGS },
                            icon = { Icon(AppIcons.Settings, contentDescription = "Settings") },
                            label = { Text("Settings") }
                        )
                    }
                }
            ) { padding ->
                ColumnBox(Modifier.padding(padding)) {
                    AnimatedContent(
                        targetState = tab,
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 12 })
                                .togetherWith(fadeOut(tween(140)))
                        },
                        label = "tabTransition",
                        modifier = Modifier.fillMaxSize()
                    ) { currentTab ->
                    when (currentTab) {
                        Tab.HOME -> NotesListScreen(
                            viewModel = viewModel,
                            notes = notes,
                            categories = categories,
                            viewStyle = preferences.viewStyle,
                            sortOrder = preferences.sortOrder,
                            favoritesOnly = false,
                            actions = actions,
                            onAddNote = { screen = Screen.Editor(null) },
                            onOpenCategories = { screen = Screen.Categories }
                        )
                        Tab.FAVORITES -> NotesListScreen(
                            viewModel = viewModel,
                            notes = notes,
                            categories = categories,
                            viewStyle = preferences.viewStyle,
                            sortOrder = preferences.sortOrder,
                            favoritesOnly = true,
                            actions = actions,
                            onAddNote = { screen = Screen.Editor(null) },
                            onOpenCategories = { screen = Screen.Categories }
                        )
                        Tab.SETTINGS -> SettingsScreen(
                            viewModel = viewModel,
                            preferences = preferences,
                            noteCount = notes.size,
                            categoryCount = categories.size,
                            onOpenCategories = { screen = Screen.Categories }
                        )
                    }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun ColumnBox(modifier: Modifier, content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Box(modifier = modifier) { content() }
}
