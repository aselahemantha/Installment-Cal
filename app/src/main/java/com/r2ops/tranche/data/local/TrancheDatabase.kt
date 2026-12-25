package com.r2ops.tranche.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.r2ops.tranche.data.security.KeystorePassphraseProvider
import com.r2ops.tranche.domain.parser.MessageParserEngine
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [
        CardEntity::class,
        PlanEntity::class,
        InstallmentEntity::class,
        DetectedMessageEntity::class,
        ParserTemplateEntity::class
    ],
    version = 6,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class TrancheDatabase : RoomDatabase() {
    abstract fun cardDao(): CardDao
    abstract fun planDao(): PlanDao
    abstract fun installmentDao(): InstallmentDao
    abstract fun detectedMessageDao(): DetectedMessageDao
    abstract fun parserTemplateDao(): ParserTemplateDao

    companion object {
        private const val DB_NAME = "tranche_encrypted.db"

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE plans ADD COLUMN includeFeeInInstallments INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE cards ADD COLUMN monthlyBudgetCap INTEGER DEFAULT NULL"
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE plans ADD COLUMN interestType TEXT NOT NULL DEFAULT 'REDUCING_BALANCE'"
                )
                db.execSQL(
                    "ALTER TABLE plans ADD COLUMN frequency TEXT NOT NULL DEFAULT 'MONTHLY'"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE plans ADD COLUMN warrantyExpiryDate INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE plans ADD COLUMN returnWindowDate INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE plans ADD COLUMN receiptFileName TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE plans ADD COLUMN receiptMimeType TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE plans ADD COLUMN receiptDisplayName TEXT DEFAULT NULL")
            }
        }

        fun create(
            context: Context,
            passphraseProvider: KeystorePassphraseProvider
        ): TrancheDatabase {
            System.loadLibrary("sqlcipher")
            val passphrase = passphraseProvider.getOrCreateDatabasePassphrase()
            val factory = SupportOpenHelperFactory(passphrase)
            return Room.databaseBuilder(
                context.applicationContext,
                TrancheDatabase::class.java,
                DB_NAME
            )
                .openHelperFactory(factory)
                .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
        }
    }
}

object DatabaseSeeder {
    suspend fun seedIfEmpty(db: TrancheDatabase) {
        val templateDao = db.parserTemplateDao()
        if (templateDao.count() == 0) {
            templateDao.insertAll(MessageParserEngine.builtInTemplates().map { it.toEntity() })
        }
    }
}
