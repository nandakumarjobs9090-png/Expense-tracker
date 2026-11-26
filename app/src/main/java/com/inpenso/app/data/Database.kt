package com.inpenso.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction as RoomTransaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amount: Double,
    val dateMillis: Long,
    val categoryId: String,
    val type: String,
    val notes: String?,
)

/** One budget per month; [monthKey] looks like "03-2026" (see AnalyticsCalculator.budgetKey). */
@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey val monthKey: String,
    val amount: Double,
)

@Dao
interface InpensoDao {
    @Query("SELECT * FROM transactions")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions")
    suspend fun getTransactions(): List<TransactionEntity>

    @Upsert
    suspend fun upsertTransaction(entity: TransactionEntity)

    @Upsert
    suspend fun upsertTransactions(entities: List<TransactionEntity>)

    @Query("DELETE FROM transactions WHERE id IN (:ids)")
    suspend fun deleteTransactions(ids: List<String>)

    @Query("DELETE FROM transactions")
    suspend fun clearTransactions()

    @Query("SELECT * FROM budgets")
    fun observeBudgets(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets")
    suspend fun getBudgets(): List<BudgetEntity>

    @Upsert
    suspend fun upsertBudget(entity: BudgetEntity)

    @Query("DELETE FROM budgets WHERE monthKey = :monthKey")
    suspend fun deleteBudget(monthKey: String)

    @Query("DELETE FROM budgets")
    suspend fun clearBudgets()

    @RoomTransaction
    suspend fun clearAll() {
        clearTransactions()
        clearBudgets()
    }
}

@Database(
    entities = [TransactionEntity::class, BudgetEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class InpensoDatabase : RoomDatabase() {
    abstract fun dao(): InpensoDao

    companion object {
        @Volatile
        private var instance: InpensoDatabase? = null

        fun get(context: Context): InpensoDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    InpensoDatabase::class.java,
                    "inpenso.db",
                ).build().also { instance = it }
            }
    }
}

fun TransactionEntity.toDomain() = Transaction(
    id = id,
    title = title,
    amount = amount,
    dateMillis = dateMillis,
    categoryId = categoryId,
    type = TransactionType.fromKey(type),
    notes = notes,
)

fun Transaction.toEntity() = TransactionEntity(
    id = id,
    title = title,
    amount = amount,
    dateMillis = dateMillis,
    categoryId = categoryId,
    type = type.key,
    notes = notes,
)
