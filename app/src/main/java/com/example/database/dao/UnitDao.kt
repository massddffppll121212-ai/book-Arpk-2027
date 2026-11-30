package com.example.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.database.entity.UnitEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UnitDao {
  @Query(
    """
    SELECT * FROM units WHERE grade = :grade AND subject = :subject
    ORDER BY
      CASE
        WHEN part LIKE '%الأول%' THEN 1
        WHEN part LIKE '%الثاني%' THEN 2
        ELSE 3
      END ASC,
      unitNumber ASC,
      id ASC
    """
  )
  fun getUnitsByGradeAndSubject(grade: Int, subject: String): Flow<List<UnitEntity>>

  @Query("SELECT * FROM units WHERE id = :unitId LIMIT 1")
  fun observeUnitById(unitId: Long): Flow<UnitEntity?>

  @Query("SELECT * FROM units WHERE stableId = :stableId LIMIT 1")
  suspend fun getUnitByStableId(stableId: String): UnitEntity?

  @Query(
    """
    UPDATE units SET bookId = :bookId
    WHERE grade = :grade AND subject = :subject
      AND (:part = '' OR :part = 'غير محدد' OR part = :part OR part = '')
      AND (bookId IS NULL OR bookId NOT IN (SELECT id FROM books))
    """
  )
  suspend fun linkBookIdToUnlinkedUnits(grade: Int, subject: String, part: String, bookId: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertUnit(unit: UnitEntity): Long

  @Query("DELETE FROM units WHERE id = :unitId")
  suspend fun deleteUnitById(unitId: Long)
}
