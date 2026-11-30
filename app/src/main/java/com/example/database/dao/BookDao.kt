package com.example.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.database.entity.BookEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
  @Query(
    """
    SELECT * FROM books WHERE grade = :grade
    ORDER BY
      CASE
        WHEN part LIKE '%الأول%' THEN 1
        WHEN part LIKE '%الثاني%' THEN 2
        ELSE 3
      END ASC,
      name ASC,
      addedDate DESC
    """
  )
  fun getBooksByGrade(grade: Int): Flow<List<BookEntity>>

  @Query(
    """
    SELECT * FROM books WHERE grade = :grade AND subject = :subject
    ORDER BY
      CASE
        WHEN part LIKE '%الأول%' THEN 1
        WHEN part LIKE '%الثاني%' THEN 2
        ELSE 3
      END ASC,
      name ASC,
      addedDate DESC
    """
  )
  fun getBooksByGradeAndSubject(grade: Int, subject: String): Flow<List<BookEntity>>

  @Query("SELECT * FROM books WHERE id = :bookId LIMIT 1")
  fun observeBookById(bookId: Long): Flow<BookEntity?>

  @Query("SELECT * FROM books WHERE id = :bookId LIMIT 1")
  suspend fun getBookById(bookId: Long): BookEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBook(book: BookEntity): Long

  @Query("UPDATE books SET lastReadPage = :page, totalPages = :totalPages WHERE id = :bookId")
  suspend fun updateReadingProgress(bookId: Long, page: Int, totalPages: Int)

  @Query("DELETE FROM books WHERE id = :bookId")
  suspend fun deleteBookById(bookId: Long)
}
