package com.example.notesapp

import android.content.Context
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.Observer
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class NoteViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private lateinit var database: NoteDatabase
    private lateinit var noteDao: NoteDao

    @Before
    fun setupDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, NoteDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        noteDao = database.noteDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    private fun <T> androidx.lifecycle.LiveData<T>.getOrAwaitValue(): T {
        var result: T? = null
        val latch = CountDownLatch(1)
        val observer = Observer<T> { value ->
            result = value
            latch.countDown()
        }
        observeForever(observer)
        try {
            if (!latch.await(3, TimeUnit.SECONDS)) {
                throw Exception("LiveData timed out")
            }
        } finally {
            removeObserver(observer)
        }
        @Suppress("UNCHECKED_CAST")
        return result as T
    }

    @Test
    fun testInsertNoteAndReadIt() = runTest {
        noteDao.insertNote(Note(title = "Test", content = "Content", category = "General"))
        val notes = noteDao.getAllNotesLiveData().getOrAwaitValue()
        assertTrue(notes.any { it.title == "Test" })
    }

    @Test
    fun testDeleteNote() = runTest {
        noteDao.insertNote(Note(title = "To Delete", content = "Bye", category = "Work"))
        val notes = noteDao.getAllNotesLiveData().getOrAwaitValue()
        val noteToDelete = notes.first { it.title == "To Delete" }
        noteDao.deleteNote(noteToDelete)
        val updatedNotes = noteDao.getAllNotesLiveData().getOrAwaitValue()
        assertFalse(
            "Deleted note should not exist",
            updatedNotes.any { it.title == "To Delete" }
        )
    }

    @Test
    fun testUpdateNote() = runTest {
        noteDao.insertNote(Note(title = "Old Title", content = "Old Content", category = "General"))
        val notes = noteDao.getAllNotesLiveData().getOrAwaitValue()
        val original = notes.first { it.title == "Old Title" }
        noteDao.updateNote(original.copy(title = "New Title", content = "New Content"))
        val updatedNotes = noteDao.getAllNotesLiveData().getOrAwaitValue()
        val found = updatedNotes.find { it.id == original.id }
        assertEquals("New Title", found?.title)
        assertEquals("New Content", found?.content)
    }

    @Test
    fun testInsertMultipleNotes() = runTest {
        noteDao.insertNote(Note(title = "Note 1", content = "C1", category = "Work"))
        noteDao.insertNote(Note(title = "Note 2", content = "C2", category = "Personal"))
        noteDao.insertNote(Note(title = "Note 3", content = "C3", category = "Study"))
        val notes = noteDao.getAllNotesLiveData().getOrAwaitValue()
        assertEquals(3, notes.size)
    }

    @Test
    fun testNoteHasCorrectCategory() = runTest {
        noteDao.insertNote(Note(title = "Study Note", content = "Chapter 1", category = "Study"))
        val notes = noteDao.getAllNotesLiveData().getOrAwaitValue()
        val note = notes.find { it.title == "Study Note" }
        assertEquals("Study", note?.category)
    }
}