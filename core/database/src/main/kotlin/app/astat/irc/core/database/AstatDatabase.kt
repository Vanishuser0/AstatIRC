package app.astat.irc.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
    version = 1,
    exportSchema = true,
)
abstract class AstatDatabase : RoomDatabase() {
    abstract fun astatDao(): AstatDao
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
        ).build()

    @Provides
    fun provideAstatDao(database: AstatDatabase): AstatDao = database.astatDao()
}
