package io.github.arin117kaushik.ytclip;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

/**
 * Keeps the app's process alive while a clip is downloading. The downloads run in a separate Python
 * process, which Android freezes or kills once the app leaves the screen unless the app is a foreground service.
 */
public class KeepAliveService extends Service {
    static final String CHANNEL = "sniply";

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Notification.Builder note;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(new NotificationChannel(CHANNEL, "Sniply", NotificationManager.IMPORTANCE_LOW));
            note = new Notification.Builder(this, CHANNEL);
        } else {
            note = new Notification.Builder(this);
        }
        note.setSmallIcon(android.R.drawable.stat_sys_download).setContentTitle("Sniply is running").setOngoing(true);
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(1, note.build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
            } else {
                startForeground(1, note.build());
            }
        } catch (RuntimeException refused) {
            stopSelf();
        }
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
