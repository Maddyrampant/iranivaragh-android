package ir.iraniyaragh.core.database

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.migration.Migration
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName = "cached_products")
data class CachedProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val slug: String,
    val startingPriceAmount: String?,
    val previousPriceAmount: String?,
    val stockStatus: String,
    val imageId: String?,
    val imageAlt: String?,
    val imageUrl: String?,
    val imageWidth: Int,
    val imageHeight: Int,
    val brandId: String? = null,
    val categoryId: String? = null,
    val cachedAt: Long,
)

@Dao
interface CatalogDao {
    @Query("SELECT * FROM cached_products ORDER BY cachedAt DESC LIMIT :limit")
    suspend fun cachedProducts(limit: Int): List<CachedProductEntity>

    @Query("SELECT * FROM cached_products WHERE id = :idOrSlug OR slug = :idOrSlug ORDER BY cachedAt DESC LIMIT 1")
    suspend fun cachedProduct(idOrSlug: String): CachedProductEntity?

    @Upsert
    suspend fun upsert(products: List<CachedProductEntity>)

    @Query("DELETE FROM cached_products WHERE cachedAt < :before")
    suspend fun evictBefore(before: Long)
}

@Entity(
    tableName = "pending_operations",
    indices = [Index(value = ["kind", "scope", "state"])],
)
data class PendingOperationEntity(
    @PrimaryKey val key: String,
    val kind: String,
    val scope: String,
    val fingerprint: String,
    val state: String,
    val attempts: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val lastError: String?,
    val payload: String,
)

@Dao
interface PendingOperationDao {
    @Query(
        "SELECT * FROM pending_operations WHERE kind = :kind AND scope = :scope " +
            "AND state = 'PENDING' ORDER BY createdAt DESC LIMIT 1",
    )
    suspend fun pending(kind: String, scope: String): PendingOperationEntity?

    @Upsert
    suspend fun upsert(operation: PendingOperationEntity)

    @Query("SELECT * FROM pending_operations WHERE key = :key LIMIT 1")
    suspend fun pendingByKey(key: String): PendingOperationEntity?

    @Query(
        "SELECT * FROM pending_operations WHERE kind = :kind AND scope = :scope " +
            "ORDER BY createdAt DESC LIMIT 1",
    )
    suspend fun latest(kind: String, scope: String): PendingOperationEntity?

    @Query("SELECT * FROM pending_operations WHERE state = 'PENDING' ORDER BY createdAt ASC")
    suspend fun recoverable(): List<PendingOperationEntity>

    @Query("DELETE FROM pending_operations WHERE state != 'PENDING' AND updatedAt < :before")
    suspend fun evictSettledBefore(before: Long)
}

val CatalogMigration1To2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE cached_products ADD COLUMN brandId TEXT")
        db.execSQL("ALTER TABLE cached_products ADD COLUMN categoryId TEXT")
    }
}

val CommerceMigration2To3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS pending_operations (" +
                "key TEXT NOT NULL PRIMARY KEY, " +
                "kind TEXT NOT NULL, " +
                "scope TEXT NOT NULL, " +
                "fingerprint TEXT NOT NULL, " +
                "state TEXT NOT NULL, " +
                "attempts INTEGER NOT NULL, " +
                "createdAt INTEGER NOT NULL, " +
                "updatedAt INTEGER NOT NULL, " +
                "lastError TEXT, " +
                "payload TEXT NOT NULL)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_pending_operations_kind_scope_state " +
                "ON pending_operations (kind, scope, state)",
        )
    }
}

@Database(
    entities = [CachedProductEntity::class, PendingOperationEntity::class],
    version = 3,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun catalogDao(): CatalogDao
    abstract fun pendingOperationDao(): PendingOperationDao
}
