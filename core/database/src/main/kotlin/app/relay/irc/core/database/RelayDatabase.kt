package app.relay.irc.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import app.relay.irc.core.database.dao.RelayDao
import app.relay.irc.core.database.entity.ChannelEntity
import app.relay.irc.core.database.entity.MessageEntity
import app.relay.irc.core.database.entity.ReactionEntity
import app.relay.irc.core.database.entity.ServerEntity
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
abstract class RelayDatabase : RoomDatabase() {
    abstract fun relayDao(): RelayDao
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideRelayDatabase(@ApplicationContext context: Context): RelayDatabase =
        Room.databaseBuilder(
            context,
            RelayDatabase::class.java,
            "relay_irc.db",
        ).build()

    @Provides
    fun provideRelayDao(database: RelayDatabase): RelayDao = database.relayDao()
}
