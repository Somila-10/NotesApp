package com.example.notesapp

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditNoteScreen(
    noteId: Int,
    viewModel: NoteViewModel,
    onNavigateBack: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General") }
    var isLoaded by remember { mutableStateOf(false) }
    val categories = listOf("General", "Work", "Personal", "Study")

    val context = LocalContext.current
    var committedContent by remember { mutableStateOf("") }
    var partialText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }

    val displayContent = if (partialText.isEmpty()) committedContent
    else "$committedContent $partialText"

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) isListening = true
    }

    val speechHelper = remember {
        SpeechHelper(
            context = context,
            onPartial = { live ->
                partialText = live
            },
            onResult = { _ ->
                committedContent = displayContent
                partialText = ""
                isListening = false
            },
            onError = { _ ->
                partialText = ""
                isListening = false
            }
        )
    }

    LaunchedEffect(isListening) {
        if (isListening) speechHelper.start()
        else speechHelper.stop()
    }

    DisposableEffect(Unit) {
        onDispose { speechHelper.stop() }
    }

    LaunchedEffect(noteId) {
        viewModel.getNoteById(noteId) { note ->
            note?.let {
                title = it.title
                committedContent = it.content
                category = it.category
                isLoaded = true
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Note") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (!isLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .padding(16.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    OutlinedTextField(
                        value = displayContent,
                        onValueChange = {
                            committedContent = it
                            partialText = ""
                        },
                        label = { Text("Content") },
                        modifier = Modifier
                            .weight(1f)
                            .height(200.dp),
                        maxLines = 10
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = {
                            if (isListening) {
                                committedContent = displayContent
                                partialText = ""
                                isListening = false
                            } else {
                                if (ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                ) {
                                    isListening = true
                                } else {
                                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Default.MicOff
                            else Icons.Default.Mic,
                            contentDescription = if (isListening) "Stop listening"
                            else "Start voice input",
                            tint = if (isListening) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (isListening) {
                    Text(
                        text = if (partialText.isEmpty()) "Listening..."
                        else "\"$partialText\"",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text("Category", style = MaterialTheme.typography.labelLarge)

                categories.forEach { cat ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = category == cat,
                            onClick = { category = cat }
                        )
                        Text(cat)
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Button(
                    onClick = {
                        viewModel.updateNote(noteId, title, committedContent, category)
                        onNavigateBack()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = title.isNotBlank()
                ) {
                    Text("Save Changes")
                }
            }
        }
    }
}