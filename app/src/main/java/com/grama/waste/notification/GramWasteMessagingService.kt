package com.grama.waste.notification

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class GramWasteMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title
            ?: message.data["title"]
            ?: "Gram Waste Tracker"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: message.data["message"]
            ?: ""
        NotificationHelper.sendAppNotification(applicationContext, title, body, message.messageId?.hashCode() ?: title.hashCode())
    }
}
