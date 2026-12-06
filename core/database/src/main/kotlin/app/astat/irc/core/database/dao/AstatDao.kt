package app.astat.irc.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import app.astat.irc.core.database.entity.ChannelEntity
import app.astat.irc.core.database.entity.MessageEntity
import app.astat.irc.core.database.entity.MessageTranslationEntity
import app.astat.irc.core.database.entity.ReactionEntity
import app.astat.irc.core.database.entity.ServerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AstatDao {

    @Query("SELECT * FROM servers ORDER BY sortOrder ASC, createdAtEpochMs ASC")
    fun observeServers(): Flow<List<ServerEntity>>

    @Query("SELECT * FROM servers ORDER BY sortOrder ASC, createdAtEpochMs ASC")
    suspend fun getServersOnce(): List<ServerEntity>

    @Query("SELECT COUNT(*) FROM servers")
    suspend fun serverCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertServer(server: ServerEntity)

    @Query("UPDATE servers SET sortOrder = :sortOrder WHERE id = :serverId")
    suspend fun updateServerSortOrder(serverId: String, sortOrder: Int)

    @Transaction
    suspend fun reorderServers(orderedIds: List<String>) {
        orderedIds.forEachIndexed { index, id ->
            updateServerSortOrder(id, index)
        }
    }

    @Query("UPDATE servers SET nickname = :nickname WHERE id = :serverId")
    suspend fun updateServerNickname(serverId: String, nickname: String)

    @Query("DELETE FROM servers WHERE id = :serverId")
    suspend fun deleteServer(serverId: String)

    @Query("DELETE FROM channels WHERE serverId = :serverId")
    suspend fun deleteChannelsForServer(serverId: String)

    @Query("DELETE FROM messages WHERE serverId = :serverId")
    suspend fun deleteMessagesForServer(serverId: String)

    @Query("DELETE FROM reactions WHERE serverId = :serverId")
    suspend fun deleteReactionsForServer(serverId: String)

    @Query("DELETE FROM messages WHERE serverId = :serverId AND targetNormalized = :targetNormalized")
    suspend fun deleteMessagesForChannel(serverId: String, targetNormalized: String)

    @Query("DELETE FROM reactions WHERE serverId = :serverId AND targetNormalized = :targetNormalized")
    suspend fun deleteReactionsForChannel(serverId: String, targetNormalized: String)

    @Query("SELECT * FROM channels WHERE isJoined = 1 ORDER BY lastTimestampEpochMs DESC")
    fun observeJoinedChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE id = :channelId LIMIT 1")
    fun observeChannel(channelId: String): Flow<ChannelEntity?>

    @Query("SELECT * FROM channels WHERE id = :channelId LIMIT 1")
    suspend fun getChannelOnce(channelId: String): ChannelEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChannelIgnore(channel: ChannelEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannel(channel: ChannelEntity)

    @Query("UPDATE channels SET unreadCount = 0, mentionCount = 0 WHERE id = :channelId")
    suspend fun clearChannelUnread(channelId: String)

    @Query("UPDATE channels SET unreadCount = 0, mentionCount = 0")
    suspend fun clearAllUnread()

    @Query("UPDATE channels SET topic = :topic WHERE id = :channelId")
    suspend fun updateChannelTopic(channelId: String, topic: String)

    @Query("UPDATE channels SET memberCount = :count WHERE id = :channelId")
    suspend fun updateChannelMemberCount(channelId: String, count: Int)

    @Query("UPDATE channels SET isJoined = :joined WHERE id = :channelId")
    suspend fun updateChannelJoined(channelId: String, joined: Boolean)

    @Query(
        "SELECT * FROM (" +
            "SELECT * FROM messages WHERE serverId = :serverId AND targetNormalized = :targetNormalized " +
            "ORDER BY timestampEpochMs DESC LIMIT :limit" +
            ") ORDER BY timestampEpochMs ASC",
    )
    fun observeMessages(
        serverId: String,
        targetNormalized: String,
        limit: Int = 500,
    ): Flow<List<MessageEntity>>

    @Query(
        "SELECT MIN(timestampEpochMs) FROM messages " +
            "WHERE serverId = :serverId AND targetNormalized = :targetNormalized",
    )
    suspend fun getOldestMessageTimestamp(serverId: String, targetNormalized: String): Long?

    @Query("SELECT MAX(timestampEpochMs) FROM messages WHERE serverId = :serverId")
    suspend fun getLatestServerMessageTimestamp(serverId: String): Long?

    @Query(
        "SELECT EXISTS(" +
            "SELECT 1 FROM messages " +
            "WHERE serverId = :serverId " +
            "AND targetNormalized = :targetNormalized " +
            "AND LOWER(senderNick) = LOWER(:senderNick) " +
            "AND rawContent = :rawContent " +
            "AND timestampEpochMs BETWEEN :minTimestampMs AND :maxTimestampMs" +
            ")",
    )
    suspend fun hasSimilarMessage(
        serverId: String,
        targetNormalized: String,
        senderNick: String,
        rawContent: String,
        minTimestampMs: Long,
        maxTimestampMs: Long,
    ): Boolean

    @Query(
        "SELECT * FROM messages WHERE serverId = :serverId AND targetNormalized = :targetNormalized " +
            "AND rawContent LIKE '%' || :query || '%' ORDER BY timestampEpochMs DESC LIMIT 100",
    )
    suspend fun searchMessagesInChannel(
        serverId: String,
        targetNormalized: String,
        query: String,
    ): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE serverId = :serverId AND msgId = :msgId LIMIT 1")
    suspend fun getMessageByMsgId(serverId: String, msgId: String): MessageEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMessagesIgnore(messages: List<MessageEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: MessageEntity)

    @Query("SELECT * FROM messages WHERE isMention = 1 ORDER BY timestampEpochMs DESC LIMIT 200")
    fun observeMentions(): Flow<List<MessageEntity>>

    @Query("SELECT * FROM reactions WHERE serverId = :serverId AND targetNormalized = :targetNormalized")
    fun observeReactions(
        serverId: String,
        targetNormalized: String,
    ): Flow<List<ReactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReaction(reaction: ReactionEntity)

    @Query(
        "DELETE FROM reactions WHERE serverId = :serverId AND targetMsgId = :targetMsgId " +
            "AND emoji = :emoji AND senderNick = :senderNick",
    )
    suspend fun deleteReaction(
        serverId: String,
        targetMsgId: String,
        emoji: String,
        senderNick: String,
    )

    @Query(
        "SELECT * FROM message_translations WHERE channelId = :channelId AND LOWER(targetLang) = LOWER(:targetLang)",
    )
    fun observeChannelTranslations(
        channelId: String,
        targetLang: String,
    ): Flow<List<MessageTranslationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessageTranslation(entity: MessageTranslationEntity)

    @Query(
        "DELETE FROM message_translations WHERE messageId = :messageId AND LOWER(targetLang) = LOWER(:targetLang)",
    )
    suspend fun deleteMessageTranslation(messageId: String, targetLang: String)

    @Query("DELETE FROM message_translations WHERE channelId = :channelId")
    suspend fun deleteTranslationsForChannel(channelId: String)

    @Query("DELETE FROM message_translations WHERE channelId LIKE :serverPrefix || '%'")
    suspend fun deleteTranslationsForServer(serverPrefix: String)

    @Query("DELETE FROM message_translations")
    suspend fun clearAllMessageTranslations()

    @Query(
        "DELETE FROM message_translations WHERE rowid NOT IN (" +
            "SELECT rowid FROM message_translations ORDER BY updatedAtEpochMs DESC LIMIT :keepLimit" +
            ")",
    )
    suspend fun pruneOldMessageTranslations(keepLimit: Int = 3000)
}
