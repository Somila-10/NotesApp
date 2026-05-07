package com.example.notesapp

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

class NoteViewModel(application: Application) : AndroidViewModel(application) {

    // MOVED UP — repository must be created first before anything uses it
    private val repository: NoteRepository = NoteRepository(
        NoteDatabase.getDatabase(application).noteDao()
    )

    // Now these can safely use repository
    val allNotes: LiveData<List<Note>> = repository.allNotes.asLiveData()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    val filteredNotes: LiveData<List<Note>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) {
                repository.allNotes
            } else {
                repository.searchNotes("%$query%")
            }
        }
        .asLiveData()

    // init block no longer needed since repository is initialized above
    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun addNote(title: String, content: String, category: String) {
        if (title.isBlank()) return
        val note = Note(title = title, content = content, category = category)
        viewModelScope.launch { repository.insert(note) }
    }

    fun updateNote(id: Int, title: String, content: String, category: String) {
        if (title.isBlank()) return
        val note = Note(id = id, title = title, content = content, category = category)
        viewModelScope.launch { repository.update(note) }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch { repository.delete(note) }
    }

    fun getNoteById(noteId: Int, onResult: (Note?) -> Unit) {
        viewModelScope.launch {
            val note = repository.getNoteById(noteId)
            onResult(note)
        }
    }
}