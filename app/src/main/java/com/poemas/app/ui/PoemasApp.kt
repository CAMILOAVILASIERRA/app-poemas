package com.poemas.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poemas.app.R
import com.poemas.app.data.BookEntity
import com.poemas.app.data.PoemEntity

private val PageIvory = Color(0xFFFFFBF2)
private val Ink = Color(0xFF241C18)
private val Wine = Color(0xFF6E263D)
private val Brass = Color(0xFFA67C2E)
private val DeepTeal = Color(0xFF123F3A)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoemasApp(viewModel: PoemasViewModel) {
    val state by viewModel.uiState.collectAsState()
    val snackBarHost = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(state.message) {
        state.message?.let {
            snackBarHost.showSnackbar(it)
            viewModel.onDismissMessage()
        }
    }

    if (state.editorOpen) {
        PoemEditorDialog(
            state = state.editorState,
            onDismiss = { viewModel.closeEditor() },
            onSave = { viewModel.saveEditorPoem() },
            onTitleChange = { viewModel.updateEditor(title = it) },
            onEpigraphChange = { viewModel.updateEditor(epigraph = it) },
            onBodyChange = { viewModel.updateEditor(body = it) },
            onSignatureChange = { viewModel.updateEditor(signature = it) },
            onApplyGrammar = { viewModel.applyGrammarHelp() }
        )
    }

    if (state.bookEditorOpen) {
        BookEditorDialog(
            state = state.bookEditorState,
            onDismiss = { viewModel.closeBookEditor() },
            onSave = { viewModel.saveBook() },
            onTitleChange = { viewModel.updateBookEditor(title = it) },
            onAuthorChange = { viewModel.updateBookEditor(author = it) },
            onDescriptionChange = { viewModel.updateBookEditor(description = it) }
        )
    }

    val selectedBookId = state.selectedBookId
    if (state.isAddPoemsDialogOpen && selectedBookId != null) {
        AddPoemsToBookDialog(
            availablePoems = state.poems.filter { poem ->
                state.selectedBookPoems.none { it.id == poem.id }
            },
            selection = state.selection,
            onToggleSelection = { viewModel.toggleSelection(it) },
            onDismiss = { viewModel.closeAddPoemsDialog() },
            onAdd = { viewModel.addSelectedPoemsToBook(selectedBookId) }
        )
    }

    when {
        state.selectedBookId != null -> {
            val book = state.books.find { it.id == state.selectedBookId }
            if (state.isReadingMode && book != null) {
                BookReaderScreen(
                    book = book,
                    poems = state.selectedBookPoems,
                    onClose = { viewModel.closeReadingMode() },
                    onEditPoem = { viewModel.openEditPoem(it) }
                )
            } else {
                BookPoemsScreen(
                    state = state,
                    viewModel = viewModel,
                    snackBarHost = snackBarHost,
                    context = context,
                    onReadBook = { viewModel.openReadingMode() }
                )
            }
        }

        else -> MainScreen(
            state = state,
            viewModel = viewModel,
            snackBarHost = snackBarHost,
            context = context
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScreen(
    state: PoemasUiState,
    viewModel: PoemasViewModel,
    snackBarHost: SnackbarHostState,
    context: android.content.Context
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppMark()
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Biblioteca Poética", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "Lectura, edición y exportación en Word",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    if (state.selection.isNotEmpty()) {
                        IconButton(onClick = { viewModel.exportSelectedPoems(context) }) {
                            Icon(Icons.Default.FileDownload, contentDescription = "Exportar Word")
                        }
                        IconButton(onClick = { viewModel.sharePoemsToWhatsApp(context) }) {
                            Icon(Icons.Default.Share, contentDescription = "Enviar a WhatsApp")
                        }
                        IconButton(onClick = { viewModel.sharePoemsToGmail(context) }) {
                            Icon(Icons.Default.Email, contentDescription = "Enviar a Gmail")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = state.currentSection == Section.POEMS,
                    onClick = { viewModel.switchSection(Section.POEMS) },
                    icon = { Icon(Icons.Default.Edit, contentDescription = "Poemas") },
                    label = { Text("Poemas") }
                )
                NavigationBarItem(
                    selected = state.currentSection == Section.BOOKS,
                    onClick = { viewModel.switchSection(Section.BOOKS) },
                    icon = { Icon(Icons.Default.LibraryBooks, contentDescription = "Libros") },
                    label = { Text("Libros") }
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                when (state.currentSection) {
                    Section.POEMS -> viewModel.openNewPoemEditor()
                    Section.BOOKS -> viewModel.openNewBookEditor()
                }
            }) {
                Icon(Icons.Default.Add, contentDescription = "Crear")
            }
        },
        snackbarHost = { SnackbarHost(snackBarHost) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SearchPanel(
                query = state.query,
                onQueryChange = viewModel::onQueryChanged,
                selectionCount = state.selection.size,
                onExport = { viewModel.exportSelectedPoems(context) },
                onWhatsApp = { viewModel.sharePoemsToWhatsApp(context) },
                onGmail = { viewModel.sharePoemsToGmail(context) },
                onClearSelection = viewModel::clearSelection
            )

            when (state.currentSection) {
                Section.POEMS -> {
                    if (state.poems.isEmpty()) {
                        EmptyState("No hay poemas para mostrar.\nToca + para crear el primero.")
                    } else {
                        PoemsList(
                            poems = state.poems,
                            selection = state.selection,
                            onPoemClick = { viewModel.openEditPoem(it) },
                            onPoemLongClick = { viewModel.toggleSelection(it.id) },
                            onDeletePoem = { viewModel.deletePoem(it) },
                            onExportPoem = { viewModel.exportPoem(context, it) },
                            onSharePoem = { viewModel.shareSinglePoemToWhatsApp(context, it) },
                            onEmailPoem = { viewModel.shareSinglePoemToGmail(context, it) }
                        )
                    }
                }

                Section.BOOKS -> {
                    if (state.books.isEmpty()) {
                        EmptyState("No hay libros para mostrar.\nToca + para crear una portada.")
                    } else {
                        BooksList(
                            books = state.books,
                            onBookClick = { viewModel.selectBook(it.id) },
                            onBookLongClick = { viewModel.openEditBook(it) },
                            onDeleteBook = { viewModel.deleteBook(it) },
                            onExportBook = { viewModel.exportBook(context, it) },
                            onShareBook = { viewModel.shareBookToWhatsApp(context, it) },
                            onEmailBook = { viewModel.shareBookToGmail(context, it) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookPoemsScreen(
    state: PoemasUiState,
    viewModel: PoemasViewModel,
    snackBarHost: SnackbarHostState,
    context: android.content.Context,
    onReadBook: () -> Unit
) {
    val currentBook = state.books.find { it.id == state.selectedBookId }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            currentBook?.title ?: "Libro",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${state.selectedBookPoems.size} poemas en este libro",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.closeBook() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    currentBook?.let { book ->
                        IconButton(onClick = { viewModel.exportBook(context, book) }) {
                            Icon(Icons.Default.FileDownload, contentDescription = "Exportar libro")
                        }
                        IconButton(onClick = { viewModel.shareBookToWhatsApp(context, book) }) {
                            Icon(Icons.Default.Share, contentDescription = "WhatsApp")
                        }
                        IconButton(onClick = { viewModel.shareBookToGmail(context, book) }) {
                            Icon(Icons.Default.Email, contentDescription = "Gmail")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { viewModel.openAddPoemsDialog() }) {
                Icon(Icons.Default.Add, contentDescription = "Agregar poemas")
            }
        },
        snackbarHost = { SnackbarHost(snackBarHost) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.selectedBookPoems.isNotEmpty()) {
                Button(
                    onClick = onReadBook,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepTeal)
                ) {
                    Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.width(14.dp))
                    Text("Leer como libro", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (state.selection.isNotEmpty()) {
                SelectionActions(
                    count = state.selection.size,
                    onExport = { viewModel.exportSelectedPoems(context) },
                    onWhatsApp = { viewModel.sharePoemsToWhatsApp(context) },
                    onGmail = { viewModel.sharePoemsToGmail(context) },
                    onClear = viewModel::clearSelection
                )
            }

            if (state.selectedBookPoems.isEmpty()) {
                EmptyState("Este libro no tiene poemas.\nToca + para agregar contenido.")
            } else {
                PoemsList(
                    poems = state.selectedBookPoems,
                    selection = state.selection,
                    onPoemClick = { viewModel.openEditPoem(it) },
                    onPoemLongClick = { viewModel.toggleSelection(it.id) },
                    onDeletePoem = { viewModel.deletePoem(it) },
                    onExportPoem = { viewModel.exportPoem(context, it) },
                    onSharePoem = { viewModel.shareSinglePoemToWhatsApp(context, it) },
                    onEmailPoem = { viewModel.shareSinglePoemToGmail(context, it) }
                )
            }
        }
    }
}

@Composable
private fun AppMark() {
    Image(
        painter = painterResource(id = R.drawable.logo),
        contentDescription = "Logo de la app",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(6.dp))
            .border(1.dp, Brass, RoundedCornerShape(6.dp))
    )
}

@Composable
private fun SearchPanel(
    query: String,
    onQueryChange: (String) -> Unit,
    selectionCount: Int,
    onExport: () -> Unit,
    onWhatsApp: () -> Unit,
    onGmail: () -> Unit,
    onClearSelection: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(6.dp),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                label = { Text("Buscar por título o contenido") }
            )
            if (selectionCount > 0) {
                SelectionActions(
                    count = selectionCount,
                    onExport = onExport,
                    onWhatsApp = onWhatsApp,
                    onGmail = onGmail,
                    onClear = onClearSelection
                )
            }
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun SelectionActions(
    count: Int,
    onExport: () -> Unit,
    onWhatsApp: () -> Unit,
    onGmail: () -> Unit,
    onClear: () -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "$count seleccionado(s)",
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.CenterVertically)
        )
        TextButton(onClick = onExport) {
            Icon(Icons.Default.FileDownload, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text("Word")
        }
        TextButton(onClick = onWhatsApp) {
            Icon(Icons.Default.Share, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text("WhatsApp")
        }
        TextButton(onClick = onGmail) {
            Icon(Icons.Default.Email, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text("Gmail")
        }
        TextButton(onClick = onClear) { Text("Limpiar") }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PoemsList(
    poems: List<PoemEntity>,
    selection: Set<Long>,
    onPoemClick: (PoemEntity) -> Unit,
    onPoemLongClick: (PoemEntity) -> Unit,
    onDeletePoem: (Long) -> Unit,
    onExportPoem: (PoemEntity) -> Unit,
    onSharePoem: (PoemEntity) -> Unit,
    onEmailPoem: (PoemEntity) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 96.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(poems, key = { it.id }) { poem ->
            val selected = poem.id in selection
            PoemCard(
                poem = poem,
                selected = selected,
                onClick = { onPoemClick(poem) },
                onLongClick = { onPoemLongClick(poem) },
                onDelete = { onDeletePoem(poem.id) },
                onExport = { onExportPoem(poem) },
                onShare = { onSharePoem(poem) },
                onEmail = { onEmailPoem(poem) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PoemCard(
    poem: PoemEntity,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onEmail: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) Wine else Color(0xFFE0CFAE),
                shape = RoundedCornerShape(6.dp)
            ),
        shape = RoundedCornerShape(6.dp),
        colors = CardDefaults.cardColors(containerColor = PageIvory),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(PageIvory)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = poem.title.ifBlank { "Poema sin título" },
                fontFamily = FontFamily.Serif,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (poem.epigraph.isNotBlank()) {
                Text(
                    text = poem.epigraph,
                    fontFamily = FontFamily.Serif,
                    fontSize = 15.sp,
                    color = Wine,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = poem.body.lines().firstOrNull { it.isNotBlank() }.orEmpty(),
                fontFamily = FontFamily.Serif,
                fontSize = 18.sp,
                lineHeight = 27.sp,
                color = Ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = poem.signature,
                    modifier = Modifier.weight(1f),
                    color = DeepTeal,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = onExport) {
                    Icon(Icons.Default.FileDownload, contentDescription = "Exportar Word")
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Default.Share, contentDescription = "WhatsApp")
                }
                IconButton(onClick = onEmail) {
                    Icon(Icons.Default.Email, contentDescription = "Gmail")
                }
                IconButton(onClick = onClick) {
                    Icon(Icons.Default.Edit, contentDescription = "Editar")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Eliminar")
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun BooksList(
    books: List<BookEntity>,
    onBookClick: (BookEntity) -> Unit,
    onBookLongClick: (BookEntity) -> Unit,
    onDeleteBook: (BookEntity) -> Unit,
    onExportBook: (BookEntity) -> Unit,
    onShareBook: (BookEntity) -> Unit,
    onEmailBook: (BookEntity) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 96.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(books, key = { it.id }) { book ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = { onBookClick(book) },
                        onLongClick = { onBookLongClick(book) }
                    ),
                shape = RoundedCornerShape(6.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 68.dp, height = 92.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(DeepTeal)
                            .border(1.dp, Brass, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Book, contentDescription = null, tint = Brass, modifier = Modifier.size(38.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = book.title,
                            fontFamily = FontFamily.Serif,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = Ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = book.author,
                            fontSize = 16.sp,
                            color = Wine,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (book.description.isNotBlank()) {
                            Text(
                                text = book.description,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(onClick = { onShareBook(book) }) {
                                Icon(Icons.Default.Share, contentDescription = "WhatsApp")
                            }
                            IconButton(onClick = { onEmailBook(book) }) {
                                Icon(Icons.Default.Email, contentDescription = "Gmail")
                            }
                            IconButton(onClick = { onExportBook(book) }) {
                                Icon(Icons.Default.FileDownload, contentDescription = "Word")
                            }
                            IconButton(onClick = { onBookLongClick(book) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Editar libro")
                            }
                            IconButton(onClick = { onDeleteBook(book) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyState(message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = message,
            textAlign = TextAlign.Center,
            fontSize = 20.sp,
            lineHeight = 30.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(32.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AddPoemsToBookDialog(
    availablePoems: List<PoemEntity>,
    selection: Set<Long>,
    onToggleSelection: (Long) -> Unit,
    onDismiss: () -> Unit,
    onAdd: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar poemas al libro") },
        text = {
            if (availablePoems.isEmpty()) {
                Text("No hay poemas disponibles para agregar.")
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                    items(availablePoems, key = { it.id }) { poem ->
                        val selected = poem.id in selection
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(onClick = { onToggleSelection(poem.id) })
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = selected, onCheckedChange = { onToggleSelection(poem.id) })
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(poem.title, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onAdd, enabled = selection.isNotEmpty()) {
                Text("Agregar al libro")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
