package com.innout.app.data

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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amount: Double,
    val dateMillis: Long,
    val categoryId: String,
    val type: String,
    val notes: String?,
    val paymentMethod: String = PaymentMethod.UNSPECIFIED.key,
    val cardLast4: String? = null,
)

/** One overall budget per month; [monthKey] looks like "03-2026" (see AnalyticsCalculator.budgetKey). */
@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey val monthKey: String,
    val amount: Double,
)

/** Per-category monthly budget; [id] is "$monthKey:$categoryId". */
@Entity(tableName = "category_budgets")
data class CategoryBudgetEntity(
    @PrimaryKey val id: String,
    val monthKey: String,
    val categoryId: String,
    val amount: Double,
)

@Entity(tableName = "recurring_transactions")
data class RecurringTransactionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amount: Double,
    val categoryId: String,
    val type: String,
    val notes: String?,
    val frequency: String,
    val nextDueEpochDay: Long,
    val notifyWhenAdded: Boolean,
    val enabled: Boolean,
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val targetAmount: Double,
    val savedAmount: Double,
    val targetEpochDay: Long?,
    val colorHex: String,
    val iconKey: String,
)

@Dao
interface InNOutDao {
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

    // ---- category budgets ----

    @Query("SELECT * FROM category_budgets")
    fun observeCategoryBudgets(): Flow<List<CategoryBudgetEntity>>

    @Query("SELECT * FROM category_budgets WHERE monthKey = :monthKey")
    suspend fun getCategoryBudgets(monthKey: String): List<CategoryBudgetEntity>

    @Upsert
    suspend fun upsertCategoryBudget(entity: CategoryBudgetEntity)

    @Query("DELETE FROM category_budgets WHERE id = :id")
    suspend fun deleteCategoryBudget(id: String)

    @Query("DELETE FROM category_budgets")
    suspend fun clearCategoryBudgets()

    // ---- recurring transactions ----

    @Query("SELECT * FROM recurring_transactions")
    fun observeRecurringTransactions(): Flow<List<RecurringTransactionEntity>>

    @Query("SELECT * FROM recurring_transactions")
    suspend fun getRecurringTransactions(): List<RecurringTransactionEntity>

    @Upsert
    suspend fun upsertRecurringTransaction(entity: RecurringTransactionEntity)

    @Upsert
    suspend fun upsertRecurringTransactions(entities: List<RecurringTransactionEntity>)

    @Query("DELETE FROM recurring_transactions WHERE id = :id")
    suspend fun deleteRecurringTransaction(id: String)

    @Query("DELETE FROM recurring_transactions")
    suspend fun clearRecurringTransactions()

    // ---- savings goals ----

    @Query("SELECT * FROM savings_goals")
    fun observeSavingsGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals")
    suspend fun getSavingsGoals(): List<SavingsGoalEntity>

    @Upsert
    suspend fun upsertSavingsGoal(entity: SavingsGoalEntity)

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteSavingsGoal(id: String)

    @Query("DELETE FROM savings_goals")
    suspend fun clearSavingsGoals()

    @RoomTransaction
    suspend fun clearAll() {
        clearTransactions()
        clearBudgets()
        clearCategoryBudgets()
        clearRecurringTransactions()
        clearSavingsGoals()
    }
}

@Database(
    entities = [
        TransactionEntity::class,
        BudgetEntity::class,
        CategoryBudgetEntity::class,
        RecurringTransactionEntity::class,
        SavingsGoalEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class InNOutDatabase : RoomDatabase() {
    abstract fun dao(): InNOutDao

    companion object {
        @Volatile
        private var instance: InNOutDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `category_budgets` (
                        `id` TEXT NOT NULL,
                        `monthKey` TEXT NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recurring_transactions` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `notes` TEXT,
                        `frequency` TEXT NOT NULL,
                        `nextDueEpochDay` INTEGER NOT NULL,
                        `notifyWhenAdded` INTEGER NOT NULL,
                        `enabled` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `savings_goals` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `targetAmount` REAL NOT NULL,
                        `savedAmount` REAL NOT NULL,
                        `targetEpochDay` INTEGER,
                        `colorHex` TEXT NOT NULL,
                        `iconKey` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `transactions` ADD COLUMN `paymentMethod` TEXT NOT NULL DEFAULT 'unspecified'"
                )
                db.execSQL(
                    "ALTER TABLE `transactions` ADD COLUMN `cardLast4` TEXT"
                )
            }
        }

        fun get(context: Context): InNOutDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    InNOutDatabase::class.java,
                    "innout.db",
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { instance = it }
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
    paymentMethod = PaymentMethod.fromKey(paymentMethod),
    cardLast4 = cardLast4,
)

fun Transaction.toEntity() = TransactionEntity(
    id = id,
    title = title,
    amount = amount,
    dateMillis = dateMillis,
    categoryId = categoryId,
    type = type.key,
    notes = notes,
    paymentMethod = paymentMethod.key,
    cardLast4 = cardLast4,
)

fun CategoryBudgetEntity.toDomain() = CategoryBudget(
    id = id,
    monthKey = monthKey,
    categoryId = categoryId,
    amount = amount,
)

fun CategoryBudget.toEntity() = CategoryBudgetEntity(
    id = id,
    monthKey = monthKey,
    categoryId = categoryId,
    amount = amount,
)

fun RecurringTransactionEntity.toDomain() = RecurringTransaction(
    id = id,
    title = title,
    amount = amount,
    categoryId = categoryId,
    type = TransactionType.fromKey(type),
    notes = notes,
    frequency = RecurrenceFrequency.fromKey(frequency),
    nextDueDate = LocalDate.ofEpochDay(nextDueEpochDay),
    notifyWhenAdded = notifyWhenAdded,
    enabled = enabled,
)

fun RecurringTransaction.toEntity() = RecurringTransactionEntity(
    id = id,
    title = title,
    amount = amount,
    categoryId = categoryId,
    type = type.key,
    notes = notes,
    frequency = frequency.key,
    nextDueEpochDay = nextDueDate.toEpochDay(),
    notifyWhenAdded = notifyWhenAdded,
    enabled = enabled,
)

fun SavingsGoalEntity.toDomain() = SavingsGoal(
    id = id,
    name = name,
    targetAmount = targetAmount,
    savedAmount = savedAmount,
    targetDate = targetEpochDay?.let { LocalDate.ofEpochDay(it) },
    colorHex = colorHex,
    iconKey = iconKey,
)

fun SavingsGoal.toEntity() = SavingsGoalEntity(
    id = id,
    name = name,
    targetAmount = targetAmount,
    savedAmount = savedAmount,
    targetEpochDay = targetDate?.toEpochDay(),
    colorHex = colorHex,
    iconKey = iconKey,
)
