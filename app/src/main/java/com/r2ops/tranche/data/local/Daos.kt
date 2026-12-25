package com.r2ops.tranche.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.ReviewStatus
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface CardDao {
    @Query("SELECT * FROM cards ORDER BY archived ASC, id ASC")
    fun observeAll(): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards ORDER BY id ASC")
    suspend fun getAll(): List<CardEntity>

    @Query("SELECT * FROM cards WHERE id = :id")
    suspend fun getById(id: Long): CardEntity?

    @Query("SELECT COUNT(*) FROM cards")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(card: CardEntity): Long

    @Update
    suspend fun update(card: CardEntity)

    @Query("DELETE FROM cards WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM cards")
    suspend fun deleteAll()
}

@Dao
interface PlanDao {
    @Query("SELECT * FROM plans ORDER BY startDate DESC, id DESC")
    fun observeAll(): Flow<List<PlanEntity>>

    @Query("SELECT * FROM plans ORDER BY id ASC")
    suspend fun getAll(): List<PlanEntity>

    @Query("SELECT * FROM plans WHERE id = :id")
    suspend fun getById(id: Long): PlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(plan: PlanEntity): Long

    @Update
    suspend fun update(plan: PlanEntity)

    @Query("UPDATE plans SET status = :status WHERE id = :planId")
    suspend fun updateStatus(planId: Long, status: PlanStatus)

    @Query("DELETE FROM plans WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM plans")
    suspend fun deleteAll()
}

@Dao
interface InstallmentDao {
    @Query("SELECT * FROM installments ORDER BY dueDate ASC, number ASC")
    fun observeAll(): Flow<List<InstallmentEntity>>

    @Query("SELECT * FROM installments WHERE planId = :planId ORDER BY number ASC")
    suspend fun getByPlanId(planId: Long): List<InstallmentEntity>

    @Query("SELECT * FROM installments ORDER BY dueDate ASC, number ASC")
    suspend fun getAll(): List<InstallmentEntity>

    @Query("SELECT * FROM installments WHERE id = :id")
    suspend fun getById(id: Long): InstallmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(installments: List<InstallmentEntity>)

    @Update
    suspend fun update(installment: InstallmentEntity)

    @Query("UPDATE installments SET status = :status, paidDate = NULL WHERE planId = :planId AND status != 'PAID'")
    suspend fun markRemainingAsStatus(planId: Long, status: InstallmentStatus)

    @Query(
        """
        UPDATE installments
        SET status = 'MISSED'
        WHERE status = 'UPCOMING'
          AND dueDate < :today
          AND planId IN (SELECT id FROM plans WHERE status = 'ACTIVE')
        """
    )
    suspend fun markOverdueUpcomingAsMissed(today: LocalDate): Int

    @Query("DELETE FROM installments WHERE planId = :planId")
    suspend fun deleteByPlanId(planId: Long)

    @Query("DELETE FROM installments")
    suspend fun deleteAll()
}

@Dao
interface DetectedMessageDao {
    @Query("SELECT * FROM detected_messages ORDER BY receivedAt DESC, id DESC")
    fun observeAll(): Flow<List<DetectedMessageEntity>>

    @Query("SELECT * FROM detected_messages ORDER BY receivedAt DESC, id DESC")
    suspend fun getAll(): List<DetectedMessageEntity>

    @Query("SELECT * FROM detected_messages WHERE id = :id")
    suspend fun getById(id: Long): DetectedMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: DetectedMessageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(messages: List<DetectedMessageEntity>)

    @Update
    suspend fun update(message: DetectedMessageEntity)

    @Query("UPDATE detected_messages SET reviewStatus = :status WHERE id = :id")
    suspend fun updateReviewStatus(id: Long, status: ReviewStatus)

    @Query("DELETE FROM detected_messages")
    suspend fun deleteAll()
}

@Dao
interface ParserTemplateDao {
    @Query("SELECT * FROM parser_templates ORDER BY isBuiltIn ASC, id DESC")
    fun observeAll(): Flow<List<ParserTemplateEntity>>

    @Query("SELECT * FROM parser_templates ORDER BY isBuiltIn ASC, id DESC")
    suspend fun getAll(): List<ParserTemplateEntity>

    @Query("SELECT COUNT(*) FROM parser_templates")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(template: ParserTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(templates: List<ParserTemplateEntity>)

    @Query("DELETE FROM parser_templates WHERE isBuiltIn = 0 AND id = :id")
    suspend fun deleteCustom(id: Long)

    @Query("DELETE FROM parser_templates")
    suspend fun deleteAll()
}
