package app.astat.irc.core.database.entity

import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "message_translations",
    primaryKeys = ["messageId", "targetLang"],
    indices = [
        Index(value = ["channelId", "targetLang"]),
        Index(value = ["updatedAtEpochMs"]),
    ],
)
data class MessageTranslationEntity(
    val messageId: String,
    val channelId: String,
    val targetLang: String,
    val translatedText: String,
    val providerLabel: String,
    val isManual: Boolean,
    val updatedAtEpochMs: Long,
)
