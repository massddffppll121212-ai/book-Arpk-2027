package com.example.ui.books

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Grade
import com.example.data.model.Subject
import com.example.data.model.VerificationStatus
import com.example.database.entity.BookEntity
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusGreenText
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.StatusRedText
import com.example.ui.theme.StatusYellowBg
import com.example.ui.theme.StatusYellowText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EmptyBooksState(
  onAddBookClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth().padding(28.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
      modifier = Modifier.size(88.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Default.PictureAsPdf,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(42.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(20.dp))

    Text(
      text = stringResource(id = R.string.empty_books_message),
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onBackground,
      textAlign = TextAlign.Center,
      modifier = Modifier.testTag("empty_books_message"),
    )

    Spacer(modifier = Modifier.height(10.dp))

    Text(
      text = "اختر ملف PDF من ذاكرة جهازك لربطه بهذا الصف والمادة وقراءته دون اتصال.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(24.dp))

    Button(
      onClick = onAddBookClick,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.height(52.dp).testTag("empty_add_book_button"),
    ) {
      Icon(imageVector = Icons.Default.Add, contentDescription = null)
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = stringResource(id = R.string.action_add_pdf_book),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
fun BookItemCard(
  book: BookEntity,
  onOpenClick: () -> Unit,
  onDeleteClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val gradeLabel = Grade.fromNumber(book.grade)?.displayName ?: "الصف ${book.grade}"
  val subjectLabel = Subject.fromId(book.subject)?.displayName ?: book.subject
  val dateFormatted =
    SimpleDateFormat("yyyy/MM/dd", Locale("ar")).format(Date(book.addedDate))
  var showDetailsDialog by remember { mutableStateOf(false) }

  Card(
    onClick = onOpenClick,
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    modifier = modifier.fillMaxWidth().testTag("book_card_${book.id}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(46.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Default.PictureAsPdf,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
              )
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text(
              text = book.name,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "$gradeLabel • $subjectLabel",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { showDetailsDialog = true },
            modifier = Modifier.testTag("info_book_${book.id}"),
          ) {
            Icon(
              imageVector = Icons.Default.Info,
              contentDescription = "بيانات التوثيق والمعرف الثابت",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          IconButton(
            onClick = onDeleteClick,
            modifier = Modifier.testTag("delete_book_${book.id}"),
          ) {
            Icon(
              imageVector = Icons.Default.DeleteOutline,
              contentDescription = "حذف الكتاب",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        VerificationStatusBadge(status = book.verificationStatus)
        if (book.part.isNotBlank()) {
          MetadataChip(text = book.part)
        }
        if (book.edition.isNotBlank()) {
          MetadataChip(text = "طبعة ${book.edition}")
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "المصدر: ${book.source.ifBlank { "ملف من الجهاز" }}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Text(
          text =
            if (book.totalPages > 0) {
              val readDisplay = (book.lastReadPage + 1).coerceAtLeast(0)
              "$readDisplay / ${book.totalPages} صفحة • $dateFormatted"
            } else {
              dateFormatted
            },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }

  if (showDetailsDialog) {
    AlertDialog(
      onDismissRequest = { showDetailsDialog = false },
      title = { Text("بيانات الكتاب والتوثيق") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          VerificationStatusBadge(status = book.verificationStatus)
          Text(
            text = "المعرف الثابت: ${book.stableId.ifBlank { "غير معين" }}",
            style = MaterialTheme.typography.bodySmall,
          )
          Text(
            text = "الإصدار: ${book.contentVersion}",
            style = MaterialTheme.typography.bodySmall,
          )
          Text(
            text =
              if (book.sha256.isNotBlank()) "البصمة الرقمية SHA-256:\n${book.sha256}"
              else "البصمة الرقمية: غير محسوبة",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text =
              book.verificationNotes.ifBlank { book.verificationStatus.description },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { showDetailsDialog = false }) { Text("إغلاق") }
      },
    )
  }
}

@Composable
fun VerificationStatusBadge(status: VerificationStatus) {
  val (bgColor, textColor) =
    when (status) {
      VerificationStatus.GREEN -> StatusGreenBg to StatusGreenText
      VerificationStatus.YELLOW -> StatusYellowBg to StatusYellowText
      VerificationStatus.RED -> StatusRedBg to StatusRedText
    }

  Surface(
    shape = RoundedCornerShape(50),
    color = bgColor,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Default.Verified,
        contentDescription = null,
        tint = textColor,
        modifier = Modifier.size(14.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = status.arabicLabel,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = textColor,
      )
    }
  }
}

@Composable
private fun MetadataChip(text: String) {
  Surface(
    shape = RoundedCornerShape(50),
    color = MaterialTheme.colorScheme.surfaceVariant,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}
