package com.example.eventnest.util;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;

public class NotificationHelper {

    public static final String CHANNEL_ID = "EventNest_Event_Channel";

    /**
     * Creates the channel used for event notifications and reminders.
     * Calling this again does not create a duplicate channel.
     */
    public static void createChannel(Context context) {
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                context.getString(
                        com.example.eventnest.R.string.notification_channel_name
                ),
                NotificationManager.IMPORTANCE_DEFAULT
        );

        channel.setDescription(
                context.getString(
                        com.example.eventnest.R.string.notification_channel_description
                )
        );

        NotificationManager manager =
                context.getSystemService(NotificationManager.class);

        manager.createNotificationChannel(channel);
    }
}