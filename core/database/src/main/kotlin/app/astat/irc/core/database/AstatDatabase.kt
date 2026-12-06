package app.astat.irc.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import app.astat.irc.core.database.dao.AstatDao
import app.astat.irc.core.database.entity.ChannelEntity
import app.astat.irc.core.database.entity.MessageEntity
import app.astat.irc.core.database.entity.MessageTranslationEntity
import app.astat.irc.core.database.entity.ReactionEntity
import app.astat.irc.core.database.entity.ServerEntity
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Database(
    entities = [
        ServerEntity::class,
        ChannelEntity::class,
        MessageEntity::class,
        ReactionEntity::class,
        MessageTranslationEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
abstract class AstatDatabase : RoomDatabase() {
    abstract fun astatDao(): AstatDao
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE servers ADD COLUMN altNickname TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE servers ADD COLUMN serverPassword TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE servers ADD COLUMN acceptInvalidCerts INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DELETE FROM messages WHERE serverId = 'astat-demo-sandbox'")
        db.execSQL("DELETE FROM reactions WHERE serverId = 'astat-demo-sandbox'")
        db.execSQL("UPDATE channels SET unreadCount = 0, mentionCount = 0 WHERE serverId = 'astat-demo-sandbox'")
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE servers ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
        db.execSQL(
            """
            UPDATE servers SET sortOrder = (
                SELECT COUNT(*) FROM servers s2
                WHERE s2.createdAtEpochMs < servers.createdAtEpochMs
                   OR (s2.createdAtEpochMs = servers.createdAtEpochMs AND s2.id < servers.id)
            )
            """.trimIndent(),
        )
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE servers ADD COLUMN clientCertAlias TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `message_translations` (
                `messageId` TEXT NOT NULL,
                `channelId` TEXT NOT NULL,
                `targetLang` TEXT NOT NULL,
                `translatedText` TEXT NOT NULL,
                `providerLabel` TEXT NOT NULL,
                `isManual` INTEGER NOT NULL,
                `updatedAtEpochMs` INTEGER NOT NULL,
                PRIMARY KEY(`messageId`, `targetLang`)
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_message_translations_channelId_targetLang` " +
                "ON `message_translations` (`channelId`, `targetLang`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_message_translations_updatedAtEpochMs` " +
                "ON `message_translations` (`updatedAtEpochMs`)",
        )
    }
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAstatDatabase(@ApplicationContext context: Context): AstatDatabase =
        Room.databaseBuilder(
            context,
            AstatDatabase::class.java,
            "astat_irc.db",
        )
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
            .build()

    @Provides
    fun provideAstatDao(database: AstatDatabase): AstatDao = database.astatDao()
}
