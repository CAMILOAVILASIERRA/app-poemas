package com.poemas.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.poemas.app.data.PoemDatabase
import com.poemas.app.data.PoemEntity
import com.poemas.app.data.BookEntity
import com.poemas.app.data.PoemExporter
import com.poemas.app.data.PoemRepository
import com.poemas.app.data.BookRepository
import com.poemas.app.data.SeedLoader
import kotlinx.coroutines.ExperimentalCoroutinesApi
import android.content.ActivityNotFoundException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

data class EditorState(
    val id: Long? = null,
    val title: String = "",
    val epigraph: String = "",
    val body: String = "",
    val signature: String = "",
    val grammarHints: List<String> = emptyList()
)

data class BookEditorState(
    val id: Long? = null,
    val title: String = "",
    val author: String = "",
    val description: String = ""
)

data class PoemasUiState(
    val poems: List<PoemEntity> = emptyList(),
    val books: List<BookEntity> = emptyList(),
    val selectedBookPoems: List<PoemEntity> = emptyList(),
    val currentSection: Section = Section.POEMS,
    val query: String = "",
    val selection: Set<Long> = emptySet(),
    val editorOpen: Boolean = false,
    val bookEditorOpen: Boolean = false,
    val editorState: EditorState = EditorState(),
    val bookEditorState: BookEditorState = BookEditorState(),
    val isAddPoemsDialogOpen: Boolean = false,
    val selectedBookId: Long? = null,
    val message: String? = null,
    val isReadingMode: Boolean = false
)

enum class Section {
    POEMS, BOOKS
}

// Clase auxiliar interna para agrupar estados
private data class UiPartA(
    val poems: List<PoemEntity>,
    val books: List<BookEntity>,
    val selectedBookPoems: List<PoemEntity>,
    val currentSection: Section,
    val query: String
)

private data class UiPartB(
    val selection: Set<Long>,
    val editorOpen: Boolean,
    val bookEditorOpen: Boolean,
    val editorState: EditorState,
    val bookEditorState: BookEditorState
)

