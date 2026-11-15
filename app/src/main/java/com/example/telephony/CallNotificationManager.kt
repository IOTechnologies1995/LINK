package com.example.telephony

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.telecom.Call
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

object CallNotificationManager {
    private const val CHANNEL_INCOMING_ID = "link_incoming_calls_v1"
    private const val CHANNEL_ONGOING_ID = "link_ongoing_calls_v1"
    private const val CALL_NOTIFICATION_ID = 4401

    const val ACTION_ANSWER_CALL = "com.example.action.ANSWER_CALL"
    const val ACTION_DECLINE_CALL = "com.example.action.DECLINE_CALL"
    const val ACTION_HANGUP_CALL = "com.example.action.HANGUP_CALL"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        if (nm.getNotificationChannel(CHANNEL_INCOMING_ID) == null) {
            val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val incomingChannel = NotificationChannel(
                CHANNEL_INCOMING_ID,
                "Incoming Cellular Calls",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Full-screen and heads-up alerts for incoming calls in LINK"
                setSound(
                    ringtoneUri,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                enableVibration(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(incomingChannel)
        }

        if (nm.getNotificationChannel(CHANNEL_ONGOING_ID) == null) {
            val ongoingChannel = NotificationChannel(
                CHANNEL_ONGOING_ID,
                "Active Cellular Calls",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Ongoing call controls for LINK"
                setSound(null, null)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(ongoingChannel)
        }
    }

    fun showCallNotification(context: Context, snapshot: ActiveTelecomCallSnapshot) {
        ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        val isRinging = snapshot.state == Call.STATE_RINGING
        val channelId = if (isRinging) CHANNEL_INCOMING_ID else CHANNEL_ONGOING_ID

        val contentIntent = PendingIntent.getActivity(
            context,
            100,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = snapshot.callerDisplayName ?: snapshot.phoneNumber
        val subtitle = when (snapshot.state) {
            Call.STATE_RINGING -> "LINK • Incoming Satellite Downlink"
            Call.STATE_DIALING, Call.STATE_CONNECTING -> "LINK • Establishing Uplink…"
            Call.STATE_HOLDING -> "LINK • Call On Hold"
            else -> "LINK • Orbital Cellular Call Active"
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentIntent)
            .setPriority(if (isRinging) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_LOW)

        if (isRinging) {
            val answerIntent = PendingIntent.getBroadcast(
                context,
                101,
                Intent(context, CallNotificationActionReceiver::class.java).setAction(ACTION_ANSWER_CALL),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val declineIntent = PendingIntent.getBroadcast(
                context,
                102,
                Intent(context, CallNotificationActionReceiver::class.java).setAction(ACTION_DECLINE_CALL),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder
                .setFullScreenIntent(contentIntent, true)
                .addAction(0, "Answer", answerIntent)
                .addAction(0, "Decline", declineIntent)
        } else {
            val hangupIntent = PendingIntent.getBroadcast(
                context,
                103,
                Intent(context, CallNotificationActionReceiver::class.java).setAction(ACTION_HANGUP_CALL),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, "End Call", hangupIntent)
        }

        runCatching {
            nm.notify(CALL_NOTIFICATION_ID, builder.build())
        }
    }

    fun cancel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching { nm.cancel(CALL_NOTIFICATION_ID) }
    }
}

class CallNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            CallNotificationManager.ACTION_ANSWER_CALL -> CallController.answerCall()
            CallNotificationManager.ACTION_DECLINE_CALL,
            CallNotificationManager.ACTION_HANGUP_CALL -> CallController.rejectOrHangup()
        }
    }
}
