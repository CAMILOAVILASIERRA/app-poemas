package com.poemas.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poemas.app.data.BookEntity
import com.poemas.app.data.PoemEntity

private val PageIvory = Color(0xFFFFFBF2)
private val PageShadow = Color(0xFFE8D9BA)
private val Ink = Color(0xFF241C18)
private val Wine = Color(0xFF6E263D)
private val DeepTeal = Color(0xFF123F3A)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun BookReaderScreen(
    book: BookEntity,
    poems: List<PoemEntity>,
    onClose: () -> Unit,
    onEditPoem: (PoemEntity) -> Unit
) {
    if (poems.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(56.dp), tint = DeepTeal)
                Text("El libro está vacío", fontSize = 24.sp)
                Button(onClick = onClose) {
                    Text("Volver")
                }
            }
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { poems.size })
    val currentPoem = remember(pagerState.currentPage, poems) { poems[pagerState.currentPage] }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = book.title,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Página ${pagerState.currentPage + 1} de ${poems.size}",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar libro")
                    }
                },
                actions = {
                    IconButton(onClick = { onEditPoem(currentPoem) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar esta página")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { paddingValues ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) { page ->
            PoemReaderContent(poem = poems[page], onEdit = { onEditPoem(poems[page]) })
        }
    }
}

@Composable
fun PoemReaderContent(poem: PoemEntity, onEdit: () -> Unit) {
    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, PageShadow, RoundedCornerShape(6.dp)),
            color = PageIvory,
            shape = RoundedCornerShape(6.dp),
            tonalElevation = 1.dp,
            shadowElevation = 3.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .background(PageIvory)
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = poem.title,
                    fontSize = 31.sp,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    textAlign = TextAlign.Center,
                    color = Ink
                )
                Spacer(modifier = Modifier.height(18.dp))
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(2.dp)
                        .background(Wine, RoundedCornerShape(1.dp))
                )
                Spacer(modifier = Modifier.height(24.dp))

                if (poem.epigraph.isNotBlank()) {
                    Text(
                        text = poem.epigraph,
                        fontSize = 18.sp,
                        lineHeight = 27.sp,
                        fontStyle = FontStyle.Italic,
                        fontFamily = FontFamily.Serif,
                        textAlign = TextAlign.End,
                        color = Wine,
                        modifier = Modifier.fillMaxWidth().padding(start = 28.dp, bottom = 28.dp)
                    )
                }

                Text(
                    text = poem.body,
                    fontSize = 23.sp,
                    lineHeight = 36.sp,
                    fontFamily = FontFamily.Serif,
                    textAlign = TextAlign.Center,
                    color = Ink,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(40.dp))

                if (poem.signature.isNotBlank()) {
                    Text(
                        text = poem.signature,
                        fontSize = 19.sp,
                        fontStyle = FontStyle.Italic,
                        fontFamily = FontFamily.Serif,
                        textAlign = TextAlign.End,
                        color = DeepTeal,
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 20.dp)
                    )
                }

                Button(
                    onClick = onEdit,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepTeal)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Editar esta página", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
