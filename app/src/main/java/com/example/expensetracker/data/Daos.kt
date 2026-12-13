package com.example.expensetracker.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE deleted = 0 ORDER BY name")
    fun all(): Flow<List<Category>>
    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun get(id: String): Category?
    @Query("SELECT * FROM categories WHERE updatedAt > :since")
    suspend fun changedSince(since: Long): List<Category>
    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(item: Category)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putAll(items: List<Category>)
}

@Dao
interface SubDao {
    @Query("SELECT * FROM subcategories WHERE deleted = 0 ORDER BY name")
    fun all(): Flow<List<SubCategory>>
    @Query("SELECT * FROM subcategories WHERE id = :id")
    suspend fun get(id: String): SubCategory?
    @Query("SELECT * FROM subcategories WHERE updatedAt > :since")
    suspend fun changedSince(since: Long): List<SubCategory>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(item: SubCategory)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putAll(items: List<SubCategory>)
}

@Dao
interface TxnDao {
    @Query("SELECT * FROM txns WHERE deleted = 0 ORDER BY day DESC, updatedAt DESC")
    fun all(): Flow<List<Txn>>
    @Query("SELECT * FROM txns WHERE id = :id")
    suspend fun get(id: String): Txn?
    @Query("SELECT COUNT(*) FROM txns WHERE deleted = 0 AND day = :day")
    suspend fun countOnDay(day: Long): Int
    @Query("SELECT * FROM txns WHERE updatedAt > :since")
    suspend fun changedSince(since: Long): List<Txn>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(item: Txn)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putAll(items: List<Txn>)
}

@Dao
interface RecurringDao {
    @Query("SELECT * FROM recurring WHERE deleted = 0 ORDER BY name")
    fun all(): Flow<List<RecurringRule>>
    @Query("SELECT * FROM recurring WHERE deleted = 0 AND active = 1")
    suspend fun activeNow(): List<RecurringRule>
    @Query("SELECT * FROM recurring WHERE id = :id")
    suspend fun get(id: String): RecurringRule?
    @Query("SELECT * FROM recurring WHERE updatedAt > :since")
    suspend fun changedSince(since: Long): List<RecurringRule>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(item: RecurringRule)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putAll(items: List<RecurringRule>)
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals WHERE deleted = 0 ORDER BY targetDay")
    fun all(): Flow<List<Goal>>
    @Query("SELECT * FROM goals WHERE id = :id")
    suspend fun get(id: String): Goal?
    @Query("SELECT * FROM goals WHERE updatedAt > :since")
    suspend fun changedSince(since: Long): List<Goal>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(item: Goal)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putAll(items: List<Goal>)
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE deleted = 0")
    fun all(): Flow<List<Budget>>
    @Query("SELECT * FROM budgets WHERE id = :id")
    suspend fun get(id: String): Budget?
    @Query("SELECT * FROM budgets WHERE updatedAt > :since")
    suspend fun changedSince(since: Long): List<Budget>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(item: Budget)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putAll(items: List<Budget>)
}

@Database(
    entities = [Category::class, SubCategory::class, Txn::class, RecurringRule::class, Goal::class, Budget::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDb : RoomDatabase() {
    abstract fun categories(): CategoryDao
    abstract fun subs(): SubDao
    abstract fun txns(): TxnDao
    abstract fun recurring(): RecurringDao
    abstract fun goals(): GoalDao
    abstract fun budgets(): BudgetDao
}
