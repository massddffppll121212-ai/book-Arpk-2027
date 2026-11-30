package com.example.ui.books

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Subject
import com.example.database.entity.BookEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
  viewModel: BooksViewModel,
  onBackClick: () -> Unit,
  onAddBookClick: (Subject?) -> Unit,
  onOpenBookClick: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  var bookPendingDelete by remember { mutableStateOf<BookEntity?>(null) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = stringResource(id = R.string.action_my_library),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = uiState.currentGrade.displayName,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onBackClick,
            modifier = Modifier.testTag("library_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(id = R.string.cd_back),
            )
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
          ),
      )
    },
    floatingActionButton = {
      if (uiState.books.isNotEmpty()) {
        ExtendedFloatingActionButton(
          onClick = { onAddBookClick(uiState.selectedSubjectFilter) },
          icon = { Icon(imageVector = Icons.Default.Add, contentDescription = null) },
          text = { Text(text = stringResource(id = R.string.action_add_pdf_book)) },
          modifier = Modifier.testTag("library_add_book_fab"),
        )
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()) {
        LazyRow(
          modifier = Modifier.fillMaxWidth(),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          item {
            FilterChip(
              selected = uiState.selectedSubjectFilter == null,
              onClick = { viewModel.setSubjectFilter(null) },
              label = { Text("الكل") },
            )
          }
          items(Subject.entries, key = { it.id }) { subject ->
            FilterChip(
              selected = uiState.selectedSubjectFilter == subject,
              onClick = { viewModel.setSubjectFilter(subject) },
              label = { Text(subject.displayName) },
            )
          }
        }

        if (uiState.books.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyBooksState(
              onAddBookClick = { onAddBookClick(uiState.selectedSubjectFilter) },
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(uiState.books, key = { it.id }) { book ->
              BookItemCard(
                book = book,
                onOpenClick = { onOpenBookClick(book.id) },
                onDeleteClick = { bookPendingDelete = book },
              )
            }
          }
        }
      }
    }
  }

  bookPendingDelete?.let { pending ->
    AlertDialog(
      onDismissRequest = { bookPendingDelete = null },
      title = { Text(text = "حذف الكتاب") },
      text = { Text(text = "هل تريد حذف \"${pending.name}\" من مكتبتك المحلية؟") },
      confirmButton = {
        TextButton(
          onClick = {
            viewModel.deleteBook(pending)
            bookPendingDelete = null
          }
        ) {
          Text(text = "حذف", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { bookPendingDelete = null }) { Text(text = "إلغاء") }
      },
    )
  }
}
