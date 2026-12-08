package com.example.lab6;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

public class ReminderScheduler {

    private static final String TAG = "ReminderScheduler";

    private static final int REQUEST_CODE = 1001;
    private static final long INTERVAL_MILLIS = 3 * 60 * 60 * 1000L;

    public static void scheduleMotivation(Context context, boolean enable) {

        if (context == null) {
            return;
        }

        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

        if (alarmManager == null) {
            return;
        }

        Intent intent = new Intent(context, ReminderReceiver.class);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                flags
        );

        if (!enable) {
            alarmManager.cancel(pendingIntent);
            pendingIntent.cancel();
            return;
        }

        long triggerAt = System.currentTimeMillis() + INTERVAL_MILLIS;

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setInexactRepeating(
                        AlarmManager.RTC_WAKEUP,
                        triggerAt,
                        INTERVAL_MILLIS,
                        pendingIntent
                );
            } else {
                alarmManager.setRepeating(
                        AlarmManager.RTC_WAKEUP,
                        triggerAt,
                        INTERVAL_MILLIS,
                        pendingIntent
                );
            }
        } catch (SecurityException e) {
            Log.w(TAG, "Нет разрешения на установку будильника", e);
        } catch (Exception e) {
            Log.w(TAG, "Не удалось запланировать напоминания", e);
        }
    }
}