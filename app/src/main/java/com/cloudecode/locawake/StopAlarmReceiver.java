package com.cloudecode.locawake;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.cloudecode.locawake.models.DatabaseHelper;

public class StopAlarmReceiver extends BroadcastReceiver {
    public static final String ACTION_STOP_ALARM = "com.cloudecode.locawake.STOP_ALARM";
    public static final String EXTRA_ALARM_ID = "alarm_id";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (ACTION_STOP_ALARM.equals(intent.getAction())) {
            int alarmId = intent.getIntExtra(EXTRA_ALARM_ID, -1);

            // Detener el sonido y vibración
            GeofenceBroadcastReceiver.detenerAlarma(context);

            // Desactivar en la base de datos
            if (alarmId >= 0) {
                DatabaseHelper db = new DatabaseHelper(context);
                db.updateAlarmStatus(alarmId, false);
            }
            
            // Refrescar UI si está visible
            Intent updateIntent = new Intent("com.cloudecode.locawake.UPDATE_ALARMS");
            androidx.localbroadcastmanager.content.LocalBroadcastManager.getInstance(context).sendBroadcast(updateIntent);
        }
    }
}
