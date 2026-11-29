package app.astat.irc.core.data.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import app.astat.irc.core.data.repository.AstatRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {

    @Inject
    lateinit var repository: AstatRepository

    @Inject
    lateinit var notificationHelper: ChatNotificationHelper

    override fun onReceive(context: Context, intent: Intent) {
        val channelId = intent.getStringExtra(ChatNotificationHelper.EXTRA_CHANNEL_ID) ?: return
        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        scope.launch {
            try {
                when (intent.action) {
                    ACTION_REPLY -> {
                        val replyText = RemoteInput.getResultsFromIntent(intent)
                            ?.getCharSequence(KEY_TEXT_REPLY)
                            ?.toString()
                            ?.trim()
                        if (!replyText.isNullOrEmpty()) {
                            repository.sendMessage(channelId, replyText)
                        }
                        repository.markChannelRead(channelId)
                        notificationHelper.clearChannel(channelId)
                    }
                    ACTION_MARK_READ -> {
                        repository.markChannelRead(channelId)
                        notificationHelper.clearChannel(channelId)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REPLY = "app.astat.irc.action.NOTIF_REPLY"
        const val ACTION_MARK_READ = "app.astat.irc.action.NOTIF_MARK_READ"
        const val KEY_TEXT_REPLY = "key_text_reply"
        const val EXTRA_MY_NICK = "extra_my_nick"
    }
}
