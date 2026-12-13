package com.lucher.launcher.ui.components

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucher.launcher.data.local.entity.HabitEntity
import com.lucher.launcher.data.local.entity.NoteEntity
import com.lucher.launcher.data.local.entity.TodoEntity
import com.lucher.launcher.ui.theme.LucherColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoModalSheet(
    todos: List<TodoEntity>,
    onDismiss: () -> Unit,
    onAddTodo: (String) -> Unit,
    onToggleTodo: (TodoEntity) -> Unit,
    onDeleteTodo: (TodoEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember { mutableStateOf("") }
    val pendingCount = todos.count { !it.isCompleted }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LucherColors.SurfaceDark,
        contentColor = LucherColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "To-Do",
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                color = LucherColors.TextPrimary
            )
            Text(
                text = "$pendingCount remaining",
                fontSize = 13.sp,
                color = LucherColors.TextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            AddItemInputRow(
                value = draft,
                onValueChange = { draft = it },
                placeholder = "Add a task...",
                onSubmit = {
                    if (draft.isNotBlank()) {
                        onAddTodo(draft)
                        draft = ""
                    }
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (todos.isEmpty()) {
                EmptySheetPlaceholder("No tasks yet. Stay focused.")
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(todos, key = { it.id }) { todo ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(LucherColors.Black)
                                .border(1.dp, LucherColors.BorderSubtle, RoundedCornerShape(12.dp))
                                .clickable { onToggleTodo(todo) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = todo.isCompleted,
                                onCheckedChange = { onToggleTodo(todo) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = LucherColors.TextPrimary,
                                    uncheckedColor = LucherColors.TextSecondary,
                                    checkmarkColor = LucherColors.Black
                                )
                            )
                            Text(
                                text = todo.title,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 4.dp),
                                color = if (todo.isCompleted) LucherColors.TextMuted else LucherColors.TextPrimary,
                                fontSize = 15.sp,
                                textDecoration = if (todo.isCompleted) TextDecoration.LineThrough else null
                            )
                            IconButton(onClick = { onDeleteTodo(todo) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete task",
                                    tint = LucherColors.TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsModalSheet(
    habits: List<HabitEntity>,
    currentEpochDay: Long,
    onDismiss: () -> Unit,
    onAddHabit: (String) -> Unit,
    onToggleHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (HabitEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember { mutableStateOf("") }
    val completedToday = habits.count { it.isCompletedOn(currentEpochDay) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LucherColors.SurfaceDark,
        contentColor = LucherColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Habits",
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                color = LucherColors.TextPrimary
            )
            Text(
                text = "$completedToday of ${habits.size} completed today · resets at midnight",
                fontSize = 13.sp,
                color = LucherColors.TextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            AddItemInputRow(
                value = draft,
                onValueChange = { draft = it },
                placeholder = "Add a daily habit...",
                onSubmit = {
                    if (draft.isNotBlank()) {
                        onAddHabit(draft)
                        draft = ""
                    }
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (habits.isEmpty()) {
                EmptySheetPlaceholder("No daily habits yet.")
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(habits, key = { it.id }) { habit ->
                        val isDoneToday = habit.isCompletedOn(currentEpochDay)
                        val streak = habit.activeStreakOn(currentEpochDay)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(LucherColors.Black)
                                .border(1.dp, LucherColors.BorderSubtle, RoundedCornerShape(12.dp))
                                .clickable { onToggleHabit(habit) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isDoneToday,
                                onCheckedChange = { onToggleHabit(habit) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = LucherColors.TextPrimary,
                                    uncheckedColor = LucherColors.TextSecondary,
                                    checkmarkColor = LucherColors.Black
                                )
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 4.dp)
                            ) {
                                Text(
                                    text = habit.name,
                                    color = if (isDoneToday) LucherColors.TextSecondary else LucherColors.TextPrimary,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = if (streak > 0) "$streak day streak" else "No active streak",
                                    color = LucherColors.TextMuted,
                                    fontSize = 12.sp
                                )
                            }
                            IconButton(onClick = { onDeleteHabit(habit) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete habit",
                                    tint = LucherColors.TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesModalSheet(
    notes: List<NoteEntity>,
    onDismiss: () -> Unit,
    onCreateNote: suspend () -> Long,
    onSaveNote: (Long, String, String) -> Unit,
    onDeleteNote: (NoteEntity) -> Unit,
    onDeleteNoteById: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var editingNoteId by remember { mutableStateOf<Long?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LucherColors.SurfaceDark,
        contentColor = LucherColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            val activeNote = editingNoteId?.let { id -> notes.find { it.id == id } }

            if (editingNoteId != null && activeNote != null) {
                var title by remember(activeNote.id) { mutableStateOf(activeNote.title) }
                var content by remember(activeNote.id) { mutableStateOf(activeNote.content) }

                LaunchedEffect(activeNote.id, title, content) {
                    onSaveNote(activeNote.id, title, content)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = {
                            if (title.isBlank() && content.isBlank()) {
                                onDeleteNoteById(activeNote.id)
                            }
                            editingNoteId = null
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back to notes",
                            tint = LucherColors.TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Notes", color = LucherColors.TextPrimary)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Auto-saved",
                            fontSize = 12.sp,
                            color = LucherColors.TextMuted
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = {
                                onDeleteNoteById(activeNote.id)
                                editingNoteId = null
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete note",
                                tint = LucherColors.Danger
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Title", color = LucherColors.TextMuted) },
                    singleLine = true,
                    colors = darkInputColors()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 340.dp),
                    placeholder = { Text("Write a note...", color = LucherColors.TextMuted) },
                    colors = darkInputColors()
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Notes",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Medium,
                            color = LucherColors.TextPrimary
                        )
                        Text(
                            text = "${notes.size} saved",
                            fontSize = 13.sp,
                            color = LucherColors.TextSecondary
                        )
                    }

                    TextButton(
                        onClick = {
                            scope.launch {
                                val newId = onCreateNote()
                                editingNoteId = newId
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "New note",
                            tint = LucherColors.TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New", color = LucherColors.TextPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (notes.isEmpty()) {
                    EmptySheetPlaceholder("No notes yet. Tap New to jot something down.")
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(notes, key = { it.id }) { note ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(LucherColors.Black)
                                    .border(1.dp, LucherColors.BorderSubtle, RoundedCornerShape(12.dp))
                                    .clickable { editingNoteId = note.id }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = note.title.ifBlank { "Untitled note" },
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = LucherColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (note.content.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = note.content,
                                            fontSize = 13.sp,
                                            color = LucherColors.TextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteNote(note) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete note",
                                        tint = LucherColors.TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddItemInputRow(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onSubmit: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text(placeholder, color = LucherColors.TextMuted) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            colors = darkInputColors()
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(LucherColors.Black)
                .border(1.dp, LucherColors.BorderSubtle, RoundedCornerShape(12.dp))
                .clickable(onClick = onSubmit),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = "Add",
                tint = LucherColors.TextPrimary
            )
        }
    }
}

@Composable
private fun EmptySheetPlaceholder(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalDivider(color = LucherColors.BorderSubtle)
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = text,
            color = LucherColors.TextMuted,
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun darkInputColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LucherColors.TextPrimary,
    unfocusedBorderColor = LucherColors.BorderSubtle,
    cursorColor = LucherColors.TextPrimary,
    focusedTextColor = LucherColors.TextPrimary,
    unfocusedTextColor = LucherColors.TextPrimary,
    focusedContainerColor = LucherColors.Black,
    unfocusedContainerColor = LucherColors.Black
)
