package com.example.expensetracker.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkspaceDao {
    @Query("SELECT * FROM workspaces WHERE deleted = 0 ORDER BY name")
    fun all(): Flow<List<Workspace>>
    @Query("SELECT * FROM workspaces WHERE id = :id")
    suspend fun get(id: String): Workspace?
    @Query("SELECT * FROM workspaces WHERE updatedAt > :since")
    suspend fun changedSince(since: Long): List<Workspace>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(item: Workspace)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putAll(items: List<Workspace>)
}

@Dao
interface TenantDao {
    @Query("SELECT * FROM tenants WHERE deleted = 0 ORDER BY name")
    fun all(): Flow<List<Tenant>>
    @Query("SELECT * FROM tenants WHERE workspaceId = :ws AND deleted = 0")
    suspend fun inWorkspace(ws: String): List<Tenant>
    @Query("SELECT * FROM tenants WHERE id = :id")
    suspend fun get(id: String): Tenant?
    @Query("SELECT * FROM tenants WHERE updatedAt > :since")
    suspend fun changedSince(since: Long): List<Tenant>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(item: Tenant)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putAll(items: List<Tenant>)
}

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
    @Query("SELECT * FROM categories WHERE workspaceId = :ws AND deleted = 0")
    suspend fun inWorkspace(ws: String): List<Category>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(item: Category)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putAll(items: List<Category>)
}

@Dao
interface SubDao {
    @Query("SELECT * FROM subcategories WHERE deleted = 0 ORDER BY name")
    fun all(): Flow<List<SubCategory>>
    @Query("SELECT * FROM subcategories WHERE deleted = 0 AND categoryId IN (SELECT id FROM categories WHERE workspaceId = :ws)")
    suspend fun inWorkspace(ws: String): List<SubCategory>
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
    @Query("SELECT * FROM txns WHERE workspaceId = :ws AND deleted = 0")
    suspend fun inWorkspace(ws: String): List<Txn>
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
    @Query("SELECT * FROM recurring WHERE workspaceId = :ws AND deleted = 0")
    suspend fun inWorkspace(ws: String): List<RecurringRule>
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
    @Query("SELECT * FROM goals WHERE workspaceId = :ws AND deleted = 0")
    suspend fun inWorkspace(ws: String): List<Goal>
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
    @Query("SELECT * FROM budgets WHERE deleted = 0 AND id IN (SELECT id FROM categories WHERE workspaceId = :ws)")
    suspend fun inWorkspace(ws: String): List<Budget>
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
    entities = [Workspace::class, Category::class, SubCategory::class, Txn::class, RecurringRule::class, Goal::class, Budget::class, Tenant::class],
    version = 3,
    exportSchema = false,
)
abstract class AppDb : RoomDatabase() {
    abstract fun workspaces(): WorkspaceDao
    abstract fun categories(): CategoryDao
    abstract fun subs(): SubDao
    abstract fun txns(): TxnDao
    abstract fun recurring(): RecurringDao
    abstract fun goals(): GoalDao
    abstract fun budgets(): BudgetDao
    abstract fun tenants(): TenantDao
}

/** Version 1 had a single set of data. It all moves into the "default" organization. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `workspaces` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `opening` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        for (t in listOf("categories", "txns", "recurring", "goals")) {
            db.execSQL("ALTER TABLE `$t` ADD COLUMN `workspaceId` TEXT NOT NULL DEFAULT 'default'")
        }
    }
}

/** Adds organization types, the extra entry fields and the tenants table. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `workspaces` ADD COLUMN `type` TEXT NOT NULL DEFAULT 'GENERAL'")
        db.execSQL("ALTER TABLE `workspaces` ADD COLUMN `budget` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `workspaces` ADD COLUMN `area` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `txns` ADD COLUMN `party` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `txns` ADD COLUMN `ref` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `txns` ADD COLUMN `stage` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `txns` ADD COLUMN `room` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `txns` ADD COLUMN `qty` REAL NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `txns` ADD COLUMN `unit` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `txns` ADD COLUMN `rate` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `txns` ADD COLUMN `unpaid` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `txns` ADD COLUMN `tenantId` TEXT NOT NULL DEFAULT ''")
        db.execSQL("CREATE TABLE IF NOT EXISTS `tenants` (`id` TEXT NOT NULL, `workspaceId` TEXT NOT NULL, `name` TEXT NOT NULL, `phone` TEXT NOT NULL, `room` TEXT NOT NULL, `rent` INTEGER NOT NULL, `deposit` INTEGER NOT NULL, `joinDay` INTEGER NOT NULL, `dueDay` INTEGER NOT NULL, `active` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))")
    }
}
