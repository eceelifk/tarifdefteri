package com.tarifdefteri.app.utils;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * AlarmManager tarafından tetiklendiğinde günlük yemek bildirimini gösteren BroadcastReceiver.
 */
public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        SessionManager sessionManager = new SessionManager(context);
        if (sessionManager.isNotificationsEnabled()) {
            NotificationHelper.showDinnerNotification(
                    context,
                    "Akşam Yemeği Zamanı! 🍲",
                    "Bugün ne pişirelim? Tarif Defteri'nde yeni ve pratik tarifler seni bekliyor."
            );
        }
    }
}