private data class UiPartC(
    val isAddPoemsDialogOpen: Boolean,
    val selectedBookId: Long?,
    val message: String?,
    val isReadingMode: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
class PoemasViewModel(
    private val poemRepository: PoemRepository,
    private val bookRepository: BookRepository,
    private val context: Context
) : ViewModel() {

    init {
        viewModelScope.launch {
            try {
                val db = PoemDatabase.getInstance(context)
                SeedLoader.seedIfNeeded(context, db.poemDao(), db.bookDao())
            } catch (_: Exception) { /* no bloquear si falla */ }
        }
    }

    private val query = MutableStateFlow("")
    private val currentSection = MutableStateFlow(Section.POEMS)
    private val selection = MutableStateFlow<Set<Long>>(emptySet())
    private val editorOpen = MutableStateFlow(false)
    private val bookEditorOpen = MutableStateFlow(false)
    private val editorState = MutableStateFlow(EditorState())
    private val bookEditorState = MutableStateFlow(BookEditorState())
    val message = MutableStateFlow<String?>(null)
    val isAddPoemsDialogOpen = MutableStateFlow(false)
    private val selectedBookId = MutableStateFlow<Long?>(null)
    private val _isReadingMode = MutableStateFlow(false)

    private val poems = query
        .flatMapLatest { poemRepository.observeIndividualPoems(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val books = query
        .flatMapLatest { bookRepository.observeBooks(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val selectedBookPoems = selectedBookId
        .flatMapLatest { bookId ->
            if (bookId != null) {
                bookRepository.observePoemsInBook(bookId)
            } else {
                kotlinx.coroutines.flow.flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Combinar en grupos de máximo 5 usando data classes tipo-seguras
    private val partA = combine(
        poems, books, selectedBookPoems, currentSection, query
    ) { p, b, sbp, cs, q ->
        UiPartA(p, b, sbp, cs, q)
    }

    private val partB = combine(
        selection, editorOpen, bookEditorOpen, editorState, bookEditorState
    ) { sel, eo, bo, es, bs ->
        UiPartB(sel, eo, bo, es, bs)
    }

    private val partC = combine(
        isAddPoemsDialogOpen, selectedBookId, message, _isReadingMode
    ) { addPo, sbId, msg, readMode ->
        UiPartC(addPo, sbId, msg, readMode)
    }

    val uiState: StateFlow<PoemasUiState> = combine(
        partA, partB, partC
    ) { a, b, c ->
        PoemasUiState(
            poems = a.poems,
            books = a.books,
            selectedBookPoems = a.selectedBookPoems,
            currentSection = a.currentSection,
            query = a.query,
            selection = b.selection,
            editorOpen = b.editorOpen,
            bookEditorOpen = b.bookEditorOpen,
            editorState = b.editorState,
            bookEditorState = b.bookEditorState,
            isAddPoemsDialogOpen = c.isAddPoemsDialogOpen,
            selectedBookId = c.selectedBookId,
            message = c.message,
            isReadingMode = c.isReadingMode
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PoemasUiState()
    )

    fun onQueryChanged(value: String) {
        query.value = value
    }

    fun onDismissMessage() {
        message.value = null
    }

    fun switchSection(section: Section) {
        currentSection.value = section
        clearSelection()
        selectedBookId.value = null
    }

    fun selectBook(bookId: Long) {
        selectedBookId.value = bookId
        _isReadingMode.value = false
        clearSelection()
    }

    fun closeBook() {
        selectedBookId.value = null
        _isReadingMode.value = false
        clearSelection()
    }

    fun openReadingMode() {
        _isReadingMode.value = true
    }

    fun closeReadingMode() {
        _isReadingMode.value = false
    }

    fun openNewBookEditor() {
        bookEditorState.value = BookEditorState()
        bookEditorOpen.value = true
    }

    fun openEditBook(book: BookEntity) {
        bookEditorState.value = BookEditorState(
            id = book.id,
            title = book.title,
            author = book.author,
            description = book.description
        )
        bookEditorOpen.value = true
    }

    fun closeBookEditor() {
        bookEditorOpen.value = false
    }

    fun updateBookEditor(
        title: String? = null,
        author: String? = null,
        description: String? = null
    ) {
        bookEditorState.value = bookEditorState.value.copy(
            title = title ?: bookEditorState.value.title,
            author = author ?: bookEditorState.value.author,
            description = description ?: bookEditorState.value.description
        )
    }

    fun openNewPoemEditor() {
        editorState.value = EditorState()
        editorOpen.value = true
    }

    fun openEditPoem(poem: PoemEntity) {
        editorState.value = EditorState(
            id = poem.id,
            title = poem.title,
            epigraph = poem.epigraph,
            body = poem.body,
            signature = poem.signature
        )
        editorOpen.value = true
    }

    fun closeEditor() {
        editorOpen.value = false
    }

    fun updateEditor(
        title: String? = null,
        epigraph: String? = null,
        body: String? = null,
        signature: String? = null
    ) {
        editorState.value = editorState.value.copy(
            title = title ?: editorState.value.title,
            epigraph = epigraph ?: editorState.value.epigraph,
            body = body ?: editorState.value.body,
            signature = signature ?: editorState.value.signature
        )
    }

    fun applyGrammarHelp() {
        val advice = PoemGrammarHelper.analyzeAndCorrect(editorState.value.body)
        editorState.value = editorState.value.copy(
            body = advice.correctedText,
            grammarHints = advice.hints
        )
    }

    fun saveEditorPoem() {
        val state = editorState.value
        if (state.title.isBlank()) {
            message.value = "El título es obligatorio."
            return
        }
        if (state.body.isBlank()) {
            message.value = "El poema no puede estar vacío."
            return
        }
        if (state.signature.isBlank()) {
            message.value = "Agrega firma o autor."
            return
        }

        viewModelScope.launch {
            if (state.id == null) {
                poemRepository.addPoem(
                    PoemEntity(
                        title = state.title.trim(),
                        epigraph = state.epigraph.trim(),
                        body = state.body,
                        signature = state.signature.trim()
                    )
                ).onSuccess {
                    editorOpen.value = false
                    message.value = "Poema guardado."
                }.onFailure {
                    message.value = "Título repetido o error al guardar."
                }
            } else {
                poemRepository.updatePoem(
                    PoemEntity(
                        id = state.id,
                        title = state.title.trim(),
                        epigraph = state.epigraph.trim(),
                        body = state.body,
                        signature = state.signature.trim()
                    )
                ).onSuccess {
                    editorOpen.value = false
                    message.value = "Poema actualizado."
                }.onFailure {
                    message.value = "No se pudo actualizar (¿título repetido?)."
                }
            }
        }
    }

    fun saveBook() {
        val state = bookEditorState.value
        if (state.title.isBlank()) {
            message.value = "El título del libro es obligatorio."
            return
        }
        if (state.author.isBlank()) {
            message.value = "El autor del libro es obligatorio."
            return
        }

        viewModelScope.launch {
            if (state.id == null) {
                bookRepository.addBook(
                    title = state.title.trim(),
                    author = state.author.trim(),
                    description = state.description.trim()
                ).onSuccess {
                    bookEditorOpen.value = false
                    message.value = "Libro guardado."
                }.onFailure {
                    message.value = "Error al guardar el libro."
                }
            } else {
                bookRepository.updateBook(
                    BookEntity(
                        id = state.id,
                        title = state.title.trim(),
                        author = state.author.trim(),
                        description = state.description.trim()
                    )
                ).onSuccess {
                    bookEditorOpen.value = false
                    message.value = "Libro actualizado."
                }.onFailure {
                    message.value = "Error al actualizar el libro."
                }
            }
        }
    }

    fun toggleSelection(id: Long) {
        selection.value = selection.value.toMutableSet().apply {
            if (contains(id)) remove(id) else add(id)
        }
    }

    fun clearSelection() {
        selection.value = emptySet()
    }

    fun deletePoem(id: Long) {
        viewModelScope.launch {
            poemRepository.deletePoem(id)
            selection.value = selection.value - id
        }
    }

    fun deleteBook(book: BookEntity) {
        viewModelScope.launch {
            bookRepository.deleteBook(book)
            if (selectedBookId.value == book.id) {
                selectedBookId.value = null
            }
        }
    }

    fun selectedPoems(): List<PoemEntity> {
        val state = uiState.value
        return when (state.currentSection) {
            Section.POEMS -> state.poems.filter { it.id in state.selection }
            Section.BOOKS -> state.selectedBookPoems.filter { it.id in state.selection }
        }
    }

    fun openAddPoemsDialog() {
        isAddPoemsDialogOpen.value = true
        clearSelection()
    }

    fun closeAddPoemsDialog() {
        isAddPoemsDialogOpen.value = false
        clearSelection()
    }

    fun addSelectedPoemsToBook(bookId: Long) {
        viewModelScope.launch {
            val poems = uiState.value.poems.filter { it.id in selection.value }
            poems.forEach { poem ->
                bookRepository.addPoemToBook(poem.id, bookId)
            }
            clearSelection()
            isAddPoemsDialogOpen.value = false
            message.value = "Poemas agregados al libro."
        }
    }

    fun removePoemFromBook(poemId: Long) {
        viewModelScope.launch {
            bookRepository.removePoemFromBook(poemId)
            message.value = "Poema removido del libro."
        }
    }

    fun exportPoem(context: Context, poem: PoemEntity) {
        viewModelScope.launch {
            try {
                val uri = PoemExporter.exportAsWordFile(context, poem)
                openShareChooser(context, uri, poem.title, "Exportar poema en Word")
            } catch (e: Exception) {
                message.value = "Error al exportar: ${e.message}"
            }
        }
    }

    fun exportSelectedPoems(context: Context) {
        val poems = selectedPoems()
        if (poems.isEmpty()) {
            message.value = "Selecciona al menos un poema para exportar."
            return
        }
        
        viewModelScope.launch {
            try {
                if (poems.size == 1) {
                    exportPoem(context, poems.first())
                } else {
                    val uri = PoemExporter.exportMultiplePoemsAsWordFile(context, poems)
                    openShareChooser(context, uri, "Poemas seleccionados", "Exportar poemas en Word")
                }
            } catch (e: Exception) {
                message.value = "Error al exportar: ${e.message}"
            }
        }
    }

    fun exportBook(context: Context, book: BookEntity) {
        viewModelScope.launch {
            try {
                val poemsList = bookRepository.observePoemsInBook(book.id).first()
                if (poemsList.isNotEmpty()) {
                    val uri = PoemExporter.exportBookAsWordFile(context, book, poemsList)
                    openShareChooser(context, uri, book.title, "Exportar libro en Word")
                } else {
                    message.value = "El libro no tiene poemas para exportar."
                }
            } catch (e: Exception) {
                message.value = "Error al exportar libro: ${e.message}"
            }
        }
    }

    fun sharePoemsToWhatsApp(context: Context) {
        val poems = selectedPoems()
        if (poems.isEmpty()) return
        viewModelScope.launch {
            try {
                val uri = if (poems.size == 1) {
                    PoemExporter.exportAsWordFile(context, poems.first())
                } else {
                    PoemExporter.exportMultiplePoemsAsWordFile(context, poems)
                }
                shareWordFileToPackage(context, uri, "Poemas", "Enviar a WhatsApp", "com.whatsapp", "com.whatsapp.w4b")
            } catch (e: Exception) {
                message.value = "Error al compartir: ${e.message}"
            }
        }
    }

    fun shareSinglePoemToWhatsApp(context: Context, poem: PoemEntity) {
        viewModelScope.launch {
            try {
                val uri = PoemExporter.exportAsWordFile(context, poem)
                shareWordFileToPackage(context, uri, poem.title, "Enviar a WhatsApp", "com.whatsapp", "com.whatsapp.w4b")
            } catch (e: Exception) {
                message.value = "Error al compartir poema: ${e.message}"
            }
        }
    }

    fun sharePoemsToGmail(context: Context) {
        val poems = selectedPoems()
        if (poems.isEmpty()) return
        viewModelScope.launch {
            try {
                val uri = if (poems.size == 1) {
                    PoemExporter.exportAsWordFile(context, poems.first())
                } else {
                    PoemExporter.exportMultiplePoemsAsWordFile(context, poems)
                }
                shareWordFileToPackage(context, uri, "Poemas en Word", "Enviar por Gmail", "com.google.android.gm")
            } catch (e: Exception) {
                message.value = "Error al enviar por Gmail: ${e.message}"
            }
        }
    }

    fun shareSinglePoemToGmail(context: Context, poem: PoemEntity) {
        viewModelScope.launch {
            try {
                val uri = PoemExporter.exportAsWordFile(context, poem)
                shareWordFileToPackage(context, uri, poem.title, "Enviar por Gmail", "com.google.android.gm")
            } catch (e: Exception) {
                message.value = "Error al enviar poema por Gmail: ${e.message}"
            }
        }
    }

    fun shareBookToWhatsApp(context: Context, book: BookEntity) {
        viewModelScope.launch {
            try {
                val poemsList = bookRepository.observePoemsInBook(book.id).first()
                if (poemsList.isEmpty()) {
                    message.value = "El libro no tiene poemas para compartir."
                    return@launch
                }
                val uri = PoemExporter.exportBookAsWordFile(context, book, poemsList)
                shareWordFileToPackage(context, uri, book.title, "Enviar libro a WhatsApp", "com.whatsapp", "com.whatsapp.w4b")
            } catch (e: Exception) {
                message.value = "Error al compartir libro: ${e.message}"
            }
        }
    }

    fun shareBookToGmail(context: Context, book: BookEntity) {
        viewModelScope.launch {
            try {
                val poemsList = bookRepository.observePoemsInBook(book.id).first()
                if (poemsList.isEmpty()) {
                    message.value = "El libro no tiene poemas para enviar."
                    return@launch
                }
                val uri = PoemExporter.exportBookAsWordFile(context, book, poemsList)
                shareWordFileToPackage(context, uri, book.title, "Enviar libro por Gmail", "com.google.android.gm")
            } catch (e: Exception) {
                message.value = "Error al enviar libro por Gmail: ${e.message}"
            }
        }
    }

    private fun openShareChooser(context: Context, uri: Uri, title: String, chooserTitle: String) {
        val intent = createWordShareIntent(uri, title)
        context.startActivity(Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    private fun shareWordFileToPackage(
        context: Context,
        uri: Uri,
        title: String,
        chooserTitle: String,
        vararg packageNames: String
    ) {
        for (packageName in packageNames) {
            val directIntent = createWordShareIntent(uri, title).apply { `package` = packageName }
            try {
                context.startActivity(directIntent)
                return
            } catch (_: ActivityNotFoundException) {
                // Try next package or fall back to the system chooser.
            }
        }
        openShareChooser(context, uri, title, chooserTitle)
    }

    private fun createWordShareIntent(uri: Uri, title: String): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TITLE, "$title.docx")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}

class PoemasViewModelFactory(
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val database = PoemDatabase.getInstance(context)
        val poemRepository = PoemRepository(database.poemDao())
        val bookRepository = BookRepository(database.bookDao(), database.poemDao())
        @Suppress("UNCHECKED_CAST")
        return PoemasViewModel(poemRepository, bookRepository, context) as T
    }
}
