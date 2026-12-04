package com.psbell.launcher;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.content.Intent;

public class PsBellMediaListener extends NotificationListenerService {
    public static final String ACTION_MEDIA_CHANGED = "com.psbell.launcher.MEDIA_CHANGED";
    @Override public void onListenerConnected(){super.onListenerConnected();notifyChanged();}
    @Override public void onNotificationPosted(StatusBarNotification sbn){notifyChanged();}
    @Override public void onNotificationRemoved(StatusBarNotification sbn){notifyChanged();}
    private void notifyChanged(){sendBroadcast(new Intent(ACTION_MEDIA_CHANGED).setPackage(getPackageName()));}
}
