package ir.iraniyaragh.core.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import ir.iraniyaragh.core.model.IdempotencyStore
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): AppDatabase = Room
        .databaseBuilder(context, AppDatabase::class.java, "iraniyaragh-catalog.db")
        .addMigrations(CatalogMigration1To2, CommerceMigration2To3)
        .build()

    @Provides
    @Singleton
    fun catalogDao(database: AppDatabase): CatalogDao = database.catalogDao()

    @Provides
    @Singleton
    fun pendingOperationDao(database: AppDatabase): PendingOperationDao = database.pendingOperationDao()

    @Provides
    @Singleton
    fun idempotencyStore(impl: RoomIdempotencyStore): IdempotencyStore = impl
}
