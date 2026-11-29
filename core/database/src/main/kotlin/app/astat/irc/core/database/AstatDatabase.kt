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
    ],
    version = 3,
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
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .build()

    @Provides
    fun provideAstatDao(database: AstatDatabase): AstatDao = database.astatDao()
}
