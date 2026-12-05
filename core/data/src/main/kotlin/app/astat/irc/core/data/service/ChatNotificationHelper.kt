package app.astat.irc.core.data.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import app.astat.irc.core.data.R
import app.astat.irc.core.irc.format.IrcTextFormatter
import app.astat.irc.core.model.ChatMessage
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatNotificationHelper @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val historyByChannel = ConcurrentHashMap<String, MutableList<NotificationEntry>>()

    private data class NotificationEntry(
        val sender: String,
        val text: String,
        val timestampMs: Long,
    )

    fun notifyMessages(
        channelId: String,
        conversationTitle: String,
        serverName: String,
        myNickname: String,
        isDirectMessage: Boolean,
        newMessages: List<ChatMessage>,
    ) {
        if (newMessages.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        ensureChannel(manager)

        val entries = historyByChannel.getOrPut(channelId) { mutableListOf() }
        synchronized(entries) {
            for (msg in newMessages) {
                entries += NotificationEntry(
                    sender = msg.senderNick,
                    text = IrcTextFormatter.plainPreview(msg.rawContent).ifBlank { msg.rawContent },
                    timestampMs = msg.timestampEpochMs,
                )
            }
            if (entries.size > 6) {
                entries.subList(0, entries.size - 6).clear()
            }
        }

        val snapshot = synchronized(entries) { entries.toList() }
        val mePerson = Person.Builder()
            .setName(myNickname.ifBlank { context.getString(R.string.msg_notif_you) })
            .build()
        val style = NotificationCompat.MessagingStyle(mePerson)
            .setGroupConversation(!isDirectMessage)
            .setConversationTitle(if (isDirectMessage) null else "$conversationTitle ($serverName)")

        for (item in snapshot) {
            val senderPerson = Person.Builder().setName(item.sender).build()
            style.addMessage(item.text, item.timestampMs, senderPerson)
        }

        val reqCode = channelId.hashCode()
        val launchIntent = (context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent()).apply {
            putExtra(EXTRA_CHANNEL_ID, channelId)
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            reqCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val replyIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_REPLY
            putExtra(EXTRA_CHANNEL_ID, channelId)
            putExtra(NotificationActionReceiver.EXTRA_MY_NICK, myNickname)
        }
        val replyFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val replyPendingIntent = PendingIntent.getBroadcast(
            context,
            reqCode + 1,
            replyIntent,
            replyFlags,
        )
        val remoteInput = RemoteInput.Builder(NotificationActionReceiver.KEY_TEXT_REPLY)
            .setLabel(context.getString(R.string.msg_notif_reply_hint))
            .build()
        val replyAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_send,
            context.getString(R.string.msg_notif_reply),
            replyPendingIntent,
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .build()

        val markReadIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_MARK_READ
            putExtra(EXTRA_CHANNEL_ID, channelId)
        }
        val markReadPendingIntent = PendingIntent.getBroadcast(
            context,
            reqCode + 2,
            markReadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setStyle(style)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .addAction(replyAction)
            .addAction(
                android.R.drawable.ic_menu_view,
                context.getString(R.string.msg_notif_mark_read),
                markReadPendingIntent,
            )
            .build()

        runCatching {
            manager.notify(notificationIdFor(channelId), notification)
        }
    }

    fun clearChannel(channelId: String) {
        historyByChannel.remove(channelId)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.cancel(notificationIdFor(channelId))
    }

    fun clearAll() {
        val keys = historyByChannel.keys.toList()
        historyByChannel.clear()
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        keys.forEach { manager.cancel(notificationIdFor(it)) }
    }

    private fun ensureChannel(manager: NotificationManager) {
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.msg_notif_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.msg_notif_channel_desc)
                setShowBadge(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun notificationIdFor(channelId: String): Int =
        10_000 + (channelId.hashCode() and 0x7FFF)

    companion object {
        private const val CHANNEL_ID = "astat_irc_messages"
        const val EXTRA_CHANNEL_ID = "extra_channel_id"
    }
}
