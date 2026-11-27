package com.nebulatech.installmentpulse.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.nebulatech.installmentpulse.data.security.KeystorePassphraseProvider
import com.nebulatech.installmentpulse.domain.parser.MessageParserEngine
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [
        CardEntity::class,
        PlanEntity::class,
        InstallmentEntity::class,
        DetectedMessageEntity::class,
        ParserTemplateEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class InstallmentPulseDatabase : RoomDatabase() {
    abstract fun cardDao(): CardDao
    abstract fun planDao(): PlanDao
    abstract fun installmentDao(): InstallmentDao
    abstract fun detectedMessageDao(): DetectedMessageDao
    abstract fun parserTemplateDao(): ParserTemplateDao

    companion object {
        private const val DB_NAME = "installment_pulse_encrypted.db"

        fun create(
            context: Context,
            passphraseProvider: KeystorePassphraseProvider
        ): InstallmentPulseDatabase {
            System.loadLibrary("sqlcipher")
            val passphrase = passphraseProvider.getOrCreateDatabasePassphrase()
            val factory = SupportOpenHelperFactory(passphrase)
            return Room.databaseBuilder(
                context.applicationContext,
                InstallmentPulseDatabase::class.java,
                DB_NAME
            )
                .openHelperFactory(factory)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
        }
    }
}

object DatabaseSeeder {
    suspend fun seedIfEmpty(db: InstallmentPulseDatabase) {
        val templateDao = db.parserTemplateDao()
        if (templateDao.count() == 0) {
            templateDao.insertAll(MessageParserEngine.builtInTemplates().map { it.toEntity() })
        }
    }
}
